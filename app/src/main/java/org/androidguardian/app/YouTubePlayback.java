package org.androidguardian.app;

import android.media.session.PlaybackState;

/** Decision rules for a single tap, with no device or service dependencies. */
final class YouTubePlayback {
    private YouTubePlayback(){}

    static boolean matches(String pkg){
        return AutoCarPlayer.YOUTUBE.pkg.equals(pkg);
    }

    static int priority(int state){
        switch(state){
            case PlaybackState.STATE_PLAYING: return 4;
            case PlaybackState.STATE_BUFFERING:
            case PlaybackState.STATE_CONNECTING: return 3;
            case PlaybackState.STATE_PAUSED: return 2;
            case PlaybackState.STATE_ERROR: return 0;
            default: return 1;
        }
    }

    static boolean canResumeBrowser(int state){
        return state!=PlaybackState.STATE_NONE && state!=PlaybackState.STATE_ERROR
            && state!=PlaybackState.STATE_STOPPED;
    }

    static boolean needsPlay(int state){
        return priority(state)<3;
    }

    static String feedback(int state){
        if(state==PlaybackState.STATE_PLAYING)return "YouTube • Reproduzindo";
        if(!needsPlay(state))return "YouTube • Carregando…";
        if(state==PlaybackState.STATE_PAUSED)
            return "O vídeo continua pausado. Abra o YouTube e confira a reprodução em segundo plano.";
        return "O YouTube não confirmou a reprodução. Inicie o vídeo no YouTube e tente novamente.";
    }
}
