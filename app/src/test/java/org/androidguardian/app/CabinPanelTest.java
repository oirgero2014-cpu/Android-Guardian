package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class CabinPanelTest {
    @Test public void changePanelPreservesExactLevelsAndMute(){
        CabinLevels c=new CabinLevels();
        c.set(0,73,false);
        c.set(2,41,true);
        c.muted=true;
        for(int panel:new int[]{1,2,0,2,1}){
            c.selectLayout(panel);
            assertEquals(panel,c.layout());
            assertEquals(0,c.shown(0));
            assertEquals(73,c.stored(0));
            assertEquals(75,c.stored(1));
            assertEquals(41,c.stored(3));
        }
        c.muted=false;
        assertEquals(73,c.shown(0));
        c.reset();
        assertEquals(1,c.layout());
        assertEquals(75,c.shown(0));
    }
    @Test public void invalidSelectionFallsBackToFirst(){
        CabinLevels c=new CabinLevels();
        for(int invalid:new int[]{3,-1,99}){
            c.selectLayout(2);
            c.selectLayout(invalid);
            assertEquals(0,c.layout());
        }
    }
}