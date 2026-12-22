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
    private void drawShield(Canvas c){
        // The shield is fixed at the center; only the surrounding radar rotates.
        Path shield=new Path();
        shield.moveTo(80,39);shield.cubicTo(92,47,104,49,115,51);
        shield.lineTo(113,79);shield.cubicTo(111,98,98,112,80,122);
        shield.cubicTo(62,112,49,98,47,79);shield.lineTo(45,51);
        shield.cubicTo(56,49,68,47,80,39);shield.close();
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setColor(mint);pen.setStrokeWidth(6);pen.setAlpha(45);c.drawPath(shield,pen);
        pen.setAlpha(255);pen.setStrokeWidth(2);
        pen.setShader(new LinearGradient(46,39,114,122,new int[]{0xffa5f9cc,mint,0xff0a5b49},null,Shader.TileMode.CLAMP));
        c.drawPath(shield,pen);pen.setShader(null);
        pen.setStyle(Paint.Style.FILL);
        pen.setShader(new LinearGradient(50,44,111,120,new int[]{0xff376f63,0xff0d3c35,0xff041b20},null,Shader.TileMode.CLAMP));
        c.drawPath(shield,pen);pen.setShader(null);
        pen.setStyle(Paint.Style.STROKE);pen.setColor(mint);pen.setStrokeWidth(1.6f);c.drawPath(shield,pen);
        c.save();c.clipPath(shield);
        Path glint=new Path();glint.moveTo(43,43);glint.lineTo(116,43);glint.lineTo(51,103);glint.close();
        pen.setStyle(Paint.Style.FILL);pen.setColor(Color.WHITE);pen.setAlpha(21);c.drawPath(glint,pen);
        c.restore();
        pen.setAlpha(255);pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);
        pen.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));pen.setTextSize(43);pen.setColor(running?0xffadffce:0xffb9cbc5);
        c.drawText("A",80,94,pen);
        pen.setTypeface(Typeface.DEFAULT);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float scale=Math.min(getWidth(),getHeight())/160f;
        if(scale<=0)return;
        c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);c.translate(-80,-80);
        pen.setAlpha(255);pen.setStyle(Paint.Style.FILL);
        pen.setShader(new RadialGradient(80,80,76,new int[]{0xff174c3c,0xff07272b,0xff06191f},null,Shader.TileMode.CLAMP));
        c.drawCircle(80,80,74,pen);pen.setShader(null);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(.65f);pen.setColor(cyan);pen.setAlpha(60);
        for(int r=20;r<=60;r+=13)c.drawCircle(80,80,r,pen);
        c.save();
        for(int i=0;i<8;i++){c.drawLine(80,15,80,145,pen);c.rotate(22.5f,80,80);}
        c.restore();
        pen.setAlpha(255);pen.setStrokeWidth(1);pen.setColor(cyan);c.drawCircle(80,80,66,pen);
        pen.setColor(mint);pen.setStrokeWidth(.75f);
        for(int i=0;i<72;i++){c.drawLine(80,13,80,i%9==0?20:16,pen);c.rotate(5,80,80);}
        pen.setStrokeWidth(2.6f);pen.setShader(new SweepGradient(80,80,new int[]{mint,cyan,0xff164a42,mint,cyan,mint},null));
        c.drawCircle(80,80,76,pen);pen.setShader(null);
        pen.setColor(cyan);pen.setStrokeWidth(.75f);c.drawCircle(80,80,72,pen);
        if(running){
            c.save();c.rotate(angle,80,80);
            pen.setStyle(Paint.Style.FILL);pen.setColor(mint);pen.setAlpha(40);
            c.drawArc(15,15,145,145,-90,52,true,pen);
            pen.setAlpha(255);pen.setStrokeWidth(1.2f);c.drawLine(80,80,131,40,pen);
            pen.setShader(new RadialGradient(131,40,5,new int[]{Color.WHITE,mint,mint&0x00ffffff},null,Shader.TileMode.CLAMP));
            c.drawCircle(131,40,5,pen);pen.setShader(null);
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2.4f);pen.setColor(mint);
            c.drawArc(5,5,155,155,-92,30,false,pen);c.drawArc(5,5,155,155,88,38,false,pen);
            c.restore();
        }
        drawShield(c);
        c.restore();
    }
}
