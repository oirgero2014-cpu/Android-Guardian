package org.androidguardian.app;
import org.junit.Test;
import java.util.Set;
import static org.junit.Assert.*;

public class AccessibilityAuthorizationModelTest {
    private static final String A="org.example/org.example.Access";
    private static final String B="org.example/org.example.Second";
    @Test public void twoServicesOfSamePackageAreIndependent(){
        assertEquals(AccessibilityAuthorizationModel.State.ENABLED,AccessibilityAuthorizationModel.state(A,Set.of(A),Set.of()));
        assertEquals(AccessibilityAuthorizationModel.State.DISABLED,AccessibilityAuthorizationModel.state(B,Set.of(A),Set.of()));
    }
    @Test public void configuredServiceRemainsAuthorizedEvenIfNotReportedConnected(){
        assertEquals(AccessibilityAuthorizationModel.State.ENABLED,AccessibilityAuthorizationModel.state(A,Set.of(A),Set.of()));
    }
    @Test public void explicitConfiguredListWinsOverTransientApiReport(){
        assertEquals(AccessibilityAuthorizationModel.State.DISABLED,AccessibilityAuthorizationModel.state(A,Set.of(),Set.of(A)));
    }
    @Test public void absentConfigurationUsesPositiveEvidenceOnly(){
        assertEquals(AccessibilityAuthorizationModel.State.ENABLED,AccessibilityAuthorizationModel.state(A,null,Set.of(A)));
        assertEquals(AccessibilityAuthorizationModel.State.UNKNOWN,AccessibilityAuthorizationModel.state(B,null,Set.of(A)));
        assertEquals(AccessibilityAuthorizationModel.State.UNKNOWN,AccessibilityAuthorizationModel.state(B,null,null));
    }
}
