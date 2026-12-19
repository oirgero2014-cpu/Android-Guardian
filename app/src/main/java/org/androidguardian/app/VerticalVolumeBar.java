package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.SeekBar;
import java.util.function.IntConsumer;

/** A native accessible range with a vertical touch axis. Commit gain on release. */
final class VerticalVolumeBar extends SeekBar {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float unit;
    private final IntConsumer commit;
    private final boolean deferred;
    private final RectF thumb=new RectF();
    private boolean dragging;
    private Shader metal;

    VerticalVolumeBar(Context c,String label,boolean deferred,IntConsumer commit){
        super(c);
        unit=getResources().getDisplayMetrics().density;
        this.commit=commit;
        this.deferred=deferred;
        setMax(100);setPadding(0,0,0,0);
        setContentDescription(label);setSaveEnabled(false);
        setBackground(null);setThumb(null);
        setOnSeekBarChangeListener(new OnSeekBarChangeListener(){
            @Override public void onStartTrackingTouch(SeekBar b){}
            @Override public void onStopTrackingTouch(SeekBar b){}
            @Override public void onProgressChanged(SeekBar b,int value,boolean user){
                if(user&&!dragging)commit.accept(value);
            }
        });
    }
    void sync(int max,int value,boolean available){
        if(!dragging){
            if(getMax()!=max)setMax(max);
            if(getProgress()!=value)setProgress(value);
        }
        if(isEnabled()!=available)setEnabled(available);
    }
    private int level(float y){
        return Math.max(0,Math.min(getMax(),Math.round((getHeight()-y-15*unit)
            *getMax()/Math.max(1,getHeight()-30*unit))));
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(!isEnabled())return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging=true;setPressed(true);
                setProgress(level(e.getY()));
                return true;
            case MotionEvent.ACTION_MOVE:
                if(dragging&&isEnabled()){
                    int next=level(e.getY());
                    if(next!=getProgress()){
                        setProgress(next);
                        if(!deferred)commit.accept(next);
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_UP:
                boolean apply=dragging&&isEnabled()&&e.getActionMasked()==MotionEvent.ACTION_UP;
                dragging=false;setPressed(false);
                getParent().requestDisallowInterceptTouchEvent(false);
                if(apply){
                    setProgress(level(e.getY()));commit.accept(getProgress());performClick();
                }
                return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int code,KeyEvent e){
        if(isEnabled()&&(code==KeyEvent.KEYCODE_DPAD_UP||code==KeyEvent.KEYCODE_DPAD_DOWN)){
            commit.accept(Math.max(0,Math.min(getMax(),getProgress()+(code==KeyEvent.KEYCODE_DPAD_UP?1:-1))));
            return true;
        }
        return super.onKeyDown(code,e);
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        metal=new LinearGradient(0,-13*unit,0,13*unit,
            new int[]{0xff9297a2,0xffffffff,0xffb2b2b9,0xfffafafd,0xff95979c},
            new float[]{0,.28f,.52f,.8f,1},Shader.TileMode.CLAMP);
    }
    @Override protected synchronized void onDraw(Canvas c){
        float x=getWidth()*.5f, top=15*unit,bottom=getHeight()-top;
        float level=bottom-(bottom-top)*getProgress()/Math.max(1,getMax());
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xff34615a);paint.setStrokeWidth(unit*3);c.drawLine(x,top,x,bottom,paint);
        paint.setColor(isEnabled()?(deferred?0xff7dbdff:0xff19e0ff):0xff698c91);
        c.drawLine(x,level,x,bottom,paint);
        c.save();c.translate(x,level);
        thumb.set(-13*unit,-13*unit,13*unit,13*unit);
        paint.setStyle(Paint.Style.FILL);paint.setShader(metal);c.drawRoundRect(thumb,6*unit,6*unit,paint);
        paint.setShader(null);paint.setStyle(Paint.Style.STROKE);
        paint.setColor(isFocused()||isPressed()?0xff33ff92:0xffdedee6);
        paint.setStrokeWidth(unit*(isPressed()||isFocused()?2:1));c.drawRoundRect(thumb,6*unit,6*unit,paint);
        c.restore();
    }
}
