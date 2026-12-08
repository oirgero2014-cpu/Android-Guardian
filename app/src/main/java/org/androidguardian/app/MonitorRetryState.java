package org.androidguardian.app;

/** Main-thread state; at most one outstanding remote read, with bounded retry delay. */
final class MonitorRetryState {
    private boolean pending;
    private int streak, timeouts;
    private String lastReason = "nenhum";
    boolean beginRead() {
        if (pending) return false;
        pending = true;
        return true;
    }
    void endRead() { pending = false; }
    boolean readPending() { return pending; }
    void failure(String reason) {
        if (streak < Integer.MAX_VALUE) streak++;
        if ("tempo limite da consulta excedido".equals(reason) && timeouts < Integer.MAX_VALUE) timeouts++;
        lastReason = reason;
    }
    void success() { streak = 0; }
    int streak() { return streak; }
    int timeouts() { return timeouts; }
    String lastReason() { return lastReason; }
    long delayMillis() { return 60_000L * Math.max(1, Math.min(3, streak)); }
}
