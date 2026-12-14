package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarEqPolicyTest {
    @Test public void respectsLimits(){
        assertEquals(-600,AutoCarEqPolicy.lower(-1500));
        assertEquals(300,AutoCarEqPolicy.upper(1500));
        assertEquals(-100,AutoCarEqPolicy.lower(-100));
        assertEquals(100,AutoCarEqPolicy.gain(1,63000,-100,100));
    }
    @Test public void curvesMatchRealBands(){
        assertEquals(0,AutoCarEqPolicy.gain(0,700000,-600,300));
        assertEquals(200,AutoCarEqPolicy.gain(1,63000,-600,300));
        assertEquals(-150,AutoCarEqPolicy.gain(1,4000000,-600,300));
        assertTrue(AutoCarEqPolicy.gain(2,1500000,-600,300)>0);
        assertEquals(200,AutoCarEqPolicy.gain(3,16000000,-600,300));
    }
}
