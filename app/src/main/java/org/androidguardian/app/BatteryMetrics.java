package org.androidguardian.app;

/** Pure conversions for Android's reported battery telemetry. */
final class BatteryMetrics {
    private BatteryMetrics() {}
    static Integer percent(int level, int scale) {
        return scale > 0 && level >= 0 && level <= scale ? Math.round(100f * level / scale) : null;
    }
    static Double volts(int millivolts) { return millivolts > 0 ? millivolts / 1000.0 : null; }
    static Double milliamps(int microamps) { return microamps == Integer.MIN_VALUE ? null : microamps / 1000.0; }
    static Double powerWatts(int millivolts, int microamps) {
        if (volts(millivolts) == null || milliamps(microamps) == null) return null;
        return Math.abs((double)millivolts * microamps) / 1_000_000_000.0;
    }
    static Double chargeMah(int microampHours) { return microampHours >= 0 ? microampHours / 1000.0 : null; }
    static Double energyWh(long nanoWattHours) { return nanoWattHours >= 0 ? nanoWattHours / 1_000_000_000.0 : null; }
}
