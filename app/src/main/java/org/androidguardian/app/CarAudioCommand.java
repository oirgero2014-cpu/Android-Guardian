package org.androidguardian.app;

/** Fixed, auditable shell command: targets only our own protected activation screen. */
final class CarAudioCommand {
    static final String ACTION = "org.androidguardian.app.ACTIVATE_CAR_AUDIO";
    static final String COMPONENT = "org.androidguardian.app/.CarAudioActivationActivity";
    static String[] args() {
        return new String[]{"/system/bin/am", "start", "-W", "--user", "0", "-a", ACTION, "-n", COMPONENT};
    }
    static String display() { return "am start -W -a " + ACTION + " -n " + COMPONENT; }
    private CarAudioCommand() {}
}
