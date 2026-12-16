package org.androidguardian.app;

import java.util.Collections;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class AccessibilityProtectionTest {
    private static final String A = "example.a/example.a.Service", B = "example.b/example.b.Service";
    private static final Set<String> WATCH = Collections.singleton(A), BOTH = Set.of(A, B), NONE = Collections.emptySet();

    @Test public void masterOffIsDetectedEvenWhenConfiguredListStillContainsService() {
        PermissionWatch p = new PermissionWatch();
        assertTrue(p.accept(WATCH, WATCH, true).missing.isEmpty());
        assertEquals(WATCH, p.accept(WATCH, WATCH, false).newlyMissing);
        assertTrue(p.accept(WATCH, WATCH, false).newlyMissing.isEmpty());
        assertEquals(WATCH, p.accept(WATCH, WATCH, true).restored);
    }
    @Test public void unknownSettingDoesNotClaimLossOrRecovery() {
        PermissionWatch p = new PermissionWatch();
        assertFalse(p.accept(WATCH, null, null).known);
        assertEquals(WATCH, p.accept(WATCH, null, false).newlyMissing);
        assertFalse(p.accept(WATCH, null, true).known);
        assertEquals(WATCH, p.accept(WATCH, WATCH, true).restored);
    }
    @Test public void apiPresenceNeedsBaselineAndThirtySeconds() {
        ServicePresenceWatch p = new ServicePresenceWatch();
        assertTrue(p.accept(WATCH, BOTH, NONE, 0).missing.isEmpty());
        assertTrue(p.accept(WATCH, BOTH, NONE, 40_000).missing.isEmpty());
        p.accept(WATCH, BOTH, BOTH, 41_000);
        p.accept(WATCH, BOTH, NONE, 42_000);
        assertTrue(p.accept(WATCH, BOTH, NONE, 71_999).missing.isEmpty());
        assertEquals(WATCH, p.accept(WATCH, BOTH, NONE, 72_000).newlyMissing);
        assertFalse(p.accept(WATCH, BOTH, NONE, 90_000).changed);
        assertEquals(WATCH, p.accept(WATCH, BOTH, WATCH, 95_000).reappeared);
    }
    @Test public void unknownReadingInterruptsConfirmationAndDoesNotClearAlert() {
        ServicePresenceWatch p = new ServicePresenceWatch();
        p.accept(WATCH, WATCH, WATCH, 0);
        p.accept(WATCH, WATCH, NONE, 1_000);
        p.accept(WATCH, WATCH, null, 25_000);
        assertTrue(p.accept(WATCH, WATCH, NONE, 40_000).missing.isEmpty());
        assertEquals(WATCH, p.accept(WATCH, WATCH, NONE, 70_000).newlyMissing);
        assertEquals(WATCH, p.accept(WATCH, null, null, 80_000).missing);
        assertEquals(WATCH, p.accept(WATCH, WATCH, WATCH, 81_000).reappeared);
    }
    @Test public void disablingOrUnselectingClearsHintWithoutClaimingRecovery() {
        ServicePresenceWatch p = new ServicePresenceWatch();
        p.accept(WATCH, BOTH, BOTH, 0);
        p.accept(WATCH, BOTH, NONE, 1_000);
        p.accept(WATCH, BOTH, NONE, 31_000);
        ServicePresenceWatch.Result disabled = p.accept(WATCH, NONE, NONE, 32_000);
        assertTrue(disabled.changed);
        assertTrue(disabled.missing.isEmpty());
        assertTrue(disabled.reappeared.isEmpty());
        p.accept(WATCH, BOTH, BOTH, 33_000);
        p.accept(WATCH, BOTH, NONE, 34_000);
        p.accept(WATCH, BOTH, NONE, 64_000);
        assertTrue(p.accept(NONE, BOTH, NONE, 65_000).missing.isEmpty());
    }
}
