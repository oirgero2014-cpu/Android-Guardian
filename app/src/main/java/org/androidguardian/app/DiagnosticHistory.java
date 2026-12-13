package org.androidguardian.app;

import android.content.Context;
import android.content.SharedPreferences;

final class DiagnosticHistory {
    private DiagnosticHistory() {}
    static synchronized void record(Context context, String source, WatchSnapshot snapshot) {
        StringBuilder broken = new StringBuilder();
        for (String component : snapshot.enabledComponents()) {
            if (snapshot.status(component) == WatchStatus.State.INTERRUPTED) {
                if (broken.length() > 0) broken.append(", ");
                broken.append(component);
            }
        }
        String entry = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())
            + " — " + source + ": " + snapshot.enabledComponents().size() + " habilitados; "
            + (broken.length() == 0 ? "nenhuma falha registrada" : "falhas: " + broken);
        recordEntry(context, entry);
    }
    static synchronized void event(Context context, String message) {
        recordEntry(context, java.text.DateFormat.getDateTimeInstance().format(new java.util.Date()) + " — " + message);
    }
    private static void recordEntry(Context context, String entry) {
        SharedPreferences prefs = context.getSharedPreferences("guardian_history", Context.MODE_PRIVATE);
        String[] lines = (entry + "\n" + prefs.getString("entries", "")).split("\n");
        StringBuilder bounded = new StringBuilder();
        for (int i = 0; i < Math.min(lines.length, 20); i++) bounded.append(lines[i]).append('\n');
        prefs.edit().putString("entries", bounded.toString()).apply();
    }
}
