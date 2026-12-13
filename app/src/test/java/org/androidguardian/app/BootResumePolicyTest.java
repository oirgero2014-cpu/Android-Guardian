package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BootResumePolicyTest {
    @Test public void distinguishesMissingConsentFromRefusal() {
        assertEquals(BootResumePolicy.Decision.NOT_CONFIGURED, BootResumePolicy.decide(true, null));
        assertEquals(BootResumePolicy.Decision.DISABLED, BootResumePolicy.decide(true, false));
        assertEquals(BootResumePolicy.Decision.RESUME, BootResumePolicy.decide(true, true));
        assertEquals(BootResumePolicy.Decision.IGNORE, BootResumePolicy.decide(false, true));
        assertEquals(BootResumePolicy.Decision.IGNORE, BootResumePolicy.decide(false, null));
    }
    @Test public void authorizationLabelsReflectAllStates() {
        assertEquals("ainda não configurada", BootResumePolicy.authorizationLabel(null));
        assertEquals("desativada", BootResumePolicy.authorizationLabel(false));
        assertEquals("autorizada", BootResumePolicy.authorizationLabel(true));
    }
    @Test public void resumesOnlyAfterBootWithExplicitConsent() {
        assertTrue(BootResumePolicy.shouldResume(true, true));
        assertFalse(BootResumePolicy.shouldResume(true, false));
        assertFalse(BootResumePolicy.shouldResume(false, true));
        assertFalse(BootResumePolicy.shouldResume(false, false));
    }
}
