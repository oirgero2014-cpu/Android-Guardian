package org.androidguardian.app;

import java.util.Locale;

/** Restrict suggestions to narrowly defined candidates. Never equates extension with safe deletion. */
final class GuardianCleanupPolicy {
    static final int MAX_CHILDREN=500;
    static boolean candidate(String name,boolean directory,long size,long modified,boolean deletable){
        if(directory||!deletable||size<=0||modified<=0||name==null)return false;
        String lower=name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".tmp")||lower.endsWith(".temp")||lower.endsWith(".apk");
    }
    static boolean same(String name,long size,long modified,String currentName,long currentSize,long currentModified){
        return name!=null&&name.equals(currentName)&&size>0&&size==currentSize&&modified>0&&modified==currentModified;
    }
    private GuardianCleanupPolicy(){}
}
