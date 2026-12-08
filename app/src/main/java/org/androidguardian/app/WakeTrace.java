package org.androidguardian.app;

/** Counts observed callbacks, not events the OS may have withheld. */
final class WakeTrace {
    private final long startElapsed, startUptime;
    int screenOn, screenOff, resumed, triggered, busy, recent, scheduled;
    long lastEvent = -1, delay = -1, ageAtEvent = -1;
    // Keep screen-on timing independent from subsequent activity-resume callbacks.
    long lastScreenOn = -1, screenOnDelay = -1, longestScreenOnDelay = -1;
    int screenOnReadings;
    WakeTrace(long elapsed, long uptime) { startElapsed=elapsed; startUptime=uptime; }
    void off() { screenOff++; }
    boolean event(boolean screen, boolean inFlight, long lastAttempt, long lastValid, long now, long interval) {
        if (screen) {
            screenOn++;
            lastScreenOn = now;
            screenOnDelay = -1;
        } else resumed++;
        lastEvent=now; delay=-1;
        ageAtEvent=lastValid<0 || now<lastValid ? -1 : now-lastValid;
        if (inFlight) { busy++; return false; }
        if (!WakeRefreshPolicy.shouldRefresh(true,false,lastAttempt,now,interval)) { recent++; return false; }
        triggered++; return true;
    }
    void normalAttempt() { scheduled++; }
    void valid(long now) {
        if (lastEvent >= 0 && delay < 0 && now >= lastEvent) delay = now - lastEvent;
        if (lastScreenOn >= 0 && screenOnDelay < 0 && now >= lastScreenOn) {
            screenOnDelay = now - lastScreenOn;
            longestScreenOnDelay = Math.max(longestScreenOnDelay, screenOnDelay);
            screenOnReadings++;
        }
    }
    long suspendedMillis(long elapsed, long uptime) {
        return Math.max(0L,(elapsed-startElapsed)-(uptime-startUptime));
    }
}
