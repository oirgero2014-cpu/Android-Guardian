package org.androidguardian.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** One independent, animated NX glass instrument. It displays real settings, not measured sound power. */
final class BoosterInstrument extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc=new RectF();
    private final boolean extra;
    private int accent,secondary,base,percent=-1,confirmed=-1;
    private boolean available=true,preview,emerald;
    private String gainState="DESLIGADO";
    private float level;
    private ValueAnimator motion;

    BoosterInstrument(Context context,int theme,boolean extra){
        super(context);this.extra=extra;setTheme(theme);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        if(extra)updateExtra(0,0);else updateNormal(0,false,false);
    }
    void setTheme(int theme){
        emerald=theme==0;
        base=GuardianPanel.base(theme);
        accent=BoosterSkin.primary(theme);secondary=BoosterSkin.secondary(theme);invalidate();
    }
    void updateExtra(int requested,int mb){updateExtra(requested,mb,false,false);}
    void updateExtra(int requested,int mb,boolean active,boolean pending){
        String state=active?(mb>0?"CONFIRMADO":"PRONTO"):pending?"AGUARDANDO":"DESLIGADO";
        boolean changed=!gainState.equals(state);
        gainState=state;
        update(requested,mb,true,false);
        if(changed)invalidate();
    }
    void updateNormal(int value,boolean valid,boolean choosing){update(value,0,valid,choosing);}
    private void update(int requested,int mb,boolean valid,boolean choosing){
        int clamped=Math.max(0,Math.min(100,requested));
        boolean changed=clamped!=percent||valid!=available;
        if(!changed&&mb==confirmed&&choosing==preview)return;
        percent=clamped;confirmed=mb;available=valid;preview=choosing;
        setContentDescription(extra?String.format(java.util.Locale.getDefault(),
            "Volume extra solicitado: %d por cento. Ganho confirmado pelo Android: %.2f decibéis.",percent,confirmed/100f)
            :!available?"Volume normal indisponível":(preview?"Volume normal escolhido: ":"Volume normal do Android: ")+percent+" por cento.");
        if(changed){
            if(motion!=null){motion.cancel();motion=null;}
            float target=available?percent:0;
            if(!isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled()){
                level=target;
            }else{
                motion=ValueAnimator.ofFloat(level,target);
                motion.setDuration(230);
                motion.setInterpolator(new DecelerateInterpolator());
                motion.addUpdateListener(a->{level=(float)a.getAnimatedValue();invalidate();});
                motion.start();
            }
        }
        invalidate();
    }
    @Override protected void onDetachedFromWindow(){
        if(motion!=null){motion.cancel();motion=null;}
        level=available?percent:0;
        super.onDetachedFromWindow();
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec);
        int ideal=Math.min(width,Math.round(230*getResources().getDisplayMetrics().density));
        int height=Math.round(ideal*1.08f);
        setMeasuredDimension(resolveSize(width,widthSpec),resolveSize(height,heightSpec));
    }
    private void circle(Canvas c,float x,float y,float r,Shader shader){
        p.setStyle(Paint.Style.FILL);p.setShader(shader);p.setAlpha(255);c.drawCircle(x,y,r,p);p.setShader(null);
    }
    private void outline(Canvas c,float x,float y,float r,float width,int color){
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawCircle(x,y,r,p);
    }
    private void label(Canvas c,String value,float x,float y,float size,float maxWidth,int color,boolean bold){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);
        float measured=p.measureText(value);if(measured>maxWidth&&measured>0)p.setTextSize(size*maxWidth/measured);
        p.setColor(color);c.drawText(value,x,y,p);
    }
    private void drawEmerald(Canvas c,float x,float y,float r){
        circle(c,x,y,r*1.06f,new RadialGradient(x,y,r*1.06f,
            new int[]{0xff0d3b30,0xff031811,0x8824d799,0x0024d799},
            new float[]{0,.76f,.90f,1},Shader.TileMode.CLAMP));
        outline(c,x,y,r*.95f,r*.008f,0xa589f6ce);
        circle(c,x,y,r*.9f,new RadialGradient(x-r*.2f,y-r*.6f,r*1.25f,
            new int[]{0xff206453,0xff062920,0xff021711},null,Shader.TileMode.CLAMP));
        float track=r*.82f;
        arc.set(x-track,y-track,x+track,y+track);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r*.087f);
        p.setColor(0xff255549);
        c.drawArc(arc,135,270,false,p);
        if(available && level>0){
            p.setShader(new LinearGradient(x-r,y,x+r,y,0xff15df90,secondary,Shader.TileMode.CLAMP));
            c.drawArc(arc,135,2.7f*level,false,p);
            p.setShader(null);
        }
        for(int i=0;i<=40;i++){
            double angle=Math.toRadians(135+6.75*i);
            float dx=(float)Math.cos(angle),dy=(float)Math.sin(angle),end=i%5==0?.64f:.69f;
            p.setColor(available && i*2.5f<=level && level>0?secondary:0xff538376);
            p.setStrokeWidth(i%5==0?.019f*r:.01f*r);
            c.drawLine(x+dx*.73f*r,y+dy*.73f*r,x+dx*end*r,y+dy*end*r,p);
        }
        label(c,extra?"EXTRA":"NORMAL",x,y-r*.26f,r*.14f,r*.95f,secondary,true);
        label(c,available?percent+"%":"—",x,y+r*.16f,r*.46f,r*1.18f,0xfff4fffa,true);
        String detail=extra?String.format(java.util.Locale.getDefault(),"+%.2f dB",confirmed/100f)
            :!available?"INDISPONÍVEL":preview?"ESCOLHIDO":"ANDROID";
        label(c,detail,x,y+r*.42f,r*(extra?.20f:.14f),r*1.08f,secondary,true);
        label(c,extra?gainState:"MÍDIA",x,y+r*.73f,r*.11f,r*.9f,0xffcde6dc,true);
    }

    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.437f,r=Math.min(w*.465f,h*.412f);
        if(r<2)return;
        if(emerald){
            drawEmerald(c,cx,h*.5f,r);
            return;
        }
        // Soft ambient glow and layered, translucent metallic rim.
        circle(c,cx,cy,r*1.065f,new RadialGradient(cx,cy,r*1.065f,
            new int[]{0,0,BoosterSkin.tint(accent,65),BoosterSkin.tint(accent,0)},new float[]{0,.68f,.91f,1},Shader.TileMode.CLAMP));
        circle(c,cx,cy,r,new LinearGradient(cx-r,cy-r,cx+r,cy+r,
            new int[]{0xffa6c5d0,NxGlass.blend(0xff34434e,accent,.18f),secondary,NxGlass.blend(0xff172b38,accent,.12f),NxGlass.blend(0xff7fabb8,secondary,.50f),accent,NxGlass.blend(0xff22353e,accent,.20f)},
            new float[]{0,.22f,.38f,.55f,.73f,.91f,1},Shader.TileMode.CLAMP));
        circle(c,cx,cy,r*.962f,new LinearGradient(cx-r,cy-r,cx+r,cy+r,
            new int[]{0xff253f48,0xff081923,0xff35545b,NxGlass.blend(base,accent,.42f)},null,Shader.TileMode.CLAMP));
        outline(c,cx,cy,r*.943f,r*.027f,BoosterSkin.tint(secondary,145));
        outline(c,cx,cy,r*.90f,r*.027f,BoosterSkin.tint(0xffe6f9ff,113));
        circle(c,cx,cy,r*.87f,new RadialGradient(cx,cy,r*.87f,
            new int[]{0xff21333e,0xff0b1923,NxGlass.blend(base,0xff324a53,.48f)},null,Shader.TileMode.CLAMP));
        float track=r*.77f;arc.set(cx-track,cy-track,cx+track,cy+track);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.BUTT);
        int count=28;float segment=360f/count,amount=count*level/100f;
        for(int n=0;n<count;n++){
            float start=-90+n*segment,sweep=segment-2.4f;
            p.setStrokeWidth(r*.125f);p.setColor(NxGlass.blend(base,secondary,.24f));c.drawArc(arc,start,sweep,false,p);
            float part=Math.max(0,Math.min(1,amount-n));
            if(part>0){
                int light=NxGlass.blend(accent,secondary,n/(float)(count-1));
                p.setStrokeWidth(r*.165f);p.setColor(BoosterSkin.tint(light,83));c.drawArc(arc,start,sweep*part,false,p);
                p.setStrokeWidth(r*.119f);p.setColor(light);c.drawArc(arc,start,sweep*part,false,p);
                p.setStrokeWidth(r*.026f);p.setColor(NxGlass.blend(light,0xffffffff,.44f));c.drawArc(arc,start,sweep*part,false,p);
            }
        }
        // Central glass lens, with a soft top-left reflection.
        circle(c,cx,cy,r*.665f,new LinearGradient(cx-r,cy-r,cx+r,cy+r,
            new int[]{0xffd1edf3,0xff526c76,0xff1c3540,secondary,0xff759ca1},null,Shader.TileMode.CLAMP));
        circle(c,cx,cy,r*.637f,new RadialGradient(cx-r*.22f,cy-r*.30f,r*.96f,
            new int[]{0xff46606a,0xff1c303a,0xff0c1a24,NxGlass.blend(base,0xff38565c,.53f)},new float[]{0,.36f,.78f,1},Shader.TileMode.CLAMP));
        outline(c,cx,cy,r*.625f,r*.012f,BoosterSkin.tint(secondary,105));
        String value=available?percent+"%":"—";
        label(c,value,cx,cy-r*.06f,r*.40f,r*1.12f,0xfff5fbff,true);
        label(c,extra?"VOLUME EXTRA":"VOLUME NORMAL",cx,cy+r*.17f,r*.125f,r*1.16f,0xffe0edf1,true);
        if(extra){
            label(c,String.format(java.util.Locale.getDefault(),"+%.2f dB",confirmed/100f),
                cx,cy+r*.39f,r*.195f,r*1.14f,secondary,true);
            label(c,gainState,cx,cy+r*.52f,r*.090f,r*.90f,0xffc5d6dd,false);
        }
        else if(preview)label(c,"AJUSTE ESCOLHIDO",cx,cy+r*.38f,r*.105f,r*1.10f,secondary,false);
        // Second percentage underneath, as approved. It mirrors this instrument, not the other channel.
        label(c,value,cx,h*.96f,r*.18f,r*1.2f,0xffc5d6dd,true);
    }
}
