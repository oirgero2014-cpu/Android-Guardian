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
 private int filter=0;
 private TextView monitorLabel;
 private Button monitorButton;
 private Button bootButton;
 private Button reviewButton;
 private final Runnable monitorUi=new Runnable(){public void run(){updateMonitorUi();handler.postDelayed(this,1000);}};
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
 @Override public void onResume(){super.onResume();GuardianMonitorService.onActivityResumed();advanced=null;if(!pending)message="Modo básico — consulta atualizada.";render();handler.removeCallbacks(monitorUi);handler.post(monitorUi);}
 @Override public void onPause(){handler.removeCallbacks(monitorUi);super.onPause();}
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
 private void recordDiagnostic(WatchSnapshot snapshot){ DiagnosticHistory.record(this,"Manual",snapshot); }
 private void updateMonitorUi(){
   if(monitorLabel!=null){
     boolean running=GuardianMonitorService.active;
     String status=GuardianMonitorService.summary;
     status+="\nRetomada após reiniciar: "+MonitorPreferences.authorization(this)
       +"\nÚltima inicialização: "+MonitorPreferences.lastBoot(this)
       +"\nÚltima tentativa de monitoramento: "+MonitorPreferences.lastStart(this);
     if(running){
       long age=MonitorFreshness.ageSeconds(GuardianMonitorService.lastSuccessfulReading,android.os.SystemClock.elapsedRealtime());
       if(age<0)status+="\nAguardando primeira consulta avançada válida.";
       else if(MonitorFreshness.isStale(age))status+="\nDados desatualizados (há "+age+" s). Não presumir proteção.";
       else status+="\nÚltima consulta avançada válida há "+age+" s.";
       monitorLabel.setTextColor(age<0 || MonitorFreshness.isStale(age)?0xfffbbf24:SUB);
     }else monitorLabel.setTextColor(SUB);
     monitorLabel.setText(status);
   }
   if(bootButton!=null)bootButton.setText(MonitorPreferences.enabled(this)?"Desativar retomada automática":"Ativar retomada automática");
   if(reviewButton!=null)reviewButton.setEnabled(!pending);
   if(monitorButton!=null)monitorButton.setText(GuardianMonitorService.active?"Parar monitoramento":"Iniciar monitoramento");
 }
 private void toggleMonitor(){
   if(GuardianMonitorService.active){
     saveResumeChoice(false);
     startService(new Intent(this,GuardianMonitorService.class).setAction(GuardianMonitorService.STOP));return;
   }
   CheckBox resume=new CheckBox(this);
   resume.setText("Retomar automaticamente após reiniciar o aparelho");
   resume.setChecked(MonitorPreferences.enabled(this));
   new AlertDialog.Builder(this).setTitle("Iniciar monitoramento?")
     .setMessage("O Guardian consulta os serviços aproximadamente a cada minuto quando o Android permite. Sem Shizuku autorizado, mostra somente informações básicas, sem confirmar falhas. Você pode parar a qualquer momento. A retomada depende do sistema.")
     .setView(resume)
     .setNegativeButton("Cancelar",null).setPositiveButton("Iniciar",(d,w)->{
       if(!saveResumeChoice(resume.isChecked()))return;
       if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
         requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},43);
       else startMonitor();
     }).show();
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
   super.onRequestPermissionsResult(request,permissions,results);
   if(request==43 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)startMonitor();
   else if(request==43){
     MonitorPreferences.recordStart(this,"Monitor não iniciado: notificações negadas.");
     updateMonitorUi();Toast.makeText(this,"Monitor não iniciado: notificações negadas.",Toast.LENGTH_LONG).show();
   }
 }
 private boolean saveResumeChoice(boolean enable){
   boolean saved=MonitorPreferences.setEnabled(this,enable);
   updateMonitorUi();
   if(!saved)Toast.makeText(this,"Não foi possível confirmar a gravação. Tente novamente.",Toast.LENGTH_LONG).show();
   return saved;
 }
 private void toggleBootResume(){
   if(MonitorPreferences.enabled(this)){
     if(saveResumeChoice(false))Toast.makeText(this,"Retomada desativada.",Toast.LENGTH_SHORT).show();
     return;
   }
   new AlertDialog.Builder(this).setTitle("Autorizar retomada automática?")
     .setMessage("Após reiniciar e desbloquear o aparelho, o Guardian tentará iniciar o monitor visível, inclusive em modo básico se o Shizuku não estiver disponível. O sistema pode impedir a retomada. Você pode revogar aqui ou parar o monitor a qualquer momento.")
     .setNegativeButton("Cancelar",null).setPositiveButton("Autorizar",(d,w)->{
       if(saveResumeChoice(true))Toast.makeText(this,"Autorização de retomada salva.",Toast.LENGTH_SHORT).show();
     }).show();
 }
 private void startMonitor(){
   MonitorPreferences.recordStart(this,"Início solicitado pelo usuário.");
   try{startForegroundService(new Intent(this,GuardianMonitorService.class).setAction(GuardianMonitorService.START));}
   catch(RuntimeException e){
     MonitorPreferences.recordStart(this,"Android não permitiu iniciar: "+e.getClass().getSimpleName());
     Toast.makeText(this,"Android não permitiu iniciar o monitor.",Toast.LENGTH_LONG).show();
   }
   updateMonitorUi();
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
   add(l,"Versão 0.9.1 • desenvolvimento",14,SUB);
   add(l,"Central de módulos",20,GREEN);
   LinearLayout modules=new LinearLayout(this); modules.setOrientation(LinearLayout.VERTICAL); l.addView(modules);
   TextView watchHeader=new TextView(this);
   watchHeader.setText("Guardian Watch"); watchHeader.setTextColor(GREEN); watchHeader.setTextSize(24);
   watchHeader.setPadding(dp(4),dp(12),dp(4),dp(6));
   module(modules,"Guardian Watch","Monitoramento e diagnóstico",android.R.drawable.ic_menu_view,()->scroll.smoothScrollTo(0,watchHeader.getTop()));
   module(modules,"Guardian Battery","Carga e temperatura",android.R.drawable.ic_menu_compass,this::showBattery);
   module(modules,"Guardian Shield","Permissões especiais · inicial",android.R.drawable.ic_lock_lock,this::showShield);
   module(modules,"Guardian Recovery","Revisão de falhas e recuperação assistida",android.R.drawable.ic_menu_rotate,()->{filter=2;requestDiagnostic();scroll.post(()->scroll.smoothScrollTo(0,watchHeader.getTop()));});
   add(l,"Em desenvolvimento: Cleaner · Manager · AI",14,SUB);
   l.addView(watchHeader);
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
   add(l,"Monitoramento em segundo plano",18,GREEN);
   monitorLabel=new TextView(this);monitorLabel.setTextColor(SUB);monitorLabel.setTextSize(14);l.addView(monitorLabel);
   monitorButton=button(l,"Iniciar monitoramento",this::toggleMonitor);
   bootButton=button(l,"Ativar retomada automática",this::toggleBootResume);
   reviewButton=button(l,"Revisar falhas agora",()->{filter=2;requestDiagnostic();});
   button(l,"Relatório de estabilidade",()->new AlertDialog.Builder(this)
     .setTitle("Guardian Watch — estabilidade")
     .setMessage(GuardianMonitorService.sessionReport(this))
     .setPositiveButton("Fechar",null).show());
   updateMonitorUi();
   add(l,"Filtrar serviços",16,Color.WHITE);
   Spinner spinner=new Spinner(this);
   ArrayAdapter<String> filters=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,
     new String[]{"Todos","Habilitados","Falhas registradas","Desabilitados","Estado desconhecido"});
   filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
   spinner.setAdapter(filters);l.addView(spinner);spinner.setSelection(filter,false);
   spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
     @Override public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View view,int position,long id){
       if(filter!=position){filter=position;render();}
     }
     @Override public void onNothingSelected(android.widget.AdapterView<?> parent){}
   });
   int failures=0, visible=0;
   for(String component:all){
     AccessibilityServiceInfo service=installed.get(component);
     WatchStatus.State state=advanced!=null?advanced.status(component,api.contains(component)):
          WatchStatus.classify(configured==null?(api.contains(component)?Boolean.TRUE:null):configured.contains(component),
          api.contains(component)?Boolean.TRUE:null,null,null);
     if(state==WatchStatus.State.INTERRUPTED)failures++;
     if(filter==1 && (state==WatchStatus.State.DISABLED || state==WatchStatus.State.UNKNOWN))continue;
     if(filter==2 && state!=WatchStatus.State.INTERRUPTED)continue;
     if(filter==3 && state!=WatchStatus.State.DISABLED)continue;
     if(filter==4 && state!=WatchStatus.State.UNKNOWN)continue;
     visible++;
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
   if(visible==0)add(l,filter==2 && advanced!=null?
       "Nenhuma falha registrada nesta consulta avançada. Isso não confirma o funcionamento individual.":
       "Nenhum serviço neste filtro. Use o diagnóstico Shizuku para confirmar falhas.",14,SUB);
   if(advanced!=null)add(l,"Falhas registradas nesta consulta: "+failures,18,failures>0?0xfffca5a5:GREEN);
   button(l,"Sobre o aplicativo",()->new AlertDialog.Builder(this).setTitle("Android Guardian")
    .setMessage("Seu Android. Sua liberdade. Sua proteção.\n\nIdealizado por Rogério dos Santos.\n\nUm projeto inspirado por Deus e desenvolvido com a colaboração da inteligência artificial do ChatGPT, com o propósito de ajudar pessoas.\n\nDe Nova Almeida, Serra – Espírito Santo, para o mundo!\n\nTudo posso naquele que me fortalece. — Filipenses 4:13\n\nPara honra e glória de Deus!")
    .setPositiveButton("Fechar",null).show());

   scroll.post(()->{if(!destroyed)scroll.scrollTo(0,previous);});
 }
 private void module(LinearLayout parent,String title,String description,int image,Runnable action){
   Button card=new Button(this);
   card.setText(title+"\n"+description); card.setAllCaps(false); card.setTextSize(15);
   card.setTextColor(Color.WHITE); card.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.START);
   card.setPadding(dp(14),dp(10),dp(14),dp(10)); card.setMinHeight(dp(64));
   card.setCompoundDrawablesWithIntrinsicBounds(image,0,0,0); card.setCompoundDrawablePadding(dp(12));
   GradientDrawable background=new GradientDrawable(); background.setColor(0xff273449); background.setCornerRadius(dp(12));
   card.setBackground(background); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
   p.setMargins(0,dp(4),0,dp(4)); parent.addView(card,p); card.setOnClickListener(v->action.run());
 }
 private void showShield(){
   Set<String> access=readSettings();
   Set<String> listeners=null;
   try { listeners=ServiceComponents.parseSetting(Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners")); }
   catch(RuntimeException ignored) {}
   android.os.PowerManager power=getSystemService(android.os.PowerManager.class);
   android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
   String text="Serviços de acessibilidade configurados: "+(access==null?"indisponível":access.size())
       +"\nLeitores de notificações configurados: "+(listeners==null?"indisponível":listeners.size())
       +"\n\nPermissões do próprio Guardian:"
       +"\nNotificações: "+(nm==null?"indisponível":nm.areNotificationsEnabled()?"permitidas":"não permitidas")
       +"\nSobreposição: "+(Settings.canDrawOverlays(this)?"permitida":"não permitida")
       +"\nExceção à otimização de bateria: "+(power==null?"indisponível":power.isIgnoringBatteryOptimizations(getPackageName())?"sim":"não")
       +"\n\nConsulta pontual. Não lê conteúdo de notificações, não altera permissões e não verifica funcionamento dos leitores. Sobreposição de outros apps: consulte as configurações do Android.";
   new AlertDialog.Builder(this).setTitle("Guardian Shield — diagnóstico inicial").setMessage(text)
       .setNegativeButton("Fechar",null).setPositiveButton("Configurações",(d,w)->shieldSettings()).show();
 }
 private void shieldSettings(){
   String[] names={"Acessibilidade","Acesso a notificações","Sobreposição de apps","Acesso de uso","Otimização de bateria"};
   String[] actions={Settings.ACTION_ACCESSIBILITY_SETTINGS,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
       Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Settings.ACTION_USAGE_ACCESS_SETTINGS,Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS};
   new AlertDialog.Builder(this).setTitle("Permissões especiais — configurações do Android")
       .setItems(names,(d,i)->{try{startActivity(new Intent(actions[i]));}catch(RuntimeException e){Toast.makeText(this,"Tela indisponível neste aparelho.",Toast.LENGTH_LONG).show();}})
       .setNegativeButton("Cancelar",null).show();
 }
 private void showBattery(){
   android.os.PowerManager power=getSystemService(android.os.PowerManager.class);
   Intent data=null;
   try { data=registerReceiver(null,new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED),RECEIVER_NOT_EXPORTED); }
   catch(RuntimeException ignored) { /* Report unavailable instead of guessing. */ }
   String level="Indisponível", charging="Indisponível", temp="Indisponível";
   if(data!=null){
     int l=data.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL,-1);
     int scale=data.getIntExtra(android.os.BatteryManager.EXTRA_SCALE,-1);
     if(l>=0 && scale>0 && l<=scale)level=Math.round(100f*l/scale)+"%";
     int status=data.getIntExtra(android.os.BatteryManager.EXTRA_STATUS,-1);
     switch(status){
       case android.os.BatteryManager.BATTERY_STATUS_CHARGING: charging="Carregando";break;
       case android.os.BatteryManager.BATTERY_STATUS_FULL: charging="Carga completa";break;
       case android.os.BatteryManager.BATTERY_STATUS_DISCHARGING: charging="Descarregando";break;
       case android.os.BatteryManager.BATTERY_STATUS_NOT_CHARGING: charging="Sem carregar";break;
     }
     if(data.hasExtra(android.os.BatteryManager.EXTRA_TEMPERATURE))temp=String.format(java.util.Locale.getDefault(),"%.1f °C",data.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE,0)/10.0);
   }
   String saver=power==null?"Indisponível":power.isPowerSaveMode()?"Ativada":"Desativada";
   new AlertDialog.Builder(this).setTitle("Guardian Battery — diagnóstico")
     .setMessage("Carga atual: "+level+"\nEstado: "+charging+"\nTemperatura informada: "+temp+"\nEconomia de bateria: "+saver+"\n\nConsulta pontual, sem alterações. Não mede a saúde ou o consumo individual da bateria.")
     .setPositiveButton("Fechar",null).show();
 }
 private void openAccessibility(){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
 private Button button(LinearLayout l,String text,Runnable run){
   Button b=new Button(this);b.setText(text);b.setOnClickListener(v->run.run());l.addView(b);return b;
 }
 private void add(LinearLayout l,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));l.addView(t);}
}
