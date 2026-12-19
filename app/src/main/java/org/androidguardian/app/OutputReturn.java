package org.androidguardian.app;

/** One attempt per disappearance. Do not compete with a manual route change. */
final class OutputReturn {
    private boolean waiting;
    void clear(){waiting=false;}
    boolean request(boolean enabled,boolean selected,boolean present,boolean transferable,boolean speakerOnly){
        if(!enabled||selected){clear();return false;}
        if(!present){waiting=true;return false;}
        if(!speakerOnly){clear();return false;}
        if(!waiting||!transferable)return false;
        clear();
        return true;
    }
}
