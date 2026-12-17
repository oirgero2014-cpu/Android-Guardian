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
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;



public final class CarMicActivity extends AutoCarEqualizerActivity {
    private static final int GREEN=0xff62f3a3, LIGHT=0xffb8ccc2, WHITE=0xfff7fffa;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private String last;
    private final AutoCarPlayPolicy autoPlay=new AutoCarPlayPolicy();
    private boolean waitingMicPermission,continueTest,resumed;
    private boolean autoConnecting;
    private TextView volumeLabel, normalPercent, extraPercent;
    private TextView boosterProtection;
    private BoosterDial boosterDial;
    private int boosterTheme;
    private TextView volumePercent(LinearLayout row){
        TextView value=new TextView(this);
        value.setText("0%");value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        value.setTextColor(0xff69e6ff);value.setTextSize(14);value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setMinWidth(dp(45));row.addView(value,-2,dp(48));
        return value;
    }
    private ExtraGainSeekBar volumeSlider;
    private Button volumeDown,volumeUp;
    private boolean draggingVolume,draggingExtra;
    private final AutoCarExtraGainTrial extraGain=new AutoCarExtraGainTrial();
    private BoosterSessions gainSessions;
    private final BoosterActivation activation=new BoosterActivation();
    private final StereoGainPlan gainPlan=new StereoGainPlan();
    private final Runnable gainTick=this::advanceGain;
    private ExtraGainSeekBar extraSlider;
    private Button extraToggle,extraDown,extraUp;
    private TextView extraEligibility;
    private TextView extraStatus;
    private long lastVolumeAt;
    private final Runnable refresh=new Runnable(){
        public void run(){
            if(last!=CarMicService.state)showState(null);
            if(android.os.SystemClock.elapsedRealtime()-lastVolumeAt>=2000L&&!draggingVolume)refreshVolume();
            checkExtraGain();
            checkTestPlayback();
            refreshExtraEligibility();
            ui.postDelayed(this,400);
        }
    };
    private LinearLayout card;
    private TextView status, detail, mediaStatus, playerStatus;
    private final java.util.EnumMap<AutoCarPlayer,Button> playerButtons=new java.util.EnumMap<>(AutoCarPlayer.class);
    private AutoCarPlayer lastOpenedPlayer;
    private final AutoCarTransport transport=new AutoCarTransport(this);
    private android.widget.CheckBox systemMedia;

