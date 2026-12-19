package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MicLevelTest {
    private final MicLevel meter = new MicLevel();

    @Test public void noValueForMissingPartialOrStaleInput() {
        assertNull(meter.current(0));
        meter.accept(new short[]{200},1,0,2,48000);
        meter.accept(new short[0],0,210,2,48000);
        assertNull(meter.current(210));
        meter.accept(new short[]{1},1,220,2,48000);
        assertNotNull(meter.current(220));
        assertNull(meter.current(820));
        meter.accept(new short[]{1},1,900,1,48000);
        assertNull(meter.current(900));
    }

    @Test public void stereoPeakIncludesNegativeFullScaleAndIgnoresUnreadTail() {
        meter.accept(new short[]{0,Short.MIN_VALUE},2,10,2,48000);
        meter.accept(new short[]{1,2},2,210,2,48000);
        MicLevel.Reading reading=meter.current(210);
        assertEquals(0,reading.db,0);
        assertEquals(2,reading.channels);
        assertEquals(48000,reading.sampleRate);
        meter.accept(new short[]{0,0,Short.MAX_VALUE},2,410,2,48000);
        assertEquals(Double.NEGATIVE_INFINITY,meter.current(410).db,0);
        assertFalse(meter.current(410).detected(100));
    }

    @Test public void sensitivityChangesDetectionWithoutChangingTheMeasuredLevel() {
        short[] sample={-1024};
        meter.accept(sample,1,0,1,48000);
        meter.accept(sample,1,200,1,48000);
        MicLevel.Reading reading=meter.current(200);
        assertEquals(1,reading.channels);
        assertFalse(reading.detected(0));
        assertTrue(reading.detected(MicLevel.DEFAULT));
        assertEquals(-30.103,reading.db,.001);
        assertEquals(-12,MicLevel.threshold(-1));
        assertEquals(-72,MicLevel.threshold(101));
    }

    @Test public void aMutedOrReopenedRecorderNeverReusesItsPriorPeak() {
        meter.accept(new short[]{30000},1,0,2,48000);
        meter.accept(new short[]{30000},1,200,2,48000);
        meter.reset();
        assertNull(meter.current(200));
        meter.accept(new short[]{0},1,201,1,48000);
        meter.accept(new short[]{0},1,401,1,48000);
        assertFalse(meter.current(401).detected(100));
    }
}
