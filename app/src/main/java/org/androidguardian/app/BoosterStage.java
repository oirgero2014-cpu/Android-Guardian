package org.androidguardian.app;

/**
 * A gain step is committed only after every attached effect accepts it.
 * At zero, bypass the DSP entirely (even a unity-gain limiter can change peaks).
 * All lifecycle calls run on the foreground activity's main thread.
 */
final class BoosterStage {
    interface Output {
        void check(int leftMb, int rightMb, boolean enabled);
        void write(int leftMb, int rightMb);
        void enable(boolean enabled);
        void release();
    }

    private final Output[] outputs;
    private int leftMb, rightMb;
    private boolean closed;

    BoosterStage(Output[] outputs) {
        if (outputs.length == 0) throw new IllegalArgumentException("No audio session");
        this.outputs = outputs.clone();
    }

    int left() { return leftMb; }
    int right() { return rightMb; }
    private boolean enabled() { return leftMb != 0 || rightMb != 0; }

    void check() {
        if (closed) throw new IllegalStateException("Booster closed");
        for (Output output : outputs) output.check(leftMb, rightMb, enabled());
    }

    void set(int left, int right) {
        try {
            check();
            if (left < 0 || right < 0 || Math.max(left, right) > AutoCarExtraGainPolicy.MAX_GAIN_MB)
                throw new IllegalArgumentException("Invalid gain");
            if (leftMb == left && rightMb == right) return;
            boolean on = left != 0 || right != 0;
            for (Output output : outputs) {
                if (!on) output.enable(false);
                output.write(left, right);
                if (on && !enabled()) {
                    // Verify both the gain and the limiter before any boosted sample.
                    output.check(left, right, false);
                    output.enable(true);
                }
                output.check(left, right, on);
            }
            leftMb = left;
            rightMb = right;
        } catch (RuntimeException rejected) {
            close();
            throw rejected;
        }
    }

    void close() {
        if (closed) return;
        closed = true;
        leftMb = rightMb = 0;
        for (Output output : outputs) {
            try { output.release(); } catch (RuntimeException ignored) { }
        }
    }
}
