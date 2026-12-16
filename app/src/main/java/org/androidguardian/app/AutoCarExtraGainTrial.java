package org.androidguardian.app;

import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.LoudnessEnhancer;
import java.util.ArrayList;

/** Real platform amplification target, never changes the hardware/system media limit. */
final class AutoCarExtraGainTrial {
    private static final class Engine {
        final LoudnessEnhancer effect;
        int saved;
        boolean changed;
        Engine(int session){effect=new LoudnessEnhancer(session);}
    }
    private final ArrayList<Engine> engines=new ArrayList<>();
    private boolean global;
    boolean active(){return !engines.isEmpty();}
    String modeLabel(){return global?"Amplificador global experimental":"Amplificador de música por sessão";}
    static boolean allowed(AudioManager audio){
        return audio!=null&&audio.isMusicActive()&&audio.getMode()==AudioManager.MODE_NORMAL
            &&AutoCarExtraGainPolicy.allowed(audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),audio.getStreamVolume(AudioManager.STREAM_MUSIC),audio.isVolumeFixed());
    }
    void start(AudioManager audio,int[] sessions){
        if(active()||!allowed(audio))throw new IllegalStateException("Unavailable");
        if(sessions==null||sessions.length>AutoCarMediaSessionSelector.MAX_SESSIONS)throw new IllegalStateException("Invalid sessions");
        global=sessions.length==0;
        int[] targets=global?new int[]{0}:sessions;
        try{
            for(int session:targets){
                if(!global&&session<=0)throw new IllegalStateException("Invalid session");
                Engine e=new Engine(session);engines.add(e);
                if(!e.effect.hasControl()||e.effect.getEnabled())throw new IllegalStateException("Effect occupied");
                e.saved=Math.round(e.effect.getTargetGain());
                e.changed=true;
                e.effect.setTargetGain(0);
                if(e.effect.setEnabled(true)!=AudioEffect.SUCCESS||Math.round(e.effect.getTargetGain())!=0)
                    throw new IllegalStateException("Effect unavailable");
            }
            if(!valid(audio))throw new IllegalStateException("Effect unavailable");
        }catch(RuntimeException e){close();throw e;}
    }
    boolean valid(AudioManager audio){
        if(!active()||!allowed(audio))return false;
        for(Engine e:engines)if(!e.effect.hasControl()||!e.effect.getEnabled())return false;
        return true;
    }
    int adjust(AudioManager audio,int step){
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        int target=AutoCarExtraGainPolicy.gain(step,AutoCarExtraGainPolicy.MAX_GAIN_MB);
        int highest=0;
        for(Engine e:engines){
            e.effect.setTargetGain(target);
            float read=e.effect.getTargetGain();
            if(!Float.isFinite(read)||read<0||read>AutoCarExtraGainPolicy.MAX_GAIN_MB||Math.abs(read-target)>1f)
                throw new IllegalStateException("Gain not accepted");
            highest=Math.max(highest,Math.round(read));
        }
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        return highest;
    }
    void close(){
        for(Engine e:engines){
            try{if(e.changed&&e.effect.hasControl()){e.effect.setEnabled(false);e.effect.setTargetGain(e.saved);}}
            catch(RuntimeException ignored){}
            finally{try{e.effect.release();}catch(RuntimeException ignored){}}
        }
        engines.clear();global=false;
    }
}
