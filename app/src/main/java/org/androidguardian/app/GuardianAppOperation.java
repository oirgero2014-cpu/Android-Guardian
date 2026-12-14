package org.androidguardian.app;

/** Each management route has its own selection and confirmation. Data reset never runs in a batch. */
enum GuardianAppOperation {
    CACHE("Limpar cache",GuardianGlyph.Kind.BRUSH,GuardianSafety.Operation.CACHE),
    STOP("Forçar parada",GuardianGlyph.Kind.STOP,GuardianSafety.Operation.STOP),
    DATA("Limpar dados",GuardianGlyph.Kind.DATA,GuardianSafety.Operation.CLEAR_DATA),
    UNINSTALL("Desinstalar",GuardianGlyph.Kind.TRASH,GuardianSafety.Operation.UNINSTALL);
    final String title;
    final GuardianGlyph.Kind icon;
    final GuardianSafety.Operation safety;
    GuardianAppOperation(String title,GuardianGlyph.Kind icon,GuardianSafety.Operation safety){this.title=title;this.icon=icon;this.safety=safety;}
    static GuardianAppOperation from(String s){
        if(s!=null)try{return valueOf(s);}catch(IllegalArgumentException ignored){}
        return null;
    }
    boolean allowsBatch(){return this==CACHE||this==STOP;}
    boolean canSelect(boolean eligible,boolean enabled){return eligible&&(this!=STOP||enabled);}
}
