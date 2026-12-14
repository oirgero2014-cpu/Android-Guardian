package org.androidguardian.app;

import android.os.Process;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Shizuku UserService: audio diagnosis and explicitly requested Android Auto stop, no microphone or routing command. */
public final class CarAudioDiagnosticsService extends ICarAudioDiagnostics.Stub {
    @Override public String readAudioRouting(){
        if(Process.myUid()!=2000)return "";
        java.lang.Process p=null;
        try{
            p=new ProcessBuilder("/system/bin/dumpsys","-t","5","audio").redirectErrorStream(true).start();
            CarAudioDumpSelector selector=new CarAudioDumpSelector();
            int n=0;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                String line;
                while((line=reader.readLine())!=null){
                    if(++n>25000 || line.length()>32768)return "";
                    selector.accept(line);
                }
            }
            if(p.waitFor()!=0)return "";
            return selector.result();
        }catch(Exception ignored){return "";}
        finally{if(p!=null)p.destroy();}
    }
    @Override public String readMediaSessions(int[] uids){
        if(Process.myUid()!=2000||uids==null||uids.length==0||uids.length>3)return "";
        java.lang.Process p=null;
        try{
            p=new ProcessBuilder("/system/bin/dumpsys","-t","5","audio").redirectErrorStream(true).start();
            AutoCarMediaSessionSelector selector=new AutoCarMediaSessionSelector(uids);
            int n=0;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                String line;
                while((line=reader.readLine())!=null){
                    if(++n>25000||line.length()>32768)return "";
                    selector.accept(line);
                }
            }
            return p.waitFor()==0?selector.result():"";
        }catch(Exception ignored){return "";}
        finally{if(p!=null)p.destroy();}
    }
    @Override public String stopAndroidAuto(){
        if(Process.myUid()!=2000)return "";
        java.lang.Process p=null;
        try{
            p=new ProcessBuilder("/system/bin/am","force-stop","--user","0","com.google.android.projection.gearhead").redirectErrorStream(true).start();
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                int lines=0;while(reader.readLine()!=null)if(++lines>100)return "";
            }
            return p.waitFor()==0?"STOPPED":"";
        }catch(Exception ignored){return "";}
        finally{if(p!=null)p.destroy();}
    }
    @Override public void destroy(){Process.killProcess(Process.myPid());}
}
