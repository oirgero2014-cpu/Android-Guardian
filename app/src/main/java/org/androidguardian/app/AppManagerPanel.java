package org.androidguardian.app;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.text.*;
import java.util.*;

final class AppManagerPanel {
 private final Activity a;
 private final PackageManager pm;
 private final List<ApplicationInfo> apps=new ArrayList<>();
 private final Set<String> selected=new LinkedHashSet<>();
 private LinearLayout rows;
 private EditText search;
 private Spinner filter;
 AppManagerPanel(Activity a){this.a=a;pm=a.getPackageManager();}
 private int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
 private boolean system(ApplicationInfo i){return (i.flags & (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;}
 private String label(ApplicationInfo i){return i.loadLabel(pm).toString();}
 private void open(ApplicationInfo i,boolean uninstall){
  try{a.startActivity(new Intent(uninstall?Intent.ACTION_DELETE:Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",i.packageName,null)));}
  catch(RuntimeException e){Toast.makeText(a,"Operação indisponível no Android.",Toast.LENGTH_LONG).show();}
 }
 void show(){
  apps.clear();apps.addAll(pm.getInstalledApplications(0));apps.sort(Comparator.comparing(this::label,String.CASE_INSENSITIVE_ORDER));
  LinearLayout root=new LinearLayout(a);root.setOrientation(1);root.setPadding(dp(12),dp(8),dp(12),dp(8));
  search=new EditText(a);search.setSingleLine(true);search.setHint("Pesquisar nome ou pacote");root.addView(search);
  filter=new Spinner(a);ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"Todos","Sistema","Instalados"});filter.setAdapter(adapter);root.addView(filter);
  TextView info=new TextView(a);info.setText("Selecione um aplicativo. Limpeza de cache e parada são feitas nas configurações do Android.");root.addView(info);
  ScrollView scroll=new ScrollView(a);rows=new LinearLayout(a);rows.setOrientation(1);scroll.addView(rows);root.addView(scroll,new LinearLayout.LayoutParams(-1,dp(320)));
  Button clean=new Button(a);clean.setText("Limpar cache / gerenciar");root.addView(clean);clean.setOnClickListener(v->action(false));
  Button delete=new Button(a);delete.setText("Desinstalar");root.addView(delete);delete.setOnClickListener(v->action(true));
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int af){} public void onTextChanged(CharSequence s,int st,int before,int count){refresh();} public void afterTextChanged(Editable e){}});
  filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,android.view.View v,int pos,long id){refresh();}public void onNothingSelected(AdapterView<?> p){}});
  refresh();new AlertDialog.Builder(a).setTitle("Guardian Manager").setView(root).setPositiveButton("Fechar",null).show();
 }
 private void refresh(){
  rows.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT);int f=filter.getSelectedItemPosition();
  for(ApplicationInfo i:apps){
   if((f==1&&!system(i))||(f==2&&system(i)))continue;
   String name=label(i);if(!(name+" "+i.packageName).toLowerCase(Locale.ROOT).contains(q))continue;
   LinearLayout row=new LinearLayout(a);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(8),dp(8),dp(8));
   GradientDrawable bg=new GradientDrawable();bg.setColor(0xff273449);bg.setCornerRadius(dp(12));row.setBackground(bg);
   ImageView icon=new ImageView(a);icon.setImageDrawable(i.loadIcon(pm));row.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
   TextView t=new TextView(a);t.setText(name+"\n"+i.packageName+"\n"+(system(i)?"Sistema":"Instalado"));t.setTextColor(Color.WHITE);t.setPadding(dp(8),0,0,0);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
   CheckBox c=new CheckBox(a);c.setChecked(selected.contains(i.packageName));c.setOnCheckedChangeListener((b,on)->{if(on)selected.add(i.packageName);else selected.remove(i.packageName);});row.addView(c);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));rows.addView(row,lp);
  }
 }
 private void action(boolean uninstall){
  if(selected.size()!=1){Toast.makeText(a,"Selecione exatamente um aplicativo para esta operação.",Toast.LENGTH_LONG).show();return;}
  String pkg=selected.iterator().next();for(ApplicationInfo i:apps){if(!pkg.equals(i.packageName))continue;
   if(uninstall&&(system(i)||pkg.equals(a.getPackageName()))){Toast.makeText(a,"Desinstalação bloqueada para este aplicativo.",Toast.LENGTH_LONG).show();return;}
   new AlertDialog.Builder(a).setTitle(label(i)).setMessage(uninstall?"Desinstalar pode apagar dados do aplicativo. Confirme também na tela do Android.":"O Android abrirá os detalhes do aplicativo. Limpar cache é diferente de apagar dados. Forçar parada pode interromper serviços.").setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->open(i,uninstall)).show();return;
  }
 }
}
