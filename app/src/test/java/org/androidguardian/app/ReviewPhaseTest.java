package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReviewPhaseTest {
 @Test public void completionRequiresAtLeastOneRead(){
  assertEquals(ReviewPhase.REPEAT,ReviewPhase.finished(0,0));
  assertEquals(ReviewPhase.REPEAT,ReviewPhase.finished(9,9));
  assertEquals(ReviewPhase.COMPLETE,ReviewPhase.finished(9,1));
  assertEquals(ReviewPhase.COMPLETE,ReviewPhase.finished(9,0));
 }
}
