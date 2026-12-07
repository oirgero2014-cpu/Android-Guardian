package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class WatchStatusTest {
    @Test public void unknownEvidence() {
        assertEquals(WatchStatus.State.UNKNOWN, WatchStatus.classify(null,null,null,null));
        assertEquals(WatchStatus.State.ENABLED_UNVERIFIED, WatchStatus.classify(true,null,false,false));
    }
    @Test public void disabled() {
        assertEquals(WatchStatus.State.DISABLED, WatchStatus.classify(false,null,null,null));
    }
    @Test public void connected() {
        assertEquals(WatchStatus.State.CONNECTED, WatchStatus.classify(true,true,false,false));
    }
    @Test public void binding() {
        assertEquals(WatchStatus.State.BINDING, WatchStatus.classify(true,false,true,false));
    }
    @Test public void interrupted() {
        assertEquals(WatchStatus.State.INTERRUPTED, WatchStatus.classify(true,null,false,true));
    }
}
