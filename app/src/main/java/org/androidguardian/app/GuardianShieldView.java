package org.androidguardian.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;

/** Decorative only. The shield does not indicate service health. */
final class GuardianShieldView extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path crest=new Path(),bolt=new Path();
    private final Rect visible=new Rect();
    private final Shader halo,metal,glass,flash;
    private final int accent,cold;
    private final SharedPreferences prefs;
    private final String pause,resume;
    private boolean motion;
    private long elapsed,since=-1;

    GuardianShieldView(Context c,boolean violet,boolean black,String pause,String resume){
        super(c);
        this.pause=pause;this.resume=resume;
        prefs=c.getSharedPreferences("guardian_ui",Context.MODE_PRIVATE);
        motion=prefs.getBoolean("shield_motion",true);
        accent=violet?0xffceb1ff:0xff65ffc2;
        cold=violet?0xff86cbff:0xff7deaff;
        int dark=violet?0xff291750:black?0xff021611:0xff07322d;
        halo=new RadialGradient(0,0,99,new int[]{accent,accent&0xffffff|0x44000000,accent&0xffffff},null,Shader.TileMode.CLAMP);
        metal=new LinearGradient(-40,-60,48,58,new int[]{Color.WHITE,accent,dark,accent,Color.WHITE},
                new float[]{0,.23f,.54f,.85f,1},Shader.TileMode.CLAMP);
        glass=new LinearGradient(-33,-52,38,42,new int[]{accent,dark,0xff071321,dark},null,Shader.TileMode.CLAMP);
        flash=new LinearGradient(-12,0,12,0,new int[]{0x00ffffff,0x65ffffff,0x00ffffff},null,Shader.TileMode.CLAMP);
        crest.moveTo(0,-65);crest.quadTo(25,-50,53,-46);
        crest.cubicTo(52,9,46,42,0,67);crest.cubicTo(-46,42,-52,9,-53,-46);
        crest.quadTo(-25,-50,0,-65);crest.close();
        bolt.moveTo(13,-40);bolt.lineTo(-23,5);bolt.lineTo(-4,5);bolt.lineTo(-13,39);
        bolt.lineTo(23,-8);bolt.lineTo(5,-8);bolt.close();
        ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
        setFocusable(true);
        setOnClickListener(v->{
            stopClock();
            motion=!motion;
            prefs.edit().putBoolean("shield_motion",motion).apply();
            describe();invalidate();
        });
        describe();
    }
    private Bitmap art;
    private Rect source;
    private int shine;
    private final RectF dest=new RectF();
    void artwork(Bitmap image,Rect region,int tint){
        art=image;source=region;shine=tint;requestLayout();
    }
    @Override protected void onMeasure(int w,int h){
        if(art==null){super.onMeasure(w,h);return;}
        int width=MeasureSpec.getSize(w);
        setMeasuredDimension(width,resolveSize(Math.round(width*source.height()/(float)source.width()),h));
    }
    private void describe(){setContentDescription(motion?pause:resume);}
    @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
    private void stopClock(){
        if(since>=0)elapsed=(elapsed+SystemClock.uptimeMillis()-since)%24000L;
        since=-1;
    }
    @Override public void onVisibilityAggregated(boolean shown){
        super.onVisibilityAggregated(shown);
        if(shown)invalidate();else stopClock();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus)invalidate();else stopClock();
    }
    private final android.view.ViewTreeObserver.OnScrollChangedListener scrollListener=()->{
        if(motion&&since<0&&hasWindowFocus()&&getLocalVisibleRect(visible))invalidate();
    };
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        getViewTreeObserver().addOnScrollChangedListener(scrollListener);
    }
    @Override protected void onDetachedFromWindow(){
        getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
        stopClock();super.onDetachedFromWindow();
    }
    private void line(int color,float width,int alpha){
        ink.setShader(null);ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(width);ink.setColor(color);ink.setAlpha(alpha);
    }
    private void fill(Shader shader,int alpha){
        ink.setStyle(Paint.Style.FILL);ink.setShader(shader);ink.setAlpha(alpha);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        boolean run=motion&&hasWindowFocus()&&isShown()&&ValueAnimator.areAnimatorsEnabled()&&getLocalVisibleRect(visible);
        long now=SystemClock.uptimeMillis();
        if(!run)stopClock();else if(since<0)since=now;
        float t=((elapsed+(since<0?0:now-since))%24000L)/1000f;
        float pulse=.5f+.5f*(float)Math.sin(t*Math.PI/2);
        if(art!=null){
            dest.set(0,0,getWidth(),getHeight());
            ink.setShader(null);ink.setAlpha(255);ink.setFilterBitmap(true);
            c.drawBitmap(art,source,dest,ink);
            float mid=getWidth()/2f,cy=getHeight()/2f;
            float radius=getHeight()*.46f;
            c.save();c.rotate(-22,mid,cy);
            for(int i=0;i<2;i++){
                double angle=t*Math.PI/4+i*Math.PI;
                float x=mid+(float)Math.cos(angle)*radius*1.32f;
                float y=cy+(float)Math.sin(angle)*radius*.46f;
                ink.setStyle(Paint.Style.FILL);ink.setColor(shine);
                ink.setAlpha(60);c.drawCircle(x,y,radius*(.063f+.017f*pulse),ink);
                ink.setColor(Color.WHITE);c.drawCircle(x,y,radius*.022f,ink);
                line(shine,radius*.008f,180);c.drawLine(x-radius*.06f,y,x+radius*.06f,y,ink);
                c.drawLine(x,y-radius*.06f,x,y+radius*.06f,ink);
            }
            c.restore();
            if(run)postInvalidateDelayed(33);
            return;
        }
        c.save();
        c.translate(getWidth()/2f,getHeight()/2f);
        float scale=Math.min(getWidth()/244f,getHeight()/206f);
        c.scale(scale,scale);
        fill(halo,(int)(130+70*pulse));c.drawCircle(0,0,99,ink);
        line(accent,1,80);c.drawCircle(0,0,88,ink);
        line(cold,.8f,85);c.drawCircle(0,0,78,ink);
        c.save();c.rotate(t*15);
        for(int i=0;i<60;i++){
            line(i%5==0?accent:cold,i%5==0?1.6f:1,i%5==0?165:66);
            c.drawLine(0,-92,0,i%5==0?-97:-94,ink);
            c.rotate(6);
        }
        c.restore();
        for(int i=0;i<2;i++){
            int hue=i==0?accent:cold;
            c.save();c.rotate((i==0?-25:25)+(i==0?1:-1)*5*pulse);
            line(hue,1.2f,110);c.drawOval(-109,-37,109,37,ink);
            double angle=Math.toRadians(i==0?t*45+20:160-t*60);
            float x=109*(float)Math.cos(angle),y=37*(float)Math.sin(angle);
            ink.setStyle(Paint.Style.FILL);ink.setAlpha(55);c.drawCircle(x,y,7,ink);
            ink.setAlpha(255);c.drawCircle(x,y,3,ink);
            c.restore();
            line(hue,2.5f,235);c.drawArc(-88,-88,88,88,t*45+i*180,64,false,ink);
        }
        line(accent,7,44);c.drawPath(crest,ink);
        fill(metal,255);c.drawPath(crest,ink);
        c.save();c.scale(.9f,.9f);fill(glass,255);c.drawPath(crest,ink);
        line(accent,1.5f,215);c.drawPath(crest,ink);
        c.clipPath(crest);
        ink.setStyle(Paint.Style.FILL);ink.setColor(0x17ffffff);c.drawRect(-56,-66,0,70,ink);
        c.rotate(22);c.translate((t%6f)*38-114,0);
        fill(flash,230);c.drawRect(-13,-100,13,100,ink);c.restore();
        line(accent,6,(int)(45+45*pulse));c.drawPath(bolt,ink);
        fill(metal,255);c.drawPath(bolt,ink);
        line(Color.WHITE,1,205);c.drawPath(bolt,ink);
        c.restore();
        if(run)postInvalidateDelayed(33);
    }
}