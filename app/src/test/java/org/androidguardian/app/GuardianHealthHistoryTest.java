package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianHealthHistoryTest {
 @Test public void tracksOnlyRealRecentSamples(){
  GuardianHealthHistory h=new GuardianHealthHistory(3);
  assertEquals(0,h.size());h.add(31);assertEquals(1,h.size());h.add(45);h.add(70);h.add(71);
  assertEquals(3,h.size());assertEquals(45,h.at(0));assertEquals(71,h.at(2));
  h.add(null);assertEquals(0,h.size());h.add(101);assertEquals(0,h.size());
 }
 @Test public void flagAndCleanerForEveryLanguage(){
  for(GuardianCopy.Lang l:GuardianCopy.Lang.values()){
   assertTrue(l.name(),l.flag().codePointCount(0,l.flag().length())>=2);
   assertFalse(l.name(),l.cleaner().isEmpty());
  }
  assertEquals("🇧🇷",GuardianCopy.Lang.PT.flag());
  assertTrue(GuardianCopy.Lang.ES419.flag().contains("🇦🇷"));
 }
}
