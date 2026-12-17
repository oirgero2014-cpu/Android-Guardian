package org.androidguardian.app;

/** One consent, scoped to this foreground screen. The chosen gain expires with this activation. */
final class BoosterActivation {
    static final long WAIT_MS = 30_000L;
    enum Action { NONE, WAIT, LOOK_UP, CANCEL, EXPIRE }
    private boolean pending, lookingUp, sessionRequired;
    private long requestedAt;
    private int selected;

    void request(long now,int step) {
        if(pending)return;
        pending=true;
        requestedAt=now;
        choose(step);
    }

    void choose(int step) {
        if(pending)selected=Math.max(0,Math.min(AutoCarExtraGainPolicy.MAX_STEP,step));
    }

    int selected() { return selected; }

    // Only the first validated audio session may consume a queued selection.
    int consume() {
        int value=pending&&lookingUp?selected:0;
        reset();
        return value;
    }

    void request(long now) {
        request(now,0);
    }

    boolean pending() { return pending; }
    boolean canAttach(long now) {
        return pending && lookingUp && now >= requestedAt && now-requestedAt < WAIT_MS;
    }

    // Never broaden consent to the whole output if capture stops during lookup.
    void requireSession() { if(pending)sessionRequired=true; }
    boolean sessionRequired() { return sessionRequired; }

    Action poll(long now, boolean permitted, boolean playing) {
        if (!pending) return Action.NONE;
        if (!permitted) {
            reset();
            return Action.CANCEL;
        }
        if (now - requestedAt >= WAIT_MS) {
            reset();
            return Action.EXPIRE;
        }
        if (lookingUp) return Action.NONE;
        if (!playing) return Action.WAIT;
        lookingUp = true;
        return Action.LOOK_UP;
    }

    void reset() { pending = lookingUp = sessionRequired = false; selected=0; }
}
