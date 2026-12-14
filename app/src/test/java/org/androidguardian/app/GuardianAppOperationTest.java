package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianAppOperationTest {
 @Test public void actionsRemainIndependent(){
  assertNull(GuardianAppOperation.from("UNKNOWN"));
  assertNull(GuardianAppOperation.from(null));
  for(GuardianAppOperation op:GuardianAppOperation.values()){
   assertEquals(op,GuardianAppOperation.from(op.name()));
   assertFalse(op.canSelect(false,true));
   assertTrue(op.canSelect(true,true));
  }
  assertFalse(GuardianAppOperation.STOP.canSelect(true,false));
  assertFalse(GuardianAppOperation.DATA.allowsBatch());
  assertFalse(GuardianAppOperation.UNINSTALL.allowsBatch());
  assertEquals(GuardianSafety.Level.RED,GuardianAppOperation.UNINSTALL.safety.level);
  assertFalse(GuardianAppOperation.UNINSTALL.canSelect(false,true));
  assertEquals(GuardianSafety.Level.RED,GuardianAppOperation.DATA.safety.level);
  assertTrue(GuardianAppOperation.CACHE.allowsBatch());
  assertTrue(GuardianAppOperation.STOP.allowsBatch());
 }
}
