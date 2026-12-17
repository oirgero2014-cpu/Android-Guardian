package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Real-time circular gain instrument, with a recessed carbon/metal NX surround. */
final class BoosterInstrument extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc=new RectF();
    private int theme,accent,secondary,base,percent=-1,confirmed=-1;
    BoosterInstrument(Context context,int theme){
        super(context);setTheme(theme);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        update(0,0);
    }
    void setTheme(int value){
        theme=value;base=GuardianPanel.base(theme);
        accent=BoosterSkin.primary(theme);secondary=BoosterSkin.secondary(theme);invalidate();
    }
    void update(int requested,int mb){
        int clamped=Math.max(0,Math.min(AutoCarExtraGainPolicy.MAX_STEP,requested));
        if(clamped==percent&&mb==confirmed)return;
        percent=clamped;confirmed=mb;
        setContentDescription(String.format(java.util.Locale.getDefault(),
            "Ganho extra solicitado: %d por cento. Maior ganho confirmado pelo Android: %.2f decibéis.",percent,confirmed/100f));
        invalidate();
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec);
        int ideal=Math.min(width,Math.round(248*getResources().getDisplayMetrics().density));
        setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(ideal,heightSpec));
    }
    private void circle(Canvas c,float x,float y,float r,Shader shader){
        p.setStyle(Paint.Style.FILL);p.setShader(shader);p.setAlpha(255);c.drawCircle(x,y,r,p);p.setShader(null);
    }
    private void wing(Canvas c,float w,float h,boolean right,float d){
        c.save();
        if(right){c.translate(w,0);c.scale(-1,1);}
        Path shape=new Path();shape.moveTo(d*4,h*.10f);shape.lineTo(w*.12f,h*.17f);
        shape.quadTo(w*.17f,h*.20f,w*.17f,h*.35f);
        shape.lineTo(w*.17f,h*.66f);shape.quadTo(w*.17f,h*.82f,w*.12f,h*.85f);
        shape.lineTo(d*4,h*.94f);shape.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0,0,w*.18f,h,
            new int[]{NxGlass.blend(base,accent,.23f),0xff02090e,NxGlass.blend(base,secondary,.10f)},null,Shader.TileMode.CLAMP));
        c.drawPath(shape,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f*d);
        p.setShader(new LinearGradient(0,0,w*.18f,h,
            new int[]{secondary,NxGlass.blend(base,accent,.18f),accent},null,Shader.TileMode.CLAMP));
        c.drawPath(shape,p);p.setShader(null);c.restore();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.49f,r=Math.min(w*.36f,h*.425f);
        if(r<2)return;
        float d=getResources().getDisplayMetrics().density;
        c.save();
        Path clipping=new Path();clipping.addRoundRect(new RectF(0,0,w,h),12*d,12*d,Path.Direction.CW);
        c.clipPath(clipping);
        p.setAlpha(255);p.setShader(new LinearGradient(0,0,w,h,
            new int[]{NxGlass.blend(base,accent,.16f),0xff02090c,NxGlass.blend(base,secondary,.10f)},null,Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);c.drawRect(0,0,w,h,p);p.setShader(null);
        // Diagonal carbon fibre, alternating fine recessed and reflective strands.
        p.setStrokeWidth(2*d);p.setColor(BoosterSkin.tint(secondary,27));
        for(float x=-h;x<w+h;x+=6*d)c.drawLine(x,0,x+h,h,p);
        p.setStrokeWidth(d);p.setColor(0x8f000409);
        for(float x=-h+2*d;x<w+h;x+=6*d)c.drawLine(x,0,x+h,h,p);
        wing(c,w,h,false,d);wing(c,w,h,true,d);
        circle(c,cx,cy,r*1.08f,new RadialGradient(cx,cy,r*1.08f,
            new int[]{0,0,BoosterSkin.tint(accent,65),BoosterSkin.tint(secondary,0)},new float[]{0,.65f,.88f,1},Shader.TileMode.CLAMP));
        // Machined rim with chrome facets and distinct neon edge.
        circle(c,cx,cy,r,new LinearGradient(cx-r,cy-r,cx+r,cy+r,
            new int[]{0xff14252e,0xffc6dce4,accent,0xff14202c,0xff7b9cab,secondary,0xff16252d},
            new float[]{0,.16f,.30f,.51f,.72f,.86f,1},Shader.TileMode.CLAMP));
        circle(c,cx,cy,r*.93f,new RadialGradient(cx,cy,r*.93f,
            new int[]{base,0xff061017,0xff02070b,0xff26323a},new float[]{0,.65f,.92f,1},Shader.TileMode.CLAMP));
        float track=r*.79f;
        arc.set(cx-track,cy-track,cx+track,cy+track);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(r*.19f);p.setColor(0xff02090d);c.drawArc(arc,130,280,false,p);
        int count=24;float segment=280f/count;
        float amount=count*percent/100f;
        for(int n=0;n<count;n++){
            float start=130+n*segment,sweep=segment-2.4f;
            p.setStrokeWidth(r*.135f);p.setColor(NxGlass.blend(base,secondary,.24f));
            c.drawArc(arc,start,sweep,false,p);
            float part=Math.max(0,Math.min(1,amount-n));
            if(part>0){
                int light=NxGlass.blend(accent,secondary,n/(float)(count-1));
                p.setStrokeWidth(r*.18f);p.setColor(BoosterSkin.tint(light,77));c.drawArc(arc,start,sweep*part,false,p);
                p.setStrokeWidth(r*.125f);p.setColor(light);c.drawArc(arc,start,sweep*part,false,p);
                p.setStrokeWidth(r*.028f);p.setColor(NxGlass.blend(light,0xffffffff,.50f));c.drawArc(arc,start,sweep*part,false,p);
            }
        }
        // Multi-layer inner bevel and clear, dark central display.
        circle(c,cx,cy,r*.665f,new LinearGradient(cx-r,cy-r,cx+r,cy+r,
            new int[]{0xff101a23,0xffeaf5ff,0xff607681,0xff14222b,secondary,0xffd4eaf4},null,Shader.TileMode.CLAMP));
        circle(c,cx,cy,r*.624f,new RadialGradient(cx,cy,r*.624f,
            new int[]{NxGlass.blend(base,accent,.15f),0xff080f19,0xff02070c},null,Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r*.43f);p.setColor(0xfff5fbff);c.drawText(percent+"%",cx,cy-r*.025f,p);
        p.setTextSize(r*.112f);p.setColor(0xffd1e4ee);c.drawText("GANHO SOLICITADO",cx,cy+r*.16f,p);
        p.setTextSize(r*.21f);p.setColor(secondary);
        c.drawText(String.format(java.util.Locale.getDefault(),"+%.2f dB",confirmed/100f),cx,cy+r*.39f,p);
        p.setTextSize(r*.10f);p.setColor(0xffc3d4df);c.drawText("CONFIRMADO",cx,cy+r*.52f,p);
        c.restore();
    }
}
