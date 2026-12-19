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
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

/** Offline test APK only. Use a known media session on the disposable, silent CI emulator. */
public final class RecorderBoosterProbe extends Instrumentation {
    private boolean original;
    @Override public void onCreate(Bundle args) {
        original="original".equals(args.getString("mode"));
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
        if (view instanceof Button && ((Button)view).getText().toString().startsWith(label)) return view;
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

    private void click(Activity screen,String label) throws Exception {
        long deadline=SystemClock.elapsedRealtime()+4000;
        while(!onUi(()->{
            View v=control(screen.getWindow().getDecorView(),label);
            if(!screen.hasWindowFocus()||v==null||!v.isShown()||!v.isEnabled())return false;
            return v.performClick();
        })){
            require(SystemClock.elapsedRealtime()<deadline,"No enabled control: "+label);
            SystemClock.sleep(80);
        }
        waitForIdleSync();
    }

    private void authorize(Activity screen) throws Exception {
        click(screen,"Aumentar ganho extra");
        onUi(()->{
            for(View root : WindowInspector.getGlobalWindowViews()){
                Button accept=root.findViewById(android.R.id.button1);
                View check=control(root,"Entendo os riscos");
                if(accept==null||check==null||!accept.isShown())continue;
                require(!accept.isEnabled(),"gain enabled before consent");
                require(check instanceof CheckBox && !((CheckBox)check).isChecked(),
                        "consent checkbox not initially clear");
                // CompoundButton can toggle successfully while performClick returns false
                // when no OnClickListener is installed. Assert the actual UI state instead.
                check.performClick();
                require(((CheckBox)check).isChecked()&&accept.isEnabled(),"consent not recognized");
                require(accept.performClick(),"could not activate");
                return null;
            }
            throw new AssertionError("missing gain confirmation");
        });
        waitForIdleSync();
    }

    private void setSlider(Activity screen,int step) throws Exception {
        setSlider(screen,"Ganho adicional de áudio",step);
    }

    private void setSlider(Activity screen,String label,int step) throws Exception {
        onUi(()->{
            View v=control(screen.getWindow().getDecorView(),label);
            require(v instanceof SeekBar&&v.isEnabled(),"slider inactive");
            Bundle args=new Bundle();
            args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,(float)step);
            require(v.performAccessibilityAction(
                    AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args),
                    "slider refused adjustment");
            return null;
        });
    }

