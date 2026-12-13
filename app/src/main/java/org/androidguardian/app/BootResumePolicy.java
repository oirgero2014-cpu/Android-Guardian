package org.androidguardian.app;

/** No stored consent is different from explicit refusal, but both prevent boot resume. */
final class BootResumePolicy {
    enum Decision { IGNORE, NOT_CONFIGURED, DISABLED, RESUME }

    static Decision decide(boolean bootCompleted, Boolean optedIn) {
        if (!bootCompleted) return Decision.IGNORE;
        if (optedIn == null) return Decision.NOT_CONFIGURED;
        return optedIn ? Decision.RESUME : Decision.DISABLED;
    }
    static boolean shouldResume(boolean bootCompleted, boolean optedIn) {
        return decide(bootCompleted, optedIn) == Decision.RESUME;
    }
    static String authorizationLabel(Boolean optedIn) {
        return optedIn == null ? "ainda não configurada" : optedIn ? "autorizada" : "desativada";
    }
}
