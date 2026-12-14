package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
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
        Crest(Context c){
            super(c);
            art=BitmapFactory.decodeResource(getResources(),R.drawable.guardian_cover);
            fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(w<=0||h<=0)return;
            float scale=Math.min(w/1000f,h/448f);
            target.set(w*.5f-576*scale,h*.5f-224*scale,w*.5f+576*scale,h*.5f+224*scale);
            fade.setShader(new RadialGradient(w*.5f,h*.5f,w*.5f,
                new int[]{Color.BLACK,Color.BLACK,0},new float[]{0,.31f,1},Shader.TileMode.CLAMP));
        }
        @Override protected void onDraw(Canvas c){
            int layer=c.saveLayer(0,0,getWidth(),getHeight(),null);
            c.drawBitmap(art,source,target,paint);
            c.drawRect(0,0,getWidth(),getHeight(),fade);
            c.restoreToCount(layer);
        }
    }
}
