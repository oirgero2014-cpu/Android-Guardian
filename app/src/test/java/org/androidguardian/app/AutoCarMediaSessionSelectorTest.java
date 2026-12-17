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
    @Test public void ignoresMutedAndInactiveSessionsDuringPlayerHandover(){
        AutoCarMediaSessionSelector s=new AutoCarMediaSessionSelector(new int[]{10107});
        String prefix=" (not logged) AudioPlaybackConfiguration piid:23 type:android.media.AudioTrack u/pid:10107/33 state:started attr:AudioAttributes: usage=USAGE_MEDIA content=CONTENT_TYPE_MUSIC sessionId:";
        s.accept(prefix+"87 mutedState:volumeShaperZero deviceId:4");
        s.accept(prefix+"88 mutedState: master ");
        s.accept(prefix+"89 mutedState:none deviceId:4");
        s.accept(prefix+"90 mutedState:0 deviceId:4");
        s.accept(prefix.replace("started","paused")+"91 mutedState:none");
        s.accept(prefix.replace("10107","10104")+"92 mutedState:none");
        s.accept("history: "+prefix+"93 mutedState:none");
        assertEquals("89,90",s.result());
    }
    @Test public void reactsToNewMusicOrSessionLossButNotToDuplicateEvents(){
        AutoCarMediaSessionSelector.Changes changes=new AutoCarMediaSessionSelector.Changes();
        assertArrayEquals(new int[0],changes.update(""));
        assertArrayEquals(new int[]{17,21},changes.update("21,17"));
        assertTrue(changes.update("17,21,17")==null);
        assertArrayEquals(new int[]{32},changes.update("32"));
        assertArrayEquals(new int[0],changes.update("0"));
        assertTrue(changes.update("")==null);
        assertArrayEquals(new int[]{32},changes.update("32"));
    }
    @Test public void playerRecreatedWithSameSessionDoesNotResetGain(){
        AutoCarMediaSessionSelector.Changes changes=new AutoCarMediaSessionSelector.Changes();
        for(int player:new int[]{301,345}){
            AutoCarMediaSessionSelector seen=new AutoCarMediaSessionSelector(new int[]{10001,10002});
            String line="AudioPlaybackConfiguration piid:"+player+" deviceIds:[5] type:android.media.AudioTrack u/pid:10001/111 state:started attr:AudioAttributes: usage=USAGE_MEDIA content=CONTENT_TYPE_MUSIC sessionId:79 mutedState:none";
            seen.accept(line.replace("10001/","10002/").replace("started","paused").replace("79 ","81 "));
            seen.accept(line);
            assertEquals("79",seen.result());
            int[] update=changes.update(seen.result());
            if(player==301)assertArrayEquals(new int[]{79},update);
            else assertNull(update);
        }
    }
}
