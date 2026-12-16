package org.androidguardian.app;

/** Requested and confirmed gain of the available Android media channels.
 * Car drawing indices are logical left/right groups, not physical speaker addresses.
 * An increase is performed only by a timer tick. A decrease never advances the other side.
 */
final class StereoGainPlan {
    private final int[] requested=new int[2], applied=new int[2];
    static int side(int speaker){
        if(speaker<0||speaker>=6)throw new IllegalArgumentException("Invalid speaker");
        return speaker%2;
    }
    private static int clamp(int step){return Math.max(0,Math.min(AutoCarExtraGainPolicy.MAX_STEP,step));}
    void requestAll(int step){requested[0]=requested[1]=clamp(step);}
    void requestSpeaker(int speaker,int step,boolean stereo){
        int channel=side(speaker);
        if(stereo)requested[channel]=clamp(step);else requestAll(step);
    }
    int requested(int channel){return requested[channel];}
    int maxRequested(){return Math.max(requested[0],requested[1]);}
    boolean hasReduction(){return requested[0]<applied[0]||requested[1]<applied[1];}
    int next(int channel,boolean timed){
        return timed?AutoCarExtraGainPolicy.next(applied[channel],requested[channel])
            :Math.min(applied[channel],requested[channel]);
    }
    void confirm(int left,int right){applied[0]=clamp(left);applied[1]=clamp(right);}
    boolean pending(){return applied[0]!=requested[0]||applied[1]!=requested[1];}
    void reset(){requested[0]=requested[1]=applied[0]=applied[1]=0;}
}
