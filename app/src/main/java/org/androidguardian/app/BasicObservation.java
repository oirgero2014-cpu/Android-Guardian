package org.androidguardian.app;

import java.util.Set;

/** Basic observations are never evidence of an advanced failure or a confirmed connection. */
final class BasicObservation {
    static String describe(Set<String> configured, Integer reported) {
        return "Modo básico: " + (configured == null ? "habilitados desconhecidos" : configured.size() + " habilitados")
            + " · " + (reported == null ? "API indisponível" : reported + " reportados pela API")
            + ". Falhas e funcionamento não confirmados.";
    }
}
