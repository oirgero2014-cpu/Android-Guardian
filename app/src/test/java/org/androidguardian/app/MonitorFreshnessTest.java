package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class MonitorFreshnessTest {
    @Test public void missingOrInvalidReading() {
        assertEquals(-1L, MonitorFreshness.ageSeconds(-1L, 5000L));
        assertEquals(-1L, MonitorFreshness.ageSeconds(6000L, 5000L));
    }
    @Test public void ageIncludesElapsedTimeAndThreshold() {
        assertEquals(0L, MonitorFreshness.ageSeconds(0L, 999L));
        assertEquals(119L, MonitorFreshness.ageSeconds(1000L, 120999L));
        assertFalse(MonitorFreshness.isStale(119L));
        assertTrue(MonitorFreshness.isStale(120L));
        assertTrue(MonitorFreshness.isStale(MonitorFreshness.ageSeconds(1000L, 301000L)));
    }
}
