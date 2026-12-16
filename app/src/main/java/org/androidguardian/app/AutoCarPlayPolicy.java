package org.androidguardian.app;

/** One short-lived join between the green button and its own microphone service. */
final class AutoCarPlayPolicy {
    private static final java.util.concurrent.atomic.AtomicLong sequence=new java.util.concurrent.atomic.AtomicLong();
    private long pending,deadline;
    long arm(boolean checked,long now){
        pending=checked?sequence.incrementAndGet():0L;
        deadline=now+5000;
        return pending;
    }
    void cancel(){pending=0;}
    boolean take(long ready,long now){
        if(now>=deadline)cancel();
        if(pending==0||pending!=ready)return false;
        cancel();return true;
    }
}
