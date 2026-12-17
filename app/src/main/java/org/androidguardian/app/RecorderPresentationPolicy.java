package org.androidguardian.app;

/** User-visible activation policy, separate from the audio-capture engine. */
final class RecorderPresentationPolicy {
    static boolean mayStart(boolean requested,boolean resumed,boolean focused,boolean permissionPending,boolean running){
        return requested&&resumed&&focused&&!permissionPending&&!running;
    }
    static boolean mayRequestClassicFocus(boolean selected,boolean confirmed,boolean firstFrame,boolean alreadyStarted){
        return selected&&confirmed&&firstFrame&&!alreadyStarted;
    }
    static boolean readyAfterFocus(boolean captureConfirmed,boolean classicFocus,boolean focusFinished){
        return captureConfirmed&&(!classicFocus||focusFinished);
    }
    // An open route alone does not confirm that the recorder is reading frames.
    static boolean inputReady(boolean confirmed,boolean receivedFrame,boolean pulse,boolean pulseFinished){
        return receivedFrame&&readyAfterFocus(confirmed,pulse,pulseFinished);
    }
    static boolean maySendPlay(boolean explicitlyRequested,boolean resumed,boolean focused,boolean active,boolean ready){
        return explicitlyRequested&&resumed&&focused&&active&&ready;
    }
    static boolean isBondedCar(boolean bonded,boolean carClass,String name){
        return bonded&&(carClass||(name!=null&&BluetoothPanelStyle.looksLikeCar(name)));
    }
    static boolean mayMinimize(boolean running,boolean ready){
        return running&&ready;
    }
    static boolean stopOnExit(boolean finishing,boolean ownsStart,boolean keepRunning){
        return finishing&&ownsStart&&!keepRunning;
    }
    static String clock(long now,long started,boolean running){
        long seconds=running&&started>=0&&now>=started?(now-started)/1000:0;
        return String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
    }
    private RecorderPresentationPolicy(){}
}
