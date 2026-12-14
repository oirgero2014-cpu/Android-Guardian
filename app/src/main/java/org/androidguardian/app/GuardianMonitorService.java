package org.androidguardian.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.UserHandle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import rikka.shizuku.Shizuku;

/** User-authorized, read-only monitoring. No wake lock or permission writes. */
public final class GuardianMonitorService extends Service {
    private static final String ONGOING = "guardian_watch", ALERTS = "guardian_alerts", SPECIAL_ALERTS = "guardian_special_alerts";
    static final String START = "org.androidguardian.app.START_WATCH", BOOT = "org.androidguardian.app.BOOT_WATCH";
    static final String STOP = "org.androidguardian.app.STOP_WATCH";
    private static final int ONGOING_ID = 301, ALERT_ID = 302, PERMISSION_ALERT_ID = 304;
    private static final long TIMEOUT = 15_000L;
    static volatile boolean active;
    static volatile long lastSuccessfulReading = -1L;
    static volatile String summary = "Monitoramento parado.";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService localWorker = Executors.newSingleThreadExecutor();
    private boolean localPending;
    private final MonitorState state = new MonitorState();
    private final PermissionWatch permissionWatch = new PermissionWatch();
    private final java.util.EnumMap<SpecialAccessType,PermissionWatch> specialWatch = new java.util.EnumMap<>(SpecialAccessType.class);
    private boolean permissionObserverRegistered;
    private final Runnable permissionTick = this::checkWatchedPermissions;
    private final android.database.ContentObserver permissionObserver =
        new android.database.ContentObserver(handler) {
            @Override public void onChange(boolean selfChange) {
                if (!active || disposed) return;
                handler.removeCallbacks(permissionTick);
                handler.postDelayed(permissionTick, 2000L);
            }
        };
    private final Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
        new ComponentName(BuildConfig.APPLICATION_ID, GuardianDiagnostics.class.getName()))
        .tag("guardian_watch_monitor").daemon(false).processNameSuffix("guardian_watch_monitor").version(4);
    private NotificationManager notifications;
    private ServiceConnection connection;
    private boolean disposed;
    private boolean basicMode;
    private int basicReadings;
    private final MonitorRetryState retry = new MonitorRetryState();
    private final Shizuku.OnBinderReceivedListener received = () -> handler.post(() -> {
        if (active && !disposed && basicMode && connection == null && !retry.readPending() && !localPending && canDiagnose()) sample(false);
    });
    private String stopReason = "não identificado";
    private boolean wakeReceiverRegistered;
    private long lastAttempt = -1L;
    private WakeTrace wakeTrace;
    private static GuardianMonitorService runningInstance;
    private final android.content.BroadcastReceiver wakeReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(android.content.Context context, Intent intent) {
            if (!active || disposed || wakeTrace == null) return;
            if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) catchUpIfDue(true);
            else if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) { wakeTrace.off(); persistReport(false); }
        }
    };
    private static SessionMetrics metrics;
    private static String sessionStarted;
    static final String REPORT_PREFS = "guardian_session";
    private final Runnable tick = () -> sample(false);
    private final Shizuku.OnBinderDeadListener dead = () -> handler.post(() -> {
        if (!active || disposed || !ShizukuUsage.enabled(this)) return;
        handler.removeCallbacks(tick);
        if (connection != null) disconnect();
        if(localPending)return;
        if(LocalDiagnosticAccess.usable(this))sampleLocal();
        else unavailable("Shizuku desconectado");
    });
    private boolean canDiagnose() {
        return ShizukuUsage.state(this) == ShizukuUsage.State.AUTHORIZED;
    }
    static void onShizukuUsageChanged() {
        GuardianMonitorService service = runningInstance;
        if (service == null || !active || service.disposed) return;
        service.handler.removeCallbacks(service.tick);
        service.disconnect();
        lastSuccessfulReading = -1L;
        service.retry.success();
        service.notifications.cancel(ALERT_ID);
        service.sample(false);
    }
    private void localOnly() {
        basicMode = true;
        basicReadings++;
        retry.success();
        recordSample(false);
        publish(readBasic() + "\nShizuku pausado neste aplicativo. Vigilância básica continua.");
        schedule();
    }
    @Override public void onCreate() {
        super.onCreate();
        notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(ONGOING, "Guardian Watch", NotificationManager.IMPORTANCE_LOW));
        notifications.createNotificationChannel(new NotificationChannel(ALERTS, "Falhas de acessibilidade", NotificationManager.IMPORTANCE_DEFAULT));
        notifications.createNotificationChannel(new NotificationChannel(SPECIAL_ALERTS, "Vigilância de permissões especiais", NotificationManager.IMPORTANCE_DEFAULT));
        for(SpecialAccessType type:SpecialAccessType.values())specialWatch.put(type,new PermissionWatch());
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addBinderReceivedListener(received);
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (STOP.equals(action)) {
            MonitorPreferences.setEnabled(this, false);
            MonitorPreferences.recordStart(this, "Monitor parado pelo usuário.");
            if (active) stopReason = "solicitado pelo usuário";
            stopSelf(); return START_NOT_STICKY;
        }
        boolean boot = BOOT.equals(action);
        if ((!boot && !START.equals(action)) || (boot && !MonitorPreferences.enabled(this))) {
            if (!active) stopSelf();
            return START_NOT_STICKY;
        }
        if (active) {
            if (boot) MonitorPreferences.recordBoot(this, "Inicialização recebida: monitor já ativo.");
            return START_NOT_STICKY;
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED || !notifications.areNotificationsEnabled()) {
            summary = "Monitoramento não iniciado: permita notificações.";
            MonitorPreferences.recordStart(this, summary);
            if (boot) GuardianBootReceiver.reportFailure(this, summary);
            stopSelf(); return START_NOT_STICKY;
        }
        try {
            if(android.os.Build.VERSION.SDK_INT>=34)
                startForeground(ONGOING_ID, ongoing("Iniciando consulta…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(ONGOING_ID, ongoing("Iniciando consulta…"));
        } catch (RuntimeException e) {
            summary = "Android não permitiu iniciar o monitoramento.";
            MonitorPreferences.recordStart(this, summary);
            if (boot) GuardianBootReceiver.reportFailure(this, summary);
            stopSelf(); return START_NOT_STICKY;
        }
        lastSuccessfulReading = -1L;
        summary = "Iniciando consulta…";
        metrics = new SessionMetrics(android.os.SystemClock.elapsedRealtime());
        wakeTrace = new WakeTrace(android.os.SystemClock.elapsedRealtime(), android.os.SystemClock.uptimeMillis());
        sessionStarted = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        active = true;
        basicMode = false;
        basicReadings = 0;
        runningInstance = this;
        MonitorPreferences.recordStart(this, boot ? "Serviço iniciado após reinicialização." : "Serviço iniciado pelo usuário.");
        if (boot) MonitorPreferences.recordBoot(this, "Monitor retomado após inicialização; aguardando consulta.");
        notifications.cancel(GuardianBootReceiver.STATUS_ID);
        try {
            android.content.IntentFilter screenEvents = new android.content.IntentFilter(Intent.ACTION_SCREEN_ON);
            screenEvents.addAction(Intent.ACTION_SCREEN_OFF);
            registerReceiver(wakeReceiver, screenEvents, RECEIVER_NOT_EXPORTED);
            wakeReceiverRegistered = true;
        } catch (RuntimeException ignored) { /* Opening the activity still provides a catch-up opportunity. */ }
        try {
            getContentResolver().registerContentObserver(
                android.provider.Settings.Secure.getUriFor(android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
                false, permissionObserver);
            permissionObserverRegistered = true;
        } catch (RuntimeException ignored) { /* Periodic reads still available. */ }
        try{
            getContentResolver().registerContentObserver(android.provider.Settings.Secure.getUriFor(SpecialAccessData.NOTIFICATION_SETTING),false,permissionObserver);
            permissionObserverRegistered=true;
        }catch(RuntimeException ignored){ /* Periodic selected-access reads are still available. */ }
        persistReport(false); sample(false);
        return START_NOT_STICKY;
    }
    private Notification ongoing(String message) {
        PendingIntent stop = PendingIntent.getService(this, 2, new Intent(this, GuardianMonitorService.class)
            .setAction(STOP), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, ONGOING)
            .setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("Android Guardian · Watch")
            .setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(openApp()).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(null, "Parar", stop).build()).build();
    }
    private PendingIntent openApp() {
        return PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class).setAction(MainActivity.OPEN_WATCH)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
    @android.annotation.SuppressLint("MissingPermission") // sample/start validate the permission; system may revoke it at any time
    private void publish(String message) {
        summary = message;
        if (active && !disposed && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) notifications.notify(ONGOING_ID, ongoing(message));
    }
    private void schedule() {
        if (active && !disposed) { handler.removeCallbacks(tick); handler.postDelayed(tick, retry.delayMillis()); }
    }
    static void onActivityResumed() {
        GuardianMonitorService service = runningInstance;
        if (service != null) service.catchUpIfDue(false);
    }
    private void catchUpIfDue(boolean screen) {
        if (!active || disposed || wakeTrace == null) return;
        boolean due = wakeTrace.event(screen, connection != null || retry.readPending() || localPending, lastAttempt, lastSuccessfulReading,
            android.os.SystemClock.elapsedRealtime(), retry.delayMillis());
        persistReport(false);
        if (!due) return;
        summary = "Retomando consulta após repouso ou retorno ao app…";
        sample(true);
    }
    static void onPermissionSelectionChanged() {
        GuardianMonitorService service = runningInstance;
        if (service != null) service.checkWatchedPermissions();
    }
    static void onSpecialAccessSelectionChanged(){
        GuardianMonitorService service=runningInstance;
        if(service!=null)service.checkSpecialAccesses();
    }
    @android.annotation.SuppressLint("MissingPermission")
    private void checkSpecialAccesses(){
        if(!active||disposed)return;
        for(SpecialAccessType type:SpecialAccessType.values()){
            java.util.Set<String> selected=SpecialAccessData.selected(this,type);
            PermissionWatch watch=specialWatch.get(type);
            if(selected.isEmpty()){
                watch.accept(selected,java.util.Collections.emptySet());notifications.cancel(type.notificationId);continue;
            }
            PermissionWatch.Result result=watch.accept(selected,SpecialAccessData.read(this,type));
            if(!result.known)continue;
            if(!result.newlyMissing.isEmpty()){
                String details=android.text.TextUtils.join("\n",result.newlyMissing);
                DiagnosticHistory.event(this,type.title+" — acesso vigiado não encontrado: "+android.text.TextUtils.join(", ",result.newlyMissing));
                if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED){
                    PendingIntent review=PendingIntent.getActivity(this,type.notificationId,new Intent(this,SpecialAccessActivity.class)
                        .putExtra(SpecialAccessActivity.EXTRA_TYPE,type.key),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                    notifications.notify(type.notificationId,new Notification.Builder(this,SPECIAL_ALERTS)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(type.title+": revise o acesso")
                        .setContentText(result.newlyMissing.size()+" acesso(s) selecionado(s) ausente(s) na consulta")
                        .setStyle(new Notification.BigTextStyle().bigText(details+"\nConfira se a alteração foi intencional. Motivo não determinado."))
                        .setContentIntent(review).setAutoCancel(true).build());
                }
            }else if(result.missing.isEmpty())notifications.cancel(type.notificationId);
            if(!result.restored.isEmpty())DiagnosticHistory.event(this,type.title+" — acesso novamente presente: "+android.text.TextUtils.join(", ",result.restored));
        }
    }
    private void checkWatchedPermissions() {
        if (!active || disposed) return;
        checkSpecialAccesses();
        java.util.Set<String> configured = null;
        try {
            configured = ServiceComponents.parseSetting(android.provider.Settings.Secure.getString(
                getContentResolver(), android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
        } catch (RuntimeException ignored) { }
        PermissionWatch.Result result = permissionWatch.accept(PermissionSelection.read(this), configured);
        if (!result.known) return;
        if (!result.newlyMissing.isEmpty()) {
            String details = android.text.TextUtils.join(", ", result.newlyMissing);
            DiagnosticHistory.event(this, "Permissão vigiada ausente: " + details);
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                notifications.notify(PERMISSION_ALERT_ID, new Notification.Builder(this, ALERTS)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle("Acessibilidade: serviço vigiado desabilitado")
                    .setContentText(result.missing.size() + " serviço(s) não constam na lista habilitada. Revise se a alteração foi intencional.")
                    .setStyle(new Notification.BigTextStyle().bigText(android.text.TextUtils.join("\n", result.missing)
                        + "\nRevise no Guardian. O motivo não foi determinado."))
                    .setContentIntent(openApp()).setAutoCancel(true).build());
            }
        } else if (result.missing.isEmpty()) {
            notifications.cancel(PERMISSION_ALERT_ID);
        }
        if (!result.restored.isEmpty()) {
            DiagnosticHistory.event(this, "Permissão vigiada novamente na lista: " + android.text.TextUtils.join(", ", result.restored));
        }
    }
    private void sample(boolean triggered) {
        if (!active || disposed || connection != null || localPending) return;
        if (!triggered) wakeTrace.normalAttempt();
        handler.removeCallbacks(tick);
        lastAttempt = android.os.SystemClock.elapsedRealtime();
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            || !notifications.areNotificationsEnabled()) {
            stopReason = "notificações desativadas";
            summary = "Monitoramento interrompido: notificações desativadas."; stopSelf(); return;
        }
        checkWatchedPermissions();
        WatchBackendPolicy.Source backend=WatchBackendPolicy.choose(canDiagnose(),retry.readPending(),LocalDiagnosticAccess.usable(this));
        if(backend==WatchBackendPolicy.Source.LOCAL){sampleLocal();return;}
        if (retry.readPending()) { unavailable("consulta anterior ainda pendente"); return; }
        if (!ShizukuUsage.enabled(this)) { localOnly(); return; }
        if (!canDiagnose()) { unavailable("Shizuku indisponível ou sem autorização"); return; }
        ServiceConnection request = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                if (connection != this || disposed || !ShizukuUsage.enabled(GuardianMonitorService.this) || !retry.beginRead()) return;
                IGuardianDiagnostics remote = IGuardianDiagnostics.Stub.asInterface(binder);
                worker.execute(() -> {
                    WatchSnapshot snapshot;
                    try { snapshot = WatchSnapshot.parse(ShizukuUsage.enabled(GuardianMonitorService.this)?remote.readAccessibility():""); }
                    catch (Exception e) { snapshot = WatchSnapshot.parse(""); }
                    final WatchSnapshot result = snapshot;
                    handler.post(() -> { retry.endRead(); if(connection == this) finish(this, result); });
                });
            }
            @Override public void onServiceDisconnected(ComponentName name) { finish(this, WatchSnapshot.parse("")); }
        };
        connection = request;
        try {
            Shizuku.bindUserService(args, request);
            handler.postDelayed(() -> {
                if (connection == request && !disposed) {
                    disconnect();
                    if(LocalDiagnosticAccess.usable(GuardianMonitorService.this))sampleLocal();
                    else unavailable("tempo limite da consulta excedido");
                }
            }, TIMEOUT);
        } catch (RuntimeException e) { finish(request, WatchSnapshot.parse("")); }
    }
    private void finish(ServiceConnection request, WatchSnapshot snapshot) {
        if (disposed || !active || connection != request || !ShizukuUsage.enabled(this)) return;
        disconnect();
        if(WatchBackendPolicy.fallback(snapshot.isComplete(),LocalDiagnosticAccess.usable(this))){sampleLocal();return;}
        acceptSnapshot(snapshot,"Shizuku");
    }
    private void sampleLocal(){
        if(localPending||!active||disposed)return;
        if(!LocalDiagnosticAccess.usable(this)){unavailable("diagnóstico local não autorizado");return;}
        localPending=true;
        publish(readBasic()+"\nConsultando alternativa local (DUMP)…");
        localWorker.execute(()->{
            WatchSnapshot result=LocalDiagnosticAccess.read(this);
            handler.post(()->{
                localPending=false;
                if(!active||disposed)return;
                if(!LocalDiagnosticAccess.usable(this)){
                    unavailable("autorização de diagnóstico local revogada ou pausada");return;
                }
                acceptSnapshot(result,"ADB local (DUMP)");
            });
        });
    }
    private void acceptSnapshot(WatchSnapshot snapshot,String source){
        MonitorState.Result result = state.accept(snapshot);
        if (!result.known) { unavailable(source+": resposta indisponível ou inválida"); return; }
        else {
            retry.success();
            basicMode = false;
            recordSample(true);
            lastSuccessfulReading = android.os.SystemClock.elapsedRealtime();
            if (result.changed) DiagnosticHistory.record(this, "Monitor · "+source, snapshot);
            String time = java.text.DateFormat.getTimeInstance().format(new java.util.Date());
            publish("Última consulta ("+source+"): " + time + " · " + snapshot.enabledComponents().size()
                + " habilitados · " + result.failures.size() + " falhas registradas");
            if (!result.newlyFailed.isEmpty()) {
                String details = android.text.TextUtils.join("\n", result.newlyFailed);
                notifyAlert("Nova falha de acessibilidade", details + "\nAbra o aplicativo para revisar e recuperar.");
            } else if (result.failures.isEmpty()) notifications.cancel(ALERT_ID);
        }
        schedule();
    }
    private void unavailable(String reason) {
        retry.failure(reason);
        basicMode = true;
        basicReadings++;
        recordSample(false);
        publish(readBasic() + "\nDiagnóstico avançado indisponível: " + reason
            + ". Vigilância básica continua. Nova tentativa em cerca de " + retry.delayMillis()/1000 + " s, se o Android permitir.");
        schedule();
    }
    private String readBasic() {
        java.util.Set<String> configured = null;
        Integer reported = null;
        try {
            configured = ServiceComponents.parseSetting(android.provider.Settings.Secure.getString(
                getContentResolver(), android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));
        } catch (RuntimeException ignored) {}
        try {
            android.view.accessibility.AccessibilityManager manager = getSystemService(android.view.accessibility.AccessibilityManager.class);
            if (manager != null) reported = manager.getEnabledAccessibilityServiceList(
                android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK).size();
        } catch (RuntimeException ignored) {}
        return BasicObservation.describe(configured, reported);
    }
    private void recordSample(boolean known) {
        if (metrics == null) return;
        android.os.PowerManager power = getSystemService(android.os.PowerManager.class);
        long now = android.os.SystemClock.elapsedRealtime();
        metrics.record(known, power != null && !power.isInteractive(), now);
        if (known && wakeTrace != null) wakeTrace.valid(now);
        persistReport(false);
    }
    private static String reportText(long now) {
        return "Início: " + sessionStarted
            + "\nDuração observada: " + metrics.elapsedSeconds(now) + " s"
            + "\nConsultas avançadas válidas: " + metrics.valid()
            + "\nConsultas avançadas indisponíveis: " + metrics.unavailable()
            + "\nVálidas com aparelho não interativo: " + metrics.nonInteractive()
            + "\nMaior intervalo sem leitura válida: " + metrics.maxObservedGapSeconds(now) + " s"
            + (runningInstance == null ? "" : runningInstance.wakeReport(now))
            + "\n\nNão interativo indica repouso ou suspensão do aparelho. Não prova que a tela esteve apagada durante todo o intervalo. Os dados não garantem funcionamento contínuo.";
    }
    private String wakeReport(long now) {
        if (wakeTrace == null) return "";
        return "\n\nDiagnóstico de retomada (0.9)"
            + "\nObservações básicas: " + basicReadings
            + "\nTempo limite excedido: " + retry.timeouts()
            + "\nConsultas indisponíveis consecutivas: " + retry.streak()
            + "\nÚltimo motivo de indisponibilidade: " + retry.lastReason()
            + "\nConsulta anterior pendente: " + (retry.readPending() ? "sim" : "não")
            + "\nMotivo do encerramento (se conhecido): " + stopReason
            + "\nReceptor de tela: " + (wakeReceiverRegistered ? "registrado" : "indisponível")
            + "\nEventos recebidos: tela ligada " + wakeTrace.screenOn + " / apagada " + wakeTrace.screenOff
            + "\nRetornos à atividade: " + wakeTrace.resumed
            + "\nGatilhos de consulta antecipada: " + wakeTrace.triggered
            + "\nEventos sem nova consulta: recente " + wakeTrace.recent + " / ocupada " + wakeTrace.busy
            + "\nTentativas iniciais/periódicas: " + wakeTrace.scheduled
            + "\nIdade da última leitura válida no último evento: " + (wakeTrace.ageAtEvent < 0 ? "indisponível" : wakeTrace.ageAtEvent/1000 + " s")
            + "\nDo último evento recebido à próxima leitura válida: " + (wakeTrace.delay < 0 ? "não observada" : wakeTrace.delay/1000 + " s")
            + "\nDa última tela ligada recebida à próxima leitura válida: " + (wakeTrace.screenOnDelay < 0 ? "não observada" : wakeTrace.screenOnDelay/1000 + " s")
            + "\nMaior tempo observado após tela ligada: " + (wakeTrace.longestScreenOnDelay < 0 ? "não observado" : wakeTrace.longestScreenOnDelay/1000 + " s")
            + "\nEventos de tela ligada com latência medida: " + wakeTrace.screenOnReadings + "/" + wakeTrace.screenOn
            + "\nSuspensão estimada pelos relógios: " + wakeTrace.suspendedMillis(now, android.os.SystemClock.uptimeMillis())/1000 + " s"
            + "\nEventos recebidos não medem o instante físico de despertar; suspensão não equivale a tempo de tela apagada.";
    }
    private void persistReport(boolean ended) {
        if (metrics == null) return;
        getSharedPreferences(REPORT_PREFS, MODE_PRIVATE).edit()
            .putString("report", reportText(android.os.SystemClock.elapsedRealtime()))
            .putBoolean("ended", ended).apply();
    }
    static String sessionReport(android.content.Context context) {
        if (active && metrics != null) return "Sessão em andamento\n\n" + reportText(android.os.SystemClock.elapsedRealtime());
        android.content.SharedPreferences prefs = context.getSharedPreferences(REPORT_PREFS, MODE_PRIVATE);
        String saved = prefs.getString("report", "");
        if (saved.isEmpty()) return "Nenhuma sessão registrada nesta versão.";
        return (prefs.getBoolean("ended", false) ? "Última sessão encerrada" : "Último registro — encerramento não confirmado")
            + "\n\n" + saved;
    }
    private void notifyAlert(String title, String details) {
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        notifications.notify(ALERT_ID, new Notification.Builder(this, ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(title)
            .setContentText(details).setStyle(new Notification.BigTextStyle().bigText(details))
            .setContentIntent(openApp()).setAutoCancel(true).build());
    }
    private void disconnect() {
        ServiceConnection old = connection; connection = null;
        if (old != null) try { Shizuku.unbindUserService(args, old, true); } catch (RuntimeException ignored) {}
    }
    @Override public void onDestroy() {
        if (active) persistReport(true);
        if (wakeReceiverRegistered) { unregisterReceiver(wakeReceiver); wakeReceiverRegistered = false; }
        if (permissionObserverRegistered) { getContentResolver().unregisterContentObserver(permissionObserver); permissionObserverRegistered = false; }
        if (runningInstance == this) runningInstance = null;
        metrics = null;
        disposed = true; active = false; lastSuccessfulReading = -1L;
        if (!summary.startsWith("Monitoramento interrompido") && !summary.startsWith("Monitoramento não iniciado")
            && !summary.startsWith("Android não permitiu")) summary = "Monitoramento parado.";
        handler.removeCallbacksAndMessages(null);
        Shizuku.removeBinderDeadListener(dead); Shizuku.removeBinderReceivedListener(received); disconnect();
        worker.shutdownNow(); localWorker.shutdownNow(); stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
