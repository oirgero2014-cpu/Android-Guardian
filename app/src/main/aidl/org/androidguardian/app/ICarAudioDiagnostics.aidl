package org.androidguardian.app;
interface ICarAudioDiagnostics {
    String readAudioRouting() = 0;
    String stopAndroidAuto() = 1;
    void destroy() = 16777114;
}
