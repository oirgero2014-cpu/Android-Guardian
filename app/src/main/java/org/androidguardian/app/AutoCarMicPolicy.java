package org.androidguardian.app;

/** State for one manually authorized background microphone session. */
final class AutoCarMicPolicy {
    static final long WAIT_MS = 30_000;
    static final int MAX_REOPENS = 2;
    enum State { ACTIVE, WAITING, TIMED_OUT, BLOCKED }
    private long waitingSince = -1;
    private boolean confirmed;
    private int reopens;

    // No fixed recording duration: stop on explicit user action, Android block or prolonged mute.
    State check(long now, boolean allowed, Boolean silenced) {
        if (!allowed) return State.BLOCKED;
        if (waitingSince >= 0 && now - waitingSince >= WAIT_MS) return State.TIMED_OUT;
        if (Boolean.FALSE.equals(silenced)) {
            waitingSince = -1;
            confirmed = true;
            return State.ACTIVE;
        }
        // Missing routing information is not proof that capture is active or that a mute ended.
        if (waitingSince < 0) waitingSince = now;
        return State.WAITING;
    }

    // Retry only a dead recorder after a confirmed, non-silenced session; never fight a mute.
    boolean retryDeadRecorder(long now, boolean allowed, Boolean silenced) {
        if (!allowed || !confirmed || waitingSince >= 0 || Boolean.TRUE.equals(silenced)
                || reopens >= MAX_REOPENS) return false;
        reopens++;
        return true;
    }
}
