package org.androidguardian.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/** Watch-only styling, separate from the approved home screen. */
final class NxWatchStyle {
    static int theme(int saved,int home){
        if(saved>=0&&saved<3)return saved;
        int index=GuardianPanel.index(home);
        return index<0?0:index;
    }
    static int cyan(int theme){return new int[]{0xff5fffc1,0xff46d8ff,0xff20d8ff}[theme];}
    static GradientDrawable surface(Context c,int theme,boolean bright,int radius){
        int base=GuardianPanel.base(theme),accent=GuardianPanel.accent(theme),cyan=cyan(theme);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{
            NxGlass.blend(base,accent,bright?.42f:.29f),
            NxGlass.blend(base,accent,.05f),
            NxGlass.blend(base,cyan,bright?.42f:.23f)});
        g.setCornerRadius(NxGlass.dp(c,radius));
        g.setStroke(NxGlass.dp(c,1),theme==1?0xffb8d9f5:NxGlass.blend(accent,Color.WHITE,.20f));
        return g;
    }
    private NxWatchStyle(){}
}
