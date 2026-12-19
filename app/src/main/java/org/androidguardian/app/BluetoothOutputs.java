package org.androidguardian.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.*;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A profile remembers a real Android media route, never a guessed device class. */
final class BluetoothOutputs {
    static final String[] LABELS={"Multimídia","Rádio automotivo","Som residencial","Caixa Bluetooth"};
    private final UniversalBluetoothPanel panel;
    private final CarMicActivity owner;
    private final SharedPreferences prefs;
    private final AudioManager audio;
    private final AudioAttributes music=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final OutputReturn reconnect=new OutputReturn();
    private MediaRouter2 router;
    private boolean visible;
    private int index;
    private long deadline;
    private String pending;
    private final MediaRouter2.RouteCallback routes=new MediaRouter2.RouteCallback(){
        @Override public void onRoutesUpdated(List<MediaRoute2Info> list){if(visible)refresh();}
    };
    private final MediaRouter2.TransferCallback transfers=new MediaRouter2.TransferCallback(){
        @Override public void onTransferFailure(MediaRoute2Info route){
            if(visible&&route.getId().equals(pending)){
                pending=null;
                panel.message("O Android recusou a transferência. Use a engrenagem para conectar.");
            }
        }
    };
    BluetoothOutputs(CarMicActivity owner,UniversalBluetoothPanel panel){
        this.owner=owner;this.panel=panel;
        prefs=owner.getSharedPreferences("universal_outputs",0);
        index=Math.max(0,Math.min(LABELS.length-1,prefs.getInt("profile",0)));
        audio=owner.getSystemService(AudioManager.class);
    }
    void start(){
        if(visible)return;
        visible=true;
        try{
            router=MediaRouter2.getInstance(owner);
            router.registerRouteCallback(owner.getMainExecutor(),routes,new RouteDiscoveryPreference.Builder(
                    Collections.singletonList(MediaRoute2Info.FEATURE_LIVE_AUDIO),false).build());
            router.registerTransferCallback(owner.getMainExecutor(),transfers);
        }catch(RuntimeException unavailable){
            unregister();
        }
        refresh();
    }
    private void unregister(){
        if(router!=null){
            try{router.unregisterRouteCallback(routes);}catch(RuntimeException ignored){}
            try{router.unregisterTransferCallback(transfers);}catch(RuntimeException ignored){}
            router=null;
        }
    }
    void stop(){visible=false;pending=null;reconnect.clear();unregister();}
    private String key(String kind){return kind+index;}
    private String saved(){return prefs.getString(key("id"),"");}
    private boolean enabled(){return !saved().isEmpty()&&prefs.getBoolean(key("auto"),false);}
    private static boolean bluetooth(int type){
        return type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||type==AudioDeviceInfo.TYPE_BLE_SPEAKER
            ||type==AudioDeviceInfo.TYPE_BLE_HEADSET;
    }
    private int outputType(MediaRoute2Info route){
        if(android.os.Build.VERSION.SDK_INT>=35)return route.getType();
        // On older phones accept only a uniquely matching Android audio output.
        // A generic "Default" route must never become a saved Bluetooth target.
        if(!route.isSystemRoute()||audio==null)return 0;
        int type=0;
        for(AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            if(d.getProductName()==null||!route.getName().toString().contentEquals(d.getProductName()))continue;
            if(type!=0||!bluetooth(d.getType()))return 0;
            type=d.getType();
        }
        return type;
    }
    private List<MediaRoute2Info> available(boolean selected){
        List<MediaRoute2Info> devices=new ArrayList<>();
        if(router!=null)try{
            MediaRouter2.RoutingController control=router.getSystemController();
            List<MediaRoute2Info> active=control.getSelectedRoutes();
            List<MediaRoute2Info> candidates=active;
            if(!selected)candidates=android.os.Build.VERSION.SDK_INT>=35
                ?control.getTransferableRoutes():router.getRoutes();
            for(MediaRoute2Info r:candidates){
                if(!selected&&match(active,r.getId())!=null)continue;
                if(bluetooth(outputType(r)))devices.add(r);
            }
        }catch(RuntimeException ignored){}
        return devices;
    }
    private MediaRoute2Info match(List<MediaRoute2Info> list,String id){
        for(MediaRoute2Info r:list)if(id.equals(r.getId()))return r;
        return null;
    }
    void refresh(){
        if(!visible)return;
        String id=saved();
        List<MediaRoute2Info> current=available(true);
        boolean selected=match(current,id)!=null;
        MediaRoute2Info candidate=match(available(false),id);
        boolean present=false,speaker=false;
        String name=LABELS[index]+(index==0?" Universal":"");
        String status="Sem saída Bluetooth", detail="Verificar saída";
        try{
            if(router!=null)present=match(router.getRoutes(),id)!=null;
            List<AudioDeviceInfo> outputs=audio.getAudioDevicesForAttributes(music);
            speaker=outputs.size()==1&&outputs.get(0).getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
            if(!current.isEmpty()){
                MediaRoute2Info r=current.get(0);
                name=r.getName().toString();
                status="Saída Bluetooth";
                detail=outputType(r)==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP?"A2DP":"LE Audio";
            }else if(speaker)detail="Alto-falante";
            else if(!outputs.isEmpty())detail="Outra saída";
            for(AudioDeviceInfo d:outputs){
                if(!bluetooth(d.getType()))continue;
                if(current.isEmpty()&&d.getProductName()!=null)name=d.getProductName().toString();
                status="Saída Bluetooth";
                for(AudioDeviceInfo connected:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
                    if(connected.getId()==d.getId()&&connected.getType()==d.getType()){
                        status="Conectado";
                        break;
                    }
                }
                detail=d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP?"A2DP":"LE Audio";
                break;
            }
            if(audio.isMusicActive())detail+="  •  Mídia ativa";
        }catch(RuntimeException unavailable){status="Consultar saída";speaker=false;}
        if(pending!=null){
            if(match(current,pending)!=null){
                pending=null;panel.message("Saída selecionada pelo Android.");
            }else if(SystemClock.elapsedRealtime()>=deadline){
                pending=null;panel.message("Sem confirmação. Confira a conexão na engrenagem.");
            }
        }
        if(reconnect.request(enabled(),selected,present||candidate!=null,candidate!=null,
                speaker&&current.isEmpty()&&pending==null))transfer(candidate);
        panel.output(index,name,status,detail,enabled());
    }
    private void transfer(MediaRoute2Info route){
        if(!visible||router==null||route==null)return;
        try{
            owner.beforeOutputChange();
            pending=route.getId();deadline=SystemClock.elapsedRealtime()+8500;
            router.transferTo(route);
            panel.message("Transferência solicitada. Aguardando o Android…");
        }catch(RuntimeException denied){pending=null;panel.message("Transferência indisponível. Use a engrenagem.");}
    }
    private void remember(MediaRoute2Info route,boolean auto){
        prefs.edit().putString(key("id"),route.getId()).putBoolean(key("auto"),auto).apply();
        reconnect.clear();refresh();
    }
    void automatic(){
        if(enabled()){
            prefs.edit().putBoolean(key("auto"),false).apply();
            reconnect.clear();refresh();panel.message("Reconexão automática desligada.");
            return;
        }
        List<MediaRoute2Info> selected=available(true);
        if(selected.size()!=1){
            panel.message("Selecione uma saída Bluetooth que o Android permita controlar.");
            choose(index);return;
        }
        MediaRoute2Info device=selected.get(0);
        int target=index;
        new AlertDialog.Builder(owner).setTitle("Reconexão automática")
            .setMessage("Salvar "+device.getName()+" em "+LABELS[index]+"? Com o painel aberto, se a saída desaparecer e voltar a ficar disponível, o Guardian tentará selecioná-la uma vez. O Android cuida da conexão Bluetooth.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Salvar e ativar",(d,w)->{
                if(visible&&index==target&&match(available(true),device.getId())!=null){
                    remember(device,true);panel.message("Reconexão ativada para "+device.getName()+".");
                }else panel.message("A saída mudou. Selecione o aparelho novamente.");
            }).show();
    }
    void choose(int profile){
        index=profile;
        prefs.edit().putInt("profile",index).apply();
        reconnect.clear();refresh();
        List<MediaRoute2Info> selected=available(true);
        List<MediaRoute2Info> devices=new ArrayList<>(selected);
        devices.addAll(available(false));
        ArrayList<String> labels=new ArrayList<>();
        for(MediaRoute2Info device:devices)labels.add(device.getName()
            +(device.getId().equals(saved())?"  ·  salvo":"")+(selected.contains(device)?"  ·  em uso":""));
        int system=labels.size();
        labels.add("Escolher saída no Android");
        labels.add("Buscar ou parear dispositivos");
        if(!saved().isEmpty())labels.add("Esquecer saída deste perfil");
        new AlertDialog.Builder(owner).setTitle(LABELS[index]+" · saída de áudio")
            .setItems(labels.toArray(new String[0]),(dialog,which)->{
                if(!visible||profile!=index)return;
                if(which<system){
                    MediaRoute2Info device=devices.get(which);
                    boolean current=match(available(true),device.getId())!=null;
                    MediaRoute2Info target=match(available(false),device.getId());
                    if(!current&&target==null){panel.message("Saída indisponível. Confira o Bluetooth.");return;}
                    remember(device,device.getId().equals(saved())&&enabled());
                    if(current)panel.message("Saída deste perfil salva no aparelho.");
                    else transfer(target);
                }else if(which==system)systemPicker();
                else if(which==system+1)panel.discovery();
                else{
                    prefs.edit().remove(key("id")).remove(key("auto")).apply();
                    reconnect.clear();refresh();panel.message("Preferência deste perfil removida.");
                }
            }).setNegativeButton("Fechar",null).show();
    }
    private void systemPicker(){
        try{if(android.os.Build.VERSION.SDK_INT>=34&&router!=null&&router.showSystemOutputSwitcher())return;}
        catch(RuntimeException ignored){}
        try{owner.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}
        catch(RuntimeException unavailable){panel.discovery();}
    }
}
