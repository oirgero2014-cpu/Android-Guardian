package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class DeviceOverviewMetricsTest {
    @Test public void actualAvailableUsedPercentage(){
        assertEquals(Integer.valueOf(65),DeviceOverviewMetrics.usedPercent(100,35));
        assertEquals(Integer.valueOf(100),DeviceOverviewMetrics.usedPercent(100,0));
        assertEquals(Integer.valueOf(0),DeviceOverviewMetrics.usedPercent(100,100));
        assertNull(DeviceOverviewMetrics.usedPercent(0,0));
        assertNull(DeviceOverviewMetrics.usedPercent(100,-1));
        assertNull(DeviceOverviewMetrics.usedPercent(100,101));
    }
    @Test public void temperatureAndSocDon'tInventData(){
        assertNull(DeviceOverviewMetrics.temperature(Integer.MIN_VALUE));
        assertEquals(35.3,DeviceOverviewMetrics.temperature(353),0.001);
        assertEquals("",DeviceOverviewMetrics.soc("unknown",null));
        assertEquals("MediaTek Dimensity",DeviceOverviewMetrics.soc("MediaTek","Dimensity"));
        assertEquals("MediaTek MT6897",DeviceOverviewMetrics.soc("MediaTek","MediaTek MT6897"));
    }
}
