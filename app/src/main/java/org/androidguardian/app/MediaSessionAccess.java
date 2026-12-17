package org.androidguardian.app;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

/**
 * Optional, user-enabled Android media session access. No notification callbacks,
 * media metadata, data storage, background polling or automatic playback.
 */
public final class MediaSessionAccess extends NotificationListenerService {
    static ComponentName component(Context context) {
        return new ComponentName(context, MediaSessionAccess.class);
    }

    static boolean enabled(Context context) {
        try {
            NotificationManager nm=context.getSystemService(NotificationManager.class);
            return nm!=null && nm.isNotificationListenerAccessGranted(component(context));
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    // Called only for an explicit control press. Never choose the first unrelated player.
    static MediaController youtube(Context context) {
        if(!enabled(context))return null;
        try {
            MediaSessionManager manager=context.getSystemService(MediaSessionManager.class);
            if(manager==null)return null;
            MediaController best=null;
            int bestScore=0;
            for(MediaController candidate:manager.getActiveSessions(component(context))){
                if(!YouTubePlayback.matches(candidate.getPackageName()))continue;
                PlaybackState state=candidate.getPlaybackState();
                int score=YouTubePlayback.priority(state==null?PlaybackState.STATE_NONE:state.getState());
                if(score>bestScore){bestScore=score;best=candidate;}
            }
            return best;
        } catch(RuntimeException unavailable) {
            // Permission may have been revoked, or the session may have disappeared.
            return null;
        }
    }
}
