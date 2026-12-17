package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BluetoothPanelStyleTest {
    @Test public void eachLocalChoiceOverridesEveryGlobalAppearance() {
        for (int choice : BluetoothPanelStyle.ORDER) {
            for (int global = -1; global <= 8; global++) {
                assertEquals(choice, BluetoothPanelStyle.resolve(GuardianPanel.preference(choice), global));
            }
        }
    }
    @Test public void missingOrInvalidChoiceInheritsGlobalAppearance() {
        for (int local : new int[]{-1, 0, 4, 8, 99}) {
            for (int global = -1; global <= 8; global++) {
                assertEquals(GuardianPanel.index(GuardianPanel.upgrade(global)), BluetoothPanelStyle.resolve(local, global));
            }
        }
    }
    @Test public void approvedOrderAndAuroraAccent() {
        assertArrayEquals(new int[]{1, 2, 0}, BluetoothPanelStyle.ORDER);
        assertEquals(0xff45eaff, BluetoothPanelStyle.secondary(2));
        assertEquals(GuardianPanel.accent(0), BluetoothPanelStyle.secondary(0));
        assertEquals(GuardianPanel.accent(1), BluetoothPanelStyle.secondary(1));
    }
    @Test public void recognizeExplicitCarNamesWithoutTreatingEverySpeakerAsACar() {
        assertTrue(BluetoothPanelStyle.looksLikeCar(" Car BT "));
        assertTrue(BluetoothPanelStyle.looksLikeCar("CAR AUDIO"));
        assertFalse(BluetoothPanelStyle.looksLikeCar("Living room speaker"));
        assertFalse(BluetoothPanelStyle.looksLikeCar("50 inch TV"));
    }
}
