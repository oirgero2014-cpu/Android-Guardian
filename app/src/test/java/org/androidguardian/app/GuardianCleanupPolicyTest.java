package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianCleanupPolicyTest{
 @Test public void onlyNarrowCandidates(){
  assertTrue(GuardianCleanupPolicy.candidate("sample.TMP",false,10,1,true));
  assertTrue(GuardianCleanupPolicy.candidate("test.apk",false,10,1,true));
  assertFalse(GuardianCleanupPolicy.candidate("photo.jpg",false,10,1,true));
  assertFalse(GuardianCleanupPolicy.candidate("folder.tmp",true,10,1,true));
  assertFalse(GuardianCleanupPolicy.candidate("sample.tmp",false,-1,1,true));
  assertFalse(GuardianCleanupPolicy.candidate("sample.tmp",false,10,0,true));
  assertFalse(GuardianCleanupPolicy.candidate("sample.tmp",false,10,1,false));
 }
 @Test public void changedFileFailsRevalidation(){
  assertTrue(GuardianCleanupPolicy.same("x.tmp",10,1,"x.tmp",10,1));
  assertFalse(GuardianCleanupPolicy.same("x.tmp",10,1,"x.tmp",11,1));
  assertFalse(GuardianCleanupPolicy.same("x.tmp",10,1,"y.tmp",10,1));
  assertFalse(GuardianCleanupPolicy.same("x.tmp",10,1,"x.tmp",10,2));
 }
}
