package org.androidguardian.app;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import java.text.DateFormat;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

/** Two local snapshots of public audio indicators; never accesses the microphone or changes routing. */
final class AudioDiagnostics {
    private static final String PREFS = "guardian_audio_comparison_v2";
    static String capture(Context context) {
        String time = DateFormat.getDateTimeInstance().format(new Date());
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (audio == null) return time + "\nServiço de áudio indisponível.";
        StringBuilder result = new StringBuilder(time);
        try { result.append("\nModo: ").append(mode(audio.getMode())); }
        catch (RuntimeException ignored) { result.append("\nModo: indisponível"); }
        try { result.append("\nMúsica ativa segundo Android: ").append(audio.isMusicActive() ? "sim" : "não"); }
        catch (RuntimeException ignored) { result.append("\nMúsica ativa: indisponível"); }
        try {
            result.append("\nVolume de mídia: ").append(audio.getStreamVolume(AudioManager.STREAM_MUSIC))
                .append("/").append(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
                .append(" · mudo: ").append(audio.isStreamMute(AudioManager.STREAM_MUSIC) ? "sim" : "não");
        } catch (RuntimeException ignored) { result.append("\nVolume/mudo: indisponível"); }
        try {
            AudioAttributes media=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            Set<String> routes=new LinkedHashSet<>();
            for(AudioDeviceInfo output:audio.getAudioDevicesForAttributes(media))routes.add(type(output.getType()));
            result.append("\nSaída prevista para mídia (API): ")
                .append(routes.isEmpty()?"não informada":android.text.TextUtils.join(", ",routes));
        } catch(RuntimeException ignored){result.append("\nSaída prevista para mídia: indisponível");}
        try {
            AudioDeviceInfo communication = audio.getCommunicationDevice();
            result.append("\nSaída de comunicação selecionada: ")
                .append(communication == null ? "não informada" : type(communication.getType()));
        } catch (RuntimeException ignored) { result.append("\nSaída de comunicação: indisponível"); }
        try {
            Set<String> outputs = new LinkedHashSet<>();
            for (AudioDeviceInfo output : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
                outputs.add(type(output.getType()));
            result.append("\nTipos de saída disponíveis: ")
                .append(outputs.isEmpty() ? "nenhum informado" : android.text.TextUtils.join(", ", outputs));
        } catch (RuntimeException ignored) { result.append("\nSaídas disponíveis: indisponíveis"); }
        return result.toString();
    }

    static void save(Context context, boolean soundPresent, String snapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(soundPresent ? "b" : "a", snapshot).apply();
    }
    static String report(Context context) {
        android.content.SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return "A — Android Auto conectado, som mudo\n" + p.getString("a", "Ainda não capturado.")
            + "\n\nB — Android Auto conectado, som presente\n" + p.getString("b", "Ainda não capturado.")
            + "\n\nAs condições A e B são informadas pelo usuário. Os indicadores são locais, não comprovam a saída de mídia efetiva do Android Auto e não identificam quem possui o foco de áudio. Este diagnóstico não acessa o microfone nem altera a rota.";
    }
    static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }
    private static String mode(int mode) {
        switch (mode) {
            case AudioManager.MODE_NORMAL: return "normal";
            case AudioManager.MODE_RINGTONE: return "toque";
            case AudioManager.MODE_IN_CALL: return "chamada";
            case AudioManager.MODE_IN_COMMUNICATION: return "comunicação";
            default: return "outro (" + mode + ")";
        }
    }
    private static String type(int type) {
        switch (type) {
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return "alto-falante interno";
            case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE: return "auricular interno";
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: return "Bluetooth A2DP";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: return "Bluetooth SCO";
            case AudioDeviceInfo.TYPE_BLE_HEADSET: return "Bluetooth LE headset";
            case AudioDeviceInfo.TYPE_BLE_SPEAKER: return "Bluetooth LE alto-falante";
            case AudioDeviceInfo.TYPE_USB_DEVICE: return "USB";
            case AudioDeviceInfo.TYPE_USB_HEADSET: return "headset USB";
            case AudioDeviceInfo.TYPE_WIRED_HEADPHONES: return "fones com fio";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return "headset com fio";
            case AudioDeviceInfo.TYPE_BUS: return "barramento de áudio";
            case AudioDeviceInfo.TYPE_REMOTE_SUBMIX: return "saída remota";
            default: return "tipo " + type;
        }
    }
}
