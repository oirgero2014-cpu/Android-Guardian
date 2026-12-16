package org.androidguardian.app;

/** Joining the optional microphone test requires both a Play gesture and consent. */
final class AutoCarPlayPolicy {
    enum Action { MUSIC, ASK, ASSIST, STOP_ASSIST }
    static Action action(AutoCarMediaKeys.Command cmd, Boolean consent, boolean running, boolean assisted){
        if(cmd==AutoCarMediaKeys.Command.PAUSE && assisted)return Action.STOP_ASSIST;
        if(cmd!=AutoCarMediaKeys.Command.PLAY || running)return Action.MUSIC;
        if(consent==null)return Action.ASK;
        return consent?Action.ASSIST:Action.MUSIC;
    }
    static boolean idle(boolean assisted,long now,long lastMusic){
        return assisted && now-lastMusic>=10000L;
    }
}
