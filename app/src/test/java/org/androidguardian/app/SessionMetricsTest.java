package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class SessionMetricsTest {
    @Test public void countsOnlyValidNonInteractiveSamples() {
        SessionMetrics m = new SessionMetrics(1000);
        m.record(true, false, 2000);
        m.record(false, true, 62000);
        m.record(true, true, 122000);
        assertEquals(2, m.valid());
        assertEquals(1, m.unavailable());
        assertEquals(1, m.nonInteractive());
        assertEquals(121L, m.elapsedSeconds(122000));
        assertEquals(120L, m.maxObservedGapSeconds(122000));
    }
    @Test public void gapIncludesTimeWithoutAnyValidReading() {
        SessionMetrics m = new SessionMetrics(1000);
        assertEquals(600L, m.maxObservedGapSeconds(601000));
        m.record(false, false, 601000);
        assertEquals(0, m.valid());
        assertEquals(600L, m.maxObservedGapSeconds(601000));
    }
    @Test public void tracksLongestGapAndUnfinishedGap() {
        SessionMetrics m = new SessionMetrics(0);
        m.record(true, false, 1000);
        m.record(true, true, 61000);
        m.record(true, true, 361000);
        assertEquals(300L, m.maxObservedGapSeconds(421000));
        assertEquals(400L, m.maxObservedGapSeconds(761000));
        assertEquals(2, m.nonInteractive());
    }
}
