package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BoosterStageTest {
    private static final class FakeOutput implements BoosterStage.Output {
        int left, right, enables, releases;
        boolean on, ignoreWrite, loseControl, throwOnRelease;
        boolean checkedBeforeStart;
        String events = "";

        public void check(int l, int r, boolean enabled) {
            if (loseControl || on != enabled || left != l || right != r)
                throw new IllegalStateException("Readback mismatch");
            if (!on && (left > 0 || right > 0)) checkedBeforeStart = true;
        }
        public void write(int l, int r) {
            events += "write ";
            if (!ignoreWrite) { left = l; right = r; }
        }
        public void enable(boolean enabled) {
            if (enabled) {
                assertTrue(checkedBeforeStart);
                enables++;
            }
            on = enabled;
            events += enabled ? "on " : "off ";
        }
        public void release() {
            releases++;
            on = false;
            if (throwOnRelease) throw new IllegalStateException("Already gone");
        }
    }

    private BoosterStage stage(FakeOutput... effects) { return new BoosterStage(effects); }

    @Test public void zeroIsTrueBypassAndPositiveGainIsVerifiedBeforeEnable() {
        FakeOutput out = new FakeOutput();
        BoosterStage stage = stage(out);
        stage.check();
        stage.set(0, 0);
        assertFalse(out.on);
        stage.set(12, 15);
        stage.set(20, 30);
        assertTrue(out.on);
        assertEquals(1, out.enables);
        assertEquals(20, stage.left());
        assertEquals(30, stage.right());
        stage.set(0, 0);
        assertFalse(out.on);
        assertEquals("write on write off write ", out.events);
        stage.set(0, 15);
        assertEquals(2, out.enables);
        stage.close();
        assertFalse(out.on);
    }

    @Test public void ignoredWriteReleasesEverySessionAndNeverReportsSuccess() {
        FakeOutput first = new FakeOutput(), second = new FakeOutput();
        second.ignoreWrite = true;
        BoosterStage stage = stage(first, second);
        assertThrows(IllegalStateException.class, () -> stage.set(20, 20));
        assertFalse(first.on);
        assertEquals(0, second.enables);
        assertEquals(1, first.releases);
        assertEquals(1, second.releases);
        assertEquals(0, stage.left());
        assertThrows(IllegalStateException.class, stage::check);
    }

    @Test public void controlLossOrExternalChangeCancelsTheWholeChain() {
        FakeOutput first = new FakeOutput(), second = new FakeOutput();
        BoosterStage stage = stage(first, second);
        stage.set(20, 20);
        first.loseControl = true;
        first.throwOnRelease = true;
        assertThrows(IllegalStateException.class, () -> stage.set(30, 30));
        stage.close();
        assertEquals(1, first.releases);
        assertEquals(1, second.releases);
        assertFalse(second.on);
        assertEquals(0, stage.right());
    }

    @Test public void actualStepsAreBoundedAndFollowBothSpeakerGroups() {
        FakeOutput out = new FakeOutput();
        BoosterStage stage = stage(out);
        StereoGainPlan plan = new StereoGainPlan();
        plan.requestSpeaker(4, 50, true);
        plan.requestSpeaker(1, 100, true);
        int ticks = 0;
        while (plan.pending()) {
            int left = plan.next(0, true), right = plan.next(1, true);
            stage.set(AutoCarExtraGainPolicy.gain(left, 602), AutoCarExtraGainPolicy.gain(right, 602));
            plan.confirm(left, right);
            assertTrue(++ticks <= 50);
        }
        assertEquals(50, ticks);
        assertEquals(352, out.left);
        assertEquals(602, out.right);
        assertEquals(1, out.enables);
        plan.requestAll(0);
        stage.set(plan.next(0, false), plan.next(1, false));
        assertFalse(out.on);
    }

    @Test public void excessiveOrNegativeGainNeverReachesEffect() {
        for (int invalid : new int[]{-1,603,Integer.MAX_VALUE}) {
            FakeOutput out = new FakeOutput();
            BoosterStage stage = stage(out);
            assertThrows(IllegalArgumentException.class, () -> stage.set(0, invalid));
            assertEquals("", out.events);
            assertEquals(1, out.releases);
        }
    }
}
