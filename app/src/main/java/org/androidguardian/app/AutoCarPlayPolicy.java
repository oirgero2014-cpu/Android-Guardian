package org.androidguardian.app;

/** One short-lived join between the green button and its own microphone service. */
final class AutoCarPlayPolicy {
    private static final java.util.concurrent.atomic.AtomicLong sequence=new java.util.concurrent.atomic.AtomicLong();
    private long pending,dispatched,deadline;
    long arm(boolean checked,long now){
        dispatched=0;
        pending=checked?sequence.incrementAndGet():0L;
        deadline=now+5000;
        return pending;
    }
    boolean waiting(){return pending!=0;}
    boolean keepSessionOnTimeout(boolean running,long ticket){
        return running && waiting() && pending==ticket;
    }
    boolean expired(long now){return waiting()&&now>=deadline;}
    void cancel(){pending=dispatched=0;}
    boolean take(long ready,long now){
        if(now>=deadline)cancel();
        if(pending==0||pending!=ready)return false;
        dispatched=pending;
        pending=0;
        return true;
    }
    // A direct player may respond asynchronously. Recheck the original tap at dispatch time.
    boolean canSend(long ready,long now,boolean available,boolean playing){
        return dispatched!=0 && dispatched==ready && now<deadline && available && !playing;
    }
}
