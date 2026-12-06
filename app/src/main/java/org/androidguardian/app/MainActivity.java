package org.androidguardian.app;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
public class MainActivity extends Activity {
 public void onCreate(Bundle b){super.onCreate(b); render();}
 @Override public void onResume(){super.onResume();render();}
 private void render(){ScrollView scroll=new ScrollView(this); scroll.setFitsSystemWindows(true); scroll.setBackgroundColor(0xff111827); LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(32,64,32,48); scroll.addView(l); setContentView(scroll); add(l,"Android Guardian",30,0xff4ade80); add(l,"Seu Android. Sua liberdade. Sua proteção.",16,Color.WHITE); add(l,"Guardian Watch",24,0xff4ade80); AccessibilityManager m=getSystemService(AccessibilityManager.class); for(AccessibilityServiceInfo s:m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){add(l,s.getId(),16,Color.WHITE);} add(l,"Lista de serviços habilitados; não confirma conexão ativa.",14,0xffcbd5e1); for(String n:new String[]{"Guardian Battery","Guardian Shield","Guardian Cleaner","Guardian AI"}){add(l,n+" — em desenvolvimento",20,0xff60a5fa);} }
 private void add(LinearLayout l,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,16,0,16);l.addView(t);}
}
