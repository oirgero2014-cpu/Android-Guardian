package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.Equalizer;
import android.media.audiofx.BassBoost;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.util.Locale;

/**
 * Explicit, foreground-only trial of the legacy output-mix effect engine.
 * No microphone, playback capture, audio focus or hidden media routing changes.
 */
@SuppressWarnings("deprecation")
public class AutoCarEqualizerActivity extends Activity {
    private static final int GREEN=0xff62f3a3, WHITE=0xfff7fffa, LIGHT=0xffb8ccc2;
    private final Handler handler=new Handler(Looper.getMainLooper());
    AutoCarCabin cabin;
    private Equalizer eq;
    private Equalizer.Settings originalEq;
    private BassBoost bass;
    private short originalBass;
    private boolean eqChanged,bassChanged,updating;
    private int min,max,bandCount;
    private final int[] curve=AutoCarEqPolicy.profileCurve(0);
    private SeekBar[] bands;
    private TextView[] values;
    private Switch eqSwitch;
    private boolean changingSwitch;
    private int selectedProfile=0;
    private TextView status,bassStatus,bandInfo;
    private Button profile,bassToggle;
    private LinearLayout bandRow,controls;
    private SeekBar bassSlider;
    private final Runnable watch=new Runnable(){
        @Override public void run(){
            if(eq==null)return;
            try{
                AudioManager audio=getSystemService(AudioManager.class);
                if(audio==null||audio.getMode()!=AudioManager.MODE_NORMAL||!eq.hasControl()||!eq.getEnabled()){
                    stopTest("Teste encerrado: rota de comunicação ou controle do efeito mudou.");return;
                }
                if(bass!=null&&(!bass.hasControl()||!bass.getEnabled())){
                    stopBass();
                    bassStatus.setText("Controle de graves perdido. Ajuste interrompido.");
                }
                // The editor displays requested curve points, not a claim about sound at the car.
            }catch(RuntimeException e){stopTest("O mecanismo de áudio deixou de responder.");return;}
            handler.postDelayed(this,1000);
        }
    };
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout p,String s,int size,boolean title){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(title?WHITE:LIGHT);
        if(title)v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setPadding(0,dp(4),0,dp(4));p.addView(v,-1,-2);return v;
    }
    private LinearLayout panel(LinearLayout p){
        LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(14),dp(12),dp(14),dp(12));v.setBackground(GuardianStyle.glass(this,false));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);p.addView(v,lp);return v;
    }
    private Button button(LinearLayout p,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setTextColor(GREEN);b.setAllCaps(false);b.setMinHeight(dp(48));
        b.setBackground(GuardianStyle.glass(this,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(8);p.addView(b,lp);b.setOnClickListener(v->action.run());return b;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);setVolumeControlStream(AudioManager.STREAM_MUSIC);
        buildScreen(saved);
    }
    protected void buildScreen(Bundle saved){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackground(GuardianStyle.backdrop());
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(16),dp(18),dp(24));scroll.addView(body);
        button(body,"‹  Voltar ao AutoCar",this::finish);
        addEqualizer(body,saved);
        addSoundOptions(body);
        setContentView(scroll);
    }
    protected final void addEqualizer(LinearLayout body,Bundle saved){
        if(saved!=null){
            int[] previous=saved.getIntArray("curve");
            if(previous!=null&&previous.length==curve.length)
                for(int i=0;i<curve.length;i++)curve[i]=AutoCarEqPolicy.clamp(previous[i],-600,300);
            selectedProfile=saved.getInt("profile",0);
            if(selectedProfile<0||selectedProfile>=AutoCarEqPolicy.PROFILES.length)selectedProfile=-1;
        }
        LinearLayout tuning=panel(body);
        tuning.setPadding(dp(8),dp(10),dp(8),dp(8));
        android.graphics.drawable.GradientDrawable surface=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff111e2c,0xff060c13,0xff0c1620});
        surface.setCornerRadius(dp(21));surface.setStroke(dp(1),0xff22384a);
        tuning.setBackground(surface);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);tuning.addView(header,-1,-2);
        TextView heading=new TextView(this);heading.setText("GUARDIANEQ");heading.setLetterSpacing(.18f);heading.setTextColor(WHITE);
        heading.setTextSize(20);heading.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        eqSwitch=new Switch(this);eqSwitch.setContentDescription("Ativar equalização experimental");
        eqSwitch.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xff55caff,0xff9daaa5}));header.addView(eqSwitch,-2,dp(48));
        graph=new CurveBars();tuning.addView(graph,-1,dp(72));
        eqSwitch.setOnCheckedChangeListener((b,checked)->{
            if(changingSwitch)return;
            syncSwitch();
            if(!checked){stopTest("DESLIGADO · efeitos liberados");return;}
            new AlertDialog.Builder(this).setTitle("Ativar efeito experimental?")
                .setMessage("Teste com o carro estacionado e volume baixo. O efeito global pode atingir outros sons; não há garantia de que Spotify, YouTube ou Android Auto passem por ele. Ao sair da tela, o teste termina.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Testar",(d,w)->startTest()).show();
        });
        controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);tuning.addView(controls,-1,-2);
        bandRow=new LinearLayout(this);bandRow.setOrientation(LinearLayout.VERTICAL);
        controls.addView(bandRow,-1,-2);
        buildBands();
        LinearLayout presets=new LinearLayout(this);controls.addView(presets,-1,-2);
        int[] order={0,4,1,2};
        String[] labels={"Normal","Rock","Graves","Vocal"};
        for(int i=0;i<order.length;i++){
            final int choice=order[i];
            Button b=new Button(this);
            b.setText(labels[i]);b.setTextSize(12);b.setAllCaps(false);b.setPadding(0,0,0,0);
            b.setOnClickListener(v->applyPreset(choice));
            presets.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
            quick[i]=b;
        }
        profile=button(controls,"Perfis",()->new AlertDialog.Builder(this).setTitle("Perfil musical")
            .setItems(AutoCarEqPolicy.PROFILES,(d,w)->applyPreset(w)).setNegativeButton("Cancelar",null).show());
        profile.setTextColor(0xff91d7ff);
        updateProfile();
        status=text(tuning,"Desligado • edição da curva",12,true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        bandInfo=text(tuning,"10 pontos de ajuste em dB • frequências em Hz",12,false);
    }
    protected final void addSoundOptions(LinearLayout body){
        cabin=new AutoCarCabin(this);
        body.addView(cabin,-1,-2);
        body.addView(new UniversalBluetoothPanel(this),-1,-2);
        LinearLayout bassPanel=panel(body);
        BassGlass.card(bassPanel,true);
        text(bassPanel,"Graves extras",19,true);
        bassStatus=text(bassPanel,"Ative o equalizador para testar o reforço de graves, se o Android permitir.",13,false);
        bassToggle=button(bassPanel,"Ativar reforço de graves",()->{
            if(bass!=null){stopBass();bassStatus.setText("Reforço de graves desligado.");}
            else startBass();
        });
        BassGlass.action(bassToggle,true);
        bassSlider=new BassGlass.Slider(this);
        bassSlider.setContentDescription("Intensidade do reforço de graves");bassPanel.addView(bassSlider,-1,dp(58));
        bassToggle.setEnabled(false);bassSlider.setEnabled(false);
        bassSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){b.setStateDescription(p+"%");if(fromUser)setBass(p);}
        });
        text(bassPanel,"Limite experimental de 25% para evitar exagero. Se o som distorcer, reduza o ganho e o volume.",12,false);
        LinearLayout more=panel(body);
        BassGlass.card(more,false);
        text(more,"Ajustes do aparelho",18,true);
        text(more,"O ganho adicional fica no AutoCar. Balanço estéreo, espacialização e reverberação dependem do player ou da central; não são simulados aqui.",13,false);
        Button effects=button(more,"Abrir efeitos sonoros do Android  ›",()->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));}
            catch(RuntimeException e){Toast.makeText(this,"Ajustes indisponíveis.",Toast.LENGTH_SHORT).show();}
        });
        BassGlass.action(effects,false);
    }
    private void startTest(){
        if(eq!=null||isFinishing())return;
        try{
            AudioManager audio=getSystemService(AudioManager.class);
            if(audio==null||audio.getMode()!=AudioManager.MODE_NORMAL)throw new IllegalStateException();
            // Session zero is device-dependent and deprecated; do not take over an existing effect.
            eq=new Equalizer(-1,0);
            if(!eq.hasControl()||eq.getEnabled())throw new IllegalStateException();
            originalEq=eq.getProperties();
            short[] range=eq.getBandLevelRange();
            bandCount=eq.getNumberOfBands();
            min=AutoCarEqPolicy.lower(range[0]);max=AutoCarEqPolicy.upper(range[1]);
            if(bandCount<1||bandCount>32||min>0||max<0||min>=max)throw new IllegalStateException();
            eqChanged=true;
            applyCurveToEngine();
            if(eq.setEnabled(true)!=AudioEffect.SUCCESS||!eq.getEnabled()||!eq.hasControl())throw new IllegalStateException();
            syncSwitch();
            status.setText("ATIVO NO MOTOR ANDROID · saída não verificada");
            status.setTextColor(GREEN);
            bandInfo.setText("10 pontos de ajuste → "+bandCount+" bandas reais do aparelho.");
            bassToggle.setEnabled(true);bassStatus.setText("Reforço adicional opcional, se suportado.");
            handler.post(watch);
        }catch(RuntimeException e){
            stopTest("INDISPONÍVEL  •  Efeito ocupado, incompatível ou não autorizado pelo Android.");
        }
    }
    private void syncSwitch(){
        changingSwitch=true;
        if(eqSwitch!=null)eqSwitch.setChecked(eq!=null);
        changingSwitch=false;
    }
    private void buildBands(){
        bandRow.removeAllViews();
        int count=AutoCarEqPolicy.anchorCount();
        bands=new SeekBar[count];values=new TextView[count];
        boolean large=getResources().getConfiguration().fontScale>1.25f ||
                getResources().getConfiguration().screenWidthDp<340;
        int perRow=large?5:count;
        for(int group=0;group<count;group+=perRow){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_HORIZONTAL);bandRow.addView(row,-1,-2);
            for(int i=group;i<Math.min(group+perRow,count);i++){
                final int point=i;
                int hz=AutoCarEqPolicy.anchorHz(i);
                String name=frequency(hz);
                LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER);
                row.addView(column,new LinearLayout.LayoutParams(0,-2,1));
                TextView gain=text(column,db(curve[i]),10,false);gain.setGravity(Gravity.CENTER);values[i]=gain;
                FrameLayout track=new FrameLayout(this){
                    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
                        int action=event.getActionMasked();
                        if(action==android.view.MotionEvent.ACTION_DOWN)
                            getParent().requestDisallowInterceptTouchEvent(true);
                        boolean handled=super.dispatchTouchEvent(event);
                        if(!handled || action==android.view.MotionEvent.ACTION_UP || action==android.view.MotionEvent.ACTION_CANCEL)
                            getParent().requestDisallowInterceptTouchEvent(false);
                        return handled;
                    }
                };
                column.addView(track,new LinearLayout.LayoutParams(-1,dp(178)));
                SeekBar slider=new SeekBar(this);slider.setMax(900);slider.setProgress(curve[i]+600);
                slider.setProgressTintList(ColorStateList.valueOf(0xff39baff));
                android.graphics.drawable.GradientDrawable metal=new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xff697682,0xffe1e7ef,0xff8998a6,0xffffffff,0xff96a3b0});
                metal.setCornerRadius(dp(5));metal.setStroke(dp(1),0xffa9dcff);
                metal.setSize(dp(21),dp(19));
                slider.setThumb(metal);slider.setThumbTintList(null);
                slider.setProgressBackgroundTintList(ColorStateList.valueOf(0xff243646));
                slider.setKeyProgressIncrement(50);slider.setRotation(-90f);slider.setContentDescription("Ganho desejado em "+hz+" hertz");
                track.addView(slider,new FrameLayout.LayoutParams(dp(178),dp(30),Gravity.CENTER));bands[i]=slider;
                text(column,name,10,true).setGravity(Gravity.CENTER);
                slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                    public void onStartTrackingTouch(SeekBar b){b.getParent().requestDisallowInterceptTouchEvent(true);}
                    public void onStopTrackingTouch(SeekBar b){b.getParent().requestDisallowInterceptTouchEvent(false);b.setProgress(curve[point]+600);}
                    public void onProgressChanged(SeekBar bar,int p,boolean fromUser){
                        if(!fromUser||updating)return;
                        // Snap to half-decibel steps, while allowing keyboard/accessibility editing.
                        int level=AutoCarEqPolicy.clamp(Math.round((p-600)/50f)*50,-600,300);
                        if(level==curve[point])return;
                        curve[point]=level;gain.setText(db(level));selectedProfile=-1;updateProfile();
                        if(eq!=null)try{applyCurveToEngine();}catch(RuntimeException e){stopTest("Ajuste recusado pelo Android. A curva foi mantida para edição.");}
                    }
                });
            }
        }
    }
    private String frequency(int hz){
        return hz>=1000?(hz/1000)+"k":String.valueOf(hz);
    }
    private String db(int value){return value%100==0?String.valueOf(value/100):String.format(Locale.getDefault(),"%.1f",value/100.0);}
    private void refreshBands(){
        if(bands==null)return;
        updating=true;
        try{
            for(int i=0;i<curve.length;i++){
                values[i].setText(db(curve[i]));bands[i].setProgress(curve[i]+600);
            }
        }finally{updating=false;}
    }
    private final Button[] quick=new Button[4];
    private CurveBars graph;
    private final class CurveBars extends View {
        private final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float[] silhouette={.79f,.92f,.84f,.66f,.55f,.57f,.62f,.55f,.58f,.55f,.53f,.5f,.56f,.46f,.51f,.4f,.44f,.37f,.34f,.3f};
        CurveBars(){super(AutoCarEqualizerActivity.this);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(h>0)ink.setShader(new android.graphics.LinearGradient(0,0,0,h,
                new int[]{0xfff0f7ff,0xff79bff4,0xff174770},null,android.graphics.Shader.TileMode.CLAMP));
        }
        @Override protected void onDraw(android.graphics.Canvas c){
            float step=getWidth()/(float)silhouette.length;
            float floor=getHeight()-dp(4);
            for(int i=0;i<silhouette.length;i++){
                float fraction=Math.max(.07f,Math.min(.99f,silhouette[i]+curve[i/2]/1400f));
                c.drawRoundRect(i*step+dp(1),floor*(1-fraction),(i+1)*step-dp(1),floor,dp(2),dp(2),ink);
            }
        }
    }
    private void updateProfile(){
        graph.invalidate();
        int[] order={0,4,1,2};
        for(int i=0;i<quick.length;i++){
            boolean selected=selectedProfile==order[i];
            quick[i].setSelected(selected);
            quick[i].setTextColor(selected?WHITE:0xffaac2db);
            quick[i].setBackgroundTintList(ColorStateList.valueOf(selected?0xff285073:0xff101d2b));
        }
        profile.setText("Perfil: "+(selectedProfile<0?"Personalizado":AutoCarEqPolicy.PROFILES[selectedProfile])+"  ▾");
    }
    private void applyCurveToEngine(){
        if(eq==null||!eq.hasControl())throw new IllegalStateException();
        for(short i=0;i<bandCount;i++){
            int requested=AutoCarEqPolicy.gainForCurve(curve,eq.getCenterFreq(i),min,max);
            eq.setBandLevel(i,(short)requested);
        }
    }
    private void applyPreset(int chosen){
        int[] next=AutoCarEqPolicy.profileCurve(chosen);
        System.arraycopy(next,0,curve,0,curve.length);
        selectedProfile=chosen;refreshBands();updateProfile();
        if(eq!=null)try{applyCurveToEngine();}catch(RuntimeException e){stopTest("Perfil salvo na curva, mas recusado pelo Android.");}
    }
    private void startBass(){
        if(eq==null||bass!=null)return;
        try{
            bass=new BassBoost(-1,0);
            if(!bass.hasControl()||bass.getEnabled()||!bass.getStrengthSupported())throw new IllegalStateException();
            originalBass=bass.getRoundedStrength();bassChanged=true;
            bass.setStrength((short)0);
            if(bass.setEnabled(true)!=AudioEffect.SUCCESS||!bass.getEnabled()||!bass.hasControl())throw new IllegalStateException();
            bassSlider.setProgress(0);bassSlider.setEnabled(true);bassToggle.setText("Desligar reforço de graves");
            bassStatus.setText("Reforço de graves ativo · intensidade 0%");
        }catch(RuntimeException e){stopBass();bassStatus.setText("Reforço independente indisponível; use o perfil Graves.");}
    }
    private void setBass(int percent){
        if(bass==null)return;
        try{
            if(!bass.hasControl())throw new IllegalStateException();
            bass.setStrength((short)(AutoCarEqPolicy.clamp(percent,0,25)*10));
            int actual=bass.getRoundedStrength();
            if(actual>250)throw new IllegalStateException();
            bassStatus.setText("Reforço de graves ativo · intensidade "+Math.round(actual/10f)+"%");
        }catch(RuntimeException e){stopBass();bassStatus.setText("O Android recusou o reforço de graves.");}
    }
    private void stopBass(){
        BassBoost old=bass;bass=null;
        if(old!=null){
            try{if(bassChanged&&old.hasControl()){old.setEnabled(false);old.setStrength(originalBass);}}
            catch(RuntimeException ignored){}
            finally{try{old.release();}catch(RuntimeException ignored){}}
        }
        bassChanged=false;bassSlider.setEnabled(false);bassSlider.setProgress(0);bassToggle.setText("Ativar reforço de graves");
    }
    private void stopTest(String message){
        handler.removeCallbacks(watch);stopBass();
        Equalizer old=eq;eq=null;
        if(old!=null){
            try{if(eqChanged&&old.hasControl()){old.setEnabled(false);if(originalEq!=null)old.setProperties(originalEq);}}
            catch(RuntimeException ignored){}
            finally{try{old.release();}catch(RuntimeException ignored){}}
        }
        eqChanged=false;originalEq=null;syncSwitch();
        bandInfo.setText("10 pontos de ajuste · ainda não aplicados ao áudio");
        bassToggle.setEnabled(false);bassStatus.setText("Reforço de graves desligado.");
        status.setText(message);status.setTextColor(WHITE);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putIntArray("curve",curve.clone());out.putInt("profile",selectedProfile);
        super.onSaveInstanceState(out);
    }
    @Override protected void onPause(){
        if(eq!=null)stopTest("DESLIGADO  •  Teste encerrado ao sair da tela.");
        if(cabin!=null)cabin.save();
        super.onPause();
    }
    @Override protected void onDestroy(){
        if(eq!=null)stopTest("Teste encerrado.");
        handler.removeCallbacks(watch);super.onDestroy();
    }
}
