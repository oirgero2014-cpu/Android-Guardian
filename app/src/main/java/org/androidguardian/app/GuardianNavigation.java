package org.androidguardian.app;

/** Small, testable navigation model. Opening a screen never enables monitoring. */
final class GuardianNavigation {
    enum Screen { HOME, WATCH, PROTECTION }
    static Screen restore(String saved, boolean fromMonitor) {
        if (fromMonitor) return Screen.WATCH;
        if (saved != null) {
            try { return Screen.valueOf(saved); }
            catch (IllegalArgumentException ignored) { }
        }
        return Screen.HOME;
    }
    static boolean handlesBack(Screen screen) {
        return screen==Screen.WATCH || screen==Screen.PROTECTION;
    }
    static Screen back(Screen screen) {
        return Screen.HOME;
    }
}
