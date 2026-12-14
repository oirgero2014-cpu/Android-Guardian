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
        power=text(card,"MIC",22,false);power.setImportantForAccessibility(2);
        power.setLayoutParams(new LinearLayout.LayoutParams(dp(88),dp(88)));
        status=text(card,"",20,true);status.setAccessibilityLiveRegion(1);
        detail=text(card,"",15,false);
        toggle=new Button(this);toggle.setAllCaps(false);toggle.setTextSize(17);toggle.setMinHeight(dp(56));
        toggle.setTypeface(Typeface.DEFAULT_BOLD);card.addView(toggle,-1,-2);
        toggle.setOnClickListener(v->{if(CarMicService.running)stopService(new Intent(this,CarMicService.class));else startTest();});
        text(body,"Sem salvar gravações",17,true);
        text(body,"O áudio é descartado na hora. Nenhum arquivo é criado ou enviado.",15,false);
        text(body,"Até 5 minutos em segundo plano",17,true);
        text(body,"Continua ao minimizar. Desligue aqui ou pela notificação. O microfone pode interferir em chamadas e mensagens de voz.",15,false);
        text(body,"Use apenas com o Android Auto conectado. Desligue antes de desconectar. O teste não garante a volta do som.",14,false);
        setContentView(scroll);showState(null);
    }
    private void showState(String message){
        last=CarMicService.state; boolean on=CarMicService.running;
        int edge=on?GREEN:LIGHT;
        power.setTextColor(edge);power.setBackground(shape(0xff183e2b,edge,48));
        card.setBackground(shape(on?0xff103925:0xff142920,on?0xff459767:0xff345444,22));
        status.setTextColor(on?GREEN:WHITE);
        status.setText(on?"Teste em andamento":"Microfone desligado");
        detail.setText(message!=null?message:last);
        toggle.setText(on?"Desligar microfone":"Ligar microfone");
        toggle.setTextColor(on?0xff772d20:0xff062415);
        int bg=on?0xffffe5dd:GREEN;toggle.setBackground(shape(bg,bg,16));
    }
    @Override protected void onResume(){super.onResume();refresh.run();}
    @Override protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81)showState(allowed()?"Toque em Ligar microfone para iniciar.":"Autorize microfone e notificações para testar.");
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
