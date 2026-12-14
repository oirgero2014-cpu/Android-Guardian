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
 @Test public void currentSignerComparisonRequiresCompleteMatchingSets(){
  String a="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
  String b="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
  java.util.List<String> both=java.util.Arrays.asList(a,b);
  assertEquals(GuardianApkInspection.SignerMatch.SAME,GuardianApkInspection.compareCurrentSigners(both,java.util.Arrays.asList(b,a.toUpperCase(java.util.Locale.ROOT))));
  assertEquals(GuardianApkInspection.SignerMatch.DIFFERENT,GuardianApkInspection.compareCurrentSigners(both,java.util.Collections.singletonList(a)));
  assertEquals(GuardianApkInspection.SignerMatch.UNKNOWN,GuardianApkInspection.compareCurrentSigners(both,java.util.Collections.emptyList()));
  assertEquals(GuardianApkInspection.SignerMatch.UNKNOWN,GuardianApkInspection.compareCurrentSigners(both,java.util.Arrays.asList(a,"invalid")));
  assertTrue(GuardianApkInspection.runtimeIndicator("android.permission.READ_MEDIA_VISUAL_USER_SELECTED"));
  assertFalse(GuardianApkInspection.runtimeIndicator("android.permission.PACKAGE_USAGE_STATS"));
 }
}
