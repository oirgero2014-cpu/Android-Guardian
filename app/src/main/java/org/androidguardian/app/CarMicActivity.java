package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.*;
import java.util.Arrays;

/** Visible-only experiment. No samples cross the worker boundary. */
public final class CarMicActivity extends Activity {
    private static final int GREEN=0xff62f3a3, LIGHT=0xffb8ccc2, WHITE=0xfff7fffa;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile AudioRecord current;
    private LinearLayout card;
    private TextView status, detail, power;
    private Button toggle;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int bg,int stroke,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(bg);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);
        return d;
    }
    private TextView text(LinearLayout p,String s,int size,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(bold?WHITE:LIGHT);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(5),0,dp(5));
        t.setGravity(p==card?Gravity.CENTER:Gravity.START);
        p.addView(t,-1,-2);return t;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xff081610);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22),dp(24),dp(22),dp(20));scroll.addView(body);
        text(body,"Android Guardian",16,true).setTextColor(GREEN);
        text(body,"Guardian Audio",27,true);
        text(body,"Android Auto · Teste com o carro parado",15,false);
        card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
        card.setPadding(dp(16),dp(20),dp(16),dp(16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(16),0,dp(16));body.addView(card,lp);
        power=text(card,"⏻",42,false);power.setImportantForAccessibility(2);
        power.setLayoutParams(new LinearLayout.LayoutParams(dp(88),dp(88)));
        status=text(card,"",20,true);status.setAccessibilityLiveRegion(1);
        detail=text(card,"",15,false);
        toggle=new Button(this);toggle.setAllCaps(false);toggle.setTextSize(17);toggle.setMinHeight(dp(56));
        toggle.setTypeface(Typeface.DEFAULT_BOLD);card.addView(toggle,-1,-2);
        toggle.setOnClickListener(v->{if(current!=null)stopTest(null);else startTest();});
        text(body,"Sem salvar gravações",17,true);
        text(body,"O áudio é descartado na hora. Nenhum arquivo é criado ou enviado.",15,false);
        text(body,"Parada automática",17,true);
        text(body,"O teste para ao sair desta tela ou bloquear o celular. O microfone pode interferir em chamadas e mensagens de voz.",15,false);
        text(body,"Use apenas com o Android Auto conectado. Desligue antes de desconectar. O teste não garante a volta do som.",14,false);
        setContentView(scroll);showState(null);
    }
    private void showState(String message){
        boolean on=current!=null;
        int edge=on?GREEN:LIGHT;
        power.setTextColor(edge);power.setBackground(shape(0xff183e2b,edge,48));
        card.setBackground(shape(on?0xff103925:0xff142920,on?0xff459767:0xff345444,22));
        status.setTextColor(on?GREEN:WHITE);
        status.setText(on?"Microfone ligado":"Microfone desligado");
        detail.setText(message!=null?message:on?"Captando e descartando o áudio":"Pronto para testar o som do carro");
        toggle.setText(on?"Desligar microfone":"Ligar microfone");
        toggle.setTextColor(on?0xff772d20:0xff062415);
        int bg=on?0xffffe5dd:GREEN;toggle.setBackground(shape(bg,bg,16));
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81)showState(results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED
            ?"Permissão concedida. Toque em Ligar microfone para iniciar.":"Sem permissão para usar o microfone.");
    }
    private void startTest(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},81);return;
        }
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null||audio.isMicrophoneMute()||audio.getMode()!=AudioManager.MODE_NORMAL){
            showState("Microfone indisponível ou chamada em andamento.");return;
        }
        AudioRecord r=null;
        try{
            r=new AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()).build();
            r.startRecording();
            if(r.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
            final AudioRecord active=r;
            current=active;
            new Thread(()->discard(active,audio),"GuardianMicTest").start();
            showState(null);
        }catch(RuntimeException error){
            current=null;if(r!=null)r.release();
            showState("Não foi possível iniciar. Verifique o acesso ao microfone.");
        }
    }
    private void discard(AudioRecord r,AudioManager audio){
        byte[] buffer=new byte[1920];
        try{
            while(current==r){
                int n=r.read(buffer,0,buffer.length,AudioRecord.READ_NON_BLOCKING);
                Arrays.fill(buffer,(byte)0);
                if(n<0 || audio.getMode()!=AudioManager.MODE_NORMAL || audio.isMicrophoneMute())break;
                if(n==0)Thread.sleep(10);
            }
        }catch(InterruptedException ex){Thread.currentThread().interrupt();}
        catch(RuntimeException unavailable){ /* Device closed or capture interrupted. */ }
        finally{
            Arrays.fill(buffer,(byte)0);
            try{r.release();}finally{
                ui.post(()->{if(current==r){current=null;showState("Captura interrompida.");}});
            }
        }
    }
    private void stopTest(String reason){
        current=null;showState(reason);
    }
    @Override protected void onPause(){
        stopTest(null);super.onPause();
    }
}
