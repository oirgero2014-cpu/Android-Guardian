package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class AutoCarMediaSessionSelectorTest {
    @Test public void retainsOnlyPlayingMediaOfSelectedUid(){
        AutoCarMediaSessionSelector s=new AutoCarMediaSessionSelector(new int[]{10107});
        s.accept("AudioPlaybackConfiguration piid:167 type:android.media.AudioTrack u/pid:10107/2353 state:started attr:AudioAttributes: usage=USAGE_MEDIA content=CONTENT_TYPE_MUSIC sessionId:201");
        s.accept("piid:168 type:AudioTrack u/pid:10107/2353 state:paused attr:AudioAttributes: usage=USAGE_MEDIA sessionId:202");
        s.accept("piid:169 type:AudioTrack u/pid:10108/2354 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:203");
        s.accept("piid:170 type:AudioTrack u/pid:10107/2353 state:started attr:AudioAttributes: usage=USAGE_NOTIFICATION sessionId:204");
        s.accept("piid:171 type:AudioTrack u/pid:10107/2353 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:0");
        s.accept("piid:172 type:AudioTrack u/pid:10107/2353 state:started attr:AudioAttributes: usage=USAGE_MEDIA sessionId:201");
        assertEquals("201",s.result());
        assertArrayEquals(new int[]{201},AutoCarMediaSessionSelector.decode(s.result()));
    }
    @Test public void rejectsUnvalidatedIds(){
        assertArrayEquals(new int[0],AutoCarMediaSessionSelector.decode("0,101"));
        assertArrayEquals(new int[0],AutoCarMediaSessionSelector.decode("xyz"));
        assertArrayEquals(new int[0],AutoCarMediaSessionSelector.decode("1,2,3,4,5"));
    }
}
