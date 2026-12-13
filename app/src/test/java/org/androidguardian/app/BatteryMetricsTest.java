package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class BatteryMetricsTest {
    @Test public void validPercentAndInvalidScale(){
        assertEquals(Integer.valueOf(52),BatteryMetrics.percent(52,100));
        assertEquals(Integer.valueOf(50),BatteryMetrics.percent(1,2));
        assertNull(BatteryMetrics.percent(-1,100));
        assertNull(BatteryMetrics.percent(101,100));
        assertNull(BatteryMetrics.percent(1,0));
    }
    @Test public void voltageAndCurrent(){
        assertEquals(4.001,BatteryMetrics.volts(4001),0.000001);
        assertEquals(-1469.0,BatteryMetrics.milliamps(-1469000),0.000001);
        assertEquals(0.0,BatteryMetrics.milliamps(0),0.000001);
        assertNull(BatteryMetrics.volts(0));
        assertNull(BatteryMetrics.milliamps(Integer.MIN_VALUE));
    }
    @Test public void powerMagnitudeAvoidsIntegerOverflow(){
        assertEquals(5.877469,BatteryMetrics.powerWatts(4001,-1469000),0.000001);
        assertEquals(5.877469,BatteryMetrics.powerWatts(4001,1469000),0.000001);
        assertNull(BatteryMetrics.powerWatts(0,1));
        assertNull(BatteryMetrics.powerWatts(4001,Integer.MIN_VALUE));
    }
    @Test public void reportedChargeAndEnergy(){
        assertEquals(2100.0,BatteryMetrics.chargeMah(2100000),0.001);
        assertEquals(8.4,BatteryMetrics.energyWh(8400000000L),0.00001);
        assertNull(BatteryMetrics.chargeMah(Integer.MIN_VALUE));
        assertNull(BatteryMetrics.energyWh(Long.MIN_VALUE));
    }
}
