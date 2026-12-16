package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.BoosterActivation.Action.*;

public class BoosterActivationTest {
    private final BoosterActivation gate = new BoosterActivation();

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
}
