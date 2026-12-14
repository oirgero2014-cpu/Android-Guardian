package org.androidguardian.app;

/** Bounded foreground gain, independent of the Android media volume setting. */
final class AutoCarExtraGainPolicy {
    static final int MAX_STEP=100; // A continuous 0..100% selection, no coarse ten-percent steps.
    static final int MAX_GAIN_MB=150; // 1.5 dB ceiling, never overrides system volume limits.
    private AutoCarExtraGainPolicy(){}
    static boolean allowed(int min,int max,int current,boolean fixed){
        return !fixed&&AutoCarVolumePolicy.valid(min,max,current);
    }
    static int gain(int step,int maxBandGain){
        int cap=Math.max(0,Math.min(MAX_GAIN_MB,maxBandGain));
        return Math.round(cap*AutoCarEqPolicy.clamp(step,0,MAX_STEP)/(float)MAX_STEP);
    }
}
