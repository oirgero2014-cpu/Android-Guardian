package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class PermissionReviewModelTest {
 private final String[] names={"android.permission.INTERNET","android.permission.CAMERA","android.permission.RECORD_AUDIO","android.permission.MANAGE_EXTERNAL_STORAGE"};
 @Test public void respectsOriginalIndicesAndSpecialAccess(){
  PermissionReviewModel r=new PermissionReviewModel(names,new int[]{2,0,3,2},2);
  assertEquals(3,r.lines.size());assertEquals(1,r.granted);
  assertTrue(r.lines.get(0).contains("Não concedida"));
  assertTrue(r.lines.get(1).contains("Concedida"));
  assertTrue(r.lines.get(2).contains("verificar no Android"));
 }
 @Test public void missingFlagsAreNotDenials(){
  for(int[] flags:new int[][]{null,new int[]{2}}){
   PermissionReviewModel r=new PermissionReviewModel(names,flags,2);
   assertEquals(0,r.granted);assertTrue(r.lines.get(0).contains("indisponível"));
  }
  assertTrue(new PermissionReviewModel(null,null,2).lines.isEmpty());
 }
 @Test public void duplicatesCountOnce(){
  assertEquals(1,new PermissionReviewModel(new String[]{names[1],names[1]},new int[]{2,2},2).granted);
 }
 @Test public void expandedIndicatorsDistinguishGrantedDeclaredAndUnknown(){
  String[] names={"android.permission.READ_MEDIA_IMAGES","android.permission.ACCESS_BACKGROUND_LOCATION","android.permission.PACKAGE_USAGE_STATS","android.permission.POST_NOTIFICATIONS"};
  PermissionReviewModel r=new PermissionReviewModel(names,new int[]{2,0,2,0},2);
  assertEquals(4,r.lines.size());assertEquals(1,r.granted);assertEquals(2,r.denied);assertEquals(1,r.declaredOnly);assertEquals(0,r.unknown);
  PermissionReviewModel missing=new PermissionReviewModel(names,null,2);
  assertEquals(3,missing.unknown);assertEquals(1,missing.declaredOnly);assertEquals(0,missing.denied);
  assertTrue(PermissionReviewModel.matches(PermissionReviewModel.Filter.GRANTED,false,r.granted,r.declaredOnly,r.unknown));
  assertTrue(PermissionReviewModel.matches(PermissionReviewModel.Filter.DECLARED,false,r.granted,r.declaredOnly,r.unknown));
  assertFalse(PermissionReviewModel.matches(PermissionReviewModel.Filter.UNKNOWN,false,r.granted,r.declaredOnly,r.unknown));
  assertTrue(PermissionReviewModel.matches(PermissionReviewModel.Filter.SYSTEM,true,0,0,0));
  assertFalse(PermissionReviewModel.matches(PermissionReviewModel.Filter.USER,true,1,0,0));
 }
}
