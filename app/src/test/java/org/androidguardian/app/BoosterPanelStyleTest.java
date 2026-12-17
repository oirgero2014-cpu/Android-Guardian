package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class BoosterPanelStyleTest {
    @Test public void allThreeChoicesCanBeSavedIndependently(){
        assertArrayEquals(new int[]{2,0,1},BoosterPanelStyle.ORDER);
        for(int style:BoosterPanelStyle.ORDER)for(int global=-1;global<=8;global++)
            assertEquals(style,BoosterPanelStyle.resolve(GuardianPanel.preference(style),global));
        for(int global=-1;global<=8;global++)
            assertEquals(GuardianPanel.index(GuardianPanel.upgrade(global)),BoosterPanelStyle.resolve(-1,global));
        assertNotEquals(BluetoothPanelStyle.KEY,BoosterPanelStyle.KEY);
    }
    @Test public void bothControlsReachOneHundredButPreserveTheActualRouteAndGainLimits(){
        for(int[] range:new int[][]{{0,15},{2,15},{0,100},{0,150}}){
            int min=range[0],max=range[1];
            int requestedNormal=max-min;
            assertEquals(max,AutoCarVolumePolicy.target(min,max,requestedNormal));
            assertEquals(100,AutoCarVolumePolicy.percent(requestedNormal,max-min));
            assertTrue(AutoCarExtraGainPolicy.allowed(min,max,max,false));
            assertFalse(AutoCarExtraGainPolicy.allowed(min,max,max,true));
        }
        StereoGainPlan plan=new StereoGainPlan();
        plan.requestAll(100);
        assertEquals(100,plan.maxRequested());
        for(int i=0;i<50;i++)plan.confirm(plan.next(0,true),plan.next(1,true));
        assertFalse(plan.pending());
        assertEquals(602,AutoCarExtraGainPolicy.gain(plan.maxRequested(),602));
        assertEquals(300,AutoCarExtraGainPolicy.gain(plan.maxRequested(),300));
    }
}
