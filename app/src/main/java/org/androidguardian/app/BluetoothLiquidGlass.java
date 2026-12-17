package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Guardian NX liquid glass for the Bluetooth center. Only decoration; real controls stay native. */
final class BluetoothLiquidGlass extends Drawable {
    private final float d;
    private final int theme,radius;
    private final boolean bright,selected;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private Shader face,rim,top,glow;
    private int alpha=255;
    private BluetoothLiquidGlass(Context context,int theme,boolean bright,boolean selected,int radius){
        d=context.getResources().getDisplayMetrics().density;
        this.theme=theme;this.bright=bright;this.selected=selected;this.radius=radius;
    }
    static Drawable surface(Context c,int theme,boolean bright,boolean selected,int radius){
        return new BluetoothLiquidGlass(c,theme,bright,selected,radius);
    }
    private static int tint(int color,int a){return (color&0xffffff)|(a<<24);}
    private static int base(int theme){
        return new int[]{0xff072b25,0xff0a243b,0xff171b38}[theme];
    }
    private static int slate(int theme){
        return new int[]{0xff25453e,0xff2a4559,0xff343653}[theme];
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        int a=GuardianPanel.accent(theme),z=BluetoothPanelStyle.secondary(theme);
        int dark=base(theme),glass=slate(theme);
        face=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{NxGlass.blend(glass,a,bright?.21f:.08f),NxGlass.blend(dark,glass,.44f),NxGlass.blend(glass,z,bright?.15f:.04f)},
            new float[]{0,.58f,1},Shader.TileMode.CLAMP);
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{0xffa9cad7,tint(a,selected?255:120),0xff4b6678,tint(z,selected?255:100),0xff93bac8},
            new float[]{0,.23f,.51f,.78f,1},Shader.TileMode.CLAMP);
        top=new LinearGradient(b.left,b.top,b.left,b.bottom,
            new int[]{0x66e7fbff,0x12ffffff,0x00ffffff,0x05ffffff,0x24cdf6ff},
            new float[]{0,.12f,.35f,.76f,1},Shader.TileMode.CLAMP);
        glow=new RadialGradient(b.right,b.bottom,Math.max(d,b.width()*.75f),
            tint(z,bright?80:35),tint(z,0),Shader.TileMode.CLAMP);
    }
    private void layer(Canvas c,Shader shader,float rad,float stroke,int opacity){
        paint.setShader(shader);paint.setAlpha(alpha*opacity/255);
        paint.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);c.drawRoundRect(box,rad,rad,paint);
    }
    @Override public void draw(Canvas c){
        if(face==null)return;
        box.set(getBounds());box.inset(d,d);
        if(box.width()<=0||box.height()<=0)return;
        float rad=Math.min(radius*d,box.height()/2);
        layer(c,face,rad,0,255);layer(c,glow,rad,0,255);
        if(selected)layer(c,rim,rad,3.6f*d,86);
        layer(c,rim,rad,selected?1.8f*d:1.05f*d,selected?255:172);
        box.inset(2*d,2*d);
        if(box.width()>0&&box.height()>0){
            layer(c,top,Math.max(0,rad-2*d),0,bright?190:95);
            if(bright)layer(c,rim,Math.max(0,rad-2*d),.65f*d,100);
        }
        paint.setShader(null);
    }
    @Override public void getOutline(Outline out){out.setRoundRect(getBounds(),radius*d);}
    @Override public void setAlpha(int v){alpha=v;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

    static Drawable backdrop(int theme){
        int a=GuardianPanel.accent(theme),z=BluetoothPanelStyle.secondary(theme),dark=base(theme);
        return new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(Canvas c){
                Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;
                c.save();c.translate(b.left,b.top);
                p.setAlpha(255);p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff040e1d,dark,0xff041720},null,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h,p);
                p.setShader(new RadialGradient(w*.84f,h*.13f,Math.max(w,h*.45f),
                    tint(a,92),tint(a,0),Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);
                p.setShader(null);p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1,w*.002f));
                for(int i=0;i<15;i++){
                    float delta=i*w*.012f;
                    Path wave=new Path();wave.moveTo(-w*.2f,h*.78f+delta);
                    wave.cubicTo(w*.37f,h*.87f+delta,w*.43f,h*.37f+delta,w*1.15f,h*.25f+delta);
                    p.setColor(tint(z,i==5?85:21));c.drawPath(wave,p);
                }
                c.restore();p.setStyle(Paint.Style.FILL);
            }
            @Override public void setAlpha(int a){p.setAlpha(a);}
            @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
            @Override public int getOpacity(){return PixelFormat.OPAQUE;}
        };
    }

    static Drawable accessory(int kind,int color){
        return new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(Canvas c){
                Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(color);
                if(kind==1){ // Headphones.
                    c.drawArc(3,3,21,21,180,180,false,p);
                    c.drawLine(3,12,3,17,p);c.drawLine(21,12,21,17,p);
                    c.drawRoundRect(2,12,8,21,2,2,p);c.drawRoundRect(16,12,22,21,2,2,p);
                }else if(kind==2){ // Watch.
                    c.drawRoundRect(6,6,18,18,4,4,p);
                    c.drawLine(9,6,9,2,p);c.drawLine(15,6,15,2,p);c.drawLine(9,18,9,22,p);c.drawLine(15,18,15,22,p);
                    c.drawLine(12,12,12,9,p);c.drawLine(12,12,14,12,p);
                }else if(kind==3){ // Audio/media device.
                    c.drawLine(10,17,10,5,p);c.drawLine(10,5,20,3,p);c.drawLine(20,3,20,15,p);
                    p.setStyle(Paint.Style.FILL);c.drawOval(3,15,10,21,p);c.drawOval(13,13,20,19,p);
                }else{ // Phone or other small connected device.
                    c.drawRoundRect(5,2,19,22,3,3,p);c.drawLine(9,18,15,18,p);
                }
                c.restore();
            }
            @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
            @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
    }

    /** A glossy glass sphere with the original Bluetooth mark. */
    static Drawable orb(int theme){
        int a=GuardianPanel.accent(theme),z=BluetoothPanelStyle.secondary(theme);
        Drawable mark=BluetoothCenterActivity.symbol(0xffbff7ff);
        return new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(Canvas c){
                Rect b=getBounds();float r=Math.min(b.width(),b.height())*.42f,x=b.exactCenterX(),y=b.exactCenterY();
                if(r<=0)return;
                p.setAlpha(255);p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,r*1.18f,tint(z,80),tint(z,0),Shader.TileMode.CLAMP));
                c.drawCircle(x,y,r*1.18f,p);
                p.setShader(new LinearGradient(x-r,y-r,x+r,y+r,
                    new int[]{0xffecffff,a,0xff2c6e95,0xff6683b0,z},null,Shader.TileMode.CLAMP));
                c.drawCircle(x,y,r,p);
                p.setShader(new RadialGradient(x-r*.19f,y-r*.28f,r*1.23f,
                    new int[]{NxGlass.blend(base(theme),a,.60f),NxGlass.blend(base(theme),z,.29f),base(theme),tint(z,170)},
                    new float[]{0,.54f,.84f,1},Shader.TileMode.CLAMP));
                c.drawCircle(x,y,r*.965f,p);
                p.setShader(new RadialGradient(x-r*.47f,y-r*.55f,r*.68f,0xbaffffff,0x00ffffff,Shader.TileMode.CLAMP));
                c.drawCircle(x,y,r*.95f,p);
                p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*.032f);
                p.setColor(tint(z,140));c.drawCircle(x,y,r*.88f,p);
                int size=Math.round(r*1.15f);
                mark.setBounds(Math.round(x-size/2f),Math.round(y-size/2f),Math.round(x+size/2f),Math.round(y+size/2f));
                mark.draw(c);
                p.setStyle(Paint.Style.FILL);
            }
            @Override public void setAlpha(int a){p.setAlpha(a);mark.setAlpha(a);invalidateSelf();}
            @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);mark.setColorFilter(f);invalidateSelf();}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
    }
}
