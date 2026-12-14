package org.androidguardian.app;

/** A remote failure is not a local capability; never choose a backend without its authorization. */
final class WatchBackendPolicy {
    enum Source {SHIZUKU,LOCAL,BASIC}
    private WatchBackendPolicy(){}
    static Source choose(boolean remoteAuthorized,boolean remoteBusy,boolean localAuthorized){
        if(remoteAuthorized&&!remoteBusy)return Source.SHIZUKU;
        return localAuthorized?Source.LOCAL:Source.BASIC;
    }
    static boolean fallback(boolean remoteResultComplete,boolean localAuthorized){
        return !remoteResultComplete&&localAuthorized;
    }
}
