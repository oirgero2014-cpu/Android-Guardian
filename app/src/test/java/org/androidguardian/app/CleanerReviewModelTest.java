package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.CleanerReviewModel.*;
public class CleanerReviewModelTest {
 @Test public void categoriesAndSearch(){
  assertTrue(matches("Cópia.APK",false,Filter.APK,"copia"));
  assertFalse(matches("Cópia.APK",true,Filter.TEMP,""));
  assertTrue(matches("A.TEMP",true,Filter.TEMP,"a"));
  assertTrue(matches("B.tmp",true,Filter.SELECTED,""));
  assertFalse(matches("A.tmp",false,Filter.SELECTED,""));
 }
 @Test public void pageBounds(){
  assertEquals(0,first(1,20));assertEquals(20,first(1,21));
  assertEquals(0,first(-1,1));assertEquals(0,first(5,0));assertEquals(480,first(99,500));
 }
 @Test public void hiddenSelectionBlocksReview(){
  assertFalse(ready(0,0));assertFalse(ready(3,2));assertTrue(ready(3,3));
 }
}
