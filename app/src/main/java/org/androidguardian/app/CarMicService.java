package org.androidguardian.app;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.os.*;
import java.util.Arrays;

/** Explicit, visible microphone test. Music and its audio focus belong to the player. */
public final class CarMicService extends Service {
    static volatile boolean running, usingFocus, waiting;
    static volatile int secondsLeft;
    static volatile long readyTicket;
    static volatile String state = "Pronto para testar o som do carro";

    private static final String CHANNEL = "guardian_mic_test";
    private static final String COMPLETE = "Tempo de teste concluído.";
    private static final String BLOCKED = "Teste parado por chamada, microfone bloqueado ou permissão indisponível.";
    private static final String TIMEOUT = "O Android manteve o microfone silenciado por 30 s. Teste encerrado.";
    private static final String READ_FAILED = "Leitura do microfone interrompida.";
    private static final long CHECK_MS = 250;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile AutoCarMicPolicy session;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) {
            finishTest("Teste encerrado.");
            return START_NOT_STICKY;
        }
        if (session != null) return START_NOT_STICKY;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Teste de microfone", NotificationManager.IMPORTANCE_LOW));
            if (!notificationsEnabled(nm)) {
                finishTest("Ative as notificações do teste.");
                return START_NOT_STICKY;
            }
            AudioManager audio = getSystemService(AudioManager.class);
            if (!allowed(audio)) {
                finishTest(BLOCKED);
                return START_NOT_STICKY;
            }
            PendingIntent stop = PendingIntent.getService(this, 1,
                    new Intent(this, CarMicService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
            PendingIntent open = PendingIntent.getActivity(this, 2,
                    new Intent(this, CarMicActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE);
            startForeground(12022, new Notification.Builder(this, CHANNEL)
                    .setSmallIcon(R.drawable.guardian_audio_tile).setOngoing(true)
                    .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                    .setContentTitle("Guardian Audio · Teste de microfone")
                    .setContentText("Áudio descartado sem salvar. Até 30 minutos.")
                    .setContentIntent(open)
                    .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon) null, "Desligar", stop).build())
                    .build());

            AutoCarMicPolicy test = new AutoCarMicPolicy(SystemClock.elapsedRealtime());
            session = test;
            usingFocus = i.getBooleanExtra("focus", false);
            // Signal the button once, independently of samples or temporary input silencing.
            // Never take transient focus away from music, or replay on a recovery.
            readyTicket = usingFocus ? i.getLongExtra("ticket", 0L) : 0L;
            secondsLeft = AutoCarMicPolicy.DURATION_SECONDS;
            waiting = false;
            running = true;
            state = "Iniciando microfone…";
            main.postDelayed(() -> {
                if (session == test) finishTest(COMPLETE);
            }, AutoCarMicPolicy.DURATION_SECONDS * 1000L);
            new Thread(() -> capture(test, audio, nm), "GuardianMicTest").start();
        } catch (RuntimeException e) {
            finishTest("Não foi possível iniciar o serviço de microfone.");
        }
        return START_NOT_STICKY;
    }

    private boolean notificationsEnabled(NotificationManager nm) {
        NotificationChannel channel = nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled() && channel != null && channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    private boolean allowed(AudioManager audio) {
        return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                && audio.getMode() == AudioManager.MODE_NORMAL && !audio.isMicrophoneMute();
    }

    private AudioRecord openMic(int mask, AutoCarMicPolicy test, AudioManager audio) {
        // Permissions may change between the user's tap and a fallback or a retry.
        if (session != test) throw new SecurityException();
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) throw new SecurityException();
        AudioRecord r = new AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(48000).setChannelMask(mask).build()).build();
        try {
            if (session != test || !allowed(audio) || test.remainingSeconds(SystemClock.elapsedRealtime()) == 0)
                throw new SecurityException();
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

    private void capture(AutoCarMicPolicy test, AudioManager audio, NotificationManager nm) {
        AudioRecord recorder = null;
        short[] buffer = new short[1920];
        String reason = COMPLETE;
        try {
            if (session != test) return;
            try {
                recorder = openMic(AudioFormat.CHANNEL_IN_STEREO, test, audio);
            } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException unsupported) {
                if (session != test) return;
                recorder = openMic(AudioFormat.CHANNEL_IN_MONO, test, audio);
            }
            long nextCheck = 0, nextReport = 0;
            boolean held = false, signal = false;
            while (session == test) {
                long now = SystemClock.elapsedRealtime();
                if (test.remainingSeconds(now) == 0) break;
                if (now >= nextCheck) {
                    boolean permitted = allowed(audio);
                    AutoCarMicPolicy.State result = test.check(now, permitted, permitted ? silenced(recorder) : null);
                    if (result == AutoCarMicPolicy.State.BLOCKED) { reason = BLOCKED; break; }
                    if (result == AutoCarMicPolicy.State.TIMED_OUT) { reason = TIMEOUT; break; }
                    if (result == AutoCarMicPolicy.State.FINISHED) break;
                    boolean wait = result == AutoCarMicPolicy.State.WAITING;
                    if (wait != held) {
                        held = wait;
                        signal = false;
                        nextReport = 0;
                    }
                    if (now >= nextReport) {
                        if (!notificationsEnabled(nm)) { reason = "Teste encerrado. Notificações desativadas."; break; }
                        int left = test.remainingSeconds(now);
                        String format = recorder.getChannelCount() == 2 ? "estéreo" : "mono";
                        String activity = wait ? "Android silenciou a entrada. Aguardando liberação por até 30 s"
                                : (signal ? "Sinal no microfone" : "Microfone ativo") + " · 48 kHz · " + format;
                        String message = activity + " · " + left + " s restantes";
                        main.post(() -> {
                            if (session != test) return;
                            waiting = wait;
                            secondsLeft = left;
                            state = message;
                        });
                        nextReport = now + 1000;
                        signal = false;
                    }
                    nextCheck = now + CHECK_MS;
                }

                // Keep the same input while Android supplies silence. Never fight another client.
                int n = recorder.read(buffer, 0, buffer.length, AudioRecord.READ_NON_BLOCKING);
                if (!held) {
                    for (int j = 0; j < n && !signal; j++) signal = buffer[j] != 0;
                }
                Arrays.fill(buffer, (short) 0);
                if (n == 0) SystemClock.sleep(10);
                if (n >= 0) continue;
                if (n != AudioRecord.ERROR_DEAD_OBJECT || held || session != test) { reason = READ_FAILED; break; }
                Boolean current;
                try { current = silenced(recorder); }
                catch (RuntimeException unavailable) { reason = READ_FAILED; break; }
                if (!test.retryDeadRecorder(SystemClock.elapsedRealtime(), allowed(audio), current)) {
                    reason = READ_FAILED;
                    break;
                }
                recorder.release();
                recorder = null;
                SystemClock.sleep(250);
                if (session != test || test.remainingSeconds(SystemClock.elapsedRealtime()) == 0) break;
                if (!allowed(audio) || !notificationsEnabled(nm)) { reason = BLOCKED; break; }
                recorder = openMic(AudioFormat.CHANNEL_IN_MONO, test, audio);
                nextCheck = nextReport = 0;
                signal = false;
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
            main.post(() -> { if (session == test) finishTest(result); });
        }
    }

    private void clearSession(String message) {
        session = null;
        main.removeCallbacksAndMessages(null);
        running = waiting = usingFocus = false;
        readyTicket = 0;
        secondsLeft = 0;
        state = message;
    }

    private void finishTest(String message) {
        clearSession(message);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override public void onDestroy() {
        if (session != null) clearSession("Teste encerrado.");
        super.onDestroy();
    }
}
