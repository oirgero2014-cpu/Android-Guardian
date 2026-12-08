package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BootResumePolicyTest {
    @Test public void resumesOnlyAfterBootWithExplicitConsent() {
        assertTrue(BootResumePolicy.shouldResume(true, true));
        assertFalse(BootResumePolicy.shouldResume(true, false));
        assertFalse(BootResumePolicy.shouldResume(false, true));
        assertFalse(BootResumePolicy.shouldResume(false, false));
    }
}
