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
        int top=blend(base,accent,bright?.62f:.45f);
        int middle=blend(base,accent,bright?.12f:.05f);
        int bottom=blend(base,accent,bright?.58f:.42f);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,middle,bottom});
        g.setCornerRadius(dp(c,theme==1?Math.max(radius,24):radius));g.setStroke(dp(c,1),blend(accent,Color.WHITE,.34f));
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
                if(theme==1){
                    for(int side=0;side<2;side++){
                        for(int i=0;i<9;i++){
                            float d=i*w*.019f;
                            Path wave=new Path();
                            if(side==0){wave.moveTo(-w*.12f,h*.25f+d);wave.cubicTo(w*.48f,h*.04f+d,w*.05f,h*.58f+d,w*.68f,h*.76f+d);}
                            else{wave.moveTo(w*1.1f,h*.32f+d);wave.cubicTo(w*.42f,h*.50f+d,w*1.1f,h*.75f+d,w*.25f,h+d);}
                            p.setStyle(Paint.Style.STROKE);
                            p.setStrokeWidth(w*.014f);p.setShader(null);p.setColor(0x182B80FF);c.drawPath(wave,p);
                            p.setStrokeWidth(w*.0025f);p.setColor(i%3==0?0xAA69D9FF:0x55418BFF);c.drawPath(wave,p);
                        }
                    }
                    p.setStyle(Paint.Style.FILL);
                }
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
