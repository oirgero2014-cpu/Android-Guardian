package org.androidguardian.app;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.os.*;
import java.util.Arrays;

public final class CarMicService extends Service {
    static volatile boolean running, assisted;
    static volatile int secondsLeft;
    static volatile String state="Pronto para testar o som do carro";
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean active;
    private static final String CHANNEL="guardian_mic_test";
    private static final long LIMIT=300000L;
    private long end;
    static volatile boolean usingFocus;
    private AudioFocusRequest request;
    private volatile String focusStatus="";
    private void requestFocus(){
        AudioAttributes attrs=new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs).setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(change->{
                if(request==null)return;
                if(change==AudioManager.AUDIOFOCUS_LOSS){
                    releaseFocus();
                    focusStatus="Foco cedido";
                }else focusStatus=change==AudioManager.AUDIOFOCUS_GAIN?"Foco concedido":"Foco suspenso";
            },main).build();
        int result=getSystemService(AudioManager.class).requestAudioFocus(request);
        focusStatus=result==AudioManager.AUDIOFOCUS_REQUEST_GRANTED?"Foco concedido":"Foco negado";
    }
    private void releaseFocus(){
        AudioFocusRequest old=request;
        request=null;
        if(old!=null)getSystemService(AudioManager.class).abandonAudioFocusRequest(old);
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null||"stop".equals(i.getAction())){
            finishTest("Teste encerrado.");return START_NOT_STICKY;
        }
        if(active)return START_NOT_STICKY;
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Teste de microfone",NotificationManager.IMPORTANCE_LOW));
            if(!nm.areNotificationsEnabled()||nm.getNotificationChannel(CHANNEL).getImportance()==0){
                finishTest("Ative as notificações do teste.");return START_NOT_STICKY;
            }
            assisted=i.getBooleanExtra("playAssist",false);
            PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,CarMicService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
            PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,CarMicActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
            startForeground(12022,new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.guardian_audio_tile).setOngoing(true)
                .setContentTitle(assisted?"AutoCar · Microfone ativo com a música":"Guardian Audio · Teste de microfone")
                .setContentText("Descartando áudio sem salvar. Até 5 minutos.")
                .setContentIntent(open).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Desligar",stop).build()).build());
            usingFocus=!assisted&&i.getBooleanExtra("focus",false);
            if(usingFocus)requestFocus();
            active=true;secondsLeft=300;running=true;state="Iniciando microfone…";
            end=SystemClock.elapsedRealtime()+LIMIT;
            main.postDelayed(()->finishTest("Tempo de teste concluído."),LIMIT);
            new Thread(this::capture,"GuardianMicTest").start();
        }catch(RuntimeException e){finishTest("Não foi possível iniciar o serviço de microfone.");}
        return START_NOT_STICKY;
    }
    private AudioRecord openMic(int mask){
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException();
        AudioRecord r=new AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC)
            .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(48000).setChannelMask(mask).build()).build();
        try{
            r.startRecording();
            if(r.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
            return r;
        }catch(RuntimeException e){r.release();throw e;}
    }
    private void capture(){
        AudioRecord r=null;
        short[] buffer=new short[1920];
        String reason="Tempo de teste concluído.";
        try{
            AudioManager am=getSystemService(AudioManager.class);
            if(!active)return;
            if(am.isMicrophoneMute()||am.getMode()!=AudioManager.MODE_NORMAL){
                reason="Microfone indisponível ou chamada em andamento.";return;
            }
            try{r=openMic(AudioFormat.CHANNEL_IN_STEREO);}
            catch(RuntimeException e){if(!active)return;r=openMic(AudioFormat.CHANNEL_IN_MONO);}
            String format="48 kHz · "+(r.getChannelCount()==2?"estéreo":"mono");
            long check=SystemClock.elapsedRealtime()+1000;
            long lastMusic=SystemClock.elapsedRealtime();
            boolean signal=false;
            while(active && SystemClock.elapsedRealtime()<end){
                int n=r.read(buffer,0,buffer.length,AudioRecord.READ_NON_BLOCKING);
                for(int j=0;j<n&&!signal;j++)signal=buffer[j]!=0;
                Arrays.fill(buffer,(short)0);
                if(n<0){reason="Leitura do microfone interrompida.";break;}
                long now=SystemClock.elapsedRealtime();
                if(now>=check){
                    if(assisted&&am.isMusicActive())lastMusic=now;
                    if(AutoCarPlayPolicy.idle(assisted,now,lastMusic)){
                        reason="Microfone desligado por falta de reprodução.";break;
                    }
                    if(am.isMicrophoneMute()||am.getMode()!=AudioManager.MODE_NORMAL){
                        reason="Teste interrompido por chamada ou microfone bloqueado.";break;
                    }
                    AudioRecordingConfiguration cfg=r.getActiveRecordingConfiguration();
                    if(cfg!=null&&cfg.isClientSilenced()){
                        reason="O Android silenciou o microfone do Guardian.";break;
                    }
                    String msg=(usingFocus?focusStatus+" · ":"")+(signal?"Sinal no microfone":"Sem sinal no microfone")+" · "+format+" · "+((end-now+999)/1000)+" s restantes";
                    main.post(()->{if(active){secondsLeft=(int)((end-now+999)/1000);state=msg;}});
                    signal=false;check=now+1000;
                }
                if(n==0)SystemClock.sleep(10);
            }
        }catch(RuntimeException e){reason="Falha na captura. Verifique o acesso ao microfone.";}
        finally{
            Arrays.fill(buffer,(short)0);
            if(r!=null)r.release();
            String result=reason;
            main.post(()->{if(active)finishTest(result);});
        }
    }
    private void finishTest(String message){
        active=false;running=false;assisted=false;state=message;
        releaseFocus();
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        releaseFocus();
        main.removeCallbacksAndMessages(null);
        if(active){active=false;running=false;assisted=false;state="Teste encerrado.";}
        super.onDestroy();
    }
}
