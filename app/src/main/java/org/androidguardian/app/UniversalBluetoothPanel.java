package org.androidguardian.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.util.Locale;
import static org.androidguardian.app.EmeraldSurface.Style.*;

/** Optional control surface. Shares AutoCAR's checked Android volume and gain lifecycle. */
final class UniversalBluetoothPanel extends ScrollView {
    private static final int WHITE=0xfff7fffc,MINT=0xff71ffbc;
    private final CarMicActivity owner;
    private final LinearLayout body;
    private final BluetoothOutputs outputs;
    private final PlaybackModes modes;
    private final Button[] profiles=new Button[4];
    private final AudioManager audio;
    private TextView device,connection,route,feedback,normalValue,extraValue;
    private Button mute,activate;
    private Switch reconnect;
    private Button louder,quieter;
    private VerticalVolumeBar volume,extra;
    private long nextPoll;
    private int lastProfile=-1;
    private String previousReason="";
    private final boolean narrow;

    UniversalBluetoothPanel(CarMicActivity context){
        super(context);
        owner=context;
        outputs=new BluetoothOutputs(owner,this);
        modes=new PlaybackModes(owner,this);
        audio=context.getSystemService(AudioManager.class);
        narrow=getResources().getConfiguration().screenWidthDp<350
            ||getResources().getConfiguration().fontScale>1.18f;
        setFillViewport(true);
        setBackground(new EmeraldSurface(owner,BACK));
        setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        body=new LinearLayout(owner);
        body.setOrientation(LinearLayout.VERTICAL);body.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad=Math.max(dp(6),(getResources().getDisplayMetrics().widthPixels-dp(540))/2);
        body.setPadding(pad,0,pad,dp(12));
        addView(body,-1,-2);
        header();deviceCard();playback();volumeCard();categories();
        feedback=label(body,"",13,false);
        feedback.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setMinLines(2);feedback.setTextColor(MINT);feedback.setPadding(0,dp(5),0,0);
        activate=key(body,"Ativar Extra",owner::toggleUniversalGain);
        Button find=key(body,"Buscar e parear dispositivos",this::discovery);
        find.setContentDescription("Buscar e parear dispositivos Bluetooth");
        key(body,"Voltar ao AutoCAR",owner::showDashboard);
        label(body,"ESMERALDA NX 2027   •   VOLUME OPCIONAL",11,true).setTextColor(MINT);
    }
    private int dp(int value){return NxGlass.dp(owner,value);}
    private LinearLayout.LayoutParams weight(float amount,int height){
        return new LinearLayout.LayoutParams(0,height,amount);
    }
    private LinearLayout box(LinearLayout parent,boolean vertical){
        LinearLayout l=new LinearLayout(owner);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER);
        if(parent!=null)parent.addView(l,-1,-2);
        return l;
    }
    private LinearLayout card(boolean vertical){
        LinearLayout l=box(body,vertical);
        l.setBackground(new EmeraldSurface(owner,CARD));
        l.setPadding(dp(7),dp(5),dp(7),dp(6));
        ((LinearLayout.LayoutParams)l.getLayoutParams()).topMargin=dp(3);
        return l;
    }
    private TextView label(LinearLayout parent,String text,int size,boolean bold){
        TextView v=new TextView(owner);v.setText(text);v.setTextSize(size);
        v.setTextColor(WHITE);v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        if(parent!=null)parent.addView(v,-1,-2);
        return v;
    }
    private Drawable glass(EmeraldSurface.Style style){
        return new RippleDrawable(ColorStateList.valueOf(0x665bffac),new EmeraldSurface(owner,style),null);
    }
    private Button key(LinearLayout parent,String text,Runnable action){
        Button b=new Button(owner,null,android.R.attr.borderlessButtonStyle);
        b.setText(text);b.setTextSize(15);b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(WHITE);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setGravity(Gravity.CENTER);
        b.setPadding(dp(5),dp(3),dp(5),dp(3));
        b.setBackgroundTintList(null);b.setBackground(glass(KEY));
        b.setOnClickListener(v->action.run());
        if(parent!=null)parent.addView(b,-1,-2);
        return b;
    }
    private ImageButton icon(Drawable art,String label,Runnable action){
        ImageButton b=new ImageButton(owner,null,android.R.attr.borderlessButtonStyle);
        b.setBackground(null);b.setImageDrawable(art);b.setContentDescription(label);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);b.setPadding(dp(9),dp(9),dp(9),dp(9));
        b.setOnClickListener(v->action.run());
        return b;
    }
    private void header(){
        LinearLayout top=box(body,false);top.setBackground(new EmeraldSurface(owner,HEADER));
        top.setPadding(dp(1),0,dp(1),dp(5));
        TextView brand=label(null,"Android\nGuardian",narrow?11:12,true);
        Drawable logo=new GuardianGlyph(GuardianGlyph.Kind.NX_SHIELD,MINT);
        logo.setBounds(0,0,dp(narrow?21:27),dp(narrow?21:27));
        brand.setCompoundDrawables(logo,null,null,null);brand.setCompoundDrawablePadding(dp(2));
        brand.setContentDescription("Voltar ao Android Guardian");
        brand.setOnClickListener(v->owner.finish());top.addView(brand,-2,dp(49));
        TextView car=label(null,"AutoCAR 3D",narrow?10:12,true);
        Drawable carArt=owner.getDrawable(R.drawable.guardian_car);
        if(carArt!=null)carArt.setBounds(0,0,dp(59),dp(27));
        car.setCompoundDrawables(null,carArt,null,null);car.setTextColor(MINT);
        car.setOnClickListener(v->owner.showDashboard());top.addView(car,weight(1,dp(52)));
        int size=dp(narrow?40:46);
        top.addView(icon(new GuardianGlyph(GuardianGlyph.Kind.NX_BELL,WHITE),"Notificações do Guardian",
            ()->{
                try{owner.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE,owner.getPackageName()));}
                catch(RuntimeException unavailable){message("Ajustes de notificações indisponíveis.");}
            }),size,dp(48));
        top.addView(icon(new GuardianGlyph(GuardianGlyph.Kind.NX_PROFILE,WHITE),"Minha conta Guardian",
            ()->owner.startActivity(new Intent(owner,GuardianProfileActivity.class))),size,dp(48));
        top.addView(icon(new GuardianGlyph(GuardianGlyph.Kind.NX_GEAR,WHITE),"Configurações Bluetooth",
            this::discovery),size,dp(48));
        LinearLayout hero=box(body,false);
        hero.setPadding(dp(9),dp(6),dp(6),dp(5));
        ImageButton radio=icon(BluetoothCenterActivity.symbol(WHITE),"Abrir central Bluetooth",this::discovery);
        radio.setPadding(dp(14),dp(14),dp(14),dp(14));radio.setBackground(glass(ORB));
        hero.addView(radio,dp(69),dp(69));
        LinearLayout title=box(null,true);hero.addView(title,weight(1,-2));
        label(title,"Controle Bluetooth\nUniversal",narrow?19:21,true).setAccessibilityHeading(true);
        TextView sub=label(title,"Controle de áudio para multimídias, rádios, caixas Bluetooth e outros dispositivos",11,false);
        sub.setPadding(dp(2),dp(3),dp(2),dp(2));
    }
    private void deviceCard(){
        LinearLayout l=card(false);
        ImageButton art=icon(new EmeraldSurface(owner,COVER),"Escolher saída de mídia",this::discovery);
        art.setPadding(0,0,0,0);l.addView(art,dp(narrow?51:67),dp(67));
        LinearLayout name=box(null,true);name.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        name.setPadding(dp(7),0,dp(3),0);
        l.addView(name,weight(1,-2));
        device=label(name,"Multimídia Universal",narrow?13:14,true);
        device.setMaxLines(2);device.setEllipsize(TextUtils.TruncateAt.END);device.setGravity(Gravity.START);
        Drawable bluetooth=BluetoothCenterActivity.symbol(MINT);
        bluetooth.setBounds(0,0,dp(15),dp(15));device.setCompoundDrawables(bluetooth,null,null,null);
        device.setCompoundDrawablePadding(dp(3));
        connection=label(name,"Consultando saída…",12,true);connection.setTextColor(MINT);
        connection.setPadding(dp(4),dp(4),dp(4),dp(4));connection.setGravity(Gravity.START);
        route=label(name,"",11,false);route.setGravity(Gravity.START);route.setPadding(dp(4),0,0,0);
        name.setOnClickListener(v->discovery());
        View separator=new View(owner);separator.setBackgroundColor(0x557eefbd);l.addView(separator,dp(1),dp(55));
        LinearLayout side=box(null,true);l.addView(side,dp(narrow?78:86),-2);
        TextView title=label(side,"Reconexão\nautomática",11,true);
        Drawable retry=new GuardianGlyph(GuardianGlyph.Kind.REFRESH,WHITE);
        retry.setBounds(0,0,dp(24),dp(24));title.setCompoundDrawables(null,retry,null,null);
        title.setOnClickListener(v->outputs.automatic());
        reconnect=new Switch(owner);
        reconnect.setSaveEnabled(false);reconnect.setContentDescription("Reconexão automática");
        reconnect.setThumbTintList(ColorStateList.valueOf(WHITE));
        reconnect.setOnClickListener(v->{
            // Display only the saved preference after checking the selected route.
            reconnect.setChecked(!reconnect.isChecked());outputs.automatic();
        });
        side.addView(reconnect,-2,dp(31));
    }
    private void playback(){
        LinearLayout panel=card(true);
        LinearLayout title=box(panel,false);
        for(int i=0;i<2;i++){
            TextView wave=label(null,"╶╴ı┃ı╶╴",13,true);wave.setTextColor(0xff4fff7e);
            title.addView(wave,weight(1,-2));
            if(narrow)wave.setText("");
            if(i==0)title.addView(label(null,"Controle de Reprodução",narrow?14:16,true),-2,-2);
        }
        LinearLayout row=box(panel,false);
        playKey(row,new EmeraldSurface(owner,SHUFFLE),"Aleatório",()->modes.choose(true),false);
        transport(row,GuardianGlyph.Kind.MEDIA_PREVIOUS,"Anterior",AutoCarMediaKeys.Command.PREVIOUS);
        transport(row,GuardianGlyph.Kind.MEDIA_PLAY,"Reproduzir",AutoCarMediaKeys.Command.PLAY);
        transport(row,GuardianGlyph.Kind.MEDIA_PAUSE,"Pausar",AutoCarMediaKeys.Command.PAUSE);
        transport(row,GuardianGlyph.Kind.MEDIA_NEXT,"Próxima",AutoCarMediaKeys.Command.NEXT);
        playKey(row,new EmeraldSurface(owner,REPEAT),"Repetir",()->modes.choose(false),false);
    }
    private void transport(LinearLayout row,GuardianGlyph.Kind glyph,String label,AutoCarMediaKeys.Command action){
        playKey(row,new GuardianGlyph(glyph,WHITE),label,()->owner.universalTransport(action,label),
            action==AutoCarMediaKeys.Command.PLAY);
    }
    private void playKey(LinearLayout parent,Drawable glyph,String label,Runnable action,boolean play){
        ImageButton b=icon(glyph,label,action);
        b.setBackground(glass(play?PLAY:TRANSPORT));int pad=dp(play?12:13);
        b.setPadding(pad,pad,pad,pad);parent.addView(b,weight(play?1.23f:1,dp(play?62:49)));
    }
    private TextView addFader(LinearLayout parent,VerticalVolumeBar slider,String label,EmeraldSurface.Style symbol){
        LinearLayout col=box(null,true);parent.addView(col,weight(1,-2));
        col.addView(slider,-1,dp(103));
        TextView title=label(col,label,12,true);
        Drawable art=new EmeraldSurface(owner,symbol);
        art.setBounds(0,0,dp(19),dp(19));title.setCompoundDrawables(null,art,null,null);
        TextView value=label(col,"—",12,false);value.setTextColor(MINT);
        return value;
    }
    private void volumeCard(){
        LinearLayout p=card(true);
        label(p,"Controle de Volume",17,true).setAccessibilityHeading(true);
        LinearLayout row=box(p,false);
        volume=new VerticalVolumeBar(owner,"Volume vertical de mídia",false,
            v->owner.setUniversalVolume(v));
        extra=new VerticalVolumeBar(owner,"Extra vertical de áudio",true,
            v->owner.setUniversalExtra(v));
        normalValue=addFader(row,volume,"Volume",SOUND);
        extraValue=addFader(row,extra,"Extra",EXTRA);
        LinearLayout actions=box(null,true);row.addView(actions,weight(1.95f,-2));
        louder=key(actions,"＋  Aumentar",()->step(1));louder.setContentDescription("Aumentar volume");
        quieter=key(actions,"−  Diminuir",()->step(-1));quieter.setContentDescription("Diminuir volume");
        mute=key(actions,"Mudo",this::mute);
        Drawable silent=new EmeraldSurface(owner,MUTE);silent.setBounds(0,0,dp(24),dp(24));
        mute.setCompoundDrawables(silent,null,null,null);mute.setPadding(dp(24),0,dp(24),0);
    }
    private void categories(){
        LinearLayout row=card(false);
        EmeraldSurface.Style[] art={CAR,RADIO,SPEAKER,BOX};
        for(int i=0;i<4;i++){
            int position=i;
            Button b=key(null,BluetoothOutputs.LABELS[i].replace(" ","\n"),()->outputs.choose(position));
            b.setContentDescription(BluetoothOutputs.LABELS[i]);
            b.setTextSize(narrow?10:11);
            b.setPadding(dp(1),dp(5),dp(1),dp(5));b.setMinLines(2);
            b.setMinHeight(dp(69));b.setCompoundDrawablePadding(dp(3));
            Drawable glyph=new EmeraldSurface(owner,art[i],0xff63fff4);
            glyph.setBounds(0,0,dp(28),dp(28));b.setCompoundDrawables(null,glyph,null,null);
            profiles[i]=b;row.addView(b,weight(1,-2));
        }
    }
    void output(int selected,String name,String status,String description,boolean automatic){
        set(device,name);set(connection,status);set(route,description);
        boolean connected=status.equals("Conectado");
        if(connection.isActivated()!=connected){
            connection.setActivated(connected);
            connection.setBackground(connected?new EmeraldSurface(owner,ACTIVE):null);
            connection.setGravity(connected?Gravity.CENTER:Gravity.START);
            connection.setTextColor(connected?WHITE:MINT);
        }
        if(lastProfile!=selected){
            for(int i=0;i<4;i++){
                profiles[i].setSelected(i==selected);
                profiles[i].setBackground(glass(i==selected?ACTIVE:KEY));
            }
            lastProfile=selected;
        }
        reconnect.setChecked(automatic);
        reconnect.setTrackTintList(ColorStateList.valueOf(automatic?0xff00e944:0xff466459));
    }
    void discovery(){owner.startActivity(new Intent(owner,BluetoothCenterActivity.class));}
    private void set(TextView view,String value){if(!value.contentEquals(view.getText()))view.setText(value);}
    void message(String text){set(feedback,text);}
    private void step(int direction){
        try{
            int stream=AudioManager.STREAM_MUSIC;
            int current=audio.getStreamVolume(stream)-audio.getStreamMinVolume(stream);
            owner.setUniversalVolume(current+direction);readVolume();
        }catch(RuntimeException refused){message("Volume indisponível.");}
    }
    private void mute(){
        try{
            int stream=AudioManager.STREAM_MUSIC;
            boolean muted=audio.isStreamMute(stream);
            if(!muted)owner.beforeOutputChange();
            audio.adjustStreamVolume(stream,muted?AudioManager.ADJUST_UNMUTE:AudioManager.ADJUST_MUTE,0);
            readVolume();postDelayed(this::readVolume,350);
        }catch(RuntimeException refused){message("O Android recusou o comando de mudo.");}
    }
    void readVolume(){
        try{
            int stream=AudioManager.STREAM_MUSIC;
            int value=audio.getStreamVolume(stream),min=audio.getStreamMinVolume(stream),max=audio.getStreamMaxVolume(stream);
            if(!AutoCarVolumePolicy.valid(min,max,value))throw new IllegalStateException();
            boolean allowed=!audio.isVolumeFixed();
            boolean silent=audio.isStreamMute(stream);
            volume.sync(max-min,value-min,allowed);
            set(normalValue,AutoCarVolumePolicy.percent(value-min,max-min)+"%");
            louder.setEnabled(allowed&&value<max);quieter.setEnabled(allowed&&value>min);
            mute.setEnabled(allowed);set(mute,silent?"Ativar som":"Mudo");
        }catch(RuntimeException unavailable){
            volume.sync(1,0,false);set(normalValue,"—");mute.setEnabled(false);
            louder.setEnabled(false);quieter.setEnabled(false);
        }
    }
    void gain(int requested,int confirmed,boolean active,boolean pending,boolean available,String reason){
        extra.sync(100,requested,available);
        set(extraValue,requested+"%");
        set(activate,pending?"Cancelar ativação do Extra":active?"Desativar Extra":"Ativar Extra");
        activate.setEnabled(available);
        String status=active?String.format(Locale.getDefault(),"Extra  %d%%   •   Ganho confirmado  +%.2f dB",requested,confirmed/100f)
            :pending?"Extra "+requested+"%  •  Aguardando música, sem ganho":reason.startsWith("Desligado · toque")?"Arraste Extra para escolher o ganho adicional.":reason;
        if(!previousReason.equals(status)){previousReason=status;message(status);}
    }
    void resumePanel(){previousReason="";nextPoll=0;readVolume();outputs.start();}
    void pausePanel(){outputs.stop();}
    void poll(){
        long now=android.os.SystemClock.elapsedRealtime();
        if(now>=nextPoll){readVolume();outputs.refresh();nextPoll=now+1000;}
    }
}
