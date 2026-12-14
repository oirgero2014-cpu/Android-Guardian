package org.androidguardian.app;
interface ILocalDiagnosticGrant {
    boolean configureDumpPermission(boolean grant) = 0;
    void destroy() = 16777114;
}
