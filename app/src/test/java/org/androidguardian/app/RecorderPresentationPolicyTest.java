package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class RecorderPresentationPolicyTest {
    @Test public void explicitRequestAndVisibleFocusAreRequired(){
        assertTrue(RecorderPresentationPolicy.mayStart(true,true,true,false,false));
        assertFalse(RecorderPresentationPolicy.mayStart(false,true,true,false,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,false,true,false,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,false,false,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,true,true,false));
        assertFalse(RecorderPresentationPolicy.mayStart(true,true,true,false,true));
    }
    @Test public void minimizingRequiresConfirmedCapture(){
        assertTrue(RecorderPresentationPolicy.mayMinimize(true,true));
        assertFalse(RecorderPresentationPolicy.mayMinimize(true,false));
        assertFalse(RecorderPresentationPolicy.mayMinimize(false,false));
        assertFalse(RecorderPresentationPolicy.mayMinimize(false,true));
    }
    @Test public void clockTracksElapsedSessionWithoutARecordingFile(){
        assertEquals("00:00:00",RecorderPresentationPolicy.clock(99999,-1,false));
        assertEquals("00:00:00",RecorderPresentationPolicy.clock(1000,1000,true));
        assertEquals("00:01:05",RecorderPresentationPolicy.clock(66000,1000,true));
        assertEquals("01:00:01",RecorderPresentationPolicy.clock(3602000,1000,true));
        assertEquals("00:00:00",RecorderPresentationPolicy.clock(1000,2000,true));
        assertEquals("00:00:00",RecorderPresentationPolicy.clock(66000,1000,false));
    }
    @Test public void cancelStopsNewSessionButManualMinimizeAndRecreationDoNot(){
        assertTrue(RecorderPresentationPolicy.stopOnExit(true,true,false));
        assertFalse(RecorderPresentationPolicy.stopOnExit(true,true,true));
        assertFalse(RecorderPresentationPolicy.stopOnExit(false,true,false));
        assertFalse(RecorderPresentationPolicy.stopOnExit(true,false,false));
    }
}
