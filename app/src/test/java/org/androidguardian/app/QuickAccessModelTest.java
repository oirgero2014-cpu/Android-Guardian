package org.androidguardian.app;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class QuickAccessModelTest {
 @Test public void searchNameWithAccentsAndCase(){assertTrue(QuickAccessModel.matches("Áudio e Música","com.example","audio E MUSICA"));}
 @Test public void searchByPackage(){assertTrue(QuickAccessModel.matches("Agenda","com.google.android.calendar","google.android"));}
 @Test public void emptyQueryShowsAll(){assertTrue(QuickAccessModel.matches("Agenda","com.example"," "));}
 @Test public void unrelatedDoesNotMatch(){assertFalse(QuickAccessModel.matches("Agenda","com.example","wifi"));}
 @Test public void markingResultsPreservesHidden(){assertEquals(Set.of("a","b","c"),QuickAccessModel.update(Set.of("a"),List.of("b","c"),true));}
 @Test public void clearingResultsPreservesOtherSelections(){assertEquals(Set.of("a"),QuickAccessModel.update(Set.of("a","b"),List.of("b","c"),false));}
 @Test public void duplicateNamesRemainIndependentPackages(){assertEquals(Set.of("org.calendar"),QuickAccessModel.update(Set.of("org.calendar","com.calendar"),Set.of("com.calendar"),false));}
}
