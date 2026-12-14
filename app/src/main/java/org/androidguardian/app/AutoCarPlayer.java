package org.androidguardian.app;

/** Only the explicit three player shortcuts, with actual installed application icons. */
enum AutoCarPlayer {
    SPOTIFY("Spotify","com.spotify.music"),
    YOUTUBE("YouTube","com.google.android.youtube"),
    YOUTUBE_MUSIC("YouTube Music","com.google.android.apps.youtube.music");
    final String label,pkg;
    AutoCarPlayer(String label,String pkg){this.label=label;this.pkg=pkg;}
    static AutoCarPlayer forPackage(String pkg){
        for(AutoCarPlayer player:values())if(player.pkg.equals(pkg))return player;
        return null;
    }
}
