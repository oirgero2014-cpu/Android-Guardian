package org.androidguardian.app;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.View;

/** Native NX Glass surfaces. Text and controls remain independently accessible. */
final class NxGlass {
    private NxGlass(){}
    static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    static int blend(int a,int b,float amount){
        return Color.rgb(Math.round(Color.red(a)*(1-amount)+Color.red(b)*amount),
            Math.round(Color.green(a)*(1-amount)+Color.green(b)*amount),
            Math.round(Color.blue(a)*(1-amount)+Color.blue(b)*amount));
    }
    static GradientDrawable surface(Context c,int theme,boolean bright,int radius){
        int base=GuardianPanel.base(theme),accent=GuardianPanel.accent(theme);
        int top=blend(base,accent,bright?.50f:.38f);
        int middle=blend(base,accent,bright?.12f:.05f);
        int bottom=blend(base,accent,bright?.48f:.27f);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,middle,bottom});
        g.setCornerRadius(dp(c,radius));g.setStroke(dp(c,1),blend(accent,Color.WHITE,.34f));
        return g;
    }
    static RippleDrawable button(Context c,int theme,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x44ffffff),surface(c,theme,true,radius),null);
    }
    static void glow(View v,int accent,int dp){
        v.setElevation(NxGlass.dp(v.getContext(),dp));
        v.setOutlineAmbientShadowColor(accent);v.setOutlineSpotShadowColor(accent);
    }
    static Drawable backdrop(int theme){
        int base=GuardianPanel.base(theme),accent=GuardianPanel.accent(theme);
        return new Drawable(){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override public void draw(Canvas c){
                Rect b=getBounds();float w=b.width(),h=b.height();
                if(w<=0||h<=0)return;
                int save=c.save();c.translate(b.left,b.top);
                p.setShader(new LinearGradient(0,0,w,h,new int[]{blend(base,accent,.18f),base,blend(base,accent,.12f)},null,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h,p);
                Path upper=new Path();upper.moveTo(0,0);upper.lineTo(w*.64f,0);upper.quadTo(w*.29f,h*.065f,0,h*.16f);upper.close();
                p.setShader(new LinearGradient(0,0,w*.5f,h*.17f,new int[]{accent,blend(base,accent,.35f),base},null,Shader.TileMode.CLAMP));
                c.drawPath(upper,p);
                Path lower=new Path();lower.moveTo(w,h*.80f);lower.quadTo(w*.73f,h*.92f,w*.16f,h);lower.lineTo(w,h);lower.close();
                p.setShader(new LinearGradient(w,h*.80f,w*.30f,h,blend(base,accent,.65f),base,Shader.TileMode.CLAMP));c.drawPath(lower,p);
                p.setShader(null);c.restoreToCount(save);
            }
            @Override public void setAlpha(int a){p.setAlpha(a);}
            @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
            @Override public int getOpacity(){return PixelFormat.OPAQUE;}
        };
    }
    static int heroArt(int theme){return new int[]{R.drawable.nx_hero_esmeralda,R.drawable.nx_hero_titanium,R.drawable.nx_hero_aurora}[theme];}
    static int accessArt(int theme){return new int[]{R.drawable.nx_access_esmeralda,R.drawable.nx_access_titanium,R.drawable.nx_access_aurora}[theme];}
    static int carArt(int theme){
        return new int[]{R.drawable.nx_car_esmeralda,R.drawable.nx_car_titanium,R.drawable.nx_car_aurora}[theme];
    }
}
