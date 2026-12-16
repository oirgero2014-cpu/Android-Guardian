package org.androidguardian.app;

/** One consent, scoped to this foreground screen. Never starts a player or remembers a gain. */
final class BoosterActivation {
    static final long WAIT_MS = 30_000L;
    enum Action { NONE, WAIT, LOOK_UP, CANCEL, EXPIRE }
    private boolean pending, lookingUp;
    private long requestedAt;

    void request(long now) {
        if (pending) return;
        pending = true;
        requestedAt = now;
    }

    boolean pending() { return pending; }

    Action poll(long now, boolean permitted, boolean playing) {
        if (!pending) return Action.NONE;
        if (!permitted) {
            reset();
            return Action.CANCEL;
        }
        if (lookingUp) return Action.NONE; // The session bridge has its own timeout.
        if (now - requestedAt >= WAIT_MS) {
            reset();
            return Action.EXPIRE;
        }
        if (!playing) return Action.WAIT;
        lookingUp = true;
        return Action.LOOK_UP;
    }

    void reset() { pending = lookingUp = false; }
}
