package org.androidguardian.app;

/** Bounded foreground samples. Missing samples reset the graph rather than invent readings. */
final class GuardianHealthHistory {
    private final int[] samples;
    private int size;
    GuardianHealthHistory(int capacity){samples=new int[Math.max(2,capacity)];}
    void add(Integer value){
        if(value==null||value<0||value>100){size=0;return;}
        if(size==samples.length){System.arraycopy(samples,1,samples,0,size-1);size--;}
        samples[size++]=value;
    }
    int size(){return size;}
    int at(int i){if(i<0||i>=size)throw new IndexOutOfBoundsException();return samples[i];}
}
