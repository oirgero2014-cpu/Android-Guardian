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
    @Test public void classicFocusMustFinishBeforeReadiness(){
        assertTrue(RecorderPresentationPolicy.mayRequestClassicFocus(true,true,true,false));
        assertFalse(RecorderPresentationPolicy.mayRequestClassicFocus(false,true,true,false));
        assertFalse(RecorderPresentationPolicy.mayRequestClassicFocus(true,false,true,false));
        assertFalse(RecorderPresentationPolicy.mayRequestClassicFocus(true,true,false,false));
        assertFalse(RecorderPresentationPolicy.mayRequestClassicFocus(true,true,true,true));
        assertFalse(RecorderPresentationPolicy.readyAfterFocus(false,false,true));
        assertFalse(RecorderPresentationPolicy.readyAfterFocus(false,true,true));
        assertFalse(RecorderPresentationPolicy.readyAfterFocus(true,true,false));
        assertTrue(RecorderPresentationPolicy.readyAfterFocus(true,true,true));
        assertTrue(RecorderPresentationPolicy.readyAfterFocus(true,false,false));
    }
    @Test public void playRequiresAnExplicitPressAndConfirmedVisibleCapture(){
        assertTrue(RecorderPresentationPolicy.maySendPlay(true,true,true,true,true));
        assertFalse(RecorderPresentationPolicy.maySendPlay(false,true,true,true,true));
        assertFalse(RecorderPresentationPolicy.maySendPlay(true,false,true,true,true));
        assertFalse(RecorderPresentationPolicy.maySendPlay(true,true,false,true,true));
        assertFalse(RecorderPresentationPolicy.maySendPlay(true,true,true,false,true));
        assertFalse(RecorderPresentationPolicy.maySendPlay(true,true,true,true,false));
    }
    @Test public void onlyRecognizedBondedCarsCanStopTheSessionOnDisconnect(){
        assertTrue(RecorderPresentationPolicy.isBondedCar(true,false,"Car BT"));
        assertTrue(RecorderPresentationPolicy.isBondedCar(true,true,null));
        assertFalse(RecorderPresentationPolicy.isBondedCar(false,true,"Car BT"));
        assertFalse(RecorderPresentationPolicy.isBondedCar(true,false,"Living room speaker"));
        assertFalse(RecorderPresentationPolicy.isBondedCar(true,false,"Headphones"));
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
