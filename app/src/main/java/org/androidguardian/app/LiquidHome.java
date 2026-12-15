package org.androidguardian.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Independently measured controls sharing one decoded artwork per selected theme. */
final class LiquidHome {
    final Context context;
    final int index,accent,base;
    final int[] cut;
    final boolean large;
    private Bitmap sheet;
    LiquidHome(Context c,int i){
        context=c;index=i;cut=GuardianPanel.CUTS[i];
        accent=new int[]{0xff6bffb2,0xff72dcff,0xffd4afff}[i];
        base=new int[]{0xff00170f,0xff031327,0xff100921}[i];
        android.content.res.Configuration config=c.getResources().getConfiguration();
        large=config.fontScale>1.08f||config.screenWidthDp<355;
    }
    int dp(int v){return Math.round(v*context.getResources().getDisplayMetrics().density);}
    Bitmap image(){
        if(sheet==null)sheet=BitmapFactory.decodeResource(context.getResources(),
            new int[]{R.drawable.guardian_esmeralda,R.drawable.guardian_azul,R.drawable.guardian_aurora}[index]);
        return sheet;
    }
    private Rect slice(int band){return new Rect(0,cut[band],cut[0],cut[band+1]);}
    private LinearLayout row(LinearLayout parent){
        LinearLayout row=new LinearLayout(context);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);row.setBaselineAligned(false);
        parent.addView(row,-1,-2);return row;
    }
    private final class Art extends View {
        private final Rect src;
        private final RectF dest=new RectF();
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Art(Rect region,String name,Runnable click){
            super(context);src=region;
            setContentDescription(name);
            if(click!=null){
                setOnClickListener(v->click.run());setFocusable(true);
                setForeground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),null,new ColorDrawable(Color.WHITE)));
            }
        }
        @Override public CharSequence getAccessibilityClassName(){return isClickable()?Button.class.getName():TextView.class.getName();}
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w);
            int height=Math.round(width*src.height()/(float)src.width());
            setMeasuredDimension(width,resolveSize(Math.max(dp(isClickable()?48:24),height),h));
        }
        @Override protected void onDraw(Canvas canvas){
            dest.set(0,0,getWidth(),getHeight());
            canvas.drawBitmap(image(),src,dest,paint);
        }
    }
    private void segments(LinearLayout parent,int y,int bottom,int[] edges,String[] labels,Runnable[] actions){
        LinearLayout r=row(parent);
        for(int i=0;i<labels.length;i++){
            int w=edges[i+1]-edges[i];
            Art view=new Art(new Rect(edges[i],y,edges[i+1],bottom),labels[i],actions[i]);
            r.addView(view,new LinearLayout.LayoutParams(0,-2,w));
        }
    }
    private Button responsive(String title,Runnable click){
        Button b=new Button(context);b.setText(title);b.setAllCaps(false);b.setTextSize(15);
        b.setTextColor(Color.WHITE);b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(56));
        b.setPadding(dp(5),dp(7),dp(5),dp(7));b.setBackgroundTintList(null);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{(accent&0xffffff)|0x50000000,base,(accent&0xffffff)|0x34000000});
        bg.setCornerRadius(dp(16));bg.setStroke(dp(1),accent);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff),bg,null));
        b.setOnClickListener(v->click.run());return b;
    }
    void header(LinearLayout parent,Runnable theme,Runnable bell,Runnable account,Runnable settings){
        int[] edges=new int[][]{{0,548,643,739,852},{0,594,701,796,898},{0,608,708,805,909}}[index];
        segments(parent,0,cut[2],edges,new String[]{"Android Guardian • Aparência","Notificações","Conta e backup","Configurações"},
            new Runnable[]{theme,bell,account,settings});
    }
    void footer(LinearLayout parent,Runnable home,Runnable protection,Runnable apps,Runnable settings){
        String[] labels={"Início","Proteção","Apps","Ajustes"};
        Runnable[] runs={home,protection,apps,settings};
        if(large){
            LinearLayout bar=row(parent);
            for(int i=0;i<4;i++){
                Button b=responsive(labels[i],runs[i]);b.setTextSize(12);b.setTextColor(i==0?accent:Color.WHITE);
                bar.addView(b,new LinearLayout.LayoutParams(0,-2,1));
            }
        }else{
            int w=cut[0];segments(parent,cut[9],cut[1],new int[]{0,w/4,w/2,3*w/4,w},labels,runs);
        }
    }
    void dashboard(LinearLayout parent,GuardianShieldView shield,Runnable diagnostic,Runnable[] actions,Runnable car){
        shield.artwork(image(),slice(2),accent);
        parent.addView(shield,-1,-2);
        String[] names={"Bateria","Segurança","Acessibilidade","Limpeza","Aplicativos","Áudio"};
        if(large){
            TextView title=new TextView(context);title.setText("Central de proteção");title.setGravity(Gravity.CENTER);
            title.setTypeface(Typeface.DEFAULT_BOLD);title.setTextSize(23);title.setTextColor(Color.WHITE);parent.addView(title,-1,-2);
            TextView description=new TextView(context);description.setGravity(Gravity.CENTER);
            description.setText("Monitoramento inteligente do dispositivo");description.setTextColor(0xffdce9fa);
            parent.addView(description,-1,-2);
            Button scan=responsive("Executar diagnóstico",diagnostic);scan.setTextColor(accent);parent.addView(scan,-1,-2);
            int columns=context.getResources().getConfiguration().fontScale>1.4f?1:2;
            LinearLayout line=null;
            for(int i=0;i<6;i++){
                if(i%columns==0)line=row(parent);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                lp.setMargins(dp(2),dp(3),dp(2),dp(3));
                line.addView(responsive(names[i],actions[i]),lp);
            }
            parent.addView(responsive("AutoCar 3D  ›",car),-1,-2);
            return;
        }
        parent.addView(new Art(slice(3),"Central de proteção. Monitoramento inteligente do dispositivo",null),-1,-2);
        parent.addView(new Art(slice(4),"Executar diagnóstico",diagnostic),-1,-2);
        for(int i=0;i<3;i++){
            int k=i*2;
            segments(parent,cut[5+i],cut[6+i],new int[]{0,cut[0]/2,cut[0]},
                new String[]{names[k],names[k+1]},new Runnable[]{actions[k],actions[k+1]});
        }
        parent.addView(new Art(slice(8),"AutoCar 3D",car),-1,-2);
    }
}