package org.androidguardian.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.*;
import android.widget.*;

/** A searchable, local assistant based on reviewed rules; never executes an operation. */
public final class GuardianHelpActivity extends Activity {
    private GuardianToolScreen ui;private LinearLayout results;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=new GuardianToolScreen(this,"Assistente Guardian","Orientação local por regras de segurança. Pesquise uma dúvida; nenhuma ação será executada. IA generativa ainda não integrada.");
        EditText query=new EditText(this);query.setSingleLine(true);query.setTextColor(ui.foreground);query.setHintTextColor(ui.muted);query.setHint("Ex.: bateria, dados, acessibilidade, APK");ui.body.addView(query);
        results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);ui.body.addView(results);
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){display(s.toString());}
            public void afterTextChanged(Editable e){}
        });
        display("");
    }
    private void display(String q){
        results.removeAllViews();int n=0;
        for(GuardianSafety.Operation op:GuardianSafety.Operation.values()){
            if(!QuickAccessModel.matches(op.title+" "+op.purpose+" "+op.risk+" "+op.undo,"",q))continue;
            n++;LinearLayout card=ui.card(results);
            card.addView(ui.text(op.title,18,true));
            card.addView(ui.text(GuardianSafety.label(op.level),14,true));
            ui.button(card,"Ver benefício, risco e restauração",false,()->GuardianSafetyDialog.explain(this,op));
        }
        if(n==0)results.addView(ui.text("Nenhuma orientação encontrada. Tente uma palavra-chave. O assistente não deve inventar instruções.",15,false));
    }
}
