package org.androidguardian.app;

/** Home connection control describes verified state, never merely local opt-in. */
final class ShizukuConnectionModel {
    enum Action { PAUSE, RESUME, OPEN_MANAGER, AUTHORIZE, NONE }
    static boolean checked(ShizukuUsage.State state){return state==ShizukuUsage.State.AUTHORIZED;}
    static Action action(ShizukuUsage.State state){
        switch(state){
            case AUTHORIZED:return Action.PAUSE;
            case PAUSED:return Action.RESUME;
            case OFFLINE:return Action.OPEN_MANAGER;
            case NEEDS_PERMISSION:return Action.AUTHORIZE;
            default:return Action.NONE;
        }
    }
    private ShizukuConnectionModel(){}
}
