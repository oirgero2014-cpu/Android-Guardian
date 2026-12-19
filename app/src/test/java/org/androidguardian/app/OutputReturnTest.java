package org.androidguardian.app;

import static org.junit.Assert.*;
import org.junit.Test;

public class OutputReturnTest {
    @Test public void noTakeoverOnOpenOrAfterSwitchingManually(){
        OutputReturn policy=new OutputReturn();
        assertFalse(policy.request(true,false,true,true,true));
        assertFalse(policy.request(true,true,true,false,false));
        assertFalse(policy.request(true,false,true,true,true));
    }
    @Test public void oneAttemptOnlyWhenRememberedRouteReturns(){
        OutputReturn policy=new OutputReturn();
        assertFalse(policy.request(true,false,false,false,true));
        assertFalse(policy.request(true,false,true,false,true));
        assertTrue(policy.request(true,false,true,true,true));
        assertFalse(policy.request(true,false,true,true,true));
    }
    @Test public void otherHeadphonesCancelAndDisableCancels(){
        OutputReturn policy=new OutputReturn();
        assertFalse(policy.request(true,false,false,false,true));
        assertFalse(policy.request(true,false,true,true,false));
        assertFalse(policy.request(true,false,true,true,true));
        assertFalse(policy.request(true,false,false,false,true));
        assertFalse(policy.request(false,false,true,true,true));
        assertFalse(policy.request(true,false,true,true,true));
    }
}
