package org.androidguardian.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Native translucent cards, adapting the new tools to the user's theme. */
final class GuardianToolScreen {
    final Activity activity; final LinearLayout body; final int foreground, muted, green; final boolean light,violet;
    GuardianToolScreen(Activity a,String title,String subtitle){
        activity=a;
        int appearance=a.getSharedPreferences("guardian_ui",Activity.MODE_PRIVATE).getInt("appearance",0);
        violet=appearance==3;light=appearance==2;foreground=light?0xff173226:Color.WHITE;muted=light?0xff435e50:violet?0xffd1c6e7:0xffb8ccc2;green=light?0xff08733f:violet?0xffc5a4ff:0xff62f3a3;
        LinearLayout root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(violet?GuardianStyle.violetBackdrop():light?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfff9fffc,0xffd9eae0}):appearance==1?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff212a29,0xff080b0c}):GuardianStyle.backdrop());
        root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(bars.left+dp(14),bars.top+dp(12),bars.right+dp(14),bars.bottom+dp(12));return i;
        });
        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(a);back.setText("‹");back.setContentDescription("Voltar");style(back,false);
        header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));back.setOnClickListener(v->a.finish());
        TextView name=text(title,22,true);name.setPadding(dp(10),0,0,0);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));root.addView(header);
        TextView explanation=text(subtitle,14,false);explanation.setTextColor(muted);explanation.setPadding(dp(4),dp(12),dp(4),dp(12));root.addView(explanation);
        ScrollView scroll=new ScrollView(a);body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        a.setContentView(root);root.requestApplyInsets();
        WindowInsetsController controller=a.getWindow().getInsetsController();
        if(controller!=null){int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;controller.setSystemBarsAppearance(light?flags:0,flags);}
        if(android.animation.ValueAnimator.areAnimatorsEnabled()){body.setAlpha(.88f);body.animate().alpha(1f).setDuration(180).start();}
    }
    int dp(int v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
    TextView text(String s,int size,boolean bold){TextView t=new TextView(activity);t.setText(s);t.setTextColor(foreground);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    GradientDrawable panel(){if(violet)return GuardianStyle.violetGlass(activity,false);if(!light)return GuardianStyle.glass(activity,false);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfaffffff,0xffe1f0e7});bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0xffa2c7b1);return bg;}
    void style(Button b,boolean primary){b.setAllCaps(false);b.setMinHeight(dp(48));b.setTextColor(foreground);b.setBackground(panel());if(primary)GuardianStyle.primary(b,false);}
    Button button(LinearLayout parent,String text,boolean primary,Runnable action){Button b=new Button(activity);b.setText(text);style(b,primary);b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);parent.addView(b,p);return b;}
    LinearLayout card(LinearLayout parent){LinearLayout box=new LinearLayout(activity);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(14),dp(12),dp(14),dp(12));box.setBackground(panel());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);parent.addView(box,p);return box;}
}
