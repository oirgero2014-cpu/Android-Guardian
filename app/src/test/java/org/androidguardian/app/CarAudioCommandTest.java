package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class CarAudioCommandTest {
    @Test public void commandCanOnlyOpenGuardianActivation() {
        assertArrayEquals(new String[]{"/system/bin/am","start","-W","--user","0","-a",
          "org.androidguardian.app.ACTIVATE_CAR_AUDIO","-n",
          "org.androidguardian.app/.CarAudioActivationActivity"},CarAudioCommand.args());
    }
    @Test public void copiedCommandTargetsSameActivityAndNeverRecorder() {
        String value = CarAudioCommand.display();
        assertTrue(value.contains(CarAudioCommand.ACTION));
        assertTrue(value.endsWith(CarAudioCommand.COMPONENT));
        assertFalse(value.contains("soundrecorder"));
    }
    @Test public void callersCannotChangeFutureCommandArguments() {
        String[] args = CarAudioCommand.args(); args[0]="/system/bin/sh";
        assertEquals("/system/bin/am",CarAudioCommand.args()[0]);
    }
}
