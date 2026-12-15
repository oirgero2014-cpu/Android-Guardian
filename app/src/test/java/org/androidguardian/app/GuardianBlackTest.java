package org.androidguardian.app;

import static org.junit.Assert.*;
import org.junit.Test;

public class GuardianBlackTest {
    private static double channel(int n){
        double s=(n&255)/255.0;
        return s<=0.04045?s/12.92:Math.pow((s+0.055)/1.055,2.4);
    }
    private static double luminance(int color){
        return .2126*channel(color>>16)+.7152*channel(color>>8)+.0722*channel(color);
    }
    @Test public void paletteContrast(){
        for(int bg:new int[]{GuardianBlack.BASE,GuardianBlack.CARD,GuardianBlack.TOP})
            for(int fg:new int[]{GuardianBlack.INK,GuardianBlack.MUTED,GuardianBlack.MINT})
                assertTrue((luminance(fg)+.05)/(luminance(bg)+.05)>=4.5);
    }
    @Test public void separateFromOriginalThemes(){
        assertEquals(4,GuardianBlack.ID);
        assertEquals(0xff000000,GuardianBlack.BASE);
    }
}
