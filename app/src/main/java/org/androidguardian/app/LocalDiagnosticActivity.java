package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import rikka.shizuku.Shizuku;

/** Separate consent for a persistent, narrow permission via a currently authorized server. */
public final class LocalDiagnosticActivity extends Activity {
    private static final int REQUEST=198;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
        new ComponentName(BuildConfig.APPLICATION_ID,LocalDiagnosticGrantService.class.getName()))
        .tag("guardian_local_dump_grant").daemon(false).processNameSuffix("guardian_local_dump_grant").version(1);
    private GuardianToolScreen ui;
    private TextView shizuku,permission,result,localResult;
    private Button connect,grant,pause,revoke,copyGrant,copyRevoke,test;
    private boolean busy,destroyed,requesting;
    private ServiceConnection connection;
    private final Runnable refreshTask=new Runnable(){
        public void run(){if(destroyed)return;refresh();handler.postDelayed(this,1500);}
    };
    private final Shizuku.OnRequestPermissionResultListener permissionListener=(code,status)->{
        if(code!=REQUEST)return;
        handler.post(()->{if(destroyed)return;requesting=false;refresh();
            result.setText(status==PackageManager.PERMISSION_GRANTED?"Shizuku autorizado. Agora escolha Conceder DUMP.":"Autorização do Shizuku não concedida.");});
    };
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(!LocalDiagnosticAccess.supported()){finish();return;}
        ui=new GuardianToolScreen(this,"Modo independente","O Guardian mantém funções básicas e tenta usar o diagnóstico local autorizado quando o Shizuku estiver indisponível.");
        LinearLayout card=ui.card(ui.body);
        shizuku=ui.text("",16,true);card.addView(shizuku);
        connect=ui.button(card,"Conectar / autorizar Shizuku",false,this::connect);
        LinearLayout permissionCard=ui.card(ui.body);
        permission=ui.text("",17,true);permissionCard.addView(permission);
        permissionCard.addView(ui.text("DUMP permite ler diagnósticos dos serviços Android. O Guardian limita o uso à acessibilidade, mantém os dados localmente e não recebe a identidade shell. A autorização vale para este aplicativo e perfil enquanto o Android a mantiver.",14,false));
        grant=ui.button(permissionCard,"Conceder DUMP pelo Shizuku",true,()->confirm(true));
        pause=ui.button(permissionCard,"Habilitar uso local",false,()->{
            boolean next=!LocalDiagnosticAccess.optedIn(this);
            if(!LocalDiagnosticAccess.setEnabled(this,next)){result.setText("Permissão DUMP ainda indisponível.");refresh();return;}
            GuardianMonitorService.onShizukuUsageChanged();
            if(next){testLocal();return;}
            result.setText("Uso local pausado. A autorização Android permanece concedida.");refresh();
        });
        revoke=ui.button(permissionCard,"Revogar DUMP pelo Shizuku",false,()->confirm(false));
        result=ui.text("Nenhuma concessão será feita sem sua confirmação.",14,false);
        result.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);permissionCard.addView(result);
        LinearLayout manual=ui.card(ui.body);
        manual.addView(ui.text("Android · Comando ADB",17,true));
        manual.addView(ui.text("No perfil principal do Android, execute o comando uma vez no aShell You com Shizuku. No computador, acrescente “adb shell” antes do comando. Se a permissão DUMP já foi concedida, pule esta etapa.",14,false));
        TextView command=ui.text(LocalDiagnosticAccess.command(this,true),14,true);
        command.setTypeface(android.graphics.Typeface.MONOSPACE);
        command.setTextIsSelectable(true);
        manual.addView(command);
        copyGrant=ui.button(manual,"Android · Copiar comando ADB",false,()->copy(true));
        manual.addView(ui.text("O comando concede a permissão ao Guardian neste celular. Ele não mantém uma conexão aberta. Toque em Habilitar uso local e testar. Se a leitura for válida, o diagnóstico de acessibilidade poderá funcionar com o Shizuku desligado enquanto a permissão e o uso local continuarem ativos.",14,false));
        copyRevoke=ui.button(manual,"Android · Copiar comando de revogação",false,()->copy(false));
        manual.addView(ui.text("Revogar a permissão pode fechar o Guardian.",13,false));
        LinearLayout ios=ui.card(ui.body);
        ios.addView(ui.text("iPhone (iOS)",17,true));
        ios.addView(ui.text("O iPhone não aceita comandos ADB. Não há um código equivalente no iOS para conceder a permissão DUMP.",14,false));
        LinearLayout readiness=ui.card(ui.body);
        readiness.addView(ui.text("Teste antes de sair",19,true));
        localResult=ui.text("",14,false);readiness.addView(localResult);
        readiness.addView(ui.text("Este teste consulta somente o mecanismo local, mesmo se o Shizuku estiver conectado. Uma leitura válida não garante vigilância contínua em repouso.",13,false));
        test=ui.button(readiness,"Testar diagnóstico local agora",true,this::testLocal);
        LinearLayout features=ui.card(ui.body);
        features.addView(ui.text("Recursos sem Shizuku",18,true));
        features.addView(ui.text("Disponíveis em modo básico, conforme autorizações do Android: monitoramento da lista de acessibilidade, notificações e administradores selecionados, inventário de apps, limpeza de arquivos selecionados, análise de APK e controles de mídia/volume.",14,false));
        features.addView(ui.text("Dependem de Shizuku: operações privilegiadas de apps, leitura avançada de bateria e outros diagnósticos que não têm substituto local. O Guardian não simula resultados.",13,false));
        Shizuku.addRequestPermissionResultListener(permissionListener);
        refresh();
    }
    @Override protected void onResume(){super.onResume();if(ui!=null){handler.removeCallbacks(refreshTask);refreshTask.run();}}
    @Override protected void onPause(){handler.removeCallbacks(refreshTask);super.onPause();}
    private void refresh(){
        if(ui==null||destroyed)return;
        ShizukuUsage.State state=ShizukuUsage.state(this);
        boolean ready=state==ShizukuUsage.State.AUTHORIZED,has=LocalDiagnosticAccess.granted(this),enabled=LocalDiagnosticAccess.optedIn(this);
        shizuku.setText("Shizuku · "+state.label);
        permission.setText(has?(enabled?"DUMP concedida · uso local habilitado":"DUMP concedida · uso local pausado"):"DUMP não concedida");
        permission.setTextColor(has?ui.green:ui.foreground);
        connect.setEnabled(!busy&&!requesting&&!ready&&state!=ShizukuUsage.State.UNSUPPORTED);
        grant.setEnabled(!busy&&ready&&!has);
        pause.setEnabled(!busy&&has);
        pause.setText(enabled?"Pausar uso local":"Habilitar uso local e testar");
        revoke.setEnabled(!busy&&ready&&has);
        copyGrant.setEnabled(!busy);copyRevoke.setEnabled(!busy);
        if(test!=null)test.setEnabled(!busy&&has&&enabled);
        if(localResult!=null)localResult.setText(LocalDiagnosticAccess.status(this));
    }
    private void testLocal(){
        if(busy||!LocalDiagnosticAccess.usable(this))return;
        busy=true;result.setText("Testando leitura local…");refresh();
        worker.execute(()->{
            WatchSnapshot snapshot=LocalDiagnosticAccess.read(this);
            handler.post(()->{
                if(destroyed)return;
                busy=false;
                if(LocalDiagnosticAccess.usable(this)&&snapshot.isComplete()){
                    result.setText("Leitura local válida: "+snapshot.enabledComponents().size()+" serviços habilitados na consulta. O Shizuku não foi utilizado.");
                    DiagnosticHistory.record(this,"Teste local",snapshot);
                }else result.setText("Leitura local indisponível. O Android não forneceu todos os dados. A vigilância básica continua disponível.");
                refresh();
            });
        });
    }
    private void connect(){
        if(busy||requesting)return;
        ShizukuUsage.State state=ShizukuUsage.state(this);
        if(state==ShizukuUsage.State.PAUSED){
            if(!ShizukuUsage.setEnabled(this,true)){result.setText("Não foi possível retomar o Shizuku.");return;}
            GuardianMonitorService.onShizukuUsageChanged();state=ShizukuUsage.state(this);
        }
        if(state==ShizukuUsage.State.AUTHORIZED){refresh();return;}
        if(state==ShizukuUsage.State.NEEDS_PERMISSION){
            try{
                requesting=true;Shizuku.requestPermission(REQUEST);
                handler.postDelayed(()->{if(requesting){requesting=false;refresh();}},60000);
            }catch(RuntimeException e){requesting=false;result.setText("Revise a autorização do Guardian no Shizuku.");}
            refresh();return;
        }
        try{
            Intent launch=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if(launch==null)throw new IllegalStateException();
            startActivity(launch);
        }catch(RuntimeException e){result.setText("Abra o gerenciador Shizuku-Next, inicie o servidor por ADB e volte aqui.");}
    }
    private void confirm(boolean allow){
        if(busy||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
        new AlertDialog.Builder(this).setTitle(allow?"Conceder DUMP e habilitar uso local?":"Revogar permissão DUMP?")
            .setMessage(allow?
                "O Shizuku executará somente a concessão DUMP para esta versão do Guardian. A leitura local pode continuar após a desconexão, se o Android permitir. A permissão é ampla para diagnósticos; o Guardian usa somente a leitura filtrada de acessibilidade. Não substitui todas as funções Shizuku.":
                "O uso local será pausado e o Android tentará revogar DUMP. O processo do Guardian pode ser encerrado; verifique o status ao voltar.")
            .setNegativeButton("Cancelar",null).setPositiveButton(allow?"Conceder":"Revogar",(d,w)->runOperation(allow)).show();
    }
    private void runOperation(boolean allow){
        if(busy||destroyed||ShizukuUsage.state(this)!=ShizukuUsage.State.AUTHORIZED)return;
        if(!allow){
            if(!LocalDiagnosticAccess.setEnabled(this,false)){result.setText("Não foi possível pausar o uso local.");return;}
            GuardianMonitorService.onShizukuUsageChanged();
        }
        busy=true;result.setText(allow?"Concedendo DUMP pelo Shizuku…":"Revogando DUMP pelo Shizuku…");refresh();
        ServiceConnection request=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName n,IBinder binder){
                if(connection!=this||destroyed)return;
                ILocalDiagnosticGrant remote=ILocalDiagnosticGrant.Stub.asInterface(binder);
                final ServiceConnection current=this;
                worker.execute(()->{
                    boolean accepted=false;
                    try{
                        if(ShizukuUsage.state(LocalDiagnosticActivity.this)==ShizukuUsage.State.AUTHORIZED)
                            accepted=remote.configureDumpPermission(allow);
                    }catch(Exception ignored){}
                    boolean answer=accepted;
                    handler.post(()->finishOperation(current,allow,answer));
                });
            }
            @Override public void onServiceDisconnected(ComponentName n){finishOperation(this,allow,false);}
        };
        connection=request;
        try{
            Shizuku.bindUserService(args,request);
            handler.postDelayed(()->finishOperation(request,allow,false),15000);
        }catch(RuntimeException e){finishOperation(request,allow,false);}
    }
    private void finishOperation(ServiceConnection request,boolean allow,boolean accepted){
        if(destroyed||connection!=request)return;
        disconnect();busy=false;
        boolean has=LocalDiagnosticAccess.granted(this);
        if(allow&&has&&accepted&&LocalDiagnosticAccess.setEnabled(this,true)){
            GuardianMonitorService.onShizukuUsageChanged();
            testLocal();return;
        }else if(allow&&has){
            result.setText("DUMP já aparece concedida. Confirme Habilitar uso local para utilizá-la.");
        }else if(!allow&&!has){
            result.setText("DUMP não concedida; uso local desabilitado.");
        }else{
            result.setText("O Android não confirmou a alteração. Revise a conexão ou utilize o comando manual.");
        }
        refresh();
    }
    private void copy(boolean allow){
        ClipboardManager clipboard=getSystemService(ClipboardManager.class);
        if(clipboard!=null){clipboard.setPrimaryClip(ClipData.newPlainText("Guardian diagnóstico",LocalDiagnosticAccess.command(this,allow)));
            Toast.makeText(this,"Comando copiado.",Toast.LENGTH_SHORT).show();}
    }
    private void disconnect(){
        ServiceConnection old=connection;connection=null;
        if(old!=null)try{Shizuku.unbindUserService(args,old,true);}catch(RuntimeException ignored){}
    }
    @Override protected void onDestroy(){
        destroyed=true;handler.removeCallbacksAndMessages(null);
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        disconnect();worker.shutdownNow();super.onDestroy();
    }
}
