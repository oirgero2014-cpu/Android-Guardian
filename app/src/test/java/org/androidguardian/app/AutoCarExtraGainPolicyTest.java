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
    @Test public void fullPercentRangeAndTechnicalCap(){
        assertEquals(100,AutoCarExtraGainPolicy.MAX_STEP);
        int previous=-1;
        for(int percent=0;percent<=100;percent++){
            int actual=AutoCarExtraGainPolicy.gain(percent,602);
            assertEquals(1+percent/100.0,Math.pow(10,actual/2000.0),0.0012);
            assertEquals(percent*3,AutoCarExtraGainPolicy.gain(percent,300));
            assertTrue(actual>=previous);
            previous=actual;
        }
        assertEquals(602,AutoCarExtraGainPolicy.gain(120,900));
        assertEquals(352,AutoCarExtraGainPolicy.gain(50,602));
        assertEquals(80,AutoCarExtraGainPolicy.gain(100,80));
        assertEquals(40,AutoCarExtraGainPolicy.gain(50,80));
        assertEquals(0,AutoCarExtraGainPolicy.gain(-1,150));
        assertEquals(0,AutoCarExtraGainPolicy.gain(100,-1));
    }
    @Test public void rampClampsAndReducesImmediately(){
        int current=0;
        for(int i=1;i<=50;i++){
            current=AutoCarExtraGainPolicy.next(current,150);
            assertEquals(2*i,current);
        }
        assertEquals(100,AutoCarExtraGainPolicy.next(100,150));
        assertEquals(37,AutoCarExtraGainPolicy.next(100,37));
        assertEquals(0,AutoCarExtraGainPolicy.next(100,-1));
        assertEquals(1,AutoCarExtraGainPolicy.next(0,1));
    }
    @Test public void customCurveMapsAndClamps(){
        int[] c=AutoCarEqPolicy.profileCurve(0);
        c[0]=300;c[1]=100;
        assertEquals(100,AutoCarEqPolicy.gainForCurve(c,63000,-600,300));
        assertEquals(150,AutoCarEqPolicy.gainForCurve(c,31000,-600,150));
        assertEquals(0,AutoCarEqPolicy.profileCurve(0)[0]);
    }
}
