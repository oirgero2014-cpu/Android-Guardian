package org.androidguardian.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.media.browse.MediaBrowser;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.media.MediaBrowserService;
import android.view.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Only connects on a button press. Never starts playback on opening a shortcut. */
@SuppressWarnings("deprecation")
final class AutoCarTransport {
    interface Status {
        void show(String text);
        default void chooseYouTubeControl(){
            show("Abra o controle de música do AutoCar para configurar o YouTube ou usar o modo Android.");
        }
    }
    private final Context context;
    private final Handler main=new Handler(Looper.getMainLooper());
    private MediaBrowser browser;
    private MediaController controller;
    private int generation;
    private AutoCarPlayer target;
    private BooleanSupplier permitted;
    private Runnable dispatchFinished;

    AutoCarTransport(Context context){this.context=context;}

    void close(){
        generation++;
        permitted=null;
        dispatchFinished=null;
        main.removeCallbacksAndMessages(null);
        disconnect();
        target=null;
    }
    private void disconnect(){
        MediaBrowser old=browser;
        browser=null;
        controller=null;
        if(old!=null)try{old.disconnect();}catch(RuntimeException ignored){}
    }

    void send(AutoCarPlayer player, AutoCarMediaKeys.Command cmd, String label, Status status){
        send(player,cmd,label,status,null);
    }

    void send(AutoCarPlayer player, AutoCarMediaKeys.Command cmd, String label, Status status, BooleanSupplier guard){
        send(player,cmd,label,status,guard,null);
    }

    // Optional notification after the attempt has actually been sent or rejected.
    // This lets the recorder offer its manual background action only after dispatch.
    void send(AutoCarPlayer player, AutoCarMediaKeys.Command cmd, String label, Status status,
              BooleanSupplier guard, Runnable finished){
        if(player!=AutoCarPlayer.YOUTUBE && target==player && controller!=null && browser!=null && browser.isConnected()){
            main.removeCallbacksAndMessages(null);
            permitted=guard;
            dispatchFinished=finished;
            dispatch(cmd,label,status);
            return;
        }
        close();
        permitted=guard;
        dispatchFinished=finished;
        target=player;
        if(player==AutoCarPlayer.YOUTUBE){
            // The user can switch video, app or account between any two taps.
            controller=MediaSessionAccess.youtube(context);
            if(controller!=null){
                dispatch(cmd,label,status);
                return;
            }
        }
        status.show("Conectando ao "+player.label+"…");
        List<ComponentName> services=new ArrayList<>();
        try{
            Intent intent=new Intent(MediaBrowserService.SERVICE_INTERFACE).setPackage(player.pkg);
            for(ResolveInfo r:context.getPackageManager().queryIntentServices(intent,0)){
                ServiceInfo s=r.serviceInfo;
                if(s!=null && s.exported && s.enabled && player.pkg.equals(s.packageName))
                    services.add(new ComponentName(s.packageName,s.name));
            }
        }catch(RuntimeException ignored){}
        connect(services,0,cmd,label,status);
    }

    private void connect(List<ComponentName> services,int index,AutoCarMediaKeys.Command cmd,String label,Status status){
        if(index>=services.size() || index>=2){
            fallback(cmd,label,status);
            return;
        }
        int ticket=++generation;
        Runnable next=()->{
            if(ticket!=generation || controller!=null)return;
            generation++;
            disconnect();
            connect(services,index+1,cmd,label,status);
        };
        MediaBrowser.ConnectionCallback cb=new MediaBrowser.ConnectionCallback(){
            @Override public void onConnected(){
                if(ticket!=generation || controller!=null)return;
                main.removeCallbacks(next);
                try{
                    MediaController c=new MediaController(context,browser.getSessionToken());
                    if(!target.pkg.equals(c.getPackageName())){next.run();return;}
                    controller=c;
                }catch(RuntimeException e){next.run();return;}
                dispatch(cmd,label,status);
            }
            @Override public void onConnectionFailed(){next.run();}
            @Override public void onConnectionSuspended(){
                if(ticket!=generation)return;
                if(controller==null)next.run();
                else {close();status.show("Conexão interrompida. Toque novamente para reconectar.");}
            }
        };
        try{
            browser=new MediaBrowser(context,services.get(index),cb,null);
            main.postDelayed(next,2500);
            browser.connect();
        }catch(RuntimeException e){main.removeCallbacks(next);next.run();}
    }

    private void completeDispatch(){
        Runnable finished=dispatchFinished;dispatchFinished=null;
        if(finished!=null)finished.run();
    }
    private boolean canDispatch(Status status){
        if(permitted==null || permitted.getAsBoolean())return true;
        completeDispatch();close();
        status.show("Pedido automático cancelado. Use Tocar se necessário.");
        return false;
    }

