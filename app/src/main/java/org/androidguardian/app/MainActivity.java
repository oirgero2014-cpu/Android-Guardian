package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.os.UserHandle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.window.OnBackInvokedCallback;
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
 private int GREEN=0xff62f3a3, SUB=0xffb8ccc2, BLUE=0xff8fc5ff;
 private int DARK=0xff08130f, GLASS=0xff142a22, BORDER=0xff355d49, FG=Color.WHITE;
 private int errorColor(){return lightUi?0xffa52132:0xfffca5a5;}
 private int attentionColor(){return lightUi?0xff855400:0xfffbbf24;}
 private boolean lightUi,violetUi,blackUi,toolsExpanded;
 private LiquidHome liquid;
 private GuardianCopy.Lang language;
 private String text(String pt,String en,String es){return language.t(pt,en,es);}
 private void loadAppearance(){
   android.content.SharedPreferences prefs=getSharedPreferences("guardian_ui",MODE_PRIVATE);
   language=GuardianCopy.Lang.from(prefs.getString("language",null));
   int style=prefs.getInt("appearance",-1);
   if(!prefs.getBoolean("directHomeV1",false)){
     style=GuardianPanel.upgrade(style);
     prefs.edit().putInt("appearance",style).putBoolean("directHomeV1",true).apply();
   }
   int themeIndex=GuardianPanel.index(style);
   liquid=themeIndex<0?null:new LiquidHome(this,themeIndex);
   lightUi=style==2;violetUi=style==3;blackUi=style==GuardianBlack.ID;
   DARK=lightUi?0xffeaf4ef:style==1?0xff080b0c:0xff101917;
   GLASS=lightUi?0xfff9fffb:style==1?0xff24292e:0xff26332f;
   BORDER=lightUi?0xffa2c7b1:style==1?0xff4b575e:0xff425852;
   GREEN=lightUi?0xff07683d:0xff32d6a1;
   FG=lightUi?0xff11261c:Color.WHITE;
   SUB=lightUi?0xff40594b:style==1?0xffb9c4cc:0xffbacbc4;
   BLUE=lightUi?0xff235e9f:0xff8fc5ff;
   if(liquid!=null){
     DARK=liquid.base;GREEN=liquid.accent;GLASS=0xff172534;
     BORDER=liquid.accent;SUB=0xffd4dfec;
   }
   if(blackUi){
     DARK=GuardianBlack.BASE;GLASS=GuardianBlack.CARD;BORDER=GuardianBlack.EDGE;
     GREEN=GuardianBlack.MINT;FG=GuardianBlack.INK;SUB=GuardianBlack.MUTED;BLUE=0xff96d9ff;
   }
   if(violetUi){DARK=0xff100c21;GLASS=0xff211735;BORDER=0xff594779;GREEN=0xffc5a4ff;SUB=0xffd1c6e7;}
 }
 static final String OPEN_WATCH="org.androidguardian.app.OPEN_WATCH";
 static final String OPEN_AUDIO="org.androidguardian.app.OPEN_AUDIO";
 private GuardianNavigation.Screen page=GuardianNavigation.Screen.HOME;
 private TextView homeStatus,offlineStatus;
 private CheckBox offlineToggle;
 private boolean testingLocal;
 private boolean localManualPending;
 private DeviceOverview overview;
 private GuardianReview protection;
 private final Runnable overviewUi=new Runnable(){public void run(){if(!destroyed&&page==GuardianNavigation.Screen.PROTECTION&&hasWindowFocus()){if(overview!=null)overview.refresh();updateShizukuStatus();}handler.postDelayed(this,3000L);}};
 private boolean backRegistered;
 private final OnBackInvokedCallback backCallback=()->navigate(GuardianNavigation.back(page));
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final ExecutorService localWorker=Executors.newSingleThreadExecutor();
 private WatchSnapshot advanced;
 private boolean pending, bound, destroyed, permissionRequestPending;
 private boolean quickLoading;
 private TextView shizukuStatus,shizukuBadge;
 private LinearLayout shizukuCard;
 private Switch shizukuToggle;
 private ShizukuUsage.State displayedShizukuState;
 private boolean connectPermissionPending,displayedPermissionPending,updatingShizukuToggle;
 private static final int CONNECT_PERMISSION=47;
 private int connectRequestGeneration;
 private Runnable audioCapture;
 private CarAudioDiagnosticBridge audioBridge;
 private AlertDialog audioDialog;
 private boolean openAudioRequested;
  private AppInventory.IconLoader cardIcons;
 private int generation;
 private String message="Modo básico — sem acesso privilegiado.";
 private ScrollView scroll;
 private int filter=0;
 private TextView monitorLabel,watchTitle,watchStatus;
 private WatchRadar radar;
 private Switch watchSwitch;
 private View serviceHeading;
 private boolean jumpToServices;

 private Button monitorButton;
 private Button bootButton;
 private Button reviewButton;
 private final Runnable monitorUi=new Runnable(){public void run(){updateMonitorUi();handler.postDelayed(this,1000);}};
 private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
     new ComponentName(BuildConfig.APPLICATION_ID,GuardianDiagnostics.class.getName()))
     .daemon(false).processNameSuffix("guardian_diagnostics").version(4);
 private final Shizuku.OnRequestPermissionResultListener permissionListener=(code,result)->{
   if(destroyed)return;
   if(code==CONNECT_PERMISSION){
     handler.post(()->{if(destroyed)return;connectPermissionPending=false;updateShizukuStatus();
       Toast.makeText(this,ShizukuUsage.state(this)==ShizukuUsage.State.AUTHORIZED?"Shizuku conectado e autorizado.":"Autorização ainda indisponível. Revise o Shizuku.",Toast.LENGTH_LONG).show();
     });return;
   }
   if(code==45){
     Toast.makeText(this,result==PackageManager.PERMISSION_GRANTED
         ?"Shizuku autorizado. Toque em Consultar rota novamente.":"Shizuku não autorizado.",Toast.LENGTH_LONG).show();
     return;
   }
   if(code!=42 || !permissionRequestPending)return;
   permissionRequestPending=false;
   if(!ShizukuUsage.enabled(this))return;
   if(result==PackageManager.PERMISSION_GRANTED) beginDiagnostic();
   else {pending=false;message="Acesso Shizuku não autorizado. Modo básico disponível.";render();}
 };
 private final Shizuku.OnBinderDeadListener deadListener=()->handler.post(()->{
   connectPermissionPending=false;
   if(destroyed || !ShizukuUsage.enabled(this))return;
   if(localManualPending&&pending)return;
   boolean retryLocally=pending&&LocalDiagnosticAccess.usable(this);
   generation++; pending=false; permissionRequestPending=false; bound=false; advanced=null;
   if(retryLocally&&page==GuardianNavigation.Screen.WATCH){requestLocalDiagnostic();return;}
   message=LocalDiagnosticAccess.usable(this)?"Shizuku desconectado. Alternativa local autorizada para consulta.":"Conexão Shizuku perdida. Modo básico disponível.";
   if(page==GuardianNavigation.Screen.PROTECTION){updateShizukuStatus();updateMonitorUi();}else if(page==GuardianNavigation.Screen.WATCH)render();
 });
 private final Shizuku.OnBinderReceivedListener receivedListener=()->handler.post(()->{if(!destroyed)updateShizukuStatus();});
 private final ServiceConnection connection=new ServiceConnection(){
   @Override public void onServiceConnected(ComponentName name,IBinder binder){
     if(!pending || destroyed || !ShizukuUsage.enabled(MainActivity.this))return;
     final int request=generation;
     final IGuardianDiagnostics remote=IGuardianDiagnostics.Stub.asInterface(binder);
     worker.execute(()->{
       WatchSnapshot result;
       try {result=WatchSnapshot.parse(ShizukuUsage.enabled(MainActivity.this)?remote.readAccessibility():"");}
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
   loadAppearance();
   if(lightUi)setTheme(android.R.style.Theme_Material_Light_NoActionBar);
   super.onCreate(b);
   page=GuardianNavigation.restore(b==null?null:b.getString("page"),OPEN_WATCH.equals(getIntent().getAction()));
   if(OPEN_WATCH.equals(getIntent().getAction()))getIntent().setAction(null);
   if(OPEN_AUDIO.equals(getIntent().getAction())){openAudioRequested=true;page=GuardianNavigation.Screen.HOME;getIntent().setAction(null);}
   Shizuku.addRequestPermissionResultListener(permissionListener);
   Shizuku.addBinderDeadListener(deadListener);
   Shizuku.addBinderReceivedListener(receivedListener);
 }
 @Override protected void onSaveInstanceState(Bundle out){out.putString("page",page.name());super.onSaveInstanceState(out);}
 @Override protected void onNewIntent(Intent intent){
   super.onNewIntent(intent);setIntent(intent);
   if(OPEN_WATCH.equals(intent.getAction())){intent.setAction(null);navigate(GuardianNavigation.Screen.WATCH);}
   if(OPEN_AUDIO.equals(intent.getAction())){intent.setAction(null);openAudioRequested=true;page=GuardianNavigation.Screen.HOME;}
 }
 @Override public void onResume(){super.onResume();GuardianMonitorService.onActivityResumed();advanced=null;if(!pending)message=ShizukuUsage.enabled(this)?"Modo básico — consulta atualizada.":"Shizuku pausado no Guardian.";if(page!=GuardianNavigation.Screen.PROTECTION||protection==null)render();handler.removeCallbacks(monitorUi);handler.post(monitorUi);handler.removeCallbacks(overviewUi);handler.postDelayed(overviewUi,3000L);if(openAudioRequested){openAudioRequested=false;showAudio();}}
 @Override public void onPause(){handler.removeCallbacks(monitorUi);handler.removeCallbacks(overviewUi);super.onPause();}
 @Override public void onDestroy(){
   if(guardianAccount!=null)guardianAccount.close();
   if(protection!=null)protection.close();
   destroyed=true;generation++;pending=false;permissionRequestPending=false;connectPermissionPending=false;handler.removeCallbacksAndMessages(null);
   if(backRegistered)getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
   Shizuku.removeRequestPermissionResultListener(permissionListener);
   Shizuku.removeBinderDeadListener(deadListener);
   Shizuku.removeBinderReceivedListener(receivedListener);
   if(cardIcons!=null){cardIcons.close();cardIcons=null;}
   if(audioBridge!=null){audioBridge.close();audioBridge=null;}
   unbindDiagnostic();worker.shutdownNow();localWorker.shutdownNow();super.onDestroy();
 }
 private void requestDiagnostic(){
   if(pending || permissionRequestPending)return;
   advanced=null;
   if(ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED&&LocalDiagnosticAccess.usable(this)){requestLocalDiagnostic();return;}
   if(!ShizukuUsage.enabled(this)){message="Shizuku pausado no Guardian. Configure o diagnóstico local ou ative o Shizuku.";render();return;}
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
       permissionRequestPending=true;
       try{Shizuku.requestPermission(42);}catch(RuntimeException e){permissionRequestPending=false;throw e;}return;
     }
     beginDiagnostic();
   }catch(RuntimeException e){message="Shizuku indisponível. Modo básico disponível.";render();}
 }
 private void requestLocalDiagnostic(){
   if(pending||destroyed||!LocalDiagnosticAccess.usable(this))return;
   pending=true;localManualPending=true;advanced=null;final int request=++generation;
   message="Consultando acessibilidade via ADB local (DUMP)…";render();
   localWorker.execute(()->{
     WatchSnapshot result=LocalDiagnosticAccess.read(this);
     handler.post(()->{
       if(destroyed||request!=generation||!pending)return;
       pending=false;localManualPending=false;generation++;
       advanced=LocalDiagnosticAccess.usable(this)&&result.isComplete()?result:null;
       message=advanced==null?"Diagnóstico local indisponível. Revise a autorização e a compatibilidade do aparelho.":"Diagnóstico local concluído — "+java.text.DateFormat.getTimeInstance().format(new java.util.Date());
       if(advanced!=null)DiagnosticHistory.record(this,"Manual · ADB local",advanced);
       render();
     });
   });
 }
 private void showLocalDiagnosticAccess(){
   if(!LocalDiagnosticAccess.supported()){
     new AlertDialog.Builder(this).setTitle("Diagnóstico local").setMessage("Somente APK de teste, no usuário principal.").setPositiveButton("Fechar",null).show();return;
   }
   startActivity(new Intent(this,LocalDiagnosticActivity.class));
 }
 private void beginDiagnostic(){
   if(pending || destroyed || ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
   pending=true;localManualPending=false;advanced=null;final int request=++generation;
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
   if(destroyed || request!=generation || !pending || !ShizukuUsage.enabled(this))return;
   pending=false;generation++;unbindDiagnostic();
   if(WatchBackendPolicy.fallback(snapshot.isComplete(),LocalDiagnosticAccess.usable(this))){requestLocalDiagnostic();return;}
   advanced=snapshot.isComplete()?snapshot:null;
   message=advanced!=null?"Consulta Shizuku concluída — "+java.text.DateFormat.getTimeInstance().format(new java.util.Date()):
       "Diagnóstico indisponível ou formato não reconhecido. Nenhuma falha presumida.";
   if(advanced!=null)recordDiagnostic(advanced);
   render();
 }
 private void recordDiagnostic(WatchSnapshot snapshot){ DiagnosticHistory.record(this,"Manual",snapshot); }
 private void updateShizukuStatus(){
   if(shizukuStatus==null||shizukuToggle==null||destroyed)return;
   ShizukuUsage.State state=ShizukuUsage.state(this);
   if(connectPermissionPending&&state!=ShizukuUsage.State.NEEDS_PERMISSION)connectPermissionPending=false;
   if(state==displayedShizukuState&&connectPermissionPending==displayedPermissionPending)return;
   displayedShizukuState=state;displayedPermissionPending=connectPermissionPending;
   boolean on=ShizukuConnectionModel.checked(state);
   String badge,detail;
   if(connectPermissionPending&&state==ShizukuUsage.State.NEEDS_PERMISSION){
     badge=text("AGUARDANDO","WAITING","ESPERANDO");detail=text("Confirme a autorização na janela do Shizuku.","Confirm authorization in Shizuku.","Confirma la autorización en Shizuku.");
   }else switch(state){
     case AUTHORIZED:badge=text("ATIVO","ACTIVE","ACTIVO");detail=text("Conectado e autorizado neste aplicativo.","Connected and authorized in this app.","Conectado y autorizado en esta aplicación.");break;
     case PAUSED:badge=text("PAUSADO","PAUSED","EN PAUSA");detail=text("Uso avançado pausado no Guardian. Toque para reconectar.","Advanced access paused. Tap to reconnect.","Acceso avanzado en pausa. Pulsa para reconectar.");break;
     case NEEDS_PERMISSION:badge=text("AUTORIZAR","AUTHORIZE","AUTORIZAR");detail=text("Servidor conectado. Toque para autorizar o Guardian.","Server connected. Tap to authorize Guardian.","Servidor conectado. Pulsa para autorizar Guardian.");break;
     case UNSUPPORTED:badge=text("INDISPONÍVEL","UNAVAILABLE","NO DISPONIBLE");detail=text("Servidor ou perfil não suportado. Veja as informações.","Server or profile unsupported. See information.","Servidor o perfil no compatible. Consulta la información.");break;
     default:badge=text("DESCONECTADO","DISCONNECTED","DESCONECTADO");detail=text("Inicie o Shizuku. Toque para abrir e conectar.","Start Shizuku. Tap to open and connect.","Inicia Shizuku. Pulsa para abrir y conectar.");
   }
   int color=on?GREEN:state==ShizukuUsage.State.PAUSED?SUB:attentionColor();
   shizukuBadge.setText("●  "+badge);shizukuBadge.setTextColor(color);
   shizukuStatus.setText(detail);shizukuStatus.setTextColor(SUB);
   updatingShizukuToggle=true;
   try{shizukuToggle.setChecked(on);}finally{updatingShizukuToggle=false;}
   shizukuToggle.setEnabled(!connectPermissionPending&&state!=ShizukuUsage.State.UNSUPPORTED);
   shizukuToggle.setContentDescription(on?text("Pausar Shizuku no Guardian","Pause Shizuku in Guardian","Pausar Shizuku en Guardian"):text("Conectar ou autorizar Shizuku","Connect or authorize Shizuku","Conectar o autorizar Shizuku"));
   shizukuCard.setBackground(panel(lightUi?0xfff5fffa:violetUi?0xff312443:0xff263b40,lightUi?0xffdcefe5:violetUi?0xff1a142b:0xff172d31,on?GREEN:BORDER,23));
 }
 private boolean setShizukuUsage(boolean enabled){
   if(!ShizukuUsage.setEnabled(this,enabled)){
     Toast.makeText(this,"Não foi possível salvar a escolha.",Toast.LENGTH_LONG).show();displayedShizukuState=null;updateShizukuStatus();return false;
   }
   generation++;pending=false;permissionRequestPending=false;advanced=null;unbindDiagnostic();
   message=enabled?"Uso avançado permitido no Guardian. Autorização do Shizuku continua necessária.":"Shizuku pausado no Guardian; monitoramento básico permanece disponível.";
   GuardianMonitorService.onShizukuUsageChanged();
   DiagnosticHistory.event(this,enabled?"Uso Shizuku permitido no Guardian":"Uso Shizuku pausado no Guardian");
   displayedShizukuState=null;updateShizukuStatus();updateMonitorUi();return true;
 }
 private void openShizukuManager(){
   try{
     Intent intent=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
     if(intent!=null){startActivity(intent);return;}
   }catch(RuntimeException ignored){}
   new AlertDialog.Builder(this).setTitle("Shizuku / Shizuku-Next")
     .setMessage("Abra manualmente o gerenciador Shizuku instalado, inicie o servidor via ADB e volte ao Guardian. Se o servidor estiver conectado, toque novamente para autorizar.")
     .setPositiveButton("Entendi",null).show();
 }
 private void connectShizuku(){
   if(destroyed)return;
   if(connectPermissionPending){displayedShizukuState=null;updateShizukuStatus();return;}
   ShizukuUsage.State state=ShizukuUsage.state(this);
   if(state!=displayedShizukuState){displayedShizukuState=null;updateShizukuStatus();return;}
   ShizukuConnectionModel.Action next=ShizukuConnectionModel.action(state);
   if(next==ShizukuConnectionModel.Action.PAUSE){setShizukuUsage(false);return;}
   if(next==ShizukuConnectionModel.Action.RESUME){
     if(!setShizukuUsage(true))return;
     state=ShizukuUsage.state(this);if(state==ShizukuUsage.State.AUTHORIZED)return;
   }
   displayedShizukuState=null;updateShizukuStatus();
   if(state==ShizukuUsage.State.OFFLINE){openShizukuManager();return;}
   if(state!=ShizukuUsage.State.NEEDS_PERMISSION)return;
   if(permissionRequestPending){Toast.makeText(this,"Outra solicitação de autorização está em andamento.",Toast.LENGTH_SHORT).show();return;}
   try{
     if(Shizuku.shouldShowRequestPermissionRationale()){
       Toast.makeText(this,"Revise a autorização do Guardian no Shizuku.",Toast.LENGTH_LONG).show();openShizukuManager();return;
     }
     connectPermissionPending=true;updateShizukuStatus();
     Shizuku.requestPermission(CONNECT_PERMISSION);
     final int request=++connectRequestGeneration;
     handler.postDelayed(()->{if(!destroyed&&connectPermissionPending&&request==connectRequestGeneration){connectPermissionPending=false;displayedShizukuState=null;updateShizukuStatus();}},60000L);
   }catch(RuntimeException ex){
     connectPermissionPending=false;displayedShizukuState=null;updateShizukuStatus();
     Toast.makeText(this,"Não foi possível solicitar autorização. Abra o Shizuku.",Toast.LENGTH_LONG).show();
   }
 }
 private void shizukuInformation(){
   new AlertDialog.Builder(this).setTitle("Shizuku / Shizuku-Next")
     .setMessage("O cartão mostra a conexão e a autorização deste Guardian. Para ligar, inicie o servidor Shizuku compatível e autorize este aplicativo. Desligar pausa somente o acesso avançado do Guardian: a vigilância básica continua. Não desliga o servidor, a depuração nem outros aplicativos; não revoga a permissão. Nesta versão: servidor v13+ via ADB, perfil principal, sem root.")
     .setNegativeButton("Fechar",null).setPositiveButton("Abrir Shizuku",(d,n)->openShizukuManager()).show();
 }
 private void renderShizukuControl(LinearLayout l){
   shizukuCard=new LinearLayout(this);shizukuCard.setOrientation(LinearLayout.VERTICAL);shizukuCard.setPadding(dp(14),dp(8),dp(14),dp(12));
   LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.topMargin=dp(8);l.addView(shizukuCard,cardParams);
   LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);shizukuCard.addView(heading);
   shizukuBadge=new TextView(this);shizukuBadge.setTextSize(13);shizukuBadge.setTypeface(Typeface.DEFAULT_BOLD);heading.addView(shizukuBadge,new LinearLayout.LayoutParams(0,-2,1));
   Button info=new Button(this,null,android.R.attr.borderlessButtonStyle);
   info.setText("ⓘ");info.setTextSize(22);info.setTextColor(BLUE);info.setAllCaps(false);info.setMinWidth(0);info.setMinimumWidth(0);info.setPadding(0,0,0,0);
   info.setContentDescription(text("Informações sobre Shizuku","Shizuku information","Información sobre Shizuku"));
   heading.addView(info,new LinearLayout.LayoutParams(dp(48),dp(48)));info.setOnClickListener(v->shizukuInformation());
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);shizukuCard.addView(row);
   TextView title=new TextView(this);title.setText("Shizuku-Next");title.setTextColor(FG);title.setTextSize(22);title.setTypeface(Typeface.DEFAULT_BOLD);
   row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
   shizukuToggle=new Switch(this);shizukuToggle.setShowText(false);shizukuToggle.setMinHeight(dp(48));shizukuToggle.setSwitchMinWidth(dp(52));
   int[][] states=new int[][]{new int[]{android.R.attr.state_checked},new int[]{}};
   shizukuToggle.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{GREEN,lightUi?0xffa6bcb0:0xff667877}));
   shizukuToggle.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{lightUi?0xffffffff:0xff0c3024,lightUi?0xfff5faf7:0xffc3d3cf}));
   row.addView(shizukuToggle,new LinearLayout.LayoutParams(-2,-2));
   shizukuStatus=label(shizukuCard,"",13,SUB,false,Gravity.START);
   shizukuToggle.setOnCheckedChangeListener((v,checked)->{if(!updatingShizukuToggle)connectShizuku();});
   displayedShizukuState=null;updateShizukuStatus();
 }
 private void setLocalUse(boolean enable){
   if(enable&&!LocalDiagnosticAccess.granted(this)){
     updateMonitorUi();
     showLocalDiagnosticAccess();
     return;
   }
   if(!LocalDiagnosticAccess.setEnabled(this,enable)){
     updateMonitorUi();
     Toast.makeText(this,"Não foi possível salvar a escolha.",Toast.LENGTH_LONG).show();
     return;
   }
   if(!enable)advanced=null;
   GuardianMonitorService.onShizukuUsageChanged();
   if(enable&&!testingLocal){
     testingLocal=true;
     localWorker.execute(()->{
       try{LocalDiagnosticAccess.read(this);}
       finally{handler.post(()->{
         testingLocal=false;
         if(!destroyed)updateMonitorUi();
       });}
     });
   }
   updateMonitorUi();
 }
 private void updateMonitorUi(){
   if(offlineStatus!=null&&offlineToggle!=null){
     boolean has=LocalDiagnosticAccess.granted(this);
     boolean enabled=has&&LocalDiagnosticAccess.optedIn(this);
     offlineToggle.setChecked(enabled);
     offlineToggle.setEnabled(LocalDiagnosticAccess.supported()&&(!testingLocal||enabled));
     String info;
     if(!LocalDiagnosticAccess.supported())info="Disponível apenas no perfil principal desta versão de teste.";
     else if(!has)info="Toque para configurar a permissão DUMP.";
     else if(!enabled)info="DUMP concedida. Marque para testar a leitura da acessibilidade sem manter o Shizuku conectado.";
     else if(testingLocal)info="Testando a leitura de acessibilidade sem Shizuku…";
     else info=LocalDiagnosticAccess.status(this)+" Alternativa para quando o Shizuku estiver indisponível.";
     if(!info.contentEquals(offlineStatus.getText()))offlineStatus.setText(info);
   }
   if(homeStatus!=null){
     boolean running=GuardianMonitorService.active;
     homeStatus.setText(running?"Monitor em execução · consulte o Watch":"Monitor não está em execução · abra o Watch para iniciar");
     homeStatus.setTextColor(running?GREEN:SUB);
   }
   if(radar!=null){
     boolean active=GuardianMonitorService.active;
     radar.state(active);watchSwitch.setChecked(active);
     watchTitle.setText(active?"Vigilância ativa":"Vigilância parada");
     watchStatus.setText(active?"Monitoramento ativo":"Monitoramento parado");
   }
   if(monitorLabel!=null){
     boolean running=GuardianMonitorService.active;
     String status=GuardianMonitorService.summary;
     status+="\nRetomada após reiniciar: "+MonitorPreferences.authorization(this)
       +"\nÚltima inicialização: "+MonitorPreferences.lastBoot(this)
       +"\nÚltima tentativa de monitoramento: "+MonitorPreferences.lastStart(this);
     if(running && !ShizukuUsage.enabled(this)&&!LocalDiagnosticAccess.usable(this)){
       status+="\nDiagnóstico avançado pausado pelo usuário; vigilância básica continua.";
       monitorLabel.setTextColor(SUB);
     }else if(running){
       long age=MonitorFreshness.ageSeconds(GuardianMonitorService.lastSuccessfulReading,android.os.SystemClock.elapsedRealtime());
       if(age<0)status+="\nAguardando primeira consulta avançada válida.";
       else if(MonitorFreshness.isStale(age))status+="\nDados desatualizados (há "+age+" s). Não presumir proteção.";
       else status+="\nÚltima consulta avançada válida há "+age+" s.";
       monitorLabel.setTextColor(age<0 || MonitorFreshness.isStale(age)?attentionColor():SUB);
     }else monitorLabel.setTextColor(SUB);
     monitorLabel.setText(status);
   }
   if(bootButton!=null)bootButton.setText(MonitorPreferences.enabled(this)?"Desativar retomada automática":"Ativar retomada automática");
   if(reviewButton!=null)reviewButton.setEnabled(!pending && (ShizukuUsage.enabled(this)||LocalDiagnosticAccess.usable(this)));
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
     .setMessage("O Guardian consulta os serviços aproximadamente a cada minuto quando o Android permite. Serviços escolhidos são verificados também sem Shizuku. Sem acesso avançado, não confirma falhas de execução. Você pode parar a qualquer momento. A retomada depende do sistema.")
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
   if(protection!=null){protection.close();protection=null;}
   radar=null;watchTitle=null;watchSwitch=null;watchStatus=null;
   overview=null; monitorLabel=null; monitorButton=null; bootButton=null; reviewButton=null; homeStatus=null; offlineStatus=null; offlineToggle=null; shizukuStatus=null;shizukuToggle=null;shizukuBadge=null;shizukuCard=null;displayedShizukuState=null;
   if(GuardianNavigation.handlesBack(page) && !backRegistered){
     getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backCallback);
     backRegistered=true;
   }else if(!GuardianNavigation.handlesBack(page) && backRegistered){
     getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);backRegistered=false;
   }
   LinearLayout l=surface();
   if(page==GuardianNavigation.Screen.PROTECTION){renderProtection(l);return;}
   if(page==GuardianNavigation.Screen.HOME){renderHome(l);scroll.post(()->scroll.scrollTo(0,previous));return;}
   if(!lightUi&&!violetUi)scroll.setBackgroundColor(blackUi?DARK:0xff0c151f);
   label(l,"Guardian Watch",23,FG,true,Gravity.START);
   LinearLayout hero=glass(l);
   int cyan=lightUi?0xff006a81:violetUi?0xff93cfff:0xff62e3f4;
   GradientDrawable rim=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{GREEN,cyan});
   rim.setCornerRadius(dp(21));
   GradientDrawable inner=panel(lightUi?0xffedf9f3:violetUi?0xff34254b:0xff173739,lightUi?0xffe0f3f5:violetUi?0xff171a35:0xff182433,0,19);
   android.graphics.drawable.LayerDrawable frame=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{rim,inner});
   frame.setLayerInset(1,dp(2),dp(2),dp(2),dp(2));hero.setBackground(frame);
   hero.setPadding(dp(12),dp(12),dp(12),dp(12));
   boolean apiKnown=false;
   AccessibilityManager m=getSystemService(AccessibilityManager.class);
   Set<String> api=new LinkedHashSet<>();
   Map<String,AccessibilityServiceInfo> installed=new LinkedHashMap<>();
   if(m!=null){
     try{
       for(AccessibilityServiceInfo s:m.getInstalledAccessibilityServiceList())if(key(s)!=null)installed.put(key(s),s);
       for(AccessibilityServiceInfo s:m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
         if(key(s)!=null){api.add(key(s));installed.put(key(s),s);}
       }
       apiKnown=true;
     }catch(RuntimeException ignored){}
   }
   Set<String> localConfigured=readSettings();
   Set<String> configured=advanced==null?localConfigured:advanced.enabledComponents();
   Set<String> all=new LinkedHashSet<>();
   if(configured!=null)all.addAll(configured);
   Set<String> watched=PermissionSelection.read(this);
   all.addAll(api);all.addAll(installed.keySet());all.addAll(watched);
   boolean narrow=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>1.25f;
   LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER);top.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
   hero.addView(top,new LinearLayout.LayoutParams(-1,-2));
   radar=new WatchRadar(this,GREEN,cyan,SUB);
   top.addView(radar,narrow?new LinearLayout.LayoutParams(dp(152),dp(152)):new LinearLayout.LayoutParams(0,dp(156),.46f));
   LinearLayout stats=new LinearLayout(this);stats.setOrientation(LinearLayout.VERTICAL);stats.setPadding(dp(6),0,0,0);
   top.addView(stats,narrow?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,.54f));
   watchTitle=label(stats,"",17,FG,true,Gravity.START);
   watchMetric(stats,"Habilitados",configured==null?"—":String.valueOf(configured.size()),GREEN);
   watchMetric(stats,"Reportados pela API",apiKnown?String.valueOf(api.size()):"—",cyan);
   watchMetric(stats,"Vigiados",String.valueOf(watched.size()),SUB);
   LinearLayout strip=new LinearLayout(this);strip.setGravity(Gravity.CENTER_VERTICAL);strip.setPadding(dp(10),dp(7),dp(10),dp(7));strip.setBackground(panel(lightUi?0xfff6fffa:0x333c6272,lightUi?0xfff0f8ff:0x33435a73,BORDER,13));
   LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(10);hero.addView(strip,sp);
   LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);strip.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   label(words,"Monitoramento em segundo plano",14,FG,true,Gravity.START);
   watchStatus=label(words,"",13,SUB,false,Gravity.START);
   watchSwitch=new Switch(this);watchSwitch.setMinHeight(dp(48));watchSwitch.setContentDescription("Monitoramento em segundo plano");
   watchSwitch.setOnClickListener(v->{watchSwitch.setChecked(GuardianMonitorService.active);toggleMonitor();});strip.addView(watchSwitch);
   monitorButton=action(l,"Iniciar monitoramento",true,this::toggleMonitor);
   monitorButton.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33000000),panel(GREEN,cyan,0,15),null));
   monitorButton.setTextColor(lightUi?Color.WHITE:0xff092126);
   LinearLayout first=watchTileRow(l,narrow);
   Button diagnostic=watchTile(first,"Diagnóstico Shizuku",ShizukuUsage.state(this)==ShizukuUsage.State.AUTHORIZED?"Autorizado":"Verificar conexão",GuardianGlyph.Kind.TERMINAL,this::requestDiagnostic,narrow);
   diagnostic.setEnabled(!pending && ShizukuUsage.enabled(this));
   watchTile(first,"Serviços vigiados","Ver selecionados",GuardianGlyph.Kind.EYE,()->{filter=5;jumpToServices=true;render();},narrow);
   LinearLayout second=watchTileRow(l,narrow);
   watchTile(second,"Histórico","Logs de eventos",GuardianGlyph.Kind.HISTORY,this::showHistory,narrow);
   watchTile(second,"Relatório de estabilidade","Desempenho e alertas",GuardianGlyph.Kind.CHART,()->new AlertDialog.Builder(this)
     .setTitle("Guardian Watch — estabilidade").setMessage(GuardianMonitorService.sessionReport(this)).setPositiveButton("Fechar",null).show(),narrow);
   LinearLayout monitor=glass(l);
   label(monitor,message,14,FG,true,Gravity.START);
   label(monitor,"A ligação não comprova o funcionamento. A ausência na API não confirma falha.",13,SUB,false,Gravity.START);
   monitorLabel=label(monitor,"",13,SUB,false,Gravity.START);
   bootButton=button(monitor,"Ativar retomada automática",this::toggleBootResume);
   LinearLayout third=watchTileRow(l,narrow);
   watchTile(third,"Atualizar","Consulta básica",GuardianGlyph.Kind.REFRESH,()->{advanced=null;message="Modo básico — consulta atualizada.";render();},narrow);
   reviewButton=watchTile(third,"Revisar falhas","Diagnóstico avançado",GuardianGlyph.Kind.TOOLS,()->{filter=2;requestDiagnostic();},narrow);
   LinearLayout fourth=watchTileRow(l,narrow);
   watchTile(fourth,"Autorizações","Serviços instalados",GuardianGlyph.Kind.LOCK,this::showAccessibilityCatalog,narrow);
   watchTile(fourth,"Configurações","Acessibilidade Android",GuardianGlyph.Kind.APPS,this::openAccessibility,narrow);
   if(BuildConfig.DEBUG)action(l,"Modo independente  ›",false,this::showLocalDiagnosticAccess);
   action(l,"Vigilância de permissões especiais  ›",false,()->startActivity(new Intent(this,SpecialAccessActivity.class)));
   button(l,"Encerramentos do Guardian",()->new AlertDialog.Builder(this).setTitle("Histórico de encerramentos — Android").setMessage(GuardianExitReport.read(this)).setPositiveButton("Fechar",null).show());
   serviceHeading=label(l,"Serviços de acessibilidade",20,FG,true,Gravity.START);
   label(l,"Marque os serviços habilitados que deseja vigiar.",13,SUB,false,Gravity.START);
   updateMonitorUi();
   add(l,"Filtrar serviços",16,FG);
   Spinner spinner=new Spinner(this);
   ArrayAdapter<String> filters=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,
     new String[]{"Todos","Habilitados","Falhas registradas","Desabilitados","Estado desconhecido","Serviços vigiados"});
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
     if(filter==5 && !watched.contains(component))continue;
     visible++;
     LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));
     card.setBackground(glassBackground(false));
     LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(8),0,0);l.addView(card,cp);
     String pkg=component.substring(0,component.indexOf('/'));
     String label=pkg, serviceLabel=null;
     android.content.pm.ApplicationInfo knownApp=null;
     if(service!=null){
       try{
         ServiceInfo info=service.getResolveInfo().serviceInfo;
         knownApp=info.applicationInfo;
         label=knownApp.loadLabel(getPackageManager()).toString();
         serviceLabel=service.getResolveInfo().loadLabel(getPackageManager()).toString();
       }catch(RuntimeException ignored){}
     }
     appCardHeader(card,pkg,knownApp,label,serviceLabel);
     int color=state==WatchStatus.State.INTERRUPTED?errorColor():state==WatchStatus.State.CONNECTED?GREEN:state==WatchStatus.State.BINDING?attentionColor():
         (state==WatchStatus.State.DISABLED || state==WatchStatus.State.UNKNOWN)?SUB:BLUE;
     LinearLayout stateRow=new LinearLayout(this);
     stateRow.setOrientation(LinearLayout.HORIZONTAL);stateRow.setGravity(Gravity.CENTER_VERTICAL);
     View dot=new View(this);
     GradientDrawable dotBg=new GradientDrawable();dotBg.setColor(color);dotBg.setShape(GradientDrawable.OVAL);dot.setBackground(dotBg);
     dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
     LinearLayout.LayoutParams dotParams=new LinearLayout.LayoutParams(dp(9),dp(9));dotParams.setMarginEnd(dp(9));stateRow.addView(dot,dotParams);
     TextView stateText=new TextView(this);stateText.setText(statusLabel(state));stateText.setTextColor(color);stateText.setTextSize(15);stateText.setPadding(0,dp(5),0,dp(5));
     stateRow.addView(stateText,new LinearLayout.LayoutParams(0,-2,1));
     LinearLayout.LayoutParams stateParams=new LinearLayout.LayoutParams(-1,-2);stateParams.topMargin=dp(8);card.addView(stateRow,stateParams);
     add(card,component,12,SUB);
     boolean selected=watched.contains(component);
     boolean enabledKnown=localConfigured!=null && localConfigured.contains(component);
     CheckBox watch=new CheckBox(this);
     watch.setText("Vigiar autorização deste serviço");
     watch.setTextColor(FG);
     watch.setChecked(selected);
     watch.setEnabled(selected || enabledKnown);
     card.addView(watch);
     watch.setOnCheckedChangeListener((v,checked)->{
       if(!PermissionSelection.set(this,component,checked)){
         Toast.makeText(this,"Não foi possível salvar a seleção.",Toast.LENGTH_LONG).show();
       }else GuardianMonitorService.onPermissionSelectionChanged();
       render();
     });
     if(selected && localConfigured!=null && !localConfigured.contains(component)){
       add(card,"Atenção: o serviço vigiado não consta na configuração habilitada. A alteração pode ter sido intencional.",14,attentionColor());
       button(card,"Revisar autorização",()->new AlertDialog.Builder(this)
         .setTitle("Revisar autorização")
         .setMessage("Confirme se deseja manter este serviço habilitado. O Guardian não altera a sua decisão nem concede permissões. Se o serviço foi desinstalado, remova a seleção de vigilância.")
         .setNegativeButton("Cancelar",null).setPositiveButton("Abrir acessibilidade",(d,w)->openAccessibility()).show());
     }
     if(state==WatchStatus.State.INTERRUPTED){
       final String name=label;
       button(card,"Recuperação assistida",()->new AlertDialog.Builder(this)
         .setTitle("Guardian Recovery — "+name)
         .setMessage("O Android registrou falha neste serviço. Nas configurações, confirme que é o serviço correto e, somente se desejar, desative e reative esse serviço. Não altere os demais. Ao retornar, execute o diagnóstico Shizuku novamente. O Guardian não altera permissões automaticamente.")
         .setNegativeButton("Cancelar",null).setPositiveButton("Abrir configurações",(d,w)->openAccessibility()).show());
     }
   }
   if(visible==0)add(l,filter==5?"Nenhum serviço selecionado. Abra Todos ou Habilitados e marque o serviço desejado.":filter==2 && advanced!=null?
       "Nenhuma falha registrada nesta consulta avançada. Isso não confirma o funcionamento individual.":
       "Nenhum serviço neste filtro. Use o diagnóstico Shizuku para confirmar falhas.",14,SUB);
   if(advanced!=null)add(l,"Falhas registradas nesta consulta: "+failures,18,failures>0?errorColor():GREEN);
   boolean jump=jumpToServices;jumpToServices=false;
   scroll.post(()->{if(!destroyed&&page==GuardianNavigation.Screen.WATCH)scroll.scrollTo(0,jump?serviceHeading.getTop():previous);});
 }
 private void watchMetric(LinearLayout row,String title,String value,int color){
   TextView chip=label(row,"●  "+title+": "+value,12,color,false,Gravity.START);
   chip.setPadding(dp(6),dp(5),dp(6),dp(5));chip.setBackground(panel((color&0xffffff)|0x1d000000,(color&0xffffff)|0x10000000,(color&0xffffff)|0x55000000,8));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.topMargin=dp(5);chip.setLayoutParams(p);
 }
 private LinearLayout watchTileRow(LinearLayout parent,boolean narrow){
   LinearLayout row=new LinearLayout(this);row.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);parent.addView(row,p);return row;
 }
 private Button watchTile(LinearLayout row,String title,String description,GuardianGlyph.Kind kind,Runnable run,boolean narrow){
   Button b=new Button(this);b.setAllCaps(false);b.setTextColor(FG);b.setTextSize(14);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(102));b.setPadding(dp(10),dp(10),dp(10),dp(10));
   android.text.SpannableString content=new android.text.SpannableString(title+"\n"+description);
   content.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,title.length(),0);
   content.setSpan(new android.text.style.RelativeSizeSpan(.82f),title.length()+1,content.length(),0);
   content.setSpan(new android.text.style.ForegroundColorSpan(SUB),title.length()+1,content.length(),0);
   b.setText(content);b.setCompoundDrawablesRelative(null,glyph(kind,row.getChildCount()==0?GREEN:lightUi?0xff006a81:0xff62e3f4,31),null,null);b.setCompoundDrawablePadding(dp(7));
   b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3362f3a3),dockGlass(false,14),null));
   LinearLayout.LayoutParams p=narrow?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-1,1);
   if(row.getChildCount()>0){if(narrow)p.topMargin=dp(6);else p.setMarginStart(dp(6));}
   row.addView(b,p);b.setOnClickListener(v->run.run());
   if(scroll!=null&&scroll.getScrollY()==0&&android.animation.ValueAnimator.areAnimatorsEnabled()){
     b.setAlpha(.6f);b.setTranslationY(dp(8));b.animate().alpha(1).translationY(0).setDuration(230).setStartDelay(row.getChildCount()*35L).start();
   }return b;
 }
 private void navigate(GuardianNavigation.Screen next){
   page=next;
   scroll=null;
   render();
   if(scroll!=null && android.animation.ValueAnimator.areAnimatorsEnabled()){
     scroll.setAlpha(0.65f);scroll.setTranslationY(dp(12));scroll.animate().alpha(1f).translationY(0f).setDuration(220).start();
   }
 }
 private GradientDrawable panel(int start,int end,int stroke,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
   g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;
 }
 private LinearLayout surface(){
   LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
   boolean themedHome=liquid!=null&&page==GuardianNavigation.Screen.HOME;
   if(liquid!=null||blackUi)root.setBackgroundColor(DARK);else root.setBackground(violetUi?GuardianStyle.violetBackdrop():new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
       lightUi?new int[]{0xfffafffc,DARK,0xffdcece2}:DARK==0xff080b0c?new int[]{0xff1c2227,0xff151b1f,0xff12171c}:new int[]{0xff24312e,DARK,0xff111a18}));
   root.setOnApplyWindowInsetsListener((v,insets)->{
     int mask=WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout();
     android.graphics.Insets bars=insets.getInsets(mask);
     android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime());
     v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,ime.bottom));return insets;
   });
   scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
   LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
   l.setPadding(dp(14),dp(2),dp(14),dp(12));scroll.addView(l,new ScrollView.LayoutParams(-1,-2));
   if(themedHome){
     l.setPadding(0,0,0,dp(14));
     liquid.header(root,this::chooseAppearance,this::showGuardianNotifications,this::showGuardianAccount,this::showGuardianSettings);
   }else header(root);
   root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
   if(themedHome)liquid.footer(root,()->scroll.smoothScrollTo(0,0),this::showProtection,this::showInventory,this::showGuardianSettings);
   else renderFooter(root);
   setContentView(root);root.requestApplyInsets();
   android.view.WindowInsetsController controller=getWindow().getInsetsController();
   if(controller!=null){
     int flags=android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
     controller.setSystemBarsAppearance(lightUi?flags:0,flags);
   }
   return l;
 }
 private GradientDrawable blackPanel(boolean active,int radius){
   return panel(active?0xff14392e:GuardianBlack.TOP,active?0xff071c17:GuardianBlack.CARD,active?GREEN:BORDER,radius);
 }
 private GradientDrawable glassBackground(boolean selected){
   if(blackUi)return blackPanel(selected,20);
   if(violetUi)return GuardianStyle.violetGlass(this,selected);
   int start=lightUi?(selected?0xffc7e9d5:0xfaffffff):selected?0xf22d5b46:0xe6294740;
   int end=lightUi?(selected?0xffd7f1e2:0xe3dcebe3):selected?0xf0183a2e:0xf010241d;
   if(!lightUi && DARK==0xff080b0c && !selected){start=0xf230393a;end=0xf2161e1e;}
   return panel(start,end,selected?GREEN:BORDER,22);
 }
 private android.graphics.drawable.Drawable glyph(GuardianGlyph.Kind kind,int color,int size){
   GuardianGlyph d=new GuardianGlyph(kind,color);d.setBounds(0,0,dp(size),dp(size));return d;
 }
 private GradientDrawable dockGlass(boolean active,int radius){
   if(blackUi)return blackPanel(active,radius);
   if(violetUi)return GuardianStyle.violetGlass(this,active);
   int first=lightUi?(active?0xffbbead6:0xfff8fffb):active?0xff285e4e:0xff3a4548;
   int last=lightUi?(active?0xffd9f1e5:0xffdfebe5):active?0xff203e36:0xff252d32;
   return panel(first,last,active?GREEN:BORDER,radius);
 }
 private Button navButton(String title,GuardianGlyph.Kind kind,boolean active,Runnable run){
   Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(11);b.setMaxLines(2);
   b.setContentDescription(title);b.setSelected(active);b.setTextColor(active?GREEN:SUB);b.setGravity(Gravity.CENTER);
   b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setIncludeFontPadding(false);
   b.setCompoundDrawables(null,glyph(kind,active?GREEN:SUB,23),null,null);
   b.setCompoundDrawablePadding(dp(3));b.setPadding(dp(1),dp(6),dp(1),dp(5));
   b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3362f3a3),
       active?dockGlass(true,12):null,new android.graphics.drawable.ColorDrawable(Color.WHITE)));
   b.setOnClickListener(v->run.run());return b;
 }
 private void renderFooter(LinearLayout root){
   HorizontalScrollView holder=new HorizontalScrollView(this);holder.setHorizontalScrollBarEnabled(false);holder.setFillViewport(true);
   holder.setBackground(dockGlass(false,18));holder.setElevation(dp(4));
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   if(language==GuardianCopy.Lang.AR)row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   row.setPadding(dp(4),dp(4),dp(4),dp(4));
   String[] titles={text("Início","Home","Inicio"),text("Acesso","Access","Acceso"),text("Apps","Apps","Apps"),language.cleaner(),text("Proteção","Protect","Protección"),text("Pesquisa","Search","Buscar")};
   GuardianGlyph.Kind[] icons={GuardianGlyph.Kind.HOME,GuardianGlyph.Kind.LOCK,GuardianGlyph.Kind.APPS,GuardianGlyph.Kind.BRUSH,GuardianGlyph.Kind.SHIELD,GuardianGlyph.Kind.SEARCH};
   Runnable[] actions={()->navigate(GuardianNavigation.Screen.HOME),()->navigate(GuardianNavigation.Screen.WATCH),this::showInventory,this::showCleaner,this::showProtection,this::showSearch};
   int fontWidth=Math.round(54*getResources().getConfiguration().fontScale);
   boolean compact=getResources().getConfiguration().screenWidthDp<fontWidth*6+28;
   for(int i=0;i<titles.length;i++){
     boolean active=i==0&&page==GuardianNavigation.Screen.HOME||i==1&&page==GuardianNavigation.Screen.WATCH||i==4&&page==GuardianNavigation.Screen.PROTECTION;
     Button b=navButton(titles[i],icons[i],active,actions[i]);
     row.addView(b,compact?new LinearLayout.LayoutParams(dp(Math.max(54,fontWidth)),-2):new LinearLayout.LayoutParams(0,-2,1));
   }
   holder.addView(row,new HorizontalScrollView.LayoutParams(-1,-2));
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
   params.setMargins(dp(12),dp(4),dp(12),dp(7));root.addView(holder,params);
 }
 private Button headerButton(String title,GuardianGlyph.Kind kind,Runnable run){
   Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextColor(FG);b.setTextSize(12);
   b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));
   b.setCompoundDrawablesRelative(glyph(kind,SUB,17),null,null,null);b.setCompoundDrawablePadding(dp(4));
   b.setPadding(dp(8),dp(4),dp(8),dp(4));
   b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3362f3a3),dockGlass(false,10),null));
   b.setOnClickListener(v->run.run());return b;
 }
 private void header(LinearLayout l){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   row.setPadding(dp(12),dp(6),dp(12),dp(6));
   ImageView logo=new ImageView(this);logo.setImageDrawable(new GuardianGlyph(GuardianGlyph.Kind.SHIELD,GREEN));
   logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   row.addView(logo,new LinearLayout.LayoutParams(dp(23),dp(23)));
   TextView heading=new TextView(this);heading.setText("Android Guardian");heading.setTextSize(19);heading.setTextColor(FG);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);heading.setPadding(dp(6),0,dp(5),0);
   boolean stackHeader=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>1.15f;
   row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout controls=stackHeader?new LinearLayout(this):row;
   controls.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
   Button globe=headerButton(text("Idioma","Language","Idioma"),GuardianGlyph.Kind.GLOBE,this::chooseLanguage);
   controls.addView(globe,new LinearLayout.LayoutParams(-2,-2));
   Button theme=headerButton(text("Tema","Theme","Tema"),GuardianGlyph.Kind.MOON,this::chooseAppearance);
   LinearLayout.LayoutParams themeParams=new LinearLayout.LayoutParams(-2,-2);themeParams.setMarginStart(dp(6));controls.addView(theme,themeParams);
   l.addView(row,new LinearLayout.LayoutParams(-1,-2));
   if(stackHeader){controls.setPadding(dp(12),0,dp(12),dp(6));l.addView(controls,new LinearLayout.LayoutParams(-1,-2));}
   {View divider=new View(this);divider.setBackgroundColor(BORDER);l.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));}
 }
 private void chooseLanguage(){
   GuardianCopy.Lang[] values=GuardianCopy.Lang.values();
   String[] names=new String[values.length];for(int i=0;i<names.length;i++)names[i]=values[i].flag()+"  "+values[i].display;
   new AlertDialog.Builder(this).setTitle(text("Idioma da navegação (tradução inicial)","Navigation language (initial translation)","Idioma de navegación (traducción inicial)"))
       .setSingleChoiceItems(names,language.ordinal(),(d,n)->{
         getSharedPreferences("guardian_ui",MODE_PRIVATE).edit().putString("language",values[n].name()).apply();
         language=values[n];d.dismiss();render();
       }).setNegativeButton(text("Cancelar","Cancel","Cancelar"),null).show();
 }
 private void chooseAppearance(){
   String[] choices={text("Vidro verde escuro","Dark green glass","Vidrio verde oscuro"),
       text("Preto","Black","Negro"),text("Branco translúcido","Light glass","Vidrio claro"),text("Neon violeta","Violet neon","Neón violeta"),"Guardian Black",GuardianPanel.NAMES[0],GuardianPanel.NAMES[1],GuardianPanel.NAMES[2]};
   int current=getSharedPreferences("guardian_ui",MODE_PRIVATE).getInt("appearance",GuardianPanel.FIRST);
   String[] ordered=new String[choices.length];
   int selected=0;
   for(int i=0;i<ordered.length;i++){
     int id=GuardianPanel.choice(i);
     ordered[i]=choices[id];
     if(id==current)selected=i;
   }
   new AlertDialog.Builder(this).setTitle(text("Aparência da tela principal","Main screen appearance","Apariencia de la pantalla principal"))
       .setSingleChoiceItems(ordered,selected,(d,n)->{
         getSharedPreferences("guardian_ui",MODE_PRIVATE).edit().putInt("appearance",GuardianPanel.choice(n)).apply();
         d.dismiss();recreate();
       }).setNegativeButton(text("Cancelar","Cancel","Cancelar"),null).show();
 }
 private void showProtection(){navigate(GuardianNavigation.Screen.PROTECTION);}
 private void renderProtection(LinearLayout l){
   label(l,"Central de proteção",23,FG,true,Gravity.START);
   protection=new GuardianReview(this,glass(l),FG,SUB,GREEN,lightUi?0xff086687:0xff61d9ff);
   renderDeviceCenter(l);
   boolean narrow=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>1.2f;
   LinearLayout r=watchTileRow(l,narrow);
   watchTile(r,"Bateria","Consumo por aplicativo",GuardianGlyph.Kind.BATTERY,this::showBattery,narrow);
   watchTile(r,"Uso de dados","Consultar no Android",GuardianGlyph.Kind.CHART,this::openDataUsage,narrow);
   r=watchTileRow(l,narrow);
   watchTile(r,"Privacidade","Acessos especiais",GuardianGlyph.Kind.LOCK,this::showShield,narrow);
   watchTile(r,"Gerenciar apps","Cache, parada e dados",GuardianGlyph.Kind.APPS,this::showInventory,narrow);
   action(l,"Vigiar permissões especiais  ›",false,()->startActivity(new Intent(this,SpecialAccessActivity.class)));
   label(l,"Recursos frequentes",18,FG,true,Gravity.START);
   r=watchTileRow(l,narrow);
   watchTile(r,"Duplicados","Fotos e documentos",GuardianGlyph.Kind.DATA,this::showDuplicates,narrow);
   watchTile(r,"Assistente","Orientações locais",GuardianGlyph.Kind.INFO,this::showHelp,narrow);
   button(l,"Diagnóstico do aparelho",this::showDeviceDiagnostics);
 }
 private void openDataUsage(){
   try{startActivity(new Intent(Settings.ACTION_DATA_USAGE_SETTINGS));}
   catch(RuntimeException e){Toast.makeText(this,"Uso de dados indisponível neste aparelho.",Toast.LENGTH_LONG).show();}
 }
 private void showSafetyGuide(){
   GuardianSafety.Operation[] operations=GuardianSafety.Operation.values();
   String[] labels=new String[operations.length];
   for(int i=0;i<labels.length;i++)labels[i]=GuardianSafety.label(operations[i].level)+" · "+operations[i].title;
   new AlertDialog.Builder(this).setTitle("Guia Guardian · orientações locais")
       .setItems(labels,(d,n)->GuardianSafetyDialog.explain(this,operations[n])).setNegativeButton("Fechar",null).show();
 }
 private void showDeviceDiagnostics(){startActivity(new Intent(this,DeviceDiagnosticsActivity.class));}
 private void showDuplicates(){startActivity(new Intent(this,DuplicateFilesActivity.class));}
 private void showCleaner(){startActivity(new Intent(this,GuardianCleanerActivity.class));}
 private void showApkAnalysis(){startActivity(new Intent(this,GuardianApkActivity.class));}
 private void showHelp(){startActivity(new Intent(this,GuardianHelpActivity.class));}
 private void showSearch(){
   final String[] titles={"Acessibilidade · Guardian Watch","Permissões especiais · Guardian Shield","Bateria · Guardian Battery",
       "Aplicativos · Guardian Manager","Android Auto · Áudio","Arquivos duplicados · fotos e documentos",
       "Guia de segurança","Forçar parada · Bateria","Limpar cache ou dados · Apps","Guardian Cleaner · limpeza e resíduos","Análise de APK · antivírus em desenvolvimento","Assistente Guardian · ajuda local","Diagnóstico do aparelho · sensores e tela","AutoCar · Guardian Audio"};
   final Runnable[] actions={()->navigate(GuardianNavigation.Screen.WATCH),this::showShield,this::showBattery,
       this::showInventory,this::showAudio,this::showDuplicates,this::showSafetyGuide,this::showBattery,this::showInventory,this::showCleaner,this::showApkAnalysis,this::showHelp,this::showDeviceDiagnostics,this::openAutoCar};
   LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(16),dp(8),dp(16),dp(10));
   EditText query=new EditText(this);query.setSingleLine(true);query.setHint(text("Pesquisar função ou aplicativo","Search feature or app","Buscar función o aplicación"));layout.addView(query);
   ListView list=new ListView(this);layout.addView(list,new LinearLayout.LayoutParams(-1,dp(260)));
   Button apps=new Button(this);apps.setAllCaps(false);apps.setText(text("Buscar no catálogo de aplicativos","Search installed apps","Buscar aplicaciones instaladas"));layout.addView(apps);
   AlertDialog dialog=new AlertDialog.Builder(this).setTitle(text("Pesquisa Guardian","Guardian search","Búsqueda Guardian")).setView(layout).setNegativeButton(text("Fechar","Close","Cerrar"),null).create();
   java.util.ArrayList<Integer> visible=new java.util.ArrayList<>();
   ArrayAdapter<String> matches=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new java.util.ArrayList<String>());
   list.setAdapter(matches);
   Runnable refresh=()->{
     visible.clear();matches.clear();String q=query.getText().toString();
     for(int i=0;i<titles.length;i++)if(QuickAccessModel.matches(titles[i],"",q)){visible.add(i);matches.add(titles[i]);}
     matches.notifyDataSetChanged();
   };
   query.addTextChangedListener(new android.text.TextWatcher(){
     public void beforeTextChanged(CharSequence s,int start,int count,int after){}
     public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}
     public void afterTextChanged(android.text.Editable e){}
   });
   list.setOnItemClickListener((p,v,i,id)->{int index=visible.get(i);dialog.dismiss();actions[index].run();});
   apps.setOnClickListener(v->{String q=query.getText().toString();dialog.dismiss();startActivity(new Intent(this,AppCatalogActivity.class).putExtra(AppCatalogActivity.EXTRA_QUERY,q));});
   refresh.run();dialog.show();
 }
 private TextView label(LinearLayout l,String text,int size,int color,boolean bold,int gravity){
   TextView t=new TextView(this);t.setText(text);t.setTextColor(color);t.setTextSize(size);
   t.setGravity(gravity);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
   t.setPadding(0,dp(4),0,dp(4));l.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
 }
 /** Native application icon and accessible text; no downloaded or imitation logo. */
 private void appCardHeader(LinearLayout card,String pkg,android.content.pm.ApplicationInfo knownApp,
                            String title,String serviceLabel){
   LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
   row.setGravity(Gravity.CENTER_VERTICAL);
   ImageView icon=new ImageView(this);
   icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
   icon.setPadding(dp(4),dp(4),dp(4),dp(4));
   icon.setBackground(panel(0xffe1ece5,0xffb7cdc0,0xff648775,15));
   icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(60),dp(60));iconParams.setMarginEnd(dp(12));
   row.addView(icon,iconParams);
   LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);
   row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   label(words,title,18,FG,true,Gravity.START);
   if(serviceLabel!=null&&!serviceLabel.isEmpty()&&!serviceLabel.equals(title))
     label(words,serviceLabel,14,SUB,false,Gravity.START);
   card.addView(row,new LinearLayout.LayoutParams(-1,-2));
   if(cardIcons==null)cardIcons=new AppInventory.IconLoader(this,52);
   cardIcons.bind(icon,pkg,knownApp);
 }
 private void gap(LinearLayout l,int height){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
 private void emblem(LinearLayout l,int size){
   ImageView image=new ImageView(this);image.setImageResource(R.drawable.guardian_emblem);
   image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(size),dp(size));params.gravity=Gravity.CENTER_HORIZONTAL;
   l.addView(image,params);
 }
 private LinearLayout glass(LinearLayout l){
   LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(16),dp(15),dp(16),dp(15));
   c.setBackground(glassBackground(false));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,dp(8));l.addView(c,p);return c;
 }
 private Button action(LinearLayout l,String text,boolean primary,Runnable run){
   Button b=new Button(this);b.setAllCaps(false);b.setText(text);b.setTextSize(16);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
   b.setTextColor(primary?(lightUi?0xfffafffc:DARK):FG);b.setMinHeight(dp(54));b.setPadding(dp(14),dp(10),dp(14),dp(10));
   b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(primary?0x33000000:0x3362f3a3),
      panel(primary?(lightUi||violetUi?GREEN:0xff9dffc6):GLASS,primary?GREEN:GLASS,primary?0:BORDER,18),null));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(6),0,dp(6));l.addView(b,p);
   b.setOnClickListener(v->run.run());return b;
 }
 private void openAutoCar(){startActivity(new Intent(this,CarMicActivity.class));}
 private void autoCarShortcut(LinearLayout parent){
   String slogan=text("Seu som, seu caminho.","Your sound, your journey.","Tu sonido, tu camino.");
   boolean compact=getResources().getConfiguration().screenWidthDp<350||getResources().getConfiguration().fontScale>1.2f;
   Button shortcut=new Button(this);shortcut.setAllCaps(false);shortcut.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   shortcut.setTextColor(FG);shortcut.setTextSize(18);shortcut.setMinHeight(dp(66));
   shortcut.setPadding(dp(12),dp(8),dp(12),dp(8));
   android.text.SpannableString words=new android.text.SpannableString("AutoCar\n"+slogan);
   words.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,7,0);
   words.setSpan(new android.text.style.ForegroundColorSpan(GREEN),0,7,0);
   words.setSpan(new android.text.style.RelativeSizeSpan(.74f),8,words.length(),0);
   shortcut.setText(words);
   android.graphics.drawable.Drawable car=getDrawable(R.drawable.guardian_car);
   int width=compact?76:112;
   car.setBounds(0,0,dp(width),dp(Math.round(width*154f/320)));
   GuardianGlyph arrow=new GuardianGlyph(GuardianGlyph.Kind.FORWARD,GREEN);arrow.setBounds(0,0,dp(20),dp(20));
   shortcut.setCompoundDrawablesRelative(car,null,arrow,null);shortcut.setCompoundDrawablePadding(dp(9));
   shortcut.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3062f3a3),
     panel(lightUi?0xffd6f4e7:violetUi?0xff34274c:0xff123c38,GLASS,BORDER,20),null));
   shortcut.setContentDescription(text("AutoCar · Abrir painel de áudio do carro","AutoCar · Open car audio panel","AutoCar · Abrir panel de audio del coche"));
   shortcut.setOnClickListener(v->openAutoCar());
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(8);parent.addView(shortcut,params);
 }
 private void renderGuardianHeader(LinearLayout parent){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
   TextView heading=new TextView(this);heading.setText("Android Guardian");heading.setTextSize(19);heading.setTextColor(FG);heading.setTypeface(Typeface.DEFAULT_BOLD);
   row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   guardianHeaderButton(row,"🔔","Notificações e histórico",this::showGuardianNotifications);
   guardianHeaderButton(row,"👤","Conta e backup",this::showGuardianAccount);
   guardianHeaderButton(row,"⚙","Configurações",this::showGuardianSettings);
   parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 private void guardianHeaderButton(LinearLayout row,String glyph,String description,Runnable run){
   Button b=new Button(this);b.setAllCaps(false);b.setText(glyph);b.setTextSize(22);b.setTextColor(GREEN);
   b.setContentDescription(description);b.setPadding(0,0,0,0);b.setMinWidth(0);b.setMinimumWidth(0);
   b.setBackground(glassBackground(false));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),dp(48));p.setMargins(dp(3),0,0,0);row.addView(b,p);
   b.setOnClickListener(v->run.run());
 }
 private void showGuardianNotifications(){
   new AlertDialog.Builder(this).setTitle("Central de notificações")
     .setItems(new String[]{"Histórico local de diagnósticos","Abrir Guardian Watch","Configurações de notificações do Android"},(d,n)->{
       if(n==0)showHistory();
       else if(n==1)navigate(GuardianNavigation.Screen.WATCH);
       else try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
       catch(RuntimeException e){Toast.makeText(this,"Configurações indisponíveis.",Toast.LENGTH_SHORT).show();}
     }).setNegativeButton("Fechar",null).show();
 }
 private GuardianAccount guardianAccount;
 private GuardianAccount accountPanel(){
   if(guardianAccount==null)guardianAccount=new GuardianAccount(this);
   return guardianAccount;
 }
 private void showGuardianAccount(){accountPanel().show();}
 @Override protected void onActivityResult(int request,int result,Intent data){
   super.onActivityResult(request,result,data);
   if(request==GuardianAccount.PICK)accountPanel().result(result,data);
 }
 private void showGuardianSettings(){
   new AlertDialog.Builder(this).setTitle("Configurações do Guardian")
     .setItems(new String[]{"Aparência","Idioma","Notificações","Conta e backup","Orientações de segurança","Sobre o aplicativo","Informações · Android e iPhone"},(d,n)->{
       switch(n){case 0:chooseAppearance();break;case 1:chooseLanguage();break;case 2:showGuardianNotifications();break;case 3:showGuardianAccount();break;case 4:showSafetyGuide();break;case 5:showAbout();break;case 6:diagnosticInfo();break;}
     }).setNegativeButton("Fechar",null).show();
 }
 private android.graphics.drawable.GradientDrawable dashboardSurface(boolean primary){
   if(blackUi)return primary?panel(0xffa5ffdc,GREEN,0xffc7ffea,16):blackPanel(false,16);
   android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,primary?new int[]{0xff327d68,0xff164638}:new int[]{0xff344d54,0xff20383e});
   d.setCornerRadius(dp(16));d.setStroke(dp(1),primary?0xff83e6bd:0xff628b89);return d;
 }
 private void renderApprovedDashboard(LinearLayout parent){
   LinearLayout hero=glass(parent);
   hero.setBackground(dashboardSurface(false));
   View shield=new GuardianShieldView(this,violetUi,blackUi,
       text("Pausar animação do escudo","Pause shield animation","Pausar animación del escudo"),
       text("Retomar animação do escudo","Resume shield animation","Reanudar animación del escudo"));
   hero.addView(shield,new LinearLayout.LayoutParams(-1,dp(blackUi?166:205)));
   label(hero,"Central de proteção",23,Color.WHITE,true,Gravity.CENTER);
   label(hero,"Monitoramento inteligente do dispositivo",14,0xffb4c9cc,false,Gravity.CENTER);
   action(hero,"▶  Executar diagnóstico",true,this::showProtection).setBackground(dashboardSurface(true));
   String[] names={"Bateria","Segurança","Acessibilidade","Limpeza","Aplicativos","Áudio"};
   String[] subtitles={"Consumo inteligente","Verificação de riscos","Proteção dos serviços","Arquivos e resíduos","Gerenciamento","Volume e diagnóstico"};
   GuardianGlyph.Kind[] symbols={GuardianGlyph.Kind.BATTERY,GuardianGlyph.Kind.SHIELD,
       GuardianGlyph.Kind.EYE,GuardianGlyph.Kind.BRUSH,GuardianGlyph.Kind.APPS,GuardianGlyph.Kind.CHART};
   String[] glyphs={"▰","⛨","☝","✧","▦","≋"};
   Runnable[] runs={this::showBattery,this::showShield,this::showAccessibilityCatalog,this::showCleaner,this::showInventory,this::showAudio};
   int columns=blackUi?2:3;
   if(getResources().getConfiguration().fontScale>1.2f||getResources().getConfiguration().screenWidthDp<350)columns=2;
   for(int i=0;i<names.length;i+=columns){
     LinearLayout row=new LinearLayout(this);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
     for(int j=i;j<Math.min(i+columns,names.length);j++){
       final Runnable run=runs[j];LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(3),dp(10),dp(3),dp(10));tile.setMinimumHeight(dp(96));tile.setBackground(dashboardSurface(false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(4),dp(3),dp(4));row.addView(tile,lp);
       if(blackUi){
         tile.setBackground(new android.graphics.drawable.RippleDrawable(
             android.content.res.ColorStateList.valueOf(0x3362f3a3),blackPanel(false,16),null));
         ImageView symbol=new ImageView(this);
         symbol.setImageDrawable(glyph(symbols[j],GREEN,26));
         symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
         tile.addView(symbol,new LinearLayout.LayoutParams(dp(28),dp(28)));
       }else label(tile,glyphs[j],27,0xff8cf5bd,true,Gravity.CENTER);
       label(tile,names[j],14,Color.WHITE,true,Gravity.CENTER);
       label(tile,subtitles[j],blackUi?12:11,blackUi?SUB:0xffb4c9cc,false,Gravity.CENTER);tile.setContentDescription(names[j]+", "+subtitles[j]);tile.setFocusable(true);tile.setOnClickListener(v->run.run());
     }
   }
 }
 private void renderHome(LinearLayout l){
   if(liquid==null){
     renderGuardianHeader(l);
     renderApprovedDashboard(l);
     autoCarShortcut(l);
   }else{
     GuardianShieldView shield=new GuardianShieldView(this,liquid.index==2,false,
         text("Pausar animação do escudo","Pause shield animation","Pausar animación del escudo"),
         text("Retomar animação do escudo","Resume shield animation","Reanudar animación del escudo"));
     liquid.dashboard(l,shield,this::showProtection,new Runnable[]{this::showBattery,this::showShield,
         this::showAccessibilityCatalog,this::showCleaner,this::showInventory,this::showAudio},this::openAutoCar);
   }
 }
 private void renderDeviceCenter(LinearLayout l){
   action(l,text("Acesso","Access","Acceso"),false,()->navigate(GuardianNavigation.Screen.WATCH));
   action(l,text("Pesquisa","Search","Buscar"),false,this::showSearch);
   action(l,"Guardian IA · Orientações locais",false,this::showHelp);
   renderShizukuControl(l);
   if(BuildConfig.DEBUG){
     LinearLayout offline=glass(l);
     offlineToggle=new CheckBox(this);
     offlineToggle.setText("Usar diagnóstico sem Shizuku");
     offlineToggle.setTextSize(17);
     offlineToggle.setTextColor(FG);
     offlineToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
     offlineToggle.setMinHeight(dp(48));
     offlineToggle.setSaveEnabled(false);
     offline.addView(offlineToggle,-1,-2);
     offlineStatus=label(offline,"",13,SUB,false,Gravity.START);
     offlineStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
     offlineToggle.setOnClickListener(v->setLocalUse(((CheckBox)v).isChecked()));
   }
   LinearLayout dashboard=l;
   if(language!=GuardianCopy.Lang.PT&&language!=GuardianCopy.Lang.PTPT)label(l,"Navigation translation only · Safety instructions in Portuguese",12,SUB,false,Gravity.CENTER);
   LinearLayout extras=new LinearLayout(this);extras.setOrientation(LinearLayout.VERTICAL);
   overview=new DeviceOverview(this,dashboard,language,lightUi,blackUi||DARK==0xff080b0c,FG,SUB,GREEN,BORDER,()->BatteryDashboard.show(this),this::showCleaner,this::showApkAnalysis,()->{
     toolsExpanded=true;extras.setVisibility(View.VISIBLE);
     extras.post(()->{if(page==GuardianNavigation.Screen.PROTECTION&&scroll!=null)scroll.smoothScrollTo(0,extras.getTop());});
   });
   dashboard.addView(extras,new LinearLayout.LayoutParams(-1,-2));
   extras.setVisibility(toolsExpanded?View.VISIBLE:View.GONE);
   action(extras,text("Fechar ferramentas","Close tools","Cerrar herramientas"),false,()->{toolsExpanded=false;extras.setVisibility(View.GONE);});
   l=extras;
   module(l,"Diagnóstico do aparelho","Tela, sensores e recursos detectados","DEV",this::showDeviceDiagnostics);
   Button car=action(l,"AutoCar · Guardian Audio   ›",false,this::openAutoCar);
   android.graphics.drawable.Drawable autoIcon=getDrawable(R.drawable.guardian_car);
   autoIcon.setBounds(0,0,dp(84),dp(42));
   car.setCompoundDrawablesRelative(autoIcon,null,null,null);
   car.setCompoundDrawablePadding(dp(8));
   car.setBackground(glassBackground(false));
   infoButton(l,GuardianSafety.Operation.AUDIO);
   LinearLayout status=glass(l);
   label(status,"Guardian Watch",22,FG,true,Gravity.START);
   homeStatus=label(status,"",15,SUB,false,Gravity.START);
   label(status,"Acompanhe acessibilidade e permissões especiais escolhidas. Monitor ativo não significa proteção confirmada.",14,SUB,false,Gravity.START);
   action(status,"Abrir Watch  ›",true,()->navigate(GuardianNavigation.Screen.WATCH));
   infoButton(status,GuardianSafety.Operation.WATCH);
   renderQuickAccess(l);
   label(l,"Ferramentas",20,FG,true,Gravity.START);
   module(l,"Guardian Battery","Consumo por aplicativo, seleção e leituras de bateria","BAT",this::showBattery);
   module(l,"Guardian Shield","Permissões especiais · diagnóstico inicial","SHD",this::showShield);
   module(l,"Vigilância de permissões","Notificações e administradores do dispositivo","ACE",()->startActivity(new Intent(this,SpecialAccessActivity.class)));
   module(l,"Guardian Recovery","Revisão de falhas e recuperação assistida","REC",()->{
     filter=2;navigate(GuardianNavigation.Screen.WATCH);requestDiagnostic();
   });
   module(l,"Guardian Manager","Painel de aplicativos, filtros e seleção","APP",this::showInventory);
   module(l,"Autorizações de acessibilidade","Serviços instalados · ativar e desativar","ACE",this::showAccessibilityCatalog);
   module(l,"Diagnóstico de áudio","Android Auto · Rota e comparação de estados","AUD",this::showAudio);
   gap(l,6);
   module(l,"Arquivos duplicados","Comparar fotos e documentos selecionados","DUP",this::showDuplicates);
   module(l,"Assistente Guardian","Pesquisar orientações locais sobre benefícios e riscos","GUI",this::showHelp);
   label(l,"Em desenvolvimento",17,SUB,true,Gravity.START);
   upcoming(l,"Motor antivírus","IA generativa","Tradução integral");
   action(l,"Sobre o aplicativo",false,this::showAbout);
   action(l,"Escolher painel inicial",false,this::chooseAppearance);
   updateMonitorUi();
 }
 private void renderQuickAccess(LinearLayout l){
   LinearLayout card=glass(l);
   label(card,"Acessos rápidos",20,FG,true,Gravity.START);
   java.util.List<QuickAccess.Entry> entries=QuickAccess.saved(this);
   label(card,entries.isEmpty()?"Escolha os aplicativos que você usa com frequência.":entries.size()+" atalhos salvos neste aparelho.",14,SUB,false,Gravity.START);
   for(int i=0;i<Math.min(entries.size(),4);i++){
     QuickAccess.Entry entry=entries.get(i);
     LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
     Button open=new Button(this);open.setAllCaps(false);open.setText(entry.name);
     open.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);open.setTextColor(FG);
     try{android.graphics.drawable.Drawable icon=getPackageManager().getApplicationIcon(entry.pkg);
       icon.setBounds(0,0,dp(32),dp(32));open.setCompoundDrawables(icon,null,null,null);open.setCompoundDrawablePadding(dp(8));
     }catch(PackageManager.NameNotFoundException | RuntimeException ignored){}
     open.setOnClickListener(v->QuickAccess.launch(this,entry.pkg));
     row.addView(open,new LinearLayout.LayoutParams(0,dp(58),1));
     Button remove=new Button(this);remove.setText("×");remove.setContentDescription("Remover atalho de "+entry.name);
     remove.setOnClickListener(v->{if(QuickAccess.remove(this,entry.pkg))render();else Toast.makeText(this,"Não foi possível remover.",Toast.LENGTH_SHORT).show();});
     row.addView(remove,new LinearLayout.LayoutParams(dp(52),dp(58)));card.addView(row);
   }
   if(entries.size()>4)action(card,"Ver todos os atalhos",false,()->QuickAccess.showAll(this,this::selectQuickApps));
   action(card,entries.isEmpty()?"Selecionar aplicativos":"Editar atalhos",true,this::selectQuickApps);
 }
 private void selectQuickApps(){
   if(quickLoading)return;
   quickLoading=true;
   Toast.makeText(this,"Carregando aplicativos disponíveis…",Toast.LENGTH_SHORT).show();
   worker.execute(()->{
     java.util.List<QuickAccess.Entry> apps;
     try{apps=QuickAccess.available(this);}catch(RuntimeException e){apps=null;}
     final java.util.List<QuickAccess.Entry> result=apps;
     handler.post(()->{
       quickLoading=false;
       if(destroyed || isFinishing() || page!=GuardianNavigation.Screen.PROTECTION)return;
       if(result==null)Toast.makeText(this,"Não foi possível consultar os aplicativos.",Toast.LENGTH_LONG).show();
       else QuickAccess.showSelector(this,result,()->{if(!destroyed && page==GuardianNavigation.Screen.PROTECTION)render();});
     });
   });
 }
 private void upcoming(LinearLayout l,String... names){
   LinearLayout c=glass(l);
   for(String name:names)label(c,name+"  ·  em breve",15,SUB,false,Gravity.START);
 }
 private void module(LinearLayout l,String title,String description,String shortName,Runnable run){
   Button card=new Button(this);card.setAllCaps(false);card.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
   card.setTextSize(16);card.setTextColor(FG);card.setMinHeight(dp(78));
   card.setPadding(dp(16),dp(12),dp(16),dp(12));
   String heading=shortName+"   /   "+title+"  ›";
   android.text.SpannableString titleAndDesc=new android.text.SpannableString(heading+"\n"+description);
   titleAndDesc.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,heading.length(),0);
   titleAndDesc.setSpan(new android.text.style.ForegroundColorSpan(GREEN),0,shortName.length(),0);
   titleAndDesc.setSpan(new android.text.style.ForegroundColorSpan(SUB),heading.length()+1,titleAndDesc.length(),0);
   titleAndDesc.setSpan(new android.text.style.RelativeSizeSpan(0.88f),heading.length()+1,titleAndDesc.length(),0);
   card.setText(titleAndDesc);
   card.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3362f3a3),glassBackground(false),null));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));l.addView(card,p);
   card.setOnClickListener(v->run.run());
   GuardianSafety.Operation op;
   switch(shortName){
     case "BAT":op=GuardianSafety.Operation.BATTERY;break;
     case "SHD":case "REC":case "ACE":op=GuardianSafety.Operation.PERMISSIONS;break;
     case "APP":op=GuardianSafety.Operation.APPS;break;
     case "AUD":op=GuardianSafety.Operation.AUDIO;break;
     case "DUP":op=GuardianSafety.Operation.DUPLICATES;break;
     case "CLN":op=GuardianSafety.Operation.CLEANER;break;
     case "APK":op=GuardianSafety.Operation.ANTIVIRUS;break;
     default:return;
   }
   infoButton(l,op);
 }
 private void infoButton(LinearLayout parent,GuardianSafety.Operation op){
   Button info=new Button(this);info.setAllCaps(false);info.setText("ⓘ  "+GuardianSafety.label(op.level));info.setTextSize(12);
   int riskColor=lightUi?(op.level==GuardianSafety.Level.GREEN?0xff12623e:op.level==GuardianSafety.Level.YELLOW?0xff855400:0xffa51d29):GuardianSafetyDialog.color(op.level);
   info.setTextColor(riskColor);info.setBackground(glassBackground(false));
   info.setContentDescription("Informações de risco: "+op.title);
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(44));params.setMargins(0,0,0,dp(8));parent.addView(info,params);
   info.setOnClickListener(v->GuardianSafetyDialog.explain(this,op));
 }
 private void showInventory(){
   new AlertDialog.Builder(this).setTitle("Consultar aplicativos instalados?")
     .setMessage("O Guardian Manager consulta nomes e pacotes dos aplicativos visíveis neste perfil, inclusive os de sistema quando disponíveis. O inventário é local, sem envio externo. Marque aplicativos para revisão; a seleção não altera permissões.")
     .setNegativeButton("Cancelar",null).setPositiveButton("Consultar",(d,w)->startActivity(new Intent(this,AppCatalogActivity.class))).show();
 }
 private void showAccessibilityCatalog(){
   startActivity(new Intent(this,AppCatalogActivity.class).putExtra(AppCatalogActivity.EXTRA_ACCESSIBILITY,true));
 }
 private void showAudio(){
   if(audioDialog!=null && audioDialog.isShowing())return;
   LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
   panel.setPadding(dp(18),dp(8),dp(18),dp(8));
   label(panel,"Diagnóstico de mídia — Android Auto",18,FG,true,Gravity.START);
   action(panel,"Teste de microfone sem salvar",true,()->startActivity(new Intent(this,CarMicActivity.class)));
   label(panel,"Só o teste manual acima usa o microfone. As consultas abaixo não captam áudio. O reinício assistido interrompe a conexão.",14,SUB,false,Gravity.START);
   gap(panel,10);
   TextView route=label(panel,AudioDiagnostics.capture(this),14,FG,false,Gravity.START);
   button(panel,"Atualizar indicadores",()->route.setText(AudioDiagnostics.capture(this)));
   button(panel,"Consultar rota via Shizuku",this::showAudioRoute);
   button(panel,"Tentar recuperar áudio via Shizuku",this::tryAudioRecovery);
   button(panel,"Comparar estados A/B",this::showAudioDiagnostics);
   button(panel,"Abrir configurações do Android Auto",this::openAndroidAutoSettings);
   ScrollView content=new ScrollView(this);content.addView(panel);
   AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Guardian Audio — carro estacionado")
      .setView(content).setPositiveButton("Fechar",null).create();
   audioDialog=dialog;
   dialog.setOnDismissListener(d->{if(audioDialog==dialog)audioDialog=null;});
   dialog.show();
 }
 private void tryAudioRecovery(){
   ShizukuUsage.State state=ShizukuUsage.state(this);
   if(state==ShizukuUsage.State.NEEDS_PERMISSION){
     try{Shizuku.requestPermission(45);}catch(RuntimeException ignored){}
     return;
   }
   if(state!=ShizukuUsage.State.AUTHORIZED){Toast.makeText(this,state.label,Toast.LENGTH_LONG).show();return;}
   if(audioBridge!=null && audioBridge.pending())return;
   new AlertDialog.Builder(this).setTitle("Tentar recuperar áudio — carro estacionado")
     .setMessage("O Guardian pode encerrar o Android Auto e abrir suas configurações para reconexão. Nenhum microfone será aberto; Wi-Fi e Bluetooth não serão desligados. A conexão será interrompida e não há garantia de recuperação do som.")
     .setNegativeButton("Cancelar",null).setPositiveButton("Estou estacionado",(d,w)->{
       if(ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
       if(audioBridge==null)audioBridge=new CarAudioDiagnosticBridge(this);
       audioBridge.restart(result->{
         if(destroyed||isFinishing())return;
         if("STOPPED".equals(result)){
           Toast.makeText(this,"Android Auto encerrado. Reconecte e verifique o som.",Toast.LENGTH_LONG).show();
           if(audioDialog!=null)audioDialog.dismiss();
           openAndroidAutoSettings();
         }else Toast.makeText(this,"Não foi possível confirmar o encerramento.",Toast.LENGTH_LONG).show();
       });
     }).show();
 }
 private void openAndroidAutoSettings(){
   try{
     startActivity(new Intent("com.google.android.projection.gearhead.SETTINGS").setPackage("com.google.android.projection.gearhead"));
   }catch(RuntimeException ignored){
     try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:com.google.android.projection.gearhead")));}
     catch(RuntimeException ex){Toast.makeText(this,"Configurações do Android Auto indisponíveis.",Toast.LENGTH_LONG).show();}
   }
 }
 private void showAudioRoute(){
   ShizukuUsage.State state=ShizukuUsage.state(this);
   if(state==ShizukuUsage.State.NEEDS_PERMISSION){
     try{Shizuku.requestPermission(45);}catch(RuntimeException ignored){Toast.makeText(this,"Shizuku indisponível.",Toast.LENGTH_SHORT).show();}
     return;
   }
   if(state!=ShizukuUsage.State.AUTHORIZED){
     Toast.makeText(this,"Inicie e autorize o Shizuku para diagnóstico avançado. Indicadores básicos disponíveis.",Toast.LENGTH_LONG).show();
     return;
   }
   if(audioBridge!=null && audioBridge.pending()){
     Toast.makeText(this,"Consulta em andamento.",Toast.LENGTH_SHORT).show();return;
   }
   Toast.makeText(this,"Consultando a rota de mídia, sem alterar o sistema…",Toast.LENGTH_SHORT).show();
   captureAudioState(result->showAudioReport("Diagnóstico de mídia",result));
 }
 private void captureAudioState(java.util.function.Consumer<String> callback){
   String basic=AudioDiagnostics.capture(this);
   if(ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED || audioBridge!=null && audioBridge.pending()){
     callback.accept(basic+"\n\nShizuku: consulta avançada indisponível.");return;
   }
   if(audioBridge==null)audioBridge=new CarAudioDiagnosticBridge(this);
   audioBridge.read(detail->{
     if(destroyed || isFinishing())return;
     callback.accept(basic+"\n\nRoteamento informado pelo sistema (Shizuku)\n"
       +(detail.isEmpty()?"Campos de rota não reconhecidos ou consulta indisponível.":detail));
   });
 }
 private void showAudioReport(String title,String report){
   if(destroyed || isFinishing())return;
   new AlertDialog.Builder(this).setTitle(title).setMessage(report)
     .setPositiveButton("Fechar",null).setNeutralButton("Copiar",(dialog,which)->{
       android.content.ClipboardManager clip=getSystemService(android.content.ClipboardManager.class);
       if(clip!=null)clip.setPrimaryClip(android.content.ClipData.newPlainText("Guardian Audio",report));
     }).show();
 }
 private void showAudioDiagnostics(){
   String[] items={"Capturar A em 12 s — carro conectado, som mudo",
      "Capturar B em 12 s — carro conectado, som presente","Ver ou copiar comparação","Limpar capturas"};
   new AlertDialog.Builder(this).setTitle("Comparar áudio — carro estacionado")
     .setItems(items,(d,i)->{
       if(i<2){
         if(audioCapture!=null)handler.removeCallbacks(audioCapture);
         boolean soundPresent=i==1;
         audioCapture=()->{
           audioCapture=null;
           captureAudioState(result->{
             AudioDiagnostics.save(this,soundPresent,result);
             Toast.makeText(this,"Captura "+(soundPresent?"B":"A")+" registrada.",Toast.LENGTH_SHORT).show();
           });
         };
         handler.postDelayed(audioCapture,12000L);
         Toast.makeText(this,"Captura em 12 s. Prepare a condição indicada; esta consulta não aciona o microfone.",Toast.LENGTH_LONG).show();
       }else if(i==2){
         showAudioReport("Comparação de áudio",AudioDiagnostics.report(this));
       }else {
         if(audioCapture!=null){handler.removeCallbacks(audioCapture);audioCapture=null;}
         AudioDiagnostics.clear(this);
         Toast.makeText(this,"Capturas apagadas.",Toast.LENGTH_SHORT).show();
       }
     }).setNegativeButton("Cancelar",null).show();
 }
 private void diagnosticInfo(){
   new AlertDialog.Builder(this).setTitle("Diagnóstico sem Shizuku")
     .setItems(new String[]{"Android · permissão DUMP","iPhone · compatibilidade"},(d,i)->{
       if(i==0)androidDiagnosticInfo();
       else new AlertDialog.Builder(this).setTitle("iPhone · iOS")
         .setMessage("O iPhone não aceita comandos ADB. O iOS não oferece um código equivalente para conceder DUMP. Este APK funciona apenas no Android.")
         .setPositiveButton("Fechar",null).show();
     }).setNegativeButton("Fechar",null).show();
 }
 private void androidDiagnosticInfo(){
   AlertDialog.Builder info=new AlertDialog.Builder(this).setTitle("Android · diagnóstico local")
       .setNegativeButton("Fechar",null);
   if(!LocalDiagnosticAccess.supported()){
     info.setMessage("Disponível apenas no perfil principal da versão Android de teste.").show();
     return;
   }
   String command=LocalDiagnosticAccess.command(this,true);
   info.setMessage(LocalDiagnosticAccess.status(this)+"\n\nAndroid 13 ou mais recente, perfil principal. A leitura depende do sistema e do fabricante.\n\nDUMP permite consultar diagnósticos dos serviços do Android. O comando concede essa permissão ao Guardian neste celular, sem criar uma conexão permanente.\n\nDepois de uma leitura local válida, o Guardian pode consultar a acessibilidade com o Shizuku desligado enquanto a permissão e a opção estiverem ativas. Outras funções avançadas ainda podem exigir Shizuku.\n\nSe a permissão já foi concedida, pule o comando. Caso contrário, use um shell autorizado ou um computador com ADB.\n\nNo aShell You\n"+command+"\n\nNo computador\nadb shell "+command+"\n\nEm Proteção, marque Usar diagnóstico sem Shizuku e confira se a leitura foi válida.")
     .setPositiveButton("Copiar aShell",(d,w)->copyDiagnostic(command))
     .setNeutralButton("Copiar PC",(d,w)->copyDiagnostic("adb shell "+command)).show();
 }
 private void copyDiagnostic(String command){
   android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
   if(clipboard==null)return;
   clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Guardian · DUMP",command));
   Toast.makeText(this,"Comando copiado.",Toast.LENGTH_SHORT).show();
 }
 private void showAbout(){
   new AlertDialog.Builder(this).setTitle("Android Guardian")
    .setNeutralButton("Android e iPhone",(d,w)->diagnosticInfo())
    .setMessage("Versão "+versionName()+" • experimental\n\nSeu Android. Sua liberdade. Sua proteção.\n\nIdealizado por Rogério dos Santos.\n\nUm projeto inspirado por Deus e desenvolvido com a colaboração da inteligência artificial do ChatGPT, com o propósito de ajudar pessoas.\n\nDe Nova Almeida, Serra – Espírito Santo, para o mundo!\n\nTudo posso naquele que me fortalece. — Filipenses 4:13\n\nPara honra e glória de Deus!")
    .setPositiveButton("Fechar",null).show();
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
       .setNegativeButton("Fechar",null).setNeutralButton("Acessibilidade",(d,w)->showAccessibilityCatalog()).setPositiveButton("Configurações",(d,w)->shieldSettings()).show();
 }
 private void shieldSettings(){
   String[] names={"Acessibilidade","Acesso a notificações","Sobreposição de apps","Acesso de uso","Otimização de bateria"};
   String[] actions={Settings.ACTION_ACCESSIBILITY_SETTINGS,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
       Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Settings.ACTION_USAGE_ACCESS_SETTINGS,Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS};
   new AlertDialog.Builder(this).setTitle("Permissões especiais — configurações do Android")
       .setItems(names,(d,i)->{if(i==0){showAccessibilityCatalog();return;}try{startActivity(new Intent(actions[i]));}catch(RuntimeException e){Toast.makeText(this,"Tela indisponível neste aparelho.",Toast.LENGTH_LONG).show();}})
       .setNegativeButton("Cancelar",null).show();
 }
 private String versionName(){
   try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
   catch(PackageManager.NameNotFoundException e){return "indisponível";}
 }
 private void showBattery(){startActivity(new Intent(this,BatteryAppsActivity.class));}
 private void openAccessibility(){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
 private Button button(LinearLayout l,String text,Runnable run){
   return action(l,text,false,run);
 }
 private void add(LinearLayout l,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(6),dp(4),dp(6));l.addView(t);}
}
