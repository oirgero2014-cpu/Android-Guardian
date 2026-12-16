package org.androidguardian.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Explicit consent is stored independently of foreground service startup. */
final class MonitorPreferences {
    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("guardian_boot", Context.MODE_PRIVATE);
    }
    static Boolean choice(Context context) {
        SharedPreferences p = prefs(context);
        return p.contains("resume") ? p.getBoolean("resume", false) : null;
    }
    static boolean enabled(Context context) { return Boolean.TRUE.equals(choice(context)); }
    static String authorization(Context context) {
        return BootResumePolicy.authorizationLabel(choice(context));
    }
    static boolean setEnabled(Context context, boolean enabled) {
        boolean saved = prefs(context).edit().putBoolean("resume", enabled).commit();
        android.util.Log.i("GuardianMonitorService", "Autorização de retomada: " + enabled + ", gravação: " + saved);
        return saved;
    }
    // Separate from the opt-in boot preference. Only the OS may restart a live session.
    static boolean sessionRequested(Context context) {
        return prefs(context).getBoolean("sessionRequested", false);
    }
    static boolean setSessionRequested(Context context, boolean requested) {
        return prefs(context).edit().putBoolean("sessionRequested", requested).commit();
    }
    private static void record(Context context, String key, String tag, String status) {
        android.util.Log.i(tag, status);
        String time = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        if (!prefs(context).edit().putString(key, time + " — " + status).commit()) {
            android.util.Log.w(tag, "Não foi possível persistir o diagnóstico.");
        }
    }
    static void recordBoot(Context context, String status) {
        record(context, "lastBoot", "GuardianBootReceiver", status);
    }
    static void recordStart(Context context, String status) {
        record(context, "lastStart", "GuardianMonitorService", status);
    }
    static String lastBoot(Context context) {
        return prefs(context).getString("lastBoot", "Nenhum evento registrado nesta instalação.");
    }
    static String lastStart(Context context) {
        return prefs(context).getString("lastStart", "Nenhuma tentativa registrada.");
    }
}
