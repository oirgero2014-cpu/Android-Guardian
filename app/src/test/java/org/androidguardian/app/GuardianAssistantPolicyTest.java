package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianAssistantPolicyTest {
    @Test public void onlyOperatorHttpsEndpoints(){
        assertEquals("https://guardian.example/chat",GuardianAssistantPolicy.validateEndpoint("https://guardian.example/chat"));
        assertNull(GuardianAssistantPolicy.validateEndpoint("http://guardian.example/chat"));
        assertNull(GuardianAssistantPolicy.validateEndpoint("https://api.openai.com/v1/responses"));
        assertNull(GuardianAssistantPolicy.validateEndpoint("https://user:pass@guardian.example/chat"));
        assertNull(GuardianAssistantPolicy.validateEndpoint("https://guardian.example/chat?token=secret"));
    }
    @Test public void limitsAndHonestLocalHelp(){
        assertFalse(GuardianAssistantPolicy.validMessage(" "));
        assertFalse(GuardianAssistantPolicy.validMessage("x".repeat(2001)));
        assertTrue(GuardianAssistantPolicy.validMessage("Como funciona ADB?"));
        assertTrue(GuardianAssistantPolicy.help("acessibilidade").contains("não impede"));
        assertTrue(GuardianAssistantPolicy.help("booster").contains("volume baixo"));
    }
    @Test public void watchThemeIsIndependent(){
        assertEquals(2,NxWatchStyle.theme(2,5));
        assertEquals(1,NxWatchStyle.theme(-1,6));
        assertEquals(0,NxWatchStyle.theme(-1,0));
    }
}
