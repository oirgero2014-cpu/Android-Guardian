package org.androidguardian.app;

/** Conservative foreground trial only: never changes the Android media limit. */
final class AutoCarExtraGainPolicy {
    static final int MAX_STEP=3; // 0.5 dB per step, up to +1.5 dB requested.
    private AutoCarExtraGainPolicy(){}
    static boolean allowed(int min,int max,int current,boolean fixed){
        return !fixed&&AutoCarVolumePolicy.valid(min,max,current)&&current>min
            && 2L*(current-min)<=max-min;
    }
    static int gain(int step,int maxBandGain){
        return Math.max(0,Math.min(maxBandGain,50*AutoCarEqPolicy.clamp(step,0,MAX_STEP)));
    }
}
