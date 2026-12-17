package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.AutoCarMicPolicy.State.*;

public class AutoCarMicPolicyTest {
    private final AutoCarMicPolicy policy = new AutoCarMicPolicy();

    @Test public void briefSilenceDuringPlaybackDoesNotEndOrReopenTheSession() {
        assertEquals(ACTIVE, policy.check(0, true, false));
        assertEquals(WAITING, policy.check(17_000, true, true));
        assertEquals(WAITING, policy.check(17_107, true, null));
        assertFalse(policy.retryDeadRecorder(17_250, true, null));
        assertEquals(ACTIVE, policy.check(18_000, true, false));
    }
    @Test public void initiallyUnconfirmedInputMustNotBeReportedAsActive() {
        assertEquals(WAITING, policy.check(0, true, null));
        assertFalse(policy.retryDeadRecorder(100, true, null));
        assertEquals(ACTIVE, policy.check(1000, true, false));
    }
    @Test public void continuousSilenceExpiresEvenIfConfigurationIsLost() {
        assertEquals(WAITING, policy.check(100, true, true));
        assertEquals(WAITING, policy.check(30_099, true, true));
        assertEquals(TIMED_OUT, policy.check(30_100, true, null));
    }
    @Test public void callOrPrivacyBlockWinsEvenDuringWaitOrRetry() {
        assertEquals(WAITING, policy.check(0, true, true));
        assertEquals(BLOCKED, policy.check(250, false, false));
        assertFalse(policy.retryDeadRecorder(500, false, null));
        AutoCarMicPolicy other = new AutoCarMicPolicy();
        assertEquals(ACTIVE, other.check(0, true, false));
        assertTrue(other.retryDeadRecorder(100, true, null));
        assertEquals(BLOCKED, other.check(350, false, null));
    }
    @Test public void retriesAreBoundedAcrossTheEntireSession() {
        assertEquals(ACTIVE, policy.check(0, true, false));
        assertTrue(policy.retryDeadRecorder(50, true, null));
        assertTrue(policy.retryDeadRecorder(5000, true, false));
        assertFalse(policy.retryDeadRecorder(20_000, true, false));
    }
    @Test public void manualSessionHasNoFixedThirtyMinuteStop() {
        assertEquals(ACTIVE, policy.check(0, true, false));
        assertEquals(ACTIVE, policy.check(1_800_000, true, false));
        assertEquals(ACTIVE, policy.check(7_200_000, true, false));
        assertEquals(BLOCKED, policy.check(7_200_001, false, false));
    }
}
