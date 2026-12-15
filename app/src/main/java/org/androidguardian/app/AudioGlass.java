package org.androidguardian.app;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Liquid glass surfaces for AutoCar. All interactions remain with the native widgets. */
final class AudioGlass extends Drawable {
    static final int BLUE=0xff55e9ff, GOLD=0xffffce76, MINT=0xff81f8c5, SILVER=0xffb6cdd9;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final float d;
    private final int color,radius;
    private final boolean key;
    private Shader face,edge,sheen,glow;
    private int opacity=255;
    private AudioGlass(View v,int color,int radius,boolean key){
        this.color=color;this.radius=radius;this.key=key;
        d=v.getResources().getDisplayMetrics().density;
    }
    static void card(View v,int color){
        v.setBackground(new AudioGlass(v,color,18,false));
    }
    static void key(Button b,int color,int radius){
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),new AudioGlass(b,color,radius,true),null));
        b.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_enabled},{}},
            new int[]{color,(color&0xffffff)|0xb0000000}));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setOutlineSpotShadowColor(color);b.setOutlineAmbientShadowColor(color);
        b.setElevation(2*b.getResources().getDisplayMetrics().density);
    }
    static void picker(Spinner s){
        s.setBackground(new AudioGlass(s,SILVER,32,true));
        float d=s.getResources().getDisplayMetrics().density;
        s.setPaddingRelative((int)(14*d),0,(int)(14*d),0);
        s.setPopupBackgroundDrawable(new ColorDrawable(0xff152732));
        s.setContentDescription("Personalizar AutoCar");
    }
    static Drawable silverThumb(float d,int accent){
        int size=Math.round(20*d);
        int rim=Math.max(1,Math.round(d));
        GradientDrawable frame=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xfff7fcff,accent,0xff9caebc,accent});
        frame.setSize(size,size);frame.setCornerRadius(5*d);
        GradientDrawable silver=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xff8d9ba8,0xfffafdff,0xffc5cdd6,0xff7e8996,0xffc3cfdb,0xfff0f7ff,0xff85919d});
        silver.setCornerRadius(4*d);
        LayerDrawable thumb=new LayerDrawable(new Drawable[]{frame,silver});
        thumb.setLayerInset(1,rim,rim,rim,rim);
        return thumb;
    }
    static void slider(ExtraGainSeekBar s,int accent){
        s.feedbackColor(accent);
        float d=s.getResources().getDisplayMetrics().density;
        int size=Math.round(20*d);
        s.setThumbTintList(null);s.setThumb(silverThumb(d,accent));s.setThumbOffset(size/2);
        s.setPadding(size,0,size,0);s.setSplitTrack(false);
        GradientDrawable track=new GradientDrawable();
        track.setColor(0xff10202a);track.setStroke(Math.round(d),accent==BLUE?0xff5286a5:0xff776957);
        track.setCornerRadius(5*d);
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{accent==BLUE?0xff388aff:0xffc17d2a,accent});
        fill.setCornerRadius(5*d);
        LayerDrawable layers=new LayerDrawable(new Drawable[]{track,
            new ClipDrawable(fill,Gravity.LEFT,ClipDrawable.HORIZONTAL)});
        for(int i=0;i<2;i++){
            layers.setLayerGravity(i,Gravity.CENTER_VERTICAL|Gravity.FILL_HORIZONTAL);
            layers.setLayerHeight(i,Math.round((i==0?9:5)*d));
        }
        layers.setId(0,android.R.id.background);layers.setId(1,android.R.id.progress);
        s.setProgressDrawable(layers);
    }
    private int tint(int alpha){return (color&0xffffff)|(alpha<<24);}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        float x=b.left,y=b.top,r=b.right,h=b.bottom;
        int start=color==GOLD?0xff453621:color==BLUE?0xff203d54:color==MINT?0xff204539:0xff23343e;
        int end=color==GOLD?0xff201e1b:0xff101c26;
        face=new LinearGradient(x,y,r,h,new int[]{start,end,start},new float[]{0,.62f,1},Shader.TileMode.CLAMP);
        edge=new LinearGradient(x,y,r,h,new int[]{0xffe1faff,tint(95),color,tint(75),color,0x99e6ffff},
            new float[]{0,.1f,.29f,.6f,.84f,1},Shader.TileMode.CLAMP);
        sheen=new LinearGradient(x,y,x,h,new int[]{0xaceeffff,0x24ffffff,0x00ffffff,0x04ffffff,0x55ffffff},
            new float[]{0,.17f,.36f,.7f,1},Shader.TileMode.CLAMP);
        glow=new RadialGradient(r,h,b.width()*.6f,tint(63),tint(0),Shader.TileMode.CLAMP);
    }
    private void layer(Canvas c,Shader shader,float rad,float stroke,int alpha){
        p.setShader(shader);p.setAlpha(opacity*alpha/255);
        p.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(stroke);
        c.drawRoundRect(box,rad,rad,p);
    }
    @Override public void draw(Canvas c){
        if(face==null)return;
        box.set(getBounds());box.inset(d,d);
        float rad=Math.min(radius*d,box.height()/2);
        layer(c,face,rad,0,255);layer(c,glow,rad,0,key?240:110);
        layer(c,edge,rad,1.4f*d,key?230:146);
        box.inset(2*d,2*d);
        layer(c,sheen,rad-2*d,0,key?188:42);
        if(key)layer(c,edge,rad-2*d,d,85);
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),radius*d);}
    @Override public void setAlpha(int a){opacity=a;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}