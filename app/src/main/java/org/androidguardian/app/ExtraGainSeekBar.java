package org.androidguardian.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.widget.SeekBar;

/** Shared volume-slider feedback for normal and extra gain; never measures or modifies audio. */
final class ExtraGainSeekBar extends SeekBar {
    private final Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private ValueAnimator feedback;
    private float phase=1f;
    private int feedbackColor=0xff62f3a3;
    void feedbackColor(int color){feedbackColor=color;}

    ExtraGainSeekBar(Context context){
        super(context);
        density=getResources().getDisplayMetrics().density;
    }

    void confirmAdjustment(){
        resetFeedback();
        if(!isEnabled()||!isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled())return;
        feedback=ValueAnimator.ofFloat(0f,1f);
        feedback.setDuration(500L);
        feedback.addUpdateListener(animation->{
            phase=(Float)animation.getAnimatedValue();
            invalidate();
        });
        feedback.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator animation){
                phase=1f;
                feedback=null;
                invalidate();
            }
        });
        feedback.start();
    }

    void resetFeedback(){
        if(feedback!=null)feedback.cancel();
        phase=1f;
        invalidate();
    }

    @Override protected synchronized void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(phase>=1f||!isEnabled())return;
        Drawable thumb=getThumb();
        if(thumb==null)return;
        Rect bounds=thumb.getBounds();
        float x=bounds.exactCenterX()+getPaddingLeft()-getThumbOffset();
        float y=bounds.exactCenterY()+getPaddingTop();
        float radius=(9f+7f*phase)*density;
        float strength=(float)Math.sin(Math.PI*phase);
        glow.setColor(feedbackColor);
        glow.setStyle(Paint.Style.FILL);
        glow.setAlpha(Math.round(38*strength));
        canvas.drawCircle(x,y,radius,glow);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(1.4f*density);
        glow.setAlpha(Math.round(155*strength));
        canvas.drawCircle(x,y,radius,glow);
    }

    @Override protected void onDetachedFromWindow(){
        resetFeedback();
        super.onDetachedFromWindow();
    }
}
