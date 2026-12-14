package org.androidguardian.app;

/** Hardware media step range. Never assume arbitrary percent levels or a change to a car's own volume. */
final class AutoCarVolumePolicy {
    static boolean valid(int min,int max,int current){return min>=0&&max>min&&current>=min&&current<=max;}
    static int target(int min,int max,int progress){
        if(min<0||max<=min)throw new IllegalArgumentException("Invalid range");
        return min+Math.max(0,Math.min(max-min,progress));
    }
    static int percent(int progress,int max){
        if(max<=0)return 0;
        return Math.round(100f*Math.max(0,Math.min(max,progress))/max);
    }
    private AutoCarVolumePolicy(){}
}
