package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class GuardianUniversalInfoTest {
    @Test public void onlyGoogleAccountSelectionsAreAccepted(){
        assertTrue(GuardianUniversalInfo.validGoogleSelection("com.google","example@example.com"));
        assertFalse(GuardianUniversalInfo.validGoogleSelection("com.example","example@example.com"));
        assertFalse(GuardianUniversalInfo.validGoogleSelection("com.google",null));
        assertFalse(GuardianUniversalInfo.validGoogleSelection("com.google","   "));
    }
    @Test public void availabilityIsNotMisrepresented(){
        assertTrue(GuardianUniversalInfo.IOS_STATUS.contains("indisponível"));
        assertTrue(GuardianUniversalInfo.CAR_DETAILS[0].contains("não é um aplicativo nativo certificado"));
        assertTrue(GuardianUniversalInfo.CAR_DETAILS[1].contains("13"));
        assertTrue(GuardianUniversalInfo.CAR_DETAILS[2].contains("depende"));
        assertEquals(3,GuardianUniversalInfo.CAR_TITLES.length);
        assertEquals(3,GuardianUniversalInfo.CAR_DETAILS.length);
    }
}
