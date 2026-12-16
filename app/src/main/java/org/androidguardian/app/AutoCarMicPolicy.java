package org.androidguardian.app;

/** Decisions for a single user-started test. Times use elapsedRealtime, never wall time. */
final class AutoCarMicPolicy {
    static final int DURATION_SECONDS = 30 * 60;
    static final long WAIT_MS = 30_000;
    static final int MAX_REOPENS = 2;
    enum State { ACTIVE, WAITING, TIMED_OUT, BLOCKED, FINISHED }
    private final long deadline;
    private long waitingSince = -1;
    private int reopens;

    AutoCarMicPolicy(long start) {
        deadline = start + DURATION_SECONDS * 1000L;
    }

    int remainingSeconds(long now) {
        return (int) Math.max(0, (deadline - now + 999) / 1000);
    }

    // A null configuration during routing is not confirmation that a mute ended.
    State check(long now, boolean allowed, Boolean silenced) {
        if (now >= deadline) return State.FINISHED;
        if (!allowed) return State.BLOCKED;
        if (waitingSince >= 0 && now - waitingSince >= WAIT_MS) return State.TIMED_OUT;
        if (Boolean.TRUE.equals(silenced) && waitingSince < 0) waitingSince = now;
        if (Boolean.FALSE.equals(silenced)) waitingSince = -1;
        return waitingSince >= 0 ? State.WAITING : State.ACTIVE;
    }

    // Only a dead recorder may be recreated, never a silenced one.
    boolean retryDeadRecorder(long now, boolean allowed, Boolean silenced) {
        if (check(now, allowed, silenced) != State.ACTIVE || reopens >= MAX_REOPENS) return false;
        reopens++;
        return true;
    }
}
