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
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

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
            exercise(report);
            report.putString("probe", "PASS_RECORDER_AND_BOOSTER");
            code = Activity.RESULT_OK;
        } catch (Throwable failure) {
            report.putString("probe", "FAILED " + android.util.Log.getStackTraceString(failure));
        }
        finish(code, report);
    }

    private <T> T onUi(Callable<T> operation) throws Exception {
        // Propagate assertion failures to the instrumentation result instead of crashing the UI.
        FutureTask<T> task = new FutureTask<>(operation);
        runOnMainSync(task);
        return task.get();
    }

    private static View control(View view, String label) {
        if (view instanceof Button && label.contentEquals(((Button)view).getText())) return view;
        if (view.getContentDescription()!=null && view.getContentDescription().toString().startsWith(label))
            return view;
        if (view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for (int i=0; i<group.getChildCount(); i++) {
                View found=control(group.getChildAt(i),label);
                if (found!=null) return found;
            }
        }
        return null;
    }

    // Exercise the actual foreground view and consent dialog. Cancel each proposal.
    // This AVD does not grant Shizuku access. Test the scoped effect separately below.
    private void proposal(Activity screen, String label, String expected) throws Exception {
        long deadline=SystemClock.elapsedRealtime()+4000;
        while (!onUi(()->{
            View button=control(screen.getWindow().getDecorView(),label);
            if (!screen.hasWindowFocus() || button==null || !button.isShown() || !button.isEnabled()) return false;
            if (button instanceof SeekBar) {
                Bundle args=new Bundle();
                args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,2f);
                require(button.performAccessibilityAction(
                        AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args),
                        "slider refused adjustment");
            } else require(button.performClick(),"click ignored: "+label);
            return true;
        })) {
            require(SystemClock.elapsedRealtime()<deadline,"blocked with original focus: "+label);
            SystemClock.sleep(80);
        }
        waitForIdleSync();
        onUi(()->{
            for (View root : WindowInspector.getGlobalWindowViews()) {
                TextView message=root.findViewById(android.R.id.message);
                if (message==null || !message.isShown() || !message.getText().toString().startsWith(expected)) continue;
                Button positive=root.findViewById(android.R.id.button1);
                Button cancel=root.findViewById(android.R.id.button2);
                require(positive!=null && !positive.isEnabled(),"gain enabled before consent");
                require(cancel!=null && cancel.performClick(),"cannot cancel proposal");
                return null;
            }
            throw new AssertionError("no gain confirmation: "+label);
        });
        waitForIdleSync();
    }

    private void exercise(Bundle report) throws Exception {
        Context app = getTargetContext();
        Activity screen = startActivitySync(new Intent(app, CarMicActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        try {
            waitForIdleSync();
            SystemClock.sleep(500);
            exerciseMode(app,screen,false);
            report.putString("ordinary","PASS_SESSION_GAIN_AND_CONTINUITY");
            exerciseMode(app,screen,true);
            report.putString("original","PASS_FOCUS_CONTROLS_SESSION_GAIN_AND_CONTINUITY");
        } finally {
            runOnMainSync(screen::finish);
        }
    }

    private void exerciseMode(Context app, Activity screen, boolean original) throws Exception {
        Intent mic = new Intent(app, CarMicService.class).setAction(CarMicService.ACTION_START)
                .putExtra(CarMicService.EXTRA_ORIGINAL_FOCUS,original);
        AudioManager audio = app.getSystemService(AudioManager.class);
        AutoCarExtraGainTrial gain = new AutoCarExtraGainTrial();
        AudioTrack track = null;
        try {
            app.startForegroundService(mic);
            long deadline = SystemClock.elapsedRealtime() + 7000;
            while (!CarMicService.ready && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(100);
            long started = CarMicService.sessionStartedElapsedMs;
            require(started >= 0 && CarMicService.ready, CarMicService.state);
            require(CarMicService.originalFocusSelected==original && CarMicService.usingFocus==original,
                    "unexpected recorder focus: "+CarMicService.state);
            int normal = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            short[] pcm = new short[48000];
            for (int i=0; i<pcm.length; i++) pcm[i]=(short)(16*Math.sin(2*Math.PI*440*i/48000.0));
            track = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(48000)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(2*pcm.length).setTransferMode(AudioTrack.MODE_STATIC).build();
            require(track.write(pcm,0,pcm.length)==pcm.length && track.setLoopPoints(0,pcm.length,-1)==0,"test signal");
            // A second focus request here would release the exact focus under test.
            track.play();
            SystemClock.sleep(650);
            require(AutoCarExtraGainTrial.mediaPlaying(audio), "media not active");
            if (original) {
                proposal(screen,"Ativar Booster","Comece em 0%");
                proposal(screen,"Aumentar ganho extra","Ganho escolhido de 1%");
                proposal(screen,"Ganho adicional de áudio","Ganho escolhido de 2%");
                require(CarMicService.usingFocus && CarMicService.ready
                        && CarMicService.sessionStartedElapsedMs==started, "controls interrupted recorder or focus");
            }
            try {
                gain.start(audio,new int[0]);
                throw new AssertionError("accepted global effect during recording");
            } catch (IllegalStateException expected) {
                require(!gain.active(),"rejected global effect left active");
            }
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
                require(CarMicService.usingFocus==original, "recorder focus changed");
                require(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==normal, "volume changed");
            }
            int head = track.getPlaybackHeadPosition();
            gain.close();
            SystemClock.sleep(400);
            require(track.getPlaybackHeadPosition()!=head && CarMicService.ready && CarMicService.usingFocus==original
                    && CarMicService.sessionStartedElapsedMs==started, "release interrupted audio");
        } finally {
            gain.close();
            if (track!=null) track.release();
            app.stopService(mic);
            long deadline=SystemClock.elapsedRealtime()+4000;
            while (CarMicService.running && SystemClock.elapsedRealtime()<deadline) SystemClock.sleep(50);
            require(!CarMicService.running,"previous recorder still running");
            SystemClock.sleep(250);
        }
    }
}
