package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarExtraGainPolicyTest {
    @Test public void rejectsHighVolumeAndFixedRoutes(){
        assertTrue(AutoCarExtraGainPolicy.allowed(0,15,7,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,8,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,0,false));
        assertFalse(AutoCarExtraGainPolicy.allowed(0,15,3,true));
        assertFalse(AutoCarExtraGainPolicy.allowed(2,2,2,false));
    }
    @Test public void preparesOnlyLowerValidVolume(){
        assertEquals(6,AutoCarExtraGainPolicy.prepareProgress(0,15,15));
        assertEquals(6,AutoCarExtraGainPolicy.prepareProgress(0,15,10));
        assertEquals(-1,AutoCarExtraGainPolicy.prepareProgress(0,15,7));
        assertEquals(-1,AutoCarExtraGainPolicy.prepareProgress(0,1,1));
        assertEquals(4,AutoCarExtraGainPolicy.prepareProgress(2,12,12));
        assertEquals(-1,AutoCarExtraGainPolicy.prepareProgress(0,15,0));
    }
    @Test public void boundsGain(){
        assertEquals(150,AutoCarExtraGainPolicy.gain(20,600));
        assertEquals(80,AutoCarExtraGainPolicy.gain(3,80));
        assertEquals(0,AutoCarExtraGainPolicy.gain(-1,150));
    }
    @Test public void customCurveMapsAndClamps(){
        int[] c=AutoCarEqPolicy.profileCurve(0);
        c[0]=300;c[1]=100;
        assertEquals(100,AutoCarEqPolicy.gainForCurve(c,63000,-600,300));
        assertEquals(150,AutoCarEqPolicy.gainForCurve(c,31000,-600,150));
        assertEquals(0,AutoCarEqPolicy.profileCurve(0)[0]);
    }
}
