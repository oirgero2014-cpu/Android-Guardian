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
    private Button mute;
    private int mode;
    private boolean narrow;
    private TextView description, gainInfo;
    private Button booster, editDiagram;
    private boolean editing = true;
    private static final String IDLE = "Ganho desligado. Ative o Booster para ajustar os canais disponíveis no Android.";
    private static final String EDIT = "Editor do diagrama • Valores visuais salvos neste aparelho, sem efeito no áudio.";
    private boolean boosting;
    private boolean stereo;
    private int gainLeft, gainRight;
    private java.util.function.BiConsumer<Integer,Integer> changeGain;

    void bindBooster(Runnable toggle, java.util.function.BiConsumer<Integer,Integer> adjust){
        changeGain=adjust;
        editing=false;
        editDiagram.setVisibility(VISIBLE);
        description.setText(IDLE);
        build(mode);
        booster.setVisibility(VISIBLE);
        booster.setOnClickListener(v->toggle.run());
    }
    void showBooster(boolean active, boolean independent, int left, int right, boolean available, boolean pending, CharSequence status){
        if(changeGain==null)return;
        boolean newStereo=active&&independent;
        boolean switching=active!=boosting||stereo!=newStereo;
        boosting=active;
        stereo=newStereo;
        gainLeft=active?left:0;gainRight=active?right:0;
        booster.setEnabled(available||active);
        booster.setText(pending?"Cancelar ativação":active?"Desligar Booster":"Ativar Volume Booster");
        gainInfo.setText(status);
        gainInfo.setVisibility(active||!available||status.length()>0?VISIBLE:GONE);
        if(switching){
            editing=false;
            editDiagram.setVisibility(active?GONE:VISIBLE);
            editDiagram.setText("Editar diagrama");
            description.setText(active?(stereo?"Booster estéreo • Os três controles de cada lado ajustam o mesmo canal E ou D. A central distribui o som; não há ajuste físico por porta."
                :"Booster ligado • Todos os controles ajustam o mesmo ganho. Não há ajuste físico por porta."):IDLE);
            build(mode);
        }else if(active)render();
    }
    private int displayed(int i){return boosting?(i%2==0?gainLeft:gainRight):editing?levels.shown(i):0;}

    AutoCarCabin(Context c){
        super(c);
        setOrientation(VERTICAL);
        prefs=c.getSharedPreferences("autocar_cabin_visual",Context.MODE_PRIVATE);
        for(int i=0;i<6;i++)levels.set(i,prefs.getInt("speaker"+i,levels.stored(i)),false);
        for(int p=0;p<3;p++)linked[p]=prefs.getBoolean("pair"+p,false);
        levels.muted=prefs.getBoolean("muted",false);
        setPadding(dp(5),dp(8),dp(5),dp(8));
        label(this,"AutoCar 3D",22,0xff64f9b0).setGravity(Gravity.START);
        description=label(this,EDIT,13,0xffc7dade);
        description.setGravity(Gravity.START);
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
        booster=button(row(this),"Ativar Volume Booster",v->{});
        booster.setVisibility(GONE);
        editDiagram=button(row(this),"Editar diagrama",v->{
            editing=!editing;
            description.setText(editing?EDIT:IDLE);
            editDiagram.setText(editing?"Fechar editor":"Editar diagrama");
            build(mode);
        });
        editDiagram.setVisibility(GONE);
        gainInfo=label(this,"",13,0xffffd18a);
        gainInfo.setVisibility(GONE);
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
        GradientDrawable bg=bright?glass(0xff27866f,0xff09483c,0xff70edcc,10):
            glass(0xff3d505d,0xff101821,0xff59727e,10);
        b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x555effc9),bg,null));
        b.setTextColor(Color.WHITE);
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
        if(!boosting&&!editing)return;
        LinearLayout host=content;
        if(mode==0){
            LinearLayout header=row(content);
            label(header,boosting?(stereo?"Ganho E/D":"Ganho conjunto"):"Níveis do diagrama",14,Color.WHITE).setLayoutParams(new LayoutParams(0,-2,1));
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
            box.setBackground(mode==0?glass(0xff2b3239,0xff101418,0xff424d56,10):
                mode==1?glass(0xff23444c,0xff1c2b3a,0xff557782,14):glass(0xff354552,0xff1d2a39,0xff567385,14));
            LayoutParams lp=mode==0?(narrow?new LayoutParams(dp(148),-2):new LayoutParams(0,-2,1)):new LayoutParams(-1,-2);
            lp.setMargins(dp(2),dp(5),dp(2),dp(4));host.addView(box,lp);
            LinearLayout header=row(box);
            if(mode==1)header.setBackground(glass(0xff486573,0xff364854,0xff5a7884,12));
            TextView title=label(header,PAIRS[pair],mode==0?12:15,Color.WHITE);
            title.setLayoutParams(new LayoutParams(0,-2,1));
            if(mode==0)title.setMinLines(2);else sync(header,pair);
            LinearLayout line=row(box);
            channel(line,pair*2);
            View divider=new View(getContext());divider.setBackgroundColor(0x355dbbdc);
            line.addView(divider,dp(1),dp(mode==0?115:80));
            channel(line,pair*2+1);
        }
        LinearLayout actions=row(content);
        if(boosting){
            mute=null;
            style(button(actions,"Zerar ganho extra",v->changeGain.accept(-1,0)),true);
            render();return;
        }
        mute=button(actions,"Silenciar",v->{levels.muted=!levels.muted;update();});
        style(button(actions,"Equilibrar",v->{levels.balance();update();}),true);
        button(actions,"Restaurar",v->{
            levels.reset();java.util.Arrays.fill(linked,false);build(mode);save();
        });
        render();
    }
    private void sync(LinearLayout header,int pair){
        if(boosting)return;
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
    private void channel(LinearLayout parent,int index){
        LinearLayout cell=column();parent.addView(cell,new LayoutParams(0,-2,1));
        boolean side=mode==2&&!narrow;
        if(!side){
            TextView title=label(cell,NAMES[index],mode==0?10:13,0xffeffaff);
            if(mode==0)title.setMinLines(2);
        }
        LinearLayout line=row(cell);
        if(side)label(line,NAMES[index],12,Color.WHITE).setLayoutParams(new LayoutParams(0,-2,1));
        int length=dp(mode==0?146:mode==1?86:108);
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
        bar.setRotation(-90);bar.setMax(100);bar.setKeyProgressIncrement(5);
        bar.setContentDescription(boosting?(stereo?"Ganho do canal "+(index%2==0?"esquerdo":"direito")+" • ":"Ganho conjunto • ")+NAMES[index]:PAIRS[index/2]+" • "+NAMES[index]);
        bar.setProgressTintList(ColorStateList.valueOf(0xff49cbff));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff06131d));
        GradientDrawable metal=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xff76818e,0xffe1eaf4,0xff909aa6,0xffffffff,0xff606c7c});
        metal.setSize(dp(mode==0?18:14),dp(mode==0?23:28));metal.setCornerRadius(dp(6));
        metal.setStroke(dp(1),0xffd7e4e9);bar.setThumb(metal);bar.setThumbTintList(null);
        frame.addView(bar,new FrameLayout.LayoutParams(length,dp(44),Gravity.CENTER));
        if(mode==2){
            LinearLayout steps=column();line.addView(steps,dp(48),length);
            for(int delta:new int[]{5,-5}){
                Button b=button(steps,delta>0?"+":"−",v->set(index,displayed(index)+delta));
                b.setLayoutParams(new LayoutParams(-1,0,1));b.setTextSize(18);
                b.setContentDescription((delta>0?"Aumentar ":"Diminuir ")+NAMES[index]+" em cinco pontos");
            }
        }
        numbers[index]=label(cell,"",14,mode==0?Color.WHITE:0xff83e9ff);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int value,boolean user){
                if(user)set(index,value);
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){save();}
        });
    }
    private void set(int index,int value){
        if(boosting){changeGain.accept(index,Math.max(0,Math.min(100,value)));return;}
        levels.set(index,value,linked[index/2]);render();
        if(!sliders[index].isPressed())save();
    }
    private void render(){
        if(!boosting&&!editing){ diagram.invalidate(); return; }
        for(int i=0;i<6;i++){
            int value=displayed(i);
            sliders[i].setProgress(value);
            numbers[i].setText(value+"%");sliders[i].setStateDescription(value+"%"+(boosting?" de ganho solicitado":""));
        }
        if(mute!=null)mute.setText(levels.muted?"Reativar":"Silenciar");diagram.invalidate();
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
                int center=left?74:586,n=displayed(i);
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
                c.drawText(boosting||editing?n+"%":"—",center,y[i]+30,paint);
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
