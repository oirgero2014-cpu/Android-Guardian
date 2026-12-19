package org.androidguardian.app;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.media.AudioManager;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import rikka.shizuku.Shizuku;



public final class CarMicActivity extends AutoCarEqualizerActivity {
    private static final int GREEN=0xff62f3a3, LIGHT=0xffb8ccc2, WHITE=0xfff7fffa;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean resumed,updatingMic,stoppingMic,openingRecorder;
    private String micUiMessage;
    private CheckBox backgroundMic;
    private TextView micStatus;
    private SensitivityPanel sensitivity;
    static final String OPEN_UNIVERSAL="universalBluetooth";
    private FrameLayout screens;
    private ScrollView dashboard;
    private UniversalBluetoothPanel universal;
    private boolean universalOpen, directUniversal;
    private final android.window.OnBackInvokedCallback closeUniversal=()->{
        if(directUniversal)finish();
        else showDashboard();
    };
    private Button viewRecorder;
    private static final int REQUEST_MIC=183;
    private final AutoCarPlayPolicy recorderPlay=new AutoCarPlayPolicy();
    private CheckBox originalFocus;
    private boolean armed,permissionPending,startRequested;
    private long pendingTicket;
    private String previousMicState;
    private TextView volumeLabel, normalPercent, extraPercent;
    private TextView boosterProtection;
    private BoosterInstrument normalDial,extraDial;
    private LinearLayout boosterShell,boosterControls,boosterNormalPanel,boosterExtraPanel,boosterProtectionPanel;
    private TextView boosterProtectionTitle,boosterEdition,appliedGain;
    private Button bypass;
    private Button boosterPicker;
    private int boosterTheme;
    private TextView volumePercent(LinearLayout row){
        TextView value=new TextView(this);
        value.setText("0%");value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        value.setTextColor(0xff69e6ff);value.setTextSize(14);value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setMinWidth(dp(45));row.addView(value,-2,dp(34));
        return value;
    }
    private ExtraGainSeekBar volumeSlider;
    private Button volumeDown,volumeUp;
    private boolean draggingVolume,draggingExtra;
    private android.app.AlertDialog boostConfirmation;
    private static final int REQUEST_BOOSTER_ACCESS=184;
    final AutoCarExtraGainTrial extraGain=new AutoCarExtraGainTrial(this::gainAllowed);
    private BoosterSessionSource gainSessions;
    BoosterSessionSource.Factory sessionSource=BoosterSessions::new;
    private long gainGeneration;
    private boolean needsPlayerSession(){
        return armed||pendingPlay()||openingRecorder||stoppingMic||CarMicService.running;
    }
    private boolean gainAllowed(boolean global){
        return AutoCarExtraGainPolicy.canApply(CarMicService.running,CarMicService.ready,
            CarMicService.usingFocus,needsPlayerSession(),global);
    }
    private final BoosterActivation activation=new BoosterActivation();
    private final StereoGainPlan gainPlan=new StereoGainPlan();
    private final Runnable gainTick=this::advanceGain;
    private ExtraGainSeekBar extraSlider;
    private Button extraToggle,extraDown,extraUp;
    private TextView extraEligibility;
    private TextView extraStatus;
    private final Shizuku.OnRequestPermissionResultListener boosterPermission=(code,result)->{
        if(code!=REQUEST_BOOSTER_ACCESS)return;
        ui.post(()->{
            if(isFinishing()||isDestroyed()||activation.pending()||extraGain.active())return;
            extraStatus.setText(result==PackageManager.PERMISSION_GRANTED
                ?"Shizuku autorizado. Toque novamente em Ativar Booster ou em +."
                :"Shizuku não autorizado. O ganho com gravador permanece em 0%.");
        });
    };
    private long lastVolumeAt;
    private final Runnable refresh=new Runnable(){
        public void run(){
            refreshMicUi();
            if(android.os.SystemClock.elapsedRealtime()-lastVolumeAt>=2000L&&!draggingVolume)refreshVolume();
            checkExtraGain();
            if(universalOpen)universal.poll();
            refreshExtraEligibility();
            ui.postDelayed(this,400);
        }
    };
    private TextView mediaStatus, playerStatus;
    private final java.util.EnumMap<AutoCarPlayer,Button> playerButtons=new java.util.EnumMap<>(AutoCarPlayer.class);
    private AutoCarPlayer lastOpenedPlayer;
    private final AutoCarTransport transport=new AutoCarTransport(this);
    private android.widget.CheckBox systemMedia;

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout p,String s,int size,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);t.setTextSize(size);t.setTextColor(bold?WHITE:LIGHT);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(5),0,dp(5));
        t.setGravity(Gravity.START);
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
        dashboardButton(body,"Volume opcional",AudioGlass.MINT,this::showUniversal);
        LinearLayout shortcuts=new LinearLayout(this);
        boolean narrow=getResources().getConfiguration().screenWidthDp<370||getResources().getConfiguration().fontScale>1.16f;
        shortcuts.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        body.addView(shortcuts,-1,-2);
        dashboardButton(shortcuts,"Booster",AudioGlass.MINT,()->jumpTo(scroll,boosterShell));
        dashboardButton(shortcuts,"Sensibilidade",AudioGlass.MINT,()->jumpTo(scroll,sensitivity));
        dashboardButton(shortcuts,"Bluetooth",AudioGlass.MINT,this::showUniversal);
        addEqualizer(body,state);
        addVolumeControls(body);
        armed=state!=null&&state.getBoolean("micArmed");
        addMediaControls(body);
        sensitivity=new SensitivityPanel(this);
        LinearLayout.LayoutParams meterParams=new LinearLayout.LayoutParams(-1,-2);
        meterParams.topMargin=dp(12);
        body.addView(sensitivity,meterParams);
        if(state!=null&&!CarMicService.running)originalFocus.setChecked(state.getBoolean("originalFocus"));
        addSoundOptions(body);
        // addSoundOptions constructs the cabin. Earlier binding silently skipped it.
        cabin.bindBooster(()->extraToggle.performClick(),this::setSpeakerGainProgress);
        refreshExtraEligibility();
        addAutoCarThemePicker(body,scroll);
        addAudioTools(body);
        addUniversalPanel(body);
        addCarCompatibility(body);
        screens=new FrameLayout(this);
        dashboard=scroll;screens.addView(scroll,-1,-1);
        setContentView(screens);refreshMicUi();
        directUniversal=state==null?getIntent().getBooleanExtra(OPEN_UNIVERSAL,false):state.getBoolean("directUniversal");
        if(state==null?directUniversal:state.getBoolean(OPEN_UNIVERSAL))showUniversal();
        Shizuku.addRequestPermissionResultListener(boosterPermission);
    }
    private void showUniversal(){
        if(universalOpen)return;
        if(universal==null){
            universal=new UniversalBluetoothPanel(this);
            screens.addView(universal,-1,-1);
        }
        universalOpen=true;
        dashboard.setVisibility(View.GONE);universal.setVisibility(View.VISIBLE);
        universal.scrollTo(0,0);universal.requestApplyInsets();
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,closeUniversal);
        if(resumed){universal.resumePanel();refreshExtraEligibility();}
    }
    void showDashboard(){
        if(!universalOpen)return;
        directUniversal=false;universalOpen=false;
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(closeUniversal);
        universal.pausePanel();universal.setVisibility(View.GONE);
        dashboard.setVisibility(View.VISIBLE);dashboard.requestApplyInsets();refreshVolume();
    }
    void setUniversalVolume(int value){
        setMediaVolume(value,false);universal.readVolume();
    }
    void setUniversalExtra(int value){
        chooseExtraGain(value,false);refreshExtraEligibility();
    }
    void toggleUniversalGain(){extraToggle.performClick();}
    void beforeOutputChange(){
        if(extraGain.active()||activation.pending())stopExtraGain("Extra zerado por mudança de saída ou mudo.");
    }
    void universalTransport(AutoCarMediaKeys.Command command,String label){
        if(!resumed)return;
        if(command==AutoCarMediaKeys.Command.PAUSE){
            cancelPendingPlay();
            if(extraGain.active()||activation.pending())stopExtraGain("Música pausada. O ganho foi zerado.");
        }
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            AutoCarMediaKeys.send(command,(action,key)->audio.dispatchMediaKeyEvent(new KeyEvent(action,key)));
            universal.message(label+"  •  Comando enviado ao Android.");
        }catch(RuntimeException refused){universal.message("Controle de mídia indisponível.");}
    }
    private void jumpTo(ScrollView scroll,View target){
        android.graphics.Rect bounds=new android.graphics.Rect();
        target.getDrawingRect(bounds);
        scroll.offsetDescendantRectToMyCoords(target,bounds);
        scroll.scrollTo(0,bounds.top-scroll.getPaddingTop()-dp(6));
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
            cancelPendingPlay();
            transport.close();
            getPreferences(MODE_PRIVATE).edit().putBoolean("systemMedia",on).apply();
            mediaStatus.setText(on?"O Android escolhe o player.":lastOpenedPlayer==null?"Escolha um aplicativo acima.":"Controle direto • "+lastOpenedPlayer.label);
            refreshPlayerShortcuts();
        });
        panel.addView(systemMedia,-1,-2);
        addBackgroundRecorder(panel);
    }
    private void addBackgroundRecorder(LinearLayout panel){
        LinearLayout recorderCard=new LinearLayout(this);
        recorderCard.setOrientation(LinearLayout.VERTICAL);
        recorderCard.setPadding(dp(10),dp(6),dp(10),dp(8));
        MusicGlass.apply(recorderCard,MusicGlass.Part.PANEL);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);
        panel.addView(recorderCard,p);
        backgroundMic=new CheckBox(this);
        backgroundMic.setText("Iniciar gravador ao tocar");
        backgroundMic.setTextSize(15);backgroundMic.setTextColor(WHITE);
        backgroundMic.setButtonTintList(null);backgroundMic.setButtonDrawable(MusicGlass.check(backgroundMic));
        backgroundMic.setMinHeight(dp(48));backgroundMic.setPaddingRelative(dp(4),dp(4),dp(4),dp(4));
        backgroundMic.setSaveEnabled(false);
        recorderCard.addView(backgroundMic,-1,-2);
        micStatus=text(recorderCard,"Gravador desativado",13,true);
        micStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(recorderCard,"Pausar a música mantém o microfone ligado. O áudio é descartado sem salvar ou enviar. Para desligar, desmarque aqui ou use a notificação.",12,false);
        originalFocus=new CheckBox(this);
        originalFocus.setText("Testar foco original (0.12.1)");
        originalFocus.setTextColor(WHITE);originalFocus.setTextSize(14);
        originalFocus.setButtonTintList(null);originalFocus.setButtonDrawable(MusicGlass.check(originalFocus));
        originalFocus.setMinHeight(dp(48));originalFocus.setSaveEnabled(false);
        recorderCard.addView(originalFocus,-1,-2);
        text(recorderCard,"O foco original é devolvido antes de tocar. Deixe desmarcado para manter o foco com o player.",12,false);
        viewRecorder=new Button(this);viewRecorder.setAllCaps(false);viewRecorder.setText("Abrir gravador");
        viewRecorder.setTextColor(WHITE);viewRecorder.setMinHeight(dp(48));MusicGlass.apply(viewRecorder,MusicGlass.Part.KEY);
        viewRecorder.setOnClickListener(v->openRecorder());recorderCard.addView(viewRecorder,-1,-2);
        backgroundMic.setOnCheckedChangeListener((button,checked)->{
            if(updatingMic)return;
            micUiMessage=null;
            armed=checked;
            if(checked){
                activation.requireSession();
                if(extraGain.globalMix())stopExtraGain("Ganho geral removido. Ative o Booster com a música tocando.");
            }else{
                cancelPendingPlay();
                transport.close();
                if(CarMicService.running)stopMic();
                originalFocus.setChecked(false);
                micUiMessage="Gravador desativado";
            }
            refreshMicUi();
        });
        refreshMicUi();
    }
    private void addVolumeControls(LinearLayout parent){
        android.content.SharedPreferences prefs=getSharedPreferences("guardian_ui",MODE_PRIVATE);
        boosterTheme=BoosterPanelStyle.resolve(prefs.getInt(BoosterPanelStyle.KEY,-1),
            prefs.getInt("appearance",GuardianPanel.FIRST));
        int accent=boosterAccent();
        LinearLayout box=new LinearLayout(this);boosterShell=box;box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(7),dp(9),dp(7),dp(10));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);parent.addView(box,p);
        boosterEdition=text(box,"",12,true);
        boosterEdition.setGravity(Gravity.CENTER);
        boosterEdition.setLetterSpacing(.12f);
        TextView title=text(box,"Volume Booster",25,true);
        title.setGravity(Gravity.CENTER);
        title.setAccessibilityHeading(true);
        boosterPicker=new Button(this);boosterPicker.setAllCaps(false);
        boosterPicker.setMinHeight(dp(44));boosterPicker.setTextSize(13);
        boosterPicker.setPadding(dp(16),0,dp(16),0);
        boosterPicker.setOnClickListener(v->showBoosterAppearances());
        LinearLayout.LayoutParams pickerParams=new LinearLayout.LayoutParams(-2,-2);
        pickerParams.gravity=Gravity.CENTER_HORIZONTAL;box.addView(boosterPicker,pickerParams);
        LinearLayout globes=new LinearLayout(this);globes.setGravity(Gravity.CENTER);
        normalDial=new BoosterInstrument(this,boosterTheme,false);
        extraDial=new BoosterInstrument(this,boosterTheme,true);
        boolean stacked=getResources().getConfiguration().screenWidthDp<335||getResources().getConfiguration().fontScale>1.3f;
        if(stacked)globes.setOrientation(LinearLayout.VERTICAL);
        for(View dial:new View[]{normalDial,extraDial})
            globes.addView(dial,stacked?new LinearLayout.LayoutParams(dp(202),-2):new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams dialParams=new LinearLayout.LayoutParams(-1,-2);
        dialParams.topMargin=dp(10);dialParams.bottomMargin=dp(9);
        box.addView(globes,dialParams);
        boosterControls=new LinearLayout(this);boosterControls.setOrientation(LinearLayout.VERTICAL);
        boosterControls.setPadding(0,0,0,0);
        box.addView(boosterControls,-1,-2);
        LinearLayout normal=new LinearLayout(this);boosterNormalPanel=normal;normal.setOrientation(LinearLayout.VERTICAL);
        normal.setPadding(dp(12),dp(9),dp(12),dp(9));
        boosterControls.addView(normal,-1,-2);
        LinearLayout normalTitle=new LinearLayout(this);normalTitle.setGravity(Gravity.CENTER_VERTICAL);
        normal.addView(normalTitle,-1,-2);
        boosterRowTitle(normalTitle,"Volume normal");
        normalPercent=volumePercent(normalTitle);normalPercent.setTextColor(accent);
        volumeLabel=text(normal,"Consultando volume…",13,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);normal.addView(row,new LinearLayout.LayoutParams(-1,-2));
        volumeDown=volumeButton(row,"−","Diminuir volume de mídia",accent,()->stepVolume(-1));
        volumeSlider=new ExtraGainSeekBar(this);volumeSlider.setContentDescription("Volume de mídia do telefone, de zero a cem por cento conforme os níveis do Android");boosterSlider(volumeSlider);
        row.addView(volumeSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        volumeUp=volumeButton(row,"+","Aumentar volume de mídia",accent,()->stepVolume(1));
        volumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){draggingVolume=true;}
            public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                if(!fromUser)return;
                int chosen=AutoCarVolumePolicy.percent(progress,bar.getMax());
                normalPercent.setText(chosen+"%");
                if(!draggingVolume)setMediaVolume(progress,false);
                else {
                    volumeLabel.setText("Ajuste escolhido: "+chosen+"%");
                    normalDial.updateNormal(chosen,true,true);
                }
            }
            public void onStopTrackingTouch(SeekBar bar){draggingVolume=false;setMediaVolume(bar.getProgress(),false);}
        });
        rangeLabels(normal);
        text(normal,"Mídia do Android; o carro pode ter volume independente.",12,false);
        addExtraGain(boosterControls);
        applyBoosterAppearance();
        refreshVolume();
    }
    private void addExtraGain(LinearLayout box){
        LinearLayout section=new LinearLayout(this);boosterExtraPanel=section;section.setOrientation(LinearLayout.VERTICAL);
        int accent=boosterAccent();
        section.setPadding(dp(12),dp(9),dp(12),dp(9));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);box.addView(section,lp);
        LinearLayout extraTitle=new LinearLayout(this);extraTitle.setGravity(Gravity.CENTER_VERTICAL);
        section.addView(extraTitle,-1,-2);boosterRowTitle(extraTitle,"Volume extra");
        extraPercent=volumePercent(extraTitle);extraPercent.setTextColor(accent);
        extraStatus=text(section,"Desligado · toque em + ou arraste a barra para ativar",12,false);
        extraStatus.setTextColor(LIGHT);
        extraStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        extraEligibility=text(section,"Verificando condição para ganho extra…",12,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        section.addView(row,new LinearLayout.LayoutParams(-1,-2));
        extraDown=volumeButton(row,"−","Diminuir ganho extra",accent,()->stepExtraGain(-1));
        extraSlider=new ExtraGainSeekBar(this);extraSlider.setMax(AutoCarExtraGainPolicy.MAX_STEP);
        extraSlider.setSaveEnabled(false);
        extraSlider.setContentDescription("Ganho adicional de áudio, de zero a cem por cento do limite experimental de até seis vírgula zero dois decibéis");
        boosterSlider(extraSlider);
        row.addView(extraSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        extraUp=volumeButton(row,"+","Aumentar ganho extra",accent,()->stepExtraGain(1));
        rangeLabels(section);
        LinearLayout protection=new LinearLayout(this);boosterProtectionPanel=protection;protection.setOrientation(LinearLayout.VERTICAL);
        protection.setPadding(dp(13),dp(8),dp(13),dp(8));
        LinearLayout.LayoutParams protectionParams=new LinearLayout.LayoutParams(-1,-2);
        protectionParams.topMargin=dp(9);box.addView(protection,protectionParams);
        boosterProtectionTitle=text(protection,"Proteção sonora",16,true);
        boosterProtectionTitle.setTextColor(accent);
        appliedGain=text(protection,"",14,true);
        bypass=new Button(this);
        bypass.setText("Zerar ganho extra");
        bypass.setMinHeight(dp(48));bypass.setAllCaps(false);
        bypass.setOnClickListener(v->chooseExtraGain(0,false));
        boosterProtection=text(protection,"Booster desativado · sem amplificação",13,false);
        protection.addView(bypass,-1,-2);
        refreshExtraGainControls();
        extraToggle=new Button(this);extraToggle.setAllCaps(false);extraToggle.setText("Ativar Booster");
        boosterKey(extraToggle,18);
        extraToggle.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.guardian_power,0,0,0);
        extraToggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(accent));
        extraToggle.setCompoundDrawablePadding(dp(8));
        extraToggle.setMinHeight(dp(48));
        LinearLayout.LayoutParams toggleParams=new LinearLayout.LayoutParams(-1,-2);toggleParams.topMargin=dp(9);box.addView(extraToggle,toggleParams);
        extraToggle.setOnClickListener(v->{
            if(activation.pending()){stopExtraGain("Ativação cancelada");return;}
            if(extraGain.active()){stopExtraGain("Desligado · ganho removido");return;}
            confirmExtraGain(0);
        });
        extraSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){draggingExtra=true;}
            public void onStopTrackingTouch(SeekBar b){
                draggingExtra=false;
                if(extraGain.active())extraSlider.confirmAdjustment();
                else chooseExtraGain(b.getProgress(),false);
            }
            public void onProgressChanged(SeekBar b,int progress,boolean fromUser){
                if(!fromUser)return;
                if(extraGain.active()||!draggingExtra)chooseExtraGain(progress,false);
                else extraPercent.setText(progress+"%");
            }
        });
        text(box,"Aumente aos poucos e compare com 0% no mesmo trecho da música. O percentual indica o reforço solicitado. O ganho em dB mostra o ajuste aceito pelo Android. O Booster desliga ao sair desta tela.",12,false);
        refreshExtraEligibility();
    }

    // A standalone test APK needs its own opt-in. Never turn permission into
    // consent to amplify, or restart a cancelled gain request on resume.
    private boolean offerBoosterAccess(){
        if(!needsPlayerSession()
                ||ShizukuUsage.state(this)!=ShizukuUsage.State.NEEDS_PERMISSION)return false;
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("Identificar a música com o Shizuku")
            .setMessage("Com o gravador ligado, o Booster precisa identificar a sessão do player. "
                +"O Shizuku concede acesso avançado ao Guardian. Para o Booster, a consulta é local e não grava áudio. "
                +"Depois de autorizar, toque de novo em Ativar Booster ou em +.")
            .setNegativeButton("Cancelar",null)
            .setPositiveButton("Autorizar Shizuku",(d,w)->{
                if(!resumed||isFinishing()||isDestroyed())return;
                extraStatus.setText("Confira a autorização e toque novamente em Ativar Booster ou em +.");
                try{
                    if(ShizukuUsage.state(this)==ShizukuUsage.State.NEEDS_PERMISSION)
                        Shizuku.requestPermission(REQUEST_BOOSTER_ACCESS);
                }catch(RuntimeException error){
                    extraStatus.setText("Abra o Shizuku e confira a autorização desta versão do Guardian.");
                }
            }).create();
        boostConfirmation=dialog;
        dialog.setOnDismissListener(d->{if(boostConfirmation==dialog)boostConfirmation=null;});
        dialog.show();
        return true;
    }
    private void confirmExtraGain(int step){
        if(boostConfirmation!=null||!resumed||isFinishing()||isDestroyed()
                ||activation.pending()||extraGain.active())return;
        // A drag is only a proposal until the user has accepted the displayed level.
        extraSlider.setProgress(0);
        refreshExtraGainControls();
        if(!extraToggle.isEnabled()||offerBoosterAccess())return;
        CheckBox accept=new CheckBox(this);
        accept.setText("Entendo os riscos para a audição e os alto-falantes e quero ativar o Booster.");
        accept.setPadding(dp(20),dp(8),dp(20),dp(8));
        String selection=step>0?"Ganho escolhido de "+step+"%. O aumento será gradual."
            :"Comece em 0% e ajuste com o botão + ou a barra.";
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("Volume Booster")
            .setMessage(selection+"\n\nReduza o volume normal antes de testar, sem fones e com o carro parado. "
                +"Se ouvir distorção, reduza o ganho.\n\nO efeito só começa com música. Se estiver pausada, toque em Tocar aqui em até 30 segundos. "
                +"O limite é de +6,02 dB com limitador ou +3 dB no modo básico. Zerar remove o ganho.\n\n"
                +"Com o gravador ligado, só a sessão da música pode receber ganho. Autorize o Shizuku e use um player compatível. "
                +"Sem o gravador, o efeito global pode afetar outros sons. O Android pode recusar o efeito.")
            .setView(accept).setNegativeButton("Cancelar",null)
            .setPositiveButton("Ativar",(d,w)->{if(accept.isChecked())startExtraGain(step);}).create();
        boostConfirmation=dialog;
        dialog.setOnDismissListener(d->{if(boostConfirmation==dialog)boostConfirmation=null;});
        dialog.setOnShowListener(d->{
            Button positive=dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            positive.setEnabled(false);
            accept.setOnCheckedChangeListener((b,checked)->positive.setEnabled(checked));
        });
        dialog.show();
    }

    // Selection changes appearance only; the active Android gain/volume state is untouched.
    private int boosterAccent(){return BoosterSkin.primary(boosterTheme);}
    private int boosterSecondary(){return BoosterSkin.secondary(boosterTheme);}
    private BoosterSkin boosterSurface(View view,boolean bright,int radius){
        return new BoosterSkin(view,boosterTheme,bright,radius);
    }
    private void rangeLabels(LinearLayout parent){
        LinearLayout line=new LinearLayout(this);line.setPadding(dp(48),0,dp(48),0);
        for(String value:new String[]{"0%","100%"}){
            TextView mark=new TextView(this);mark.setText(value);mark.setTextSize(11);
            mark.setTextColor(LIGHT);mark.setGravity(value.equals("0%")?Gravity.START:Gravity.END);
            line.addView(mark,new LinearLayout.LayoutParams(0,-2,1));
        }
        parent.addView(line,-1,-2);
    }
    private void showBoosterAppearances(){
        PopupMenu menu=new PopupMenu(this,boosterPicker);
        for(int style:BoosterPanelStyle.ORDER){
            menu.getMenu().add(1,style+1,style==2?0:style+1,GuardianPanel.NAMES[style])
                .setCheckable(true).setChecked(style==boosterTheme);
        }
        menu.getMenu().setGroupCheckable(1,true,true);
        menu.setOnMenuItemClickListener(item->{
            int selected=item.getItemId()-1;
            if(selected<0||selected>=GuardianPanel.NAMES.length)return false;
            getSharedPreferences("guardian_ui",MODE_PRIVATE).edit()
                .putInt(BoosterPanelStyle.KEY,GuardianPanel.preference(selected)).apply();
            boosterTheme=selected;applyBoosterAppearance();return true;
        });
        menu.show();
    }
    private void applyBoosterAppearance(){
        boosterEdition.setText(boosterTheme==0?"ESMERALDA NX 2027":GuardianPanel.NAMES[boosterTheme]);
        boosterEdition.setTextColor(boosterSecondary());
        appliedGain.setTextColor(boosterSecondary());
        boosterKey(bypass,24);
        GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            boosterTheme==0?new int[]{0xff0e4337,0xff021310,0xff05251e}:
            new int[]{NxGlass.blend(0xff0b151e,GuardianPanel.base(boosterTheme),.52f),
                0xff0b1720,NxGlass.blend(0xff10212b,GuardianPanel.base(boosterTheme),.46f)});
        backdrop.setCornerRadius(dp(20));backdrop.setStroke(dp(1),boosterTheme==0?0xff38cd98:0xff2f4852);
        boosterShell.setBackground(backdrop);
        boosterNormalPanel.setBackground(boosterSurface(boosterNormalPanel,false,16));
        boosterExtraPanel.setBackground(boosterSurface(boosterExtraPanel,false,16));
        boosterProtectionPanel.setBackground(boosterSurface(boosterProtectionPanel,false,16));
        boosterPicker.setText("Aparência: "+GuardianPanel.NAMES[boosterTheme]+"  ▾");
        boosterKey(boosterPicker,32);
        normalDial.setTheme(boosterTheme);extraDial.setTheme(boosterTheme);
        normalPercent.setTextColor(boosterSecondary());extraPercent.setTextColor(boosterSecondary());
        boosterProtectionTitle.setTextColor(boosterSecondary());
        GuardianGlyph shield=new GuardianGlyph(GuardianGlyph.Kind.NX_SHIELD,boosterSecondary());
        shield.setBounds(0,0,dp(24),dp(24));
        boosterProtectionTitle.setCompoundDrawablesRelative(shield,null,null,null);
        boosterProtectionTitle.setCompoundDrawablePadding(dp(8));
        boosterSlider(volumeSlider);boosterSlider(extraSlider);
        boosterKey(volumeDown,24);boosterKey(volumeUp,24);boosterKey(extraDown,24);boosterKey(extraUp,24);
        boosterKey(extraToggle,30);
        extraToggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(boosterSecondary()));
    }
    private void boosterKey(Button b,int radius){
        b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44ffffff),boosterSurface(b,true,radius),null));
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
        AudioGlass.slider(s,accent); // Retain native interaction and haptic feedback.
        int thumbSize=dp(24),rim=dp(1);
        GradientDrawable frame=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xffefffff,0xff8aafbc,secondary,0xff304b56});
        frame.setShape(GradientDrawable.OVAL);frame.setSize(thumbSize,thumbSize);
        GradientDrawable lens=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xffe1f4f8,0xff688892,0xffc7dfe3,0xff284b54,0xffa7c8ce});
        lens.setShape(GradientDrawable.OVAL);
        android.graphics.drawable.LayerDrawable thumb=new android.graphics.drawable.LayerDrawable(
            new android.graphics.drawable.Drawable[]{frame,lens});
        thumb.setLayerInset(1,rim,rim,rim,rim);
        s.setThumb(thumb);s.setThumbOffset(thumbSize/2);
        s.setPadding(dp(16),0,dp(16),0);
        GradientDrawable track=new GradientDrawable();track.setColor(0xff253942);
        track.setStroke(dp(1),NxGlass.blend(0xff607e88,accent,.28f));
        track.setCornerRadius(dp(8));
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{accent,NxGlass.blend(accent,secondary,.55f),secondary,0xffddfaff});
        fill.setCornerRadius(dp(5));
        android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(
            new android.graphics.drawable.Drawable[]{track,new android.graphics.drawable.ClipDrawable(
                fill,Gravity.LEFT,android.graphics.drawable.ClipDrawable.HORIZONTAL)});
        for(int i=0;i<2;i++){
            layers.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);
            layers.setLayerHeight(i,dp(i==0?11:7));
        }
        layers.setId(0,android.R.id.background);layers.setId(1,android.R.id.progress);s.setProgressDrawable(layers);
    }
    private void refreshBoosterDial(){
        if(extraDial==null||boosterProtection==null)return;
        boolean active=extraGain.active();
        int percent=active?gainPlan.maxRequested():activation.selected();
        int confirmed=active?Math.max(extraGain.confirmedLeft(),extraGain.confirmedRight()):0;
        extraDial.updateExtra(percent,confirmed,active,activation.pending());
        bypass.setEnabled(percent>0||confirmed>0);
        String values=!active?"Ganho aplicado  ·  0 dB":
            extraGain.stereo()?String.format(java.util.Locale.getDefault(),"Esquerda  +%.2f dB    Direita  +%.2f dB",
                extraGain.confirmedLeft()/100f,extraGain.confirmedRight()/100f):
            String.format(java.util.Locale.getDefault(),"Ganho aplicado  ·  +%.2f dB",confirmed/100f);
        if(!values.contentEquals(appliedGain.getText()))appliedGain.setText(values);
        boolean limited=active&&extraGain.ceiling()==AutoCarExtraGainPolicy.MAX_GAIN_MB;
        String protection=!active?(activation.pending()?"Aguardando ativação · sem amplificação":"Booster desativado · sem amplificação")
            :limited?(confirmed>0?"Limitador de picos ativo":"Limitador disponível · ganho 0%")
            :"Modo básico · limitador de picos indisponível";
        if(!protection.contentEquals(boosterProtection.getText()))boosterProtection.setText(protection);
    }
    private void refreshExtraEligibility(){
        if(extraEligibility==null||extraToggle==null)return;
        boolean eligible=false,highVolume=false,playing=false;
        String title="Rota de áudio indisponível.";
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(audio!=null){
                int min=audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                if(!gainAllowed(false))title=CarMicService.usingFocus
                    ?"Aguarde o fim do teste de foco breve.":"Aguarde o microfone ficar pronto.";
                else if(audio.isVolumeFixed())title="O Android fixou o volume nesta rota.";
                else if(audio.getMode()!=AudioManager.MODE_NORMAL)title="Aguarde o fim do modo de comunicação.";
                else if(AutoCarVolumePolicy.valid(min,max,current)){
                    int pct=AutoCarVolumePolicy.percent(current-min,max-min);
                    eligible=AutoCarExtraGainPolicy.allowed(min,max,current,false);
                    highVolume=pct>60;
                    playing=extraGain.active()||AutoCarExtraGainTrial.mediaPlaying(audio);
                    title=activation.pending()&&!playing?"Toque em Tocar nesta tela em até 30 s."
                        :!playing?"Escolha o ganho e depois toque a música.":"Volume normal "+pct+"% · ganho independente.";
                    if(highVolume)title+=" Reduza o volume normal antes do teste.";
                }
            }
        }catch(RuntimeException ignored){}
        extraEligibility.setText(title);
        extraEligibility.setTextColor(eligible&&playing&&!highVolume?GREEN:0xffffd18a);
        extraToggle.setEnabled(activation.pending()||eligible||extraGain.active());
        String action=activation.pending()?"Cancelar ativação":extraGain.active()?"Desativar Booster":"Ativar Booster";
        if(!action.contentEquals(extraToggle.getText()))extraToggle.setText(action);
        updateGainButtons(eligible);
        if(universalOpen)universal.gain(chosenExtraGain(),Math.max(extraGain.confirmedLeft(),extraGain.confirmedRight()),
            extraGain.active(),activation.pending(),extraToggle.isEnabled(),
            eligible?extraStatus.getText().toString():title);
        refreshBoosterDial();
        if(cabin!=null)cabin.showBooster(extraGain.active(),extraGain.stereo(),gainPlan.requested(0),gainPlan.requested(1),extraToggle.isEnabled(),activation.pending(),
            activation.pending()||extraGain.active()||eligible?extraStatus.getText():title);
    }
    private int chosenExtraGain(){
        return extraGain.active()?gainPlan.maxRequested():activation.selected();
    }
    private void updateGainButtons(boolean eligible){
        if(extraSlider==null||extraDown==null||extraUp==null)return;
        int step=chosenExtraGain();
        boolean canChoose=eligible||activation.pending()||extraGain.active();
        extraSlider.setEnabled(canChoose);
        extraDown.setEnabled(canChoose&&step>0);
        extraUp.setEnabled(canChoose&&step<AutoCarExtraGainPolicy.MAX_STEP);
        extraDown.setAlpha(extraDown.isEnabled()?1f:0.45f);
        extraUp.setAlpha(extraUp.isEnabled()?1f:0.45f);
    }
    private void refreshExtraGainControls(){
        if(extraSlider==null||extraDown==null||extraUp==null)return;
        extraPercent.setText(chosenExtraGain()+"%");
        refreshExtraEligibility();
    }
    private void stepExtraGain(int delta){
        chooseExtraGain(chosenExtraGain()+delta,true);
    }
    private void chooseExtraGain(int requested,boolean animate){
        if(extraGain.active()){setExtraGainProgress(requested,animate);return;}
        if(activation.pending()){
            if(requested<=0){stopExtraGain("Ativação cancelada");return;}
            activation.choose(requested);
            extraSlider.setProgress(activation.selected());
            showWaitingGain();
            refreshExtraGainControls();
        }else if(requested>0)confirmExtraGain(requested);
        else refreshExtraGainControls();
    }
    private void showWaitingGain(){
        String waiting=activation.selected()+"% escolhido · aguardando música · sem amplificação";
        if(!waiting.contentEquals(extraStatus.getText()))extraStatus.setText(waiting);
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
            if(!resumed||isFinishing()||isDestroyed())throw new IllegalStateException();
            int left=gainPlan.next(0,timed),right=gainPlan.next(1,timed);
            extraGain.adjust(getSystemService(AudioManager.class),left,right);
            gainPlan.confirm(left,right);
            refreshBoosterDial();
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
    private void startExtraGain(int step){
        if(activation.pending()||extraGain.active()||!resumed)return;
        activation.request(android.os.SystemClock.elapsedRealtime(),step);
        if(needsPlayerSession())activation.requireSession();
        extraSlider.setProgress(activation.selected());
        refreshExtraGainControls();
        pollActivation();
    }
    private boolean recorderStarting(){
        return pendingPlay()||stoppingMic||openingRecorder||!gainAllowed(false);
    }
    private void pollActivation(){
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(needsPlayerSession())activation.requireSession();
            boolean permitted=resumed&&!isFinishing()&&!isDestroyed()
                &&AutoCarExtraGainTrial.routeAllowed(audio);
            switch(activation.poll(android.os.SystemClock.elapsedRealtime(),permitted,
                    permitted&&!recorderStarting()&&AutoCarExtraGainTrial.mediaPlaying(audio))){
                case WAIT:
                    if(recorderStarting())extraStatus.setText("Aguardando o gravador · sem amplificação");
                    else showWaitingGain();
                    break;
                case LOOK_UP:
                    extraStatus.setText("Identificando a sessão da música…");
                    refreshExtraEligibility();
                    final long generation=++gainGeneration;
                    gainSessions=sessionSource.create(this,gainPlayerUids(),sessions->{
                        if(generation==gainGeneration)startExtraGainEngine(sessions);
                    });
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
    private String missingSessionHint(){
        switch(ShizukuUsage.state(this)){
            case OFFLINE: return "Inicie o Shizuku e volte ao Booster.";
            case NEEDS_PERMISSION: return "Toque em Ativar Booster para autorizar o Shizuku.";
            case PAUSED: return "Reative o Shizuku no painel do Guardian.";
            case UNSUPPORTED: return "Use o perfil principal e o Shizuku compatível via ADB.";
            default: return "Toque a música no YouTube, YouTube Music ou Spotify e tente novamente.";
        }
    }
    private void startExtraGainEngine(int[] sessions){
        if(gainSessions==null)return;
        // A change after the first attachment is a new target. Release only
        // our gain and require a new confirmation; never transfer it.
        if(!activation.pending()){
            stopExtraGain("Sessão da música alterada. Ative o Booster novamente.");
            return;
        }
        if(!activation.canAttach(android.os.SystemClock.elapsedRealtime())){
            stopExtraGain("Tempo esgotado. Confira a música e ative novamente.");
            return;
        }
        boolean sessionOnly=activation.sessionRequired()||needsPlayerSession();
        int requested=activation.consume();
        try{
            if(!resumed||isFinishing()||isDestroyed())throw new IllegalStateException();
            // Recheck after the async session lookup. The recorder can start in either order.
            if(recorderStarting()){
                stopExtraGain("Aguarde o gravador ficar pronto e ative o Booster novamente.");
                return;
            }
            if(sessionOnly&&sessions.length==0){
                stopExtraGain("Sessão da música não encontrada. "
                    +(CarMicService.running?"Gravador mantido. ":"")+missingSessionHint());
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
            if(requested>0){
                extraStatus.setText("Aplicando ganho gradual de "+requested+"%…");
                setExtraGainProgress(requested,false);
            }else{
                showBypass(false);
                refreshExtraGainControls();
                extraSlider.confirmAdjustment();
            }
        }catch(RuntimeException e){
            stopExtraGain(sessions.length==0
                ?"Efeito global indisponível. Confira o player e a autorização do Shizuku para usar a sessão da música."
                :"O Android não liberou o efeito para esta música. Confira se outro amplificador está ligado.");
        }
    }
    private void checkExtraGain(){
        if(activation.pending()){pollActivation();return;}
        if(!extraGain.active())return;
        try{if(extraGain.valid(getSystemService(AudioManager.class)))return;}
        catch(RuntimeException ignored){}
        stopExtraGain("Ganho extra encerrado: volume, rota ou controle do efeito mudou.");
    }
    private void stopExtraGain(String message){
        ui.removeCallbacks(gainTick);
        gainPlan.reset();
        activation.reset();
        gainGeneration++;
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
            int actualPercent=AutoCarVolumePolicy.percent(current-min,max-min);
            normalPercent.setText(actualPercent+"%");
            normalDial.updateNormal(actualPercent,true,false);
            volumeLabel.setText("Mídia do Android • "+current+"/"+max+(fixed?" · fixo pelo Android":""));
            refreshExtraEligibility();
        }catch(RuntimeException e){volumeSlider.setEnabled(false);volumeDown.setEnabled(false);volumeUp.setEnabled(false);normalPercent.setText("—");normalDial.updateNormal(0,false,false);volumeLabel.setText("Volume indisponível nesta rota.");}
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
        Intent intent=playerIntent(player);
        if(intent==null){refreshPlayerShortcuts();playerStatus.setText(player.label+" indisponível neste perfil.");return;}
        try{
            startActivity(intent);
            transport.close();
            lastOpenedPlayer=player;
            getPreferences(MODE_PRIVATE).edit().putString("transportPlayer",player.pkg).putBoolean("systemMedia",false).apply();
            systemMedia.setChecked(false);
            mediaStatus.setText(player==AutoCarPlayer.YOUTUBE
                ?"Inicie um vídeo no YouTube. Volte e toque em Tocar para retomar."
                :"Toque em Tocar para iniciar ou retomar a fila do "+player.label+".");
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
        b.setContentDescription(label+" música");b.setOnClickListener(v->{
            if(command==AutoCarMediaKeys.Command.PLAY){
                if(stoppingMic||openingRecorder||pendingPlay())return;
                if(!systemMedia.isChecked()&&lastOpenedPlayer==null){
                    mediaStatus.setText("Escolha um aplicativo acima.");return;
                }
                if(armed&&!CarMicService.running){
                    startRequested=true;micUiMessage=null;
                    transport.close();
                    refreshMicUi();
                    return;
                }
                if(CarMicService.running&&!CarMicService.ready){
                    mediaStatus.setText("Aguarde o microfone ou desmarque o gravador para tocar sem ele.");
                    return;
                }
            }else{
                if(command==AutoCarMediaKeys.Command.PAUSE&&(extraGain.active()||activation.pending()))
                    stopExtraGain("Música pausada. O ganho foi zerado.");
                cancelPendingPlay();
            }
            sendMedia(command,label);
        });
    }
    private android.app.AlertDialog youtubeChoice;
    private boolean returningFromMediaSettings;
    private final AutoCarTransport.Status transportStatus=new AutoCarTransport.Status(){
        @Override public void show(String message){mediaStatus.setText(message);}
        @Override public void chooseYouTubeControl(){offerYouTubeControl();}
    };
    private void offerYouTubeControl(){
        if(!visibleForPlay()||lastOpenedPlayer!=AutoCarPlayer.YOUTUBE||systemMedia.isChecked())return;
        if(youtubeChoice!=null&&youtubeChoice.isShowing())return;
        mediaStatus.setText("Escolha como controlar a reprodução do YouTube.");
        long session=CarMicService.sessionStartedElapsedMs;
        boolean withMic=CarMicService.running;
        youtubeChoice=new android.app.AlertDialog.Builder(this)
            .setTitle("Tocar no YouTube")
            .setMessage("Usar Android ativa o modo Android e envia Tocar ao player atual, que pode ser outro app. Não pede permissão.\n\n"
                +"Controle direto procura só a sessão do YouTube. O Android exige acesso às notificações para isso. "
                +"O Guardian não lê nem salva mensagens. Se autorizar, volte e toque em Tocar.")
            .setPositiveButton("Usar Android",(dialog,which)->{
                if(!resumed||isFinishing()||isDestroyed()||lastOpenedPlayer!=AutoCarPlayer.YOUTUBE)return;
                if(withMic&&(stoppingMic||!CarMicService.running||!CarMicService.ready
                        ||session!=CarMicService.sessionStartedElapsedMs)){
                    mediaStatus.setText("Sessão do gravador alterada. Toque em Tocar novamente.");return;
                }
                systemMedia.setChecked(true);
                sendMedia(AutoCarMediaKeys.Command.PLAY,"Tocar");
            })
            .setNeutralButton("Controle direto",(dialog,which)->openMediaSettings())
            .setNegativeButton("Cancelar",null).create();
        youtubeChoice.show();
    }
    void openMediaSettings(){
        if(!resumed||isFinishing()||isDestroyed())return;
        Intent detail=new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                MediaSessionAccess.component(this).flattenToString());
        for(Intent intent:new Intent[]{detail,new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)}){
            try{
                startActivity(intent);
                returningFromMediaSettings=true;
                return;
            }catch(RuntimeException unavailable){ /* Try the general settings list. */ }
        }
        mediaStatus.setText("Acesso indisponível neste aparelho. Você pode usar o modo Android.");
    }
    private void sendMedia(AutoCarMediaKeys.Command command,String label){
        if(!systemMedia.isChecked()){
            if(lastOpenedPlayer==null){mediaStatus.setText("Escolha um aplicativo acima.");return;}
            if(command==AutoCarMediaKeys.Command.PLAY&&CarMicService.running){
                long started=CarMicService.sessionStartedElapsedMs;
                transport.send(lastOpenedPlayer,command,label,transportStatus,
                    ()->visibleForPlay()&&!stoppingMic&&CarMicService.running&&CarMicService.ready
                        &&CarMicService.sessionStartedElapsedMs==started);
            }else transport.send(lastOpenedPlayer,command,label,transportStatus);
            return;
        }
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null){mediaStatus.setText("Controles de mídia indisponíveis neste aparelho.");return;}
        try{
            AutoCarMediaKeys.send(command,(action,key)->audio.dispatchMediaKeyEvent(new KeyEvent(action,key)));
            mediaStatus.setText(label+": comando enviado ao Android. O player decide como responder.");
        }catch(RuntimeException error){mediaStatus.setText("O Android não aceitou o comando de mídia.");}
    }
    private boolean visibleForPlay(){
        return resumed&&hasWindowFocus()&&!isFinishing()&&!isDestroyed();
    }
    private boolean pendingPlay(){
        return permissionPending||startRequested||recorderPlay.waiting();
    }
    private boolean micAllowed(){
        return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            &&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
    }
    private void stopMic(){
        stoppingMic=CarMicService.running;
        stopService(new Intent(this,CarMicService.class));
    }
    private void cancelPendingPlay(){
        startRequested=false;
        if(recorderPlay.waiting()&&(!CarMicService.running||CarMicService.sessionTicket==pendingTicket))
            stopMic();
        recorderPlay.cancel();
        pendingTicket=0;
    }
    private void failPlay(String message){
        cancelPendingPlay();
        micUiMessage=message;
        mediaStatus.setText(message);
    }
    private void startFromPlay(){
        if(!startRequested||!armed||permissionPending||!visibleForPlay())return;
        startRequested=false;
        if(CarMicService.running||stoppingMic)return;
        if(!micAllowed()){
            java.util.ArrayList<String> missing=new java.util.ArrayList<>();
            for(String name:new String[]{android.Manifest.permission.RECORD_AUDIO,android.Manifest.permission.POST_NOTIFICATIONS})
                if(checkSelfPermission(name)!=PackageManager.PERMISSION_GRANTED)missing.add(name);
            permissionPending=true;
            try{requestPermissions(missing.toArray(new String[0]),REQUEST_MIC);}
            catch(RuntimeException error){
                permissionPending=false;
                failPlay("Não foi possível solicitar as permissões.");
            }
            return;
        }
        try{
            android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
            if(nm==null||!nm.areNotificationsEnabled()){
                failPlay("Ative as notificações para poder desligar o gravador.");return;
            }
            boolean original=originalFocus.isChecked();
            activation.requireSession();
            if(extraGain.active())
                stopExtraGain("Ganho zerado antes de iniciar o gravador. Ative novamente com a música tocando.");
            pendingTicket=recorderPlay.arm(true,android.os.SystemClock.elapsedRealtime());
            previousMicState=CarMicService.state;
            startForegroundService(new Intent(this,CarMicService.class)
                .setAction(CarMicService.ACTION_START)
                .putExtra(CarMicService.EXTRA_TICKET,pendingTicket)
                .putExtra(CarMicService.EXTRA_ORIGINAL_FOCUS,original));
            mediaStatus.setText("Aguardando a primeira leitura do gravador…");
        }catch(RuntimeException error){failPlay("O Android não permitiu iniciar o gravador.");}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=REQUEST_MIC||!permissionPending)return;
        permissionPending=false;
        if(!armed||isFinishing())return;
        if(results.length==0||!micAllowed()){
            failPlay("Autorize o microfone e as notificações ou desmarque o gravador para tocar sem ele.");
        }else startRequested=true;
        refreshMicUi();
    }
    private void advancePlay(){
        startFromPlay();
        if(!recorderPlay.waiting())return;
        long now=android.os.SystemClock.elapsedRealtime();
        if(!CarMicService.running&&!java.util.Objects.equals(previousMicState,CarMicService.state)){
            failPlay(CarMicService.state);return;
        }
        if(recorderPlay.expired(now)){
            if(recorderPlay.keepSessionOnTimeout(CarMicService.running,CarMicService.sessionTicket)){
                // Only the pending Play expired. Do not stop a user-started foreground
                // recorder or dispatch a delayed Play after the original tap expired.
                recorderPlay.cancel();
                pendingTicket=0;
                armed=false;
                mediaStatus.setText("O início demorou. Aguarde o gravador ficar pronto e toque em Tocar novamente.");
            }else failPlay("Microfone não confirmado. Tente outra vez ou desmarque o gravador.");
            return;
        }
        if(visibleForPlay()&&CarMicService.running&&CarMicService.ready
                &&recorderPlay.take(CarMicService.sessionTicket,now)){
            // The start deadline ends here. It never stops an established session.
            armed=false;
            pendingTicket=0;
            sendMedia(AutoCarMediaKeys.Command.PLAY,"Tocar");
        }
    }
    private void openRecorder(){
        if(!resumed||openingRecorder||isFinishing()||isDestroyed())return;
        if(extraGain.active()||activation.pending())stopExtraGain("Ganho zerado ao abrir o gravador.");
        openingRecorder=true;
        try{
            startActivity(new Intent(this,CarRecorderActivity.class)
                .putExtra(CarRecorderActivity.EXTRA_PLAYER,lastOpenedPlayer==null?null:lastOpenedPlayer.pkg)
                .putExtra(CarRecorderActivity.EXTRA_SYSTEM_MEDIA,systemMedia==null||systemMedia.isChecked()||lastOpenedPlayer==null));
        }catch(RuntimeException error){
            openingRecorder=false;micUiMessage="Não foi possível abrir o gravador.";
        }
        refreshMicUi();
    }
    private void refreshMicUi(){
        if(backgroundMic==null||micStatus==null)return;
        advancePlay();
        if(sensitivity!=null)sensitivity.refresh();
        boolean running=CarMicService.running;
        if(!running)stoppingMic=false;
        if(running){
            micUiMessage=null;
            if(!recorderPlay.waiting()&&!stoppingMic)armed=false;
            if(!stoppingMic)originalFocus.setChecked(CarMicService.originalFocusSelected);
        }
        boolean checked=!stoppingMic&&(running||armed);
        originalFocus.setEnabled(armed&&!running&&!pendingPlay()&&!stoppingMic);
        updatingMic=true;
        try{if(backgroundMic.isChecked()!=checked)backgroundMic.setChecked(checked);}
        finally{updatingMic=false;}
        backgroundMic.setEnabled(!stoppingMic&&!openingRecorder);
        viewRecorder.setEnabled(!stoppingMic&&!pendingPlay()&&!openingRecorder);
        String buttonLabel=running?"Ver gravador":"Abrir gravador manual";
        if(!buttonLabel.contentEquals(viewRecorder.getText()))viewRecorder.setText(buttonLabel);
        String message=stoppingMic?"Encerrando gravador…":openingRecorder?"Abrindo gravador…":
            running?CarMicService.state:pendingPlay()?"Aguardando ativação…":
            micUiMessage!=null?micUiMessage:armed?"Toque em Tocar para iniciar":CarMicService.state;
        if(!message.contentEquals(micStatus.getText()))micStatus.setText(message);
        micStatus.setTextColor(!stoppingMic&&CarMicService.ready?GREEN:LIGHT);
    }
    @Override protected void onResume(){
        super.onResume();resumed=true;openingRecorder=false;refreshMicUi();
        if(universalOpen)universal.resumePanel();
        if(returningFromMediaSettings){
            returningFromMediaSettings=false;
            mediaStatus.setText(MediaSessionAccess.enabled(this)
                ?"Controle direto disponível. Toque em Tocar para retomar o YouTube."
                :"Controle direto sem autorização. Você pode usar o modo Android.");
        }
        refreshPlayerShortcuts();refreshVolume();ui.removeCallbacks(refresh);refresh.run();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putBoolean(OPEN_UNIVERSAL,universalOpen);
        out.putBoolean("directUniversal",directUniversal);
        out.putBoolean("micArmed",armed&&!CarMicService.running);
        out.putBoolean("originalFocus",originalFocus.isChecked());
        if(lastOpenedPlayer!=null)out.putString("lastOpenedPlayer",lastOpenedPlayer.pkg);
        super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy(){
        if(universalOpen)getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(closeUniversal);
        Shizuku.removeRequestPermissionResultListener(boosterPermission);
        super.onDestroy();
    }
    @Override protected void onPause(){
        resumed=false;
        if(universalOpen)universal.pausePanel();
        if(boostConfirmation!=null){boostConfirmation.dismiss();boostConfirmation=null;}
        if(youtubeChoice!=null){youtubeChoice.dismiss();youtubeChoice=null;}
        if(!permissionPending)cancelPendingPlay();
        if(isFinishing()&&CarMicService.sessionTicket!=0)stopMic();
        transport.close();if(volumeSlider!=null)volumeSlider.resetFeedback();
        if(extraGain.active()||activation.pending())stopExtraGain("Ganho extra encerrado ao sair da tela.");
        ui.removeCallbacks(refresh);super.onPause();
    }
}
