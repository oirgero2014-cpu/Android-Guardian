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
    private final java.util.HashSet<DynamicsProcessing> ownedLimited=new java.util.HashSet<>();
    private int confirmedLeft, confirmedRight;
    private boolean global, stereo;
    boolean stereo(){return active()&&stereo;}
    int ceiling(){return limited.isEmpty()?AutoCarExtraGainPolicy.BASIC_MB:AutoCarExtraGainPolicy.MAX_GAIN_MB;}
    private static void verify(DynamicsProcessing processor,int left,int right,boolean stereo){
        if(!processor.hasControl()||!processor.getEnabled())throw new IllegalStateException();
        int count=processor.getChannelCount();
        if(count<1||(stereo&&count!=2)||(!stereo&&left!=right))throw new IllegalStateException("Channel layout changed");
        for(int i=0;i<count;i++){
            DynamicsProcessing.Limiter l=processor.getLimiterByChannelIndex(i);
            float actual=processor.getInputGainByChannelIndex(i);
            int gain=stereo&&i==1?right:left;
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
                if(!processor.hasControl()||processor.getEnabled())throw new IllegalStateException("Effect occupied");
                ownedLimited.add(processor);
                if(processor.setEnabled(true)!=AudioEffect.SUCCESS)throw new IllegalStateException();
                verify(processor,0,0,false);
            }
            stereo=!limited.isEmpty();
            for(DynamicsProcessing d:limited) if(d.getChannelCount()!=2) stereo=false;
            if(!valid(audio))throw new IllegalStateException();
            return true;
        }catch(RuntimeException failure){close();return false;}
    }
    boolean active(){return !engines.isEmpty()||!limited.isEmpty();}
    String modeLabel(){return stereo()?"Estéreo E/D · limitador":!limited.isEmpty()?"Ganho conjunto · limitador":global?"Global experimental · até +3 dB":"Por sessão · até +3 dB";}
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
        for(DynamicsProcessing d:limited)verify(d,confirmedLeft,confirmedRight,stereo);
        for(Engine e:engines){
            if(!e.effect.hasControl()||!e.effect.getEnabled())return false;
            float read=e.effect.getTargetGain();
            if(!Float.isFinite(read)||Math.abs(read-confirmedLeft)>1f)return false;
        }
        return true;
    }
    void adjust(AudioManager audio,int leftStep,int rightStep){
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        int left=AutoCarExtraGainPolicy.gain(leftStep,ceiling());
        int right=AutoCarExtraGainPolicy.gain(rightStep,ceiling());
        if(!stereo&&left!=right)throw new IllegalStateException("Independent channels unavailable");
        if(!limited.isEmpty()){
            for(DynamicsProcessing d:limited){
                if(stereo){
                    d.setInputGainByChannelIndex(0,left/100f);
                    d.setInputGainByChannelIndex(1,right/100f);
                }else d.setInputGainAllChannelsTo(left/100f);
                verify(d,left,right,stereo);
            }
        }else{
            for(Engine e:engines){
                e.effect.setTargetGain(left);
                float read=e.effect.getTargetGain();
                if(!Float.isFinite(read)||read<0||read>ceiling()||Math.abs(read-left)>1f)
                    throw new IllegalStateException("Gain not accepted");
            }
        }
        confirmedLeft=left;confirmedRight=right;
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
    }
    int confirmedLeft(){return confirmedLeft;}
    int confirmedRight(){return confirmedRight;}
    void close(){
        for(DynamicsProcessing d:limited){
            try{if(ownedLimited.contains(d)&&d.hasControl()){d.setInputGainAllChannelsTo(0f);d.setEnabled(false);}}
            catch(RuntimeException ignored){}
            finally{try{d.release();}catch(RuntimeException ignored){}}
        }
        limited.clear();ownedLimited.clear();confirmedLeft=confirmedRight=0;stereo=false;
        for(Engine e:engines){
            try{if(e.changed&&e.effect.hasControl()){e.effect.setEnabled(false);e.effect.setTargetGain(e.saved);}}
            catch(RuntimeException ignored){}
            finally{try{e.effect.release();}catch(RuntimeException ignored){}}
        }
        engines.clear();global=false;
    }
}

