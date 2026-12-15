package org.androidguardian.app;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;

/** Scalable surfaces for the AutoCar music controls. */
final class MusicGlass extends Drawable {
    enum Part { PANEL, TILE, TRAY, KEY, CAPSULE, ICON, CHECK }
    private final Part part;
    private final float d;
    private final int accent;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private Shader body,edge,light,halo;
    private int opacity=255;
    private float radius;
    private MusicGlass(View view,Part part,int accent){
        this.part=part;
        d=view.getResources().getDisplayMetrics().density;
        this.accent=accent;
    }
    static void apply(View v,Part part){
        MusicGlass surface=new MusicGlass(v,part,0xff61ffb7);
        v.setBackgroundTintList(null);
        if(part==Part.KEY||part==Part.TILE){
            v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4461ffc5),surface,null));
            v.setElevation(3*surface.d);
        }else v.setBackground(surface);
    }
    static Drawable badge(View v,Drawable icon,boolean key,boolean red){
        MusicGlass base=new MusicGlass(v,key?Part.CAPSULE:Part.ICON,red?0xffff525e:0xff49fc99);
        int size=Math.round((key?19:28)*base.d);
        LayerDrawable stack=new LayerDrawable(new Drawable[]{base,icon});
        stack.setLayerSize(1,size,size);
        stack.setLayerGravity(1,android.view.Gravity.CENTER);
        stack.setBounds(0,0,Math.round((key?58:40)*base.d),Math.round((key?32:40)*base.d));
        return stack;
    }
    static Drawable check(View v){
        return new MusicGlass(v,Part.CHECK,0xff65ffad);
    }
    @Override public int getIntrinsicWidth(){return part==Part.CHECK?Math.round(28*d):-1;}
    @Override public int getIntrinsicHeight(){return getIntrinsicWidth();}
    @Override public boolean isStateful(){return true;}
    @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
    private boolean has(int id){for(int s:getState())if(s==id)return true;return false;}
    @Override protected void onBoundsChange(Rect r){
        if(r.isEmpty())return;
        float x=r.left,y=r.top,w=r.width(),h=r.height();
        boolean outer=part==Part.PANEL||part==Part.TRAY;
        radius=d*(part==Part.PANEL?24:part==Part.ICON?10:part==Part.CHECK?4:19);
        body=new LinearGradient(x,y,x+w,y+h,
            outer?new int[]{0xff213f3c,0xff18242c,0xff101e26}:
            new int[]{0xff365855,0xff25363e,0xff1b2931,0xff24423f},
            null,Shader.TileMode.CLAMP);
        edge=new LinearGradient(x,y,x+w,y+h,new int[]{0x99c8ffea,0x8365f8bd,0x343e5965,0x77546b75,0xa368fabc,0x44556870},
            new float[]{0,.12f,.35f,.70f,.90f,1},Shader.TileMode.CLAMP);
        light=new LinearGradient(x,y,x,y+Math.min(h*.60f,d*28),0x35c6fff3,0x0011242c,Shader.TileMode.CLAMP);
        halo=new RadialGradient(x+w/2,y+h/2,Math.max(1,Math.min(w,h)*.67f),
            new int[]{(accent&0xffffff)|0x65000000,(accent&0xffffff)|0x28000000,accent&0xffffff},null,Shader.TileMode.CLAMP);
    }
    private void layer(Canvas c,Shader shader,float rad,float stroke){
        p.setShader(shader);p.setAlpha(opacity);
        p.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(stroke);
        c.drawRoundRect(box,rad,rad,p);
    }
    @Override public void draw(Canvas c){
        if(getBounds().isEmpty()||body==null)return;
        box.set(getBounds());box.inset(d,d);
        if(part==Part.CHECK)box.inset(3*d,3*d);
        float r=Math.min(radius,box.height()/2);
        layer(c,body,r,0);
        boolean lit=has(android.R.attr.state_selected)||has(android.R.attr.state_checked)||has(android.R.attr.state_focused);
        if(part==Part.ICON||part==Part.CAPSULE||lit)layer(c,halo,r,0);
        layer(c,light,r,0);
        layer(c,edge,r,part==Part.PANEL?1.6f*d:1.1f*d);
        if(part==Part.TILE){
            box.inset(4*d,4*d);r-=3*d;
            layer(c,light,r,0);layer(c,edge,r,d);
        }
        if(lit){
            p.setShader(null);p.setColor(accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f*d);
            c.drawRoundRect(box,r,r,p);
        }
        if(part==Part.CHECK&&has(android.R.attr.state_checked)){
            p.setColor(0xffeffff7);p.setStrokeWidth(2.3f*d);p.setStrokeCap(Paint.Cap.ROUND);
            float x=box.centerX(),y=box.centerY();
            c.drawLine(x-5*d,y,x-d,y+4*d,p);c.drawLine(x-d,y+4*d,x+6*d,y-4*d,p);
        }
    }
    @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}