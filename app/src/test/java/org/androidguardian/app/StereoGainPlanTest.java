package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class StereoGainPlanTest {
    @Test public void threeLeftControlsAndThreeRightControlsAreGrouped() {
        StereoGainPlan p=new StereoGainPlan();
        for(int i=0;i<6;i++)assertEquals(i%2,StereoGainPlan.side(i));
        p.requestSpeaker(0,30,true);
        p.requestSpeaker(3,70,true);
        assertEquals(30,p.requested(0));assertEquals(70,p.requested(1));
        p.requestSpeaker(4,20,true);
        assertEquals(20,p.requested(0));assertEquals(70,p.requested(1));
        assertEquals(70,p.maxRequested());
    }
    @Test public void fallbackAndMasterAlwaysAdjustBothChannels() {
        StereoGainPlan p=new StereoGainPlan();
        p.requestSpeaker(5,80,false);
        assertEquals(80,p.requested(0));assertEquals(80,p.requested(1));
        p.requestAll(15);
        assertEquals(15,p.requested(0));assertEquals(15,p.requested(1));
    }
    @Test public void reducingOneSideNeverAcceleratesTheOther() {
        StereoGainPlan p=new StereoGainPlan();
        p.requestAll(50);p.confirm(20,20);
        p.requestSpeaker(0,5,true);
        assertTrue(p.hasReduction());
        assertEquals(5,p.next(0,false));assertEquals(20,p.next(1,false));
        p.confirm(5,20);assertTrue(p.pending());
        assertEquals(5,p.next(0,true));assertEquals(22,p.next(1,true));
    }
    @Test public void rapidRequestsDoNotAdvanceGainAndResetCancels() {
        StereoGainPlan p=new StereoGainPlan();
        for(int i=0;i<100;i++)p.requestSpeaker(1,i,true);
        assertEquals(0,p.next(1,false));assertEquals(2,p.next(1,true));
        p.confirm(0,2);assertEquals(4,p.next(1,true));
        p.reset();assertFalse(p.pending());assertEquals(0,p.maxRequested());
    }
    @Test public void boundsRemainWithinGainLimits() {
        StereoGainPlan p=new StereoGainPlan();
        p.requestSpeaker(0,200,true);p.requestSpeaker(1,-1,true);
        assertEquals(100,p.requested(0));assertEquals(0,p.requested(1));
        p.confirm(100,0);assertFalse(p.pending());
        p.requestAll(0);assertEquals(0,p.next(0,false));assertEquals(0,p.next(1,false));
    }
    @Test public void verifiedTargetDiffersForAsymmetricChannels() {
        assertEquals(0,AutoCarExtraGainPolicy.gain(0,602));
        assertEquals(602,AutoCarExtraGainPolicy.gain(100,602));
        assertTrue(AutoCarExtraGainPolicy.gain(20,602)<AutoCarExtraGainPolicy.gain(90,602));
        assertEquals(300,AutoCarExtraGainPolicy.gain(100,300));
    }
}
