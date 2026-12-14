package org.androidguardian.app;
interface ICarAudioDiagnostics {
    String readAudioRouting() = 0;
    String stopAndroidAuto() = 1;
    String readMediaSessions(in int[] uids) = 2;
    void destroy() = 16777114;
}
