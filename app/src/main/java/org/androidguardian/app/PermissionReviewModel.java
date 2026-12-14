package org.androidguardian.app;

import java.util.*;

final class PermissionReviewModel {
    final List<String> lines=new ArrayList<>();
    int granted;
    private static final Set<String> RUNTIME=new HashSet<>(Arrays.asList(
        "android.permission.CAMERA","android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION","android.permission.READ_CONTACTS",
        "android.permission.READ_SMS","android.permission.SEND_SMS"));
    PermissionReviewModel(String[] names,int[] flags,int grantMask){
        if(names==null)return;
        Set<String> seen=new HashSet<>();
        for(int i=0;i<names.length;i++){
            String key=names[i],label=GuardianApkInspection.permissionLabel(key);
            if(label==null||!seen.add(key))continue;
            String state;
            if(!RUNTIME.contains(key))state="Declarada · verificar no Android";
            else if(flags==null||flags.length!=names.length)state="Estado indisponível";
            else if((flags[i]&grantMask)!=0){granted++;state="Concedida";}
            else state="Não concedida";
            lines.add(label+" — "+state+"\n"+key);
        }
    }
}
