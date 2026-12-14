package org.androidguardian.app;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class AppInventoryModelTest {
    @Test public void allIncludesUserAndSystem() {
        AppInventoryModel m = new AppInventoryModel();
        assertTrue(m.matches("Agenda", "a", false, ""));
        assertTrue(m.matches("Android", "b", true, ""));
    }
    @Test public void categoriesAreExclusive() {
        AppInventoryModel m = new AppInventoryModel();
        m.setCategory(AppInventoryModel.Category.USER);
        assertTrue(m.matches("Agenda", "a", false, ""));
        assertFalse(m.matches("Android", "b", true, ""));
        m.setCategory(AppInventoryModel.Category.SYSTEM);
        assertFalse(m.matches("Agenda", "a", false, ""));
        assertTrue(m.matches("Android", "b", true, ""));
    }
    @Test public void categoryAndSearchCompose() {
        AppInventoryModel m = new AppInventoryModel();
        m.setCategory(AppInventoryModel.Category.SYSTEM);
        assertTrue(m.matches("Áudio", "org.android.audio", true, "audio"));
        assertFalse(m.matches("Áudio", "org.android.audio", false, "audio"));
        assertFalse(m.matches("Áudio", "org.android.audio", true, "wifi"));
        assertTrue(m.matches("Áudio", "org.android.audio", true, "sistema"));
    }
    @Test public void selectionsSurviveFiltersAndSearch() {
        AppInventoryModel m = new AppInventoryModel();
        m.mark("a", true);
        m.setCategory(AppInventoryModel.Category.SYSTEM);
        assertFalse(m.matches("Agenda", "a", false, "agenda"));
        m.mark("b", true);
        m.setCategory(AppInventoryModel.Category.ALL);
        m.setMarkedOnly(true);
        assertTrue(m.matches("Agenda", "a", false, "agenda"));
        assertTrue(m.matches("Android", "b", true, ""));
        assertFalse(m.matches("Agenda", "c", false, ""));
        assertEquals(2, m.markedCount());
    }
    @Test public void visibleTogglePreservesOutsideSelection(){
        AppInventoryModel m=new AppInventoryModel();
        m.markAll(List.of("hidden","a","b"));
        assertTrue(m.allMarked(List.of("a","b")));
        assertFalse(m.allMarked(List.of()));
        m.unmarkAll(List.of("a","b"));
        assertEquals(1,m.markedCount());
        assertTrue(m.isMarked("hidden"));
        m.retain(List.of("other"));
        assertEquals(0,m.markedCount());
    }
    @Test public void bulkMarksOnlySuppliedPackagesAndClearResets() {
        AppInventoryModel m = new AppInventoryModel();
        m.mark("hidden", true);
        m.markAll(List.of("a","b","b"));
        assertEquals(3,m.markedCount());
        m.mark("a", false);
        assertFalse(m.isMarked("a"));
        assertTrue(m.isMarked("hidden"));
        m.clear();
        assertEquals(0,m.markedCount());
    }
}
