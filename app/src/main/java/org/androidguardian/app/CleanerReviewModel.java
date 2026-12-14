package org.androidguardian.app;
import java.util.Locale;

final class CleanerReviewModel {
    static final int PAGE=20;
    enum Filter { ALL, TEMP, APK, SELECTED }
    static boolean matches(String name,boolean selected,Filter filter,String query){
        if(name==null||!QuickAccessModel.matches(name,"",query))return false;
        String lower=name.toLowerCase(Locale.ROOT);
        switch(filter){
            case TEMP:return lower.endsWith(".tmp")||lower.endsWith(".temp");
            case APK:return lower.endsWith(".apk");
            case SELECTED:return selected;
            default:return true;
        }
    }
    static int first(int page,int total){
        return Math.max(0,Math.min(page,Math.max(0,total-1)/PAGE))*PAGE;
    }
    static boolean ready(int selected,int matching){
        return selected>0&&selected==matching;
    }
}
