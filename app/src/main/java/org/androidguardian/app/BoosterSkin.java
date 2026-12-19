package org.androidguardian.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Frosted slate and illuminated glass in each approved independent NX palette. */
final class BoosterSkin extends Drawable {
    private final float density;
    private final int theme,radius;
    private final boolean bright;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private Shader face,rim,sheen,glow;
    private int alpha=255;

    BoosterSkin(View view,int theme,boolean bright,int radius){
        density=view.getResources().getDisplayMetrics().density;
        this.theme=theme;this.bright=bright;this.radius=radius;
    }
    static int primary(int theme){return theme==2?0xffdc5dff:theme==1?0xff39baff:0xff23efa2;}
    static int secondary(int theme){return theme==2?0xff46eaff:theme==1?0xff70dcff:0xff8effd9;}
    static int tint(int rgb,int opacity){return (rgb&0xffffff)|(opacity<<24);}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        int a=primary(theme),z=secondary(theme);
        int slate=theme==0?0xff0a3129:NxGlass.blend(0xff26343e,GuardianPanel.base(theme),.22f);
        face=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{NxGlass.blend(slate,a,bright?.22f:.045f),theme==0?0xff031914:0xff172630,NxGlass.blend(slate,z,bright?.20f:.04f)},
            new float[]{0,.56f,1},Shader.TileMode.CLAMP);
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{theme==0?0xffcaffeb:0xffb1cbd2,tint(a,bright?225:100),theme==0?0xff15493a:0xff39545f,tint(z,bright?225:100),0xff9cb6be},
            new float[]{0,.25f,.50f,.81f,1},Shader.TileMode.CLAMP);
        sheen=new LinearGradient(b.left,b.top,b.left,b.bottom,
            new int[]{0x80ebffff,0x15ffffff,0x00ffffff,0x08ffffff,0x60e0f9ff},
            new float[]{0,.12f,.36f,.80f,1},Shader.TileMode.CLAMP);
        glow=new RadialGradient(b.left+b.width()*.22f,b.bottom,Math.max(density,b.width()*.68f),
            tint(a,bright?96:35),tint(a,0),Shader.TileMode.CLAMP);
    }
    private void layer(Canvas c,Shader shader,float rad,float stroke,int opacity){
        paint.setShader(shader);paint.setAlpha(alpha*opacity/255);
        paint.setStyle(stroke>0?Paint.Style.STROKE:Paint.Style.FILL);
        paint.setStrokeWidth(stroke);c.drawRoundRect(rect,rad,rad,paint);
    }
    @Override public void draw(Canvas c){
        if(face==null)return;
        rect.set(getBounds());rect.inset(density,density);
        if(rect.width()<=0||rect.height()<=0)return;
        float rad=Math.min(radius*density,rect.height()/2);
        layer(c,face,rad,0,255);layer(c,glow,rad,0,255);
        layer(c,rim,rad,3*density,bright?75:34);layer(c,rim,rad,1.1f*density,bright?235:178);
        rect.inset(2*density,2*density);
        if(rect.width()>0&&rect.height()>0){
            float inner=Math.max(0,rad-2*density);
            layer(c,sheen,inner,0,bright?190:85);
            if(bright)layer(c,rim,inner,.65f*density,100);
        }
        paint.setShader(null);
    }
    @Override public void getOutline(Outline out){out.setRoundRect(getBounds(),radius*density);}
    @Override public void setAlpha(int value){alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
