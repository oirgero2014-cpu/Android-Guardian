package org.androidguardian.app;

/** A Bluetooth-only NX appearance preference; global appearance is used until the first choice. */
final class BluetoothPanelStyle {
    static final String KEY = "bluetooth_panel_appearance";
    // Present the panels in the order of the approved reference: blue, aurora, green.
    static final int[] ORDER = {1, 2, 0};
    static int resolve(int localPreference, int globalPreference) {
        int local = GuardianPanel.index(localPreference);
        return local >= 0 ? local : GuardianPanel.index(GuardianPanel.upgrade(globalPreference));
    }
    static int secondary(int theme) {
        return theme == 2 ? 0xff45eaff : GuardianPanel.accent(theme);
    }
    static boolean looksLikeCar(String name) {
        String value = name.trim().toLowerCase(java.util.Locale.ROOT);
        return value.equals("car bt") || value.startsWith("car bt ") || value.equals("car audio");
    }
    private BluetoothPanelStyle() {}
}
