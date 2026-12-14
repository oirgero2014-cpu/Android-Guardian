package org.androidguardian.app;

import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.Equalizer;

/** Optional gain via actual EQ bands, not a hardware volume override. */
@SuppressWarnings("deprecation")
final class AutoCarExtraGainTrial {
    private Equalizer eq;
    private Equalizer.Settings saved;
    private boolean changed;
    private int max;
    private int count;
    boolean active(){return eq!=null;}
    static boolean allowed(AudioManager audio){
        return audio!=null&&audio.getMode()==AudioManager.MODE_NORMAL
            &&AutoCarExtraGainPolicy.allowed(audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),audio.getStreamVolume(AudioManager.STREAM_MUSIC),audio.isVolumeFixed());
    }
    void start(AudioManager audio){
        if(active()||!allowed(audio))throw new IllegalStateException("Unavailable");
        try{
            eq=new Equalizer(-1,0);
            if(!eq.hasControl()||eq.getEnabled())throw new IllegalStateException("Effect occupied");
            saved=eq.getProperties();
            count=eq.getNumberOfBands();
            short[] range=eq.getBandLevelRange();
            max=Math.min(AutoCarExtraGainPolicy.MAX_GAIN_MB,range[1]);
            if(count<1||count>32||range[0]>0||max<50)throw new IllegalStateException("Effect range unavailable");
            changed=true;
            for(short i=0;i<count;i++)eq.setBandLevel(i,(short)0);
            if(eq.setEnabled(true)!=AudioEffect.SUCCESS||!valid(audio))throw new IllegalStateException("Effect unavailable");
        }catch(RuntimeException e){close();throw e;}
    }
    boolean valid(AudioManager audio){
        return eq!=null&&allowed(audio)&&eq.hasControl()&&eq.getEnabled();
    }
    int adjust(AudioManager audio,int step){
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        int target=AutoCarExtraGainPolicy.gain(step,max);
        int highest=0;
        for(short i=0;i<count;i++){
            eq.setBandLevel(i,(short)target);
            int actual=eq.getBandLevel(i);
            if(actual<0||actual>AutoCarExtraGainPolicy.MAX_GAIN_MB)throw new IllegalStateException("Unsupported gain");
            highest=Math.max(highest,actual);
        }
        if(!valid(audio))throw new IllegalStateException("Trial interrupted");
        return highest;
    }
    void close(){
        Equalizer old=eq;eq=null;
        if(old!=null){
            try{if(changed&&old.hasControl()){old.setEnabled(false);if(saved!=null)old.setProperties(saved);}}
            catch(RuntimeException ignored){}
            finally{try{old.release();}catch(RuntimeException ignored){}}
        }
        changed=false;saved=null;
    }
}
