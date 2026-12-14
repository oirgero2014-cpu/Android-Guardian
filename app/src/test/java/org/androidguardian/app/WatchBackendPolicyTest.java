package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class WatchBackendPolicyTest {
    @Test public void routeSelection(){
        assertEquals(WatchBackendPolicy.Source.SHIZUKU,WatchBackendPolicy.choose(true,false,true));
        assertEquals(WatchBackendPolicy.Source.LOCAL,WatchBackendPolicy.choose(false,false,true));
        assertEquals(WatchBackendPolicy.Source.LOCAL,WatchBackendPolicy.choose(true,true,true));
        assertEquals(WatchBackendPolicy.Source.BASIC,WatchBackendPolicy.choose(false,false,false));
        assertEquals(WatchBackendPolicy.Source.BASIC,WatchBackendPolicy.choose(true,true,false));
    }
    @Test public void fallbackRequiresAuthorizationAndMissingResult(){
        assertTrue(WatchBackendPolicy.fallback(false,true));
        assertFalse(WatchBackendPolicy.fallback(true,true));
        assertFalse(WatchBackendPolicy.fallback(false,false));
    }
}
