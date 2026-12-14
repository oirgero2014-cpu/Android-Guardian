package org.androidguardian.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.StatFs;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.util.Locale;

/** Foreground-only native health cards. No microphone, sensors, shell or extra permissions. */
final class DeviceOverview {
    private final Activity activity;
    private final GuardianCopy.Lang lang;
    private final int fg,muted,green,cyan,gold,purple,border;
    private final boolean light,black,stack,violet;
    private final TextView ramValue,ramDetail,batteryValue,batteryDetail,cpuDetail,storageValue,storageDetail;
    private final ProgressBar ramBar,storageBar;
    private final BatteryRing batteryRing;
    DeviceOverview(Activity a,LinearLayout parent,GuardianCopy.Lang language,boolean light,boolean black,
                   int foreground,int muted,int green,int border,Runnable memory,Runnable cleaner,Runnable apk,Runnable diagnostics){
        activity=a;lang=language;this.light=light;this.black=black;violet=a.getSharedPreferences("guardian_ui",Activity.MODE_PRIVATE).getInt("appearance",0)==3;fg=foreground;this.muted=muted;this.green=green;this.border=border;
        cyan=light?0xff116b83:0xff64d6ec;gold=light?0xff8a5800:0xffffcf67;purple=light?0xff6845a9:0xffc6acff;
        stack=a.getResources().getConfiguration().screenWidthDp<340||a.getResources().getConfiguration().fontScale>1.25f;
        TextView title=label(parent,t("Saúde do dispositivo","Device health","Salud del dispositivo"),22,fg,true);
        title.setPadding(0,dp(7),0,dp(3));
        label(parent,Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE,13,muted,false);
        LinearLayout first=pair(parent);
        LinearLayout ram=card(first);
        label(ram,t("Memória RAM","RAM memory","Memoria RAM"),15,cyan,true);
        ramValue=label(ram,"—",30,fg,true);
        ramBar=bar(ram,cyan);ramDetail=label(ram,"—",13,muted,false);
        LinearLayout battery=card(first);
        label(battery,t("Bateria","Battery","Batería"),15,green,true);
        LinearLayout gauge=new LinearLayout(a);gauge.setGravity(Gravity.CENTER_VERTICAL);battery.addView(gauge,new LinearLayout.LayoutParams(-1,-2));
        batteryRing=new BatteryRing(a,green,light?0xffc9ddd3:0xff35574a);
        gauge.addView(batteryRing,new LinearLayout.LayoutParams(dp(37),dp(37)));
        batteryValue=label(gauge,"—",26,fg,true);batteryValue.setPadding(dp(6),0,0,0);
        batteryDetail=label(battery,"—",13,muted,false);
        button(battery,t("Detalhes","Details","Detalles"),false,memory);
        LinearLayout second=pair(parent);
        LinearLayout cpu=card(second);
        label(cpu,t("Processador","Processor","Procesador"),15,purple,true);
        String chip=DeviceOverviewMetrics.soc(Build.SOC_MANUFACTURER,Build.SOC_MODEL);
        label(cpu,chip.isEmpty()?t("Não informado","Not reported","No informado"):chip,18,fg,true);
        label(cpu,Runtime.getRuntime().availableProcessors()+" "+t("núcleos disponíveis","available cores","núcleos disponibles"),13,muted,false);
        cpuDetail=label(cpu,"—",13,muted,false);
        label(cpu,t("Uso total da CPU indisponível","Total CPU load unavailable","Uso total de CPU no disponible"),12,muted,false);
        LinearLayout storage=card(second);
        label(storage,t("Armazenamento","Storage","Almacenamiento"),15,gold,true);
        storageValue=label(storage,"—",30,fg,true);
        storageBar=bar(storage,gold);storageDetail=label(storage,"—",13,muted,false);
        label(storage,t("Volume de dados interno","Internal data volume","Volumen de datos interno"),12,muted,false);
        button(storage,t("Abrir limpador","Open cleaner","Abrir limpiador"),false,cleaner);
        LinearLayout tools=pair(parent);
        LinearLayout clean=card(tools);
        label(clean,t("Limpador","Cleaner","Limpiador"),17,green,true);
        label(clean,t("Revisar arquivos antes de excluir","Review files before deletion","Revisar archivos antes de borrar"),13,muted,false);
        button(clean,t("Examinar","Scan","Examinar"),true,cleaner);
        LinearLayout protect=card(tools);
        label(protect,t("Proteção de APK","APK protection","Protección APK"),17,cyan,true);
        label(protect,t("Antivírus em desenvolvimento","Antivirus in development","Antivirus en desarrollo"),13,muted,false);
        button(protect,t("Analisar APK","Inspect APK","Analizar APK"),false,apk);
        LinearLayout diagnostic=card(pair(parent));
        label(diagnostic,t("Diagnóstico do aparelho","Device diagnostics","Diagnóstico del dispositivo"),17,fg,true);
        label(diagnostic,t("Tela, sensores e recursos detectados","Display, sensors and detected features","Pantalla, sensores y funciones detectadas"),13,muted,false);
        button(diagnostic,t("Ver diagnóstico","Open diagnostics","Ver diagnóstico"),false,diagnostics);
        label(parent,t("Leituras locais atualizadas quando o painel está visível.","Local readings refresh while the dashboard is visible.","Lecturas locales actualizadas mientras el panel está visible."),12,muted,false);
        refresh();
    }
    private String t(String pt,String en,String es){return lang.t(pt,en,es);}
    private int dp(int x){return Math.round(x*activity.getResources().getDisplayMetrics().density);}
    private LinearLayout pair(LinearLayout parent){
        LinearLayout row=new LinearLayout(activity);row.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);parent.addView(row,p);return row;
    }
    private GradientDrawable background(boolean active){
        if(violet)return GuardianStyle.violetGlass(activity,active);
        int first=light?0xfcffffff:black?0xff263133:0xff274c41;
        int last=light?0xffdeeee5:black?0xff141b1e:0xff122a24;
        if(active){first=light?0xffc2e9d5:0xff215c46;last=light?0xffd7efe0:0xff174031;}
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{first,last});
        g.setCornerRadius(dp(active?14:22));g.setStroke(dp(1),active?green:border);return g;
    }
    private LinearLayout card(LinearLayout row){
        LinearLayout c=new LinearLayout(activity);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(12),dp(13),dp(12),dp(12));c.setBackground(background(false));
        LinearLayout.LayoutParams p=stack?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-1,1f);
        if(row.getChildCount()>0){if(stack)p.topMargin=dp(8);else p.setMarginStart(dp(8));}
        row.addView(c,p);return c;
    }
    private TextView label(LinearLayout parent,String s,int size,int color,boolean bold){
        TextView v=new TextView(activity);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(2),0,dp(2));
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        parent.addView(v,new LinearLayout.LayoutParams(parent.getOrientation()==LinearLayout.HORIZONTAL?-2:-1,-2));return v;
    }
    private ProgressBar bar(LinearLayout c,int color){
        ProgressBar p=new ProgressBar(activity,null,android.R.attr.progressBarStyleHorizontal);p.setMax(100);
        p.setProgressTintList(ColorStateList.valueOf(color));p.setProgressBackgroundTintList(ColorStateList.valueOf(border));
        p.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);c.addView(p,new LinearLayout.LayoutParams(-1,dp(10)));return p;
    }
    private void button(LinearLayout c,String title,boolean active,Runnable action){
        Button b=new Button(activity);b.setText(title);b.setAllCaps(false);b.setTextSize(13);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setTextColor(active?green:fg);
        b.setPadding(dp(5),dp(5),dp(5),dp(5));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3352b788),background(active),null));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);c.addView(b,p);b.setOnClickListener(v->action.run());
    }
    void refresh(){
        Integer ram=null,storage=null;long total=0,available=0,capacity=0,free=0;boolean low=false;
        try{
            ActivityManager am=activity.getSystemService(ActivityManager.class);
            if(am!=null){ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();am.getMemoryInfo(info);total=info.totalMem;available=info.availMem;low=info.lowMemory;ram=DeviceOverviewMetrics.usedPercent(total,available);}
        }catch(RuntimeException ignored){}
        ramValue.setText(percent(ram));ramBar.setProgress(ram==null?0:ram,android.animation.ValueAnimator.areAnimatorsEnabled());
        ramDetail.setText(ram==null?t("Indisponível","Unavailable","No disponible"):Formatter.formatFileSize(activity,total-available)+" / "+Formatter.formatFileSize(activity,total)+"\n"+(low?t("Memória baixa","Low memory","Memoria baja"):t("RAM estimada em uso","Estimated RAM in use","RAM estimada en uso")));
        try{StatFs fs=new StatFs(activity.getDataDir().getAbsolutePath());capacity=fs.getTotalBytes();free=fs.getAvailableBytes();storage=DeviceOverviewMetrics.usedPercent(capacity,free);}catch(RuntimeException ignored){}
        storageValue.setText(percent(storage));storageBar.setProgress(storage==null?0:storage,android.animation.ValueAnimator.areAnimatorsEnabled());
        storageDetail.setText(storage==null?t("Indisponível","Unavailable","No disponible"):Formatter.formatFileSize(activity,free)+" "+t("disponíveis","available","disponibles")+"\n"+Formatter.formatFileSize(activity,capacity)+" "+t("no volume","in volume","en volumen"));
        Intent data=null;try{data=activity.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),Activity.RECEIVER_NOT_EXPORTED);}catch(RuntimeException ignored){}
        Integer charge=data==null?null:BatteryMetrics.percent(data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),data.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
        Double temp=data==null?null:DeviceOverviewMetrics.temperature(data.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE));
        Double voltage=data==null?null:BatteryMetrics.volts(data.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1));
        batteryValue.setText(percent(charge));batteryRing.setValue(charge);
        batteryDetail.setText((temp==null?t("Temperatura indisponível","Temperature unavailable","Temperatura no disponible"):String.format(Locale.getDefault(),"%.1f °C",temp))+"\n"+(voltage==null?t("Tensão indisponível","Voltage unavailable","Voltaje no disponible"):String.format(Locale.getDefault(),"%.2f V",voltage)));
        int thermal=-1;
        try{PowerManager pm=activity.getSystemService(PowerManager.class);if(pm!=null)thermal=pm.getCurrentThermalStatus();}catch(RuntimeException ignored){}
        cpuDetail.setText(t("Estado térmico do aparelho: ","Device thermal state: ","Estado térmico do aparelho: ")+thermal(thermal));
    }
    private String thermal(int x){
        switch(x){case 0:return t("sem alerta","no alert","sin alerta");case 1:return t("leve","light","leve");case 2:return t("moderado","moderate","moderado");case 3:return t("grave","severe","grave");case 4:return t("crítico","critical","crítico");case 5:return t("emergência","emergency","emergencia");case 6:return t("desligamento","shutdown","apagado");default:return t("indisponível","unavailable","no disponible");}
    }
    private static String percent(Integer i){return i==null?"—":i+"%";}
    private static final class BatteryRing extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final RectF bounds=new RectF();final int color,track;Integer value;
        BatteryRing(Activity a,int color,int track){super(a);this.color=color;this.track=track;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void setValue(Integer v){if(!java.util.Objects.equals(v,value)){value=v;invalidate();}}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float stroke=getResources().getDisplayMetrics().density*4;
            paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);bounds.set(stroke,stroke,getWidth()-stroke,getHeight()-stroke);
            paint.setColor(track);c.drawOval(bounds,paint);if(value!=null&&value>0){paint.setColor(color);c.drawArc(bounds,-90,3.6f*value,false,paint);}
        }
    }
}
