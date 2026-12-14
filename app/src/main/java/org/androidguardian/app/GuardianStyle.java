package org.androidguardian.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;

final class GuardianStyle {
    static GradientDrawable violetBackdrop(){
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff201238,0xff100c21,0xff12132d,0xff182340});
    }
    static GradientDrawable violetGlass(Context ctx,boolean active){
        float d=ctx.getResources().getDisplayMetrics().density;
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,active?new int[]{0xff422a62,0xff262043}:new int[]{0xff291d42,0xff17132d});
        g.setCornerRadius(22*d);g.setStroke(Math.round(d),active?0xffb28aff:0xff594779);return g;
    }
    static GradientDrawable backdrop(){
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff10392e,0xff091419,0xff081017,0xff10342b});
    }
    static GradientDrawable glass(Context ctx,boolean active){
        float density=ctx.getResources().getDisplayMetrics().density;
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{active?0xff155643:0xff26443f,0xff172329,0xff102026});
        g.setCornerRadius(23*density);
        g.setStroke(Math.round(density),active?0xff61f6bc:0xff47776c);
        return g;
    }
    static void primary(Button b,boolean stop){
        float density=b.getResources().getDisplayMetrics().density;
        boolean violet=b.getContext().getSharedPreferences("guardian_ui",Context.MODE_PRIVATE).getInt("appearance",0)==3;
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            stop?new int[]{0xffffdfcc,0xffffa996}:violet?new int[]{0xffc6a5ff,0xff8f68ed}:new int[]{0xff54ffaf,0xff11c794});
        bg.setCornerRadius(48*density);
        bg.setStroke(Math.round(density),0x78efffff);
        b.setTextColor(stop?0xff541d14:0xff06241f);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33000610),bg,null));
        b.setElevation(6*density);
        b.setOutlineAmbientShadowColor(violet?0xffaa83ff:0xff43ffc3);
        b.setOutlineSpotShadowColor(violet?0xffaa83ff:0xff43ffc3);
    }
    // Only the shield and circuit art is drawn. All labels and controls are native.
    static final class Crest extends View {
        private final Bitmap art;
        private final Rect source=new Rect(0,194,1152,642);
        private final RectF target=new RectF();
        private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint fade=new Paint();
        // Decorative pulses follow the existing circuits outside the shield.
        // They do not represent Shizuku availability or any permission state.
        private static final float[][] RAY_COORDS={
            {.12f,.53f,.19f,.51f,.22f,.54f,.27f,.49f,.30f,.51f,.34f,.47f,.39f,.49f},
            {.62f,.48f,.66f,.50f,.70f,.47f,.73f,.49f,.77f,.43f,.83f,.44f,.87f,.41f},
            {.62f,.36f,.65f,.31f,.66f,.24f,.69f,.22f,.70f,.15f,.73f,.12f,.76f,.05f},
            {.39f,.67f,.36f,.71f,.33f,.75f,.30f,.77f,.29f,.84f,.25f,.89f,.23f,.94f}
        };
        private final PathMeasure[] rayMeasures=new PathMeasure[RAY_COORDS.length];
        private final Path pulse=new Path();
        private final Paint rayPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator lightning;
        private float progress=1f;
        private float rayUnit=1f;
        private boolean played;

        Crest(Context c){
            super(c);
            art=BitmapFactory.decodeResource(getResources(),R.drawable.guardian_cover);
            fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            rayPaint.setStyle(Paint.Style.STROKE);
            rayPaint.setStrokeCap(Paint.Cap.ROUND);
            rayPaint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(w<=0||h<=0)return;
            float scale=Math.min(w/1000f,h/448f);
            target.set(w*.5f-576*scale,h*.5f-224*scale,w*.5f+576*scale,h*.5f+224*scale);
            fade.setShader(new RadialGradient(w*.5f,h*.5f,w*.5f,
                new int[]{Color.BLACK,Color.BLACK,0},new float[]{0,.31f,1},Shader.TileMode.CLAMP));
            rayUnit=Math.max(.6f,scale);
            for(int i=0;i<RAY_COORDS.length;i++){
                float[] points=RAY_COORDS[i];
                Path route=new Path();
                route.moveTo(target.left+points[0]*target.width(),
                    target.top+points[1]*target.height());
                for(int j=2;j<points.length;j+=2){
                    route.lineTo(target.left+points[j]*target.width(),
                        target.top+points[j+1]*target.height());
                }
                rayMeasures[i]=new PathMeasure(route,false);
            }
        }
        @Override protected void onAttachedToWindow(){
            super.onAttachedToWindow();
            if(getWindowVisibility()==VISIBLE)beginLightning();
        }
        @Override protected void onWindowVisibilityChanged(int visibility){
            super.onWindowVisibilityChanged(visibility);
            if(!isAttachedToWindow())return;
            if(visibility==VISIBLE)beginLightning();
            else stopLightning();
        }
        @Override protected void onDetachedFromWindow(){
            stopLightning();
            super.onDetachedFromWindow();
        }
        private void beginLightning(){
            if(played)return;
            played=true;
            if(!ValueAnimator.areAnimatorsEnabled())return;
            progress=0f;
            lightning=ValueAnimator.ofFloat(0f,1f);
            lightning.setDuration(3200L);
            lightning.setInterpolator(new LinearInterpolator());
            lightning.addUpdateListener(animation->{
                progress=(Float)animation.getAnimatedValue();
                invalidate();
            });
            lightning.addListener(new AnimatorListenerAdapter(){
                @Override public void onAnimationEnd(Animator animation){
                    progress=1f;
                    lightning=null;
                    invalidate();
                }
            });
            lightning.start();
        }
        private void stopLightning(){
            if(lightning!=null)lightning.cancel();
            progress=1f;
        }
        private void drawLightning(Canvas c){
            if(progress>=1f)return;
            for(int i=0;i<rayMeasures.length;i++){
                PathMeasure route=rayMeasures[i];
                if(route==null)continue;
                // One smooth traveling pulse per ray, staggered rather than flashing.
                float phase=progress*1.55f-i*.14f;
                if(phase<=0f||phase>=1f)continue;
                float length=route.getLength();
                float head=phase*1.32f*length;
                pulse.reset();
                if(!route.getSegment(Math.max(0f,head-.32f*length),
                    Math.min(length,head),pulse,true))continue;
                float envelope=(float)Math.sin(Math.PI*phase);
                rayPaint.setColor(0xff51f8d8);
                rayPaint.setAlpha(Math.round(44*envelope));
                rayPaint.setStrokeWidth(16f*rayUnit);
                c.drawPath(pulse,rayPaint);
                rayPaint.setAlpha(Math.round(96*envelope));
                rayPaint.setStrokeWidth(7f*rayUnit);
                c.drawPath(pulse,rayPaint);
                rayPaint.setColor(0xffc2fff0);
                rayPaint.setAlpha(Math.round(220*envelope));
                rayPaint.setStrokeWidth(2.6f*rayUnit);
                c.drawPath(pulse,rayPaint);
            }
        }
        @Override protected void onDraw(Canvas c){
            int layer=c.saveLayer(0,0,getWidth(),getHeight(),null);
            c.drawBitmap(art,source,target,paint);
            drawLightning(c);
            c.drawRect(0,0,getWidth(),getHeight(),fade);
            c.restoreToCount(layer);
        }
    }
}
