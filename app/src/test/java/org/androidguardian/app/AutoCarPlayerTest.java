package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarPlayerTest {
    @Test public void onlyThreeApprovedPlayerPackages(){
        assertEquals(3,AutoCarPlayer.values().length);
        assertEquals(AutoCarPlayer.SPOTIFY,AutoCarPlayer.forPackage("com.spotify.music"));
        assertEquals(AutoCarPlayer.YOUTUBE,AutoCarPlayer.forPackage("com.google.android.youtube"));
        assertEquals(AutoCarPlayer.YOUTUBE_MUSIC,AutoCarPlayer.forPackage("com.google.android.apps.youtube.music"));
        assertNull(AutoCarPlayer.forPackage("com.other.app"));
        assertNull(AutoCarPlayer.forPackage(null));
    }
}
