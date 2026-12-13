package org.androidguardian.app;
interface IBatteryControl {
    String readBattery() = 0;
    String control(String packageName, int action) = 1;
    void destroy() = 16777114;
}
