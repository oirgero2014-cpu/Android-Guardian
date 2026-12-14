package org.androidguardian.app;

import android.content.Context;
import android.os.Binder;
import android.os.Process;
import android.os.UserHandle;
import java.util.concurrent.TimeUnit;

/** One-shot, debug-only Shizuku operation restricted to this APK and DUMP. */
public final class LocalDiagnosticGrantService extends ILocalDiagnosticGrant.Stub {
    private final Context context;
    // Shizuku v13+ supplies the package context; old/no-context services fail closed.
    public LocalDiagnosticGrantService(){context=null;}
    public LocalDiagnosticGrantService(Context context){this.context=context;}
    @Override public synchronized boolean configureDumpPermission(boolean grant){
        if(!BuildConfig.DEBUG||context==null||Process.myUid()!=2000)return false;
        int caller=Binder.getCallingUid();
        java.lang.Process p=null;
        try{
            if(!UserHandle.getUserHandleForUid(caller).equals(UserHandle.getUserHandleForUid(0))
                ||caller!=context.getPackageManager().getPackageUid(BuildConfig.APPLICATION_ID,0))return false;
            // Never accept a caller-provided package, permission, user ID or command.
            p=new ProcessBuilder("/system/bin/pm",grant?"grant":"revoke","--user","0",BuildConfig.APPLICATION_ID,"android.permission.DUMP")
                .redirectErrorStream(true).start();
            return p.waitFor(8,TimeUnit.SECONDS)&&p.exitValue()==0;
        }catch(Exception e){return false;}
        finally{if(p!=null)try{p.destroyForcibly();}catch(RuntimeException ignored){}}
    }
    @Override public void destroy(){Process.killProcess(Process.myPid());}
}
