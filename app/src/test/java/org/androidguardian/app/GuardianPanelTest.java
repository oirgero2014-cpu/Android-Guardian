package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class GuardianPanelTest {
    @Test public void preserveExistingStylesAndRestoreSelection(){
        for(int i=-1;i<5;i++)assertEquals(-1,GuardianPanel.index(i));
        assertEquals(-1,GuardianPanel.index(8));
        for(int i=0;i<3;i++){
            int saved=GuardianPanel.preference(i);
            assertEquals(5+i,saved);
            assertEquals(i,GuardianPanel.index(saved));
        }
    }
    @Test public void checkSourceRegions(){
        int[][] sizes={{852,1846},{898,1752},{909,1731}};
        assertEquals(3,GuardianPanel.CUTS.length);
        for(int i=0;i<3;i++){
            int[] rect=GuardianPanel.CUTS[i];
            assertEquals(10,rect.length);
            assertEquals(sizes[i][0],rect[0]);
            assertEquals(sizes[i][1],rect[1]);
            for(int k=2;k<10;k++){
                assertTrue(rect[k]>0&&rect[k]<rect[1]);
                if(k>2)assertTrue(rect[k]>rect[k-1]);
            }
        }
    }

    @Test public void migrateOnceAndKeepChosenArtwork(){
        assertEquals(5,GuardianPanel.upgrade(-1));
        assertEquals(7,GuardianPanel.upgrade(3));
        assertEquals(6,GuardianPanel.upgrade(2));
        for(int i=5;i<=7;i++)assertEquals(i,GuardianPanel.upgrade(i));
    }
    @Test public void shieldAndLightningKeepEveryPaletteAndSelection(){
        int[] expected={5,5,6,7,0,1,2,3,4};
        for(int row=0;row<expected.length;row++){
            assertEquals(expected[row],GuardianPanel.homePreference(row));
            for(boolean shield:new boolean[]{false,true}){
                int matches=0;
                for(int i=0;i<expected.length;i++){
                    if(GuardianPanel.homeSelected(i,expected[row],shield))matches++;
                }
                assertEquals(1,matches);
            }
        }
        assertTrue(GuardianPanel.homeSelected(0,GuardianPanel.upgrade(-1),true));
        assertTrue(GuardianPanel.homeSelected(1,GuardianPanel.FIRST,false));
    }
    @Test public void liquidChoicesComeFirst(){
        int[] expected={5,6,7,0,1,2,3,4};
        for(int i=0;i<expected.length;i++)assertEquals(expected[i],GuardianPanel.choice(i));
    }
    @Test public void nxGlassThemesAreDistinctAndKeepPreferenceIds(){
        java.util.Set<Integer> bases=new java.util.HashSet<>();
        java.util.Set<Integer> accents=new java.util.HashSet<>();
        for(int i=0;i<3;i++){
            assertTrue(bases.add(GuardianPanel.base(i)));
            assertTrue(accents.add(GuardianPanel.accent(i)));
            assertTrue(GuardianPanel.NAMES[i].endsWith(" NX"));
            assertEquals(i,GuardianPanel.index(GuardianPanel.preference(i)));
        }
    }
}