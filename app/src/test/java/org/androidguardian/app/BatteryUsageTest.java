package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BatteryUsageTest {
    @Test public void ignoresCorruptWifiChargingAndOtherUser(){
        String dump="Estimated power use (mAh):\n"
            +"    Capacity: 5000, Computed drain: 3867, actual drain: 3867\n"
            +"    Global\n    wifi: 3267345814 apps: 3267345808\n"
            +"  UID u0a390: 1093027234 fg: 392601514\n"
            +"      cpu=179 wifi=1093026762\n"
            +"      (on battery, screen on) screen=272 cpu=121 (1h) wifi=27633665\n"
            +"      (on battery, screen off/doze) cpu=1.18 (39s) wifi=0.0304\n"
            +"      (not on battery, screen on) cpu=37.8 wifi=1065393096\n"
            +"  UID u0a530: 1054027288\n"
            +"      (on battery, screen on) cpu=259 (3h)\n"
            +"      (on battery, screen off/doze) cpu=3.59\n"
            +"  UID u10a390: 5000\n"
            +"      (on battery, screen on) cpu=5000\n"
            +"  UID 1000: 10000\n"
            +"      (on battery, screen on) cpu=708\n";
        BatteryUsage r=BatteryUsage.parse(dump,0);
        assertTrue(r.available);assertTrue(r.wifiInvalid);
        assertEquals(122.18,r.cpu.get(10390),0.001);
        assertEquals(262.59,r.cpu.get(10530),0.001);
        assertEquals(2,r.cpu.size());
        assertEquals(31.754, BatteryUsage.share(r.cpu.get(10390),384.77),0.01);
        BatteryUsage copy=BatteryUsage.decode(r.encode());
        assertEquals(r.cpu,copy.cpu);assertTrue(copy.wifiInvalid);
    }
    @Test public void refusesUnsupportedOrAbsurdData(){
        assertFalse(BatteryUsage.parse("no such section",0).available);
        assertFalse(BatteryUsage.parse("Estimated power use (mAh):\nCapacity: 5000, Computed drain: 10\nUID u0a100: 123\n(on battery, screen on) cpu=99999999",0).available);
        assertNull(BatteryUsage.share(1.0,0));
        assertNull(BatteryUsage.share(null,10));
        assertFalse(BatteryUsage.decode("bad data").available);
    }
    @Test public void leavesMissingCpuUnknownAndReadsScientificNotation(){
        BatteryUsage r=BatteryUsage.parse("Estimated power use (mAh):\nUID u0a100: 0\n(on battery, screen on) wifi=1\nUID u0a101: 0\n(on battery, screen off/doze) cpu=2.5E-3\n\nUID u0a102: 0\n(on battery, screen on) cpu=20",0);
        assertNull(r.cpu.get(10100));assertNull(r.cpu.get(10102));assertEquals(0.0025,r.cpu.get(10101),0);
    }
}
