package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class AutoCarPlayPolicyTest {
    @Test public void requiresCheckedButtonAndMatchingReadyService(){
        AutoCarPlayPolicy p=new AutoCarPlayPolicy();
        assertEquals(0,p.arm(false,100));
        assertFalse(p.take(0,300));
        long old=p.arm(true,500);
        long current=p.arm(true,700);
        assertFalse(p.take(old,800));
        assertFalse(p.take(0,900));
        assertTrue(p.take(current,1200));
        assertFalse(p.take(current,1500));
    }
    @Test public void cancelOrLateMicNeverRestartsMusic(){
        AutoCarPlayPolicy p=new AutoCarPlayPolicy();
        long id=p.arm(true,100);
        p.cancel();
        assertFalse(p.take(id,900));
        id=p.arm(true,1000);
        assertFalse(p.take(id,6000));
    }
    @Test public void startsOnceWithoutDependingOnMicSamples(){
        AutoCarPlayPolicy p=new AutoCarPlayPolicy();
        long id=p.arm(true,0);
        assertTrue(p.take(id,1));
        assertTrue(p.canSend(id,1,true,false));
        assertFalse(p.take(id,500));
        assertFalse(p.take(id,1000));
    }
    @Test public void delayedPlayerChecksForCompetingMusicCallsTimeoutAndCancellation(){
        AutoCarPlayPolicy p=new AutoCarPlayPolicy();
        long id=p.arm(true,0);
        assertTrue(p.take(id,100));
        assertFalse(p.canSend(id,200,true,true));
        assertFalse(p.canSend(id,300,false,false));
        assertFalse(p.canSend(0,400,true,false));
        assertFalse(p.canSend(id,5000,true,false));
        id=p.arm(true,6000);
        assertTrue(p.take(id,6100));
        p.cancel();
        assertFalse(p.canSend(id,6500,true,false));
    }
}
