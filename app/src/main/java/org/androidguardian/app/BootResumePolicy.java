package org.androidguardian.app;

/** Explicit opt-in is required, including on upgrades from versions without boot support. */
final class BootResumePolicy {
    static boolean shouldResume(boolean bootCompleted, boolean optedIn) {
        return bootCompleted && optedIn;
    }
}
