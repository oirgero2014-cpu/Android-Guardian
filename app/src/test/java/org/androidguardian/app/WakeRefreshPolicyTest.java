package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class WakeRefreshPolicyTest {
    @Test public void longSleepAllowsCatchUp() {
        assertTrue(WakeRefreshPolicy.shouldRefresh(true,false,1000,534000,60000));
    }
    @Test public void repeatedWakeDoesNotDuplicateQuery() {
        assertFalse(WakeRefreshPolicy.shouldRefresh(true,false,534000,534001,60000));
        assertFalse(WakeRefreshPolicy.shouldRefresh(true,true,1000,534000,60000));
    }
    @Test public void inactiveNeverStartsMonitoring() {
        assertFalse(WakeRefreshPolicy.shouldRefresh(false,false,-1,534000,60000));
    }
    @Test public void exactIntervalAndClockGuard() {
        assertFalse(WakeRefreshPolicy.shouldRefresh(true,false,1000,60999,60000));
        assertTrue(WakeRefreshPolicy.shouldRefresh(true,false,1000,61000,60000));
        assertFalse(WakeRefreshPolicy.shouldRefresh(true,false,1000,500,60000));
    }
}
