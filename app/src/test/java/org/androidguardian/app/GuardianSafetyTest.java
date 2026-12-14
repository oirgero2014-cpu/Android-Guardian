package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianSafetyTest {
 @Test public void irreversibleChangesRequireAcknowledgement(){
   assertEquals(GuardianSafety.Level.RED,GuardianSafety.Operation.CLEAR_DATA.level);
   assertEquals(GuardianSafety.Level.RED,GuardianSafety.Operation.DISABLE.level);
   assertFalse(GuardianSafety.canProceed(GuardianSafety.Level.RED,false));
   assertTrue(GuardianSafety.canProceed(GuardianSafety.Level.RED,true));
 }
 @Test public void readOnlyAndStopUseAppropriateLevels(){
   assertEquals(GuardianSafety.Level.GREEN,GuardianSafety.Operation.DUPLICATES.level);
   assertEquals(GuardianSafety.Level.YELLOW,GuardianSafety.Operation.STOP.level);
   assertTrue(GuardianSafety.canProceed(GuardianSafety.Level.GREEN,false));
 }
}
