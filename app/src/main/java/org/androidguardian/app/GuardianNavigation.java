package org.androidguardian.app;

/** Small, testable navigation model. Opening a screen never enables monitoring. */
final class GuardianNavigation {
    enum Screen { WELCOME, HOME, WATCH, PROTECTION }
    static Screen restore(String saved, boolean fromMonitor) {
        if (fromMonitor) return Screen.WATCH;
        if (saved != null) {
            try { return Screen.valueOf(saved); }
            catch (IllegalArgumentException ignored) { }
        }
        return Screen.WELCOME;
    }
    static Screen back(Screen screen) {
        if (screen == Screen.WATCH || screen == Screen.PROTECTION) return Screen.HOME;
        if (screen == Screen.HOME) return Screen.WELCOME;
        return Screen.WELCOME;
    }
}
