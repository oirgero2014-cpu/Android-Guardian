package org.androidguardian.app;

import android.media.AudioManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioPlaybackConfiguration;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.LoudnessEnhancer;
import java.util.ArrayList;
import java.util.HashSet;

/** Applies reversible gain to known sessions or the experimental global fallback. Never writes the system volume. */
final class AutoCarExtraGainTrial {
    private abstract static class AndroidOutput<T extends AudioEffect> implements BoosterStage.Output {
        final T effect;
        boolean owned;
        AndroidOutput(T effect) { this.effect = effect; }

        final void requireControl(boolean enabled) {
            if (!effect.hasControl() || effect.getEnabled() != enabled)
                throw new IllegalStateException("Effect unavailable or already in use");
        }

        @Override public void enable(boolean enabled) {
            if (!effect.hasControl() || effect.setEnabled(enabled) != AudioEffect.SUCCESS)
                throw new IllegalStateException("Effect rejected state");
        }

        abstract void restore();

        @Override public void release() {
            try {
                if (owned && effect.hasControl()) {
                    try { effect.setEnabled(false); }
                    finally { restore(); }
                }
            } finally { effect.release(); }
        }

        final void verifyGain(float actualMb, int requestedMb) {
            if (!Float.isFinite(actualMb) || actualMb < 0 || Math.abs(actualMb - requestedMb) > 1f)
                throw new IllegalStateException("Gain not accepted");
        }
    }

