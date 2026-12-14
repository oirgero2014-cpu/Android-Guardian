package org.androidguardian.app;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import rikka.shizuku.Shizuku;

/** A local opt-out, not a system toggle and not a permission revocation. */
final class ShizukuUsage {
    private static final String PREFS = "guardian_shizuku_usage";
    static boolean enabled(Context context) {
        // Keep the existing behavior for upgrades; Shizuku still requires its own authorization.
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("allowed", true);
    }
    static boolean setEnabled(Context context, boolean enabled) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("allowed", enabled).commit();
    }
    static State state(Context context) {
        if (!android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0))) return State.UNSUPPORTED;
        if (!enabled(context)) return State.PAUSED;
        try {
            if (!Shizuku.pingBinder()) return State.OFFLINE;
            if (Shizuku.isPreV11() || Shizuku.getVersion() < 13 || Shizuku.getUid() != 2000) return State.UNSUPPORTED;
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ? State.AUTHORIZED : State.NEEDS_PERMISSION;
        } catch (RuntimeException error) { return State.OFFLINE; }
    }
    enum State {
        PAUSED("Pausado no Guardian · funções básicas disponíveis"),
        OFFLINE("Servidor indisponível · inicie o Shizuku (sem espera por Wi-Fi no Guardian)"),
        UNSUPPORTED("Servidor ou perfil não suportado nesta versão"),
        NEEDS_PERMISSION("Conectado · autorização ainda necessária"),
        AUTHORIZED("Conectado e autorizado · conexão local Shizuku");
        final String label;
        State(String label) { this.label = label; }
    }
}
