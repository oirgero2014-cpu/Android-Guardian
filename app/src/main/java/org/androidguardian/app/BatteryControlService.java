package org.androidguardian.app;

import android.os.Process;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;

/** Fixed shell operations only; no caller-provided shell command or command interpolation. */
public final class BatteryControlService extends IBatteryControl.Stub {
    static final int STOP=1, DISABLE=2, ENABLE=3, CACHE_ONLY=4;
    private static final int MAX=2_000_000;
    private static boolean valid(String pkg) {
        return pkg != null && pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+") &&
            pkg.length() <= 255 && !pkg.equals("org.androidguardian.app") && !pkg.equals(BuildConfig.APPLICATION_ID)
            && !pkg.equals("com.google.android.projection.gearhead")
            && !pkg.equals("moe.shizuku.privileged.api") && !pkg.toLowerCase(Locale.ROOT).contains("shizuku");
    }
    private static String run(String... args) {
        java.lang.Process p=null;
        try {
            p=new ProcessBuilder(args).redirectErrorStream(true).start();
            StringBuilder out = new StringBuilder();
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while((line=reader.readLine())!=null) {
                    if(out.length()+line.length()+1>MAX)return null;
                    out.append(line).append('\n');
                }
            }
            return p.waitFor()==0?out.toString():null;
        } catch(Exception e) { return null; }
        finally { if(p!=null)p.destroy(); }
    }
    @Override public String readBattery() {
        if(Process.myUid()!=2000)return "";
        java.lang.Process p=null;
        try {
            p=new ProcessBuilder("/system/bin/dumpsys","-t","8","batterystats").redirectErrorStream(true).start();
            StringBuilder section=new StringBuilder();
            boolean capture=false, ended=false;
            int lines=0;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while((line=reader.readLine())!=null) {
                    if(++lines>150000 || line.length()>32768)return "";
                    if(line.trim().startsWith("Estimated power use (mAh)"))capture=true;
                    if(capture && line.trim().isEmpty()) {capture=false;ended=true;}
                    if(capture && !ended) {
                        if(section.length()+line.length()+1>MAX)return "";
                        section.append(line).append('\n');
                    }
                }
            }
            if(p.waitFor()!=0 || section.length()==0)return "";
            return BatteryUsage.parse(section.toString(),0).encode();
        }catch(Exception e){return "";}
        finally{if(p!=null)p.destroy();}
    }
    @Override public synchronized String control(String pkg,int action) {
        if(Process.myUid()!=2000 || !valid(pkg) || action<STOP || action>CACHE_ONLY)return "Bloqueado";
        String apps=run("/system/bin/pm","list","packages","-3","--user","0");
        if(apps==null || !Arrays.asList(apps.split("\\r?\\n")).contains("package:"+pkg))return "Não é aplicativo de usuário do perfil principal";
        if((action==CACHE_ONLY||action==STOP) && !CacheBatchPolicy.eligible(pkg,false))return "Bloqueado";
        if(action!=ENABLE) {
            // Check the enabled privileged roles again at execution, including current launcher.
            for(String setting:new String[]{"enabled_accessibility_services","enabled_notification_listeners","default_input_method","always_on_vpn_app"}) {
                String value=run("/system/bin/settings","--user","0","get","secure",setting);
                if(value==null || value.contains(pkg+"/") || value.trim().equals(pkg))return "Serviço protegido ou consulta indisponível";
            }
            String home=run("/system/bin/cmd","package","resolve-activity","--brief","--user","0","-a","android.intent.action.MAIN","-c","android.intent.category.HOME");
            if(home==null || home.contains(pkg+"/"))return "Launcher protegido ou consulta indisponível";
        }
        if(action==CACHE_ONLY){
            // Fail closed. Do not ever execute an unqualified pm clear (it deletes app data).
            if(!CacheBatchPolicy.supportsCacheOnly(run("/system/bin/pm","help")))return "Limpeza exclusiva de cache não suportada";
            String answer=run(CacheBatchPolicy.command(pkg));
            return answer!=null && "Success".equals(answer.trim())?"Cache limpo (Android confirmou)":"Cache não confirmado";
        }
        String result=action==STOP?run("/system/bin/am","force-stop","--user","0",pkg):
            run("/system/bin/pm",action==DISABLE?"disable-user":"enable","--user","0",pkg);
        if(result==null)return "Falhou ou não autorizado";
        if(action==STOP)return "Comando de parada aceito";
        String disabled=run("/system/bin/pm","list","packages","-d","--user","0");
        if(disabled==null)return "Verificação indisponível; confira as configurações";
        boolean isDisabled=Arrays.asList(disabled.split("\\r?\\n")).contains("package:"+pkg);
        return isDisabled==(action==DISABLE)?(isDisabled?"Desabilitado":"Habilitado"):"Estado não confirmado";
    }
    @Override public void destroy(){Process.killProcess(Process.myPid());}
}
