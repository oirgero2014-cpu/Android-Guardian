package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;

/** Visible activation screen. Only the protected shell endpoint or the app can open it.
 * Starts a microphone foreground service only after a recent Ligar action or explicit local tap. */
public final class CarAudioActivationActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean auto, started;
    private TextView state;
    private Button start;
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        auto = CarAudioCommand.ACTION.equals(getIntent().getAction()) && CarAudioLaunchGate.consume();
        getIntent().setAction(null);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int margin = Math.round(24 * getResources().getDisplayMetrics().density);
        content.setPadding(margin, margin, margin, margin);
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
            view.setPadding(margin+bars.left,margin+bars.top,margin+bars.right,margin+bars.bottom);
            return insets;
        });
        TextView title = new TextView(this); title.setText("Guardian Audio"); title.setTextSize(26); content.addView(title);
        TextView info = new TextView(this);
        info.setText("Ativa uma sessão de microfone sem ler, gravar em arquivo ou transmitir voz. Teste com o carro estacionado. O indicador e a notificação ficam visíveis.");
        content.addView(info);
        state = new TextView(this); state.setText(CarAudioSessionService.status()); content.addView(state);
        start = new Button(this); start.setText("Ligar sem gravação"); start.setAllCaps(false); content.addView(start);
        start.setOnClickListener(v -> open());
        Button close = new Button(this); close.setText("Voltar"); close.setAllCaps(false); content.addView(close);
        close.setOnClickListener(v -> finish());
        setContentView(content);
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && auto && !started) { auto = false; open(); }
    }
    private void open() {
        if (started) return;
        KeyguardManager lock = getSystemService(KeyguardManager.class);
        if (lock != null && lock.isDeviceLocked()) {
            state.setText("Desbloqueie o telefone antes de ativar."); return;
        }
        if (CarAudioSessionService.engaged()) { finish(); return; }
        java.util.ArrayList<String> missing = new java.util.ArrayList<>();
        for (String permission : new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS})
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) missing.add(permission);
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]), 91); return;
        }
        NotificationManager notifications = getSystemService(NotificationManager.class);
        if (notifications == null || !notifications.areNotificationsEnabled()) {
            state.setText("Permita as notificações do Guardian."); return;
        }
        try {
            startForegroundService(new Intent(this, CarAudioSessionService.class).setAction(CarAudioSessionService.START));
            started = true; start.setEnabled(false); state.setText("Iniciando sessão sem arquivo…");
            // Keep this activity visible until the microphone service has had time to become foreground.
            handler.postDelayed(this::finish, 1500L);
        } catch (RuntimeException error) {
            CarAudioSessionService.reportStartFailure(); state.setText(CarAudioSessionService.status());
        }
    }
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 91) state.setText("Permissões verificadas. Toque em Ligar sem gravação.");
    }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy(); }
}
