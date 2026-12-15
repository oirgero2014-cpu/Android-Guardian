package org.androidguardian.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class CabinLevelsTest {
    @Test public void boundsAndIndependence(){
        CabinLevels c=new CabinLevels();
        for(int i=0;i<6;i++){
            int other=c.stored(i^1);
            c.set(i,-5,false);
            assertEquals(0,c.shown(i));
            c.set(i,110,false);
            assertEquals(100,c.shown(i));
            assertEquals(other,c.shown(i^1));
        }
    }
    @Test public void syncBothWaysAndBalance(){
        CabinLevels c=new CabinLevels();
        for(int p=0;p<3;p++){
            c.set(2*p,10,false);
            c.link(p);
            assertEquals(10,c.shown(2*p+1));
            c.set(2*p+1,33,true);
            assertEquals(33,c.shown(2*p));
            c.set(2*p,37,true);
            assertEquals(37,c.shown(2*p+1));
            c.set(2*p,40,false);
        }
        c.balance();
        for(int i=0;i<6;i++)assertEquals(39,c.shown(i));
    }
    @Test public void mutePreservesValuesAndResetRestoresReference(){
        CabinLevels c=new CabinLevels();
        c.set(3,87,false);
        c.muted=true;
        assertEquals(0,c.shown(3));
        assertEquals(87,c.stored(3));
        c.set(0,42,false);
        assertEquals(87,c.shown(3));
        c.reset();
        int[] expected={75,75,65,65,80,80};
        for(int i=0;i<6;i++)assertEquals(expected[i],c.shown(i));
    }
}
