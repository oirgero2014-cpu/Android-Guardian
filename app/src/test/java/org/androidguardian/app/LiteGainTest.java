package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiteGainTest {
    @Test public void noFocusCaptureCanCoexist(){
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(false,false));
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(false,true));
        assertTrue(AutoCarExtraGainPolicy.captureCompatible(true,false));
        assertFalse(AutoCarExtraGainPolicy.captureCompatible(true,true));
    }
    @Test public void recorderNeedsItsFirstFrameAndAnIdentifiedMusicSession(){
        assertFalse(AutoCarExtraGainPolicy.canApply(true,false,false,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,true));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(false,false,false,true));
    }
    @Test public void missingSessionNeverWidensToTheMixWithAnActiveRecorder(){
        AutoCarMediaSessionSelector.Changes player=new AutoCarMediaSessionSelector.Changes();
        int[] known=player.update("77");
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,known.length==0));
        for(String id:new String[]{"","0","bad"}){
            AutoCarMediaSessionSelector.Changes next=new AutoCarMediaSessionSelector.Changes();
            assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,next.update(id).length==0));
        }
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,player.update("").length==0));
    }
    @Test public void gainIsBoundedAndMonotonic(){
        for(int cap : new int[]{300,602}){
            int previous=0;
            for(int step=0;step<=100;step++){
                int gain=AutoCarExtraGainPolicy.gain(step,cap);
                assertTrue(gain>=previous && gain<=cap);
                previous=gain;
            }
            assertEquals(cap,previous);
        }
        assertEquals(0,AutoCarExtraGainPolicy.next(100,0));
    }
}
