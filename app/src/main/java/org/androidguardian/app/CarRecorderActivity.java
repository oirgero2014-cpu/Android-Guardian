package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A real visible recorder screen. Start only after the user opens it and it gains window focus.
 * The existing notification-backed microphone service discards all captured samples.
 */
public final class CarRecorderActivity extends Activity {
    static final String EXTRA_PLAYER="org.androidguardian.app.RECORDER_PLAYER";
    static final String EXTRA_SYSTEM_MEDIA="org.androidguardian.app.RECORDER_SYSTEM_MEDIA";
    private static final int REQUEST_PERMISSIONS=82;
    private static final int WHITE=0xfff4faff,SUB=0xffb9c9d7;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean resumed,requested,permissionPending,ownsStart,keepRunning,closing,playPending,playConnecting;
    private AutoCarPlayer player;
    private boolean useSystemMedia;
    private final AutoCarTransport transport=new AutoCarTransport(this);
    private long startUntil;
    private String previousState,localMessage;
    private int theme,accent;
    private TextView status,music,clock,playStatus;
    private Button play,minimize;
    private SensitivityPanel sensitivity;
    private CheckBox classicFocus;
    private boolean classicFocusChoice;
    private final Runnable poll=new Runnable(){
        @Override public void run(){
            refresh();
            if(resumed&&!closing)ui.postDelayed(this,300);
        }
    };

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        // Opening the screen alone never starts the microphone or sends music commands.
        requested=state!=null&&state.getBoolean("requested");
        playPending=state!=null&&state.getBoolean("playPending");
        ownsStart=state!=null&&state.getBoolean("ownsStart");
        player=AutoCarPlayer.forPackage(getIntent().getStringExtra(EXTRA_PLAYER));
        useSystemMedia=getIntent().getBooleanExtra(EXTRA_SYSTEM_MEDIA,true)||player==null;
        keepRunning=state==null?CarMicService.running:state.getBoolean("keepRunning");
        permissionPending=state!=null&&state.getBoolean("permissionPending");
        classicFocusChoice=CarMicService.running?CarMicService.classicFocusSelected:
            state!=null&&state.getBoolean("classicFocus");
        startUntil=state==null?0:state.getLong("startUntil");
        previousState=state==null?null:state.getString("previousState");
        localMessage=state==null?null:state.getString("localMessage");
        theme=GuardianPanel.index(GuardianPanel.upgrade(getSharedPreferences("guardian_ui",MODE_PRIVATE)
            .getInt("appearance",GuardianPanel.FIRST)));
        accent=GuardianPanel.accent(theme);
        build();
    }
    private TextView label(LinearLayout parent,String text,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(sp);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);t.setPadding(0,dp(6),0,dp(6));
        parent.addView(t,-1,-2);return t;
    }
    private Button button(LinearLayout parent,String title,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setMinHeight(dp(54));
        b.setTextSize(15);b.setTextColor(new android.content.res.ColorStateList(
            new int[][]{{android.R.attr.state_enabled},{}},new int[]{WHITE,0xff7e929a}));
        b.setBackgroundTintList(null);b.setBackground(NxGlass.button(this,theme,16));
        b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);
        parent.addView(b,lp);return b;
    }
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.setBackground(NxGlass.backdrop(theme));
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return insets;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);body.setPadding(dp(16),dp(20),dp(16),dp(20));
        scroll.addView(body,-1,-2);
        label(body,"Gravador Guardian",25,WHITE,true);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);panel.setPadding(dp(16),dp(18),dp(16),dp(14));
        panel.setBackground(NxGlass.surface(this,theme,false,22));
        body.addView(panel,-1,-2);
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.guardian_audio_tile);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(accent));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.addView(icon,dp(76),dp(76));
        label(panel,"Tempo da sessão",13,SUB,false);
        clock=label(panel,"00:00:00",40,accent,true);
        clock.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
        clock.setFontFeatureSettings("tnum");
        status=label(panel,"Toque em Play para iniciar",19,WHITE,true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        music=label(panel,"",13,SUB,false);
        label(panel,useSystemMedia?"Player do Android":player.label,13,SUB,true);
        playStatus=label(panel,"",13,SUB,false);
        playStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        label(panel,"O relógio mostra apenas o tempo da sessão. O microfone é usado com sua autorização; os dados são descartados imediatamente, sem criar arquivos ou enviar áudio.",13,SUB,false);
        classicFocus=new CheckBox(this);
        classicFocus.setText("Testar foco breve (0.22.39)");
        classicFocus.setTextSize(15);classicFocus.setTextColor(WHITE);
        classicFocus.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));
        classicFocus.setMinHeight(dp(48));classicFocus.setChecked(classicFocusChoice);
        classicFocus.setOnCheckedChangeListener((b,checked)->classicFocusChoice=checked);
        panel.addView(classicFocus,-1,-2);
        label(panel,"Este modo devolve o foco antes do Play. Para testar o foco original, use o controle de música do Auto Car.",12,SUB,false);
        play=button(panel,"▶  Play",this::requestPlay);
        label(panel,"O Play inicia a sessão e, quando o microfone estiver liberado, envia Tocar ao player. Depois você pode minimizar.",13,WHITE,false);
        minimize=button(panel,"Colocar em segundo plano",()->{
            if(playPending||playConnecting||!RecorderPresentationPolicy.mayMinimize(CarMicService.running,CarMicService.ready)){refresh();return;}
            keepRunning=true;closing=true;finish();
        });
        button(panel,"Desligar gravador e voltar",()->{
            requested=false;playPending=false;keepRunning=false;ownsStart=false;closing=true;
            stopService(new Intent(this,CarMicService.class));finish();
        });
        sensitivity=new SensitivityPanel(this);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(12);
        body.addView(sensitivity,lp);
        setContentView(scroll);refresh();
    }
    private void requestPlay(){
        if(!resumed||closing||playPending||playConnecting)return;
        playPending=true;
        playStatus.setText("Aguardando liberação da captura para enviar Play…");
        if(!CarMicService.running){
            requested=true;ownsStart=true;keepRunning=false;localMessage=null;
            maybeStart();
        }
        refresh();
    }
    private void dispatchPlay(){
        playPending=false;
        if(!useSystemMedia&&player!=null){
            playConnecting=true;
            transport.send(player,AutoCarMediaKeys.Command.PLAY,"Tocar",playStatus::setText,
                ()->resumed&&!closing&&hasWindowFocus()&&CarMicService.running&&CarMicService.ready,
                ()->{playConnecting=false;if(resumed&&!closing)refresh();});
            return;
        }
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null){playStatus.setText("Controles de mídia indisponíveis.");return;}
        try{
            AutoCarMediaKeys.send(AutoCarMediaKeys.Command.PLAY,(action,key)->audio.dispatchMediaKeyEvent(new KeyEvent(action,key)));
            playStatus.setText("Play enviado ao Android. A saída do carro depende da rota escolhida pelo sistema.");
        }catch(RuntimeException error){playStatus.setText("O Android não aceitou o comando de mídia.");}
    }
    private boolean allowed(){
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            &&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
    }
    private void maybeStart(){
        if(CarMicService.running){requested=false;return;}
        if(closing||isFinishing()||isDestroyed()||!RecorderPresentationPolicy.mayStart(
            requested,resumed,hasWindowFocus(),permissionPending,CarMicService.running))return;
        if(!allowed()){
            permissionPending=true;
            java.util.ArrayList<String> missing=new java.util.ArrayList<>();
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)missing.add(Manifest.permission.RECORD_AUDIO);
            if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)missing.add(Manifest.permission.POST_NOTIFICATIONS);
            try{requestPermissions(missing.toArray(new String[0]),REQUEST_PERMISSIONS);}
            catch(RuntimeException e){permissionPending=false;requested=false;localMessage="Não foi possível solicitar as permissões.";}
            refresh();return;
        }
        requested=false;
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(nm==null||!nm.areNotificationsEnabled()){
            localMessage="Ative as notificações para poder desligar o gravador.";refresh();return;
        }
        try{
            ownsStart=true;previousState=CarMicService.state;startUntil=SystemClock.elapsedRealtime()+6000;
            startForegroundService(new Intent(this,CarMicService.class).setAction(CarMicService.ACTION_START)
                .putExtra(CarMicService.EXTRA_CLASSIC_FOCUS,classicFocusChoice));
        }catch(RuntimeException blocked){
            startUntil=0;localMessage="O Android impediu o início do gravador.";
        }
        refresh();
    }
    private void refresh(){
        if(status==null||closing)return;
        sensitivity.refresh();
        boolean running=CarMicService.running,ready=CarMicService.ready&&running;
        String elapsed=RecorderPresentationPolicy.clock(SystemClock.elapsedRealtime(),CarMicService.sessionStartedElapsedMs,running);
        if(!elapsed.contentEquals(clock.getText()))clock.setText(elapsed);
        if(running||(startUntil>0&&!java.util.Objects.equals(previousState,CarMicService.state)))startUntil=0;
        if(startUntil>0&&SystemClock.elapsedRealtime()>=startUntil){
            startUntil=0;localMessage="Não foi possível confirmar a ativação. Tente novamente.";
        }
        boolean starting=requested||permissionPending||startUntil>0;
        if(running&&classicFocus.isChecked()!=CarMicService.classicFocusSelected)
            classicFocus.setChecked(CarMicService.classicFocusSelected);
        classicFocus.setEnabled(!running&&!starting&&!playPending&&!playConnecting);
        if(playPending&&RecorderPresentationPolicy.maySendPlay(true,resumed,hasWindowFocus(),running,ready))dispatchPlay();
        else if(playPending&&!running&&!starting){
            playPending=false;playStatus.setText("Captura não confirmada. Toque em Play para tentar novamente.");
        }
        String line=running?CarMicService.state:starting?"Aguardando ativação…":localMessage!=null?localMessage:CarMicService.state;
        if(!line.contentEquals(status.getText()))status.setText(line);
        status.setTextColor(ready?accent:WHITE);
        minimize.setEnabled(!playPending&&!playConnecting&&RecorderPresentationPolicy.mayMinimize(running,ready));
        minimize.setAlpha(minimize.isEnabled()?1f:.55f);
        play.setEnabled(!playPending&&!playConnecting&&!starting);
        play.setAlpha(play.isEnabled()?1f:.55f);
        String media="Não foi possível consultar a reprodução.";
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(audio!=null)media=audio.isMusicActive()?"Música ativa no Android · saída do carro não confirmada":"Música não detectada pelo Android.";
        }catch(RuntimeException ignored){}
        if(!media.contentEquals(music.getText()))music.setText(media);
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request!=REQUEST_PERMISSIONS)return;
        permissionPending=false;
        requested=allowed()&&!closing;
        if(!requested)localMessage="Autorize o microfone e as notificações para ativar o gravador.";
        maybeStart();refresh();
    }
    @Override protected void onResume(){
        super.onResume();resumed=true;maybeStart();ui.removeCallbacks(poll);poll.run();
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);if(focused){maybeStart();refresh();}
    }
    @Override protected void onPause(){
        resumed=false;ui.removeCallbacks(poll);
        if(playConnecting){
            transport.close();playConnecting=false;playStatus.setText("Pedido interrompido. Toque em Play novamente.");
        }else transport.close();
        if(!permissionPending&&!isChangingConfigurations()&&!closing&&playPending){
            playPending=false;requested=false;
            playStatus.setText("Pedido cancelado ao sair da tela. Use Play para tentar novamente.");
        }
        cancelOwnedSessionIfFinishing();super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putBoolean("requested",requested);out.putBoolean("permissionPending",permissionPending);
        out.putBoolean("classicFocus",classicFocusChoice);
        out.putBoolean("playPending",playPending);
        out.putBoolean("ownsStart",ownsStart);out.putBoolean("keepRunning",keepRunning);
        out.putLong("startUntil",startUntil);out.putString("previousState",previousState);
        out.putString("localMessage",localMessage);super.onSaveInstanceState(out);
    }
    private void cancelOwnedSessionIfFinishing(){
        // Back before the manual background action cancels a session started by this screen.
        if(RecorderPresentationPolicy.stopOnExit(isFinishing(),ownsStart,keepRunning)){
            ownsStart=false;
            stopService(new Intent(this,CarMicService.class));
        }
    }
    @Override protected void onDestroy(){
        ui.removeCallbacks(poll);transport.close();cancelOwnedSessionIfFinishing();super.onDestroy();
    }
}

