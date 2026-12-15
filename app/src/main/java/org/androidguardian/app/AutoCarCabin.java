package org.androidguardian.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class AutoCarCabin extends LinearLayout {
    private static final String[] NAMES={"Motorista","Carona","Traseiro E","Traseiro D","Malas E","Malas D"};
    private static final String[] PAIRS={"Portas dianteiras","Portas traseiras","Porta-malas"};
    private final CabinLevels levels=new CabinLevels();
    private final TextView[] numbers=new TextView[6];
    private final SeekBar[] sliders=new SeekBar[6];
    private final CheckBox[] links=new CheckBox[3];
    private final SharedPreferences prefs;
    private final Diagram diagram;
    private final Button mute;

    AutoCarCabin(Context c) {
        super(c);
        setOrientation(VERTICAL);
        prefs=c.getSharedPreferences("autocar_cabin_visual",Context.MODE_PRIVATE);
        for(int i=0;i<6;i++) levels.set(i,prefs.getInt("speaker"+i,levels.stored(i)),false);
        levels.muted=prefs.getBoolean("muted",false);
        label(this,"AutoCar 3D",22,0xff72ffab);
        label(this,"Simulação visual • Os ajustes não alteram o som da central.",14,0xffc9e5ee);
        diagram=new Diagram(c);
        addView(diagram,-1,-2);
        for(int pair=0;pair<3;pair++) {
            final int p=pair;
            LinearLayout box=new LinearLayout(c);
            box.setOrientation(VERTICAL);
            box.setPadding(dp(8),0,dp(8),dp(4));
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xff103144,0xff05141e});
            bg.setStroke(dp(1),0xff27809b);
            bg.setCornerRadius(dp(16));
            box.setBackground(bg);
            LayoutParams params=new LayoutParams(-1,-2);
            params.topMargin=dp(8);
            addView(box,params);
            LinearLayout header=row(box);
            stretch(label(header,PAIRS[p],15,Color.WHITE));
            CheckBox sync=links[p]=new CheckBox(c);
            sync.setText("Sincronizar");
            sync.setButtonTintList(ColorStateList.valueOf(0xff56dfff));
            sync.setTextColor(0xffc9f4ff);
            sync.setTextSize(13);
            sync.setContentDescription("Sincronizar "+PAIRS[p]+" pelo lado esquerdo");
            sync.setChecked(prefs.getBoolean("pair"+p,false));
            header.addView(sync,-2,dp(48));
            sync.setOnCheckedChangeListener((v,on)->{
                if(on) levels.link(p);
                update();
            });
            for(int i=p*2;i<p*2+2;i++) {
                final int index=i;
                LinearLayout line=row(box);
                label(line,NAMES[i],13,Color.WHITE).setWidth(dp(78));
                step(line,index,-5);
                SeekBar bar=sliders[i]=new SeekBar(c);
                bar.setMax(100);
                bar.setContentDescription(PAIRS[p]+" "+NAMES[i]);
                bar.setProgressTintList(ColorStateList.valueOf(0xff159fff));
                bar.setThumbTintList(ColorStateList.valueOf(0xff78eaff));
                line.addView(bar,new LayoutParams(0,dp(48),1));
                step(line,index,5);
                numbers[i]=label(line,"",14,0xff69e6ff);
                numbers[i].setMinWidth(dp(45));
                numbers[i].setGravity(Gravity.END);
                bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                    public void onProgressChanged(SeekBar b,int n,boolean user){
                        if(!user)return;
                        levels.set(index,n,links[p].isChecked());
                        render();
                    }
                    public void onStartTrackingTouch(SeekBar b){}
                    public void onStopTrackingTouch(SeekBar b){save();}
                });
            }
        }
        LinearLayout actions=row(this);
        mute=action(actions,"Silenciar",v->{levels.muted=!levels.muted;update();});
        action(actions,"Equilibrar",v->{
            levels.balance();
            update();
        });
        action(actions,"Restaurar",v->{
            levels.reset();
            for(CheckBox link:links)link.setChecked(false);
            update();
        });
        render();
    }

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(LinearLayout parent,String s,int size,int color){
        TextView t=new TextView(getContext());
        t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        parent.addView(t,-2,-2);
        return t;
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout line=new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(line,-1,-2);
        return line;
    }
    private void stretch(View v){v.setLayoutParams(new LayoutParams(0,-2,1));}
    private Button action(LinearLayout parent,String name,OnClickListener click){
        Button b=new Button(getContext());
        b.setText(name);b.setAllCaps(false);b.setTextSize(13);
        b.setPadding(dp(2),0,dp(2),0);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(0xff095349));
        b.setOnClickListener(click);
        parent.addView(b);
        stretch(b);
        return b;
    }
    private void step(LinearLayout line,int index,int delta){
        Button b=new Button(getContext());
        b.setText(delta<0?"−":"+");
        b.setTextSize(21);
        b.setContentDescription((delta<0?"Diminuir ":"Aumentar ")+NAMES[index]+" em cinco pontos");
        b.setTextColor(Color.WHITE);
        b.setPadding(0,0,0,0);
        b.setBackgroundTintList(ColorStateList.valueOf(0xff075aa9));
        b.setOnClickListener(v->{
            levels.set(index,levels.shown(index)+delta,links[index/2].isChecked());
            update();
        });
        line.addView(b,dp(48),dp(48));
    }
    private void render(){
        for(int i=0;i<6;i++){
            int n=levels.shown(i);
            if(sliders[i].getProgress()!=n)sliders[i].setProgress(n);
            numbers[i].setText(n+"%");
        }
        mute.setText(levels.muted?"Reativar":"Silenciar");
        diagram.invalidate();
    }
    private void update(){render();save();}
    void save(){
        SharedPreferences.Editor e=prefs.edit().putBoolean("muted",levels.muted);
        for(int i=0;i<6;i++)e.putInt("speaker"+i,levels.stored(i));
        for(int i=0;i<3;i++)e.putBoolean("pair"+i,links[i].isChecked());
        e.apply();
    }

    private final class Diagram extends View {
        private final Bitmap car;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final RectF frame=new RectF(150,0,510,338);
        private final RectF bounds=new RectF();
        private final int[] x={204,456,204,456,296,364},y={81,81,188,188,285,285};
        Diagram(Context c){
            super(c);
            car=BitmapFactory.decodeResource(getResources(),R.drawable.autocar_cabin);
            setContentDescription("Vista superior do carro com seis alto-falantes");
        }
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w);
            setMeasuredDimension(width,Math.round(width*338f/660));
        }
        @Override public void onVisibilityAggregated(boolean visible){
            super.onVisibilityAggregated(visible);
            if(visible)invalidate();
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            c.save();
            c.scale(getWidth()/660f,getWidth()/660f);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
            c.drawBitmap(car,null,frame,paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            boolean animate=ValueAnimator.areAnimatorsEnabled()&&isShown()&&getWindowVisibility()==VISIBLE;
            boolean active=false;
            long time=android.os.SystemClock.uptimeMillis();
            for(int i=0;i<6;i++){
                boolean left=i%2==0;
                int center=left?74:586,n=levels.shown(i);
                float power=n/100f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xff09212a);
                c.drawRoundRect(center-73,y[i]-40,center+73,y[i]+40,18,18,paint);
                paint.setColor(Color.WHITE);
                paint.setTextSize(24);
                c.drawText(NAMES[i],center,y[i]-7,paint);
                paint.setTextSize(34);
                paint.setColor(n==0?0xff91a9b1:0xff69ff8c);
                c.drawText(n+"%",center,y[i]+30,paint);
                if(n==0){
                    paint.setColor(0xd0001017);
                    c.drawRect(left?150:390,y[i]-45,left?270:510,y[i]+45,paint);
                    c.drawCircle(x[i],y[i],20,paint);
                    continue;
                }
                active=true;
                float phase=animate?(time%1050)/1050f:0.35f;
                paint.setColor(0xff6cffff);
                paint.setAlpha(45+Math.round(180*power*(1-phase)));
                c.drawCircle(x[i],y[i],6+10*power*(1-phase),paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2+power*3);
                int origin=i<4?x[i]:(left?222:438);
                for(int k=0;k<3;k++){
                    float f=(phase+k/3f)%1;
                    float r=19+f*(12+33*power);
                    bounds.set(origin-r,y[i]-r,origin+r,y[i]+r);
                    paint.setColor(0xff80ff95);
                    paint.setAlpha(Math.round((1-f)*(60+195*power)));
                    c.drawArc(bounds,left?130:-50,100,false,paint);
                }
            }
            c.restore();
            if(active&&animate)postInvalidateDelayed(33);
        }
    }
}
