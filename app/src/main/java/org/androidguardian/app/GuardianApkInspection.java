package org.androidguardian.app;

import java.util.*;
import java.security.MessageDigest;

/** Local metadata and fingerprints, not a malware verdict. */
final class GuardianApkInspection {
    static final long MAX_BYTES=128L*1024*1024;
    private static final Map<String,String> INDICATORS=new LinkedHashMap<>();
    static{
        INDICATORS.put("android.permission.RECORD_AUDIO","Microfone");
        INDICATORS.put("android.permission.CAMERA","Câmera");
        INDICATORS.put("android.permission.READ_CONTACTS","Contatos");
        INDICATORS.put("android.permission.ACCESS_FINE_LOCATION","Localização precisa");
        INDICATORS.put("android.permission.READ_SMS","Leitura de SMS");
        INDICATORS.put("android.permission.SEND_SMS","Envio de SMS");
        INDICATORS.put("android.permission.SYSTEM_ALERT_WINDOW","Sobreposição de tela");
        INDICATORS.put("android.permission.REQUEST_INSTALL_PACKAGES","Solicitar instalação de outros apps");
        INDICATORS.put("android.permission.MANAGE_EXTERNAL_STORAGE","Acesso amplo ao armazenamento");
        INDICATORS.put("android.permission.QUERY_ALL_PACKAGES","Visibilidade ampla de aplicativos");
    }
    static String permissionLabel(String key){return INDICATORS.get(key);}
    static List<String> indicators(String[] permissions){
        ArrayList<String> results=new ArrayList<>();if(permissions==null)return results;
        Set<String> requested=new HashSet<>(Arrays.asList(permissions));
        for(Map.Entry<String,String> e:INDICATORS.entrySet())if(requested.contains(e.getKey()))results.add(e.getValue()+" · "+e.getKey());
        return results;
    }
    static String hex(byte[] bytes){StringBuilder b=new StringBuilder();for(byte v:bytes)b.append(Character.forDigit((v&255)>>>4,16)).append(Character.forDigit(v&15,16));return b.toString();}
    static boolean validHash(String value){return value!=null&&value.trim().matches("[0-9a-fA-F]{64}");}
    static boolean matches(String actual,String expected){return validHash(actual)&&validHash(expected)&&actual.trim().equalsIgnoreCase(expected.trim());}
    private GuardianApkInspection(){}
}
