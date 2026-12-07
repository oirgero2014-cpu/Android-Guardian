package org.androidguardian.app;

/** Wake catch-up only while a user-started session is running, never overlapping a query. */
final class WakeRefreshPolicy {
    private WakeRefreshPolicy() {}
    static boolean shouldRefresh(boolean active, boolean busy, long lastAttempt, long now, long interval) {
        return active && !busy && (lastAttempt < 0 || (now >= lastAttempt && now - lastAttempt >= interval));
    }
}
