package org.androidguardian.app;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Debug-only, explicitly opted-in ADB-granted DUMP diagnostic. Uses no shell identity.
 * No settings writes, no raw log persistence, no arbitrary command execution.
 */
final class LocalDiagnosticAccess {
    static final String PERMISSION="android.permission.DUMP";
    private static final String PREF="guardian_local_diagnostic";
    private LocalDiagnosticAccess(){}
    static boolean supported(){
        return BuildConfig.DEBUG&&android.os.Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0));
    }
    static boolean granted(Context c){return supported()&&c.checkSelfPermission(PERMISSION)==PackageManager.PERMISSION_GRANTED;}
    static boolean optedIn(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE).getBoolean("enabled",false);}
    static boolean setEnabled(Context c,boolean enabled){
        if(enabled&&!granted(c))return false;
        return c.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().putBoolean("enabled",enabled).commit();
    }
    static boolean usable(Context c){return granted(c)&&optedIn(c);}
    static String command(Context c,boolean grant){
        return LocalDiagnosticCommand.shell(c.getPackageName(),grant);
    }
    // The last completed attempt is distinct from the permission state.
    static int lastReading(Context c){
        android.content.SharedPreferences p=c.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        if(p.getLong("last_attempt",0)<=0)return 0;
        return p.getBoolean("last_valid",false)?1:-1;
    }
    static String status(Context c){
        if(!supported())return "Diagnóstico local não disponível nesta edição ou perfil.";
        if(!granted(c))return "DUMP não concedida · vigilância básica disponível.";
        if(!optedIn(c))return "DUMP concedida · habilite o uso local.";
        android.content.SharedPreferences p=c.getSharedPreferences(PREF,Context.MODE_PRIVATE);
        long time=p.getLong("last_attempt",0);
        if(time<=0)return "Autorizado · diagnóstico local ainda não testado.";
        String when=java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(time));
        return (p.getBoolean("last_valid",false)?"Última leitura local válida: ":"Última leitura local indisponível: ")+when+".";
    }
    static WatchSnapshot read(Context c){
        WatchSnapshot snapshot=readEngine(c);
        if(usable(c))c.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit()
            .putLong("last_attempt",System.currentTimeMillis()).putBoolean("last_valid",snapshot.isComplete()).apply();
        return snapshot;
    }
    private static WatchSnapshot readEngine(Context c){
        if(!usable(c))return WatchSnapshot.parse("");
        java.lang.Process process=null;
        ScheduledExecutorService timeout=Executors.newSingleThreadScheduledExecutor();
        try{
            process=new ProcessBuilder("/system/bin/dumpsys","-t","5","accessibility").redirectErrorStream(true).start();
            final java.lang.Process running=process;
            timeout.schedule(()->{try{running.destroyForcibly();}catch(RuntimeException ignored){}},8,TimeUnit.SECONDS);
            AccessibilityDumpSelector selector=new AccessibilityDumpSelector();
            int lines=0;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(process.getInputStream()))){
                String line;
                while((line=reader.readLine())!=null){
                    if(++lines>20000||line.length()>32768||!usable(c))return WatchSnapshot.parse("");
                    selector.accept(line);
                }
            }
            if(!process.waitFor(2,TimeUnit.SECONDS)||process.exitValue()!=0||!usable(c))return WatchSnapshot.parse("");
            return WatchSnapshot.parse(selector.result());
        }catch(Exception e){return WatchSnapshot.parse("");}
        finally{try{if(process!=null)process.destroyForcibly();}catch(RuntimeException ignored){}finally{timeout.shutdownNow();}}
    }
}
