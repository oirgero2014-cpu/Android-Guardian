package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AccessibilityDumpSelectorTest {
 private static final String BAXA="com.tafayor.baxa/com.tafayor.baxa.service.AppAccessibilityService";
 private static final String SMART="ginlemon.flowerfree/ginlemon.flower.library.PanelActionService";
 private static final String OTHER="com.other/com.other.Service";
 private static String block(int id,String enabled,String crashed){
   return "User state[\n attributes:{id="+id+", touchExplorationEnabled=false}\n"+
     " Bound services:{}\n Enabled services:"+enabled+"\n Binding services:{}\n Crashed services:"+crashed+"\n";
 }
 private static String collect(String dump){AccessibilityDumpSelector f=new AccessibilityDumpSelector();for(String line:dump.split("\n"))f.accept(line);return f.result();}
 @Test public void pocoSecondSpaceSelectsOnlyPrimary(){
   String out=collect("currentUserId=0\n"+block(0,"{{"+BAXA+"}, {"+SMART+"}}","{{"+BAXA+"}, {"+SMART+"}}")+block(10,"{{"+OTHER+"}}","{{"+OTHER+"}}"));
   WatchSnapshot sample=WatchSnapshot.parse(out);assertTrue(sample.isComplete());
   assertEquals(2,sample.enabledComponents().size());assertEquals(WatchStatus.State.INTERRUPTED,sample.status(BAXA));
   assertEquals(WatchStatus.State.INTERRUPTED,sample.status(SMART));assertFalse(out.contains(OTHER));
 }
 @Test public void secondaryCanPrecedePrimary(){
   assertTrue(WatchSnapshot.parse(collect("currentUserId=0\n"+block(10,"{{"+OTHER+"}}","{}")+block(0,"{}","{}"))).isComplete());
 }
 @Test public void explicitPrimaryRequiredWhenHeadingsPresent(){assertEquals("",collect("currentUserId=0\n"+block(10,"{}","{}")));}
 @Test public void duplicatePrimaryRejected(){assertEquals("",collect("currentUserId=0\n"+block(0,"{}","{}")+block(0,"{}","{}")));}
 @Test public void unlabelledDuplicateRejected(){assertEquals("",collect("currentUserId=0\nEnabled services:{}\nBinding services:{}\nCrashed services:{}\nEnabled services:{}"));}
 @Test public void singleLegacyLayoutStillWorks(){assertTrue(WatchSnapshot.parse(collect("currentUserId=0\nEnabled services:{}\nBinding services:{}\nCrashed services:{}")).isComplete());}
 @Test public void wrongCurrentProfileRejected(){assertEquals("",collect("currentUserId=10\n"+block(0,"{}","{}")));}
 @Test public void timeoutRejected(){assertEquals("",collect("currentUserId=0\n"+block(0,"{}","{}")+"DUMP TIMEOUT"));}
 @Test public void outputRejectsUnknownUserHeading(){assertEquals("",collect("currentUserId=0\nUser state[\nEnabled services:{}\nBinding services:{}\nCrashed services:{}"));}
 @Test public void closingBracketIsHandled(){assertTrue(WatchSnapshot.parse(collect("currentUserId=0\n"+block(0,"{}","{}]"))).isComplete());}
}
