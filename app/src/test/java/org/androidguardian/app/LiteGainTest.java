package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiteGainTest {
    @Test public void originalFocusDoesNotBlockAReadyRecorderOnAnIdentifiedSession(){
        assertTrue(AutoCarExtraGainPolicy.allowed(0,15,15,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,true,true,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,true,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,true,true));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,false,true,true,false));
    }
    @Test public void briefFocusStillBlocksUntilHandoff(){
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,false,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,false,false,false,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,false,false));
    }
    @Test public void noGlobalMixDuringCaptureInAnyFocusMode(){
        for(int flags=0;flags<8;flags++){
            boolean ready=(flags&1)!=0,focus=(flags&2)!=0,original=(flags&4)!=0;
            assertFalse(AutoCarExtraGainPolicy.canApply(true,ready,focus,original,true));
            assertTrue(AutoCarExtraGainPolicy.canApply(false,ready,focus,original,true));
        }
    }
    @Test public void missingSessionNeverWidensToTheMixWithAnActiveRecorder(){
        AutoCarMediaSessionSelector.Changes player=new AutoCarMediaSessionSelector.Changes();
        int[] known=player.update("77");
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,true,true,known.length==0));
        for(String id:new String[]{"","0","bad"}){
            AutoCarMediaSessionSelector.Changes next=new AutoCarMediaSessionSelector.Changes();
            assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,true,next.update(id).length==0));
        }
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,true,player.update("").length==0));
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
