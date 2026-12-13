package org.androidguardian.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import java.util.Arrays;

/** Explicit, temporary microphone session for the experimental car-audio workaround.
 * Raw samples are read only into a small in-memory buffer and immediately cleared.
 * No files, networking, playback, audio-mode or routing changes. */
public final class CarAudioSessionService extends Service {
    static final String START = "org.androidguardian.app.START_CAR_AUDIO";
    static final String STOP = "org.androidguardian.app.STOP_CAR_AUDIO";
    static final String CHANNEL = "guardian_car_audio";
    private static final int NOTIFICATION_ID = 321;
    private static final long LIMIT_MS = 60L * 60L * 1000L;
    private static volatile CarAudioSessionService current;
    private static volatile String state = "Desligado";
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean cancelled;
    private boolean disposed;
    private boolean foreground;
    private NotificationManager notifications;

    static boolean engaged() { return current != null; }
    static String status() { return state; }
    static void reportStartFailure() {
        if (!engaged()) state = "Desligado — Android impediu a abertura do microfone.";
    }

    @Override public void onCreate() {
        super.onCreate();
        notifications = getSystemService(NotificationManager.class);
        if (notifications != null) {
            notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                "Guardian Audio — microfone", NotificationManager.IMPORTANCE_LOW));
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (STOP.equals(action)) {
            if (current == this) { cancelled = true; publish("Desligando…"); }
            else stopSelf();
            return START_NOT_STICKY;
        }
        if (!START.equals(action)) {
            if (current != this) stopSelf();
            return START_NOT_STICKY;
        }
        if (current == this) return START_NOT_STICKY;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
            || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            || !canNotify()) {
            state = "Desligado — permita microfone e notificações.";
            stopSelf();
            return START_NOT_STICKY;
        }

        try {
            startForeground(NOTIFICATION_ID, notification("Iniciando microfone…"),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            foreground = true;
        } catch (RuntimeException error) {
            state = "Desligado — Android não autorizou o serviço.";
            stopSelf();
            return START_NOT_STICKY;
        }
        cancelled = false;
        current = this;
        publish("Iniciando microfone…");
        Thread thread = new Thread(this::capture, "guardian-car-audio");
        thread.start();
        return START_NOT_STICKY;
    }

    private boolean canNotify() {
        if (notifications == null || !notifications.areNotificationsEnabled()) return false;
        NotificationChannel channel = notifications.getNotificationChannel(CHANNEL);
        return channel != null && channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    private AudioRecord createRecorder() {
        for (int rate : new int[]{16000, 48000, 44100}) {
            if (cancelled) break;
            AudioRecord candidate = null;
            try {
                int minimum = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
                if (minimum <= 0) continue;
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return null;
                candidate = new AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.MIC)
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(Math.max(minimum, rate / 2))
                    .build();
                if (candidate.getState() == AudioRecord.STATE_INITIALIZED) return candidate;
            } catch (SecurityException denied) {
                if (candidate != null) candidate.release();
                return null;
            } catch (RuntimeException ignored) { }
            if (candidate != null) candidate.release();
        }
        return null;
    }

    private void capture() {
        AudioRecord recording = null;
        short[] samples = new short[2048];
        String ended = "Desligado — microfone indisponível.";
        try {
            recording = createRecorder();
            if (recording != null && !cancelled) {
                recording.startRecording();
                if (recording.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                    long deadline = SystemClock.elapsedRealtime() + LIMIT_MS;
                    long lastReport = 0L;
                    long lastRead = SystemClock.elapsedRealtime();
                    ended = "Desligado — sessão encerrada após 60 minutos.";
                    while (!cancelled && SystemClock.elapsedRealtime() < deadline) {
                        int read = recording.read(samples, 0, samples.length, AudioRecord.READ_NON_BLOCKING);
                        Arrays.fill(samples, (short) 0);
                        if (read < 0) { ended = "Desligado — captura interrompida pelo Android."; break; }
                        if (read > 0) lastRead = SystemClock.elapsedRealtime();
                        long now = SystemClock.elapsedRealtime();
                        if (now - lastRead > 5000L) {
                            ended = "Desligado — sem dados do microfone."; break;
                        }
                        if (now - lastReport >= 1000L) {
                            lastReport = now;
                            if (!canNotify()
                                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                ended = "Desligado — permissão ou notificação indisponível."; break;
                            }
                            AudioRecordingConfiguration configuration = recording.getActiveRecordingConfiguration();
                            String status = configuration != null && configuration.isClientSilenced()
                                ? "Ligado — captura silenciada pelo Android"
                                : "Ligado — sessão de microfone aberta";
                            main.post(() -> { if (!cancelled && current == this) publish(status); });
                        }
                        // Non-blocking reads let the worker release its own recorder quickly when stopped.
                        if (read == 0) SystemClock.sleep(20L);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            ended = "Desligado — microfone recusado ou interrompido.";
        } finally {
            Arrays.fill(samples, (short) 0);
            if (recording != null) {
                try { recording.stop(); } catch (RuntimeException ignored) { }
                try { recording.release(); } catch (RuntimeException ignored) { }
            }
            final String result = cancelled ? "Desligado — sessão encerrada." : ended;
            main.post(() -> {
                if (disposed || current != this) return;
                state = result;
                current = null;
                if (foreground) { stopForeground(STOP_FOREGROUND_REMOVE); foreground = false; }
                stopSelf();
            });
        }
    }

    private void publish(String message) {
        if (disposed || current != this) return;
        if (message.equals(state)) return;
        state = message;
        if (foreground && notifications != null) {
            try { notifications.notify(NOTIFICATION_ID, notification(message)); }
            catch (RuntimeException ignored) { cancelled = true; }
        }
    }

    private Notification notification(String text) {
        PendingIntent stop = PendingIntent.getService(this, 321,
            new Intent(this, CarAudioSessionService.class).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent open = PendingIntent.getActivity(this, 322,
            new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.guardian_audio_tile)
            .setContentTitle("Guardian Audio — teste do microfone")
            .setContentText(text + " · nada salvo")
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
            .addAction(new Notification.Action.Builder(null, "Desligar", stop).build())
            .build();
    }

    @Override public void onDestroy() {
        disposed = true;
        cancelled = true;
        if (current == this) { current = null; state = "Desligado — serviço encerrado."; }
        if (foreground) { stopForeground(STOP_FOREGROUND_REMOVE); foreground = false; }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
