package org.androidguardian.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import rikka.shizuku.Shizuku;

/** One bounded, user-initiated bind to Shizuku's fixed launch operation. */
final class CarAudioShellBridge implements AutoCloseable {
    private final Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
        new ComponentName("org.androidguardian.app", CarAudioLauncherService.class.getName()))
        .daemon(false).processNameSuffix("guardian_audio_launcher").version(1);
    private boolean pending, closed;
    private int generation;
    private java.util.function.Consumer<Boolean> result;
    private final Runnable timeout = () -> complete(false);
    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            if (!pending || closed) return;
            final int request = generation;
            ICarAudioLauncher remote = ICarAudioLauncher.Stub.asInterface(binder);
            worker.execute(() -> {
                boolean ok = false;
                try { if (ShizukuUsage.state(activity) == ShizukuUsage.State.AUTHORIZED)
                    ok = remote.openGuardianAudio(); } catch (Exception ignored) { }
                final boolean launched = ok;
                main.post(() -> { if (request == generation) complete(launched); });
            });
        }
        @Override public void onServiceDisconnected(ComponentName name) { if (pending) complete(false); }
    };
    CarAudioShellBridge(Activity activity) { this.activity = activity; }
    boolean pending() { return pending; }
    void start(java.util.function.Consumer<Boolean> callback) {
        if (closed || pending || ShizukuUsage.state(activity) != ShizukuUsage.State.AUTHORIZED) {
            callback.accept(false); return;
        }
        pending = true; generation++; result = callback; CarAudioLaunchGate.authorize();
        main.postDelayed(timeout, 16_000L);
        try { Shizuku.bindUserService(args, connection); }
        catch (RuntimeException ignored) { complete(false); }
    }
    private void complete(boolean success) {
        if (!pending) return;
        pending = false; generation++; main.removeCallbacks(timeout);
        if (!success) CarAudioLaunchGate.cancel();
        try { Shizuku.unbindUserService(args, connection, true); } catch (RuntimeException ignored) { }
        java.util.function.Consumer<Boolean> callback = result; result = null;
        if (!closed && callback != null) callback.accept(success);
    }
    @Override public void close() {
        closed = true; CarAudioLaunchGate.cancel(); complete(false); worker.shutdownNow();
    }
}
