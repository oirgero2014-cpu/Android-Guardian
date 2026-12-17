package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class LiteGainTest {
    @Test public void bothFocusModesHaveToReturnFocusBeforeBoosting(){
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,false,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,true,true,false));
        assertFalse(AutoCarExtraGainPolicy.canApply(true,false,false,false,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,false,false));
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,true,false));
    }
    @Test public void noGlobalMixDuringCaptureOrWhileArmed(){
        for(int flags=0;flags<16;flags++){
            boolean running=(flags&1)!=0,ready=(flags&2)!=0,focus=(flags&4)!=0,armed=(flags&8)!=0;
            assertEquals(!(running||armed||focus),AutoCarExtraGainPolicy.canApply(running,ready,focus,armed,true));
        }
    }
    @Test public void missingSessionNeverWidensToTheMixWithAnActiveRecorder(){
        AutoCarMediaSessionSelector.Changes player=new AutoCarMediaSessionSelector.Changes();
        int[] known=player.update("77");
        assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,true,known.length==0));
        for(String id:new String[]{"","0","bad"}){
            AutoCarMediaSessionSelector.Changes next=new AutoCarMediaSessionSelector.Changes();
            assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,true,next.update(id).length==0));
        }
        assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,true,player.update("").length==0));
    }
    @Test public void scopedGainDoesNotWriteToMicOrNormalVolume(){
        AutoCarMicPolicy mic=new AutoCarMicPolicy();
        StereoGainPlan plan=new StereoGainPlan();
        for(long now=0;now<=125000;now+=100){
            assertEquals(AutoCarMicPolicy.State.ACTIVE,mic.check(now,true,false));
            plan.requestAll((int)((now/5000)%3)*12);
            if(now%10000==0)plan.reset();
            plan.confirm(plan.next(0,true),plan.next(1,true));
            assertTrue(AutoCarExtraGainPolicy.canApply(true,true,false,false,false));
            assertFalse(AutoCarExtraGainPolicy.canApply(true,true,false,false,true));
        }
        assertEquals(AutoCarMicPolicy.State.BLOCKED,mic.check(125100,false,false));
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
