package org.androidguardian.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;

final class BassGlass extends Drawable {
    private final boolean button,green;
    private final float d;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private int alpha=255;
    private Shader base,rim,shine,reflection;
    private BassGlass(View v,boolean button,boolean green){
        this.button=button;this.green=green;
        d=v.getResources().getDisplayMetrics().density;
    }
    static void card(View v,boolean bass){
        v.setBackground(new BassGlass(v,false,bass));
    }
    static void action(Button b,boolean bass){
        float d=b.getResources().getDisplayMetrics().density;
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x445affb2),new BassGlass(b,true,bass),null));
        b.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_enabled},{}},
            new int[]{0xff58fbb4,0xffa5c4bb}));
        b.setTextSize(14);b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(Math.round(50*d));
        b.setPadding(Math.round(12*d),Math.round(9*d),Math.round(12*d),Math.round(9*d));
        b.setElevation(4*d);b.setOutlineAmbientShadowColor(0xff43eaaa);b.setOutlineSpotShadowColor(0xff43eaaa);
    }
    @Override public void getOutline(Outline outline){
        outline.setRoundRect(getBounds(),button?getBounds().height()/2f:22*d);
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        float l=b.left,t=b.top,r=b.right,y=b.bottom;
        base=new LinearGradient(l,t,r,y,button?new int[]{0xff40585c,0xff22373d,0xff20363b}
            :new int[]{0xff20313a,0xff172329,0xff101b20},null,Shader.TileMode.CLAMP);
        rim=new LinearGradient(l,t,r,y,green?new int[]{0xffa6f7da,0xff288d70,0xff86ffcc,0xff297e64,0xff8affd1}
            :new int[]{0xff99b3bc,0xff406060,0xff6adcb6,0xff364950,0xff90abb7},null,Shader.TileMode.CLAMP);
        shine=new LinearGradient(l,t,l,y,new int[]{0x85eaffff,0x19eaffff,0x00ffffff,0x04ffffff,0x60d3f6fa},
            new float[]{0,.2f,.46f,.74f,1},Shader.TileMode.CLAMP);
        reflection=new RadialGradient(green?r:l,green?t:y,b.width()*.65f,0x6032c594,0x0022b690,Shader.TileMode.CLAMP);
    }
    private void layer(Canvas c,Shader shader,float radius,float line,int opacity){
        paint.setShader(shader);paint.setAlpha(alpha*opacity/255);
        paint.setStyle(line>0?Paint.Style.STROKE:Paint.Style.FILL);
        paint.setStrokeWidth(line);
        c.drawRoundRect(box,radius,radius,paint);
    }
    @Override public void draw(Canvas c){
        if(base==null)return;
        box.set(getBounds());box.inset(d,d);
        float radius=button?box.height()/2:22*d;
        layer(c,base,radius,0,255);
        layer(c,reflection,radius,0,button?115:152);
        if(button&&green)layer(c,rim,radius,d*3,55);
        layer(c,rim,radius,1.3f*d,button?230:120);
        box.inset(2*d,2*d);
        layer(c,shine,radius-2*d,0,button?205:45);
    }
    @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

    static final class Slider extends SeekBar {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF track=new RectF();
        private final float d;
        private Shader fill,glow;
        private final Drawable thumb;
        Slider(Context context){
            super(context);
            d=getResources().getDisplayMetrics().density;
            thumb=AudioGlass.silverThumb(d,0xff62ffc0);
            int half=Math.round(10*d);
            thumb.setBounds(-half,-half,half,half);
            setLayoutDirection(LAYOUT_DIRECTION_LTR);
            setPadding(Math.round(14*d),0,Math.round(14*d),0);
            setThumb(null);setBackground(null);
            setMax(25);setProgress(0);setKeyProgressIncrement(1);
            setStateDescription("0%");
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            super.onSizeChanged(w,h,oldW,oldH);
            if(w<=0||h<=0)return;
            fill=new LinearGradient(0,0,w,0,0xff25c798,0xff79ffbe,Shader.TileMode.CLAMP);
            glow=new RadialGradient(0,0,18*d,0x9962ffc0,0x0062ffc0,Shader.TileMode.CLAMP);
        }
        @Override protected synchronized void onDraw(Canvas c){
            float start=getPaddingLeft(),end=getWidth()-getPaddingRight(),y=getHeight()*.4f;
            if(end<=start)return;
            float x=start+(end-start)*getProgress()/getMax();
            p.setShader(null);p.setColor(0xff486165);
            track.set(start-3*d,y-4*d,end+3*d,y+4*d);
            c.drawRoundRect(track,4*d,4*d,p);
            track.inset(d,d);p.setColor(0xff1c3037);c.drawRoundRect(track,3*d,3*d,p);
            if(getProgress()>0){
                track.right=x;p.setShader(fill);c.drawRoundRect(track,3*d,3*d,p);
            }
            p.setShader(null);p.setColor(0xff819c9f);p.setStrokeWidth(d);
            for(int i=0;i<=10;i++){
                if(i==5)continue;
                float xx=start+(end-start)*i/10;
                c.drawLine(xx,y+10*d,xx,y+(i%5==0?17:15)*d,p);
            }
            p.setTextSize(11*getResources().getDisplayMetrics().scaledDensity);
            p.setTextAlign(Paint.Align.CENTER);p.setColor(0xffc3e5de);
            c.drawText(getProgress()+"%",getWidth()/2f,y+21*d,p);
            c.save();c.translate(x,y);
            p.setShader(glow);p.setAlpha(isEnabled()?255:95);c.drawCircle(0,0,18*d,p);
            if(isPressed())c.scale(1.15f,1.15f);
            thumb.setAlpha(isEnabled()?255:180);
            thumb.draw(c);
            c.restore();
        }
    }
}