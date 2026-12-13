package org.androidguardian.app;

import android.os.SystemClock;

/** An in-process, short-lived, single-use authorization after the user taps Ligar. */
final class CarAudioLaunchGate {
    private static long expiry;
    static synchronized void authorize() { expiry = SystemClock.elapsedRealtime() + 20_000L; }
    static synchronized boolean consume() {
        boolean valid = expiry != 0L && SystemClock.elapsedRealtime() < expiry;
        expiry = 0L;
        return valid;
    }
    static synchronized void cancel() { expiry = 0L; }
    private CarAudioLaunchGate() {}
}
