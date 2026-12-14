package org.androidguardian.app;
import android.view.KeyEvent;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class AutoCarMediaKeysTest {
    @Test public void everyCommandDispatchesExactlyOnePressAndRelease(){
        for(AutoCarMediaKeys.Command command:AutoCarMediaKeys.Command.values()){
            List<Integer> actions=new ArrayList<>(),keys=new ArrayList<>();
            AutoCarMediaKeys.send(command,(action,key)->{actions.add(action);keys.add(key);});
            assertEquals(Arrays.asList(KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP),actions);
            assertEquals(Arrays.asList(command.keyCode,command.keyCode),keys);
        }
    }
    @Test public void explicitPlaybackCommandsNotToggle(){
        assertEquals(KeyEvent.KEYCODE_MEDIA_PLAY,AutoCarMediaKeys.Command.PLAY.keyCode);
        assertEquals(KeyEvent.KEYCODE_MEDIA_PAUSE,AutoCarMediaKeys.Command.PAUSE.keyCode);
        assertEquals(KeyEvent.KEYCODE_MEDIA_PREVIOUS,AutoCarMediaKeys.Command.PREVIOUS.keyCode);
        assertEquals(KeyEvent.KEYCODE_MEDIA_NEXT,AutoCarMediaKeys.Command.NEXT.keyCode);
    }
}
