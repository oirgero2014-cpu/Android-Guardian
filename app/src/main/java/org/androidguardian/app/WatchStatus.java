package org.androidguardian.app;

/** Classifies observations without treating missing evidence as a failure. */
public final class WatchStatus {
    private WatchStatus() {}
    public enum State {
        DISABLED, ENABLED_UNVERIFIED, CONNECTED, BINDING, INTERRUPTED, UNKNOWN
    }
    public static State classify(Boolean enabled, Boolean bound,
                                 Boolean binding, Boolean crashed) {
        if (enabled == null) return State.UNKNOWN;
        if (!enabled) return State.DISABLED;
        if (Boolean.TRUE.equals(bound)) return State.CONNECTED;
        if (Boolean.TRUE.equals(binding)) return State.BINDING;
        if (Boolean.TRUE.equals(crashed)) return State.INTERRUPTED;
        if (Boolean.FALSE.equals(bound) && Boolean.FALSE.equals(binding))
            return State.INTERRUPTED;
        return State.ENABLED_UNVERIFIED;
    }
}
