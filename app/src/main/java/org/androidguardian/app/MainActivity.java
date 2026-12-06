package org.androidguardian.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.provider.Settings;
import android.content.pm.ServiceInfo;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {
 private String serviceKey(AccessibilityServiceInfo s){ServiceInfo i=s.getResolveInfo().serviceInfo;return new android.content.ComponentName(i.packageName,i.name).flattenToString();}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);}
 @Override public void onResume(){super.onResume();render();}
 private void render(){
  ScrollView scroll=new ScrollView(this);
  scroll.setFitsSystemWindows(true);
  scroll.setBackgroundColor(0xff111827);
  LinearLayout l=new LinearLayout(this);
  l.setOrientation(LinearLayout.VERTICAL);
  l.setPadding(dp(16),dp(24),dp(16),dp(24));
  scroll.addView(l);setContentView(scroll);
  add(l,"Android Guardian",30,0xff4ade80);
  add(l,"Seu Android. Sua liberdade. Sua proteção.",16,Color.WHITE);
  add(l,"Guardian Watch",24,0xff4ade80);
  AccessibilityManager m=getSystemService(AccessibilityManager.class);
  Set<String> enabled=new HashSet<>();
  for(AccessibilityServiceInfo s:m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) enabled.add(serviceKey(s));
  java.util.List<AccessibilityServiceInfo> installed=m.getInstalledAccessibilityServiceList();
  add(l,"Habilitados: "+enabled.size()+" | Detectados: "+installed.size(),18,Color.WHITE);
  add(l,"A consulta não confirma conexão ativa.",14,0xffcbd5e1);
  Button refresh=new Button(this);refresh.setText("Atualizar consulta");refresh.setOnClickListener(v->render());l.addView(refresh);
  Button settings=new Button(this);settings.setText("Configurações de acessibilidade");settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));l.addView(settings);
  for(AccessibilityServiceInfo s:installed){
   ServiceInfo info=s.getResolveInfo().serviceInfo;
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));
   GradientDrawable bg=new GradientDrawable();bg.setColor(0xff1f2937);bg.setCornerRadius(dp(12));card.setBackground(bg);
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(8),0,0);l.addView(card,cp);
   LinearLayout heading=new LinearLayout(this);heading.setOrientation(LinearLayout.HORIZONTAL);card.addView(heading);
   ImageView icon=new ImageView(this);icon.setImageDrawable(info.applicationInfo.loadIcon(getPackageManager()));icon.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);heading.addView(icon,new LinearLayout.LayoutParams(dp(40),dp(40)));
   add(heading,info.applicationInfo.loadLabel(getPackageManager()).toString(),18,Color.WHITE);
   add(card,s.getResolveInfo().loadLabel(getPackageManager()).toString(),14,0xffcbd5e1);
   boolean on=enabled.contains(serviceKey(s));
   add(card,on?"Habilitado — conexão não verificada":"Desabilitado",16,on?0xff60a5fa:0xffcbd5e1);
   add(card,info.packageName,12,0xffcbd5e1);
  }
  Button about=new Button(this);about.setText("Sobre o aplicativo");about.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("Android Guardian").setMessage("Seu Android. Sua liberdade. Sua proteção.\n\nIdealizado por Rogério dos Santos.\n\nUm projeto inspirado por Deus e desenvolvido com a colaboração da inteligência artificial do ChatGPT, com o propósito de ajudar pessoas.\n\nDe Nova Almeida, Serra – Espírito Santo, para o mundo!\n\nTudo posso naquele que me fortalece. — Filipenses 4:13\n\nPara honra e glória de Deus!").setPositiveButton("Fechar",null).show());l.addView(about);
  for(String n:new String[]{"Guardian Battery","Guardian Shield","Guardian Cleaner","Guardian Manager","Guardian AI"})add(l,n+" — em desenvolvimento",20,0xff60a5fa);
 }
 private void add(LinearLayout l,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));l.addView(t);}
}
