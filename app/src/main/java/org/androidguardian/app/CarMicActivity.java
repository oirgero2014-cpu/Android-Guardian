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
    private TextView volumeLabel, normalPercent, extraPercent;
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
    private CarAudioDiagnosticBridge gainBridge;
    private boolean gainPending;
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
            refreshExtraEligibility();
            ui.postDelayed(this,400);
        }
    };
    private LinearLayout card;
    private TextView status, detail, mediaStatus, playerStatus;
    private final java.util.EnumMap<AutoCarPlayer,Button> playerButtons=new java.util.EnumMap<>(AutoCarPlayer.class);
    private AutoCarPlayer lastOpenedPlayer;
    private final AutoCarTransport transport=new AutoCarTransport(this);
    private android.widget.Switch systemMedia;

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
        addMediaControls(body);
        addSoundOptions(body);
        addAutoCarThemePicker(body,scroll);
        addAudioTools(body);
        addUniversalPanel(body);
        card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
        card.setPadding(dp(16),dp(20),dp(16),dp(18));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(16),0,dp(16));body.addView(card,lp);

        status=text(card,"",20,true);status.setAccessibilityLiveRegion(1);
        detail=text(card,"",15,false);detail.setMinLines(2);
        timer=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        timer.setMax(300);timer.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(8));
        bar.setMargins(dp(6),dp(4),dp(6),dp(16));card.addView(timer,bar);
        focus=new CheckBox(this);
        focus.setText("Testar foco de áudio");
        focus.setTextSize(16);focus.setTextColor(WHITE);
        focus.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
        focus.setMinHeight(dp(48));card.addView(focus,-2,-2);
        text(card,"Pode pausar o Spotify. Se isso acontecer, toque em Play novamente.",14,false);
        toggle=new Button(this);toggle.setAllCaps(false);toggle.setTextSize(17);toggle.setMinHeight(dp(58));
        toggle.setPadding(dp(20),dp(12),dp(20),dp(12));
        toggle.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.guardian_power,0,0,0);
        toggle.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(0xff10251d));
        toggle.setTypeface(Typeface.DEFAULT_BOLD);card.addView(toggle,-1,-2);
        toggle.setOnClickListener(v->{if(CarMicService.running)stopService(new Intent(this,CarMicService.class));else startTest();});

        text(body,"Teste de som  •  5 minutos",17,true).setTextColor(GREEN);
        text(body,"Inicie a música no Spotify. O teste ativa o microfone e descarta o áudio sem salvar ou enviar. Confira o som no carro.",15,false);
        text(body,"Continua em segundo plano e pode interferir em mensagens de voz. Desligue aqui ou na notificação antes de desconectar.",14,false);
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
        text(parent,"Personalizar AutoCar",16,true);
        Spinner picker=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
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
        dashboard.setBackground(GuardianStyle.glass(this,false));
        parent.addView(dashboard,-1,-2);
        text(dashboard,"Diagnóstico de áudio",18,true);
        TextView result=text(dashboard,"Diagnóstico de áudio ainda não executado",13,false);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        dashboardButton(dashboard,"Executar diagnóstico",GREEN,()->{
            try{
                AudioManager audio=getSystemService(AudioManager.class);
                if(audio==null){result.setText("Serviço de áudio indisponível.");return;}
                int current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                int max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                result.setText("Volume de mídia: "+current+" / "+max+" · diagnóstico local, sem microfone. A saída real da central não foi verificada.");
            }catch(RuntimeException e){result.setText("Não foi possível consultar o áudio.");}
        });
        dashboardButton(dashboard,"Ajuda",0xffffcb70,()->new android.app.AlertDialog.Builder(this)
            .setTitle("Guardian AutoCar")
            .setMessage("Os controles de mídia não precisam do microfone. O teste de microfone é separado e opcional. O suporte a efeitos de áudio depende do aparelho e da central. Use os ajustes com o carro parado.")
            .setPositiveButton("Entendi",null).show());
        dashboardButton(dashboard,"Painel principal",0xff64d9dc,()->finish());
    }
    private void dashboardButton(LinearLayout parent,String label,int color,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(color);
        b.setMinHeight(dp(56));b.setBackground(GuardianStyle.glass(this,false));
        LinearLayout.LayoutParams p=parent.getOrientation()==LinearLayout.HORIZONTAL?
            new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(dp(3),dp(4),dp(3),dp(4));parent.addView(b,p);
        b.setOnClickListener(v->action.run());
    }

    private void addUniversalPanel(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12),dp(12),dp(12),dp(12));panel.setBackground(GuardianStyle.glass(this,false));
        parent.addView(panel,-1,-2);
        text(panel,"GUARDIAN UNIVERSAL",20,true).setGravity(Gravity.CENTER);
        text(panel,"Uma identidade. Duas plataformas.",13,false).setGravity(Gravity.CENTER);
        LinearLayout choices=new LinearLayout(this);panel.addView(choices,-1,-2);
        Button androidButton=new Button(this),ios=new Button(this);
        androidButton.setAllCaps(false);ios.setAllCaps(false);
        androidButton.setText("Android\nAndroid Auto");ios.setText("iPhone\niOS · CarPlay");
        androidButton.setTextColor(GREEN);ios.setTextColor(0xffc8ddff);
        androidButton.setBackground(GuardianStyle.glass(this,true));ios.setBackground(GuardianStyle.glass(this,false));
        choices.addView(androidButton,new LinearLayout.LayoutParams(0,dp(76),1));
        choices.addView(ios,new LinearLayout.LayoutParams(0,dp(76),1));
        TextView info=text(panel,"Android selecionado · recursos disponíveis neste aparelho.",13,false);
        androidButton.setOnClickListener(v->{info.setText("Android selecionado · recursos disponíveis neste aparelho.");});
        ios.setOnClickListener(v->new android.app.AlertDialog.Builder(this)
            .setTitle("iOS Guardian · projeto futuro")
            .setMessage("A versão para iPhone e Apple CarPlay ainda não está disponível. Este aplicativo é para Android. A versão iOS exigirá desenvolvimento próprio e aprovação da Apple.")
            .setPositiveButton("Entendi",null).show());
        text(panel,"Spotify · YouTube · YouTube Music",12,false).setGravity(Gravity.CENTER);
    }

    /** Playback controls are independent of the microphone test. */
    private android.graphics.drawable.GradientDrawable musicSurface(int top,int bottom,int edge,int radius){
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(1),edge);
        return shape;
    }
    private void musicKey(Button b,boolean prominent,boolean selected){
        int top=prominent?0xff9aeeff:selected?0xff154f70:0xff1b3146;
        int end=prominent?0xff47aeff:selected?0xff0b273d:0xff0a1726;
        int edge=prominent?0xffc2f8ff:selected?0xff62dfff:0xff345069;
        b.setBackgroundTintList(null);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(prominent?0x44002138:0x4887dfff),
            musicSurface(top,end,edge,18),null));
        b.setTextColor(prominent?0xff042039:selected?0xffa2f4ff:0xffe8f3ff);
        b.setSelected(selected);
        b.setTypeface(Typeface.DEFAULT_BOLD);
    }
    private void addMediaControls(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12),dp(12),dp(12),dp(8));
        panel.setBackground(musicSurface(0xff122c43,0xff050d18,0xff30516d,24));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(0,dp(16),0,dp(16));parent.addView(panel,params);
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(head,-1,-2);
        TextView title=text(head,"Música",23,true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout wave=new LinearLayout(this);wave.setGravity(Gravity.CENTER);
        wave.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        head.addView(wave,-2,dp(40));
        int[] heights={5,10,17,9,23,32,17,10,20,27,15,8,12,6};
        for(int height:heights){
            View mark=new View(this);
            mark.setBackground(musicSurface(0xffa2eeff,0xff3994ef,0,2));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(3),dp(height));
            lp.setMargins(dp(1),0,dp(1),0);wave.addView(mark,lp);
        }
        addPlayerShortcuts(panel);
        boolean compact=getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>1.15f;
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        mediaButton(row,"Anterior",AutoCarMediaKeys.Command.PREVIOUS,GuardianGlyph.Kind.MEDIA_PREVIOUS);
        mediaButton(row,"Tocar",AutoCarMediaKeys.Command.PLAY,GuardianGlyph.Kind.MEDIA_PLAY);
        if(compact){row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);panel.addView(row,new LinearLayout.LayoutParams(-1,-2));}
        mediaButton(row,"Pausar",AutoCarMediaKeys.Command.PAUSE,GuardianGlyph.Kind.MEDIA_PAUSE);
        mediaButton(row,"Próxima",AutoCarMediaKeys.Command.NEXT,GuardianGlyph.Kind.MEDIA_NEXT);
        mediaStatus=text(panel,"",13,false);
        mediaStatus.setTextColor(0xffc6daef);
        mediaStatus.setGravity(Gravity.CENTER);
        mediaStatus.setPadding(dp(4),dp(10),dp(4),dp(12));
        mediaStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        View divider=new View(this);divider.setBackgroundColor(0xff29455d);panel.addView(divider,-1,dp(1));
        systemMedia=new android.widget.Switch(this);
        systemMedia.setMinHeight(dp(50));systemMedia.setSwitchPadding(dp(10));
        int[][] states={{android.R.attr.state_checked},{}};
        systemMedia.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{0xff77deff,0xffb1c8dd}));
        systemMedia.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{0xff18679e,0xff304356}));
        systemMedia.setText("Modo Android");
        systemMedia.setTextColor(WHITE);
        systemMedia.setTextSize(13);
        systemMedia.setChecked(lastOpenedPlayer==null || getPreferences(MODE_PRIVATE).getBoolean("systemMedia",false));
        systemMedia.setOnCheckedChangeListener((v,on)->{
            transport.close();
            getPreferences(MODE_PRIVATE).edit().putBoolean("systemMedia",on).apply();
            mediaStatus.setText(on?"O Android escolhe o player.":lastOpenedPlayer==null?"Escolha um aplicativo acima.":"Controle direto • "+lastOpenedPlayer.label);
            refreshPlayerShortcuts();
        });
        panel.addView(systemMedia,-1,-2);
        mediaStatus.setText(systemMedia.isChecked()?"O Android escolhe o app de mídia.":lastOpenedPlayer==null?"Escolha um app acima.":"Toque em Tocar para retomar a fila.");
        refreshPlayerShortcuts();

    }
    private void addVolumeControls(LinearLayout parent){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(8),dp(8),dp(8),dp(8));box.setBackground(GuardianStyle.glass(this,false));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);parent.addView(box,p);
        text(box,"Volume normal",17,true).setTextColor(0xffe5f4ff);
        volumeLabel=text(box,"Consultando volume…",13,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);box.addView(row,new LinearLayout.LayoutParams(-1,-2));
        volumeDown=volumeButton(row,"−","Diminuir volume de mídia",()->stepVolume(-1));
        volumeSlider=new ExtraGainSeekBar(this);volumeSlider.setContentDescription("Volume de mídia do telefone");volumeSlider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff159fff));
        volumeSlider.setThumbTintList(android.content.res.ColorStateList.valueOf(0xff78eaff));
        row.addView(volumeSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        volumeUp=volumeButton(row,"+","Aumentar volume de mídia",()->stepVolume(1));
        normalPercent=volumePercent(row);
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
        text(box,"Controla o volume de mídia do Android. A central do carro pode ter volume independente.",12,false);
        addExtraGain(box);
        refreshVolume();
    }
    private void addExtraGain(LinearLayout box){
        LinearLayout section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(8),dp(8),dp(8),dp(8));section.setBackground(GuardianStyle.glass(this,false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);box.addView(section,lp);
        text(section,"Volume extra",16,true).setTextColor(0xffffd18a);
        extraStatus=text(section,"Desligado · ganho extra 0%",12,false);
        extraStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        extraEligibility=text(section,"Verificando condição para ganho extra…",12,false);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        section.addView(row,new LinearLayout.LayoutParams(-1,-2));
        extraDown=volumeButton(row,"−","Diminuir ganho extra",()->stepExtraGain(-1));
        extraSlider=new ExtraGainSeekBar(this);extraSlider.setMax(AutoCarExtraGainPolicy.MAX_STEP);
        extraSlider.setContentDescription("Ganho adicional de áudio, de zero a cem por cento do limite experimental de até três decibéis");
        extraSlider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff159fff));
        extraSlider.setThumbTintList(android.content.res.ColorStateList.valueOf(0xff78eaff));
        row.addView(extraSlider,new LinearLayout.LayoutParams(0,dp(48),1));
        extraUp=volumeButton(row,"+","Aumentar ganho extra",()->stepExtraGain(1));
        extraPercent=volumePercent(row);
        refreshExtraGainControls();
        extraToggle=new Button(this);extraToggle.setAllCaps(false);extraToggle.setText("Ativar ganho extra");
        extraToggle.setTextColor(0xffffd18a);extraToggle.setBackground(GuardianStyle.glass(this,false));
        extraToggle.setMinHeight(dp(48));section.addView(extraToggle,-1,-2);
        extraToggle.setOnClickListener(v->{
            if(extraGain.active()){stopExtraGain("Desligado · ganho removido");return;}
            try{
                if(!AutoCarExtraGainTrial.allowed(getSystemService(AudioManager.class))){
                    refreshExtraEligibility();return;
                }
            }catch(RuntimeException e){extraStatus.setText("Não foi possível verificar o volume da rota.");return;}
            CheckBox accept=new CheckBox(this);accept.setText("Entendo os riscos e desejo testar o ganho extra.");
            accept.setPadding(dp(20),dp(8),dp(20),dp(8));
            android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
                .setTitle("Ganho adicional experimental")
                .setMessage("Volume elevado pode prejudicar a audição, distorcer o som e afetar alto-falantes. Teste com o carro parado, em volume baixo e sem fones; reduza se houver distorção. O ganho começa em 0%, com teto experimental de +3 dB. Quando o Shizuku está autorizado, o Guardian consulta apenas as sessões de mídia dos players conhecidos para ligar o amplificador. Sem sessão identificada, tenta o mecanismo global experimental. A rota pode ignorar o efeito; o som real não é medido. Não altera as proteções do Android.")
                .setView(accept).setNegativeButton("Cancelar",null).setPositiveButton("Ativar",(d,w)->startExtraGain()).create();
            dialog.setOnShowListener(d->{Button positive=dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
                positive.setEnabled(false);accept.setOnCheckedChangeListener((b,checked)->positive.setEnabled(checked));});
            dialog.show();
        });
        extraSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){draggingExtra=true;}
            public void onStopTrackingTouch(SeekBar b){draggingExtra=false;setExtraGainProgress(b.getProgress(),false);}
            public void onProgressChanged(SeekBar b,int progress,boolean fromUser){
                if(!fromUser||!extraGain.active())return;
                extraPercent.setText(Math.round(100f*progress/AutoCarExtraGainPolicy.MAX_STEP)+"%");
                if(draggingExtra)extraStatus.setText("Ganho escolhido: "+progress+"% · solte para aplicar");
                else setExtraGainProgress(progress,false);
            }
        });
        text(section,"Ganho independente de 0 a 100%. 100% representa até +3 dB de ganho alvo, não o dobro do volume percebido. Evite volume alto. Não altera o limite do Android. Encerra ao sair desta tela.",12,false);
        refreshExtraEligibility();
    }
    private void refreshExtraEligibility(){
        if(extraEligibility==null||extraToggle==null)return;
        boolean eligible=false,highVolume=false;
        String title="Rota de áudio indisponível.";
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(audio!=null){
                int min=audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),current=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                if(CarMicService.running)title="Encerre o teste de microfone antes de ativar.";
                else if(audio.isVolumeFixed())title="O Android fixou o volume nesta rota.";
                else if(audio.getMode()!=AudioManager.MODE_NORMAL)title="Aguarde o fim do modo de comunicação.";
                else if(AutoCarVolumePolicy.valid(min,max,current)){
                    int pct=AutoCarVolumePolicy.percent(current-min,max-min);
                    eligible=AutoCarExtraGainPolicy.allowed(min,max,current,false);
                    highVolume=pct>60;
                    title="Volume normal "+pct+"% · ganho independente"+(highVolume?" · atenção ao volume alto.":".");
                }
            }
        }catch(RuntimeException ignored){}
        extraEligibility.setText(title);
        extraEligibility.setTextColor(eligible&&!highVolume?GREEN:0xffffd18a);
        extraToggle.setEnabled(!gainPending&&(eligible||extraGain.active()));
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
        if(!extraGain.active())return;
        try{
            int step=AutoCarEqPolicy.clamp(requested,0,AutoCarExtraGainPolicy.MAX_STEP);
            int actual=extraGain.adjust(getSystemService(AudioManager.class),step);
            boolean motion=android.animation.ValueAnimator.areAnimatorsEnabled();
            extraSlider.setProgress(step,animate&&motion);
            int pct=Math.round(100f*step/AutoCarExtraGainPolicy.MAX_STEP);
            extraStatus.setText(String.format(java.util.Locale.getDefault(),"%s · %d%% · alvo +%.2f dB · saída não medida",extraGain.modeLabel(),pct,actual/100f));
            refreshExtraGainControls();
            extraSlider.confirmAdjustment();
        }catch(RuntimeException e){stopExtraGain("Ganho encerrado: mecanismo ou rota indisponível.");}
    }
    private int[] gainPlayerUids(){
        java.util.LinkedHashSet<Integer> result=new java.util.LinkedHashSet<>();
        for(AutoCarPlayer player:AutoCarPlayer.values()){
            if(lastOpenedPlayer!=null&&lastOpenedPlayer!=player)continue;
            try{result.add(getPackageManager().getApplicationInfo(player.pkg,0).uid);}
            catch(PackageManager.NameNotFoundException ignored){}
        }
        int[] uids=new int[result.size()];int index=0;
        for(int uid:result)uids[index++]=uid;
        return uids;
    }
    private void startExtraGain(){
        if(gainPending||extraGain.active()||CarMicService.running)return;
        int[] uids=gainPlayerUids();
        if(uids.length>0&&ShizukuUsage.state(this)==ShizukuUsage.State.AUTHORIZED){
            gainPending=true;
            extraStatus.setText("Localizando a sessão de música pelo Shizuku…");
            refreshExtraEligibility();
            gainBridge=new CarAudioDiagnosticBridge(this);
            gainBridge.readSessions(uids,value->{
                if(!gainPending)return;
                gainPending=false;
                CarAudioDiagnosticBridge used=gainBridge;gainBridge=null;
                if(used!=null)used.close();
                startExtraGainEngine(AutoCarMediaSessionSelector.decode(value));
            });
        }else startExtraGainEngine(new int[0]);
    }
    private void startExtraGainEngine(int[] sessions){
        try{
            if(CarMicService.running||isFinishing()||isDestroyed())throw new IllegalStateException();
            extraGain.start(getSystemService(AudioManager.class),sessions);
            extraSlider.setProgress(0);refreshExtraGainControls();
            extraToggle.setText("Desligar ganho extra");
            extraStatus.setText(extraGain.modeLabel()+" · ganho 0% · saída não medida");
            extraSlider.confirmAdjustment();
        }catch(RuntimeException e){stopExtraGain("Amplificador indisponível nesta sessão/rota. Inicie a música e confira o Shizuku.");}
    }
    private void checkExtraGain(){
        if(!extraGain.active())return;
        try{if(!CarMicService.running&&extraGain.valid(getSystemService(AudioManager.class)))return;}
        catch(RuntimeException ignored){}
        stopExtraGain("Ganho extra encerrado: volume, rota ou controle do efeito mudou.");
    }
    private void stopExtraGain(String message){
        gainPending=false;
        if(gainBridge!=null){gainBridge.close();gainBridge=null;}
        extraGain.close();
        draggingExtra=false;
        if(extraSlider!=null){extraSlider.resetFeedback();extraSlider.setProgress(0);refreshExtraGainControls();}
        if(extraToggle!=null)extraToggle.setText("Ativar ganho extra");
        if(extraStatus!=null)extraStatus.setText(message+" · ganho extra 0%");
    }
    private Button volumeButton(LinearLayout parent,String symbol,String description,Runnable action){
        Button button=new Button(this);button.setText(symbol);button.setTextSize(21);button.setTextColor(WHITE);
        button.setAllCaps(false);button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(0,0,0,0);button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff075aa9));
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

        boolean compact=getResources().getConfiguration().screenWidthDp<340||getResources().getConfiguration().fontScale>1.2f;
        LinearLayout row=new LinearLayout(this);row.setOrientation(compact?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setBaselineAligned(false);
        panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        for(AutoCarPlayer player:AutoCarPlayer.values()){
            Button tile=new Button(this);tile.setAllCaps(false);tile.setTextSize(12);tile.setTextColor(WHITE);tile.setMinWidth(0);tile.setMinimumWidth(0);tile.setMinHeight(dp(compact?60:104));tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(4),dp(8),dp(4),dp(8));tile.setCompoundDrawablePadding(dp(7));
            LinearLayout.LayoutParams p=compact?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);
            p.setMargins(dp(2),dp(3),dp(2),dp(3));row.addView(tile,p);
            tile.setOnClickListener(v->openPlayer(player));playerButtons.put(player,tile);
        }
        playerStatus=text(panel,"",12,false);playerStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        playerStatus.setTextColor(0xff96dfff);playerStatus.setGravity(Gravity.CENTER);playerStatus.setPadding(0,dp(12),0,dp(7));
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
            if(icon!=null)icon.setBounds(0,0,dp(38),dp(38));
            boolean stacked=((LinearLayout)tile.getParent()).getOrientation()==LinearLayout.VERTICAL;
            tile.setCompoundDrawablesRelative(stacked?icon:null,stacked?null:icon,null,null);
            boolean selected=available&&lastOpenedPlayer==player&&systemMedia!=null&&!systemMedia.isChecked();
            musicKey(tile,false,selected);
            tile.setText(player.label+(available?"":"\nIndisponível"));
            tile.setEnabled(available);tile.setAlpha(available?1f:.55f);
            tile.setContentDescription(player.label+(available?", abrir aplicativo instalado":", indisponível neste perfil"));
        }
        playerStatus.setText(systemMedia!=null&&systemMedia.isChecked()?"Áudio do sistema":
            lastOpenedPlayer==null?"Escolha um aplicativo":"Controle direto • "+lastOpenedPlayer.label);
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
            mediaStatus.setText("Escolha a playlist e volte para tocar.");
            refreshPlayerShortcuts();
        }
        catch(RuntimeException e){refreshPlayerShortcuts();playerStatus.setText("Não foi possível abrir "+player.label+".");}
    }
    private void mediaButton(LinearLayout row,String label,AutoCarMediaKeys.Command command,GuardianGlyph.Kind kind){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(WHITE);b.setTextSize(12);
        b.setGravity(Gravity.CENTER);b.setMinHeight(dp(76));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),dp(8),dp(3),dp(6));
        boolean play=command==AutoCarMediaKeys.Command.PLAY;
        musicKey(b,play,false);
        GuardianGlyph icon=new GuardianGlyph(kind,play?0xff042039:0xffa2deff);
        icon.setBounds(0,0,dp(28),dp(28));
        b.setCompoundDrawablesRelative(null,icon,null,null);b.setCompoundDrawablePadding(dp(4));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),dp(4),dp(2),dp(4));row.addView(b,p);
        b.setContentDescription(label+" música");b.setOnClickListener(v->sendMedia(command,label));
    }
    private void sendMedia(AutoCarMediaKeys.Command command,String label){
        if(!systemMedia.isChecked()){
            if(lastOpenedPlayer==null){mediaStatus.setText("Escolha um aplicativo acima.");return;}
            transport.send(lastOpenedPlayer,command,label,mediaStatus::setText);
            return;
        }
        AudioManager audio=getSystemService(AudioManager.class);
        if(audio==null){mediaStatus.setText("Controles de mídia indisponíveis neste aparelho.");return;}
        try{
            AutoCarMediaKeys.send(command,(action,key)->audio.dispatchMediaKeyEvent(new KeyEvent(action,key)));
            mediaStatus.setText(label+": comando enviado ao Android. O player decide como responder.");
        }catch(RuntimeException error){mediaStatus.setText("O Android não aceitou o comando de mídia.");}
    }
    private void showState(String message){
        last=CarMicService.state; boolean on=CarMicService.running;
        detail.setText(message!=null?message:last);
        timer.setProgress(on?CarMicService.secondsLeft:0);
        if(displayed!=null&&displayed==on)return;
        displayed=on;
        if(on)focus.setChecked(CarMicService.usingFocus);
        focus.setEnabled(!on);
        recorder.setEnabled(!on);recorder.setAlpha(on?.45f:1f);
        recorder.setText(on?"Desligue o teste para abrir o Gravador":"Abrir Gravador do POCO  ›");

        card.setBackground(GuardianStyle.glass(this,on));
        status.setTextColor(on?GREEN:WHITE);
        status.setText(on?"Teste em andamento":"Microfone desligado");
        toggle.setText(on?"Desligar teste":"Ligar teste de som");
        GuardianStyle.primary(toggle,on);
    }
    @Override protected void onResume(){super.onResume();refreshPlayerShortcuts();refreshVolume();refresh.run();}
    @Override protected void onSaveInstanceState(Bundle out){if(lastOpenedPlayer!=null)out.putString("lastOpenedPlayer",lastOpenedPlayer.pkg);super.onSaveInstanceState(out);}
    @Override protected void onPause(){transport.close();if(volumeSlider!=null)volumeSlider.resetFeedback();if(extraGain.active()||gainPending)stopExtraGain("Ganho extra encerrado ao sair da tela.");ui.removeCallbacks(refresh);super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81)showState(allowed()?"Toque em Ligar teste de som para iniciar.":"Autorize microfone e notificações para testar.");
    }
    private boolean allowed(){
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;
    }
    private void startTest(){
        if(extraGain.active()||gainPending)stopExtraGain("Ganho extra encerrado antes do teste de microfone.");
        if(!allowed()){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS},81);return;
        }
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled()){
            showState("Ative as notificações para poder interromper o teste.");return;
        }
        try{startForegroundService(new Intent(this,CarMicService.class).putExtra("focus",focus.isChecked()));}
        catch(RuntimeException e){showState("O sistema impediu o início do teste.");}
    }
}
