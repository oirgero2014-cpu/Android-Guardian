package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.BoosterActivation.Action.*;

public class BoosterActivationTest {
    private final BoosterActivation gate = new BoosterActivation();

    @Test public void pendingSelectionWaitsForRecordingAndCannotFallBackToGlobal(){
        gate.request(0,2);
        gate.requireSession();
        assertEquals(WAIT,gate.poll(100,true,false));
        assertEquals(LOOK_UP,gate.poll(600,true,true));
        assertTrue(gate.sessionRequired());
        assertEquals(2,gate.consume());
        assertFalse(gate.sessionRequired());
    }

    @Test public void newRecordingDuringLookupRestrictsOnlyThatRequest(){
        gate.request(0,3);
        assertEquals(LOOK_UP,gate.poll(1,true,true));
        gate.requireSession();
        assertTrue(gate.sessionRequired());
        gate.reset();
        gate.requireSession();
        gate.request(100);
        assertFalse(gate.sessionRequired());
        assertEquals(0,gate.selected());
    }

    @Test public void musicAloneCannotActivateGain() {
        assertEquals(NONE, gate.poll(0, true, true));
        assertFalse(gate.pending());
    }

    @Test public void consentBeforePlayStartsExactlyOneLookup() {
        gate.request(10);
        assertEquals(WAIT, gate.poll(10, true, false));
        assertTrue(gate.pending());
        assertEquals(LOOK_UP, gate.poll(510, true, true));
        assertEquals(NONE, gate.poll(910, true, true));
        assertTrue(gate.pending());
        gate.reset();
        assertFalse(gate.pending());
    }

    @Test public void playingAtConsentNeedsNoExtraTap() {
        gate.request(1);
        assertEquals(LOOK_UP, gate.poll(1, true, true));
    }

    @Test public void timeoutDropsConsentEvenIfPlayArrivesLate() {
        gate.request(10);
        assertEquals(WAIT, gate.poll(10 + BoosterActivation.WAIT_MS - 1, true, false));
        assertEquals(EXPIRE, gate.poll(10 + BoosterActivation.WAIT_MS, true, true));
        assertFalse(gate.pending());
        assertEquals(NONE, gate.poll(90_000, true, true));
    }

    @Test public void cancelOrLeaveCannotRearmOnPlayback() {
        gate.request(20);
        gate.reset();
        assertEquals(NONE, gate.poll(500, true, true));
        gate.request(510);
        assertEquals(CANCEL, gate.poll(510, false, true));
        assertEquals(NONE, gate.poll(560, true, true));
    }

    @Test public void blockedRouteAbortsLookup() {
        gate.request(100);
        assertEquals(LOOK_UP, gate.poll(100, true, true));
        assertEquals(CANCEL, gate.poll(130, false, true));
        assertFalse(gate.pending());
    }

    @Test public void plusBeforeMusicAppliesOneStepToOnlyTheFirstSession() {
        gate.request(20,1);
        assertEquals(WAIT,gate.poll(21,true,false));
        assertEquals(1,gate.selected());
        assertEquals(LOOK_UP,gate.poll(40,true,true));
        assertEquals(1,gate.consume());
        assertFalse(gate.pending());
        assertEquals(0,gate.consume());
    }

    @Test public void draggingWhileWaitingCanChangeTheTargetButNotExtendConsent() {
        gate.request(0,32);
        gate.choose(105);
        assertEquals(100,gate.selected());
        gate.request(29_000,50);
        assertEquals(EXPIRE,gate.poll(30_000,true,true));
        assertEquals(0,gate.selected());
        assertEquals(0,gate.consume());
    }

    @Test public void zeroOrCancellationNeverReplaysAnOldGain() {
        gate.choose(90);
        assertEquals(0,gate.selected());
        gate.request(0,38);
        gate.reset();
        assertEquals(0,gate.selected());
        gate.request(100);
        assertEquals(LOOK_UP,gate.poll(110,true,true));
        assertEquals(0,gate.consume());
        gate.request(200,-7);
        assertEquals(0,gate.selected());
    }

    @Test public void routeChangeDuringLookupDropsSelection() {
        gate.request(0,27);
        assertEquals(LOOK_UP,gate.poll(10,true,true));
        assertEquals(CANCEL,gate.poll(15,false,true));
        assertEquals(0,gate.consume());
    }

    @Test public void preselectedGainStillRampsAndDoesNotChangeTheVolumePolicy() {
        assertTrue(AutoCarExtraGainPolicy.allowed(0,15,15,false));
        gate.request(0,40);
        assertEquals(LOOK_UP,gate.poll(1,true,true));
        StereoGainPlan plan=new StereoGainPlan();
        plan.requestAll(gate.consume());
        assertEquals(0,plan.next(0,false));
        for(int i=1;i<=20;i++){
            assertEquals(2*i,plan.next(0,true));
            plan.confirm(plan.next(0,true),plan.next(1,true));
        }
        assertFalse(plan.pending());
        assertEquals(120,AutoCarExtraGainPolicy.gain(plan.maxRequested(),300));
    }

    @Test public void lateLookupCannotEnableAudio(){
        gate.request(0,35);
        assertFalse(gate.canAttach(0));
        assertEquals(LOOK_UP,gate.poll(29_999,true,true));
        assertTrue(gate.canAttach(29_999));
        assertFalse(gate.canAttach(30_000));
        assertEquals(EXPIRE,gate.poll(30_000,true,true));
        assertEquals(0,gate.consume());
    }
    @Test public void lookupAfterCancellationCannotApplyGain(){
        gate.request(100,7);
        assertEquals(LOOK_UP,gate.poll(110,true,true));
        gate.requireSession();
        assertTrue(gate.sessionRequired());
        gate.reset();
        assertFalse(gate.canAttach(120));
        assertEquals(0,gate.consume());
    }
}
