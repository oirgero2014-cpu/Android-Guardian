package org.androidguardian.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;

final class SoundTestGlass {
    private SoundTestGlass(){}
    static ImageView car(Context context){
        Bitmap source=BitmapFactory.decodeResource(context.getResources(),R.drawable.autocar_sound_car);
        int w=source.getWidth(),h=source.getHeight();
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        canvas.drawBitmap(source,0,0,null);
        Paint fade=new Paint(Paint.ANTI_ALIAS_FLAG);
        fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        int[] mask={Color.TRANSPARENT,Color.BLACK,Color.BLACK,Color.TRANSPARENT};
        fade.setShader(new LinearGradient(0,0,w,0,mask,new float[]{0,.22f,.78f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,fade);
        fade.setShader(new LinearGradient(0,0,0,h,mask,new float[]{0,.16f,.8f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,fade);
        ImageView result=new ImageView(context);
        result.setImageBitmap(image);
        result.setScaleType(ImageView.ScaleType.FIT_CENTER);
        result.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return result;
    }

    static void power(Button b,boolean running){
        float d=b.getResources().getDisplayMetrics().density;
        GradientDrawable base=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            running?new int[]{0xffffddbd,0xffffac84,0xfff17263}:new int[]{0xff80ffbb,0xff3ceaa9,0xff00aa90});
        base.setCornerRadius(60*d);
        base.setStroke(Math.round(1.6f*d),running?0xffffe1cb:0xff87fbd2);
        GradientDrawable sheen=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x88ffffff,0x1affffff,0x00ffffff,0x00ffffff,0x24003736,0x50edfff8});
        sheen.setCornerRadius(60*d);
        LayerDrawable layers=new LayerDrawable(new Drawable[]{base,sheen});
        int inset=Math.round(2*d);
        layers.setLayerInset(1,inset,inset,inset,inset);
        b.setBackgroundTintList(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff),layers,null));
        b.setTextColor(running?0xff39180e:0xff002a26);
        b.setElevation(5*d);
        b.setOutlineAmbientShadowColor(running?0xffff9278:0xff42ffb9);
        b.setOutlineSpotShadowColor(running?0xffff9278:0xff42ffb9);
    }

    static final class LightBar extends Drawable {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box=new RectF();
        private Shader idle,active;
        @Override protected void onBoundsChange(Rect r){
            if(r.isEmpty())return;
            idle=new LinearGradient(r.left,0,r.right,0,new int[]{0xff335054,0xff416e68,0xff85ffcb,0xff416e68,0xff335054},
                    new float[]{0,.23f,.5f,.77f,1},Shader.TileMode.CLAMP);
            active=new LinearGradient(r.left,0,r.right,0,0xff21cda1,0xffaaffd8,Shader.TileMode.CLAMP);
        }
        @Override protected boolean onLevelChange(int level){invalidateSelf();return true;}
        @Override public void draw(Canvas c){
            if(getBounds().isEmpty())return;
            box.set(getBounds());
            float h=box.height();
            p.setShader(null);p.setColor(0xff385559);
            c.drawRoundRect(box,h,h,p);
            box.inset(h*.08f,h*.08f);
            p.setColor(0xff0c2228);c.drawRoundRect(box,h,h,p);
            box.inset(h*.29f,h*.29f);
            if(getLevel()==0){
                p.setShader(idle);
                box.inset(0,-h*.16f);p.setAlpha(35);c.drawRoundRect(box,h,h,p);
                box.inset(0,h*.16f);p.setAlpha(255);
            }else{
                p.setColor(0xff375056);c.drawRoundRect(box,h,h,p);
                box.right=box.left+box.width()*getLevel()/10000f;
                p.setShader(active);
            }
            c.drawRoundRect(box,h,h,p);
        }
        @Override public void setAlpha(int value){p.setAlpha(value);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}