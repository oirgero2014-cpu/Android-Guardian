package org.androidguardian.app;

import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.LoudnessEnhancer;
import java.util.ArrayList;
import android.media.audiofx.DynamicsProcessing;

/** Real platform amplification target, never changes the hardware/system media limit. */
final class AutoCarExtraGainTrial {
    private static final class Engine {
        final LoudnessEnhancer effect;
        int saved;
        boolean changed;
        Engine(int session){effect=new LoudnessEnhancer(session);}
    }
    private final ArrayList<Engine> engines=new ArrayList<>();
    private final ArrayList<DynamicsProcessing> limited=new ArrayList<>();
    private int confirmedGain;
    private boolean global;
    int ceiling(){return limited.isEmpty()?AutoCarExtraGainPolicy.BASIC_MB:AutoCarExtraGainPolicy.MAX_GAIN_MB;}
    private static void verify(DynamicsProcessing processor,int gain){
        if(!processor.hasControl()||!processor.getEnabled())throw new IllegalStateException();
        int count=processor.getChannelCount();
        if(count<1)throw new IllegalStateException();
        for(int i=0;i<count;i++){
            DynamicsProcessing.Limiter l=processor.getLimiterByChannelIndex(i);
            float actual=processor.getInputGainByChannelIndex(i);
            if(!l.isInUse()||!l.isEnabled()||!(l.getThreshold()<=-1f)||!(l.getRatio()>=19f)
                ||!(l.getPostGain()<=0f)||!Float.isFinite(actual)||Math.abs(actual*100-gain)>1f)
                throw new IllegalStateException("Limiter or gain rejected");
        }
    }
    private boolean startLimited(AudioManager audio,int[] sessions){
        try{
            for(int id:sessions){
                DynamicsProcessing.Config config=new DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,2,
                    false,0,false,0,false,0,true)
                    .setInputGainAllChannelsTo(0f)
                    .setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(
                        true,true,0,1f,100f,20f,-1.5f,0f)).build();
                DynamicsProcessing processor=new DynamicsProcessing(-1,id,config);
                limited.add(processor);
                if(!processor.hasControl()||processor.getEnabled()
                    ||processor.setEnabled(true)!=AudioEffect.SUCCESS)throw new IllegalStateException();
                verify(processor,0);
            }
            if(!valid(audio))throw new IllegalStateException();
            return true;
        }catch(RuntimeException failure){close();return false;}
    }
    boolean active(){return !engines.isEmpty()||!limited.isEmpty();}
    String modeLabel(){return !limited.isEmpty()?"Limitador · até +6,02 dB":global?"Global experimental · até +3 dB":"Por sessão · até +3 dB";}
    static boolean allowed(AudioManager audio){
        return audio!=null&&audio.isMusicActive()&&audio.getMode()==AudioManager.MODE_NORMAL
            &&AutoCarExtraGainPolicy.allowed(audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),audio.getStreamVolume(AudioManager.STREAM_MUSIC),audio.isVolumeFixed());
    }
    void start(AudioManager audio,int[] sessions){
        if(active()||!allowed(audio))throw new IllegalStateException("Unavailable");
        if(sessions==null||sessions.length>AutoCarMediaSessionSelector.MAX_SESSIONS)throw new IllegalStateException("Invalid sessions");
        global=sessions.length==0;
        if(!global){
            java.util.HashSet<Integer> ids=new java.util.HashSet<>();
            for(int id:sessions)if(id<=0||!ids.add(id))throw new IllegalStateException("Invalid session");
            if(startLimited(audio,sessions))return;
        }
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
        for(DynamicsProcessing d:limited)verify(d,confirmedGain);
        for(Engine e:engines){
            if(!e.effect.hasControl()||!e.effect.getEnabled())return false;
            float read=e.effect.getTargetGain();
            if(!Float.isFinite(read)||Math.abs(read-confirmedGain)>1f)return false;
        }
        return true;
    }
    int adjust(AudioManager audio,int step){
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        int target=AutoCarExtraGainPolicy.gain(step,ceiling());
        if(!limited.isEmpty()){
            for(DynamicsProcessing d:limited){
                d.setInputGainAllChannelsTo(target/100f);
                verify(d,target);
            }
            confirmedGain=target;
            return target;
        }
        int highest=0;
        for(Engine e:engines){
            e.effect.setTargetGain(target);
            float read=e.effect.getTargetGain();
            if(!Float.isFinite(read)||read<0||read>ceiling()||Math.abs(read-target)>1f)
                throw new IllegalStateException("Gain not accepted");
            highest=Math.max(highest,Math.round(read));
        }
        confirmedGain=target;
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        return highest;
    }
    void close(){
        for(DynamicsProcessing d:limited){
            try{if(d.hasControl()){d.setInputGainAllChannelsTo(0f);d.setEnabled(false);}}
            catch(RuntimeException ignored){}
            finally{try{d.release();}catch(RuntimeException ignored){}}
        }
        limited.clear();confirmedGain=0;
        for(Engine e:engines){
            try{if(e.changed&&e.effect.hasControl()){e.effect.setEnabled(false);e.effect.setTargetGain(e.saved);}}
            catch(RuntimeException ignored){}
            finally{try{e.effect.release();}catch(RuntimeException ignored){}}
        }
        engines.clear();global=false;
    }
}

