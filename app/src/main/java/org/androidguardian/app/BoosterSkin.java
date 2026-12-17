package org.androidguardian.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Dark, luminous metal and glass of the three approved Booster designs.
 * No static labels, percentages or audio state are baked into the artwork.
 */
final class BoosterSkin extends Drawable {
    private final float density;
    private final int theme,radius;
    private final boolean bright;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private Shader face,rim,top,lower;
    private int alpha=255;

    BoosterSkin(View view,int theme,boolean bright,int radius){
        this.density=view.getResources().getDisplayMetrics().density;
        this.theme=theme;this.bright=bright;this.radius=radius;
    }
    static int primary(int theme){return theme==2?0xffdc5dff:theme==1?0xff39baff:0xff54f7a0;}
    static int secondary(int theme){return theme==2?0xff46eaff:theme==1?0xff70dcff:0xff69ffbe;}
    static int tint(int rgb,int opacity){return (rgb&0xffffff)|(opacity<<24);}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        int a=primary(theme),z=secondary(theme),base=GuardianPanel.base(theme);
        face=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{NxGlass.blend(base,a,bright?.40f:.20f),NxGlass.blend(base,0xff02080b,.52f),
                NxGlass.blend(base,z,bright?.27f:.14f)},null,Shader.TileMode.CLAMP);
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{tint(a,150),0xffe4f9ff,a,tint(a,72),tint(z,128),z,0xffc9f9ff,tint(z,135)},
            new float[]{0,.13f,.26f,.43f,.60f,.79f,.9f,1},Shader.TileMode.CLAMP);
        // Edge reflections, not solid bright color over the text area.
        float glow=Math.max(density,b.width()*.36f);
        top=new RadialGradient(b.left+b.width()*.27f,b.top,glow,tint(a,bright?135:96),tint(a,0),Shader.TileMode.CLAMP);
        lower=new RadialGradient(b.left+b.width()*.79f,b.bottom,glow,tint(z,bright?145:95),tint(z,0),Shader.TileMode.CLAMP);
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
        layer(c,face,rad,0,255);layer(c,top,rad,0,255);layer(c,lower,rad,0,255);
        layer(c,rim,rad,3*density,42);layer(c,rim,rad,1.1f*density,225);
        rect.inset(2*density,2*density);
        if(rect.width()>0&&rect.height()>0)
            layer(c,rim,Math.max(0,rad-2*density),.65f*density,64);
        paint.setShader(null);
    }
    @Override public void getOutline(Outline out){out.setRoundRect(getBounds(),radius*density);}
    @Override public void setAlpha(int value){alpha=value;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
