package org.androidguardian.app;

import org.junit.Test;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Arrays;
import java.util.Set;
import static org.junit.Assert.*;

public class PermissionWatchTest {
    static final String A = "org.circleai/org.circleai.AssistantAccessibilityService";
    static final String B = "ginlemon.flowerfree/ginlemon.flowerfree.GestureService";
    static Set<String> set(String... values) { return new LinkedHashSet<>(Arrays.asList(values)); }

    @Test public void selectedDisappearsAndAlertIsDeduplicated() {
        PermissionWatch watch = new PermissionWatch();
        assertTrue(watch.accept(set(A), set(A,B)).missing.isEmpty());
        PermissionWatch.Result loss = watch.accept(set(A), set(B));
        assertTrue(loss.known);
        assertEquals(set(A), loss.newlyMissing);
        assertTrue(watch.accept(set(A), set(B)).newlyMissing.isEmpty());
    }
    @Test public void unknownDoesNotClearPreviousMissing() {
        PermissionWatch watch = new PermissionWatch();
        watch.accept(set(A), set());
        assertFalse(watch.accept(set(A), null).known);
        assertTrue(watch.accept(set(A), set()).newlyMissing.isEmpty());
        assertEquals(set(A), watch.accept(set(A), set(A)).restored);
        assertEquals(set(A), watch.accept(set(A), set()).newlyMissing);
    }
    @Test public void unselectedLossDoesNotAlert() {
        PermissionWatch watch = new PermissionWatch();
        assertTrue(watch.accept(set(A), set(A)).missing.isEmpty());
        assertTrue(watch.accept(set(), set()).newlyMissing.isEmpty());
    }
    @Test public void explicitDeselectionDoesNotClaimRecovery() {
        PermissionWatch watch = new PermissionWatch();
        watch.accept(set(A,B), set());
        PermissionWatch.Result result = watch.accept(set(B), set());
        assertEquals(set(B), result.missing);
        assertTrue(result.restored.isEmpty());
    }
    @Test public void emptyKnownIsDifferentFromUnknown() {
        PermissionWatch watch = new PermissionWatch();
        assertFalse(watch.accept(set(A), null).known);
        assertEquals(set(A), watch.accept(set(A), Collections.emptySet()).newlyMissing);
    }
    @Test public void snapshotsAreIndependent() {
        PermissionWatch watch = new PermissionWatch();
        PermissionWatch.Result first = watch.accept(set(A), set());
        watch.accept(set(A), set(A));
        assertEquals(set(A), first.missing);
    }
}