    private void exercise(Bundle report) throws Exception {
        Context app=getTargetContext();
        CarMicActivity screen=(CarMicActivity)startActivitySync(new Intent(app,CarMicActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        Intent mic=new Intent(app,CarMicService.class).setAction(CarMicService.ACTION_START)
                .putExtra(CarMicService.EXTRA_ORIGINAL_FOCUS,original);
        AudioManager audio=app.getSystemService(AudioManager.class);
        AudioTrack track=null;
        try{
            waitForIdleSync();
            SystemClock.sleep(500);
            require(onUi(()->control(screen.cabin,"Ativar Volume Booster").isShown()),"cabin not bound");
            app.startForegroundService(mic);
            long deadline=SystemClock.elapsedRealtime()+7000;
            while(!CarMicService.ready&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(100);
            long started=CarMicService.sessionStartedElapsedMs;
            require(started>=0&&CarMicService.ready,CarMicService.state);
            require(CarMicService.originalFocusSelected==original&&!CarMicService.usingFocus,"focus not released");
            int normal=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            short[] pcm = new short[48000];
            for (int i=0; i<pcm.length; i++) pcm[i]=(short)(16*Math.sin(2*Math.PI*440*i/48000.0));
            track = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(48000)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(2*pcm.length).setTransferMode(AudioTrack.MODE_STATIC).build();
            require(track.write(pcm,0,pcm.length)==pcm.length && track.setLoopPoints(0,pcm.length,-1)==0,"test signal");
            track.play();
            SystemClock.sleep(700);
            require(AutoCarExtraGainTrial.mediaPlaying(audio),"player not active");
            MicLevel.Reading level=CarMicService.inputLevel();
            require(level!=null && level.sampleRate==48000 && (level.channels==1 || level.channels==2),
                    "missing or invalid live PCM format");
            report.putInt("input_channels",level.channels);
            report.putInt("input_hz",level.sampleRate);
            final int session=track.getAudioSessionId();
            require(session>0,"invalid test session");
            // Substitute discovery only. The real signed APK owns the controls,
            // consent gate, audio effects, ramp, and microphone service.
            final class KnownTrack implements BoosterSessionSource {
                final java.util.function.Consumer<int[]> callback;
                boolean closed;
                KnownTrack(java.util.function.Consumer<int[]> c){callback=c;}
                public void start(){callback.accept(new int[]{session});}
                public void close(){closed=true;}
            }
            KnownTrack[] last={null};
            onUi(()->{
                screen.sessionSource=(activity,uids,listener)->last[0]=new KnownTrack(listener);
                return null;
            });
            authorize(screen);
            SystemClock.sleep(950);
            long t0=SystemClock.elapsedRealtime(),lastMove=t0;
            int lastHead=track.getPlaybackHeadPosition(),changes=0,stage=0;
            int requested=1;
            long updated=t0-1000;
            int peak=0;
            for(;;){
                long now=SystemClock.elapsedRealtime(),t=now-t0;
                if(stage==0&&t>=4500){
                    setSlider(screen,12); requested=12; stage++; updated=now;
                }else if(stage==1&&t>=12500){
                    click(screen,"Diminuir ganho extra"); requested=11; stage++; updated=now;
                }else if(stage==2&&t>=20000){
                    setSlider(screen,0); requested=0; stage++; updated=now;
                }else if(stage==3&&t>=23500){
                    click(screen,"Aumentar ganho extra"); requested=1; stage++; updated=now;
                }else if(stage==4&&t>=34000){
                    click(screen,"Desativar Booster");requested=-1;stage++;updated=now;
                    require(last[0]!=null&&last[0].closed,"session listener leaked");
                }else if(stage==5&&t>=37500){
                    KnownTrack previous=last[0];
                    authorize(screen);requested=1;stage++;updated=now;
                    onUi(()->{previous.callback.accept(new int[0]);return null;});
                }else if(stage==6&&t>=44000){
                    setSlider(screen,8);requested=8;stage++;updated=now;
                }else if(stage==7&&t>=50000){
                    boolean stereo=onUi(()->screen.extraGain.stereo());
                    if(stereo){
                        setSlider(screen,"Ganho do canal esquerdo • Motorista",5);
                        SystemClock.sleep(300);
                        require(onUi(()->screen.extraGain.confirmedLeft()<screen.extraGain.confirmedRight()),
                                "left cabin adjustment changed both channels");
                        setSlider(screen,"Ganho do canal direito • Carona",5);
                    }else{
                        setSlider(screen,"Ganho conjunto • Motorista",5);
                    }
                    report.putString("cabin",stereo?"stereo":"joint");
                    requested=5;stage++;updated=now;
                }
                require(track.getPlayState()==AudioTrack.PLAYSTATE_PLAYING,"player paused");
                int head=track.getPlaybackHeadPosition();
                if(head!=lastHead){lastHead=head;lastMove=now;changes++;}
                require(now-lastMove<2000,"stalled media cursor");
                require(CarMicService.ready&&CarMicService.sessionStartedElapsedMs==started
                        &&!CarMicService.usingFocus,"input interrupted: "+CarMicService.state);
                require(audio.getStreamVolume(AudioManager.STREAM_MUSIC)==normal,"normal volume changed");
                if(now-updated>1200||stage==0){
                    final int expected=requested;
                    int confirmed=onUi(()->{
                        AutoCarExtraGainTrial engine=screen.extraGain;
                        require(!engine.globalMix(),"global effect used");
                        if(expected<0){require(!engine.active(),"off failed");return 0;}
                        require(engine.active()&&engine.valid(audio),"inactive effect at "+expected);
                        int mb=AutoCarExtraGainPolicy.gain(expected,engine.ceiling());
                        require(engine.confirmedLeft()==mb&&engine.confirmedRight()==mb,
                                "incorrect gain: "+engine.confirmedLeft()+" vs "+mb);
                        return mb;
                    });
                    peak=Math.max(peak,confirmed);
                }
                if(t>=121000){
                    require(changes>300&&stage==8&&peak>0,"incomplete exercise");
                    report.putLong("duration_ms",t);
                    report.putInt("head_changes",changes);
                    report.putInt("peak_millibels",peak);
                    report.putString("mode",original?"original":"normal");
                    break;
                }
                SystemClock.sleep(225);
            }
            // A lost media session must tear down the gain only.
            onUi(()->{
                last[0].callback.accept(new int[0]);
                require(!screen.extraGain.active()&&last[0].closed,"session loss didn't release effect");
                return null;
            });
            SystemClock.sleep(350);
            require(track.getPlaybackHeadPosition()!=lastHead&&CarMicService.ready
                &&CarMicService.sessionStartedElapsedMs==started,"release interrupted playback");
            report.putString("checks","PASS_REAL_GAIN_AND_RECORDING");
        }finally{
            runOnMainSync(screen::finish);
            if(track!=null)track.release();
            app.stopService(mic);
            long until=SystemClock.elapsedRealtime()+4000;
            while(CarMicService.running&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(50);
            require(!CarMicService.running,"recorder did not shut down");
            require(CarMicService.inputLevel()==null,"meter outlived recording");
        }
    }
}
