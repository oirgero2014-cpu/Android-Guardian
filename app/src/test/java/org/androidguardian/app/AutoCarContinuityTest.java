package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.AutoCarMicPolicy.State.*;

public class AutoCarContinuityTest {
    @Test public void playRequiresAnActiveInputAndFirstReadInBothModes(){
        assertFalse(RecorderPresentationPolicy.inputReady(true,false,false,true));
        assertFalse(RecorderPresentationPolicy.inputReady(false,true,false,true));
        assertTrue(RecorderPresentationPolicy.inputReady(true,true,false,false));
        assertFalse(RecorderPresentationPolicy.inputReady(true,true,true,false));
        assertFalse(RecorderPresentationPolicy.inputReady(true,false,true,true));
        assertTrue(RecorderPresentationPolicy.inputReady(true,true,true,true));
    }

    @Test public void startupTimeoutNeverCutsOngoingCaptureOrReplaysAfterMute(){
        AutoCarPlayPolicy play=new AutoCarPlayPolicy();
        AutoCarMicPolicy mic=new AutoCarMicPolicy();
        long id=play.arm(true,0);
        int sends=0;
        for(long now=0;now<=125_000;now+=250){
            boolean muted=now>=6000&&now<7500;
            AutoCarMicPolicy.State state=mic.check(now,true,muted);
            assertEquals(muted?WAITING:ACTIVE,state);
            boolean ready=RecorderPresentationPolicy.inputReady(state==ACTIVE,now>0,false,true);
            if(ready&&play.waiting()&&play.take(id,now))sends++;
            assertFalse(play.expired(now));
        }
        assertEquals(1,sends);
        assertFalse(play.waiting());
        assertEquals(BLOCKED,mic.check(125_001,false,false));
    }

    @Test public void aSlowMicDoesNotGetTornDownOrCauseDelayedPlay(){
        AutoCarPlayPolicy play=new AutoCarPlayPolicy();
        long ticket=play.arm(true,0);
        assertTrue(play.expired(6000));
        assertFalse(play.keepSessionOnTimeout(false,ticket));
        assertFalse(play.keepSessionOnTimeout(true,ticket+1));
        assertTrue(play.keepSessionOnTimeout(true,ticket));
        play.cancel();
        assertFalse(play.keepSessionOnTimeout(true,ticket));
        assertFalse(play.take(ticket,6100));
        assertFalse(play.canSend(ticket,6200,true,false));
    }

    @Test public void cancellingTransportAfterPlayLeavesMicIndependent(){
        AutoCarPlayPolicy play=new AutoCarPlayPolicy();
        AutoCarMicPolicy mic=new AutoCarMicPolicy();
        long ticket=play.arm(true,0);
        assertTrue(play.take(ticket,400));
        for(long t=0;t<=125_000;t+=250){
            if(t==6000)play.cancel();
            assertEquals(ACTIVE,mic.check(t,true,false));
            assertFalse(play.waiting());
        }
        assertEquals(BLOCKED,mic.check(125_250,false,false));
    }

    @Test public void aCancelledStartCannotResumeFromAStaleService(){
        AutoCarPlayPolicy play=new AutoCarPlayPolicy();
        long stale=play.arm(true,100);
        play.cancel();
        assertFalse(play.waiting());
        assertFalse(play.take(stale,300));
        long id=play.arm(true,400);
        assertFalse(play.take(stale,500));
        assertFalse(play.expired(5399));
        assertTrue(play.expired(5400));
        assertFalse(play.take(id,5400));
        assertFalse(play.waiting());
    }

    @Test public void microphoneDisabledAndMissingWindowCannotTriggerAStart(){
        AutoCarPlayPolicy play=new AutoCarPlayPolicy();
        assertEquals(0,play.arm(false,0));
        assertFalse(play.waiting());
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,false,false,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,true,true,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,true,false,true));
    }
}
