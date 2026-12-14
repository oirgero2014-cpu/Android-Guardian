package org.androidguardian.app;

/** Filters never change the denominator of a historical CPU estimate. */
final class BatteryViewPolicy {
    enum Filter {
        ALL("Todos os instalados"), HIGH("Maior parcela de CPU (8% ou mais)"),
        ENABLED("Habilitados"), DISABLED("Desabilitados"),
        PROTECTED("Protegidos"), UNKNOWN("Sem estimativa");
        final String label;
        Filter(String label){this.label=label;}
    }
    static String[] labels(){
        Filter[] modes=Filter.values();
        String[] out=new String[modes.length];
        for(int i=0;i<modes.length;i++)out[i]=modes[i].label;
        return out;
    }
    static boolean known(Double share){
        return share!=null&&Double.isFinite(share)&&share>=0&&share<=100.000001;
    }
    static boolean matches(Filter filter,boolean enabled,boolean protectedApp,Double share){
        switch(filter){
            case HIGH:return known(share)&&share>=8;
            case ENABLED:return enabled;
            case DISABLED:return !enabled;
            case PROTECTED:return protectedApp;
            case UNKNOWN:return !known(share);
            default:return true;
        }
    }
    static String shareLabel(Double value){
        if(!known(value))return "Sem estimativa";
        return value>=20?"Parcela alta de CPU":value>=8?"Parcela moderada de CPU":"Parcela baixa de CPU";
    }
    private BatteryViewPolicy(){}
}
