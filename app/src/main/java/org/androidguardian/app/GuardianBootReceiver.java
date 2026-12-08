package org.androidguardian.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

/** Handles ordinary BOOT_COMPLETED after unlock; never bypasses a force stop. */
public final class GuardianBootReceiver extends BroadcastReceiver {
    private static final String CHANNEL = "guardian_boot_status";
    static final int STATUS_ID = 303;
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        BootResumePolicy.Decision decision = BootResumePolicy.decide(true, MonitorPreferences.choice(context));
        if (decision != BootResumePolicy.Decision.RESUME) {
            MonitorPreferences.recordBoot(context, decision == BootResumePolicy.Decision.NOT_CONFIGURED
                ? "Inicialização recebida: retomada ainda não configurada."
                : "Inicialização recebida: retomada desativada pelo usuário.");
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                || manager == null || !manager.areNotificationsEnabled()) {
            MonitorPreferences.recordBoot(context, "Retomada não iniciada: notificações desativadas.");
            return;
        }
        try {
            MonitorPreferences.recordBoot(context, "Inicialização recebida: solicitando retomada.");
            context.startForegroundService(new Intent(context, GuardianMonitorService.class)
                    .setAction(GuardianMonitorService.BOOT));
        } catch (RuntimeException error) {
            reportFailure(context, "Android não permitiu retomar o monitor (" + error.getClass().getSimpleName() + ").");
        }
    }
    static void reportFailure(Context context, String reason) {
        MonitorPreferences.recordBoot(context, reason);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED || !manager.areNotificationsEnabled()) return;
        try {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Retomada do Guardian", NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent open = PendingIntent.getActivity(context, 3, new Intent(context, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            manager.notify(STATUS_ID, new Notification.Builder(context, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("Guardian: monitor não retomado")
                    .setContentText(reason).setStyle(new Notification.BigTextStyle().bigText(reason))
                    .setContentIntent(open).setAutoCancel(true).build());
        } catch (RuntimeException ignored) { /* Persisted status remains available in the app. */ }
    }
}
