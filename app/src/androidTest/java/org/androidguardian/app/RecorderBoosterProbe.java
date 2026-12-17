package org.androidguardian.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;

/** Offline test APK only. Use a known media session on the disposable, silent CI emulator. */
public final class RecorderBoosterProbe extends Instrumentation {
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    @Override public void onStart() {
        Bundle report = new Bundle();
        int code = Activity.RESULT_CANCELED;
        try {
            require(Build.HARDWARE.startsWith("ranchu") || Build.HARDWARE.startsWith("goldfish"),
                    "Emulator only");
            exercise();
            report.putString("probe", "PASS_RECORDER_AND_BOOSTER");
            code = Activity.RESULT_OK;
        } catch (Throwable failure) {
            report.putString("probe", "FAILED " + android.util.Log.getStackTraceString(failure));
        }
        finish(code, report);
    }

    private void exercise() {
        Context app = getTargetContext();
        Activity screen = startActivitySync(new Intent(app, CarMicActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        Intent mic = new Intent(app, CarMicService.class).setAction(CarMicService.ACTION_START);
        AudioManager audio = app.getSystemService(AudioManager.class);
        AutoCarExtraGainTrial gain = new AutoCarExtraGainTrial();
        AudioTrack track = null;
        try {
            waitForIdleSync();
            SystemClock.sleep(500);
            app.startForegroundService(mic);
            long deadline = SystemClock.elapsedRealtime() + 7000;
            while (!CarMicService.ready && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(100);
            long started = CarMicService.sessionStartedElapsedMs;
            require(started >= 0 && CarMicService.ready, CarMicService.state);
            int normal = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            short[] pcm = new short[48000];
            for (int i=0; i<pcm.length; i++) pcm[i]=(short)(16*Math.sin(2*Math.PI*440*i/48000.0));
            track = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(48000)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(2*pcm.length).setTransferMode(AudioTrack.MODE_STATIC).build();
            require(track.write(pcm,0,pcm.length)==pcm.length && track.setLoopPoints(0,pcm.length,-1)==0,"test signal");
            track.play();
            SystemClock.sleep(650);
            require(AutoCarExtraGainTrial.mediaPlaying(audio), "media not active");
            gain.start(audio,new int[]{track.getAudioSessionId()});
            require(!gain.globalMix(), "global effect with microphone");
            for (int step : new int[]{0,2,4,6,4,2,0}) {
                int head = track.getPlaybackHeadPosition();
                gain.adjust(audio,step,step);
                SystemClock.sleep(350);
                require(gain.valid(audio) && (gain.confirmedLeft()>0)==(step>0)
                        && gain.confirmedLeft()==gain.confirmedRight(), "gain not confirmed");
                require(track.getPlaybackHeadPosition()!=head, "player stalled");
                require(CarMicService.ready && CarMicService.sessionStartedElapsedMs==started, "recorder interrupted");
                require(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==normal, "volume changed");
            }
            int head = track.getPlaybackHeadPosition();
            gain.close();
            SystemClock.sleep(400);
            require(track.getPlaybackHeadPosition()!=head && CarMicService.ready
                    && CarMicService.sessionStartedElapsedMs==started, "release interrupted audio");
        } finally {
            gain.close();
            if (track!=null) track.release();
            app.stopService(mic);
            runOnMainSync(screen::finish);
        }
    }
}
