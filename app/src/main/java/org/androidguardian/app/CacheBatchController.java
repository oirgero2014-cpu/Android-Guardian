package org.androidguardian.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

/** Executes only a reviewed cache-only batch with a separate, non-daemon Shizuku binding. */
final class CacheBatchController implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
        new ComponentName(BuildConfig.APPLICATION_ID,BatteryControlService.class.getName()))
        .daemon(false).processNameSuffix("guardian_cache_only").version(2);
    private Future<?> task;
    private ServiceConnection connection;
    private Runnable timeout;
    private boolean active,closed;
    private int generation;
    CacheBatchController(Activity activity){this.activity=activity;}
    boolean active(){return active;}
    void start(List<String> packages,Consumer<String> progress,Consumer<String> completed){
        if(active||closed||packages.isEmpty()||ShizukuUsage.state(activity)!=ShizukuUsage.State.AUTHORIZED)return;
        active=true;int token=++generation;
        connection=new ServiceConnection(){
            private boolean started;
            @Override public void onServiceConnected(ComponentName name,IBinder binder){
                if(closed||token!=generation||started)return;started=true;
                IBatteryControl remote=IBatteryControl.Stub.asInterface(binder);
                task=worker.submit(()->{
                    StringBuilder result=new StringBuilder();int finished=0,success=0;
                    for(String pkg:packages){
                        if(Thread.currentThread().isInterrupted()||ShizukuUsage.state(activity)!=ShizukuUsage.State.AUTHORIZED)break;
                        String answer;
                        try{answer=remote.control(pkg,BatteryControlService.CACHE_ONLY);}catch(Exception e){answer="Falha ou conexão perdida";}
                        finished++;if("Cache limpo (Android confirmou)".equals(answer))success++;
                        result.append(pkg).append(": ").append(answer).append('\n');
                        final int done=finished,ok=success;
                        main.post(()->{if(!closed&&token==generation)progress.accept(done+"/"+packages.size()+" revisados · "+ok+" confirmados");});
                        if(answer==null||answer.contains("não suportada")||answer.contains("conexão perdida"))break;
                    }
                    final String report=success+" limpeza(s) confirmada(s) pelo Android; "+(finished-success)+" não confirmada(s); "+(packages.size()-finished)+" não processado(s).\n\n"+result;
                    main.post(()->{if(!closed&&token==generation){cancel();completed.accept(report);}});
                });
            }
            @Override public void onServiceDisconnected(ComponentName n){
                if(!closed&&token==generation){cancel();completed.accept("Conexão interrompida. Resultado parcial ou desconhecido; confira os aplicativos.");}
            }
        };
        timeout=()->{if(!closed&&token==generation){cancel();completed.accept("Tempo limite atingido. Resultado parcial ou desconhecido; confira os aplicativos.");}};
        main.postDelayed(timeout,180_000);
        try{Shizuku.bindUserService(args,connection);}catch(RuntimeException e){cancel();completed.accept("Não foi possível conectar ao Shizuku.");}
    }
    void cancel(){
        generation++;active=false;
        if(timeout!=null)main.removeCallbacks(timeout);timeout=null;
        if(task!=null)task.cancel(true);task=null;
        if(connection!=null)try{Shizuku.unbindUserService(args,connection,true);}catch(RuntimeException ignored){}
        connection=null;
    }
    @Override public void close(){closed=true;cancel();worker.shutdownNow();}
}
