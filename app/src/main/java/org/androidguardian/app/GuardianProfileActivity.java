package org.androidguardian.app;

import android.accounts.AccountManager;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

/** Optional local Google account selection. Never authenticates or reads tokens. */
public final class GuardianProfileActivity extends Activity {
    private static final int PICK_GOOGLE=4823;
    private SharedPreferences prefs;
    private int theme;
    private int dp(int n){return NxGlass.dp(this,n);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("guardian_profile_local",MODE_PRIVATE);
        theme=GuardianPanel.index(getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",GuardianPanel.FIRST));
        if(theme<0)theme=0;
        render();
    }
    private TextView text(LinearLayout parent,String s,int size,boolean bold,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(4),0,dp(4));parent.addView(t,-1,-2);return t;
    }
    private Button action(LinearLayout parent,String caption,Runnable go){
        Button b=new Button(this);b.setText(caption);b.setAllCaps(false);
        b.setTextColor(Color.WHITE);b.setTextSize(16);b.setMinHeight(dp(52));
        b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setBackgroundTintList(null);
        b.setBackground(NxGlass.button(this,theme,18));b.setOnClickListener(v->go.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);parent.addView(b,lp);return b;
    }
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackground(NxGlass.backdrop(theme));
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(b.left,b.top,b.right,b.bottom);return i;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(body);
        Button back=action(body,"‹  Android Guardian",this::finish);
        back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(18),dp(18),dp(18));
        card.setBackground(NxGlass.surface(this,theme,false,24));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(18);body.addView(card,cp);
        ImageView icon=new ImageView(this);icon.setImageDrawable(new GuardianGlyph(GuardianGlyph.Kind.NX_PROFILE,GuardianPanel.accent(theme)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(icon,new LinearLayout.LayoutParams(dp(46),dp(46)));
        text(card,"Minha conta Guardian",24,true,Color.WHITE);
        String email=prefs.getString("email","");
        text(card,email.isEmpty()?"Nenhuma conta selecionada":"Perfil local: "+email,17,true,GuardianPanel.accent(theme));
        text(card,"Escolha uma conta do Google já disponível no Android para identificar seu perfil no Guardian. O perfil é opcional.",15,false,0xffd4dfec);
        Button google=action(card,email.isEmpty()?"Escolher conta Google":"Trocar conta Google",this::chooseGoogle);
        android.graphics.drawable.Drawable logo=getDrawable(R.drawable.universal_google);
        logo.setBounds(0,0,dp(28),dp(28));google.setCompoundDrawablesRelative(logo,null,null,null);google.setCompoundDrawablePadding(dp(10));
        if(!email.isEmpty())action(card,"Desvincular perfil local",()->new AlertDialog.Builder(this)
            .setTitle("Desvincular perfil?")
            .setMessage("Remove somente a seleção local do Guardian. A conta Google permanece no Android e os ajustes do Guardian não são apagados.")
            .setNegativeButton("Cancelar",null)
            .setPositiveButton("Desvincular",(d,n)->{prefs.edit().remove("email").apply();render();}).show());
        text(card,"Login autenticado e backup na nuvem: ainda indisponíveis. O Guardian não pede senhas, não consulta tokens, não envia o e-mail e não sincroniza configurações.",14,false,0xffd4dfec);
        setContentView(scroll);scroll.requestApplyInsets();
    }
    private void chooseGoogle(){
        try{
            Intent picker=AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null);
            startActivityForResult(picker,PICK_GOOGLE);
        }catch(ActivityNotFoundException|SecurityException e){
            Toast.makeText(this,"Seletor indisponível. Confira as contas Google nos ajustes do Android.",Toast.LENGTH_LONG).show();
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK_GOOGLE||result!=RESULT_OK||data==null)return;
        String name=data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        String type=data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE);
        if(!GuardianUniversalInfo.validGoogleSelection(type,name)){
            Toast.makeText(this,"Nenhuma conta Google válida foi selecionada.",Toast.LENGTH_LONG).show();return;
        }
        prefs.edit().putString("email",name).apply();render();
    }
}
