package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class WakeTraceTest {
    @Test public void overdueEventStartsQuery() {
        WakeTrace w=new WakeTrace(1000,1000);
        assertTrue(w.event(true,false,1000,1000,601000,60000));
        w.valid(602000);
        assertEquals(1,w.screenOn); assertEquals(1,w.triggered);
        assertEquals(600000,w.ageAtEvent); assertEquals(1000,w.delay);
    }
    @Test public void normalTickAlreadyRan() {
        WakeTrace w=new WakeTrace(0,0); w.normalAttempt();
        assertFalse(w.event(false,false,5000,5001,5002,60000));
        assertEquals(1,w.resumed); assertEquals(1,w.recent);
        assertEquals(1,w.scheduled); assertEquals(0,w.triggered);
    }
    @Test public void busyAndNoValidYet() {
        WakeTrace w=new WakeTrace(0,0); w.off();
        assertFalse(w.event(true,true,1000,-1,10000,60000));
        assertEquals(1,w.busy); assertEquals(1,w.screenOff); assertEquals(-1,w.ageAtEvent);
        w.valid(10050); w.valid(20000); assertEquals(50,w.delay);
    }
    @Test public void resumeDoesNotOverwriteScreenOnLatency() {
        WakeTrace w = new WakeTrace(0,0);
        assertTrue(w.event(true,false,0,0,600000,60000));
        assertFalse(w.event(false,true,600000,0,605000,60000));
        w.valid(606000);
        assertEquals(1000,w.delay);
        assertEquals(6000,w.screenOnDelay);
        assertEquals(6000,w.longestScreenOnDelay);
        assertEquals(1,w.screenOnReadings);
        w.valid(610000);
        assertEquals(6000,w.screenOnDelay);
        assertEquals(1,w.screenOnReadings);
    }
    @Test public void pendingWakeIsNotCountedUntilValidRead() {
        WakeTrace w = new WakeTrace(0,0);
        w.event(true,false,0,0,600000,60000);
        w.event(true,true,600000,0,660000,60000);
        assertEquals(-1,w.screenOnDelay);
        assertEquals(0,w.screenOnReadings);
        w.valid(663000);
        assertEquals(3000,w.screenOnDelay);
        assertEquals(1,w.screenOnReadings);
        assertEquals(2,w.screenOn);
        w.event(true,false,663000,663000,900000,60000);
        w.valid(905000);
        assertEquals(5000,w.longestScreenOnDelay);
        assertEquals(2,w.screenOnReadings);
    }
    @Test public void sleepEstimateUsesBothClocks() {
        WakeTrace w=new WakeTrace(1000,1000);
        assertEquals(500000,w.suspendedMillis(601000,101000));
        assertEquals(0,w.suspendedMillis(2000,2001));
    }
}