    private static final class Limited extends AndroidOutput<DynamicsProcessing> {
        final int channels;
        Limited(int session) {
            super(new DynamicsProcessing(-1, session, new DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2,
                    false, 0, false, 0, false, 0, true)
                    .setInputGainAllChannelsTo(0f)
                    .setLimiterAllChannelsTo(new DynamicsProcessing.Limiter(
                            true, true, 0, 1f, 100f, 20f, -1.5f, 0f)).build()));
            try {
                requireControl(false);
                channels = effect.getChannelCount();
                if (channels <= 0) throw new IllegalStateException("No channel");
                owned = true;
            } catch (RuntimeException failure) {
                effect.release();
                throw failure;
            }
        }
        @Override public void check(int left, int right, boolean enabled) {
            requireControl(enabled);
            if (effect.getChannelCount() != channels || (channels != 2 && left != right))
                throw new IllegalStateException("Channel layout changed");
            for (int i = 0; i < channels; i++) {
                DynamicsProcessing.Limiter limiter = effect.getLimiterByChannelIndex(i);
                if (!limiter.isInUse() || !limiter.isEnabled() || !(limiter.getThreshold() <= -1f)
                        || !(limiter.getRatio() >= 19f) || !(limiter.getPostGain() <= 0f))
                    throw new IllegalStateException("Limiter unavailable");
                verifyGain(effect.getInputGainByChannelIndex(i) * 100f, i == 1 ? right : left);
            }
        }
        @Override public void write(int left, int right) {
            if (channels == 2) {
                effect.setInputGainbyChannel(0, left / 100f);
                effect.setInputGainbyChannel(1, right / 100f);
            } else {
                effect.setInputGainAllChannelsTo(left / 100f);
            }
        }
        @Override void restore() { effect.setInputGainAllChannelsTo(0f); }
    }

    private static final class Basic extends AndroidOutput<LoudnessEnhancer> {
        final int saved;
        Basic(int session) {
            super(new LoudnessEnhancer(session));
            try {
                requireControl(false);
                float prior = effect.getTargetGain();
                if (!Float.isFinite(prior)) throw new IllegalStateException("Invalid target");
                saved = Math.round(prior);
                owned = true;
                effect.setTargetGain(0);
            } catch (RuntimeException failure) {
                release();
                throw failure;
            }
        }
        @Override public void check(int left, int right, boolean enabled) {
            requireControl(enabled);
            if (left != right || left > AutoCarExtraGainPolicy.BASIC_MB)
                throw new IllegalStateException("Unsupported target");
            verifyGain(effect.getTargetGain(), left);
        }
        @Override public void write(int left, int right) {
            if (left != right || left > AutoCarExtraGainPolicy.BASIC_MB)
                throw new IllegalStateException("Unsupported target");
            effect.setTargetGain(left);
        }
        @Override void restore() { effect.setTargetGain(saved); }
    }

    private BoosterStage stage;
    private final AudioAttributes music=new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final HashSet<Integer> outputIds=new HashSet<>();

    // Dropping a car connection can leave a player running on the handset or headphones.
    // Never carry a user's amplification consent across a detected route change.
    private HashSet<Integer> outputs(AudioManager audio) {
        HashSet<Integer> ids=new HashSet<>();
        for(AudioDeviceInfo device:audio.getAudioDevicesForAttributes(music))ids.add(device.getId());
        return ids;
    }
    private boolean global, limited, stereo;
    boolean active() { return stage != null; }
    boolean globalMix() { return active() && global; }
    boolean stereo() { return active() && stereo; }
    int ceiling() { return limited ? AutoCarExtraGainPolicy.MAX_GAIN_MB : AutoCarExtraGainPolicy.BASIC_MB; }
    String modeLabel() {
        if (limited) return stereo ? "Estéreo E/D · limitador" : "Ganho conjunto · limitador";
        return global ? "Global experimental · até +3 dB" : "Por sessão · até +3 dB";
    }

    // Some routes lag or omit the legacy music flag. Count only active media,
    // never a notification, navigation prompt, microphone or a mere play request.
    static boolean mediaPlaying(AudioManager audio) {
        if (audio == null) return false;
        try { if (audio.isMusicActive()) return true; }
        catch (RuntimeException unavailable) { /* Try the playback list independently. */ }
        try {
            for (AudioPlaybackConfiguration entry : audio.getActivePlaybackConfigurations()) {
                if (entry == null) continue;
                AudioAttributes attributes = entry.getAudioAttributes();
                if (attributes != null && attributes.getUsage() == AudioAttributes.USAGE_MEDIA)
                    return true;
            }
        } catch (RuntimeException unavailable) { /* No verified playback. */ }
        return false;
    }

    static boolean allowed(AudioManager audio) {
        return routeAllowed(audio) && mediaPlaying(audio);
    }

    static boolean routeAllowed(AudioManager audio) {
        return audio != null && audio.getMode() == AudioManager.MODE_NORMAL
                && AutoCarExtraGainPolicy.allowed(audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC), audio.isVolumeFixed());
    }

    private void attach(int[] targets, boolean useLimiter) {
        ArrayList<BoosterStage.Output> outputs = new ArrayList<>();
        boolean independent = useLimiter;
        try {
            for (int session : targets) {
                if (useLimiter) {
                    Limited output = new Limited(session);
                    outputs.add(output);
                    independent &= output.channels == 2;
                } else {
                    outputs.add(new Basic(session));
                }
            }
            BoosterStage candidate = new BoosterStage(outputs.toArray(new BoosterStage.Output[0]));
            candidate.check();
            stage = candidate;
            limited = useLimiter;
            stereo = independent;
        } catch (RuntimeException failure) {
            for (BoosterStage.Output output : outputs) {
                try { output.release(); } catch (RuntimeException ignored) { }
            }
            throw failure;
        }
    }

    // A read-only route predicate is the only connection to the recorder.
    // This engine never gets the service, player, audio focus or a media control.
    interface Guard { boolean allows(boolean mix); }
    private final Guard guard;
    AutoCarExtraGainTrial(Guard guard) { this.guard=guard; }

    void start(AudioManager audio, int[] sessions) {
        if (active() || !allowed(audio)) throw new IllegalStateException("Unavailable");
        if (sessions == null || sessions.length > AutoCarMediaSessionSelector.MAX_SESSIONS)
            throw new IllegalStateException("Invalid sessions");
        HashSet<Integer> ids = new HashSet<>();
        for (int id : sessions)
            if (id <= 0 || !ids.add(id)) throw new IllegalStateException("Invalid session");
        if (!guard.allows(sessions.length == 0)) throw new IllegalStateException("Recorder needs a media session");
        outputIds.clear();
        outputIds.addAll(outputs(audio));
        global = sessions.length == 0;
        if (global) {
            attach(new int[]{0}, false);
        } else {
            try { attach(sessions, true); }
            catch (RuntimeException unavailable) { attach(sessions, false); }
        }
        try {
            if (!valid(audio)) throw new IllegalStateException("Route changed");
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    boolean valid(AudioManager audio) {
        if (!active() || !guard.allows(global) || !allowed(audio)) return false;
        if(!outputIds.equals(outputs(audio)))return false;
        stage.check();
        return true;
    }

    void adjust(AudioManager audio, int leftStep, int rightStep) {
        if (!active() || !guard.allows(global) || !allowed(audio)) throw new IllegalStateException("Trial interrupted");
        int left = AutoCarExtraGainPolicy.gain(leftStep, ceiling());
        int right = AutoCarExtraGainPolicy.gain(rightStep, ceiling());
        if (!stereo && left != right) throw new IllegalStateException("Independent channels unavailable");
        stage.set(left, right);
    }
    int confirmedLeft() { return active() ? stage.left() : 0; }
    int confirmedRight() { return active() ? stage.right() : 0; }
    void close() {
        if (stage != null) stage.close();
        stage = null;
        outputIds.clear();
        global = limited = stereo = false;
    }
}
