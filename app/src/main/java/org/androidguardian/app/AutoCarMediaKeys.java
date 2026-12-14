package org.androidguardian.app;

import android.view.KeyEvent;

/** Only explicit, user-requested media commands. No focus, routing, recording or session access. */
final class AutoCarMediaKeys {
    enum Command {
        PREVIOUS(KeyEvent.KEYCODE_MEDIA_PREVIOUS), PLAY(KeyEvent.KEYCODE_MEDIA_PLAY),
        PAUSE(KeyEvent.KEYCODE_MEDIA_PAUSE), NEXT(KeyEvent.KEYCODE_MEDIA_NEXT);
        final int keyCode;
        Command(int keyCode){this.keyCode=keyCode;}
    }
    interface Sink { void dispatch(int action,int keyCode); }
    static void send(Command command,Sink sink){
        if(command==null||sink==null)throw new IllegalArgumentException("Media command unavailable");
        sink.dispatch(KeyEvent.ACTION_DOWN,command.keyCode);
        sink.dispatch(KeyEvent.ACTION_UP,command.keyCode);
    }
    private AutoCarMediaKeys(){}
}
