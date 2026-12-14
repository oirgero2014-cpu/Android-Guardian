package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class CarAudioDumpSelectorTest {
    @Test public void selectsMusicAndAudioModeButNotOtherStreams(){
        CarAudioDumpSelector s=new CarAudioDumpSelector();
        s.accept("- STREAM_MUSIC:");
        s.accept("  Muted: false");
        s.accept("  Muted Internally: false");
        s.accept("  Devices: speaker(2)");
        s.accept("- STREAM_VOICE_CALL:");
        s.accept("  Devices: earpiece(1)");
        s.accept("mActualMode=0");
        s.accept("mModeOwner=123");
        s.accept("unrelated application data");
        String result=s.result();
        assertTrue(result.contains("STREAM_MUSIC"));
        assertTrue(result.contains("Devices: speaker(2)"));
        assertTrue(result.contains("mActualMode=0"));
        assertFalse(result.contains("earpiece"));
        assertFalse(result.contains("unrelated"));
    }
    @Test public void redactsBluetoothAddresses(){
        CarAudioDumpSelector s=new CarAudioDumpSelector();
        s.accept("mCommunicationDevice=Bluetooth 01:23:45:67:89:ab");
        assertTrue(s.result().contains("[endereço oculto]"));
        assertFalse(s.result().contains("01:23:45"));
    }
    @Test public void boundsOutputAndDeduplicates(){
        CarAudioDumpSelector s=new CarAudioDumpSelector();
        for(int i=0;i<100;i++)s.accept("mMode="+i);
        assertEquals(32,s.result().split("\\n").length);
    }
}
