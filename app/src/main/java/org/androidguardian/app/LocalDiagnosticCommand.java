package org.androidguardian.app;

final class LocalDiagnosticCommand {
    private LocalDiagnosticCommand(){}
    static String shell(String packageName,boolean grant){
        if(packageName==null||!packageName.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+"))
            throw new IllegalArgumentException("Invalid Android package");
        return "pm "+(grant?"grant":"revoke")+" --user 0 "+packageName+" "+LocalDiagnosticAccess.PERMISSION;
    }
}
