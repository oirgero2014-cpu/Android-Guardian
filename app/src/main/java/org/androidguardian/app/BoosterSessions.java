package org.androidguardian.app;

import android.app.Activity;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;
import java.util.function.Consumer;

/**
 * Scoped to one foreground Booster activation. A playback event is only a trigger:
 * the selected player UIDs must be confirmed again before attaching to new sessions.
 */
final class BoosterSessions extends AudioManager.AudioPlaybackCallback implements BoosterSessionSource {
    private final Activity activity;
    private final AudioManager audio;
    private final int[] uids;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Consumer<int[]> onChange;
    private final Runnable refresh = this::read;
    private final AutoCarMediaSessionSelector.Changes changes = new AutoCarMediaSessionSelector.Changes();
    private long lastRead;
    private boolean registered, reading, dirty, closed;
    private boolean retryInitial=true;
    private CarAudioDiagnosticBridge bridge;

    BoosterSessions(Activity activity, int[] uids, Consumer<int[]> onChange) {
        this.activity = activity;
        this.audio = activity.getSystemService(AudioManager.class);
        this.uids = uids.clone();
        this.onChange = onChange;
    }

    @Override public void start() {
        if (uids.length != 0 && audio != null && shizuku()) {
            try {
                audio.registerAudioPlaybackCallback(this, main);
                registered = true;
            } catch (RuntimeException ignored) { /* Initial lookup is still possible. */ }
            read();
        } else {
            complete("");
        }
    }

    private boolean shizuku() {
        return ShizukuUsage.state(activity) == ShizukuUsage.State.AUTHORIZED;
    }

    @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
        if (closed) return;
        if (reading) dirty = true;
        else schedule();
    }

    private void schedule() {
        // Coalesce player handovers and avoid repeated reads during a burst of changes.
        if (!main.hasCallbacks(refresh)) {
            main.postDelayed(refresh, Math.max(450L, lastRead + 2000L - SystemClock.elapsedRealtime()));
        }
    }

    private void read() {
        if (closed || reading) return;
        lastRead = SystemClock.elapsedRealtime();
        reading = true;
        if (!shizuku()) {
            complete("");
            return;
        }
        try {
            bridge = new CarAudioDiagnosticBridge(activity);
            bridge.readSessions(uids, value -> {
                if (closed) return;
                bridge.close();
                bridge = null;
                complete(shizuku() ? value : "");
            });
        } catch (RuntimeException unavailable) {
            if (bridge != null) { bridge.close(); bridge = null; }
            if (reading && !closed) complete("");
        }
    }

    private void complete(String value) {
        if (closed) return;
        reading = false;
        // One bounded recheck for a player that has only just started. Never
        // retry an established session loss or broaden it to the output mix.
        if (retryInitial && value.isEmpty() && uids.length>0 && shizuku()) {
            retryInitial=false;
            dirty=false;
            schedule();
            return;
        }
        retryInitial=false;
        int[] next = changes.update(value);
        if (next != null) onChange.accept(next);
        if (!closed && dirty) {
            dirty = false;
            schedule();
        }
    }

    @Override public void close() {
        closed = true;
        main.removeCallbacks(refresh);
        if (registered) {
            try { audio.unregisterAudioPlaybackCallback(this); } catch (RuntimeException ignored) { }
            registered = false;
        }
        if (bridge != null) { bridge.close(); bridge = null; }
    }
}
