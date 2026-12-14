package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianApkInspectionTest{
 @Test public void reportsIndicatorsWithoutVerdict(){
  assertEquals(1,GuardianApkInspection.indicators(new String[]{"android.permission.CAMERA","android.permission.INTERNET","android.permission.CAMERA"}).size());
  assertTrue(GuardianApkInspection.indicators(null).isEmpty());
 }
 @Test public void hashComparison(){
  String a="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
  assertTrue(GuardianApkInspection.matches(a,a.toUpperCase(java.util.Locale.ROOT)));
  assertFalse(GuardianApkInspection.matches(a,"bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"));
  assertFalse(GuardianApkInspection.matches(a,"wrong"));
  assertEquals("00ff",GuardianApkInspection.hex(new byte[]{0,(byte)255}));
 }
}
