package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class LocalDiagnosticCommandTest {
    @Test public void usesInstalledPackageAndPrimaryProfile(){
        assertEquals("pm grant --user 0 org.androidguardian.app.test0204 android.permission.DUMP",
            LocalDiagnosticCommand.shell("org.androidguardian.app.test0204",true));
        assertEquals("pm revoke --user 0 org.androidguardian.app android.permission.DUMP",
            LocalDiagnosticCommand.shell("org.androidguardian.app",false));
    }
    @Test public void rejectsUnexpectedArguments(){
        assertThrows(IllegalArgumentException.class,()->LocalDiagnosticCommand.shell("org.example --user 10",true));
    }
    @Test public void localReadingWithoutShizuku(){
        assertEquals(WatchBackendPolicy.Source.LOCAL,WatchBackendPolicy.choose(false,false,true));
        AccessibilityDumpSelector selector=new AccessibilityDumpSelector();
        for(String line:new String[]{"currentUserId=0","User state[attributes:{id=0, name=Owner}",
                "Enabled services: {{example.app/.Reader}}","Binding services: {}","Crashed services: {}]",
                "User state[attributes:{id=10, name=Other}","Enabled services: {{other.app/.Reader}}",
                "Binding services: {}","Crashed services: {}]"})selector.accept(line);
        WatchSnapshot snapshot=WatchSnapshot.parse(selector.result());
        assertTrue(snapshot.isComplete());
        assertEquals(1,snapshot.enabledComponents().size());
        assertTrue(snapshot.enabledComponents().iterator().next().startsWith("example.app/"));
    }
    @Test public void deniedReadIsNotReportedAsSuccess(){
        AccessibilityDumpSelector selector=new AccessibilityDumpSelector();
        selector.accept("Permission Denial");
        assertFalse(WatchSnapshot.parse(selector.result()).isComplete());
        assertEquals(WatchBackendPolicy.Source.BASIC,WatchBackendPolicy.choose(false,false,false));
    }
}