    private ProgressBar timer;
    private Boolean displayed;
    private Button toggle, recorder;
    private CheckBox focus;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout p,String s,int size,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(bold?WHITE:LIGHT);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(5),0,dp(5));
        t.setGravity(p==card?Gravity.CENTER:Gravity.START);
        p.addView(t,-1,-2);return t;
    }
    @Override protected void buildScreen(Bundle state){
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        lastOpenedPlayer=AutoCarPlayer.forPackage(state==null?getPreferences(MODE_PRIVATE).getString("transportPlayer",null):state.getString("lastOpenedPlayer"));
        ScrollView scroll=new ScrollView(this);
        scroll.setBackground(GuardianStyle.backdrop());scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12),dp(4),dp(12),dp(20));scroll.addView(body);
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setText("‹   Android Guardian");back.setTextColor(GREEN);back.setTextSize(16);
        back.setAllCaps(false);back.setOnClickListener(v->finish());body.addView(back,-2,dp(48));
        back.setTextColor(0xff91d7ff);
        addEqualizer(body,state);
        addVolumeControls(body);
        if(cabin!=null){
            cabin.bindBooster(()->extraToggle.performClick(),this::setSpeakerGainProgress);
            refreshExtraEligibility();
        }
        addMediaControls(body);
        addSoundOptions(body);
        addAutoCarThemePicker(body,scroll);
        addAudioTools(body);
        addUniversalPanel(body);
        addCarCompatibility(body);
        card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
        card.setPadding(dp(16),dp(5),dp(16),dp(16));
        MusicGlass.apply(card,MusicGlass.Part.PANEL);
        card.addView(SoundTestGlass.car(this),-1,dp(60));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(16),0,dp(16));body.addView(card,lp);

        status=text(card,"",20,true);status.setAccessibilityLiveRegion(1);
        detail=text(card,"",15,false);detail.setTextColor(0xffc1d4d3);
        timer=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        timer.setMax(AutoCarMicPolicy.DURATION_SECONDS);timer.setProgressTintList(null);timer.setProgressDrawable(new SoundTestGlass.LightBar());
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(16));
        bar.setMargins(0,dp(10),0,dp(10));card.addView(timer,bar);
        focus=new CheckBox(this);
        focus.setText("Testar foco de áudio");
        focus.setTextSize(16);focus.setTextColor(WHITE);
        focus.setButtonTintList(null);focus.setButtonDrawable(MusicGlass.check(focus));
        focus.setPaddingRelative(dp(5),0,0,0);
        focus.setMinHeight(dp(48));card.addView(focus,-2,-2);
        text(card,"Ao marcar, o AutoCar pede para tocar uma vez se a música estiver parada. O player controla o foco.",14,false);
        toggle=new Button(this);toggle.setAllCaps(false);toggle.setTextSize(17);toggle.setMinHeight(dp(58));
        toggle.setPadding(dp(20),dp(12),dp(20),dp(12));
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.guardian_power,0,0,0);
        toggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(0xffdbfff2));
        toggle.setCompoundDrawablePadding(dp(6));
        toggle.setTypeface(Typeface.DEFAULT_BOLD);card.addView(toggle,-1,-2);
        toggle.setOnClickListener(v->{if(CarMicService.running){cancelTestPlayback();stopService(new Intent(this,CarMicService.class));}else startTest();});

        text(body,"Teste de som  •  30 minutos",17,true).setTextColor(GREEN);
        text(body,"Escolha uma música no player. O teste ativa o microfone e descarta o áudio sem salvar ou enviar. Confira o som no carro.",15,false);
        text(body,"O teste continua em segundo plano e pode interferir em mensagens de voz. Se o Android silenciar a entrada, aguarda até 30 s. Desligue aqui ou na notificação.",14,false);
        recorder=new Button(this);
        recorder.setAllCaps(false);recorder.setText("Abrir Gravador do POCO  ›");
        recorder.setMinHeight(dp(54));recorder.setTextColor(GREEN);
        recorder.setBackground(GuardianStyle.glass(this,false));
        body.addView(recorder,-1,-2);
        recorder.setOnClickListener(v->{
            if(CarMicService.running)return;
            Intent original=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage("com.android.soundrecorder").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try{startActivity(original);}
            catch(android.content.ActivityNotFoundException | SecurityException e){
                Toast.makeText(this,"Não foi possível abrir o Gravador do POCO.",Toast.LENGTH_LONG).show();
            }
        });
        text(body,"O atalho só abre o app original. Se você iniciar uma gravação nele, o POCO poderá salvar um arquivo.",14,false);
        setContentView(scroll);showState(null);
    }
    private void addAutoCarThemePicker(LinearLayout parent,ScrollView scroll){
        android.content.SharedPreferences prefs=getSharedPreferences("autocar_appearance",MODE_PRIVATE);
        String[] names={"Liquid Glass Premium","Guardian Black","Guardian Titanium"};
        int[] backgrounds={0xff050b12,0xff080b0d,0xff171f2a};
        int[] accents={0xff9af5cc,0xff00df76,0xff6dcaff};
        int selected=Math.max(0,Math.min(2,prefs.getInt("theme",0)));
        text(parent,"Personalizar AutoCar",18,true);
        Spinner picker=new Spinner(this);
        AudioGlass.picker(picker);
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,names){
            @Override public View getView(int position,View recycled,android.view.ViewGroup container){
                TextView t=(TextView)super.getView(position,recycled,container);
                t.setTextColor(WHITE);t.setTextSize(15);
                t.setCompoundDrawablesRelativeWithIntrinsicBounds(0,0,android.R.drawable.arrow_down_float,0);
                t.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(AudioGlass.SILVER));
                return t;
            }
            @Override public View getDropDownView(int position,View recycled,android.view.ViewGroup container){
                TextView t=(TextView)super.getDropDownView(position,recycled,container);
                t.setTextColor(WHITE);t.setMinHeight(dp(48));return t;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter);parent.addView(picker,-1,dp(52));
        picker.setSelection(selected);
        scroll.setBackgroundColor(backgrounds[selected]);
        TextView preview=text(parent,"Tema: "+names[selected],13,true);
        preview.setTextColor(accents[selected]);
        picker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int position,long id){
                prefs.edit().putInt("theme",position).apply();
                scroll.setBackgroundColor(backgrounds[position]);
                preview.setText("Tema: "+names[position]);preview.setTextColor(accents[position]);
            }
        });
    }

    private void addAudioTools(LinearLayout parent){
        LinearLayout dashboard=new LinearLayout(this);
        dashboard.setOrientation(LinearLayout.VERTICAL);
        dashboard.setPadding(dp(12),dp(12),dp(12),dp(12));
        AudioGlass.card(dashboard,AudioGlass.SILVER);
        parent.addView(dashboard,-1,-2);
        text(dashboard,"Diagnóstico de áudio",18,true);
        TextView result=text(dashboard,"Diagnóstico de áudio ainda não executado",13,false);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        dashboardButton(dashboard,"Executar diagnóstico",AudioGlass.MINT,()->{
            try{
                AudioManager audio=getSystemService(AudioManager.class);
                if(audio==null){result.setText("Serviço de áudio indisponível.");return;}
                int current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                int max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                result.setText("Volume de mídia: "+current+" / "+max+" · diagnóstico local, sem microfone. A saída real da central não foi verificada.");
            }catch(RuntimeException e){result.setText("Não foi possível consultar o áudio.");}
        });
        dashboardButton(dashboard,"Ajuda",AudioGlass.GOLD,()->new android.app.AlertDialog.Builder(this)
            .setTitle("Guardian AutoCar")
            .setMessage("Os controles de mídia não precisam do microfone. O teste de microfone é separado e opcional. O suporte a efeitos de áudio depende do aparelho e da central. Use os ajustes com o carro parado.")
            .setPositiveButton("Entendi",null).show());
        dashboardButton(dashboard,"Painel principal",AudioGlass.BLUE,()->finish());
    }
    private void dashboardButton(LinearLayout parent,String label,int color,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(color);
        b.setMinHeight(dp(50));AudioGlass.key(b,color,32);
        LinearLayout.LayoutParams p=parent.getOrientation()==LinearLayout.HORIZONTAL?
            new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(dp(3),dp(4),dp(3),dp(4));parent.addView(b,p);
        b.setOnClickListener(v->action.run());
    }

    private void addUniversalPanel(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12),dp(12),dp(12),dp(12));AudioGlass.card(panel,AudioGlass.SILVER);
        LinearLayout.LayoutParams universal=new LinearLayout.LayoutParams(-1,-2);
        universal.topMargin=dp(10);parent.addView(panel,universal);
        text(panel,"GUARDIAN UNIVERSAL",20,true).setGravity(Gravity.CENTER);
        text(panel,"Uma identidade. Duas plataformas.",13,false).setGravity(Gravity.CENTER);
        text(panel,"Android disponível · iOS planejado",13,false).setGravity(Gravity.CENTER);
        LinearLayout choices=new LinearLayout(this);
        boolean narrow=getResources().getConfiguration().screenWidthDp<330||getResources().getConfiguration().fontScale>1.3f;
        choices.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);panel.addView(choices,-1,-2);
        universalChoice(choices,R.drawable.universal_android,"Android","Android Auto","Selecionado ✓",true,narrow,
            ()->Toast.makeText(this,GuardianUniversalInfo.ANDROID_STATUS,Toast.LENGTH_SHORT).show());
        universalChoice(choices,R.drawable.universal_iphone,"iPhone","iOS · Apple CarPlay","Indisponível · Saiba mais",false,narrow,
            ()->new android.app.AlertDialog.Builder(this).setTitle("iOS Guardian · projeto futuro")
                .setMessage("A versão para iPhone e Apple CarPlay ainda não está disponível. Este APK é para Android. Uma versão iOS exige desenvolvimento próprio e, para CarPlay, aprovação da Apple. Shizuku e ADB são recursos do Android.")
                .setPositiveButton("Entendi",null).show());
        text(panel,GuardianUniversalInfo.ANDROID_STATUS,13,false).setGravity(Gravity.CENTER);
        text(panel,"Spotify · YouTube · YouTube Music",12,false).setGravity(Gravity.CENTER);
    }

    private void universalChoice(LinearLayout parent,int art,String title,String sub,String status,boolean android,boolean narrow,Runnable action){
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(8),dp(8),dp(8),dp(8));
        AudioGlass.card(tile,android?AudioGlass.MINT:AudioGlass.SILVER);
        LinearLayout.LayoutParams p=narrow?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(dp(3),dp(6),dp(3),dp(6));parent.addView(tile,p);
        ImageView picture=new ImageView(this);picture.setImageResource(art);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);tile.addView(picture,-1,dp(140));
        text(tile,title,19,true).setGravity(Gravity.CENTER);
        text(tile,sub,13,false).setGravity(Gravity.CENTER);
        dashboardButton(tile,status,android?AudioGlass.MINT:AudioGlass.SILVER,action);
    }
    private void addCarCompatibility(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(12),dp(12),dp(12),dp(12));
        AudioGlass.card(panel,AudioGlass.SILVER);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);parent.addView(panel,p);
        text(panel,"Compatibilidade automotiva",19,true);
        int[] images={R.drawable.universal_auto,R.drawable.universal_headunit,R.drawable.universal_bluetooth};
        boolean narrow=getResources().getConfiguration().screenWidthDp<330||getResources().getConfiguration().fontScale>1.3f;
        for(int i=0;i<images.length;i++){
            LinearLayout row=new LinearLayout(this);row.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0,dp(10),0,dp(10));panel.addView(row,-1,-2);
            ImageView picture=new ImageView(this);picture.setImageResource(images[i]);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
            picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(picture,new LinearLayout.LayoutParams(narrow?-1:dp(100),dp(84)));
            LinearLayout desc=new LinearLayout(this);desc.setOrientation(LinearLayout.VERTICAL);desc.setPadding(dp(10),0,0,0);
            row.addView(desc,narrow?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1));
            text(desc,GuardianUniversalInfo.CAR_TITLES[i],16,true);
            text(desc,GuardianUniversalInfo.CAR_DETAILS[i],14,false);
            if(i<images.length-1){View line=new View(this);line.setBackgroundColor(0xff45545b);panel.addView(line,-1,dp(1));}
        }
        text(panel,"Confirme a compatibilidade com o veículo parado e em volume baixo.",12,false);
    }

    /** Playback controls are independent of the microphone test. */
    private LinearLayout playbackRow(LinearLayout panel){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setBaselineAligned(false);
        row.setPadding(dp(2),0,dp(2),0);
        MusicGlass.apply(row,MusicGlass.Part.TRAY);
        panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        return row;
    }
    private void addMediaControls(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(10),dp(8),dp(10),dp(8));
        MusicGlass.apply(panel,MusicGlass.Part.PANEL);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(16);parent.addView(panel,params);
        text(panel,"Controle de música",18,true).setTextColor(GREEN);
        text(panel,"Escolha a playlist no app, volte e toque em Tocar. O app pode retomar a última fila disponível.",12,false);
        addPlayerShortcuts(panel);
        boolean compact=getResources().getConfiguration().screenWidthDp<348||getResources().getConfiguration().fontScale>1.16f;
        LinearLayout row=playbackRow(panel);
        mediaButton(row,"Anterior",AutoCarMediaKeys.Command.PREVIOUS,GuardianGlyph.Kind.MEDIA_PREVIOUS);
        mediaButton(row,"Tocar",AutoCarMediaKeys.Command.PLAY,GuardianGlyph.Kind.MEDIA_PLAY);
        if(compact)row=playbackRow(panel);
        mediaButton(row,"Pausar",AutoCarMediaKeys.Command.PAUSE,GuardianGlyph.Kind.MEDIA_PAUSE);
        mediaButton(row,"Próxima",AutoCarMediaKeys.Command.NEXT,GuardianGlyph.Kind.MEDIA_NEXT);
        mediaStatus=text(panel,"Escolha um app acima ou controle a mídia atual do Android.",12,false);
        mediaStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        systemMedia=new android.widget.CheckBox(this);
        systemMedia.setText("Modo Android • controlar o player do sistema");
        systemMedia.setTextColor(WHITE);
        systemMedia.setTextSize(13);
        systemMedia.setButtonTintList(null);
        systemMedia.setButtonDrawable(MusicGlass.check(systemMedia));
        systemMedia.setMinHeight(dp(48));
        systemMedia.setChecked(lastOpenedPlayer==null || getPreferences(MODE_PRIVATE).getBoolean("systemMedia",false));
        systemMedia.setOnCheckedChangeListener((v,on)->{
            if(activation.pending()||extraGain.active())stopExtraGain("Player alterado. Ative o Booster para a nova seleção.");
            cancelTestPlayback();
            transport.close();
            getPreferences(MODE_PRIVATE).edit().putBoolean("systemMedia",on).apply();
            mediaStatus.setText(on?"O Android escolhe o player.":lastOpenedPlayer==null?"Escolha um aplicativo acima.":"Controle direto • "+lastOpenedPlayer.label);
            refreshPlayerShortcuts();
        });
        panel.addView(systemMedia,-1,-2);

    }
    private void addVolumeControls(LinearLayout parent){
        boosterTheme=GuardianPanel.index(GuardianPanel.upgrade(
            getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",GuardianPanel.FIRST)));
        int accent=boosterAccent();
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12),dp(12),dp(12),dp(12));box.setBackground(boosterSurface(false,24));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);parent.addView(box,p);
        text(box,"Volume Booster",23,true);
        boosterDial=new BoosterDial(this,boosterTheme);
        box.addView(boosterDial,-1,-2);
        LinearLayout normal=new LinearLayout(this);normal.setOrientation(LinearLayout.VERTICAL);
        normal.setPadding(dp(8),dp(8),dp(8),dp(8));normal.setBackground(boosterSurface(false,16));
        box.addView(normal,-1,-2);
        LinearLayout normalTitle=new LinearLayout(this);normalTitle.setGravity(Gravity.CENTER_VERTICAL);
        normal.addView(normalTitle,-1,-2);
        boosterRowTitle(normalTitle,"Volume normal");
        normalPercent=volumePercent(normalTitle);normalPercent.setTextColor(accent);
        volumeLabel=text(normal,"Consultando volume…",13,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);normal.addView(row,new LinearLayout.LayoutParams(-1,-2));
        volumeDown=volumeButton(row,"−","Diminuir volume de mídia",accent,()->stepVolume(-1));
        volumeSlider=new ExtraGainSeekBar(this);volumeSlider.setContentDescription("Volume de mídia do telefone");boosterSlider(volumeSlider);
        row.addView(volumeSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        volumeUp=volumeButton(row,"+","Aumentar volume de mídia",accent,()->stepVolume(1));
        volumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){draggingVolume=true;}
            public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                if(!fromUser)return;
                normalPercent.setText(AutoCarVolumePolicy.percent(progress,bar.getMax())+"%");
                if(!draggingVolume)setMediaVolume(progress,false);
                else volumeLabel.setText("Ajuste escolhido: "+AutoCarVolumePolicy.percent(progress,bar.getMax())+"%");
            }
            public void onStopTrackingTouch(SeekBar bar){draggingVolume=false;setMediaVolume(bar.getProgress(),false);}
        });
        text(normal,"Controla o volume de mídia do Android. A central do carro pode ter volume independente.",12,false);
        addExtraGain(box);
        refreshVolume();
    }
    private void addExtraGain(LinearLayout box){
        LinearLayout section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);
        int accent=boosterAccent();
        section.setPadding(dp(8),dp(8),dp(8),dp(8));section.setBackground(boosterSurface(false,16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);box.addView(section,lp);
        LinearLayout extraTitle=new LinearLayout(this);extraTitle.setGravity(Gravity.CENTER_VERTICAL);
        section.addView(extraTitle,-1,-2);boosterRowTitle(extraTitle,"Volume extra");
        extraPercent=volumePercent(extraTitle);extraPercent.setTextColor(accent);
        extraStatus=text(section,"Desligado · ganho extra 0%",12,false);
        extraStatus.setTextColor(LIGHT);
        extraStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        extraEligibility=text(section,"Verificando condição para ganho extra…",12,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        section.addView(row,new LinearLayout.LayoutParams(-1,-2));
        extraDown=volumeButton(row,"−","Diminuir ganho extra",accent,()->stepExtraGain(-1));
        extraSlider=new ExtraGainSeekBar(this);extraSlider.setMax(AutoCarExtraGainPolicy.MAX_STEP);
        extraSlider.setContentDescription("Ganho adicional de áudio, de zero a cem por cento do limite experimental de até seis vírgula zero dois decibéis");
        boosterSlider(extraSlider);
        row.addView(extraSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        extraUp=volumeButton(row,"+","Aumentar ganho extra",accent,()->stepExtraGain(1));
        LinearLayout protection=new LinearLayout(this);protection.setOrientation(LinearLayout.VERTICAL);
        protection.setPadding(dp(12),dp(7),dp(12),dp(7));protection.setBackground(boosterSurface(false,14));
        section.addView(protection,-1,-2);
        text(protection,"Proteção sonora",16,true).setTextColor(accent);
        boosterProtection=text(protection,"Booster desativado · sem amplificação",13,false);
        refreshExtraGainControls();
        extraToggle=new Button(this);extraToggle.setAllCaps(false);extraToggle.setText("Ativar Booster");
        boosterKey(extraToggle,18);
        extraToggle.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.guardian_power,0,0,0);
        extraToggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(accent));
        extraToggle.setCompoundDrawablePadding(dp(8));
        extraToggle.setMinHeight(dp(48));section.addView(extraToggle,-1,-2);
        extraToggle.setOnClickListener(v->{
            if(activation.pending()){stopExtraGain("Ativação cancelada");return;}
            if(extraGain.active()){stopExtraGain("Desligado · ganho removido");return;}
            try{
                if(!AutoCarExtraGainTrial.routeAllowed(getSystemService(AudioManager.class))){
                    refreshExtraEligibility();return;
                }
            }catch(RuntimeException e){extraStatus.setText("Não foi possível verificar o volume da rota.");return;}
            CheckBox accept=new CheckBox(this);accept.setText("Entendo os riscos para a audição e os alto-falantes. Assumo a responsabilidade pelo volume escolhido e quero ativar o Booster.");
            accept.setPadding(dp(20),dp(8),dp(20),dp(8));
            android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
                .setTitle("Volume Booster")
                .setMessage("Comece com volume baixo, sem fones e com o carro parado. Volume alto pode prejudicar a audição e os alto-falantes. Se ouvir distorção, reduza o ganho.\n\nSe a música estiver parada, toque em Tocar nesta tela em até 30 segundos. O reforço começa em 0%. Use + ou arraste Volume extra para ajustar os dois lados. Em estéreo, os três controles de cada lado atuam no mesmo canal. No modo conjunto, todos atuam juntos. Limite de +6,02 dB com limitador ou +3 dB no básico. Zerar desliga o efeito.\n\nCom o Shizuku autorizado, o Guardian consulta as sessões de música dos players selecionados ao ligar e quando a reprodução muda. Sem uma sessão identificada, tenta o modo global experimental, que pode afetar outros sons. O Android pode ignorar o efeito. A saída física não é medida.")
                .setView(accept).setNegativeButton("Cancelar",null).setPositiveButton("Ativar",(d,w)->startExtraGain()).create();
            dialog.setOnShowListener(d->{Button positive=dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
                positive.setEnabled(false);accept.setOnCheckedChangeListener((b,checked)->positive.setEnabled(checked));});
            dialog.show();
        });
        extraSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){draggingExtra=true;}
            public void onStopTrackingTouch(SeekBar b){
                draggingExtra=false;
                if(extraGain.active())extraSlider.confirmAdjustment();
            }
            public void onProgressChanged(SeekBar b,int progress,boolean fromUser){
                if(fromUser&&extraGain.active())setExtraGainProgress(progress,false);
            }
        });
        text(section,"Aumente aos poucos e compare com 0% no mesmo trecho da música. O percentual indica o reforço solicitado. O ganho em dB mostra o ajuste aceito pelo Android. O Booster desliga ao sair desta tela.",12,false);
        refreshExtraEligibility();
    }

    // The Booster follows the same three NX themes as the main Guardian panel.
    // Existing AudioManager, gain, limiter, route and consent logic is unchanged.
    private int boosterAccent(){return GuardianPanel.accent(boosterTheme);}
    private int boosterSecondary(){return boosterTheme==2?0xff45eaff:boosterAccent();}
    private GradientDrawable boosterSurface(boolean button,int radius){
        int base=GuardianPanel.base(boosterTheme), accent=boosterAccent(), secondary=boosterSecondary();
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{
            NxGlass.blend(base,accent,button?.50f:.28f),base,
            NxGlass.blend(base,secondary,button?.39f:.18f)});
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),NxGlass.blend(accent,secondary,.40f));
        return g;
    }
    private void boosterKey(Button b,int radius){
        b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44ffffff),boosterSurface(true,radius),null));
        b.setTextColor(new android.content.res.ColorStateList(
            new int[][]{{android.R.attr.state_enabled},{}},new int[]{WHITE,0xff7f9297}));
        b.setTypeface(Typeface.DEFAULT_BOLD);NxGlass.glow(b,boosterAccent(),2);
    }
    private void boosterRowTitle(LinearLayout row,String title){
        TextView t=new TextView(this);t.setText(title);t.setTextColor(WHITE);t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void boosterSlider(ExtraGainSeekBar s){
        int accent=boosterAccent(),secondary=boosterSecondary();
        AudioGlass.slider(s,accent); // Retains the native thumb and interaction/feedback.
        GradientDrawable track=new GradientDrawable();track.setColor(0xff08121c);
        track.setStroke(dp(1),NxGlass.blend(GuardianPanel.base(boosterTheme),accent,.60f));
        track.setCornerRadius(dp(6));
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{boosterTheme==2?0xffd83dff:NxGlass.blend(accent,0xff000000,.30f),secondary});
        fill.setCornerRadius(dp(5));
        android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(
            new android.graphics.drawable.Drawable[]{track,new android.graphics.drawable.ClipDrawable(
                fill,Gravity.LEFT,android.graphics.drawable.ClipDrawable.HORIZONTAL)});
        for(int i=0;i<2;i++){
            layers.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);
            layers.setLayerHeight(i,dp(i==0?10:6));
        }
        layers.setId(0,android.R.id.background);layers.setId(1,android.R.id.progress);s.setProgressDrawable(layers);
    }
    private void refreshBoosterDial(){
        if(boosterDial==null||boosterProtection==null)return;
        boolean active=extraGain.active();
        int percent=active?gainPlan.maxRequested():0;
        int confirmed=active?Math.max(extraGain.confirmedLeft(),extraGain.confirmedRight()):0;
        boosterDial.update(percent,confirmed);
        boolean limited=active&&extraGain.ceiling()==AutoCarExtraGainPolicy.MAX_GAIN_MB;
        String protection=!active?(activation.pending()?"Aguardando ativação · sem amplificação":"Booster desativado · sem amplificação")
            :limited?(confirmed>0?"Limitador de picos ativo":"Limitador disponível · ganho 0%")
            :"Modo básico · limitador de picos indisponível";
        if(!protection.contentEquals(boosterProtection.getText()))boosterProtection.setText(protection);
    }
    /** Live instrument, not a screenshot: requested percent and confirmed dB. */
    private static final class BoosterDial extends View {
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF arc=new android.graphics.RectF();
        private final int accent,secondary,base;
        private int percent=-1,confirmed=-1;
        BoosterDial(android.content.Context context,int theme){
            super(context);
            base=GuardianPanel.base(theme);accent=GuardianPanel.accent(theme);
            secondary=theme==2?0xff45eaff:accent;
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            update(0,0);
        }
        void update(int p,int mb){
            int clamped=Math.max(0,Math.min(100,p));
            if(clamped==percent&&mb==confirmed)return;
            percent=clamped;confirmed=mb;
            setContentDescription(String.format(java.util.Locale.getDefault(),
                "Ganho extra solicitado: %d por cento. Maior ganho confirmado pelo Android: %.2f decibéis.",percent,confirmed/100f));
            invalidate();
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=View.MeasureSpec.getSize(widthSpec);
            int ideal=Math.min(width,Math.round(270*getResources().getDisplayMetrics().density));
            setMeasuredDimension(View.resolveSize(width,widthSpec),View.resolveSize(ideal,heightSpec));
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);
            float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2;
            float r=Math.min(w,h)*.445f;
            if(r<1)return;
            float density=getResources().getDisplayMetrics().density;
            // Fine crossed carbon weave behind the machined metallic dial.
            canvas.save();
            android.graphics.Path clip=new android.graphics.Path();
            clip.addRoundRect(new android.graphics.RectF(0,0,w,h),12*density,12*density,android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            paint.setStyle(android.graphics.Paint.Style.FILL);paint.setShader(null);
            paint.setColor(NxGlass.blend(base,0xff000000,.35f));canvas.drawRect(0,0,w,h,paint);
            float tile=Math.max(3*density,1);
            for(int y=0;y*tile<h;y++)for(int x=0;x*tile<w;x++){
                paint.setColor(NxGlass.blend(base,accent,((x+y)%4<2)?.10f:.035f));
                canvas.drawRect(x*tile,y*tile,(x+1)*tile-0.7f*density,(y+1)*tile-0.7f*density,paint);
            }
            paint.setShader(new android.graphics.LinearGradient(cx-r,cy-r,cx+r,cy+r,
                new int[]{0xffedf9ff,accent,0xff263a45,secondary,0xff91a7b4},null,android.graphics.Shader.TileMode.CLAMP));
            canvas.drawCircle(cx,cy,r,paint);
            paint.setShader(new android.graphics.RadialGradient(cx,cy,r,
                new int[]{base,0xff07121b,0xff02080c},null,android.graphics.Shader.TileMode.CLAMP));
            canvas.drawCircle(cx,cy,r*.94f,paint);
            paint.setShader(null);paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(r*.035f);paint.setColor(0xffa6b8c5);
            canvas.drawCircle(cx,cy,r*.675f,paint);
            float track=r*.815f;
            arc.set(cx-track,cy-track,cx+track,cy+track);
            paint.setStrokeWidth(r*.16f);paint.setStrokeCap(android.graphics.Paint.Cap.BUTT);
            final int count=20;
            for(int n=0;n<count;n++){
                float ratio=n/(float)(count-1);
                paint.setColor(n<Math.round(percent*count/100f)
                    ?NxGlass.blend(accent,secondary,ratio):NxGlass.blend(base,secondary,.27f));
                canvas.drawArc(arc,135+n*270f/count,270f/count-3.0f,false,paint);
            }
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(r*.45f);paint.setColor(WHITE);
            canvas.drawText(percent+"%",cx,cy-r*.03f,paint);
            paint.setTextSize(r*.12f);paint.setColor(0xffc4d8e4);
            canvas.drawText("GANHO SOLICITADO",cx,cy+r*.19f,paint);
            paint.setTextSize(r*.22f);paint.setColor(secondary);
            canvas.drawText(String.format(java.util.Locale.getDefault(),"+%.2f dB",confirmed/100f),cx,cy+r*.43f,paint);
            paint.setTextSize(r*.105f);paint.setColor(0xffc4d8e4);
            canvas.drawText("CONFIRMADO",cx,cy+r*.57f,paint);
            canvas.restore();
        }
    }

    private void refreshExtraEligibility(){
        if(extraEligibility==null||extraToggle==null)return;
        boolean eligible=false,highVolume=false,playing=false;
        String title="Rota de áudio indisponível.";
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(audio!=null){
                int min=audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                if(!AutoCarExtraGainPolicy.captureCompatible(CarMicService.running,CarMicService.usingFocus))title="Encerre o teste com foco antes de ativar.";
                else if(audio.isVolumeFixed())title="O Android fixou o volume nesta rota.";
                else if(audio.getMode()!=AudioManager.MODE_NORMAL)title="Aguarde o fim do modo de comunicação.";
                else if(AutoCarVolumePolicy.valid(min,max,current)){
                    int pct=AutoCarVolumePolicy.percent(current-min,max-min);
                    eligible=AutoCarExtraGainPolicy.allowed(min,max,current,false);
                    highVolume=pct>60;
                    playing=extraGain.active()||AutoCarExtraGainTrial.mediaPlaying(audio);
                    title=playing?"Volume normal "+pct+"% · ganho independente"+(highVolume?" · atenção ao volume alto.":".")
                        :activation.pending()?"Use Tocar nesta tela. O ganho só começa com a música.":"Você pode ativar agora e depois tocar a música.";
                }
            }
        }catch(RuntimeException ignored){}
        extraEligibility.setText(title);
        extraEligibility.setTextColor(eligible&&playing&&!highVolume?GREEN:0xffffd18a);
        extraToggle.setEnabled(activation.pending()||eligible||extraGain.active());
        String action=activation.pending()?"Cancelar ativação":extraGain.active()?"Desativar Booster":"Ativar Booster";
        if(!action.contentEquals(extraToggle.getText()))extraToggle.setText(action);
        refreshBoosterDial();
        if(cabin!=null)cabin.showBooster(extraGain.active(),extraGain.stereo(),gainPlan.requested(0),gainPlan.requested(1),extraToggle.isEnabled(),activation.pending(),
            activation.pending()||extraGain.active()||eligible?extraStatus.getText():title);
    }
    private void refreshExtraGainControls(){
        if(extraSlider==null||extraDown==null||extraUp==null)return;
        boolean active=extraGain.active();
        int step=extraSlider.getProgress();
        extraPercent.setText((active?Math.round(100f*step/AutoCarExtraGainPolicy.MAX_STEP):0)+"%");
        extraSlider.setEnabled(active);
        extraDown.setEnabled(active&&step>0);
        extraUp.setEnabled(active&&step<AutoCarExtraGainPolicy.MAX_STEP);
        extraDown.setAlpha(extraDown.isEnabled()?1f:0.45f);
        refreshExtraEligibility();
        extraUp.setAlpha(extraUp.isEnabled()?1f:0.45f);
    }
    private void stepExtraGain(int delta){
        if(extraSlider!=null&&extraGain.active())setExtraGainProgress(extraSlider.getProgress()+delta,true);
    }
    private void setExtraGainProgress(int requested,boolean animate){
        changeGain(-1,requested,animate);
    }
    private void setSpeakerGainProgress(int speaker,int requested){
        changeGain(speaker,requested,false);
    }
    private void changeGain(int speaker,int requested,boolean animate){
        if(!extraGain.active())return;
        try{
            if(speaker<0)gainPlan.requestAll(requested);
            else gainPlan.requestSpeaker(speaker,requested,extraGain.stereo());
            if(extraSlider.getProgress()!=gainPlan.maxRequested())
                extraSlider.setProgress(gainPlan.maxRequested(),animate&&android.animation.ValueAnimator.areAnimatorsEnabled());
            // Reductions take effect immediately but cannot accelerate the other side's pending rise.
            if(gainPlan.hasReduction()){
                ui.removeCallbacks(gainTick);
                applyGain(false);
            }else if(gainPlan.pending()&&!ui.hasCallbacks(gainTick)){
                ui.postDelayed(gainTick,AutoCarExtraGainPolicy.INTERVAL_MS);
            }
            if(!extraGain.active())return;
            if(!gainPlan.pending()){
                ui.removeCallbacks(gainTick);
                if(gainPlan.maxRequested()==0)showBypass(false);
            }
            refreshExtraGainControls();
            if(!draggingExtra)extraSlider.confirmAdjustment();
        }catch(RuntimeException e){stopExtraGain("Ganho encerrado. Mecanismo ou saída indisponível.");}
    }
    private void advanceGain(){applyGain(true);}
    private void applyGain(boolean timed){
        if(!extraGain.active())return;
        try{
            if((!AutoCarExtraGainPolicy.captureCompatible(CarMicService.running,CarMicService.usingFocus))||isFinishing()||isDestroyed())throw new IllegalStateException();
            int left=gainPlan.next(0,timed),right=gainPlan.next(1,timed);
            extraGain.adjust(getSystemService(AudioManager.class),left,right);
            gainPlan.confirm(left,right);
            boolean rising=gainPlan.pending();
            if(!rising||Math.max(left,right)%10==0){
                if(left==0&&right==0)showBypass(false);
                else extraStatus.setText(extraGain.stereo()
                    ?String.format(java.util.Locale.getDefault(),"Estéreo E/D · E %d%% +%.2f dB · D %d%% +%.2f dB · saída não medida",
                        left,extraGain.confirmedLeft()/100f,right,extraGain.confirmedRight()/100f)
                    :String.format(java.util.Locale.getDefault(),"%s · %d%% · +%.2f dB · saída não medida",
                        extraGain.modeLabel(),left,extraGain.confirmedLeft()/100f));
                refreshExtraEligibility();
            }
            if(rising&&!ui.hasCallbacks(gainTick))ui.postDelayed(gainTick,AutoCarExtraGainPolicy.INTERVAL_MS);
        }catch(RuntimeException e){stopExtraGain("Ganho encerrado: mecanismo ou rota indisponível.");}
    }
    private int[] gainPlayerUids(){
        java.util.LinkedHashSet<Integer> result=new java.util.LinkedHashSet<>();
        for(AutoCarPlayer player:AutoCarPlayer.values()){
            if(lastOpenedPlayer!=null&&lastOpenedPlayer!=player&&(systemMedia==null||!systemMedia.isChecked()))continue;
            try{result.add(getPackageManager().getApplicationInfo(player.pkg,0).uid);}
            catch(PackageManager.NameNotFoundException ignored){}
        }
        int[] uids=new int[result.size()];int index=0;
        for(int uid:result)uids[index++]=uid;
        return uids;
    }
    private void startExtraGain(){
        if(activation.pending()||extraGain.active()||!resumed)return;
        activation.request(android.os.SystemClock.elapsedRealtime());
        pollActivation();
    }
    private void pollActivation(){
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            boolean permitted=resumed&&!isFinishing()&&!isDestroyed()
                &&AutoCarExtraGainPolicy.captureCompatible(CarMicService.running,CarMicService.usingFocus)
                &&AutoCarExtraGainTrial.routeAllowed(audio);
            switch(activation.poll(android.os.SystemClock.elapsedRealtime(),permitted,
                    permitted&&AutoCarExtraGainTrial.mediaPlaying(audio))){
                case WAIT:
                    String waiting="Aguardando música por até 30 s · ganho extra 0%";
                    if(!waiting.contentEquals(extraStatus.getText())){
                        extraStatus.setText(waiting);
                        refreshExtraEligibility();
                    }
                    break;
                case LOOK_UP:
                    extraStatus.setText("Identificando a sessão da música…");
                    refreshExtraEligibility();
                    gainSessions=new BoosterSessions(this,gainPlayerUids(),this::startExtraGainEngine);
                    gainSessions.start();
                    break;
                case CANCEL:
                    stopExtraGain("Ativação interrompida. Confira a saída de áudio.");
                    break;
                case EXPIRE:
                    stopExtraGain("Música não detectada. Toque a música no telefone e tente novamente.");
                    break;
                case NONE: break;
            }
        }catch(RuntimeException failure){
            stopExtraGain("Não foi possível identificar a reprodução.");
        }
    }
    private void showBypass(boolean changed){
        extraStatus.setText((changed?"Sessão alterada. Ajuste novamente. ":"")
                +"Pronto · "+extraGain.modeLabel()+" · 0% · use + ou a barra para aumentar");
    }
    private void startExtraGainEngine(int[] sessions){
        if(gainSessions==null)return;
        boolean initial=activation.pending();
        activation.reset();
        try{
            if(!resumed||!AutoCarExtraGainPolicy.captureCompatible(CarMicService.running,CarMicService.usingFocus)
                    ||isFinishing()||isDestroyed())throw new IllegalStateException();
            // Never transfer the old gain to a new player or widen a live effect to the global mix.
            if(!initial&&sessions.length==0){
                stopExtraGain("Sessão perdida. Confira a música e ative o Booster novamente.");
                return;
            }
            ui.removeCallbacks(gainTick);
            extraGain.close();
            gainPlan.reset();
            draggingExtra=false;
            extraSlider.setProgress(0);
            AudioManager audio=getSystemService(AudioManager.class);
            if(!AutoCarExtraGainTrial.mediaPlaying(audio)){
                stopExtraGain("A música parou. Retome a reprodução e ative novamente.");
                return;
            }
            extraGain.start(audio,sessions);
            showBypass(!initial);
            refreshExtraGainControls();
            extraSlider.confirmAdjustment();
        }catch(RuntimeException e){
            stopExtraGain(sessions.length==0
                ?"Efeito global indisponível. Confira o player e a autorização do Shizuku para usar a sessão da música."
                :"O Android não liberou o efeito para esta música. Confira se outro amplificador está ligado.");
        }
    }
    private void checkExtraGain(){
        if(activation.pending()){pollActivation();return;}
        if(!extraGain.active())return;
        try{if(AutoCarExtraGainPolicy.captureCompatible(CarMicService.running,CarMicService.usingFocus)&&extraGain.valid(getSystemService(AudioManager.class)))return;}
        catch(RuntimeException ignored){}
        stopExtraGain("Ganho extra encerrado: volume, rota ou controle do efeito mudou.");
    }
    private void stopExtraGain(String message){
        ui.removeCallbacks(gainTick);
        gainPlan.reset();
        activation.reset();
        if(gainSessions!=null){gainSessions.close();gainSessions=null;}
        extraGain.close();
        draggingExtra=false;
        if(extraSlider!=null){extraSlider.resetFeedback();extraSlider.setProgress(0);refreshExtraGainControls();}
        if(extraStatus!=null){extraStatus.setText(message+" · ganho extra 0%");refreshExtraEligibility();}
    }
    private Button volumeButton(LinearLayout parent,String symbol,String description,int accent,Runnable action){
        Button button=new Button(this);button.setText(symbol);button.setTextSize(21);button.setTextColor(WHITE);
        button.setAllCaps(false);button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(0,0,0,0);boosterKey(button,24);
        button.setContentDescription(description);parent.addView(button,new LinearLayout.LayoutParams(dp(48),dp(48)));button.setOnClickListener(v->action.run());return button;
    }
    private void refreshVolume(){refreshVolume(false,-1);}
    private void refreshVolume(boolean animate,int previousVolume){
        if(volumeSlider==null||draggingVolume)return;
        lastVolumeAt=android.os.SystemClock.elapsedRealtime();
        AudioManager audio=getSystemService(AudioManager.class);
        try{
            if(audio==null)throw new IllegalStateException("Audio unavailable");
            int min=audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            if(!AutoCarVolumePolicy.valid(min,max,current))throw new IllegalStateException("Volume range unavailable");
            boolean fixed=audio.isVolumeFixed();
            volumeSlider.setMax(max-min);
            volumeSlider.setProgress(current-min,animate&&android.animation.ValueAnimator.areAnimatorsEnabled());
            volumeSlider.setEnabled(!fixed);
            if(!fixed&&previousVolume>=0&&current!=previousVolume)volumeSlider.confirmAdjustment();
            volumeDown.setEnabled(!fixed&&current>min);volumeUp.setEnabled(!fixed&&current<max);
            normalPercent.setText(AutoCarVolumePolicy.percent(current-min,max-min)+"%");
            volumeLabel.setText("Mídia do Android • "+current+"/"+max+(fixed?" · fixo pelo Android":""));
            refreshExtraEligibility();
        }catch(RuntimeException e){volumeSlider.setEnabled(false);volumeDown.setEnabled(false);volumeUp.setEnabled(false);normalPercent.setText("—");volumeLabel.setText("Volume indisponível nesta rota.");}
    }
    private void stepVolume(int delta){
        if(volumeSlider!=null&&volumeSlider.isEnabled())setMediaVolume(volumeSlider.getProgress()+delta,true);
    }
    private void setMediaVolume(int progress,boolean animate){
        AudioManager audio=getSystemService(AudioManager.class);
        try{
            if(audio==null||audio.isVolumeFixed()){refreshVolume();return;}
            int min=audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if(max<=min||min<0){refreshVolume();return;}
            int previous=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            int target=AutoCarVolumePolicy.target(min,max,progress);
            if(extraGain.active()&&!AutoCarExtraGainPolicy.allowed(min,max,target,audio.isVolumeFixed()))
                stopExtraGain("Ganho extra encerrado: volume ou rota indisponível.");
            audio.setStreamVolume(AudioManager.STREAM_MUSIC,target,0);
            refreshVolume(animate,previous);
        }catch(RuntimeException e){refreshVolume();Toast.makeText(this,"O Android não permitiu alterar o volume desta rota.",Toast.LENGTH_SHORT).show();}
    }
    private void addPlayerShortcuts(LinearLayout panel){
        text(panel,"Escolher aplicativo de música",15,true);
        boolean compact=getResources().getConfiguration().screenWidthDp<340||getResources().getConfiguration().fontScale>1.2f;
        LinearLayout row=new LinearLayout(this);row.setOrientation(compact?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        for(AutoCarPlayer player:AutoCarPlayer.values()){
            Button tile=new Button(this);tile.setAllCaps(false);tile.setTextSize(12);tile.setTextColor(WHITE);tile.setMinWidth(0);tile.setMinimumWidth(0);tile.setMinHeight(dp(compact?68:106));tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(5),dp(10),dp(5),dp(10));tile.setCompoundDrawablePadding(dp(5));MusicGlass.apply(tile,MusicGlass.Part.TILE);
            LinearLayout.LayoutParams p=compact?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);
            p.setMargins(dp(2),dp(3),dp(2),dp(3));row.addView(tile,p);
            tile.setOnClickListener(v->openPlayer(player));playerButtons.put(player,tile);
        }
        playerStatus=text(panel,"",12,false);playerStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        refreshPlayerShortcuts();
    }
    private Intent playerIntent(AutoCarPlayer player){
        try{return getPackageManager().getLaunchIntentForPackage(player.pkg);}catch(RuntimeException e){return null;}
    }
    private void refreshPlayerShortcuts(){
        if(playerStatus==null)return;
        for(AutoCarPlayer player:AutoCarPlayer.values()){
            Button tile=playerButtons.get(player);if(tile==null)continue;
            boolean available=playerIntent(player)!=null;
            android.graphics.drawable.Drawable icon;
            try{icon=getPackageManager().getApplicationIcon(player.pkg);}catch(PackageManager.NameNotFoundException|RuntimeException e){icon=getDrawable(android.R.drawable.sym_def_app_icon);}
            boolean stacked=((LinearLayout)tile.getParent()).getOrientation()==LinearLayout.VERTICAL;
            if(icon!=null)icon=MusicGlass.badge(tile,icon,false,player!=AutoCarPlayer.SPOTIFY);
            tile.setCompoundDrawablesRelative(stacked?icon:null,stacked?null:icon,null,null);
            boolean selected=available&&lastOpenedPlayer==player&&systemMedia!=null&&!systemMedia.isChecked();
            tile.setSelected(selected);
            android.text.SpannableString name=new android.text.SpannableString(player.label+"\n"+(available?"Abrir":"Indisponível"));
            name.setSpan(new android.text.style.ForegroundColorSpan(0xffbfcecf),player.label.length()+1,name.length(),0);
            tile.setText(name);
            tile.setEnabled(available);tile.setAlpha(available?1f:.55f);
            tile.setContentDescription(player.label+(available?", abrir aplicativo instalado":", indisponível neste perfil"));
        }
        playerStatus.setText(lastOpenedPlayer==null?"Toque em um ícone e escolha o que deseja ouvir.":(systemMedia!=null&&systemMedia.isChecked()?"Modo Android • último app aberto: ":"Controle direto • ")+lastOpenedPlayer.label);
    }
    private void openPlayer(AutoCarPlayer player){
        cancelTestPlayback();
        Intent intent=playerIntent(player);
        if(intent==null){refreshPlayerShortcuts();playerStatus.setText(player.label+" indisponível neste perfil.");return;}
        try{
            startActivity(intent);
            transport.close();
            lastOpenedPlayer=player;
            getPreferences(MODE_PRIVATE).edit().putString("transportPlayer",player.pkg).putBoolean("systemMedia",false).apply();
            systemMedia.setChecked(false);
            mediaStatus.setText("Toque em Tocar para iniciar ou retomar a fila do "+player.label+".");
            refreshPlayerShortcuts();
        }
        catch(RuntimeException e){refreshPlayerShortcuts();playerStatus.setText("Não foi possível abrir "+player.label+".");}
    }
    private void mediaButton(LinearLayout row,String label,AutoCarMediaKeys.Command command,GuardianGlyph.Kind kind){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(WHITE);b.setTextSize(12);
        b.setGravity(Gravity.CENTER);b.setMinHeight(dp(70));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),dp(8),dp(3),dp(6));
        android.graphics.drawable.Drawable icon=MusicGlass.badge(b,new GuardianGlyph(kind,0xff65ffad),true,false);
        b.setCompoundDrawablesRelative(null,icon,null,null);b.setCompoundDrawablePadding(dp(4));MusicGlass.apply(b,MusicGlass.Part.KEY);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),dp(4),dp(2),dp(4));row.addView(b,p);
        b.setContentDescription(label+" música");b.setOnClickListener(v->{cancelTestPlayback();sendMedia(command,label);});
    }
    private void sendMedia(AutoCarMediaKeys.Command command,String label){
        if(!systemMedia.isChecked()){
            if(lastOpenedPlayer==null){mediaStatus.setText("Escolha um aplicativo acima.");return;}
            transport.send(lastOpenedPlayer,command,label,mediaStatus::setText,
                    autoConnecting ? this::canResumeMusic : null);
            return;
        }
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null){mediaStatus.setText("Controles de mídia indisponíveis neste aparelho.");return;}
        try{
            AutoCarMediaKeys.send(command,(action,key)->audio.dispatchMediaKeyEvent(new KeyEvent(action,key)));
            mediaStatus.setText(label+": comando enviado ao Android. O player decide como responder.");
        }catch(RuntimeException error){mediaStatus.setText("O Android não aceitou o comando de mídia.");}
    }
    private void cancelTestPlayback(){
        autoPlay.cancel();
        if(autoConnecting)transport.close();
        autoConnecting=false;
    }
    private boolean canResumeMusic(){
        try{
            AudioManager am=getSystemService(AudioManager.class);
            if(!resumed||!CarMicService.running||am==null||isFinishing()||isDestroyed())return false;
            return autoPlay.canSend(CarMicService.readyTicket,android.os.SystemClock.elapsedRealtime(),
                    am.getMode()==AudioManager.MODE_NORMAL&&!am.isMicrophoneMute(),am.isMusicActive());
        }catch(RuntimeException unavailable){return false;}
    }
    private void checkTestPlayback(){
        if(autoConnecting&&!CarMicService.running)cancelTestPlayback();
        if(!autoPlay.take(CarMicService.readyTicket,android.os.SystemClock.elapsedRealtime()))return;
        if(!canResumeMusic()){autoPlay.cancel();return;}
        autoConnecting=true;
        try{sendMedia(AutoCarMediaKeys.Command.PLAY,"Tocar");}
        catch(RuntimeException failure){
            cancelTestPlayback();
            mediaStatus.setText("Não foi possível retomar. Toque em Tocar.");
        }
    }
    private void showState(String message){
        last=CarMicService.state; boolean on=CarMicService.running;
        detail.setText(message!=null?message:(!on&&"Pronto para testar o som do carro".equals(last)
            ?"Toque em Ligar teste de som para iniciar.":last));
        timer.setProgress(on?CarMicService.secondsLeft:0);
        String headline=on?(CarMicService.waiting?"Aguardando microfone":"Teste em andamento"):"Microfone desligado";
        if(!headline.contentEquals(status.getText()))status.setText(headline);
        if(displayed!=null&&displayed==on)return;
        displayed=on;
        if(on)focus.setChecked(CarMicService.usingFocus);
        focus.setEnabled(!on);
        recorder.setEnabled(!on);recorder.setAlpha(on?.45f:1f);
        recorder.setText(on?"Desligue o teste para abrir o Gravador":"Abrir Gravador do POCO  ›");


        status.setTextColor(on?GREEN:WHITE);
        toggle.setText(on?"Desligar teste":"Ligar teste de som");
        SoundTestGlass.power(toggle,on);
    }
    @Override protected void onResume(){super.onResume();resumed=true;continueAfterPermission();refreshPlayerShortcuts();refreshVolume();refresh.run();}
    @Override protected void onSaveInstanceState(Bundle out){if(lastOpenedPlayer!=null)out.putString("lastOpenedPlayer",lastOpenedPlayer.pkg);super.onSaveInstanceState(out);}
    @Override protected void onPause(){resumed=false;cancelTestPlayback();transport.close();if(volumeSlider!=null)volumeSlider.resetFeedback();if(extraGain.active()||activation.pending())stopExtraGain("Ganho extra encerrado ao sair da tela.");ui.removeCallbacks(refresh);super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81&&waitingMicPermission){
            waitingMicPermission=false;
            if(!allowed()){showState("Autorize microfone e notificações para testar.");return;}
            continueTest=true;continueAfterPermission();
        }
    }
    private void continueAfterPermission(){
        if(!resumed||!continueTest)return;
        continueTest=false;
        if(allowed()&&!CarMicService.running)startTest();
    }
    private boolean allowed(){
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
    }
    private void startTest(){
        if(focus.isChecked()&&(extraGain.active()||activation.pending()))stopExtraGain("Ganho extra encerrado antes do teste com foco.");
        if(!allowed()){
            waitingMicPermission=true;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS},81);return;
        }
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled()){
            showState("Ative as notificações para poder interromper o teste.");return;
        }
        try{
            long ticket=autoPlay.arm(focus.isChecked(),android.os.SystemClock.elapsedRealtime());
            startForegroundService(new Intent(this,CarMicService.class).putExtra("focus",focus.isChecked()).putExtra("ticket",ticket));
        }
        catch(RuntimeException e){autoPlay.cancel();showState("O sistema impediu o início do teste.");}
    }
}
