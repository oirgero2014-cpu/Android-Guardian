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

/** User-started, read-only monitoring. No restart, wake lock or permission writes. */
public final class GuardianMonitorService extends Service {
    private static final String ONGOING = "guardian_watch", ALERTS = "guardian_alerts";
    static final String STOP = "org.androidguardian.app.STOP_WATCH";
    private static final int ONGOING_ID = 301, ALERT_ID = 302;
    private static final long INTERVAL = 60_000L, TIMEOUT = 15_000L;
    static volatile boolean active;
    static volatile long lastSuccessfulReading = -1L;
    static volatile String summary = "Monitoramento parado.";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MonitorState state = new MonitorState();
    private final Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
        new ComponentName("org.androidguardian.app", GuardianDiagnostics.class.getName()))
        .tag("guardian_watch_monitor").daemon(false).processNameSuffix("guardian_watch_monitor").version(3);
    private NotificationManager notifications;
    private ServiceConnection connection;
    private boolean disposed;
    private final Runnable tick = this::sample;
    private final Shizuku.OnBinderDeadListener dead = () -> handler.post(() -> {
        if (!active || disposed) return;
        handler.removeCallbacksAndMessages(null);
        disconnect();
        publish("Shizuku desconectado — diagnóstico indisponível.");
        schedule();
    });
    static boolean canDiagnose() {
        try {
            return android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0))
                && Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.getVersion() >= 13
                && Shizuku.getUid() == 2000 && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (RuntimeException e) { return false; }
    }
    @Override public void onCreate() {
        super.onCreate();
        notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(ONGOING, "Guardian Watch", NotificationManager.IMPORTANCE_LOW));
        notifications.createNotificationChannel(new NotificationChannel(ALERTS, "Falhas de acessibilidade", NotificationManager.IMPORTANCE_DEFAULT));
        Shizuku.addBinderDeadListener(dead);
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || STOP.equals(intent.getAction())) {
            stopSelf(); return START_NOT_STICKY;
        }
        if (active) return START_NOT_STICKY;
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED || !notifications.areNotificationsEnabled()) {
            summary = "Monitoramento não iniciado: permita notificações.";
            stopSelf(); return START_NOT_STICKY;
        }
        try {
            startForeground(ONGOING_ID, ongoing("Iniciando consulta…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } catch (RuntimeException e) {
            summary = "Android não permitiu iniciar o monitoramento.";
            stopSelf(); return START_NOT_STICKY;
        }
        lastSuccessfulReading = -1L;
        summary = "Iniciando consulta…";
        active = true; sample();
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
        return PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
    @android.annotation.SuppressLint("MissingPermission") // sample/start validate the permission; system may revoke it at any time
    private void publish(String message) {
        summary = message;
        if (active && !disposed && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) notifications.notify(ONGOING_ID, ongoing(message));
    }
    private void schedule() {
        if (active && !disposed) { handler.removeCallbacks(tick); handler.postDelayed(tick, INTERVAL); }
    }
    private void sample() {
        if (!active || disposed || connection != null) return;
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            || !notifications.areNotificationsEnabled()) {
            summary = "Monitoramento interrompido: notificações desativadas."; stopSelf(); return;
        }
        if (!canDiagnose()) { publish("Shizuku indisponível — aguardando acesso autorizado."); schedule(); return; }
        ServiceConnection request = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                if (connection != this || disposed) return;
                IGuardianDiagnostics remote = IGuardianDiagnostics.Stub.asInterface(binder);
                worker.execute(() -> {
                    WatchSnapshot snapshot;
                    try { snapshot = WatchSnapshot.parse(remote.readAccessibility()); }
                    catch (Exception e) { snapshot = WatchSnapshot.parse(""); }
                    final WatchSnapshot result = snapshot;
                    handler.post(() -> finish(this, result));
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
                    summary = "Monitoramento interrompido: consulta excedeu o tempo limite.";
                    notifyAlert("Monitoramento interrompido", "Abra o Android Guardian para iniciar novamente.");
                    stopSelf();
                }
            }, TIMEOUT);
        } catch (RuntimeException e) { finish(request, WatchSnapshot.parse("")); }
    }
    private void finish(ServiceConnection request, WatchSnapshot snapshot) {
        if (disposed || !active || connection != request) return;
        disconnect();
        MonitorState.Result result = state.accept(snapshot);
        if (!result.known) publish("Consulta indisponível — nenhuma falha presumida.");
        else {
            lastSuccessfulReading = android.os.SystemClock.elapsedRealtime();
            if (result.changed) DiagnosticHistory.record(this, "Monitor", snapshot);
            String time = java.text.DateFormat.getTimeInstance().format(new java.util.Date());
            publish("Última consulta: " + time + " · " + snapshot.enabledComponents().size()
                + " habilitados · " + result.failures.size() + " falhas registradas");
            if (!result.newlyFailed.isEmpty()) {
                String details = android.text.TextUtils.join("\n", result.newlyFailed);
                notifyAlert("Nova falha de acessibilidade", details + "\nAbra o aplicativo para revisar e recuperar.");
            } else if (result.failures.isEmpty()) notifications.cancel(ALERT_ID);
        }
        schedule();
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
        disposed = true; active = false; lastSuccessfulReading = -1L;
        if (!summary.startsWith("Monitoramento interrompido") && !summary.startsWith("Monitoramento não iniciado")
            && !summary.startsWith("Android não permitiu")) summary = "Monitoramento parado.";
        handler.removeCallbacksAndMessages(null);
        Shizuku.removeBinderDeadListener(dead); disconnect();
        worker.shutdownNow(); stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
