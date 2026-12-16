package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.androidguardian.app.AutoCarMediaKeys.Command.*;
import static org.androidguardian.app.AutoCarPlayPolicy.Action.*;

public class AutoCarPlayPolicyTest {
    @Test public void onlyPlayWithConsentCanStartCapture(){
        assertEquals(ASK,AutoCarPlayPolicy.action(PLAY,null,false,false));
        assertEquals(MUSIC,AutoCarPlayPolicy.action(PLAY,false,false,false));
        assertEquals(ASSIST,AutoCarPlayPolicy.action(PLAY,true,false,false));
        assertEquals(MUSIC,AutoCarPlayPolicy.action(PLAY,true,true,true));
        for(AutoCarMediaKeys.Command c:AutoCarMediaKeys.Command.values()){
            if(c==PLAY)continue;
            assertEquals(MUSIC,AutoCarPlayPolicy.action(c,true,false,false));
            assertEquals(MUSIC,AutoCarPlayPolicy.action(c,null,false,false));
        }
    }
    @Test public void pauseDoesNotCancelManualMicTest(){
        assertEquals(STOP_ASSIST,AutoCarPlayPolicy.action(PAUSE,true,true,true));
        assertEquals(MUSIC,AutoCarPlayPolicy.action(PAUSE,true,true,false));
        assertEquals(MUSIC,AutoCarPlayPolicy.action(NEXT,true,true,true));
    }
    @Test public void stopAfterIdleGraceOnlyForAssistedPlayback(){
        assertFalse(AutoCarPlayPolicy.idle(false,20000,0));
        assertFalse(AutoCarPlayPolicy.idle(true,10999,1000));
        assertTrue(AutoCarPlayPolicy.idle(true,11000,1000));
    }
}
