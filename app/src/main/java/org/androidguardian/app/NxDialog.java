package org.androidguardian.app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;

/** The two NX overlays use native labels, buttons and scrolling. */
final class NxDialog {
    private final Activity host;
    private final Dialog dialog;
    private final LinearLayout root;
    final LinearLayout content;
    private final int theme,accent;
    NxDialog(Activity host,int theme,String title,GuardianGlyph.Kind kind,String subtitle){
        this.host=host;this.theme=Math.max(0,Math.min(2,theme));accent=GuardianPanel.accent(this.theme);
        dialog=new Dialog(host);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setTitle(title);
        root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(18),dp(16),dp(16));
        root.setBackground(NxWatchStyle.surface(host,this.theme,false,26));
        LinearLayout header=new LinearLayout(host);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header,-1,-2);
        ImageView icon=icon(kind,40);icon.setBackground(NxWatchStyle.surface(host,this.theme,true,15));icon.setPadding(dp(8),dp(8),dp(8),dp(8));
        header.addView(icon,new LinearLayout.LayoutParams(dp(52),dp(52)));
        LinearLayout words=new LinearLayout(host);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(dp(12),0,0,0);header.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView head=text(words,title,21,true,Gravity.START);head.setAccessibilityHeading(true);
        if(subtitle!=null)text(words,subtitle,14,false,Gravity.START);
        View line=new View(host);line.setBackgroundColor(accent);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.setMargins(0,dp(14),0,dp(12));root.addView(line,lp);
        ScrollView scroll=new ScrollView(host){
            @Override protected void onMeasure(int w,int h){
                int limit=(int)(host.getResources().getDisplayMetrics().heightPixels*.52);
                super.onMeasure(w,MeasureSpec.makeMeasureSpec(limit,MeasureSpec.AT_MOST));
            }
        };
        content=new LinearLayout(host);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        dialog.setContentView(root);
    }
    private int dp(int value){return NxGlass.dp(host,value);}
    private ImageView icon(GuardianGlyph.Kind kind,int size){
        ImageView v=new ImageView(host);v.setImageDrawable(new GuardianGlyph(kind,accent));v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;
    }
    TextView text(LinearLayout parent,String value,int size,boolean bold,int gravity){
        TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(gravity);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding(0,dp(6),0,dp(6));parent.addView(t,-1,-2);return t;
    }
    void emptyHistory(String message){
        ImageView art=icon(GuardianGlyph.Kind.HISTORY,56);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(58),dp(58));p.gravity=Gravity.CENTER_HORIZONTAL;p.topMargin=dp(12);content.addView(art,p);
        text(content,message,17,false,Gravity.CENTER).setPadding(0,dp(14),0,dp(18));
    }
    private Button button(String title,boolean primary,Runnable action){
        Button b=new Button(host);b.setText(title);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setTextSize(16);b.setMinHeight(dp(52));b.setPadding(dp(12),dp(8),dp(12),dp(8));
        b.setBackgroundTintList(null);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),NxWatchStyle.surface(host,theme,primary,17),null));
        b.setOnClickListener(v->action.run());return b;
    }
    void item(String title,GuardianGlyph.Kind kind,Runnable action){
        Button b=button(title,false,()->{dialog.dismiss();action.run();});
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        GuardianGlyph left=new GuardianGlyph(kind,accent),right=new GuardianGlyph(GuardianGlyph.Kind.FORWARD,accent);
        left.setBounds(0,0,dp(25),dp(25));right.setBounds(0,0,dp(20),dp(20));b.setCompoundDrawablesRelative(left,null,right,null);b.setCompoundDrawablePadding(dp(12));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);content.addView(b,p);
    }
    void footer(String left,Runnable leftAction){
        LinearLayout row=new LinearLayout(host);row.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(14);root.addView(row,p);
        if(left!=null){Button clear=button(left,false,leftAction);clear.setEnabled(leftAction!=null);row.addView(clear,new LinearLayout.LayoutParams(0,-2,1));}
        Button close=button("Fechar",true,dialog::dismiss);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);if(left!=null)q.setMarginStart(dp(8));row.addView(close,q);
    }
    void dismiss(){dialog.dismiss();}
    void show(){
        if(host.isFinishing()||host.isDestroyed())return;
        dialog.show();Window w=dialog.getWindow();if(w!=null){
           w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
           w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.65f);
           int width=Math.min(host.getResources().getDisplayMetrics().widthPixels-dp(32),dp(560));
           w.setLayout(width,WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
}
