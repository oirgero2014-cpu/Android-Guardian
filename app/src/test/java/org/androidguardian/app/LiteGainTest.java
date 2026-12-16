package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiteGainTest {
    @Test public void noFocusCaptureCanCoexist(){
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(false,false));
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(false,true));
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(true,false));
        assertFalse(AutoCarExtraGainPolicy.captureCompatible(true,true));
    }
    @Test public void gainIsBoundedAndMonotonic(){
        for(int cap : new int[]{300,602}){
            int previous=0;
            for(int step=0;step<=100;step++){
                int gain=AutoCarExtraGainPolicy.gain(step,cap);
                assertTrue(gain>=previous && gain<=cap);
                previous=gain;
            }
            assertEquals(cap,previous);
        }
        assertEquals(0,AutoCarExtraGainPolicy.next(100,0));
    }
}
