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
}
