package org.androidguardian.app;

/** Counters for one user-started monitor session. Monotonic times include sleep. */
final class SessionMetrics {
    private final long start;
    private long lastValid = -1, longestGap;
    private int valid, unavailable, nonInteractive;
    SessionMetrics(long start) { this.start = start; }
    void record(boolean known, boolean wasNonInteractive, long now) {
        if (!known) { unavailable++; return; }
        valid++;
        if (wasNonInteractive) nonInteractive++;
        long gap = Math.max(0, now - (lastValid < 0 ? start : lastValid));
        longestGap = Math.max(longestGap, gap);
        lastValid = now;
    }
    int valid() { return valid; }
    int unavailable() { return unavailable; }
    int nonInteractive() { return nonInteractive; }
    long elapsedSeconds(long now) { return Math.max(0, now-start)/1000; }
    long maxObservedGapSeconds(long now) {
        return Math.max(longestGap, Math.max(0, now-(lastValid < 0 ? start : lastValid)))/1000;
    }
}
