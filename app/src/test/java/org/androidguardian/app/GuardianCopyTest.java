package org.androidguardian.app;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianCopyTest {
 @Test public void navigationHasTwentyChoices(){
  assertEquals(20,GuardianCopy.Lang.values().length);
  for(GuardianCopy.Lang l:GuardianCopy.Lang.values())assertTrue(l.name(),l.completeNavigation());
 }
 @Test public void detectsRegionAndLanguage(){
  assertEquals(GuardianCopy.Lang.PTPT,GuardianCopy.Lang.forLocale(Locale.forLanguageTag("pt-PT")));
  assertEquals(GuardianCopy.Lang.ES419,GuardianCopy.Lang.forLocale(Locale.forLanguageTag("es-AR")));
  assertEquals(GuardianCopy.Lang.JA,GuardianCopy.Lang.forLocale(Locale.JAPANESE));
  assertEquals("検索",GuardianCopy.Lang.JA.t("Pesquisa","Search","Buscar"));
 }
}
