package org.androidguardian.app;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.LinkedHashSet;
import java.util.Set;

/** A2DP/LE connection and the OS's predicted media route are independent. */
final class MediaRoutePanel extends LinearLayout {
    private final AudioManager audio;
    private final AudioAttributes music = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final GuardianCopy.Lang lang;
    private final TextView routes, volume;
    private final Runnable update = new Runnable() {
        @Override public void run() {
            if (!isShown() || getWindowVisibility() != VISIBLE) return;
            refresh();
            postDelayed(this, 2000);
        }
    };

    MediaRoutePanel(Activity owner, GuardianCopy.Lang language, int theme) {
        super(owner);
        lang = language;
        audio = owner.getSystemService(AudioManager.class);
        int accent = BluetoothPanelStyle.secondary(theme);
        setOrientation(VERTICAL);
        int padding = NxGlass.dp(owner, 14);
        setPadding(padding, padding, padding, padding);
        setBackground(BluetoothLiquidGlass.surface(owner, theme, false, true, 20));
        TextView heading = line(13, accent);
        heading.setLetterSpacing(.08f);
        heading.setAccessibilityHeading(true);
        heading.setText(lang.t("SAÍDA PREVISTA PARA MÍDIA","EXPECTED MEDIA OUTPUT","SALIDA PREVISTA DE AUDIO"));
        routes = line(19, 0xfff4fffa);
        volume = line(14, 0xffc4ded8);
        Button open = new Button(owner);
        open.setText(lang.t("Painel de áudio do Android","Android sound panel","Panel de audio de Android"));
        open.setAllCaps(false);
        open.setTextColor(0xfff4fffa);
        open.setMinHeight(NxGlass.dp(owner, 48));
        open.setBackgroundTintList(null);
        open.setBackground(NxGlass.button(owner, theme, 24));
        open.setOnClickListener(v -> {
            try {
                owner.startActivity(new Intent(Settings.Panel.ACTION_VOLUME));
            } catch (RuntimeException unavailable) {
                try { owner.startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS)); }
                catch (RuntimeException error) {
                    Toast.makeText(owner, lang.t("Painel indisponível","Panel unavailable","Panel no disponible"),Toast.LENGTH_SHORT).show();
                }
            }
        });
        LayoutParams lp = new LayoutParams(-1,-2);
        lp.topMargin = NxGlass.dp(owner, 6);
        addView(open, lp);
        refresh();
    }

    private TextView line(int size, int color) {
        TextView view = new TextView(getContext());
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, 0, 0, NxGlass.dp(getContext(), 5));
        addView(view,-1,-2);
        return view;
    }

    private String type(AudioDeviceInfo device) {
        switch (device.getType()) {
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: return "Bluetooth A2DP";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: return "Bluetooth SCO";
            case AudioDeviceInfo.TYPE_BLE_SPEAKER:
            case AudioDeviceInfo.TYPE_BLE_HEADSET:
            case AudioDeviceInfo.TYPE_BLE_BROADCAST: return "Bluetooth LE Audio";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER:
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE:
                return lang.t("Alto-falante interno","Built-in speaker","Altavoz interno");
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                return lang.t("Fones com fio","Wired headset","Auriculares con cable");
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_HEADSET: return "USB";
            case AudioDeviceInfo.TYPE_REMOTE_SUBMIX:
                return lang.t("Saída remota","Remote output","Salida remota");
            default:
                return lang.t("Saída Android","Android output","Salida de Android") + " · " + device.getType();
        }
    }

    private void refresh() {
        String unavailable = lang.t("Indisponível","Unavailable","No disponible");
        Set<String> outputs = new LinkedHashSet<>();
        try {
            if (audio != null)
                for (AudioDeviceInfo device : audio.getAudioDevicesForAttributes(music)) outputs.add(type(device));
        } catch (RuntimeException denied) { outputs.clear(); }
        String route = outputs.isEmpty() ? unavailable : String.join("  ·  ", outputs);
        if (!route.contentEquals(routes.getText())) routes.setText(route);
        String info = unavailable;
        try {
            if (audio != null) {
                int stream = AudioManager.STREAM_MUSIC;
                info = lang.t("Mídia","Media","Multimedia") + "  " + audio.getStreamVolume(stream)
                        + "/" + audio.getStreamMaxVolume(stream)
                        + (audio.isStreamMute(stream) ? lang.t("  ·  Mudo","  ·  Muted","  ·  Silenciado") : "");
            }
        } catch (RuntimeException denied) { /* The route may still be known. */ }
        if (!info.contentEquals(volume.getText())) volume.setText(info);
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(update);
        if (visibility == VISIBLE) post(update);
    }
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(update);
        super.onDetachedFromWindow();
    }
}
