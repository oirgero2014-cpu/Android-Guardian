package org.androidguardian.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.StatFs;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

/** Guardian's native charcoal glass dashboard. Values come from local Android APIs only. */
final class DeviceOverview {
    private final Activity a;
    private final GuardianCopy.Lang lang;
    private final int fg,muted,accent,border;
    private final boolean light,black,stack,violet;
    private final TextView ramValue,ramDetail,ramState,batteryValue,batteryDetail,batteryTemp,batteryState,cpuDetail,storageValue,storageDetail,storageState;
    private final ProgressBar storageBar;
    private final Ring ramRing;
    private final LinearLayout batteryCard;
    private final Trend trend;
    DeviceOverview(Activity a,LinearLayout parent,GuardianCopy.Lang language,boolean light,boolean black,
                   int foreground,int muted,int accent,int border,Runnable batteryAction,Runnable cleaner,Runnable apk,Runnable tools){
        this.a=a;lang=language;this.light=light;this.black=black;
        violet=a.getSharedPreferences("guardian_ui",Activity.MODE_PRIVATE).getInt("appearance",0)==3;
        fg=foreground;this.muted=muted;this.accent=accent;this.border=border;
        stack=a.getResources().getConfiguration().screenWidthDp<350||a.getResources().getConfiguration().fontScale>1.2f;
        section(parent,t("Saúde do dispositivo","Device health","Salud del dispositivo"));
        LinearLayout ram=fullCard(parent);
        LinearLayout ramTitle=row(ram);
        title(ramTitle,t("Memória RAM","RAM memory","Memoria RAM"));
        ramState=pill(ramTitle,"—",false);
        LinearLayout ramBody=row(ram);ramBody.setPadding(0,dp(8),0,0);
        ramRing=new Ring(a,accent,border);
        ramBody.addView(ramRing,new LinearLayout.LayoutParams(dp(stack?54:64),dp(stack?54:64)));
        LinearLayout ramWords=column(ramBody,1);
        ramWords.setPadding(dp(10),0,dp(4),0);
        ramValue=label(ramWords,"—",28,fg,true);
        ramDetail=label(ramWords,"—",12,muted,false);
        trend=new Trend(a,accent);
        if(!stack){ramBody.addView(trend,new LinearLayout.LayoutParams(dp(92),dp(56)));}
        else {ram.addView(trend,new LinearLayout.LayoutParams(-1,dp(36)));}
        trend.setContentDescription(t("Histórico da RAM nesta sessão","RAM history in this session","Historial de RAM en esta sesión"));
        LinearLayout battery=fullCard(parent);batteryCard=battery;
        LinearLayout bHead=row(battery);title(bHead,t("Bateria","Battery","Batería"));icon(bHead,GuardianGlyph.Kind.BATTERY,muted,22);
        LinearLayout bBody=row(battery);
        LinearLayout bLeft=column(bBody,1);
        batteryValue=label(bLeft,"—",28,fg,true);
        batteryDetail=label(bLeft,"—",12,muted,false);
        LinearLayout bRight=new LinearLayout(a);bRight.setOrientation(LinearLayout.VERTICAL);bRight.setGravity(Gravity.END);bBody.addView(bRight,new LinearLayout.LayoutParams(-2,-2));
        batteryTemp=label(bRight,"—",13,muted,false);
        batteryState=pill(bRight,"—",false);
        clickable(battery,t("Detalhes da bateria","Battery details","Detalles de la batería"),batteryAction);
        LinearLayout second=new LinearLayout(a);second.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        addCardRow(parent,second);
        LinearLayout cpu=halfCard(second);
        LinearLayout cpuHead=row(cpu);title(cpuHead,t("Processador","Processor","Procesador"));icon(cpuHead,GuardianGlyph.Kind.CPU,muted,20);
        String chip=DeviceOverviewMetrics.soc(Build.SOC_MANUFACTURER,Build.SOC_MODEL);
        label(cpu,chip.isEmpty()?t("Não informado","Not reported","No informado"):chip,19,fg,true);
        label(cpu,Runtime.getRuntime().availableProcessors()+" "+t("núcleos","cores","núcleos"),12,muted,false);
        cpuDetail=label(cpu,"—",12,muted,false);
        label(cpu,t("Uso da CPU indisponível","CPU load unavailable","Uso de CPU no disponible"),11,muted,false);
        LinearLayout storage=halfCard(second);
        label(storage,t("Armazenamento","Storage","Almacenamiento"),15,muted,true);
        storageValue=label(storage,"—",24,fg,true);
        storageDetail=label(storage,"—",12,muted,false);
        storageBar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);storageBar.setMax(100);
        storageBar.setProgressTintList(ColorStateList.valueOf(accent));storageBar.setProgressBackgroundTintList(ColorStateList.valueOf(border));
        storageBar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);storage.addView(storageBar,new LinearLayout.LayoutParams(-1,dp(10)));
        storageState=pill(storage,"—",false);
        section(parent,t("Ações e segurança","Actions & security","Acciones y seguridad"));
        actionCard(parent,GuardianGlyph.Kind.BRUSH,t("Limpador","Cleaner","Limpiador"),
            t("Examinar possíveis resíduos","Review possible leftovers","Revisar posibles residuos"),t("Examinar","Scan","Examinar"),true,cleaner);
        actionCard(parent,GuardianGlyph.Kind.SHIELD,t("Proteção de APK","APK protection","Protección APK"),
            t("Triagem local · antivírus em desenvolvimento","Local checks · antivirus in development","Análisis local · antivirus en desarrollo"),t("Analisar","Inspect","Analizar"),false,apk);
        actionCard(parent,GuardianGlyph.Kind.TOOLS,t("Ferramentas","Tools","Herramientas"),
            "Guardian Battery · Guardian Shield",t("Abrir","Open","Abrir"),false,tools);
        refresh();
    }
    private String t(String pt,String en,String es){return lang.t(pt,en,es);}
    private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private void section(LinearLayout parent,String s){TextView v=label(parent,s,18,fg,true);v.setPadding(0,dp(12),0,dp(3));}
    private GradientDrawable glass(boolean active,int radius){
        int[] colors;
        if(violet)colors=active?new int[]{0xff59407a,0xff332350}:new int[]{0xff342646,0xff211a33,0xff2d2444};
        else if(light)colors=active?new int[]{0xffc8eee0,0xffd9f1e8}:new int[]{0xfffcfffd,0xfff0f7f4,0xffdcece6};
        else if(black)colors=active?new int[]{0xff215b4b,0xff1b3732}:new int[]{0xff363e43,0xff21272c,0xff303a40};
        else colors=active?new int[]{0xff215b4b,0xff1b3732}:new int[]{0xff34433f,0xff222d2c,0xff2c3838};
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),active?accent:border);return g;
    }
    private LinearLayout card(){
        LinearLayout c=new LinearLayout(a);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(12),dp(9),dp(12),dp(9));c.setBackground(glass(false,16));return c;
    }
    private void addCardRow(LinearLayout parent,View child){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(9);parent.addView(child,p);
    }
    private LinearLayout fullCard(LinearLayout parent){LinearLayout c=card();addCardRow(parent,c);return c;}
    private LinearLayout halfCard(LinearLayout row){
        LinearLayout c=card();LinearLayout.LayoutParams p=stack?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-1,1);
        if(row.getChildCount()>0){if(stack)p.topMargin=dp(8);else p.setMarginStart(dp(8));}
        row.addView(c,p);return c;
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;
    }
    private LinearLayout column(LinearLayout parent,float weight){
        LinearLayout c=new LinearLayout(a);c.setOrientation(LinearLayout.VERTICAL);parent.addView(c,new LinearLayout.LayoutParams(0,-2,weight));return c;
    }
    private TextView label(LinearLayout parent,String s,int size,int color,boolean bold){
        TextView v=new TextView(a);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(2),0,dp(2));v.setIncludeFontPadding(false);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        parent.addView(v,new LinearLayout.LayoutParams(parent.getOrientation()==LinearLayout.HORIZONTAL?-2:-1,-2));return v;
    }
    private void title(LinearLayout row,String s){
        TextView v=label(row,s,15,muted,true);v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
    }
    private TextView pill(LinearLayout parent,String s,boolean strong){
        TextView v=label(parent,s,11,strong?Color.WHITE:accent,true);v.setPadding(dp(7),dp(4),dp(7),dp(4));v.setGravity(Gravity.CENTER);
        v.setBackground(glass(true,12));v.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));return v;
    }
    private ImageView icon(LinearLayout parent,GuardianGlyph.Kind kind,int color,int size){
        ImageView image=new ImageView(a);image.setImageDrawable(new GuardianGlyph(kind,color));image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        parent.addView(image,new LinearLayout.LayoutParams(dp(size),dp(size)));return image;
    }
    private void clickable(View v,String description,Runnable run){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3362f3a3),glass(false,16),null));
        v.setContentDescription(description);v.setFocusable(true);v.setOnClickListener(x->run.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(Button.class.getName());
            }
        });
    }
    private void actionCard(LinearLayout parent,GuardianGlyph.Kind kind,String name,String description,String action,boolean accentAction,Runnable run){
        LinearLayout c=fullCard(parent);LinearLayout r=row(c);
        ImageView i=icon(r,kind,muted,40);i.setBackground(glass(false,10));i.setPadding(dp(9),dp(9),dp(9),dp(9));
        LinearLayout words=column(r,1);words.setPadding(dp(10),0,dp(6),0);
        label(words,name,16,fg,true);label(words,description,12,muted,false);
        TextView chip=pill(r,action,accentAction);
        if(accentAction){GradientDrawable actionBg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{light?0xff08734d:violet?0xff6f53b1:0xff087b59,light?0xff07633f:violet?0xff8463d2:0xff0b9a70});
            actionBg.setCornerRadius(dp(10));chip.setBackground(actionBg);chip.setTextColor(Color.WHITE);}
        clickable(c,name+" · "+description+" · "+action,run);
        c.setMinimumHeight(dp(62));
    }
    void refresh(){
        Integer ram=null,storage=null;long total=0,available=0,capacity=0,free=0;boolean low=false;
        try{ActivityManager am=a.getSystemService(ActivityManager.class);if(am!=null){ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();am.getMemoryInfo(info);total=info.totalMem;available=info.availMem;low=info.lowMemory;ram=DeviceOverviewMetrics.usedPercent(total,available);}}catch(RuntimeException ignored){}
        ramValue.setText(percent(ram));ramRing.setValue(ram);trend.add(ram);
        ramState.setText(ram==null?"—":low?t("Memória baixa","Low memory","Memoria baja"):t("Uso atual","Current use","Uso actual"));
        ramState.setTextColor(low?(light?0xff855400:0xffffcf67):accent);
        ramDetail.setText(ram==null?t("Indisponível","Unavailable","No disponible"):Formatter.formatFileSize(a,total-available)+" / "+Formatter.formatFileSize(a,total)+"\n"+t("RAM em uso","RAM in use","RAM en uso"));
        try{StatFs fs=new StatFs(a.getDataDir().getAbsolutePath());capacity=fs.getTotalBytes();free=fs.getAvailableBytes();storage=DeviceOverviewMetrics.usedPercent(capacity,free);}catch(RuntimeException ignored){}
        storageValue.setText(percent(storage));storageBar.setProgress(storage==null?0:storage,android.animation.ValueAnimator.areAnimatorsEnabled());
        storageDetail.setText(storage==null?t("Indisponível","Unavailable","No disponible"):Formatter.formatFileSize(a,capacity-free)+" / "+Formatter.formatFileSize(a,capacity)+" "+t("usados","used","usados"));
        storageState.setText(storage==null?"—":Formatter.formatFileSize(a,free)+" "+t("livres","free","libres"));
        Intent data=null;try{data=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),Activity.RECEIVER_NOT_EXPORTED);}catch(RuntimeException ignored){}
        Integer charge=data==null?null:BatteryMetrics.percent(data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),data.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
        Double temp=data==null?null:DeviceOverviewMetrics.temperature(data.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE));
        int state=data==null?BatteryManager.BATTERY_STATUS_UNKNOWN:data.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
        batteryValue.setText(percent(charge));
        batteryTemp.setText(temp==null?"— °C":String.format(Locale.forLanguageTag(lang.tag),"%.1f °C",temp));
        batteryDetail.setText(t("Autonomia não estimada","Runtime not estimated","Autonomía no estimada"));
        batteryState.setText(state==BatteryManager.BATTERY_STATUS_CHARGING?t("Carregando","Charging","Cargando"):state==BatteryManager.BATTERY_STATUS_FULL?t("Cheia","Full","Llena"):state==BatteryManager.BATTERY_STATUS_DISCHARGING?t("Em uso","In use","En uso"):t("Consultar","Check","Consultar"));
        batteryCard.setContentDescription(t("Detalhes da bateria","Battery details","Detalles de la batería")+" · "+batteryValue.getText()+" · "+batteryTemp.getText()+" · "+batteryState.getText()+" · "+batteryDetail.getText());
        int thermal=-1;try{PowerManager pm=a.getSystemService(PowerManager.class);if(pm!=null)thermal=pm.getCurrentThermalStatus();}catch(RuntimeException ignored){}
        cpuDetail.setText(t("Estado térmico: ","Thermal state: ","Estado térmico: ")+thermal(thermal));
    }
    private String thermal(int x){
        switch(x){case 0:return t("sem alerta","no alert","sin alerta");case 1:return t("leve","light","leve");case 2:return t("moderado","moderate","moderado");case 3:return t("grave","severe","grave");case 4:return t("crítico","critical","crítico");case 5:return t("emergência","emergency","emergencia");case 6:return t("desligamento","shutdown","apagado");default:return t("indisponível","unavailable","no disponible");}
    }
    private static String percent(Integer i){return i==null?"—":i+"%";}
    private static final class Ring extends View{
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final RectF bounds=new RectF();final int accent,track;Integer value;
        Ring(Activity a,int color,int track){super(a);accent=color;this.track=track;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void setValue(Integer v){value=v;invalidate();}
        @Override protected void onDraw(Canvas c){float stroke=getResources().getDisplayMetrics().density*6;
            p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);bounds.set(stroke,stroke,getWidth()-stroke,getHeight()-stroke);
            p.setColor(track);c.drawOval(bounds,p);if(value!=null&&value>0){p.setColor(accent);c.drawArc(bounds,-90,3.6f*value,false,p);}
        }
    }
    private static final class Trend extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final int color;final GuardianHealthHistory history=new GuardianHealthHistory(20);
        Trend(Activity a,int color){super(a);this.color=color;}
        void add(Integer v){history.add(v);invalidate();}
        @Override protected void onDraw(Canvas c){
            if(history.size()<2)return;
            float d=getResources().getDisplayMetrics().density, w=getWidth()-2*d,h=getHeight()-4*d;
            Path line=new Path();
            for(int i=0;i<history.size();i++){float x=d+w*i/(history.size()-1), y=2*d+h*(100-history.at(i))/100f;if(i==0)line.moveTo(x,y);else line.lineTo(x,y);}
            Path area=new Path(line);area.lineTo(w+d,getHeight());area.lineTo(d,getHeight());area.close();
            p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,0,getHeight(),color&0x44ffffff,color&0x00ffffff,Shader.TileMode.CLAMP));c.drawPath(area,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(1.6f*d);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(line,p);
        }
    }
}
