package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.view.View;
import android.widget.*;

/** Non-automated, local guidance. No AI is claimed until a validated model exists. */
final class GuardianSafetyDialog {
    static int color(GuardianSafety.Level level){
        return level==GuardianSafety.Level.GREEN?0xff62f3a3:level==GuardianSafety.Level.YELLOW?0xffffd166:0xffff8585;
    }
    static void explain(Activity activity,GuardianSafety.Operation op){
        new AlertDialog.Builder(activity)
            .setTitle(GuardianSafety.label(op.level)+"\n"+op.title)
            .setMessage(op.description())
            .setPositiveButton("Entendi",null).show();
    }
    static void confirm(Activity activity,GuardianSafety.Operation op,String target,Runnable action){
        if(activity.isFinishing()||activity.isDestroyed())return;
        GuardianCopy.Lang language=GuardianCopy.Lang.from(activity.getSharedPreferences("guardian_ui",Activity.MODE_PRIVATE).getString("language",null));
        if(op.level==GuardianSafety.Level.RED&&language!=GuardianCopy.Lang.PT&&language!=GuardianCopy.Lang.PTPT){
            new AlertDialog.Builder(activity).setTitle("High-risk operation · blocked")
                .setMessage("Safety instructions are currently available in Portuguese only. High-risk actions remain blocked in other navigation languages. Change the language only if you understand Portuguese.")
                .setPositiveButton("OK",null).show();return;
        }
        LinearLayout content=new LinearLayout(activity);content.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(20*activity.getResources().getDisplayMetrics().density);
        content.setPadding(pad,pad/2,pad,pad/2);
        TextView description=new TextView(activity);
        description.setText(GuardianSafety.label(op.level)+"\n"+target+"\n\n"+op.description());
        content.addView(description);
        CheckBox ack=new CheckBox(activity);ack.setText("Li e compreendi os riscos e autorizo esta operação.");
        if(op.level==GuardianSafety.Level.RED)content.addView(ack);
        ScrollView scroll=new ScrollView(activity);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(activity).setTitle(op.title).setView(scroll)
            .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",null).create();
        dialog.setOnShowListener(d->{
            Button proceed=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            proceed.setEnabled(GuardianSafety.canProceed(op.level,ack.isChecked()));
            ack.setOnCheckedChangeListener((v,checked)->proceed.setEnabled(GuardianSafety.canProceed(op.level,checked)));
            proceed.setOnClickListener(v->{
                if(!GuardianSafety.canProceed(op.level,ack.isChecked())||activity.isFinishing()||activity.isDestroyed())return;
                dialog.dismiss();action.run();
            });
        });
        dialog.show();
    }
    private GuardianSafetyDialog(){}
}
