package org.androidguardian.app;

/** Small, conservative gain curves sampled at the real engine's band centres. */
final class AutoCarEqPolicy {
    static final String[] PROFILES={"Neutro","Graves","Voz clara","Agudos","Rock","Pop","Jazz","Acústico","Clássica","Dance","Hip hop","Metal","Deep house","R&B"};
    private static final int[] HZ={31,63,125,250,500,1000,2000,4000,8000,16000};
    private static final int[][] CURVES={
        {0,0,0,0,0,0,0,0,0,0},
        {200,200,150,50,0,-100,-150,-150,-100,-50},
        {-250,-200,-150,-100,0,100,200,150,0,-50},
        {-100,-100,-50,0,0,0,50,100,200,200},
        {150,150,100,-100,-150,-50,100,150,150,100},
        {-50,0,100,150,100,100,50,0,-50,-50},
        {100,100,50,0,-50,0,50,100,100,50},
        {-100,-50,0,50,0,50,100,150,100,0},
        {50,50,0,0,-50,0,50,100,100,50},
        {150,150,100,0,-100,0,50,100,150,100},
        {200,200,150,50,-50,0,50,0,50,0},
        {100,150,100,-50,-100,0,100,150,150,100},
        {200,150,100,-50,-100,0,50,50,100,50},
        {100,150,100,50,0,0,50,50,100,50}
    };
    private AutoCarEqPolicy(){}
    static int anchorCount(){return HZ.length;}
    static int anchorHz(int index){return HZ[index];}
    static int[] profileCurve(int profile){return CURVES[clamp(profile,0,CURVES.length-1)].clone();}
    static int lower(int engineMin){return Math.max(-600,engineMin);}
    static int upper(int engineMax){return Math.min(300,engineMax);}
    static int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
    static int gain(int profile,int milliHz,int min,int max){
        return gainForCurve(profileCurve(profile),milliHz,min,max);
    }
    static int gainForCurve(int[] curve,int milliHz,int min,int max){
        if(curve.length!=HZ.length)throw new IllegalArgumentException("Invalid curve");
        double hz=Math.max(1,milliHz/1000.0);
        int desired=curve[0];
        for(int i=1;i<HZ.length;i++){
            if(hz>=HZ[i]){desired=curve[i];continue;}
            if(hz>HZ[i-1]){
                double position=Math.log(hz/HZ[i-1])/Math.log((double)HZ[i]/HZ[i-1]);
                desired=(int)Math.round(curve[i-1]+position*(curve[i]-curve[i-1]));
            }
            break;
        }
        return clamp(desired,min,max);
    }
}
