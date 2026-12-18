package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.animation.ValueAnimator;

/** Animated foreground indicator, not an extra polling loop. */
final class WatchRadar extends View {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mint,cyan,muted,theme;
    private boolean running;
    private final ValueAnimator sweep=ValueAnimator.ofFloat(0,360);
    private float angle;
    WatchRadar(Context ctx,int mint,int cyan,int muted,int theme){
        super(ctx);this.mint=mint;this.cyan=cyan;this.muted=muted;this.theme=theme;
        sweep.setDuration(5200);sweep.setRepeatCount(ValueAnimator.INFINITE);
        sweep.setInterpolator(new android.view.animation.LinearInterpolator());
        sweep.addUpdateListener(v->{angle=(Float)v.getAnimatedValue();invalidate();});
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void state(boolean value){if(running!=value){running=value;invalidate();}sync();}
    private void sync(){
        if(sweep==null)return;
        if(running&&isShown()&&hasWindowFocus()&&ValueAnimator.areAnimatorsEnabled()&&getGlobalVisibleRect(new Rect())){
            if(!sweep.isStarted())sweep.start();
        }else sweep.cancel();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);sync();}
    @Override protected void onDetachedFromWindow(){sweep.cancel();super.onDetachedFromWindow();}
    private void drawGlobe(Canvas c){
        final float x=80,y=46,r=22;
        pen.setStyle(Paint.Style.FILL);
        pen.setShader(new RadialGradient(x-7,y-8,32,new int[]{0xff163e35,0xff071b20},null,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,pen);pen.setShader(null);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1);pen.setColor(cyan);pen.setAlpha(150);
        c.drawCircle(x,y,r,pen);
        for(int i=-1;i<=1;i++){
            float dy=i*10f,w=(float)Math.sqrt(r*r-dy*dy);
            c.drawLine(x-w,y+dy,x+w,y+dy,pen);
        }
        for(int i=0;i<6;i++){
            float w=Math.abs((float)Math.cos(Math.toRadians(angle+i*30)))*r;
            c.drawOval(x-w,y-r,x+w,y+r,pen);
        }
        pen.setAlpha(255);pen.setColor(mint);pen.setStrokeWidth(1.6f);c.drawCircle(x,y,r,pen);
    }
    @Override protected void onDraw(Canvas c){
        float scale=Math.min(getWidth(),getHeight())/160f;
        c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);c.translate(-80,-80);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1);pen.setColor(cyan);pen.setAlpha(64);
        for(int r=24;r<=72;r+=16)c.drawCircle(80,80,r,pen);
        for(int i=0;i<72;i++){c.drawLine(80,17,80,i%9==0?30:20,pen);c.rotate(5,80,80);}
        pen.setStrokeWidth(2);pen.setColor(mint);c.drawCircle(80,80,65,pen);
        if(theme>=0){
            pen.setStrokeWidth(theme==1?8:3);pen.setShader(new SweepGradient(80,80,new int[]{mint,cyan,theme==1?0xffe8f3ff:mint,cyan,mint},null));
            c.drawCircle(80,80,76,pen);pen.setShader(null);
            pen.setColor(cyan);pen.setStrokeWidth(1);c.drawCircle(80,80,70,pen);
        }
        c.save();c.rotate(angle,80,80);
        for(int i=0;i<4;i++){
            pen.setColor(i%2==0?cyan:mint);pen.setStrokeWidth(4);
            c.drawArc(7,7,153,153,5,54,false,pen);c.rotate(90,80,80);
        }
        if(running){pen.setStyle(Paint.Style.FILL);pen.setColor(mint);pen.setAlpha(34);c.drawArc(16,16,144,144,-90,46,true,pen);
            pen.setColor(mint);pen.setStrokeWidth(1.6f);c.drawLine(80,80,125,35,pen);}
        c.restore();drawGlobe(c);pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);
        pen.setColor(muted);pen.setTextSize(10);pen.setFakeBoldText(false);c.drawText("STATUS",80,78,pen);
        pen.setColor(running?mint:muted);pen.setTextSize(11);pen.setFakeBoldText(true);c.drawText(running?"MONITORANDO":"PARADO",80,94,pen);
        c.restore();
    }
}
