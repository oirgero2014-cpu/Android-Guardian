package org.androidguardian.app;

/** Bounded foreground gain, independent of the Android media volume setting. */
final class AutoCarExtraGainPolicy {
    static final int MAX_STEP=100; // A continuous 0..100% selection, no coarse ten-percent steps.
    static final int MAX_GAIN_MB=602; // 20 log10(2), rounded to millibels.
    static final int BASIC_MB=300;
    static final int INTERVAL_MS=100;
    // One tick per timer callback. Drag events must never advance this clock.
    static int next(int current,int requested){
        int target=AutoCarEqPolicy.clamp(requested,0,MAX_STEP);
        return Math.min(target,AutoCarEqPolicy.clamp(current,0,MAX_STEP)+2);
    }
    // Original focus can remain held for minutes. A ready microphone and a
    // known media session may coexist without requesting or abandoning focus.
    // Never use session zero during capture or boost through the brief focus pulse.
    static boolean canApply(boolean recording,boolean ready,boolean usingFocus,
                            boolean originalFocus,boolean global){
        return !recording || (ready && !global && (!usingFocus || originalFocus));
    }
    private AutoCarExtraGainPolicy(){}
    static boolean allowed(int min,int max,int current,boolean fixed){
        return !fixed&&AutoCarVolumePolicy.valid(min,max,current);
    }
    static int gain(int step,int maxBandGain){
        int cap=Math.max(0,Math.min(MAX_GAIN_MB,maxBandGain));
        double fraction=AutoCarEqPolicy.clamp(step,0,MAX_STEP)/(double)MAX_STEP;
        if(cap<=BASIC_MB)return (int)Math.round(cap*fraction);
        // Linear amplitude: 0%, 50%, 100% extra correspond to 1x, 1.5x and 2x.
        return Math.min(cap,(int)Math.round(2000*Math.log10(1+fraction)));
    }
}

