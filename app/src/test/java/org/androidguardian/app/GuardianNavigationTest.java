package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianNavigationTest {
    @Test public void newLaunchOpensCover() { assertEquals(GuardianNavigation.Screen.WELCOME, GuardianNavigation.restore(null,false)); }
    @Test public void restoresCurrentPage() {
        for (GuardianNavigation.Screen s: GuardianNavigation.Screen.values())
            assertEquals(s,GuardianNavigation.restore(s.name(),false));
    }
    @Test public void unknownPageFallsBackToCover() { assertEquals(GuardianNavigation.Screen.WELCOME,GuardianNavigation.restore("invalid",false)); }
    @Test public void notificationOpensWatchDirectly() { assertEquals(GuardianNavigation.Screen.WATCH, GuardianNavigation.restore("HOME",true)); }
    @Test public void protectionReturnsHome(){assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.back(GuardianNavigation.Screen.PROTECTION));}
    @Test public void backNavigatesPredictably() {
        assertEquals(GuardianNavigation.Screen.HOME,GuardianNavigation.back(GuardianNavigation.Screen.WATCH));
        assertEquals(GuardianNavigation.Screen.WELCOME,GuardianNavigation.back(GuardianNavigation.Screen.HOME));
    }
}
