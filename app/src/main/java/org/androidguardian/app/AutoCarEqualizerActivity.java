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
public final class AutoCarEqualizerActivity extends Activity {
    private static final int GREEN=0xff62f3a3, WHITE=0xfff7fffa, LIGHT=0xffb8ccc2;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Equalizer eq;
    private Equalizer.Settings originalEq;
    private BassBoost bass;
    private short originalBass;
    private boolean eqChanged,bassChanged,updating;
    private int min,max,bandCount;
    private SeekBar[] bands;
    private TextView[] values;
    private TextView status,bassStatus,bandInfo;
    private Button start,profile,bassToggle;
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
                refreshBands();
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
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackground(GuardianStyle.backdrop());
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(16),dp(18),dp(24));scroll.addView(body);
        button(body,"‹  Voltar ao AutoCar",this::finish);
        text(body,"Guardian Equalizador",27,true);
        text(body,"AutoCar  •  Ajuste de som experimental",14,false).setTextColor(GREEN);
        LinearLayout session=panel(body);
        status=text(session,"DESLIGADO  •  Nenhum efeito do Guardian aplicado",16,true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        text(session,"Teste com o carro estacionado e volume baixo. O efeito global pode atingir outros sons de mídia. O Android e a central podem ignorá-lo. Ao sair desta tela, o teste termina.",13,false);
        start=button(session,"Iniciar teste de equalização",()->{
            if(eq!=null){stopTest("DESLIGADO  •  Efeitos liberados");return;}
            new AlertDialog.Builder(this).setTitle("Ativar efeito experimental?")
                .setMessage("O Guardian tentará usar o equalizador do Android na saída geral. Não é possível garantir que Spotify, YouTube ou Android Auto passem por ele. O teste termina ao sair desta tela.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Testar",(d,w)->startTest()).show();
        });
        GuardianStyle.primary(start,false);
        LinearLayout tuning=panel(body);
        text(tuning,"Curva de frequências",19,true);
        bandInfo=text(tuning,"As bandas serão exibidas após o Android aceitar o teste.",13,false);
        controls=new LinearLayout(this);controls.setOrientation(LinearLayout.VERTICAL);tuning.addView(controls,-1,-2);
        HorizontalScrollView horizontal=new HorizontalScrollView(this);horizontal.setFillViewport(true);
        horizontal.setHorizontalScrollBarEnabled(true);
        bandRow=new LinearLayout(this);bandRow.setGravity(Gravity.CENTER_HORIZONTAL);
        horizontal.addView(bandRow,-2,-2);controls.addView(horizontal,-1,-2);
        profile=button(controls,"Perfil: Neutro  ▾",()->new AlertDialog.Builder(this).setTitle("Perfil musical")
            .setItems(AutoCarEqPolicy.PROFILES,(d,w)->applyPreset(w)).setNegativeButton("Cancelar",null).show());
        button(controls,"Restaurar curva neutra",()->applyPreset(0));
        controls.setVisibility(View.GONE);
        LinearLayout bassPanel=panel(body);
        text(bassPanel,"Graves extras",19,true);
        bassStatus=text(bassPanel,"Disponível somente se o mecanismo de graves do Android aceitar o teste.",13,false);
        bassToggle=button(bassPanel,"Ativar reforço de graves",()->{
            if(bass!=null){stopBass();bassStatus.setText("Reforço de graves desligado.");}
            else startBass();
        });
        bassSlider=new SeekBar(this);bassSlider.setMax(25);bassSlider.setProgress(0);
        bassSlider.setProgressTintList(ColorStateList.valueOf(GREEN));bassSlider.setThumbTintList(ColorStateList.valueOf(GREEN));
        bassSlider.setContentDescription("Intensidade do reforço de graves");bassPanel.addView(bassSlider,-1,dp(48));
        bassToggle.setEnabled(false);bassSlider.setEnabled(false);
        bassSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int p,boolean fromUser){if(fromUser)setBass(p);}
        });
        text(bassPanel,"Limite experimental de 25% para evitar exagero. Se o som distorcer, reduza o ganho e o volume.",12,false);
        LinearLayout more=panel(body);
        text(more,"Ajustes do aparelho",18,true);
        text(more,"Balanço esquerdo/direito, loudness, espacialização e reverberação dependem do player ou da central. O Guardian não os simula.",13,false);
        button(more,"Abrir efeitos sonoros do Android  ›",()->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));}
            catch(RuntimeException e){Toast.makeText(this,"Ajustes indisponíveis.",Toast.LENGTH_SHORT).show();}
        });
        setContentView(scroll);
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
            for(short i=0;i<bandCount;i++)eq.setBandLevel(i,(short)0);
            if(eq.setEnabled(true)!=AudioEffect.SUCCESS||!eq.getEnabled()||!eq.hasControl())throw new IllegalStateException();
            buildBands();
            start.setText("Encerrar teste");GuardianStyle.primary(start,true);
            status.setText("ATIVO NO MOTOR ANDROID  •  Rota de áudio não verificada");
            status.setTextColor(GREEN);
            bandInfo.setText(bandCount+" bandas do aparelho · deslize para ajustar e role para as demais.");
            controls.setVisibility(View.VISIBLE);profile.setText("Perfil: Neutro  ▾");
            bassToggle.setEnabled(true);bassStatus.setText("Reforço adicional opcional, se suportado.");
            handler.post(watch);
        }catch(RuntimeException e){
            stopTest("INDISPONÍVEL  •  Efeito ocupado, incompatível ou não autorizado pelo Android.");
        }
    }
    private void buildBands(){
        bandRow.removeAllViews();bands=new SeekBar[bandCount];values=new TextView[bandCount];
        for(short i=0;i<bandCount;i++){
            final short band=i;
            int hz=eq.getCenterFreq(i);
            String name=frequency(hz);
            LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER);
            bandRow.addView(column,new LinearLayout.LayoutParams(dp(60),-2));
            TextView gain=text(column,"0,0 dB",11,false);gain.setGravity(Gravity.CENTER);values[i]=gain;
            FrameLayout track=new FrameLayout(this);column.addView(track,new LinearLayout.LayoutParams(dp(56),dp(164)));
            SeekBar slider=new SeekBar(this);slider.setMax(max-min);slider.setProgress(-min);
            slider.setProgressTintList(ColorStateList.valueOf(GREEN));slider.setThumbTintList(ColorStateList.valueOf(GREEN));
            slider.setRotation(-90f);slider.setContentDescription("Ganho de "+name);
            track.addView(slider,new FrameLayout.LayoutParams(dp(164),dp(48),Gravity.CENTER));bands[i]=slider;
            text(column,name,12,true).setGravity(Gravity.CENTER);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b){b.getParent().requestDisallowInterceptTouchEvent(true);}
                public void onStopTrackingTouch(SeekBar b){b.getParent().requestDisallowInterceptTouchEvent(false);}
                public void onProgressChanged(SeekBar bar,int p,boolean fromUser){
                    if(!fromUser||updating||eq==null)return;
                    try{
                        if(!eq.hasControl())throw new IllegalStateException();
                        eq.setBandLevel(band,(short)(min+p));
                        gain.setText(db(eq.getBandLevel(band)));profile.setText("Perfil: Personalizado  ▾");
                    }catch(RuntimeException e){stopTest("O Android recusou o ajuste da banda.");}
                }
            });
        }
        refreshBands();
    }
    private String frequency(int milliHz){
        double hz=milliHz/1000.0;
        return hz>=1000?String.format(Locale.getDefault(),"%.1f kHz",hz/1000.0):String.format(Locale.getDefault(),"%.0f Hz",hz);
    }
    private String db(int value){return String.format(Locale.getDefault(),"%+.1f dB",value/100.0);}
    private void refreshBands(){
        if(eq==null||bands==null)return;
        updating=true;
        try{
            for(short i=0;i<bandCount;i++){
                int actual=eq.getBandLevel(i);
                values[i].setText(db(actual));
                bands[i].setProgress(AutoCarEqPolicy.clamp(actual,min,max)-min);
            }
        }finally{updating=false;}
    }
    private void applyPreset(int chosen){
        if(eq==null)return;
        try{
            if(!eq.hasControl())throw new IllegalStateException();
            for(short i=0;i<bandCount;i++)eq.setBandLevel(i,(short)AutoCarEqPolicy.gain(chosen,eq.getCenterFreq(i),min,max));
            refreshBands();profile.setText("Perfil: "+AutoCarEqPolicy.PROFILES[chosen]+"  ▾");
        }catch(RuntimeException e){stopTest("O Android recusou o perfil musical.");}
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
        eqChanged=false;originalEq=null;bands=null;values=null;
        bandRow.removeAllViews();controls.setVisibility(View.GONE);
        bandInfo.setText("As bandas serão exibidas após o Android aceitar o teste.");
        start.setText("Iniciar teste de equalização");GuardianStyle.primary(start,false);
        bassToggle.setEnabled(false);bassStatus.setText("Reforço de graves desligado.");
        status.setText(message);status.setTextColor(WHITE);
    }
    @Override protected void onPause(){
        if(eq!=null)stopTest("DESLIGADO  •  Teste encerrado ao sair da tela.");
        super.onPause();
    }
    @Override protected void onDestroy(){
        if(eq!=null)stopTest("Teste encerrado.");
        handler.removeCallbacks(watch);super.onDestroy();
    }
}