    private void dispatch(AutoCarMediaKeys.Command cmd,String label,Status status){
        if(!canDispatch(status))return;
        try{
            if(target==AutoCarPlayer.YOUTUBE && cmd==AutoCarMediaKeys.Command.PLAY){
                PlaybackState before=controller.getPlaybackState();
                if(browser!=null && (before==null||!YouTubePlayback.canResumeBrowser(before.getState()))){
                    // YouTube can expose an empty MediaBrowser even before any video is loaded.
                    fallback(cmd,label,status);
                    return;
                }
                if(before!=null&&!YouTubePlayback.needsPlay(before.getState())){
                    status.show(YouTubePlayback.feedback(before.getState()));
                    if(before.getState()!=PlaybackState.STATE_PLAYING)checkYouTube(status,0);
                    return;
                }
            }
            MediaController.TransportControls t=controller.getTransportControls();
            switch(cmd){
                case PLAY: t.play();break;
                case PAUSE: t.pause();break;
                case NEXT: t.skipToNext();break;
                case PREVIOUS: t.skipToPrevious();break;
            }
            if(target==AutoCarPlayer.YOUTUBE && cmd==AutoCarMediaKeys.Command.PLAY){
                status.show("YouTube • Verificando reprodução…");
                checkYouTube(status,0);
                return;
            }
            status.show(target.label+" • "+label+" enviado");
            if(cmd==AutoCarMediaKeys.Command.PLAY)main.postDelayed(()->{
                try{
                    PlaybackState s=controller.getPlaybackState();
                    if(s!=null && s.getState()==PlaybackState.STATE_PLAYING)
                        status.show(target.label+" • Reproduzindo");
                    else if(s!=null && s.getState()==PlaybackState.STATE_BUFFERING)
                        status.show(target.label+" • Carregando…");
                    else status.show(target.label+" não confirmou a reprodução. Confira a fila ou use o modo Android.");
                }catch(RuntimeException e){status.show("Não foi possível confirmar a reprodução.");}
            },1800);
        }catch(RuntimeException e){
            boolean youtubePlay=target==AutoCarPlayer.YOUTUBE && cmd==AutoCarMediaKeys.Command.PLAY;
            completeDispatch();close();
            if(youtubePlay&&!MediaSessionAccess.enabled(context))status.chooseYouTubeControl();
            else status.show("Comando recusado. Tente o modo Android.");
        }finally{completeDispatch();}
    }

    // Only read the state of the same session. Never replay, toggle, or route to another app on a delay.
    private void checkYouTube(Status status,int attempt){
        MediaController selected=controller;
        int ticket=generation;
        main.postDelayed(()->{
            if(ticket!=generation || selected!=controller || target!=AutoCarPlayer.YOUTUBE)return;
            try{
                PlaybackState playback=selected.getPlaybackState();
                int state=playback==null?PlaybackState.STATE_NONE:playback.getState();
                if(state!=PlaybackState.STATE_PLAYING && attempt<2){
                    if(!YouTubePlayback.needsPlay(state))status.show(YouTubePlayback.feedback(state));
                    checkYouTube(status,attempt+1);
                    return;
                }
                if(YouTubePlayback.needsPlay(state) && !MediaSessionAccess.enabled(context)){
                    status.chooseYouTubeControl();
                }else status.show(YouTubePlayback.feedback(state));
            }catch(RuntimeException gone){
                if(!MediaSessionAccess.enabled(context))status.chooseYouTubeControl();
                else status.show("Sessão encerrada. Abra o vídeo no YouTube.");
            }
        },attempt==0?450:1100);
    }

    private void fallback(AutoCarMediaKeys.Command cmd,String label,Status status){
        if(!canDispatch(status))return;
        // An exported receiver does not mean YouTube accepts a direct media broadcast.
        if(target==AutoCarPlayer.YOUTUBE){
            boolean enabled=MediaSessionAccess.enabled(context);
            completeDispatch();
            if(enabled){
                status.show("Sem sessão do YouTube. Inicie o vídeo no aplicativo e confira a reprodução em segundo plano.");
            }else if(cmd==AutoCarMediaKeys.Command.PLAY){
                status.chooseYouTubeControl();
            }else{
                status.show("Toque em Tocar para configurar o YouTube ou marque Modo Android.");
            }
            return;
        }
        try{
            Intent key=new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(target.pkg);
            for(ResolveInfo r:context.getPackageManager().queryBroadcastReceivers(key,0)){
                if(r.activityInfo==null || !r.activityInfo.exported || !r.activityInfo.enabled ||
                    !target.pkg.equals(r.activityInfo.packageName))continue;
                key.setComponent(new ComponentName(target.pkg,r.activityInfo.name));
                long down=android.os.SystemClock.uptimeMillis();
                AutoCarMediaKeys.send(cmd,(action,code)->context.sendBroadcast(new Intent(key)
                    .putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(down,android.os.SystemClock.uptimeMillis(),action,code,0))));
                status.show(target.label+" • "+label+" enviado sem confirmação. Se necessário, use o modo Android.");
                return;
            }
        }catch(RuntimeException ignored){
            // No verified direct command.
        }finally{completeDispatch();}
        status.show(target.label+" não liberou controle direto. Ative o modo Android e tente novamente.");
    }
}

