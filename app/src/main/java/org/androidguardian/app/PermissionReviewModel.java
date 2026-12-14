package org.androidguardian.app;

import java.util.*;

final class PermissionReviewModel {
    final List<String> lines=new ArrayList<>();
    int granted, denied, unknown, declaredOnly;
    PermissionReviewModel(String[] names,int[] flags,int grantMask){
        if(names==null)return;
        Set<String> seen=new HashSet<>();
        for(int i=0;i<names.length;i++){
            String key=names[i],label=GuardianApkInspection.permissionLabel(key);
            if(label==null||!seen.add(key))continue;
            String state;
            if(!GuardianApkInspection.runtimeIndicator(key)){declaredOnly++;state="Declarada · verificar no Android";}
            else if(flags==null||flags.length!=names.length||grantMask==0){unknown++;state="Estado indisponível";}
            else if((flags[i]&grantMask)!=0){granted++;state="Concedida";}
            else{denied++;state="Não concedida";}
            lines.add(label+" — "+state+"\n"+key);
        }
    }
    enum Filter {
        ALL("Todos"), GRANTED("Com concessões"), DECLARED("Declarações a verificar"),
        UNKNOWN("Estado indisponível"), USER("Instalados pelo usuário"), SYSTEM("Sistema");
        final String label;
        Filter(String label){this.label=label;}
    }
    static boolean matches(Filter filter,boolean system,int granted,int declared,int unknown){
        switch(filter){
            case GRANTED:return granted>0;
            case DECLARED:return declared>0;
            case UNKNOWN:return unknown>0;
            case USER:return !system;
            case SYSTEM:return system;
            default:return true;
        }
    }
}
