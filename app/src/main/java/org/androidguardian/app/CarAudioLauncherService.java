package org.androidguardian.app;

import android.os.Process;

/** Separate Shizuku UserService. No arbitrary arguments, writes, or commands exposed. */
public final class CarAudioLauncherService extends ICarAudioLauncher.Stub {
    @Override public boolean openGuardianAudio() {
        if (Process.myUid() != 2000) return false;
        java.lang.Process process = null;
        try {
            process = new ProcessBuilder(CarAudioCommand.args()).redirectErrorStream(true).start();
            // Consume output concurrently, without retaining it or logging potentially sensitive data.
            java.lang.Process running = process;
            Thread drain = new Thread(() -> {
                try (java.io.InputStream in = running.getInputStream()) {
                    byte[] buffer = new byte[1024];
                    while (in.read(buffer) >= 0) { }
                } catch (java.io.IOException ignored) { }
            }, "guardian-am-output");
            drain.setDaemon(true); drain.start();
            if (!process.waitFor(12, java.util.concurrent.TimeUnit.SECONDS)) return false;
            return process.exitValue() == 0;
        } catch (Exception ignored) { return false; }
        finally { if (process != null) process.destroy(); }
    }
    @Override public void destroy() { Process.killProcess(Process.myPid()); }
}
