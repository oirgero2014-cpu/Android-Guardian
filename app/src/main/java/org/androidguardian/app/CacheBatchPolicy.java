package org.androidguardian.app;

import java.util.Locale;

/** Cache selection is independent from destructive data reset or stopping apps. */
final class CacheBatchPolicy {
    private CacheBatchPolicy(){}
    static boolean eligible(String pkg,boolean system){
        if(system||pkg==null||pkg.length()>255||!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+"))return false;
        String name=pkg.toLowerCase(Locale.ROOT);
        return !name.startsWith("org.androidguardian.app")&&!name.contains("shizuku")
            &&!name.equals("com.google.android.projection.gearhead")&&!name.equals("com.google.android.gms");
    }
    static boolean supportsCacheOnly(String help){return help!=null&&help.contains("--cache-only");}
    static String[] command(String pkg){
        if(!eligible(pkg,false))throw new IllegalArgumentException("Pacote bloqueado");
        return new String[]{"/system/bin/pm","clear","--cache-only","--user","0",pkg};
    }
}
