package org.androidguardian.app;

import android.app.*;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.os.*;
import java.util.Arrays;

/** User-started foreground microphone capture. Samples are discarded locally; no file or network output. */
public final class CarMicService extends Service {
    static final String ACTION_START = "org.androidguardian.app.START_BACKGROUND_MIC";
    static final String EXTRA_CLASSIC_FOCUS = "focus"; // Same opt-in as the original recorder.
    static final String EXTRA_ORIGINAL_FOCUS = "originalFocus";
    static final String EXTRA_TICKET = "playTicket";
    static volatile long sessionTicket;
    static volatile boolean originalFocusSelected;
    static volatile boolean running, ready, waiting;
    private static volatile MicLevel meter;
    static MicLevel.Reading inputLevel(){
        MicLevel current=meter;
        return current!=null && running && ready && !waiting
            ? current.current(SystemClock.elapsedRealtime()) : null;
    }
    // Monotonic session clock; never stored in a recording or persistent file.
    static volatile long sessionStartedElapsedMs=-1;
    // Both focus trials are opt-in. The ordinary microphone path leaves focus with the player.
    static volatile boolean usingFocus,classicFocusSelected;
    private boolean captureConfirmed,firstFrame,focusStarted,focusDone,focusFinishing;
    private AudioFocusRequest focusRequest;
    private String focusResult="";
    static volatile String state = "Gravador desativado";

