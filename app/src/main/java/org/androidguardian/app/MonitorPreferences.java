package org.androidguardian.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Only explicit opt-in permits resuming after an ordinary reboot. */
final class MonitorPreferences {
    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("guardian_boot", Context.MODE_PRIVATE);
    }
    static boolean enabled(Context context) { return prefs(context).getBoolean("resume", false); }
    static boolean setEnabled(Context context, boolean enabled) {
        return prefs(context).edit().putBoolean("resume", enabled).commit();
    }
    static void recordBoot(Context context, String status) {
        android.util.Log.i("GuardianBootReceiver", status);
        prefs(context).edit().putString("lastBoot", status).apply();
    }
    static String lastBoot(Context context) {
        return prefs(context).getString("lastBoot", "Nenhuma retomada de inicialização registrada.");
    }
}
