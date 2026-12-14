package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.media.AudioManager;
import android.app.NotificationManager;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.*;



public final class CarMicActivity extends Activity {
    private static final int GREEN=0xff62f3a3, LIGHT=0xffb8ccc2, WHITE=0xfff7fffa;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private String last;
    private final Runnable refresh=new Runnable(){
        public void run(){
            if(last!=CarMicService.state)showState(null);
            ui.postDelayed(this,400);
        }
    };
    private LinearLayout card;
    private TextView status, detail;
    private ImageView car;
    private ProgressBar timer;
    private Boolean displayed;
    private Button toggle;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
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
        scroll.setBackground(GuardianStyle.backdrop());scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22),dp(24),dp(22),dp(20));scroll.addView(body);
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setText("‹   Android Guardian");back.setTextColor(GREEN);back.setTextSize(16);
        back.setAllCaps(false);back.setOnClickListener(v->finish());body.addView(back,-2,dp(48));
        text(body,"Guardian Audio",30,true).setGravity(Gravity.CENTER);
        text(body,"Android Auto  •  Carro estacionado",15,false).setGravity(Gravity.CENTER);
        card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
        card.setPadding(dp(16),dp(20),dp(16),dp(18));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(16),0,dp(16));body.addView(card,lp);
        car=new ImageView(this);car.setImportantForAccessibility(2);
        car.setImageResource(R.drawable.guardian_car);
        car.setAdjustViewBounds(true);car.setMaxHeight(dp(184));card.addView(car,-1,-2);
        status=text(card,"",20,true);status.setAccessibilityLiveRegion(1);
        detail=text(card,"",15,false);detail.setMinLines(2);
        timer=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        timer.setMax(300);timer.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(8));
        bar.setMargins(dp(6),dp(4),dp(6),dp(16));card.addView(timer,bar);
        toggle=new Button(this);toggle.setAllCaps(false);toggle.setTextSize(17);toggle.setMinHeight(dp(58));
        toggle.setPadding(dp(20),dp(12),dp(20),dp(12));
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.guardian_power,0,0,0);
        toggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(0xff10251d));
        toggle.setTypeface(Typeface.DEFAULT_BOLD);card.addView(toggle,-1,-2);
        toggle.setOnClickListener(v->{if(CarMicService.running)stopService(new Intent(this,CarMicService.class));else startTest();});
        text(body,"Teste de som  •  5 minutos",17,true).setTextColor(GREEN);
        text(body,"Inicie a música no Spotify. O teste ativa o microfone e descarta o áudio sem salvar ou enviar. Confira o som no carro.",15,false);
        text(body,"Continua em segundo plano e pode interferir em mensagens de voz. Desligue aqui ou na notificação antes de desconectar.",14,false);
        setContentView(scroll);showState(null);
    }
    private void showState(String message){
        last=CarMicService.state; boolean on=CarMicService.running;
        detail.setText(message!=null?message:last);
        timer.setProgress(on?CarMicService.secondsLeft:0);
        if(displayed!=null&&displayed==on)return;
        displayed=on;
        car.setAlpha(on?1f:.82f);
        card.setBackground(GuardianStyle.glass(this,on));
        status.setTextColor(on?GREEN:WHITE);
        status.setText(on?"Teste em andamento":"Microfone desligado");
        toggle.setText(on?"Desligar teste":"Ligar teste de som");
        GuardianStyle.primary(toggle,on);
    }
    @Override protected void onResume(){super.onResume();refresh.run();}
    @Override protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81)showState(allowed()?"Toque em Ligar teste de som para iniciar.":"Autorize microfone e notificações para testar.");
    }
    private boolean allowed(){
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
    }
    private void startTest(){
        if(!allowed()){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS},81);return;
        }
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled()){
            showState("Ative as notificações para poder interromper o teste.");return;
        }
        try{startForegroundService(new Intent(this,CarMicService.class));}
        catch(RuntimeException e){showState("O sistema impediu o início do teste.");}
    }
}