    private static final String CHANNEL = "guardian_mic_test";
    private static final int NOTICE_ID = 12022;
    private static final String STOPPED = "Gravador desativado";
    private static final String BLOCKED = "Gravador interrompido: chamada, microfone bloqueado ou permissão indisponível.";
    private static final String TIMEOUT = "O Android não liberou o microfone. Gravador desativado.";
    private static final String READ_FAILED = "Leitura do microfone interrompida.";
    private static final long CHECK_MS = 250;
    private static final String TRACE="GuardianContinuity";
    // Diagnostics contain timing and state only. No sample data, device IDs or app names.
    private static void traceAudio(AudioManager audio,AudioRecord input,long ms,long samples,long gap){
        try{
            AudioDeviceInfo route=input.getRoutedDevice();
            android.util.Log.i(TRACE,"elapsedMs="+ms+" samples="+samples+" maxGapMs="+gap+
                " ready="+ready+" waiting="+waiting+" focus="+usingFocus+
                " media="+audio.isMusicActive()+" mode="+audio.getMode()+
                " input="+(route==null?-1:route.getType()));
        }catch(RuntimeException unavailable){
            android.util.Log.i(TRACE,"elapsedMs="+ms+" routeUnavailable");
        }
    }
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile AutoCarMicPolicy session;
    private boolean carReceiverRegistered;
    private BluetoothDevice pendingCarDisconnect;
    private final Runnable carDisconnectStop=()->{
        if(session!=null&&pendingCarDisconnect!=null)
            finishCapture("Carro desconectado · gravador desativado");
    };
    // Observe only the authorized Bluetooth events while this user-started session is running.
    private final BroadcastReceiver carLinkReceiver=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(session==null||checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return;
            BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE,BluetoothDevice.class);
            if(device==null)return;
            // Ignore a separate LE link dropping while classic car audio remains connected.
            if(intent.getIntExtra("android.bluetooth.device.extra.TRANSPORT",BluetoothDevice.TRANSPORT_AUTO)==BluetoothDevice.TRANSPORT_LE)return;
            String action=intent.getAction();
            if(BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)&&device.equals(pendingCarDisconnect)){
                main.removeCallbacks(carDisconnectStop);pendingCarDisconnect=null;return;
            }
            if(BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)&&isBondedCar(device)){
                pendingCarDisconnect=device;
                main.removeCallbacks(carDisconnectStop);
                main.postDelayed(carDisconnectStop,3000);
            }
        }
    };
    @android.annotation.SuppressLint("MissingPermission")
    private boolean isBondedCar(BluetoothDevice device){
        try{
            if(device.getBondState()!=BluetoothDevice.BOND_BONDED)return false;
            BluetoothClass kind=device.getBluetoothClass();
            boolean carClass=kind!=null&&kind.getDeviceClass()==BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO;
            return RecorderPresentationPolicy.isBondedCar(true,carClass,carClass?null:device.getName());
        }catch(RuntimeException unavailable){return false;}
    }
    private void watchCarDisconnect(){
        if(checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return;
        IntentFilter filter=new IntentFilter();
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        try{registerReceiver(carLinkReceiver,filter,Context.RECEIVER_EXPORTED);carReceiverRegistered=true;}
        catch(RuntimeException unavailable){carReceiverRegistered=false;}
    }
    private void stopWatchingCar(){
        main.removeCallbacks(carDisconnectStop);pendingCarDisconnect=null;
        if(carReceiverRegistered){
            carReceiverRegistered=false;
            try{unregisterReceiver(carLinkReceiver);}catch(RuntimeException ignored){}
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) {
            finishCapture(STOPPED);
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(i.getAction())) {
            if (session == null) finishCapture(STOPPED);
            return START_NOT_STICKY;
        }
        if (session != null) return START_NOT_STICKY;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) { finishCapture("Notificações indisponíveis."); return START_NOT_STICKY; }
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Gravador Guardian", NotificationManager.IMPORTANCE_LOW));
            if (!notificationsEnabled(nm)) {
                finishCapture("Ative as notificações para poder interromper o gravador.");
                return START_NOT_STICKY;
            }
            AudioManager audio = getSystemService(AudioManager.class);
            if (!allowed(audio)) {
                finishCapture(BLOCKED);
                return START_NOT_STICKY;
            }
            PendingIntent stop = PendingIntent.getService(this, 1,
                    new Intent(this, CarMicService.class).setAction("stop"),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent open = PendingIntent.getActivity(this, 2,
                    new Intent(this, CarRecorderActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            startForeground(NOTICE_ID, new Notification.Builder(this, CHANNEL)
                    .setSmallIcon(R.drawable.guardian_audio_tile).setOngoing(true)
                    .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                    .setContentTitle("Guardian · Gravador autorizado")
                    .setContentText("Microfone autorizado. O áudio é descartado sem salvar ou enviar.")
                    .setContentIntent(open)
                    .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon) null, "Desligar", stop).build())
                    .build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);

            AutoCarMicPolicy capture = new AutoCarMicPolicy();
            session = capture;
            sessionTicket=i.getLongExtra(EXTRA_TICKET,0L);
            originalFocusSelected=i.getBooleanExtra(EXTRA_ORIGINAL_FOCUS,false);
            classicFocusSelected=!originalFocusSelected&&i.getBooleanExtra(EXTRA_CLASSIC_FOCUS,false);
            captureConfirmed=firstFrame=focusStarted=focusFinishing=false;
            focusDone=!classicFocusSelected;
            focusResult="";
            usingFocus=classicFocusSelected;
            ready = false;
            waiting = false;
            sessionStartedElapsedMs = SystemClock.elapsedRealtime();
            running = true;
            state = "Iniciando gravador…";
            android.util.Log.i(TRACE,"start original="+originalFocusSelected+" brief="+classicFocusSelected);
            watchCarDisconnect();
            if(originalFocusSelected)requestOriginalFocus(capture,audio);
            MicLevel levels = new MicLevel();
            meter = levels;
            new Thread(() -> capture(capture, audio, nm, levels), "GuardianBackgroundMic").start();
        } catch (RuntimeException e) {
            finishCapture("Não foi possível iniciar o gravador em segundo plano.");
        }
        return START_NOT_STICKY;
    }

    private boolean notificationsEnabled(NotificationManager nm) {
        NotificationChannel channel = nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled() && channel != null && channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    private boolean allowed(AudioManager audio) {
        return audio != null && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                && audio.getMode() == AudioManager.MODE_NORMAL && !audio.isMicrophoneMute();
    }

    @android.annotation.SuppressLint("MissingPermission")
    private AudioRecord openMic(int mask, AutoCarMicPolicy capture, AudioManager audio) {
        // Recheck permission and session at every open, including a bounded recovery.
        if (session != capture || !allowed(audio)) throw new SecurityException();
        AudioRecord r = new AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(48000).setChannelMask(mask).build()).build();
        try {
            if (session != capture || !allowed(audio)) throw new SecurityException();
            r.startRecording();
            if (r.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException();
            return r;
        } catch (RuntimeException e) {
            r.release();
            throw e;
        }
    }

    private static Boolean silenced(AudioRecord recorder) {
        AudioRecordingConfiguration cfg = recorder.getActiveRecordingConfiguration();
        return cfg == null ? null : cfg.isClientSilenced();
    }

    // 0.12.1 requested GAIN before opening AudioRecord. This path is separate from
    // the 0.22.39 pulse. Never reacquire on loss or send a second Play on a callback.
    private void requestOriginalFocus(AutoCarMicPolicy capture,AudioManager audio){
        try{
            AudioAttributes attrs=new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            focusRequest=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs).setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener(change->{
                    if(session==capture&&focusRequest!=null&&change<0)
                        finishOriginalFocus(capture,"Foco cedido");
                },main).build();
            usingFocus=audio.requestAudioFocus(focusRequest)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            if(!usingFocus){
                focusRequest=null;
                focusResult="Foco original não concedido";
                return;
            }
            focusResult="Foco original concedido";
            // Fail safe if the input never opens. A normal handoff happens on the first frame.
            main.postDelayed(()->finishOriginalFocus(capture,"Foco devolvido"),2000L);
        }catch(RuntimeException unavailable){
            releaseFocus();
            usingFocus=false;
            focusResult="Foco original indisponível";
        }
    }
    private void finishOriginalFocus(AutoCarMicPolicy capture,String message){
        if(session!=capture||!originalFocusSelected||focusRequest==null)return;
        if(!releaseFocus()){
            finishCapture("Falha ao devolver o foco. Tente sem o foco original.");
            return;
        }
        usingFocus=false;
        focusResult=message;
        if(ready)state="Gravador ativado · áudio não armazenado · "+message;
    }

    /** Restores the earlier 0.22.26 media-focus handshake, only after confirmed capture.
     * Release the transient focus before Play; never retain it during music.
     */
    private void startClassicFocus(AutoCarMicPolicy capture) {
        if(session!=capture||!RecorderPresentationPolicy.mayRequestClassicFocus(
                classicFocusSelected,captureConfirmed,firstFrame,focusStarted))return;
        focusStarted=true;usingFocus=true;
        ready=false;waiting=true;state="Testando foco de áudio clássico…";
        AudioManager audio=getSystemService(AudioManager.class);
        if(!allowed(audio)){finishCapture(BLOCKED);return;}
        try{
            AudioAttributes attrs=new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            focusRequest=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs).setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener(change->{
                    if(session==capture&&focusRequest!=null&&change<0)
                        finishClassicFocus(capture,"Foco cedido");
                },main).build();
            int result=audio.requestAudioFocus(focusRequest);
            if(result!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
                focusRequest=null;finishClassicFocus(capture,"Foco não concedido");return;
            }
            // Same bounded pulse and handoff from the old recorder; do not hold focus.
            main.postDelayed(()->finishClassicFocus(capture,"Foco devolvido ao player"),250);
        }catch(RuntimeException unavailable){
            finishClassicFocus(capture,"Foco indisponível");
        }
    }
    private boolean releaseFocus(){
        AudioFocusRequest old=focusRequest;focusRequest=null;
        if(old==null)return true;
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null)return false;
        try{return audio.abandonAudioFocusRequest(old)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;}
        catch(RuntimeException ignored){return false;}
    }
    private void finishClassicFocus(AutoCarMicPolicy capture,String message){
        if(session!=capture||focusDone||focusFinishing)return;
        focusFinishing=true;
        if(!releaseFocus()){
            finishCapture("Não foi possível confirmar a devolução do foco de áudio. Tente sem o modo clássico.");
            return;
        }
        // The original 0.22.26 waited 350 ms after releasing focus before resuming the player.
        main.postDelayed(()->{
            if(session!=capture)return;
            if(!allowed(getSystemService(AudioManager.class))){finishCapture(BLOCKED);return;}
            focusDone=true;usingFocus=false;focusResult=message;
            ready=RecorderPresentationPolicy.inputReady(captureConfirmed,firstFrame,classicFocusSelected,focusDone);
            waiting=!ready;
            state=ready?"Gravador ativado · áudio não armazenado · "+focusResult:
                "Aguardando liberação do microfone pelo Android…";
        },350);
    }
    private void report(AutoCarMicPolicy capture, boolean active, boolean wait, String message) {
        main.post(() -> {
            if (session != capture) return;
            android.util.Log.i(TRACE,"inputActive="+active+" elapsedMs="+
                (SystemClock.elapsedRealtime()-sessionStartedElapsedMs));
            captureConfirmed=active;
            if(!active)firstFrame=false;
            updateReadiness(capture,wait,message);
        });
    }
    private void updateReadiness(AutoCarMicPolicy capture,boolean wait,String message){
        // Holding GAIN while starting another player can pause it again. Relinquish
        // the opt-in original focus before exposing ready to either Play button.
        if(captureConfirmed&&firstFrame&&originalFocusSelected&&focusRequest!=null){
            finishOriginalFocus(capture,"Foco devolvido ao player");
            if(session!=capture)return;
        }
        if(captureConfirmed)startClassicFocus(capture);
        if(session!=capture)return;
        ready=RecorderPresentationPolicy.inputReady(captureConfirmed,firstFrame,classicFocusSelected,focusDone);
        waiting=wait||!ready;
        if(!captureConfirmed)state=message;
        else if(!firstFrame)state="Aguardando a primeira leitura do microfone…";
        else if(!ready)state="Testando foco de áudio clássico…";
        else state=focusResult.isEmpty()?message:message+" · "+focusResult;
    }
    private AudioRecord openPreferredMic(AutoCarMicPolicy capture, AudioManager audio) {
        try {
            return openMic(AudioFormat.CHANNEL_IN_STEREO, capture, audio);
        } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException unsupported) {
            return openMic(AudioFormat.CHANNEL_IN_MONO, capture, audio);
        }
    }
    private void capture(AutoCarMicPolicy capture, AudioManager audio, NotificationManager nm, MicLevel levels) {
        AudioRecord recorder = null;
        short[] buffer = new short[1920];
        String reason = STOPPED;
        try {
            if (session != capture) return;
            recorder = openPreferredMic(capture, audio);
            long nextCheck = 0, lastRead = SystemClock.elapsedRealtime();
            long began=lastRead, lastSample=began, nextTrace=began+1000, samples=0, maxGap=0;
            AutoCarMicPolicy.State previous = null;
            boolean reportedFrame=false;
            while (session == capture) {
                long now = SystemClock.elapsedRealtime();
                if (now >= nextCheck) {
                    boolean permitted = allowed(audio) && notificationsEnabled(nm);
                    AutoCarMicPolicy.State result = capture.check(now, permitted, permitted ? silenced(recorder) : null);
                    if (result == AutoCarMicPolicy.State.BLOCKED) { reason = BLOCKED; break; }
                    if (result == AutoCarMicPolicy.State.TIMED_OUT) { reason = TIMEOUT; break; }
                    if (result != previous) {
                        boolean wait = result == AutoCarMicPolicy.State.WAITING;
                        if(wait){reportedFrame=false;levels.reset();}
                        report(capture, !wait, wait, wait?
                                "Aguardando liberação do microfone pelo Android…":
                                "Gravador ativado · áudio não armazenado");
                        previous = result;
                    }
                    nextCheck = now + CHECK_MS;
                }

                // No output stream, no file, no upload.
                // The only PCM buffer is erased immediately after every non-blocking read.
                int n = recorder.read(buffer, 0, buffer.length, AudioRecord.READ_NON_BLOCKING);
                if(n>0 && previous==AutoCarMicPolicy.State.ACTIVE && session==capture)
                    levels.accept(buffer,n,now,recorder.getChannelCount(),recorder.getSampleRate());
                Arrays.fill(buffer, (short) 0);
                if(n>0){
                    samples+=n;
                    maxGap=Math.max(maxGap,now-lastSample);
                    lastSample=now;
                }
                // Bound the diagnostic window, not the recording duration.
                if(now>=nextTrace&&now-began<=135_000L&&session==capture){
                    traceAudio(audio,recorder,now-began,samples,Math.max(maxGap,now-lastSample));
                    nextTrace=now+1000; samples=0; maxGap=0;
                }
                if(n>0||previous!=AutoCarMicPolicy.State.ACTIVE)lastRead=now;
                if(n==0&&now-lastRead>=AutoCarMicPolicy.WAIT_MS){
                    reason="O gravador deixou de receber amostras. Confira o microfone.";break;
                }
                if(n>0&&!reportedFrame&&previous==AutoCarMicPolicy.State.ACTIVE){
                    reportedFrame=true;
                    main.post(()->{
                        if(session!=capture)return;
                        firstFrame=true;
                        updateReadiness(capture,false,"Gravador ativado · áudio não armazenado");
                    });
                }
                if (n == 0) SystemClock.sleep(10);
                if (n >= 0) continue;
                if (n != AudioRecord.ERROR_DEAD_OBJECT || session != capture) { reason = READ_FAILED; break; }
                Boolean current;
                try { current = silenced(recorder); }
                catch (RuntimeException unavailable) { current = null; }
                if (!capture.retryDeadRecorder(SystemClock.elapsedRealtime(), allowed(audio), current)) {
                    reason = READ_FAILED; break;
                }
                android.util.Log.i(TRACE,"reopening dead recorder");
                report(capture, false, true, "Restabelecendo a captura de áudio…");
                levels.reset();
                recorder.release(); recorder = null;
                SystemClock.sleep(250);
                if (session != capture) break;
                if (!allowed(audio) || !notificationsEnabled(nm)) { reason = BLOCKED; break; }
                recorder = openPreferredMic(capture, audio);
                nextCheck = 0; previous = null; reportedFrame=false; lastRead=SystemClock.elapsedRealtime();
            }
        } catch (SecurityException blocked) {
            reason = BLOCKED;
        } catch (RuntimeException e) {
            reason = "Falha na captura. Verifique o acesso ao microfone.";
        } finally {
            Arrays.fill(buffer, (short) 0);
            if (recorder != null) {
                try { recorder.release(); } catch (RuntimeException ignored) { }
            }
            String result = reason;
            main.post(() -> { if (session == capture) finishCapture(result); });
        }
    }
    private void clearSession(String message) {
        if(session!=null)android.util.Log.i(TRACE,"stop elapsedMs="+
            (SystemClock.elapsedRealtime()-sessionStartedElapsedMs)+" reason="+message);
        session = null;
        meter = null;
        releaseFocus();
        sessionTicket=0L;originalFocusSelected=false;
        classicFocusSelected=captureConfirmed=firstFrame=focusStarted=focusDone=focusFinishing=false;
        focusResult="";
        stopWatchingCar();
        main.removeCallbacksAndMessages(null);
        running = ready = waiting = usingFocus = false;
        sessionStartedElapsedMs = -1;
        state = message;
    }
    private void finishCapture(String message) {
        clearSession(message);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    @Override public void onDestroy() {
        if (session != null) clearSession(STOPPED);
        super.onDestroy();
    }
}
