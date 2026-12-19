package org.androidguardian.app;

/** A single recorder owns the meter. Only the peak of the last short window crosses threads. */
final class MicLevel {
    static final int DEFAULT = 50;
    static final long WINDOW_MS = 200;
    private volatile Reading latest;
    private long start = -1;
    private int peak;

    static final class Reading {
        final long time;
        final int channels, sampleRate;
        final double db;
        Reading(long time, int peak, int channels, int sampleRate) {
            this.time = time;
            this.channels = channels;
            this.sampleRate = sampleRate;
            db = peak == 0 ? Double.NEGATIVE_INFINITY : 20 * Math.log10(peak / 32768.0);
        }

        boolean detected(int sensitivity) {
            return db >= threshold(sensitivity);
        }
    }

    static int threshold(int sensitivity) {
        return -12 - Math.round(.6f * Math.max(0, Math.min(100, sensitivity)));
    }

    // Called only by the capture thread, before clearing the reusable PCM16 buffer.
    void accept(short[] pcm, int count, long now, int channels, int sampleRate) {
        if (count <= 0) return;
        if (start < 0 || now - start > 3 * WINDOW_MS) {
            start = now;
            peak = 0;
        }
        for (int i = 0; i < count; i++) peak = Math.max(peak, Math.abs((int)pcm[i]));
        if (now - start >= WINDOW_MS) {
            latest = new Reading(now, peak, channels, sampleRate);
            peak = 0;
            start = now;
        }
    }

    void reset() {
        latest = null;
        start = -1;
        peak = 0;
    }

    Reading current(long now) {
        Reading value = latest;
        return value != null && now >= value.time && now - value.time < 3 * WINDOW_MS ? value : null;
    }
}
