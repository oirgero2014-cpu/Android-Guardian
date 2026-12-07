package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MonitorStateTest {
    private static final String GATOR="com.mitigator.gator/com.mitigator.gator.automation.AutomationService";
    private static WatchSnapshot sample(boolean failed) {
        return WatchSnapshot.parse("Enabled services:{{"+GATOR+"}}\nBinding services:{}\nCrashed services:"+
            (failed?"{{"+GATOR+"}}":"{}")+"\n");
    }
    @Test public void newFailureAlertsOnceAndCanRecurAfterClear() {
        MonitorState state=new MonitorState();
        assertTrue(state.accept(sample(false)).newlyFailed.isEmpty());
        assertTrue(state.accept(sample(true)).newlyFailed.contains(GATOR));
        assertFalse(state.accept(sample(true)).changed);
        assertTrue(state.accept(sample(true)).newlyFailed.isEmpty());
        assertTrue(state.accept(sample(false)).changed);
        assertTrue(state.accept(sample(true)).newlyFailed.contains(GATOR));
    }
    @Test public void unknownNeverClearsKnownFailure() {
        MonitorState state=new MonitorState();
        state.accept(sample(true));
        assertFalse(state.accept(WatchSnapshot.parse("")).known);
        assertTrue(state.accept(sample(true)).newlyFailed.isEmpty());
    }
    @Test public void initialFailureAlerts() {
        assertTrue(new MonitorState().accept(sample(true)).newlyFailed.contains(GATOR));
    }
}
