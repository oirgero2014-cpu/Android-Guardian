package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianNavigationTest {
    @Test public void newLaunchOpensHome() { assertEquals(GuardianNavigation.Screen.HOME, GuardianNavigation.restore(null,false)); }
    @Test public void restoresCurrentPage() {
        for (GuardianNavigation.Screen s: GuardianNavigation.Screen.values())
            assertEquals(s,GuardianNavigation.restore(s.name(),false));
    }
    @Test public void unknownPageFallsBackToHome() { assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.restore("invalid",false)); }
    @Test public void notificationOpensWatchDirectly() { assertEquals(GuardianNavigation.Screen.WATCH, GuardianNavigation.restore("HOME",true)); }
    @Test public void protectionReturnsHome(){assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.back(GuardianNavigation.Screen.PROTECTION));}
    @Test public void backNavigatesPredictably() {
        assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.back(GuardianNavigation.Screen.WATCH));
        assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.back(GuardianNavigation.Screen.HOME));
    }

    @Test public void oldWelcomeRestoresToHome(){
        assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.restore("WELCOME",false));
        assertFalse(GuardianNavigation.handlesBack(GuardianNavigation.Screen.HOME));
        assertTrue(GuardianNavigation.handlesBack(GuardianNavigation.Screen.PROTECTION));
        assertTrue(GuardianNavigation.handlesBack(GuardianNavigation.Screen.WATCH));
    }
}