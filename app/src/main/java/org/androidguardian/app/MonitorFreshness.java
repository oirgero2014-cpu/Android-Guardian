package org.androidguardian.app;

/** Uses an elapsed clock (including sleep), not wall time. */
final class MonitorFreshness {
    private MonitorFreshness() {}
    static long ageSeconds(long lastReadingMillis, long nowMillis) {
        return lastReadingMillis < 0 || nowMillis < lastReadingMillis
            ? -1L : (nowMillis - lastReadingMillis) / 1000L;
    }
    static boolean isStale(long ageSeconds) { return ageSeconds >= 120L; }
}
