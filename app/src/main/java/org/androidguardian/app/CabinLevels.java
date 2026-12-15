package org.androidguardian.app;

/** Speaker display only. No changes to media volume or audio routing. */
final class CabinLevels {
    private static final int[] INITIAL={75,75,65,65,80,80};
    private final int[] level=INITIAL.clone();
    boolean muted;
    private int layout;
    int layout(){return layout;}
    void selectLayout(int choice){layout=(choice>=0&&choice<3)?choice:0;}
    int stored(int i){return level[i];}
    int shown(int i){return muted?0:level[i];}
    void set(int i,int value,boolean sync){
        muted=false;
        level[i]=Math.max(0,Math.min(100,value));
        if(sync)level[i^1]=level[i];
    }
    void link(int pair){level[pair*2+1]=level[pair*2];}
    void balance(){
        for(int i=0;i<6;i+=2)level[i]=level[i+1]=(level[i]+level[i+1]+1)/2;
    }
    void reset(){
        muted=false;
        System.arraycopy(INITIAL,0,level,0,6);
    }
}
