package org.androidguardian.app;
import java.util.Set;

/** A configured authorization is not proof that its service is running correctly. */
final class AccessibilityAuthorizationModel {
    enum State { ENABLED, DISABLED, UNKNOWN }
    static State state(String component, Set<String> configured, Set<String> reportedEnabled) {
        if (configured != null) return configured.contains(component) ? State.ENABLED : State.DISABLED;
        return reportedEnabled != null && reportedEnabled.contains(component) ? State.ENABLED : State.UNKNOWN;
    }
    private AccessibilityAuthorizationModel() {}
}
