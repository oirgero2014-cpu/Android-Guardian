package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.Locale;

/** Local, read-only dashboard. Refreshes only while the dialog is visible. */
final class BatteryDashboard {
    private static final int GREEN=0xff62f3a3, SUB=0xffb8ccc2, DARK=0xff142a22;
    private static final String UNAVAILABLE="Indisponível";
    private static int dp(Activity a,int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    private static TextView text(Activity a,LinearLayout parent,String value,int size,int color,boolean bold){
        TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);
        parent.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    private static LinearLayout section(Activity a,LinearLayout parent){
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a,14),dp(a,14),dp(a,14),dp(a,14));
        GradientDrawable bg=new GradientDrawable();bg.setColor(DARK);bg.setCornerRadius(dp(a,16));bg.setStroke(dp(a,1),0xff355d49);
        box.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,dp(a,10));parent.addView(box,lp);
        return box;
    }
    private static TextView row(Activity a,LinearLayout parent,String title){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(a,8),0,dp(a,8));
        TextView key=new TextView(a);key.setText(title);key.setTextSize(14);key.setTextColor(SUB);
        row.addView(key,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=new TextView(a);value.setTextColor(Color.WHITE);value.setTextSize(15);value.setGravity(Gravity.END);value.setTypeface(null,Typeface.BOLD);
        row.addView(value,new LinearLayout.LayoutParams(0,-2,1));
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        return value;
    }
    private static String number(Double value,String unit,int decimals){
        return value==null?UNAVAILABLE:String.format(Locale.getDefault(),"%."+decimals+"f %s",value,unit);
    }
    private static int prop(BatteryManager bm,int key){
        try{return bm==null?Integer.MIN_VALUE:bm.getIntProperty(key);}
        catch(RuntimeException e){return Integer.MIN_VALUE;}
    }
    private static long longProp(BatteryManager bm,int key){
        try{return bm==null?Long.MIN_VALUE:bm.getLongProperty(key);}
        catch(RuntimeException e){return Long.MIN_VALUE;}
    }
    private static String status(int s){
        switch(s){
            case BatteryManager.BATTERY_STATUS_CHARGING:return "Carregando";
            case BatteryManager.BATTERY_STATUS_DISCHARGING:return "Descarregando";
            case BatteryManager.BATTERY_STATUS_FULL:return "Carga completa";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING:return "Sem carregar";
            default:return UNAVAILABLE;
        }
    }
    private static String health(int h){
        switch(h){
            case BatteryManager.BATTERY_HEALTH_GOOD:return "Normal";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT:return "Superaquecimento";
            case BatteryManager.BATTERY_HEALTH_COLD:return "Fria";
            case BatteryManager.BATTERY_HEALTH_DEAD:return "Falha da bateria";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:return "Sobretensão";
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:return "Falha informada";
            default:return UNAVAILABLE;
        }
    }
    private static String source(int p){
        if(p==0)return "Bateria";
        if(p==BatteryManager.BATTERY_PLUGGED_AC)return "Carregador";
        if(p==BatteryManager.BATTERY_PLUGGED_USB)return "USB";
        if(p==BatteryManager.BATTERY_PLUGGED_WIRELESS)return "Sem fio";
        if(p==BatteryManager.BATTERY_PLUGGED_DOCK)return "Base";
        return UNAVAILABLE;
    }
    static void show(Activity activity){
        ScrollView scroll=new ScrollView(activity);
        LinearLayout body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(activity,14),dp(activity,6),dp(activity,14),dp(activity,12));
        scroll.addView(body);
        LinearLayout hero=section(activity,body);
        text(activity,hero,"Carga atual",15,SUB,false);
        TextView level=text(activity,hero,"—",42,GREEN,true);
        ProgressBar bar=new ProgressBar(activity,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);bar.setProgressTintList(ColorStateList.valueOf(GREEN));bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff355d49));
        hero.addView(bar,new LinearLayout.LayoutParams(-1,dp(activity,14)));
        TextView state=text(activity,hero,"",16,Color.WHITE,true);

        LinearLayout realtime=section(activity,body);
        text(activity,realtime,"Leituras em tempo real",17,GREEN,true);
        TextView temperature=row(activity,realtime,"Temperatura");
        TextView voltage=row(activity,realtime,"Tensão");
        TextView current=row(activity,realtime,"Corrente instantânea");
        TextView avg=row(activity,realtime,"Corrente média");
        TextView power=row(activity,realtime,"Potência da bateria (est.)");
        TextView charge=row(activity,realtime,"Carga restante (contador)");
        TextView energy=row(activity,realtime,"Energia restante");
        TextView charger=row(activity,realtime,"Fonte de energia");
        TextView eta=row(activity,realtime,"Previsão até carga completa");

        LinearLayout condition=section(activity,body);
        text(activity,condition,"Condição da bateria",17,GREEN,true);
        TextView conditionValue=row(activity,condition,"Estado informado");
        TextView cycles=row(activity,condition,"Ciclos informados");
        TextView chemistry=row(activity,condition,"Tecnologia");
        text(activity,condition,"Capacidade de fábrica, capacidade máxima atual e saúde em porcentagem não são fornecidas pela API pública neste painel.",13,SUB,false);
        LinearLayout settings=section(activity,body);
        text(activity,settings,"Energia e economia",17,GREEN,true);
        TextView saver=row(activity,settings,"Economia de bateria");
        Button open=new Button(activity);open.setAllCaps(false);open.setText("Configurações de economia de bateria");
        settings.addView(open);
        open.setOnClickListener(v->{
            try{activity.startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS));}
            catch(RuntimeException e){Toast.makeText(activity,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}
        });
        text(activity,body,"Dados do Android; atualização a cada 2 segundos enquanto este painel estiver aberto. A potência é a magnitude de tensão × corrente da bateria, não a potência do carregador.",13,SUB,false);

        AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("Guardian Battery").setView(scroll).setPositiveButton("Fechar",null).create();
        Handler handler=new Handler(Looper.getMainLooper());
        BatteryManager bm=activity.getSystemService(BatteryManager.class);
        PowerManager pm=activity.getSystemService(PowerManager.class);
        Runnable refresh=new Runnable(){@Override public void run(){
            if(!dialog.isShowing() || activity.isDestroyed() || activity.isFinishing())return;
            if(dialog.getWindow()==null || !dialog.getWindow().getDecorView().hasWindowFocus()){handler.postDelayed(this,2000L);return;}
            Intent data=null;
            try{data=activity.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),Activity.RECEIVER_NOT_EXPORTED);}
            catch(RuntimeException ignored){}
            int v=data==null?-1:data.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);
            int i=prop(bm,BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            Integer percentage=data==null?null:BatteryMetrics.percent(data.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),data.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
            level.setText(percentage==null?"—":percentage+"%");
            bar.setProgress(percentage==null?0:percentage);
            int status=data==null?-1:data.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
            state.setText(status(status));
            int temp=data==null?Integer.MIN_VALUE:data.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
            temperature.setText(number(temp==Integer.MIN_VALUE?null:temp/10.0,"°C",1));
            voltage.setText(number(BatteryMetrics.volts(v),"V",3));
            current.setText(number(BatteryMetrics.milliamps(i),"mA",1));
            avg.setText(number(BatteryMetrics.milliamps(prop(bm,BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)),"mA",1));
            power.setText(number(BatteryMetrics.powerWatts(v,i),"W",2));
            charge.setText(number(BatteryMetrics.chargeMah(prop(bm,BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)),"mAh",0));
            energy.setText(number(BatteryMetrics.energyWh(longProp(bm,BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)),"Wh",2));
            charger.setText(source(data==null?-1:data.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1)));
            long remaining=-1;
            try{if(bm!=null && status==BatteryManager.BATTERY_STATUS_CHARGING)remaining=bm.computeChargeTimeRemaining();}catch(RuntimeException ignored){}
            long minutes=remaining<0?-1:remaining/60_000;
            eta.setText(minutes<0?UNAVAILABLE:(minutes/60)+" h "+(minutes%60)+" min");
            conditionValue.setText(health(data==null?-1:data.getIntExtra(BatteryManager.EXTRA_HEALTH,-1)));
            int cycle=data==null || android.os.Build.VERSION.SDK_INT<34?-1:data.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT,-1);
            cycles.setText(cycle<0?UNAVAILABLE:String.valueOf(cycle));
            String tech=data==null?null:data.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);
            chemistry.setText(tech==null||tech.trim().isEmpty()?UNAVAILABLE:tech);
            saver.setText(pm==null?UNAVAILABLE:pm.isPowerSaveMode()?"Ativada":"Desativada");
            handler.postDelayed(this,2000L);
        }};
        dialog.setOnDismissListener(d->handler.removeCallbacks(refresh));
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,(int)(activity.getResources().getDisplayMetrics().heightPixels*0.86f));
        handler.post(refresh);
    }
}
