package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** Replays the POCO field observations without changing any Android permissions. */
public class PocoFieldReplayTest {
    private static final String GATOR = "com.mitigator.gator/.automation.AutomationService";
    private static final String VOLUME = "com.volume_plus_plus.app/.service.VolumeKeyService";
    private static final String[] ENABLED = {
        "com.dpkay.apps.developer_options_toggler/.AppLaunchDetectorService",
        "org.circleai/org.circleai.core.accessibility.AssistantAccessibilityService",
        "com.microsoft.appmanager/com.microsoft.mmx.screenmirroringsrc.accessibility.ScreenMirroringAccessibilityService",
        "moe.shizuku.privileged.api/moe.shizuku.manager.adb.AdbPairingAccessibilityService",
        GATOR,
        "com.xiaomi.aicr/com.google.android.accessibility.selecttospeak.SelectToSpeakService",
        "ginlemon.flowerfree/ginlemon.flower.library.PanelActionService",
        VOLUME
    };
    private static Set<String> ids(String... values) {
        Set<String> set = new LinkedHashSet<>();
        for (String value : values) set.add(ServiceComponents.normalize(value));
        return set;
    }
    private static String section(String... values) {
        return values.length == 0 ? "{}" : "{{" + String.join("}, {", values) + "}}";
    }
    private static WatchSnapshot sample(String[] enabled, String[] binding, String... crashed) {
        return WatchSnapshot.parse("User state[\n"
            + "     Bound services:{Service[label=Ligar ao Windows, feedbackType[]],\n"
            + "                     Service[label=Painel do Volume++, feedbackType[]]}\n"
            + "     Enabled services:" + section(enabled) + "\n"
            + "     Binding services:" + section(binding) + "\n"
            + "     Crashed services:" + section(crashed) + "\n"
            + "     Client list info:{}\n");
    }

    @Test public void observedGatorFailureAndRecovery() {
        MonitorState state = new MonitorState();
        WatchSnapshot failed = sample(ENABLED, new String[0], GATOR);
        assertTrue(failed.isComplete());
        assertEquals(8, failed.enabledComponents().size());
        assertEquals(WatchStatus.State.INTERRUPTED, failed.status(GATOR, true));
        assertEquals(ids(GATOR), state.accept(failed).newlyFailed);
        assertFalse(state.accept(failed).changed);
        WatchSnapshot healthy = sample(ENABLED, new String[0]);
        MonitorState.Result result = state.accept(healthy);
        assertTrue(result.changed);
        assertTrue(result.failures.isEmpty());
        assertEquals(WatchStatus.State.ENABLED_UNVERIFIED, healthy.status(GATOR));
        assertEquals(ids(GATOR), state.accept(failed).newlyFailed);
    }

    @Test public void simulatedTenMinuteStableMonitor() {
        MonitorState state = new MonitorState();
        for (int minute = 0; minute <= 10; minute++) {
            MonitorState.Result result = state.accept(sample(ENABLED, new String[0]));
            assertTrue(result.known);
            assertEquals(minute == 0, result.changed);
            assertTrue(result.newlyFailed.isEmpty());
            assertTrue(result.failures.isEmpty());
        }
    }

    @Test public void overlappingFailuresAndUnknownSamples() {
        MonitorState state = new MonitorState();
        state.accept(sample(ENABLED, new String[0]));
        assertEquals(ids(GATOR), state.accept(sample(ENABLED, new String[0], GATOR)).newlyFailed);
        assertFalse(state.accept(WatchSnapshot.parse("Enabled services:{}\n")).known);
        assertEquals(ids(VOLUME), state.accept(sample(ENABLED, new String[0], VOLUME, GATOR)).newlyFailed);
        assertEquals(ids(GATOR, VOLUME), state.accept(sample(ENABLED, new String[0], GATOR, VOLUME)).failures);
        assertTrue(state.accept(sample(ENABLED, new String[0], VOLUME)).newlyFailed.isEmpty());
        assertEquals(ids(GATOR), state.accept(sample(ENABLED, new String[0], VOLUME, GATOR)).newlyFailed);
    }

    @Test public void disabledServiceIsNotFailureEvenIfCrashRecordRemains() {
        MonitorState state = new MonitorState();
        state.accept(sample(ENABLED, new String[0], VOLUME));
        String[] reduced = Arrays.copyOf(ENABLED, ENABLED.length - 1);
        WatchSnapshot disabled = sample(reduced, new String[0], VOLUME);
        assertEquals(WatchStatus.State.DISABLED, disabled.status(VOLUME, true));
        MonitorState.Result result = state.accept(disabled);
        assertTrue(result.changed);
        assertTrue(result.failures.isEmpty());
        assertTrue(result.newlyFailed.isEmpty());
    }

    @Test public void bindingDoesNotTriggerFailureWithoutCrashEvidence() {
        WatchSnapshot binding = sample(ENABLED, new String[]{GATOR});
        assertEquals(WatchStatus.State.BINDING, binding.status(GATOR, true));
        assertTrue(new MonitorState().accept(binding).newlyFailed.isEmpty());
    }

    @Test public void simulatedFiveMinuteSleepGapIsStale() {
        long last = 100000L;
        assertFalse(MonitorFreshness.isStale(MonitorFreshness.ageSeconds(last, last + 119999)));
        assertTrue(MonitorFreshness.isStale(MonitorFreshness.ageSeconds(last, last + 120000)));
        assertEquals(300L, MonitorFreshness.ageSeconds(last, last + 300000));
        assertTrue(MonitorFreshness.isStale(MonitorFreshness.ageSeconds(last, last + 300000)));
        assertEquals(0L, MonitorFreshness.ageSeconds(last + 300000, last + 300000));
    }
}
