package org.androidguardian.app;

import static android.media.session.PlaybackState.*;
import static org.junit.Assert.*;
import org.junit.Test;

public class YouTubePlaybackTest {
    @Test public void neverTargetsMusicSpotifyOrLookalikes(){
        assertTrue(YouTubePlayback.matches("com.google.android.youtube"));
        assertFalse(YouTubePlayback.matches(AutoCarPlayer.YOUTUBE_MUSIC.pkg));
        assertFalse(YouTubePlayback.matches(AutoCarPlayer.SPOTIFY.pkg));
        assertFalse(YouTubePlayback.matches("com.google.android.youtube.fake"));
        assertFalse(YouTubePlayback.matches(null));
    }

    @Test public void pausedVideoCanResumeAndPlayingVideoIsNotToggled(){
        assertTrue(YouTubePlayback.needsPlay(STATE_PAUSED));
        assertTrue(YouTubePlayback.needsPlay(STATE_STOPPED));
        assertTrue(YouTubePlayback.needsPlay(STATE_NONE));
        assertFalse(YouTubePlayback.needsPlay(STATE_PLAYING));
        assertFalse(YouTubePlayback.needsPlay(STATE_BUFFERING));
        assertFalse(YouTubePlayback.needsPlay(STATE_CONNECTING));
    }

    @Test public void emptyBrowserDoesNotClaimToHaveAVideo(){
        assertFalse(YouTubePlayback.canResumeBrowser(STATE_NONE));
        assertFalse(YouTubePlayback.canResumeBrowser(STATE_STOPPED));
        assertFalse(YouTubePlayback.canResumeBrowser(STATE_ERROR));
        assertTrue(YouTubePlayback.canResumeBrowser(STATE_PAUSED));
        assertTrue(YouTubePlayback.canResumeBrowser(STATE_PLAYING));
    }

    @Test public void mostRelevantVideoSessionWins(){
        assertTrue(YouTubePlayback.priority(STATE_PLAYING)>YouTubePlayback.priority(STATE_BUFFERING));
        assertTrue(YouTubePlayback.priority(STATE_BUFFERING)>YouTubePlayback.priority(STATE_PAUSED));
        assertTrue(YouTubePlayback.priority(STATE_PAUSED)>YouTubePlayback.priority(STATE_STOPPED));
        assertEquals(0,YouTubePlayback.priority(STATE_ERROR));
    }

    @Test public void onlyThePlayingStateIsConfirmation(){
        for(int s:new int[]{STATE_NONE,STATE_STOPPED,STATE_ERROR,STATE_PAUSED,STATE_BUFFERING,STATE_CONNECTING})
            assertFalse(YouTubePlayback.feedback(s).contains("Reproduzindo"));
        assertTrue(YouTubePlayback.feedback(STATE_PAUSED).contains("pausado"));
        assertTrue(YouTubePlayback.feedback(STATE_PLAYING).contains("Reproduzindo"));
    }
}
