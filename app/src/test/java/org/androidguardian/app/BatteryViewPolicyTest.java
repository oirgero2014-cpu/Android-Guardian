package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class BatteryViewPolicyTest {
    @Test public void filtersWithoutConfusingMissingAndZero(){
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.HIGH,true,false,8.0));
        assertFalse(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.HIGH,true,false,null));
        assertFalse(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.HIGH,true,false,7.99));
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.UNKNOWN,true,false,null));
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.UNKNOWN,true,false,Double.NaN));
        assertFalse(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.UNKNOWN,true,false,0.0));
    }
    @Test public void stateAndProtectionAreIndependent(){
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.PROTECTED,false,true,5.0));
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.DISABLED,false,true,5.0));
        assertFalse(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.ENABLED,false,true,5.0));
        assertTrue(BatteryViewPolicy.matches(BatteryViewPolicy.Filter.ALL,false,true,null));
        assertEquals("Parcela alta de CPU",BatteryViewPolicy.shareLabel(20.0));
    }
    @Test public void guardianBuildsRemainProtected(){
        assertFalse(CacheBatchPolicy.eligible("org.androidguardian.app.test0186",false));
        assertFalse(CacheBatchPolicy.eligible("org.androidguardian.app.test0187",false));
        assertFalse(CacheBatchPolicy.eligible("com.google.android.gms",false));
    }
}
