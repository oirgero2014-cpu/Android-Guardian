package org.androidguardian.app;

import android.app.AlertDialog;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** No private AVRCP APIs. Only send a mode advertised by the selected music session. */
final class PlaybackModes {
    private final CarMicActivity owner;
    private final UniversalBluetoothPanel panel;
    // PlaybackStateCompat flags and MediaSessionCompat wire format (AndroidX media).
    private static final long REPEAT=1L<<18, SHUFFLE=1L<<21;
    private static final String PREFIX="android.support.v4.media.session.action.";
    PlaybackModes(CarMicActivity owner,UniversalBluetoothPanel panel){this.owner=owner;this.panel=panel;}
    private List<MediaController> sessions(){
        List<MediaController> result=new ArrayList<>();
        try{
            for(MediaController c:owner.getSystemService(MediaSessionManager.class)
                    .getActiveSessions(MediaSessionAccess.component(owner))){
                PlaybackState state=c.getPlaybackState();
                if(state!=null&&(state.getState()==PlaybackState.STATE_PLAYING||state.getState()==PlaybackState.STATE_PAUSED))
                    result.add(c);
            }
        }catch(RuntimeException unavailable){result.clear();}
        return result;
    }
    void choose(boolean shuffle){
        if(!MediaSessionAccess.enabled(owner)){
            new AlertDialog.Builder(owner).setTitle(shuffle?"Aleatório":"Repetir")
                .setMessage("Para consultar os comandos do player, o Android solicita acesso às notificações. O Guardian usa a sessão de mídia e não salva mensagens. Depois de autorizar, toque novamente no controle.")
                .setNegativeButton("Cancelar",null)
                .setPositiveButton("Abrir ajustes",(d,i)->owner.openMediaSettings()).show();
            return;
        }
        List<MediaController> active=sessions();
        if(active.isEmpty()){panel.message("Inicie uma faixa em um player compatível.");return;}
        if(active.size()==1){options(active.get(0),shuffle);return;}
        String[] names=new String[active.size()];
        for(int i=0;i<names.length;i++)names[i]=active.get(i).getPackageName();
        new AlertDialog.Builder(owner).setTitle("Escolha o player").setItems(names,
            (d,i)->options(active.get(i),shuffle)).show();
    }
    private boolean matches(String label,boolean shuffle){
        String name=label.toLowerCase(Locale.ROOT);
        return shuffle?name.contains("shuffle")||name.contains("aleat"):
            name.contains("repeat")||name.contains("repet");
    }
    private void options(MediaController controller,boolean shuffle){
        try{
            PlaybackState state=controller.getPlaybackState();
            if(state==null){panel.message("Sessão encerrada.");return;}
            ArrayList<PlaybackState.CustomAction> offered=new ArrayList<>();
            ArrayList<String> titles=new ArrayList<>();
            for(PlaybackState.CustomAction a:state.getCustomActions()){
                if(matches(a.getName().toString(),shuffle)||matches(a.getAction(),shuffle)){
                    offered.add(a);titles.add(a.getName().toString());
                }
            }
            if(!offered.isEmpty()){
                new AlertDialog.Builder(owner).setTitle("Comandos do player")
                    .setItems(titles.toArray(new String[0]),(d,i)->send(controller,offered.get(i),shuffle,0)).show();
                return;
            }
            if((state.getActions()&(shuffle?SHUFFLE:REPEAT))==0){
                panel.message(shuffle?"O player não oferece modo aleatório.":"O player não oferece repetição.");
                return;
            }
            new AlertDialog.Builder(owner).setTitle(shuffle?"Aleatório":"Repetir")
                .setItems(shuffle?new String[]{"Desligar","Embaralhar fila"}:
                    new String[]{"Desligar","Repetir faixa","Repetir fila"},
                    (d,i)->send(controller,null,shuffle,i)).show();
        }catch(RuntimeException refused){panel.message("Controle de reprodução indisponível.");}
    }
    private void send(MediaController c,PlaybackState.CustomAction action,boolean shuffle,int value){
        try{
            for(MediaController current:sessions()){
                if(!current.getSessionToken().equals(c.getSessionToken()))continue;
                PlaybackState state=current.getPlaybackState();
                if(state==null)break;
                if(action!=null){
                    for(PlaybackState.CustomAction a:state.getCustomActions()){
                        if(!action.getAction().equals(a.getAction())||!action.getName().toString().contentEquals(a.getName()))continue;
                        current.getTransportControls().sendCustomAction(a,a.getExtras());
                        panel.message("Comando enviado ao player. Confira a fila.");return;
                    }
                }else if((state.getActions()&(shuffle?SHUFFLE:REPEAT))!=0){
                    String mode=shuffle?"SHUFFLE_MODE":"REPEAT_MODE";
                    Bundle args=new Bundle();args.putInt(PREFIX+"ARGUMENT_"+mode,value);
                    current.getTransportControls().sendCustomAction(PREFIX+"SET_"+mode,args);
                    panel.message("Comando enviado ao player. Confira a fila.");return;
                }
            }
            panel.message("A sessão mudou. Selecione o comando novamente.");
        }catch(RuntimeException refused){panel.message("O player recusou o comando.");}
    }
}
