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
    private final boolean[] linked=new boolean[3];
    private final SharedPreferences prefs;
    private final LinearLayout content;
    private final Button[] tabs=new Button[3];
    private final String[] styles={"Grafite","Vidro","Escala"};
    private Diagram diagram;
    private final View[] meters=new View[3];
    private Button mute;
    private int mode;
    private boolean narrow;

    AutoCarCabin(Context c){
        super(c);
        setOrientation(VERTICAL);
        prefs=c.getSharedPreferences("autocar_cabin_visual",Context.MODE_PRIVATE);
        for(int i=0;i<6;i++)levels.set(i,prefs.getInt("speaker"+i,levels.stored(i)),false);
        for(int p=0;p<3;p++)linked[p]=prefs.getBoolean("pair"+p,false);
        levels.muted=prefs.getBoolean("muted",false);
        setPadding(dp(5),dp(8),dp(5),dp(8));
        label(this,"AutoCar 3D",22,0xff64f9b0).setGravity(Gravity.START);
        label(this,"Simulação visual • Os ajustes não alteram o som da central.",13,0xffc7dade).setGravity(Gravity.START);
        LinearLayout selector=row(this);
        for(int i=0;i<3;i++){
            final int index=i;
            tabs[i]=button(selector,(i+1)+" · "+styles[i],v->{
                if(index==mode)return;
                build(index);
                save();
            });
            tabs[i].setContentDescription("Painel "+(i+1)+" • "+styles[i]);
        }
        content=column();
        addView(content,-1,-2);
        build(prefs.getInt("layout",0));
    }
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(getContext());l.setOrientation(VERTICAL);return l;
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(getContext());l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBaselineAligned(false);parent.addView(l,-1,-2);return l;
    }
    private TextView label(LinearLayout parent,String text,int size,int color){
        TextView t=new TextView(getContext());t.setText(text);t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD);t.setTextSize(size);t.setGravity(Gravity.CENTER);
        t.setPadding(0,dp(3),0,dp(3));parent.addView(t,-1,-2);return t;
    }
    private GradientDrawable glass(int top,int bottom,int line,int radius){
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
        bg.setCornerRadius(dp(radius));bg.setStroke(dp(1),line);return bg;
    }
    private void style(Button b,boolean bright){
        b.setBackgroundTintList(null);
        GradientDrawable bg=bright?glass(0xff32658d,0xff204668,0xff689ac0,7):
            glass(0xff182939,0xff0d1925,0xff263b50,7);
        b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x554ebaff),bg,null));
        b.setTextColor(bright?Color.WHITE:0xffc2d7eb);
    }
    private Button button(LinearLayout parent,String text,OnClickListener action){
        Button b=new Button(getContext());b.setText(text);b.setAllCaps(false);b.setTextSize(12);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setPadding(dp(1),0,dp(1),0);
        b.setOnClickListener(action);style(b,false);
        LayoutParams lp=new LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(5),dp(2),dp(5));
        parent.addView(b,lp);return b;
    }
    private void build(int choice){
        levels.selectLayout(choice);mode=levels.layout();
        narrow=getResources().getConfiguration().screenWidthDp<350 ||
                getResources().getConfiguration().fontScale>1.14f;
        content.removeAllViews();
        for(int i=0;i<3;i++){tabs[i].setSelected(mode==i);style(tabs[i],mode==i);}
        setBackground(glass(mode==0?0xff030405:mode==1?0xff0a3235:0xff101d29,
            mode==1?0xff0d202c:0xff060b12,0xff233d46,18));
        diagram=new Diagram(getContext());content.addView(diagram,-1,-2);
        LinearLayout host=content;
        if(mode==0){
            LinearLayout header=row(content);
            label(header,"Controle de volume",14,Color.WHITE).setLayoutParams(new LayoutParams(0,-2,1));
            sync(header,-1);
            if(narrow){
                HorizontalScrollView scroller=new HorizontalScrollView(getContext());
                scroller.setFillViewport(true);content.addView(scroller,-1,-2);
                host=new LinearLayout(getContext());host.setBaselineAligned(false);
                scroller.addView(host,-2,-2);
            }else host=row(content);
        }
        for(int pair=0;pair<3;pair++){
            LinearLayout box=column();
            box.setBackground(mode==0?glass(0xff101d2a,0xff040c15,0xff263749,10):
                mode==1?glass(0xff152b40,0xff07131e,0xff406784,14):glass(0xff142233,0xff060f19,0xff38526a,14));
            LayoutParams lp=mode==0?(narrow?new LayoutParams(dp(148),-2):new LayoutParams(0,-2,1)):new LayoutParams(-1,-2);
            lp.setMargins(dp(2),dp(5),dp(2),dp(4));host.addView(box,lp);
            LinearLayout header=row(box);
            if(mode==1)header.setBackground(glass(0xff254864,0xff172b40,0xff406582,12));
            TextView title=label(header,PAIRS[pair],mode==0?12:15,Color.WHITE);
            title.setLayoutParams(new LayoutParams(0,-2,1));
            if(mode==0)title.setMinLines(2);else sync(header,pair);
            meters[pair]=new LevelBars(pair);
            box.addView(meters[pair],-1,dp(mode==0?44:36));
            LinearLayout line=row(box);
            channel(line,pair*2);
            View divider=new View(getContext());divider.setBackgroundColor(0x355dbbdc);
            line.addView(divider,dp(1),dp(mode==0?115:80));
            channel(line,pair*2+1);
        }
        LinearLayout actions=row(content);
        mute=button(actions,"Silenciar",v->{levels.muted=!levels.muted;update();});
        style(button(actions,"Equilibrar",v->{levels.balance();update();}),true);
        button(actions,"Restaurar",v->{
            levels.reset();java.util.Arrays.fill(linked,false);build(mode);save();
        });
        render();
    }
    private void sync(LinearLayout header,int pair){
        CheckBox b=new CheckBox(getContext());
        b.setText("Sincronizar");b.setTextSize(12);b.setTextColor(0xffdcf6ff);
        b.setButtonTintList(ColorStateList.valueOf(0xff7eeaff));b.setMinHeight(dp(48));
        b.setContentDescription(pair<0?"Sincronizar os dois lados de cada par":"Sincronizar "+PAIRS[pair]);
        b.setChecked(pair<0?linked[0]&&linked[1]&&linked[2]:linked[pair]);
        if(pair<0&&!b.isChecked()&&(linked[0]||linked[1]||linked[2]))b.setText("Sincronizar\n(parcial)");
        header.addView(b,-2,-2);
        b.setOnCheckedChangeListener((v,on)->{
            b.setText("Sincronizar");
            for(int i=0;i<3;i++)if(pair<0||pair==i){
                linked[i]=on;if(on)levels.link(i);
            }
            update();
        });
    }
    /** The two bars show the selected levels of this pair, not live audio. */
    private final class LevelBars extends View {
        private final int pair;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        LevelBars(int pair){
            super(AutoCarCabin.this.getContext());
            this.pair=pair;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(h>0)paint.setShader(new LinearGradient(0,0,0,h,
                new int[]{0xffecf7ff,0xff81c6fe,0xff245176},null,Shader.TileMode.CLAMP));
        }
        @Override protected void onDraw(Canvas c){
            float half=getWidth()/2f, floor=getHeight()-dp(3);
            float usable=floor-dp(3);
            for(int side=0;side<2;side++){
                float height=usable*levels.shown(2*pair+side)/100f;
                float start=side*half+dp(3),end=(side+1)*half-dp(3);
                paint.setAlpha(34);
                c.drawRoundRect(start,dp(3),end,floor,dp(2),dp(2),paint);
                if(height<=0)continue;
                paint.setAlpha(255);
                c.drawRoundRect(start,floor-height,end,floor,dp(2),dp(2),paint);
            }
        }
    }
    private void channel(LinearLayout parent,int index){
        LinearLayout cell=column();parent.addView(cell,new LayoutParams(0,-2,1));
        boolean side=mode==2&&!narrow;
        if(!side&&mode!=0){
            TextView title=label(cell,NAMES[index],mode==0?10:13,0xffeffaff);
            if(mode==0)title.setMinLines(2);
        }
        LinearLayout line=row(cell);
        if(side)label(line,NAMES[index],12,Color.WHITE).setLayoutParams(new LayoutParams(0,-2,1));
        int length=dp(mode==0?178:mode==1?124:146);
        FrameLayout frame=new FrameLayout(getContext()){
            private final Paint ticks=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void dispatchDraw(Canvas c){
                if(mode==2){
                    ticks.setColor(0xff89a5b7);ticks.setStrokeWidth(dp(1));
                    float mid=getWidth()/2f;
                    for(int i=0;i<=10;i++){
                        float y=dp(16)+(getHeight()-dp(32))*i/10f;
                        float end=dp(i%5==0?20:16);
                        c.drawLine(mid-end,y,mid-dp(9),y,ticks);
                        c.drawLine(mid+dp(9),y,mid+end,y,ticks);
                    }
                }
                super.dispatchDraw(c);
            }
            @Override public boolean dispatchTouchEvent(MotionEvent event){
                int action=event.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN)getParent().requestDisallowInterceptTouchEvent(true);
                boolean handled=super.dispatchTouchEvent(event);
                if(!handled||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)
                    getParent().requestDisallowInterceptTouchEvent(false);
                return handled;
            }
        };
        line.addView(frame,side?new LayoutParams(dp(50),length):new LayoutParams(0,length,1));
        SeekBar bar=sliders[index]=new SeekBar(getContext());
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);bar.setRotation(-90);bar.setMax(100);bar.setKeyProgressIncrement(5);
        bar.setContentDescription(PAIRS[index/2]+" • "+NAMES[index]);
        // Rotation places the minimum at the bottom and the silver reflection across the thumb.
        GradientDrawable rail=new GradientDrawable();
        rail.setColor(0xff182635);rail.setCornerRadius(dp(1));
        GradientDrawable blue=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xff339cf3,0xff66caff});
        blue.setCornerRadius(dp(1));
        android.graphics.drawable.LayerDrawable track=new android.graphics.drawable.LayerDrawable(
            new android.graphics.drawable.Drawable[]{rail,new android.graphics.drawable.ClipDrawable(
                blue,Gravity.LEFT,android.graphics.drawable.ClipDrawable.HORIZONTAL)});
        track.setId(0,android.R.id.background);track.setId(1,android.R.id.progress);
        for(int layer=0;layer<2;layer++){
            track.setLayerHeight(layer,dp(2));
            track.setLayerGravity(layer,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);
        }
        bar.setProgressTintList(null);bar.setProgressBackgroundTintList(null);
        bar.setProgressDrawable(track);bar.setSplitTrack(false);
        GradientDrawable metal=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xff849bab,0xffeaf6ff,0xff9aaaba,0xffffffff,0xffa3bacd});
        metal.setSize(dp(21),dp(19));metal.setCornerRadius(dp(5));
        metal.setStroke(dp(1),0xffa9dcff);
        bar.setThumbTintList(null);bar.setThumb(metal);bar.setThumbOffset(dp(10));
        bar.setPadding(dp(16),0,dp(16),0);
        frame.addView(bar,new FrameLayout.LayoutParams(length,dp(48),Gravity.CENTER));
        if(mode==2){
            LinearLayout steps=column();line.addView(steps,dp(48),length);
            for(int delta:new int[]{5,-5}){
                Button b=button(steps,delta>0?"+":"−",v->set(index,levels.shown(index)+delta));
                b.setLayoutParams(new LayoutParams(-1,0,1));b.setTextSize(22);b.setTextColor(0xff85caff);
                b.setContentDescription((delta>0?"Aumentar ":"Diminuir ")+NAMES[index]+" em cinco pontos");
            }
        }
        if(mode==0)label(cell,NAMES[index],10,0xffeffaff).setMinLines(2);
        numbers[index]=label(cell,"",14,mode==0?0xff60f8b1:0xff83e9ff);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){
                if(user)set(index,value);
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){save();}
        });
    }
    private void set(int index,int value){
        levels.set(index,value,linked[index/2]);render();
        if(!sliders[index].isPressed())save();
    }
    private void render(){
        for(int i=0;i<6;i++){
            int value=levels.shown(i);
            sliders[i].setProgress(value);
            numbers[i].setText(value+"%");sliders[i].setStateDescription(value+"%");
        }
        for(View meter:meters)meter.invalidate();
        mute.setText(levels.muted?"Reativar":"Silenciar");diagram.invalidate();
    }
    private void update(){render();save();}
    void save(){
        SharedPreferences.Editor e=prefs.edit().putInt("layout",mode).putBoolean("muted",levels.muted);
        for(int i=0;i<6;i++)e.putInt("speaker"+i,levels.stored(i));
        for(int i=0;i<3;i++)e.putBoolean("pair"+i,linked[i]);
        e.apply();
    }
    private final class Diagram extends View {
        private final Bitmap car;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final RectF frame=new RectF(150,0,510,343);
        private final RectF bounds=new RectF();
        private final int[] x={204,456,204,456,296,364},y={82,82,190,190,284,284};
        Diagram(Context c){
            super(c);
            car=BitmapFactory.decodeResource(getResources(),mode==0?R.drawable.cabin_graphite:mode==1?R.drawable.cabin_glass:R.drawable.cabin_scale);
            setContentDescription("Vista superior do carro com seis alto-falantes");
        }
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w);
            setMeasuredDimension(width,Math.round(width*343f/660));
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
                paint.setColor(mode==0?0xff192228:mode==1?0xff284650:0xff2b414e);
                c.drawRoundRect(center-73,y[i]-40,center+73,y[i]+40,18,18,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.8f);paint.setColor(0x778ad8e0);
                c.drawRoundRect(center-73,y[i]-40,center+73,y[i]+40,18,18,paint);
                paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
                paint.setTextSize(24);
                c.drawText(NAMES[i],center,y[i]-7,paint);
                paint.setTextSize(34);
                paint.setColor(n==0?0xff91a9b1:0xff60f8b1);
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
