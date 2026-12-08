package org.androidguardian.app;

import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class BasicObservationTest {
    @Test public void missingApiEvidenceIsNotFailure() {
        String message = BasicObservation.describe(Collections.singleton("pkg/.Service"), 0);
        assertTrue(message.contains("1 habilitados"));
        assertTrue(message.contains("0 reportados pela API"));
        assertTrue(message.contains("Falhas e funcionamento não confirmados"));
    }
    @Test public void unavailableSourcesAreNotReportedAsZero() {
        String message = BasicObservation.describe(null, null);
        assertTrue(message.contains("habilitados desconhecidos"));
        assertTrue(message.contains("API indisponível"));
    }
}
