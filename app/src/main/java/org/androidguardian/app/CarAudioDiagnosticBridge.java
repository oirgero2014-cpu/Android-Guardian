package org.androidguardian.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import rikka.shizuku.Shizuku;

/** A bounded, separate Shizuku read, initiated only by a user requesting a diagnosis. */
final class CarAudioDiagnosticBridge implements AutoCloseable {
    private final Activity activity;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(
        new ComponentName(BuildConfig.APPLICATION_ID,CarAudioDiagnosticsService.class.getName()))
        .daemon(false).processNameSuffix("guardian_audio_diagnostics").version(3);
    private boolean pending,closed,restart;
    private int[] sessionUids;
    private int generation;
    private java.util.function.Consumer<String> result;
    private final Runnable timeout=()->complete("");
    private final ServiceConnection connection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder binder){
            if(!pending||closed)return;
            final int request=generation;
            final boolean stop=restart;
            final int[] uids=sessionUids;
            ICarAudioDiagnostics remote=ICarAudioDiagnostics.Stub.asInterface(binder);
            worker.execute(()->{
                String text="";
                try{if(ShizukuUsage.state(activity)==ShizukuUsage.State.AUTHORIZED)text=uids!=null?remote.readMediaSessions(uids):stop?remote.stopAndroidAuto():remote.readAudioRouting();}
                catch(Exception ignored){}
                final String read=text==null?"":text;
                main.post(()->{if(request==generation)complete(read);});
            });
        }
        @Override public void onServiceDisconnected(ComponentName name){if(pending)complete("");}
    };
    CarAudioDiagnosticBridge(Activity activity){this.activity=activity;}
    boolean pending(){return pending;}
    void read(java.util.function.Consumer<String> callback){request(false,null,callback);}
    void restart(java.util.function.Consumer<String> callback){request(true,null,callback);}
    void readSessions(int[] uids,java.util.function.Consumer<String> callback){request(false,uids.clone(),callback);}
    private void request(boolean stop,int[] uids,java.util.function.Consumer<String> callback){
        if(closed||pending||ShizukuUsage.state(activity)!=ShizukuUsage.State.AUTHORIZED){callback.accept("");return;}
        pending=true;restart=stop;sessionUids=uids;generation++;result=callback;main.postDelayed(timeout,12_000L);
        try{Shizuku.bindUserService(args,connection);}catch(RuntimeException ignored){complete("");}
    }
    private void complete(String text){
        if(!pending)return;
        pending=false;sessionUids=null;generation++;main.removeCallbacks(timeout);
        try{Shizuku.unbindUserService(args,connection,true);}catch(RuntimeException ignored){}
        java.util.function.Consumer<String> callback=result;result=null;
        if(!closed&&callback!=null)callback.accept(text);
    }
    @Override public void close(){closed=true;complete("");worker.shutdownNow();}
}
