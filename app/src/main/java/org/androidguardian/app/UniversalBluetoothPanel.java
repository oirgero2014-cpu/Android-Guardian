package org.androidguardian.app;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.KeyEvent;
import android.view.Gravity;
import android.widget.*;

final class UniversalBluetoothPanel extends LinearLayout {

    private final Activity host;
    private final AudioManager audio;
    private final TextView status;
    private final SeekBar volume;
    private boolean updating;

    UniversalBluetoothPanel(Activity activity) {
        super(activity);
        host = activity;
        audio = host.getSystemService(AudioManager.class);

        setOrientation(VERTICAL);
        setPadding(dp(14), dp(14), dp(14), dp(14));
        setBackground(surface());

        TextView title = label("Controle Bluetooth Universal", 21);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        label("Multimídias, rádios e caixas Bluetooth", 13);

        status = label("Controle de mídia do Android", 13);
        status.setAccessibilityLiveRegion(1);

        key(this, "Dispositivos Bluetooth", () ->
            host.startActivity(new Intent(host,
                BluetoothCenterActivity.class)));

        LinearLayout media = new LinearLayout(host);
        media.setGravity(Gravity.CENTER);
        addView(media, -1, -2);

        mediaKey(media, "⏮", "Anterior",
            AutoCarMediaKeys.Command.PREVIOUS);
        mediaKey(media, "▶", "Reproduzir",
            AutoCarMediaKeys.Command.PLAY);
        mediaKey(media, "Ⅱ", "Pausar",
            AutoCarMediaKeys.Command.PAUSE);
        mediaKey(media, "⏭", "Próxima",
            AutoCarMediaKeys.Command.NEXT);

        label("Volume de mídia", 17);
        volume = new SeekBar(host);
        volume.setContentDescription("Volume de mídia");
        addView(volume, -1, dp(56));

        volume.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                public void onStartTrackingTouch(SeekBar b) {}
                public void onStopTrackingTouch(SeekBar b) {
                    refresh();
                }
                public void onProgressChanged(
                    SeekBar b, int p, boolean user) {
                    if (user && !updating) setVolume(p);
                }
            });

        key(this, "Aumentar", () -> step(1));
        key(this, "Diminuir", () -> step(-1));
        key(this, "Mudo", this::mute);

        label("Ganho extra: use o controle protegido do AutoCAR.", 12);
        refresh();
    }

    private int dp(int n) {
        return Math.round(n *
            getResources().getDisplayMetrics().density);
    }

    private GradientDrawable surface() {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xff10291f, 0xff030b08});
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), 0xff35e88c);
        return g;
    }

    private TextView label(String value, int size) {
        TextView t = new TextView(host);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(0xffbaf8d4);
        t.setPadding(0, dp(6), 0, dp(6));
        addView(t, -1, -2);
        return t;
    }

    private Button key(LinearLayout parent,
                       String title, Runnable action) {
        Button b = new Button(host);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextColor(0xff62f3a3);
        b.setBackground(surface());
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(48));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(3), dp(4), dp(3), dp(4));
        parent.addView(b, lp);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void mediaKey(LinearLayout row, String icon,
                          String name,
                          AutoCarMediaKeys.Command command) {
        Button b = key(row, icon, () -> {
            try {
                if (audio == null) throw new IllegalStateException();
                AutoCarMediaKeys.send(command, (action, code) ->
                    audio.dispatchMediaKeyEvent(
                        new KeyEvent(action, code)));
                status.setText(name +
                    ": enviado ao player do Android.");
            } catch (RuntimeException e) {
                status.setText("Comando indisponível.");
            }
        });
        b.setContentDescription(name);
        b.setLayoutParams(new LinearLayout.LayoutParams(
            0, dp(52), 1));
    }

    private void refresh() {
        updating = true;
        try {
            int stream = AudioManager.STREAM_MUSIC;
            int min = audio.getStreamMinVolume(stream);
            int max = audio.getStreamMaxVolume(stream);
            int current = audio.getStreamVolume(stream);
            volume.setMax(Math.max(0, max - min));
            volume.setProgress(current - min);
            volume.setEnabled(!audio.isVolumeFixed() &&
                AutoCarVolumePolicy.valid(min, max, current));
            status.setText("Volume Android: " + current +
                "/" + max);
        } catch (RuntimeException e) {
            volume.setEnabled(false);
            status.setText("Volume indisponível.");
        } finally {
            updating = false;
        }
    }

    private void setVolume(int progress) {
        try {
            if (audio == null || audio.isVolumeFixed()) return;
            int stream = AudioManager.STREAM_MUSIC;
            int min = audio.getStreamMinVolume(stream);
            int max = audio.getStreamMaxVolume(stream);
            audio.setStreamVolume(stream,
                AutoCarVolumePolicy.target(min, max, progress), 0);
        } catch (RuntimeException e) {
            status.setText("Ajuste recusado pelo Android.");
        }
    }

    private void step(int delta) {
        refresh();
        if (volume.isEnabled()) {
            setVolume(volume.getProgress() + delta);
            refresh();
        }
    }

    private void mute() {
        try {
            if (audio == null || audio.isVolumeFixed()) return;
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_TOGGLE_MUTE, 0);
            refresh();
        } catch (RuntimeException e) {
            status.setText("Silenciamento indisponível.");
        }
    }
}
