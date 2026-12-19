package org.androidguardian.fixture;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.*;
import android.util.Log;

/** Emulator fixture. No microphone, storage, network or real media files. */
public class Player extends Activity {
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        startForegroundService(new Intent(this, Playback.class));
    }

    public static class Playback extends Service {
        private static final String TAG="GuardianFixture";
        private final Handler main = new Handler(Looper.getMainLooper());
        private AudioManager audio;
        private MediaSession session;
        private AudioTrack track;
        private AudioFocusRequest request;
        private boolean destroyed;
        private int audioAttempts;
        @Override public IBinder onBind(Intent intent) {return null;}
        @Override public void onCreate(){
            super.onCreate();
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("fixture","Test",NotificationManager.IMPORTANCE_LOW));
            startForeground(1,new Notification.Builder(this,"fixture").setContentTitle("Emulator test")
                .setSmallIcon(android.R.drawable.ic_media_play).build());
            audio=getSystemService(AudioManager.class);
            AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(change->{ if(change<0)pause(); },main).build();
            initializeAudio(attrs);
        }
        private void initializeAudio(AudioAttributes attrs){
            if(destroyed)return;
            short[] signal=new short[48000];
            for(int i=0;i<signal.length;i++)signal[i]=(short)(20*Math.sin(2*Math.PI*440*i/48000.0));
            AudioTrack candidate=null;
            try{
                candidate=new AudioTrack.Builder().setAudioAttributes(attrs)
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setSampleRate(48000).build())
                    .setBufferSizeInBytes(signal.length*2).setTransferMode(AudioTrack.MODE_STATIC).build();
                // A static AudioTrack starts in STATE_NO_STATIC_DATA until
                // the first successful write; validate it after loading PCM.
                if(candidate.write(signal,0,signal.length)!=signal.length
                        ||candidate.getState()!=AudioTrack.STATE_INITIALIZED
                        ||candidate.setLoopPoints(0,signal.length,-1)!=0)
                    throw new IllegalStateException("Fixture audio unavailable");
                track=candidate;
            }catch(UnsupportedOperationException|IllegalStateException error){
                if(candidate!=null)candidate.release();
                if(++audioAttempts>=12){
                    Log.e(TAG,"Fixture audio unavailable after retries",error);
                    stopSelf();
                }else{
                    Log.w(TAG,"Fixture audio not ready; retry "+audioAttempts);
                    main.postDelayed(()->initializeAudio(attrs),750);
                }
                return;
            }
            session=new MediaSession(this,"GuardianFixture");
            session.setCallback(new MediaSession.Callback(){
                @Override public void onSkipToNext(){ Log.i(TAG,"NEXT command"); }
                @Override public void onSkipToPrevious(){ Log.i(TAG,"PREVIOUS command"); }
                @Override public void onCustomAction(String action, Bundle extras){ Log.i(TAG,"MODE "+action); }
                @Override public void onPlay(){ Log.i(TAG,"PLAY command"); play(); }
                @Override public void onPause(){ Log.i(TAG,"PAUSE command"); pause(); }
            },main);
            session.setActive(true);
            play();
            main.postDelayed(()->{pause();Log.i(TAG,"READY");},1200);
            main.post(new Runnable(){
                @Override public void run(){
                    Log.i(TAG,"state="+track.getPlayState()+" head="+track.getPlaybackHeadPosition()+" ms="+SystemClock.elapsedRealtime());
                    main.postDelayed(this,750);
                }
            });
        }
        private void state(int value){
            session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PLAY_PAUSE
                    |PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .addCustomAction("fixture_shuffle","Embaralhar fila",android.R.drawable.ic_media_play)
                .addCustomAction("fixture_repeat","Repetir faixa",android.R.drawable.ic_media_play)
                .setState(value,0,value==PlaybackState.STATE_PLAYING?1f:0f).build());
        }
        private void play(){
            if(audio.requestAudioFocus(request)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
                Log.e(TAG,"focus refused");return;
            }
            track.play();state(PlaybackState.STATE_PLAYING);
        }
        private void pause(){
            track.pause();state(PlaybackState.STATE_PAUSED);audio.abandonAudioFocusRequest(request);
        }
        @Override public void onDestroy(){
            destroyed=true;
            main.removeCallbacksAndMessages(null);
            if(track!=null&&session!=null)pause();
            if(track!=null)track.release();
            if(session!=null)session.release();
            super.onDestroy();
        }
    }
}
