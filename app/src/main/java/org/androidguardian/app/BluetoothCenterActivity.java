package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** Local, user-initiated Bluetooth discovery and pairing. No background scans or location storage. */
@android.annotation.SuppressLint("MissingPermission") // Runtime checks above each Bluetooth operation; permissions can be revoked.
public final class BluetoothCenterActivity extends Activity {
    private static final int PERMISSIONS=510, ENABLE=511;
    private static final int WHITE=0xfff4faff, SUB=0xffb9c9d7;
    private BluetoothAdapter adapter;
    private BluetoothProfile mediaProfile,callProfile;
    private boolean started,registered,profilesRequested,discoveryOwned,discoveredOnce;
    private int theme,accent,secondary;
    private String notice="";
    private BluetoothDevice pairingDevice;
    private final LinkedHashMap<String,BluetoothDevice> found=new LinkedHashMap<>();
    private TextView stateLine,deviceName,info,scanState;
    private Button power,authorize,scan,settings;
    private LinearLayout savedRows,availableRows;
    private GuardianCopy.Lang language;
    private String tr(String pt,String en,String es){return language.t(pt,en,es);}

    private boolean canConnect(){return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    private boolean canScan(){return checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED;}
    private boolean enabled(){
        try{return adapter!=null&&canConnect()&&adapter.isEnabled();}
        catch(RuntimeException e){return false;}
    }
    private int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        android.content.SharedPreferences prefs=getSharedPreferences("guardian_ui",MODE_PRIVATE);
        language=GuardianCopy.Lang.from(prefs.getString("language",null));
        theme=GuardianPanel.index(GuardianPanel.upgrade(prefs.getInt("appearance",GuardianPanel.FIRST)));
        accent=GuardianPanel.accent(theme);secondary=theme==2?0xff45eaff:accent;
        BluetoothManager manager=getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
        buildScreen();
        refresh();
    }
    private GradientDrawable surface(boolean bright,int radius){
        int base=GuardianPanel.base(theme);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{
            NxGlass.blend(base,accent,bright?.48f:.30f),base,
            NxGlass.blend(base,secondary,bright?.42f:.20f)});
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),NxGlass.blend(accent,secondary,.5f));
        return g;
    }
    private void key(Button button,int radius){
        button.setAllCaps(false);button.setTextColor(WHITE);
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),surface(true,radius),null));
        button.setMinHeight(dp(50));button.setPadding(dp(12),dp(10),dp(12),dp(10));
    }
    private LinearLayout stack(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        parent.addView(panel,-1,-2);return panel;
    }
    private LinearLayout card(LinearLayout parent){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14),dp(12),dp(14),dp(12));panel.setBackground(surface(false,20));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);
        parent.addView(panel,p);return panel;
    }
    private TextView label(LinearLayout parent,String message,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(message);t.setTextSize(sp);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(4),0,dp(4));parent.addView(t,-1,-2);return t;
    }
    private Button action(LinearLayout parent,String caption,Runnable callback){
        Button b=new Button(this);b.setText(caption);key(b,14);
        b.setOnClickListener(v->callback.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);
        parent.addView(b,p);return b;
    }
    private void buildScreen(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.setBackground(NxGlass.backdrop(theme));
        scroll.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14),dp(10),dp(14),dp(20));scroll.addView(body,-1,-2);
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setAllCaps(false);back.setText("‹   Android Guardian");back.setTextColor(accent);
        back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);back.setTextSize(16);back.setMinHeight(dp(48));
        back.setOnClickListener(v->finish());body.addView(back,-1,-2);
        LinearLayout header=card(body);
        TextView title=label(header,tr("Central Bluetooth","Bluetooth center","Centro Bluetooth"),25,WHITE,true);
        Drawable logo=symbol(accent);logo.setBounds(0,0,dp(42),dp(42));
        title.setGravity(Gravity.CENTER_VERTICAL);title.setCompoundDrawablesRelative(logo,null,null,null);
        title.setCompoundDrawablePadding(dp(10));
        stateLine=label(header,"",15,accent,true);
        stateLine.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        power=action(header,tr("Ativar Bluetooth","Turn on Bluetooth","Activar Bluetooth"),this::powerAction);
        authorize=action(header,tr("Autorizar dispositivos próximos","Allow nearby devices","Autorizar dispositivos cercanos"),this::requestNearby);
        info=label(header,"",13,SUB,false);

        LinearLayout device=card(body);
        label(device,tr("Nome do dispositivo","Device name","Nombre del dispositivo"),14,SUB,false);
        deviceName=label(device,"—",18,WHITE,true);
        settings=action(device,tr("Configurações Bluetooth do Android","Android Bluetooth settings","Ajustes Bluetooth de Android"),this::openSettings);

        LinearLayout saved=card(body);
        label(saved,tr("Dispositivos salvos","Saved devices","Dispositivos guardados"),17,accent,true);
        savedRows=stack(saved);
        LinearLayout available=card(body);
        label(available,tr("Dispositivos disponíveis","Available devices","Dispositivos disponibles"),17,accent,true);
        scan=action(available,tr("Recarregar · buscar dispositivos","Refresh · find devices","Actualizar · buscar dispositivos"),this::scanAction);
        scanState=label(available,"",13,SUB,false);
        scanState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        availableRows=stack(available);
        label(body,tr("A busca é feita apenas nesta tela. Para áudio de mídia e chamadas, use a conexão confirmada pelo Android.",
            "Discovery runs only on this screen. Media and call audio use the connection confirmed by Android.",
            "La búsqueda se realiza solo en esta pantalla. El audio multimedia y las llamadas usan la conexión confirmada por Android."),12,SUB,false);
        setContentView(scroll);
    }
    private void requestNearby(){
        if(adapter==null)return;
        ArrayList<String> permissions=new ArrayList<>();
        if(!canConnect())permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
        if(!canScan())permissions.add(Manifest.permission.BLUETOOTH_SCAN);
        if(!permissions.isEmpty())requestPermissions(permissions.toArray(new String[0]),PERMISSIONS);
        else refresh();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==PERMISSIONS){
            notice=canConnect()&&canScan()?"":tr("Permissões necessárias para listar ou buscar dispositivos.",
                "Permissions are needed to list or find devices.","Se necesitan permisos para listar o buscar dispositivos.");
            ensureProfiles();refresh();
        }
    }
    private void powerAction(){
        if(!canConnect()){requestNearby();return;}
        if(enabled()){openSettings();return;}
        try{startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),ENABLE);}
        catch(RuntimeException e){openSettings();}
    }
    private void openSettings(){
        stopOwnedDiscovery();
        try{startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}
        catch(RuntimeException e){Toast.makeText(this,tr("Configurações Bluetooth indisponíveis.","Bluetooth settings unavailable.","Ajustes Bluetooth no disponibles."),Toast.LENGTH_SHORT).show();}
    }
    private final BluetoothProfile.ServiceListener profiles=new BluetoothProfile.ServiceListener(){
        @Override public void onServiceConnected(int profile,BluetoothProfile proxy){
            if(!started||!enabled()){
                try{if(adapter!=null)adapter.closeProfileProxy(profile,proxy);}catch(RuntimeException ignored){}
                return;
            }
            if(profile==BluetoothProfile.A2DP)mediaProfile=proxy;
            if(profile==BluetoothProfile.HEADSET)callProfile=proxy;
            renderDevices();
        }
        @Override public void onServiceDisconnected(int profile){
            if(profile==BluetoothProfile.A2DP)mediaProfile=null;
            if(profile==BluetoothProfile.HEADSET)callProfile=null;
            if(started)renderDevices();
        }
    };
    private void ensureProfiles(){
        if(!started||!enabled()||profilesRequested)return;
        profilesRequested=true;
        try{adapter.getProfileProxy(this,profiles,BluetoothProfile.A2DP);}catch(RuntimeException ignored){}
        try{adapter.getProfileProxy(this,profiles,BluetoothProfile.HEADSET);}catch(RuntimeException ignored){}
    }
    private void closeProfiles(){
        if(adapter!=null){
            try{if(mediaProfile!=null)adapter.closeProfileProxy(BluetoothProfile.A2DP,mediaProfile);}catch(RuntimeException ignored){}
            try{if(callProfile!=null)adapter.closeProfileProxy(BluetoothProfile.HEADSET,callProfile);}catch(RuntimeException ignored){}
        }
        mediaProfile=callProfile=null;profilesRequested=false;
    }
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(!started)return;
            String event=intent.getAction();
            if(BluetoothDevice.ACTION_FOUND.equals(event)&&discoveryOwned&&canConnect()&&canScan()){
                BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE,BluetoothDevice.class);
                if(device!=null){
                    try{found.put(device.getAddress(),device);}catch(RuntimeException ignored){}
                    renderDevices();
                }
            }else if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(event)&&discoveryOwned){
                discoveryOwned=false;discoveredOnce=true;
                notice=tr("Busca concluída.","Search complete.","Búsqueda completada.");refresh();
            }else if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(event)){
                if(!enabled()){
                    discoveryOwned=false;discoveredOnce=false;found.clear();closeProfiles();
                }
                ensureProfiles();refresh();
            }else if(BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(event)){
                if(pairingDevice!=null&&canConnect()){
                    try{
                        int bond=pairingDevice.getBondState();
                        if(bond!=BluetoothDevice.BOND_BONDING){
                            notice=bond==BluetoothDevice.BOND_BONDED?tr("Dispositivo salvo. Toque nele para gerenciar a conexão.",
                                "Device saved. Tap it to manage the connection.","Dispositivo guardado. Tócalo para gestionar la conexión."):
                                tr("Pareamento não concluído.","Pairing not completed.","Emparejamiento no completado.");
                            pairingDevice=null;
                        }
                    }catch(RuntimeException ignored){}
                }
                refresh();
            }else if(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED.equals(event)
                    ||BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED.equals(event)){
                refresh();
            }
        }
    };
    @Override protected void onStart(){
        super.onStart();started=true;
        IntentFilter filter=new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        filter.addAction(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED);
        // Bluetooth broadcasts originate in the privileged Bluetooth process.
        // Re-query platform state instead of trusting suggested connection state from an Intent.
        try{registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);registered=true;}
        catch(RuntimeException e){registered=false;notice=tr("Atualização automática indisponível. Use as configurações do Android.",
            "Automatic updates unavailable. Use Android settings.","Actualización automática no disponible. Usa los ajustes de Android.");}
        ensureProfiles();
    }
    @Override protected void onResume(){super.onResume();ensureProfiles();refresh();}
    @Override protected void onStop(){
        started=false;stopOwnedDiscovery();closeProfiles();
        if(registered){unregisterReceiver(receiver);registered=false;}
        super.onStop();
    }
    private void scanAction(){
        if(!canConnect()||!canScan()){requestNearby();return;}
        if(!enabled()){powerAction();return;}
        if(discoveryOwned){stopOwnedDiscovery();refresh();return;}
        if(!registered){openSettings();return;}
        try{
            if(adapter.isDiscovering()){
                notice=tr("O Android já está buscando. Aguarde e tente novamente.",
                    "Android is already searching. Wait and try again.","Android ya está buscando. Espera e inténtalo de nuevo.");
            }else{
                found.clear();discoveredOnce=false;discoveryOwned=adapter.startDiscovery();
                notice=discoveryOwned?tr("Buscando dispositivos…","Searching for devices…","Buscando dispositivos…"):
                    tr("Busca indisponível. Tente novamente nas configurações do Android.","Search unavailable. Try Android settings.","Búsqueda no disponible. Prueba los ajustes de Android.");
            }
        }catch(RuntimeException e){notice=tr("O Android não autorizou a busca.","Android did not allow discovery.","Android no autorizó la búsqueda.");}
        refresh();
    }
    private void stopOwnedDiscovery(){
        if(!discoveryOwned)return;
        discoveryOwned=false;
        try{if(adapter!=null&&canScan())adapter.cancelDiscovery();}catch(RuntimeException ignored){}
        discoveredOnce=true;
        notice=tr("Busca interrompida.","Search stopped.","Búsqueda detenida.");
    }
    private void refresh(){
        if(stateLine==null)return;
        boolean supported=adapter!=null,connect=canConnect(),on=enabled();
        stateLine.setText(!supported?tr("Bluetooth indisponível neste aparelho","Bluetooth unavailable on this device","Bluetooth no disponible en este dispositivo"):
            !connect?tr("Aguardando autorização","Waiting for permission","Esperando autorización"):
            on?tr("Bluetooth ativado","Bluetooth is on","Bluetooth activado"):tr("Bluetooth desativado","Bluetooth is off","Bluetooth desactivado"));
        power.setVisibility(supported?View.VISIBLE:View.GONE);
        power.setText(on?tr("Gerenciar / desligar no Android","Manage / turn off in Android","Gestionar / apagar en Android"):
            tr("Ativar Bluetooth","Turn on Bluetooth","Activar Bluetooth"));
        authorize.setVisibility(supported&&(!connect||!canScan())?View.VISIBLE:View.GONE);
        info.setText(tr("O Guardian usa as permissões de dispositivos próximos, sem localização. Conexões e pareamento são controlados pelo Android.",
            "Guardian uses nearby device permissions, without location. Android controls connections and pairing.",
            "Guardian usa permisos de dispositivos cercanos, sin ubicación. Android controla las conexiones y el emparejamiento."));
        info.setVisibility(supported?View.VISIBLE:View.GONE);
        deviceName.setText(displayLocalName());
        settings.setEnabled(supported);scan.setEnabled(supported);
        scan.setText(discoveryOwned?tr("Parar busca","Stop search","Detener búsqueda"):
            tr("Recarregar · buscar dispositivos","Refresh · find devices","Actualizar · buscar dispositivos"));
        scanState.setText(notice);
        renderDevices();
    }
    private String displayLocalName(){
        try{if(adapter!=null&&canConnect()){
            String name=adapter.getName();if(name!=null&&!name.isBlank())return name;
        }}catch(RuntimeException ignored){}
        return "—";
    }
    private String nameOf(BluetoothDevice device){
        try{String name=device.getName();if(name!=null&&!name.isBlank())return name;}
        catch(RuntimeException ignored){}
        return tr("Dispositivo sem nome","Unnamed device","Dispositivo sin nombre");
    }
    private boolean connected(BluetoothProfile profile,BluetoothDevice device){
        try{return profile!=null&&profile.getConnectionState(device)==BluetoothProfile.STATE_CONNECTED;}
        catch(RuntimeException e){return false;}
    }
    private boolean carDevice(BluetoothDevice device){
        try{BluetoothClass kind=device.getBluetoothClass();
            return kind!=null&&kind.getDeviceClass()==BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO;
        }catch(RuntimeException e){return false;}
    }
    private void renderDevices(){
        if(savedRows==null)return;
        savedRows.removeAllViews();availableRows.removeAllViews();
        if(!canConnect()||!enabled()){
            String reason=!canConnect()?tr("Autorize a consulta de dispositivos.","Allow device access.","Autoriza la consulta de dispositivos."):
                tr("Ative o Bluetooth para ver os dispositivos.","Turn on Bluetooth to see devices.","Activa Bluetooth para ver los dispositivos.");
            label(savedRows,reason,14,SUB,false);label(availableRows,reason,14,SUB,false);return;
        }
        List<BluetoothDevice> paired=new ArrayList<>();
        try{paired.addAll(adapter.getBondedDevices());}
        catch(RuntimeException e){label(savedRows,tr("Não foi possível consultar a lista.","Could not read device list.","No se pudo consultar la lista."),14,SUB,false);}
        Comparator<BluetoothDevice> order=Comparator.comparing((BluetoothDevice d)->nameOf(d).toLowerCase(Locale.ROOT));
        paired.sort(order);
        if(paired.isEmpty()&&savedRows.getChildCount()==0)
            label(savedRows,tr("Nenhum dispositivo salvo.","No saved devices.","Ningún dispositivo guardado."),14,SUB,false);
        for(BluetoothDevice d:paired){
            boolean media=connected(mediaProfile,d),calls=connected(callProfile,d);
            String state=media&&calls?tr("Conectado · mídia e chamadas","Connected · media and calls","Conectado · multimedia y llamadas"):
                media?tr("Conectado · áudio de mídia","Connected · media audio","Conectado · audio multimedia"):
                calls?tr("Conectado · chamadas","Connected · calls","Conectado · llamadas"):
                tr("Salvo · gerenciar conexão","Saved · manage connection","Guardado · gestionar conexión");
            deviceRow(savedRows,d,state,this::openSettings);
        }
        List<BluetoothDevice> available=new ArrayList<>();
        for(BluetoothDevice d:found.values()){
            try{if(!paired.contains(d)&&d.getBondState()!=BluetoothDevice.BOND_BONDED)available.add(d);}
            catch(RuntimeException ignored){}
        }
        available.sort(order);
        for(BluetoothDevice d:available){
            boolean bonding=false;try{bonding=d.getBondState()==BluetoothDevice.BOND_BONDING;}catch(RuntimeException ignored){}
            deviceRow(availableRows,d,bonding?tr("Pareando…","Pairing…","Emparejando…"):
                tr("Toque para parear","Tap to pair","Toca para emparejar"),()->pair(d));
        }
        if(available.isEmpty())label(availableRows,discoveryOwned?tr("Aguardando resultados…","Waiting for results…","Esperando resultados…"):
            discoveredOnce?tr("Nenhum novo dispositivo encontrado.","No new devices found.","No se encontraron nuevos dispositivos."):
            tr("Toque em Recarregar para procurar.","Tap Refresh to search.","Toca Actualizar para buscar."),14,SUB,false);
    }
    private void deviceRow(LinearLayout parent,BluetoothDevice d,String subtitle,Runnable callback){
        Button b=new Button(this);key(b,15);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setTextSize(16);b.setMinHeight(dp(72));
        String name=nameOf(d);
        SpannableString description=new SpannableString(name+"\n"+subtitle);
        description.setSpan(new StyleSpan(Typeface.BOLD),0,name.length(),0);
        description.setSpan(new RelativeSizeSpan(.78f),name.length()+1,description.length(),0);
        description.setSpan(new ForegroundColorSpan(SUB),name.length()+1,description.length(),0);
        b.setText(description);
        boolean car=carDevice(d);
        Drawable icon=car?getDrawable(NxGlass.carArt(theme)):symbol(accent);
        if(icon!=null)icon.setBounds(0,0,dp(car?65:35),dp(35));
        GuardianGlyph arrow=new GuardianGlyph(GuardianGlyph.Kind.FORWARD,secondary);arrow.setBounds(0,0,dp(20),dp(20));
        b.setCompoundDrawablesRelative(icon,null,arrow,null);b.setCompoundDrawablePadding(dp(10));
        b.setOnClickListener(v->callback.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);
        parent.addView(b,p);
    }
    private void pair(BluetoothDevice device){
        if(!canConnect()){requestNearby();return;}
        if(!enabled()){powerAction();return;}
        try{
            if(device.getBondState()==BluetoothDevice.BOND_BONDED){openSettings();return;}
            if(device.getBondState()==BluetoothDevice.BOND_BONDING)return;
        }catch(RuntimeException e){return;}
        new AlertDialog.Builder(this)
            .setTitle(tr("Parear dispositivo","Pair device","Emparejar dispositivo"))
            .setMessage(nameOf(device)+"\n"+tr("Confirme o pareamento quando o Android solicitar. Para conectar o som, abra as configurações Bluetooth.",
                "Confirm pairing when Android asks. To connect audio, open Bluetooth settings.",
                "Confirma el emparejamiento cuando Android lo solicite. Para conectar el audio, abre los ajustes Bluetooth."))
            .setNegativeButton(tr("Cancelar","Cancel","Cancelar"),null)
            .setPositiveButton(tr("Parear","Pair","Emparejar"),(dialog,which)->{
                stopOwnedDiscovery();
                try{
                    if(device.createBond()){
                        pairingDevice=device;notice=tr("Aguardando confirmação do Android…","Waiting for Android confirmation…","Esperando confirmación de Android…");
                    }else notice=tr("Pareamento indisponível. Tente nas configurações.","Pairing unavailable. Try settings.","Emparejamiento no disponible. Prueba los ajustes.");
                }catch(RuntimeException e){notice=tr("O Android não autorizou o pareamento.","Android did not allow pairing.","Android no autorizó el emparejamiento.");}
                refresh();
            }).show();
    }
    /** Vector Bluetooth mark for the native Guardian buttons. */
    static Drawable symbol(int color){
        return new Drawable(){
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path path=new Path();
            {paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);}
            @Override public void draw(Canvas canvas){
                Rect b=getBounds();float size=Math.min(b.width(),b.height());if(size<=0)return;
                float unit=size/32f;
                canvas.save();canvas.translate(b.exactCenterX()-size/2,b.exactCenterY()-size/2);canvas.scale(unit,unit);
                paint.setStrokeWidth(2.5f);path.reset();
                path.moveTo(16,4);path.lineTo(24,11);path.lineTo(8,25);
                path.moveTo(16,4);path.lineTo(16,28);path.lineTo(24,21);path.lineTo(8,7);
                canvas.drawPath(path,paint);canvas.restore();
            }
            @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
            @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
    }
}
