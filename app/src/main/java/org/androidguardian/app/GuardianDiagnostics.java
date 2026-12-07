package org.androidguardian.app;

import android.os.Process;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Shizuku UserService: only fixed, read-only diagnostics, no arbitrary command or settings writes. */
public final class GuardianDiagnostics extends IGuardianDiagnostics.Stub {
    public GuardianDiagnostics() {}
    @Override public synchronized String readAccessibility() {
        // Binder is supplied by Shizuku to the authorized client only.
        java.lang.Process p = null;
        try {
            p = new ProcessBuilder("/system/bin/dumpsys", "-t", "5", "accessibility")
                    .redirectErrorStream(true).start();
            StringBuilder selected = new StringBuilder();
            int lines = 0;
            boolean primary = false;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (++lines > 20000 || line.length() > 32768) return "";
                    String s = line.trim();
                    if (s.equals("currentUserId=0")) primary = true;
                    if (s.startsWith("Enabled services:") || s.startsWith("Binding services:")
                            || s.startsWith("Crashed services:")) {
                        selected.append(s).append('\n');
                        if (selected.length() > 65536) return "";
                    }
                    if (s.contains("DUMP TIMEOUT")) return "";
                }
            }
            if (p.waitFor() != 0 || !primary) return "";
            return selected.toString();
        } catch (Exception e) {
            return "";
        } finally {
            if (p != null) p.destroy();
        }
    }
    @Override public void destroy() { Process.killProcess(Process.myPid()); }
}
