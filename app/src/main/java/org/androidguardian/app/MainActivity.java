package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.os.UserHandle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.provider.Settings;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
 private static final int GREEN=0xff4ade80, SUB=0xffcbd5e1, BLUE=0xff60a5fa;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private WatchSnapshot advanced;
 private boolean pending, bound, destroyed;
 private int generation;
 private String message="Modo básico — sem acesso privilegiado.";
 private ScrollView scroll;
 private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
     new ComponentName("org.androidguardian.app",GuardianDiagnostics.class.getName()))
     .daemon(false).processNameSuffix("guardian_diagnostics").version(2);
 private final Shizuku.OnRequestPermissionResultListener permissionListener=(code,result)->{
   if(code!=42 || destroyed)return;
   if(result==PackageManager.PERMISSION_GRANTED) beginDiagnostic();
   else {pending=false;message="Acesso Shizuku não autorizado. Modo básico disponível.";render();}
 };
 private final Shizuku.OnBinderDeadListener deadListener=()->{
   if(destroyed)return;
   generation++; pending=false; bound=false; advanced=null;
   message="Conexão Shizuku perdida. Modo básico disponível.";render();
 };
 private final ServiceConnection connection=new ServiceConnection(){
   @Override public void onServiceConnected(ComponentName name,IBinder binder){
     if(!pending || destroyed)return;
     final int request=generation;
     final IGuardianDiagnostics remote=IGuardianDiagnostics.Stub.asInterface(binder);
     worker.execute(()->{
       WatchSnapshot result;
       try {result=WatchSnapshot.parse(remote.readAccessibility());}
       catch(Exception e){result=WatchSnapshot.parse("");}
       final WatchSnapshot snapshot=result;
       handler.post(()->finishDiagnostic(request,snapshot));
     });
   }
   @Override public void onServiceDisconnected(ComponentName name){
     if(pending && !destroyed)finishDiagnostic(generation,WatchSnapshot.parse(""));
   }
 };
 @Override public void onCreate(Bundle b){
   super.onCreate(b);
   Shizuku.addRequestPermissionResultListener(permissionListener);
   Shizuku.addBinderDeadListener(deadListener);
 }
 @Override public void onResume(){super.onResume();advanced=null;if(!pending)message="Modo básico — consulta atualizada.";render();}
 @Override public void onDestroy(){
   destroyed=true;generation++;pending=false;handler.removeCallbacksAndMessages(null);
   Shizuku.removeRequestPermissionResultListener(permissionListener);
   Shizuku.removeBinderDeadListener(deadListener);
   unbindDiagnostic();worker.shutdownNow();super.onDestroy();
 }
 private void requestDiagnostic(){
   if(pending)return;
   advanced=null;
   if(!android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0))){
     message="Diagnóstico avançado disponível apenas no usuário principal nesta versão.";render();return;
   }
   try {
     if(!Shizuku.pingBinder() || Shizuku.isPreV11() || Shizuku.getVersion()<13){
       message="Inicie o Shizuku compatível (servidor v13 ou superior). Modo básico disponível.";render();return;
     }
     if(Shizuku.getUid()!=2000){
       message="Nesta versão experimental, apenas Shizuku iniciado via ADB (sem root).";render();return;
     }
     if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){
       Shizuku.requestPermission(42);return;
     }
     beginDiagnostic();
   }catch(RuntimeException e){message="Shizuku indisponível. Modo básico disponível.";render();}
 }
 private void beginDiagnostic(){
   if(pending || destroyed)return;
   pending=true;advanced=null;final int request=++generation;
   message="Consultando o Android via Shizuku…";render();
   try{
     bound=true;
     Shizuku.bindUserService(args,connection);
     handler.postDelayed(()->{
       if(pending && request==generation)finishDiagnostic(request,WatchSnapshot.parse(""));
     },15000);
   }catch(RuntimeException e){finishDiagnostic(request,WatchSnapshot.parse(""));}
 }
 private void unbindDiagnostic(){
   if(!bound)return;
   bound=false;
   try{Shizuku.unbindUserService(args,connection,true);}catch(RuntimeException ignored){}
 }
 private void finishDiagnostic(int request,WatchSnapshot snapshot){
   if(destroyed || request!=generation || !pending)return;
   pending=false;generation++;unbindDiagnostic();
   advanced=snapshot.isComplete()?snapshot:null;
   message=advanced!=null?"Consulta Shizuku concluída — "+java.text.DateFormat.getTimeInstance().format(new java.util.Date()):
       "Diagnóstico indisponível ou formato não reconhecido. Nenhuma falha presumida.";
   if(advanced!=null)recordDiagnostic(advanced);
   render();
 }
 private void recordDiagnostic(WatchSnapshot snapshot){
   StringBuilder broken=new StringBuilder();
   for(String component:snapshot.enabledComponents()){
     if(snapshot.status(component)==WatchStatus.State.INTERRUPTED){
       if(broken.length()>0)broken.append(", ");
       broken.append(component);
     }
   }
   String entry=java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())+
     " — "+snapshot.enabledComponents().size()+" habilitados; "+
     (broken.length()==0?"nenhuma falha registrada":("falhas: "+broken));
   android.content.SharedPreferences prefs=getSharedPreferences("guardian_history",MODE_PRIVATE);
   String old=prefs.getString("entries","");
   String[] lines=(entry+"\n"+old).split("\n");
   StringBuilder bounded=new StringBuilder();
   for(int i=0;i<Math.min(lines.length,20);i++)bounded.append(lines[i]).append('\n');
   prefs.edit().putString("entries",bounded.toString()).apply();
 }
 private void showHistory(){
   android.content.SharedPreferences prefs=getSharedPreferences("guardian_history",MODE_PRIVATE);
   String entries=prefs.getString("entries","");
   new AlertDialog.Builder(this).setTitle("Histórico local")
     .setMessage(entries.isEmpty()?"Nenhum diagnóstico avançado registrado.":entries)
     .setNeutralButton("Limpar",(d,w)->prefs.edit().remove("entries").apply())
     .setPositiveButton("Fechar",null).show();
 }
 private String key(AccessibilityServiceInfo s){
   ServiceInfo i=s.getResolveInfo().serviceInfo;
   return ServiceComponents.normalize(i.packageName+"/"+i.name);
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private Set<String> readSettings(){
   try{return ServiceComponents.parseSetting(Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));}
   catch(RuntimeException e){return null;}
 }
 private String statusLabel(WatchStatus.State state){
   switch(state){
     case DISABLED:return "Desabilitado";
     case CONNECTED:return "Reportado pela API — funcionamento não testado";
     case BINDING:return "Em conexão";
     case INTERRUPTED:return "Falha registrada pelo Android";
     case ENABLED_UNVERIFIED:return "Habilitado — conexão não confirmada";
     default:return "Estado desconhecido";
   }
 }
 private void render(){
   if(destroyed)return;
   int previous=scroll==null?0:scroll.getScrollY();
   scroll=new ScrollView(this);scroll.setFitsSystemWindows(true);scroll.setBackgroundColor(0xff111827);
   LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
   l.setPadding(dp(16),dp(24),dp(16),dp(24));scroll.addView(l);setContentView(scroll);
   add(l,"Android Guardian",30,GREEN);
   add(l,"Seu Android. Sua liberdade. Sua proteção.",16,Color.WHITE);
   add(l,"Guardian Watch",24,GREEN);
   AccessibilityManager m=getSystemService(AccessibilityManager.class);
   Set<String> api=new LinkedHashSet<>();
   Map<String,AccessibilityServiceInfo> installed=new LinkedHashMap<>();
   if(m!=null){
     try{
       for(AccessibilityServiceInfo s:m.getInstalledAccessibilityServiceList())if(key(s)!=null)installed.put(key(s),s);
       for(AccessibilityServiceInfo s:m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
         if(key(s)!=null){api.add(key(s));installed.put(key(s),s);}
       }
     }catch(RuntimeException ignored){}
   }
   Set<String> configured=advanced==null?readSettings():advanced.enabledComponents();
   Set<String> all=new LinkedHashSet<>();
   if(configured!=null)all.addAll(configured);
   all.addAll(api);all.addAll(installed.keySet());
   add(l,"Habilitados: "+(configured==null?"?":configured.size())+" | Reportados pela API: "+api.size(),18,Color.WHITE);
   add(l,message,14,SUB);
   add(l,"A conexão não garante funcionamento. Serviços omitidos pela API não são automaticamente considerados em falha.",14,SUB);
   button(l,"Atualizar consulta básica",()->{advanced=null;message="Modo básico — consulta atualizada.";render();});
   Button diagnostic=button(l,"Diagnóstico via Shizuku",this::requestDiagnostic);diagnostic.setEnabled(!pending);
   button(l,"Configurações de acessibilidade",this::openAccessibility);
   button(l,"Histórico de diagnósticos",this::showHistory);
   int failures=0;
   for(String component:all){
     AccessibilityServiceInfo service=installed.get(component);
     WatchStatus.State state=advanced!=null?advanced.status(component,api.contains(component)):
          WatchStatus.classify(configured==null?(api.contains(component)?Boolean.TRUE:null):configured.contains(component),
          api.contains(component)?Boolean.TRUE:null,null,null);
     if(state==WatchStatus.State.INTERRUPTED)failures++;
     LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));
     GradientDrawable bg=new GradientDrawable();bg.setColor(0xff1f2937);bg.setCornerRadius(dp(12));card.setBackground(bg);
     LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(8),0,0);l.addView(card,cp);
     String label=component.substring(0,component.indexOf('/'));
     if(service!=null){
       try{
         ServiceInfo info=service.getResolveInfo().serviceInfo;
         label=info.applicationInfo.loadLabel(getPackageManager()).toString();
         add(card,label,18,Color.WHITE);
         add(card,service.getResolveInfo().loadLabel(getPackageManager()).toString(),14,SUB);
       }catch(RuntimeException e){add(card,label,18,Color.WHITE);}
     }else add(card,label,18,Color.WHITE);
     int color=state==WatchStatus.State.INTERRUPTED?0xfffca5a5:state==WatchStatus.State.CONNECTED?GREEN:state==WatchStatus.State.BINDING?0xfffbbf24:BLUE;
     add(card,statusLabel(state),16,color);
     add(card,component,12,SUB);
     if(state==WatchStatus.State.INTERRUPTED){
       final String name=label;
       button(card,"Recuperação assistida",()->new AlertDialog.Builder(this)
         .setTitle("Guardian Recovery — "+name)
         .setMessage("O Android registrou falha neste serviço. Nas configurações, confirme que é o serviço correto e, somente se desejar, desative e reative esse serviço. Não altere os demais. Ao retornar, execute o diagnóstico Shizuku novamente. O Guardian não altera permissões automaticamente.")
         .setNegativeButton("Cancelar",null).setPositiveButton("Abrir configurações",(d,w)->openAccessibility()).show());
     }
   }
   if(advanced!=null)add(l,"Falhas registradas nesta consulta: "+failures,18,failures>0?0xfffca5a5:GREEN);
   button(l,"Sobre o aplicativo",()->new AlertDialog.Builder(this).setTitle("Android Guardian")
    .setMessage("Seu Android. Sua liberdade. Sua proteção.\n\nIdealizado por Rogério dos Santos.\n\nUm projeto inspirado por Deus e desenvolvido com a colaboração da inteligência artificial do ChatGPT, com o propósito de ajudar pessoas.\n\nDe Nova Almeida, Serra – Espírito Santo, para o mundo!\n\nTudo posso naquele que me fortalece. — Filipenses 4:13\n\nPara honra e glória de Deus!")
    .setPositiveButton("Fechar",null).show());
   for(String n:new String[]{"Guardian Battery","Guardian Shield","Guardian Cleaner","Guardian Manager","Guardian AI"})add(l,n+" — em desenvolvimento",20,BLUE);
   scroll.post(()->{if(!destroyed)scroll.scrollTo(0,previous);});
 }
 private void openAccessibility(){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
 private Button button(LinearLayout l,String text,Runnable run){
   Button b=new Button(this);b.setText(text);b.setOnClickListener(v->run.run());l.addView(b);return b;
 }
 private void add(LinearLayout l,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));l.addView(t);}
}
