package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarVolumePolicyTest {
    @Test public void respectsDeviceRange(){
        assertEquals(2,AutoCarVolumePolicy.target(2,15,-2));
        assertEquals(15,AutoCarVolumePolicy.target(2,15,40));
        assertEquals(7,AutoCarVolumePolicy.target(2,15,5));
        assertTrue(AutoCarVolumePolicy.valid(2,15,7));
        assertFalse(AutoCarVolumePolicy.valid(0,0,0));
        assertFalse(AutoCarVolumePolicy.valid(0,15,16));
    }
    @Test public void actualStepPercent(){
        assertEquals(50,AutoCarVolumePolicy.percent(5,10));
        assertEquals(0,AutoCarVolumePolicy.percent(-5,10));
        assertEquals(100,AutoCarVolumePolicy.percent(50,10));
    }
}
