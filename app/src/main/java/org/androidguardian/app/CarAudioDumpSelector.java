package org.androidguardian.app;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Select only bounded media-routing and audio-mode fields from dumpsys audio. */
final class CarAudioDumpSelector {
    private static final Pattern MODE=Pattern.compile("^(mMode|mActualMode|mModeOwner|mCommunicationDevice)\\s*[:=].*$");
    private static final Pattern MEDIA=Pattern.compile("^(Muted|Muted Internally|Devices|Current device|Volume|Min|Max)\\s*:.*$");
    private static final Pattern STREAM=Pattern.compile("^-\\s*STREAM_[A-Z_]+\\s*:.*$");
    private final Set<String> lines=new LinkedHashSet<>();
    private boolean music;
    private int remaining;
    void accept(String raw){
        if(raw==null || raw.length()>4096 || lines.size()>=32)return;
        String line=raw.trim();
        if(STREAM.matcher(line).matches()){
            music=line.startsWith("- STREAM_MUSIC:");
            remaining=music?35:0;
            if(music)lines.add("STREAM_MUSIC:");
            return;
        }
        if(MODE.matcher(line).matches())lines.add(limit(line));
        if(music && remaining-->0 && MEDIA.matcher(line).matches())lines.add("  "+limit(line));
        if(remaining<=0)music=false;
    }
    private static String limit(String s){
        // Avoid retaining Bluetooth addresses; keep a short excerpt of the relevant field.
        String clean=s.replaceAll("(?i)(?:[0-9a-f]{2}:){5}[0-9a-f]{2}","[endereço oculto]");
        return clean.length()>240?clean.substring(0,240)+"…":clean;
    }
    String result(){return String.join("\n",lines);}
}
