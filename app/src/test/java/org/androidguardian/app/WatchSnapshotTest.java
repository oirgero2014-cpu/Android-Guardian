package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Set;

public class WatchSnapshotTest {
    private static final String GATOR="com.mitigator.gator/com.mitigator.gator.automation.AutomationService";
    private static final String VOLUME="com.volume_plus_plus.app/com.volume_plus_plus.app.service.VolumeKeyService";
    private static final String ENABLED="Enabled services:{{"+GATOR+"}, {"+VOLUME+"}}\n";
    private static final String BEFORE="Bound services:{Service[label=Painel do Volume++, feedbackType[]]}\n"
        +ENABLED+"Binding services:{}\nCrashed services:{{"+GATOR+"}}\n";
    private static final String AFTER="Bound services:{Service[label=Gator, feedbackType[]]}\n"
        +ENABLED+"Binding services:{}\nCrashed services:{}\n";
    @Test public void normalizeMixedSetting() {
        Set<String> ids=ServiceComponents.parseSetting("com.mitigator.gator/.automation.AutomationService:"+VOLUME);
        assertEquals(2,ids.size());
        assertTrue(ids.contains(GATOR));
        assertNull(ServiceComponents.parseSetting("null"));
        assertNull(ServiceComponents.parseSetting("malformed"));
    }
    @Test public void beforeRecovery() {
        WatchSnapshot snapshot=WatchSnapshot.parse(BEFORE);
        assertTrue(snapshot.isComplete());
        assertEquals(WatchStatus.State.INTERRUPTED,snapshot.status("com.mitigator.gator/.automation.AutomationService",true));
        assertEquals(WatchStatus.State.ENABLED_UNVERIFIED,snapshot.status(VOLUME));
    }
    @Test public void afterRecoveryDoesNotGuessByLabel() {
        WatchSnapshot snapshot=WatchSnapshot.parse(AFTER);
        assertEquals(WatchStatus.State.ENABLED_UNVERIFIED,snapshot.status(GATOR));
        assertEquals(WatchStatus.State.CONNECTED,snapshot.status(GATOR,true));
        assertEquals(WatchStatus.State.DISABLED,snapshot.status("other.app/.Service"));
    }
    @Test public void binding() {
        WatchSnapshot snapshot=WatchSnapshot.parse(ENABLED+"Binding services:{{"+GATOR+"}}\nCrashed services:{}\n");
        assertEquals(WatchStatus.State.BINDING,snapshot.status(GATOR));
    }
    @Test public void missingMalformedOrMultipleUsers() {
        for(String dump:new String[]{ENABLED,BEFORE+AFTER,BEFORE.replace("Crashed services:{{"+GATOR+"}}","Crashed services:{{"+GATOR+"}, garbage}")}){
            WatchSnapshot snapshot=WatchSnapshot.parse(dump);
            assertFalse(snapshot.isComplete());
            assertEquals(WatchStatus.State.UNKNOWN,snapshot.status(GATOR));
        }
    }
}
