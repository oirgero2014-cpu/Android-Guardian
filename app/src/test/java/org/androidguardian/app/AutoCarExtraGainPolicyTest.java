package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarExtraGainPolicyTest {
    @Test public void acceptsIndependentFullVolumeButRejectsInvalidOrFixedRoutes(){
        for(int volume=0;volume<=15;volume++)
            assertTrue(AutoCarExtraGainPolicy.allowed(0,15,volume,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,15,true));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,16,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,-1,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(2,2,2,false));
    }
    @Test public void tenPercentStepsAndTechnicalCap(){
        assertEquals(10,AutoCarExtraGainPolicy.MAX_STEP);
        for(int step=0;step<=10;step++)
            assertEquals(step*15,AutoCarExtraGainPolicy.gain(step,600));
        assertEquals(150,AutoCarExtraGainPolicy.gain(20,600));
        assertEquals(80,AutoCarExtraGainPolicy.gain(10,80));
        assertEquals(40,AutoCarExtraGainPolicy.gain(5,80));
        assertEquals(0,AutoCarExtraGainPolicy.gain(-1,150));
        assertEquals(0,AutoCarExtraGainPolicy.gain(10,-1));
    }
    @Test public void customCurveMapsAndClamps(){
        int[] c=AutoCarEqPolicy.profileCurve(0);
        c[0]=300;c[1]=100;
        assertEquals(100,AutoCarEqPolicy.gainForCurve(c,63000,-600,300));
        assertEquals(150,AutoCarEqPolicy.gainForCurve(c,31000,-600,150));
        assertEquals(0,AutoCarEqPolicy.profileCurve(0)[0]);
    }
}
