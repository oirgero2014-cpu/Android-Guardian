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
        INDICATORS.put("android.permission.ACCESS_COARSE_LOCATION","Localização aproximada");
        INDICATORS.put("android.permission.ACCESS_BACKGROUND_LOCATION","Localização em segundo plano");
        INDICATORS.put("android.permission.WRITE_CONTACTS","Alterar contatos");
        INDICATORS.put("android.permission.RECEIVE_SMS","Receber SMS");
        INDICATORS.put("android.permission.READ_CALL_LOG","Ler histórico de chamadas");
        INDICATORS.put("android.permission.WRITE_CALL_LOG","Alterar histórico de chamadas");
        INDICATORS.put("android.permission.CALL_PHONE","Realizar chamada");
        INDICATORS.put("android.permission.READ_PHONE_STATE","Estado do telefone");
        INDICATORS.put("android.permission.READ_MEDIA_IMAGES","Imagens");
        INDICATORS.put("android.permission.READ_MEDIA_VIDEO","Vídeos");
        INDICATORS.put("android.permission.READ_MEDIA_AUDIO","Áudio");
        INDICATORS.put("android.permission.READ_MEDIA_VISUAL_USER_SELECTED","Fotos e vídeos selecionados");
        INDICATORS.put("android.permission.READ_EXTERNAL_STORAGE","Leitura de armazenamento (compatibilidade)");
        INDICATORS.put("android.permission.WRITE_EXTERNAL_STORAGE","Escrita de armazenamento (compatibilidade)");
        INDICATORS.put("android.permission.BLUETOOTH_CONNECT","Conectar Bluetooth");
        INDICATORS.put("android.permission.BLUETOOTH_SCAN","Buscar Bluetooth");
        INDICATORS.put("android.permission.NEARBY_WIFI_DEVICES","Dispositivos Wi-Fi próximos");
        INDICATORS.put("android.permission.POST_NOTIFICATIONS","Notificações");
        INDICATORS.put("android.permission.BODY_SENSORS","Sensores corporais");
        INDICATORS.put("android.permission.ACTIVITY_RECOGNITION","Reconhecimento de atividade");
        INDICATORS.put("android.permission.PACKAGE_USAGE_STATS","Acesso a dados de uso");
        INDICATORS.put("android.permission.WRITE_SETTINGS","Modificar configurações do sistema");
        INDICATORS.put("android.permission.SCHEDULE_EXACT_ALARM","Agendar alarmes exatos");
    }
    private static final Set<String> RUNTIME=new HashSet<>(Arrays.asList(
        "android.permission.CAMERA","android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_CONTACTS","android.permission.WRITE_CONTACTS",
        "android.permission.READ_SMS","android.permission.SEND_SMS","android.permission.RECEIVE_SMS",
        "android.permission.READ_CALL_LOG","android.permission.WRITE_CALL_LOG","android.permission.CALL_PHONE",
        "android.permission.READ_PHONE_STATE","android.permission.READ_MEDIA_IMAGES","android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO","android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
        "android.permission.READ_EXTERNAL_STORAGE","android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.BLUETOOTH_CONNECT","android.permission.BLUETOOTH_SCAN","android.permission.NEARBY_WIFI_DEVICES",
        "android.permission.POST_NOTIFICATIONS","android.permission.BODY_SENSORS","android.permission.ACTIVITY_RECOGNITION"));
    static boolean runtimeIndicator(String key){return RUNTIME.contains(key);}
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
    enum SignerMatch { SAME, DIFFERENT, UNKNOWN }
    static SignerMatch compareCurrentSigners(Collection<String> archive,Collection<String> installed){
        if(archive==null||installed==null||archive.isEmpty()||installed.isEmpty())return SignerMatch.UNKNOWN;
        Set<String> first=new HashSet<>(),second=new HashSet<>();
        for(String s:archive){if(!validHash(s))return SignerMatch.UNKNOWN;first.add(s.trim().toLowerCase(Locale.ROOT));}
        for(String s:installed){if(!validHash(s))return SignerMatch.UNKNOWN;second.add(s.trim().toLowerCase(Locale.ROOT));}
        return first.equals(second)?SignerMatch.SAME:SignerMatch.DIFFERENT;
    }
    private GuardianApkInspection(){}
}
