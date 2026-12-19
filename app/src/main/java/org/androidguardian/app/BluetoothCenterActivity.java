package org.androidguardian.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothLeAudio;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
    private static final int PERMISSIONS=510, ENABLE=511, SCAN_PERMISSIONS=512, SCAN_ENABLE=513;
    private boolean resumed,continueSearch;
    private android.widget.ImageButton scanOrb;
    private static final int WHITE=0xfff4faff, SUB=0xffb9c9d7;
    private BluetoothAdapter adapter;
    private BluetoothProfile mediaProfile,callProfile,leProfile;
    private boolean started,registered,profilesRequested,discoveryOwned,discoveredOnce;
    private int theme,accent,secondary;
    private SharedPreferences prefs;
    private ScrollView screen;
    private LinearLayout appearance;
    private android.widget.ImageButton gear;
    private boolean appearanceOpen;
    private String notice="";
    private BluetoothDevice pairingDevice;
    private final java.util.HashMap<BluetoothDevice,Short> strength=new java.util.HashMap<>();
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
        appearanceOpen=saved!=null&&saved.getBoolean("appearanceOpen");
        prefs=getSharedPreferences("guardian_ui",MODE_PRIVATE);
        language=GuardianCopy.Lang.from(prefs.getString("language",null));
        setThemeColors(BluetoothPanelStyle.resolve(prefs.getInt(BluetoothPanelStyle.KEY,-1),
            prefs.getInt("appearance",GuardianPanel.FIRST)));
        BluetoothManager manager=getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
        buildScreen();
        refresh();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putBoolean("appearanceOpen",appearanceOpen);
        super.onSaveInstanceState(out);
    }
    private void setThemeColors(int selected){
        theme=selected;accent=GuardianPanel.accent(theme);secondary=BluetoothPanelStyle.secondary(theme);
    }
    private Drawable surface(int style,boolean bright,int radius){
        return BluetoothLiquidGlass.surface(this,style,bright,false,radius);
    }
    private Drawable surface(boolean bright,int radius){return surface(theme,bright,radius);}
    private void chooseAppearance(int selected){
        // Rebuild only the controls. Keep adapter, profile proxies, search and pairing state alive.
        prefs.edit().putInt(BluetoothPanelStyle.KEY,GuardianPanel.preference(selected)).apply();
        if(selected==theme)return;
        int previousScroll=screen==null?0:screen.getScrollY();
        setThemeColors(selected);
        buildScreen();
        refresh();
        ScrollView current=screen;
        current.post(()->{if(screen==current)current.scrollTo(0,previousScroll);});
    }

    private Drawable preview(int style,boolean active){
        Drawable frame=BluetoothLiquidGlass.surface(this,style,true,active,13);
        Drawable car=getDrawable(NxGlass.carArt(style));
        int light=BluetoothPanelStyle.secondary(style);
        return new Drawable(){
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path shape=new Path();
            final RectF area=new RectF();
            @Override protected void onBoundsChange(Rect b){
                frame.setBounds(b);
                if(car!=null){
                    int width=Math.max(1,b.width()-dp(12)),height=Math.round(width*104f/214f);
                    int left=b.left+(b.width()-width)/2,mid=b.top+b.height()/2;
                    car.setBounds(left,mid-height/2,left+width,mid+(height+1)/2);
                }
            }
            @Override public void draw(Canvas canvas){
                Rect b=getBounds();frame.draw(canvas);
                if(b.width()<dp(20)||b.height()<dp(20))return;
                canvas.save();area.set(b);area.inset(dp(4),dp(4));
                shape.reset();shape.addRoundRect(area,dp(10),dp(10),Path.Direction.CW);canvas.clipPath(shape);
                if(car!=null)car.draw(canvas);
                // Reflected diagonal light across the vehicle tile.
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(area.left,area.top,area.right,area.bottom,
                    new int[]{0x26ffffff,0x00ffffff,0x19ddf4ff},null,Shader.TileMode.CLAMP));
                canvas.drawRoundRect(area,dp(10),dp(10),paint);paint.setShader(null);
                if(active){
                    float x=b.right-dp(12),y=b.top+dp(12);
                    paint.setColor(0xda081a2c);
                    canvas.drawCircle(x,y,dp(9),paint);
                    paint.setColor(light);
                    paint.setStrokeWidth(dp(2));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    canvas.drawLine(x-dp(4),y,x-dp(1),y+dp(3),paint);
                    canvas.drawLine(x-dp(1),y+dp(3),x+dp(5),y-dp(3),paint);
                }
                canvas.restore();
            }
            @Override public void setAlpha(int alpha){frame.setAlpha(alpha);if(car!=null)car.setAlpha(alpha);invalidateSelf();}
            @Override public void setColorFilter(ColorFilter filter){frame.setColorFilter(filter);if(car!=null)car.setColorFilter(filter);invalidateSelf();}
            @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        };
    }
    private void showAppearance(boolean open){
        appearanceOpen=open;
        appearance.setVisibility(open?View.VISIBLE:View.GONE);
        gear.setSelected(open);
        gear.setStateDescription(open?tr("Aberta","Open","Abierta"):tr("Fechada","Closed","Cerrada"));
        if(open){
            LinearLayout panel=appearance;
            panel.post(()->{
                if(panel==appearance&&appearanceOpen)
                    panel.requestRectangleOnScreen(new Rect(0,0,panel.getWidth(),panel.getHeight()));
            });
        }
    }
    private void addAppearanceChooser(LinearLayout body){
        appearance=card(body);
        LinearLayout heading=new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        appearance.addView(heading,-1,-2);
        TextView title=label(heading,tr("Aparência da Central","Center appearance","Apariencia del centro"),17,WHITE,true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        title.setAccessibilityHeading(true);
        Button close=new Button(this,null,android.R.attr.borderlessButtonStyle);
        close.setText("×");close.setTextSize(23);close.setTextColor(WHITE);
        close.setMinWidth(0);close.setMinHeight(0);close.setPadding(0,0,0,0);
        close.setContentDescription(tr("Fechar aparência","Close appearance","Cerrar apariencia"));
        close.setOnClickListener(v->{showAppearance(false);gear.requestFocus();});
        heading.addView(close,dp(48),dp(48));
        boolean vertical=getResources().getConfiguration().screenWidthDp<325
            ||getResources().getConfiguration().fontScale>1.2f;
        RadioGroup choices=new RadioGroup(this);choices.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        choices.setGravity(Gravity.CENTER_VERTICAL);
        appearance.addView(choices,-1,-2);
        int checkedId=View.NO_ID;
        for(int style:BluetoothPanelStyle.ORDER){
            boolean active=style==theme;
            RadioButton button=new RadioButton(this);
            button.setId(View.generateViewId());button.setTag(style);
            button.setButtonDrawable((Drawable)null);
            button.setAllCaps(false);button.setTextSize(12);button.setTextColor(WHITE);
            button.setGravity(vertical?Gravity.START|Gravity.CENTER_VERTICAL:Gravity.CENTER);
            button.setMinHeight(dp(vertical?96:130));
            button.setMinimumWidth(0);button.setMinWidth(0);
            if(!vertical)button.setMinLines(2);
            // Names stay readable on narrow screens; radio semantics expose selection to TalkBack.
            button.setText(style==0?"Esmeralda NX 2027":GuardianPanel.NAMES[style]);
            button.setTextColor(active?BluetoothPanelStyle.secondary(style):SUB);
            button.setContentDescription(button.getText());
            button.setBackgroundTintList(null);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x30ffffff),null,surface(style,false,13)));
            button.setPadding(dp(2),dp(4),dp(2),dp(4));
            int availableWidth=vertical?dp(120):dp(Math.max(60,Math.min(118,
                (getResources().getConfiguration().screenWidthDp-90)/3)));
            Drawable example=preview(style,active);example.setBounds(0,0,availableWidth,vertical?dp(85):availableWidth);
            if(vertical)button.setCompoundDrawablesRelative(example,null,null,null);
            else button.setCompoundDrawables(null,example,null,null);
            button.setCompoundDrawablePadding(dp(vertical?12:5));
            // Tapping the already active inherited style also makes the choice explicit.
            button.setOnClickListener(v->{if(style==theme)chooseAppearance(style);});
            RadioGroup.LayoutParams params=vertical?new RadioGroup.LayoutParams(-1,-2):new RadioGroup.LayoutParams(0,-2,1f);
            params.setMargins(dp(2),dp(5),dp(2),dp(5));
            choices.addView(button,params);
            if(active)checkedId=button.getId();
        }
        showAppearance(appearanceOpen);
        choices.check(checkedId);
        choices.setOnCheckedChangeListener((group,id)->{
            View selected=group.findViewById(id);
            if(selected!=null&&selected.getTag() instanceof Integer)chooseAppearance((Integer)selected.getTag());
        });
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
        panel.setPadding(dp(10),dp(9),dp(10),dp(9));panel.setBackground(surface(false,17));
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
    private Button heroAction(LinearLayout row,String caption,Runnable callback,Drawable icon,boolean vertical){
        Button b=new Button(this);b.setText(caption);b.setTextSize(13);key(b,28);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(54));b.setPadding(dp(8),dp(8),dp(8),dp(8));
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.CENTER_HORIZONTAL);
        icon.setBounds(0,0,dp(22),dp(22));b.setCompoundDrawablesRelative(icon,null,null,null);b.setCompoundDrawablePadding(dp(5));
        b.setOnClickListener(v->callback.run());
        LinearLayout.LayoutParams p=vertical?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(dp(3),dp(6),dp(3),dp(2));row.addView(b,p);return b;
    }
    private void controlIcon(Button button,GuardianGlyph.Kind kind){
        Drawable icon=new GuardianGlyph(kind,secondary);icon.setBounds(0,0,dp(20),dp(20));
        button.setCompoundDrawablesRelative(icon,null,null,null);button.setCompoundDrawablePadding(dp(7));
    }
    private void buildScreen(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        screen=scroll;
        scroll.setBackground(BluetoothLiquidGlass.backdrop(theme));
        scroll.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12),dp(7),dp(12),dp(18));scroll.addView(body,-1,-2);
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setAllCaps(false);back.setText("‹   Android Guardian");back.setTextColor(accent);
        back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);back.setTextSize(15);back.setMinHeight(dp(44));
        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);body.addView(top,-1,-2);
        back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(0,-2,1));
        gear=new android.widget.ImageButton(this);
        gear.setImageDrawable(new GuardianGlyph(GuardianGlyph.Kind.NX_GEAR,secondary));
        gear.setScaleType(ImageView.ScaleType.FIT_XY);
        gear.setBackgroundTintList(null);
        gear.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),surface(false,24),null));
        gear.setPadding(dp(11),dp(11),dp(11),dp(11));
        gear.setContentDescription(tr("Aparência da Central","Center appearance","Apariencia del centro"));
        gear.setTooltipText(gear.getContentDescription());
        gear.setOnClickListener(v->showAppearance(!appearanceOpen));
        top.addView(gear,dp(48),dp(48));
        LinearLayout header=stack(body);header.setPadding(dp(6),dp(3),dp(6),dp(5));
        boolean narrow=getResources().getConfiguration().screenWidthDp<340||getResources().getConfiguration().fontScale>1.25f;
        LinearLayout hero=new LinearLayout(this);hero.setGravity(Gravity.CENTER_VERTICAL);header.addView(hero,-1,-2);
        LinearLayout titleColumn=new LinearLayout(this);titleColumn.setOrientation(LinearLayout.VERTICAL);
        hero.addView(titleColumn,new LinearLayout.LayoutParams(0,-2,1));
        TextView edition=label(titleColumn,theme==0?"ESMERALDA NX 2027":GuardianPanel.NAMES[theme],12,secondary,true);
        edition.setLetterSpacing(.08f);
        TextView title=label(titleColumn,tr("Bluetooth\nUniversal","Universal\nBluetooth","Bluetooth\nUniversal"),narrow?22:28,accent,true);
        title.setAccessibilityHeading(true);
        title.setLineSpacing(0,1.0f);
        title.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(b>t){title.getPaint().setShader(new LinearGradient(0,0,0,b-t,
                new int[]{0xffd6f9ff,accent,secondary},null,Shader.TileMode.CLAMP));title.invalidate();}
        });
        scanOrb=new android.widget.ImageButton(this);
        scanOrb.setBackground(null);scanOrb.setPadding(0,0,0,0);
        scanOrb.setScaleType(ImageView.ScaleType.FIT_CENTER);
        scanOrb.setImageDrawable(BluetoothLiquidGlass.orb(theme));
        GradientDrawable mask=new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);mask.setColor(WHITE);
        scanOrb.setForeground(new RippleDrawable(ColorStateList.valueOf(0x46ffffff),null,mask));
        scanOrb.setOnClickListener(v->scanAction());
        hero.addView(scanOrb,new LinearLayout.LayoutParams(dp(narrow?84:120),dp(narrow?84:120)));
        stateLine=label(header,"",14,SUB,false);
        stateLine.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);header.addView(controls,-1,-2);
        power=heroAction(controls,tr("Ativar Bluetooth","Turn on Bluetooth","Activar Bluetooth"),this::powerAction,symbol(accent),narrow);
        authorize=heroAction(controls,tr("Autorizar dispositivos próximos","Allow nearby devices","Autorizar dispositivos cercanos"),this::requestNearby,
            new GuardianGlyph(GuardianGlyph.Kind.NX_SHIELD,secondary),narrow);
        addAppearanceChooser(body);
        LinearLayout.LayoutParams routeParams=new LinearLayout.LayoutParams(-1,-2);
        routeParams.topMargin=dp(10);
        body.addView(new MediaRoutePanel(this,language,theme),routeParams);

        LinearLayout device=card(body);
        label(device,tr("Nome do dispositivo","Device name","Nombre del dispositivo"),17,WHITE,true);
        deviceName=label(device,"—",16,WHITE,true);
        deviceName.setPadding(dp(10),dp(10),dp(10),dp(10));deviceName.setBackground(surface(false,9));
        Drawable nearby=symbol(secondary);nearby.setBounds(0,0,dp(22),dp(22));
        deviceName.setCompoundDrawablesRelative(null,null,nearby,null);deviceName.setCompoundDrawablePadding(dp(8));
        settings=action(device,tr("Configurações Bluetooth do Android","Android Bluetooth settings","Ajustes Bluetooth de Android"),this::openSettings);
        controlIcon(settings,GuardianGlyph.Kind.NX_GEAR);

        LinearLayout saved=card(body);
        label(saved,tr("Dispositivos salvos","Saved devices","Dispositivos guardados"),17,WHITE,true);
        savedRows=stack(saved);
        LinearLayout available=card(body);
        label(available,tr("Dispositivos disponíveis","Available devices","Dispositivos disponibles"),17,WHITE,true);
        availableRows=stack(available);
        scanState=label(available,"",13,SUB,false);
        scanState.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        scan=action(available,tr("Recarregar · buscar dispositivos","Refresh · find devices","Actualizar · buscar dispositivos"),this::scanAction);
        controlIcon(scan,GuardianGlyph.Kind.REFRESH);
        info=label(body,"",12,SUB,false);
        label(body,tr("A busca é feita apenas nesta tela. Para áudio de mídia e chamadas, use a conexão confirmada pelo Android.",
            "Discovery runs only on this screen. Media and call audio use the connection confirmed by Android.",
            "La búsqueda se realiza solo en esta pantalla. El audio multimedia y las llamadas usan la conexión confirmada por Android."),12,SUB,false);
        setContentView(scroll);
    }
    private void requestNearby(){requestNearby(PERMISSIONS);}
    private void requestNearby(int code){
        if(adapter==null)return;
        ArrayList<String> permissions=new ArrayList<>();
        if(!canConnect())permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
        if(!canScan())permissions.add(Manifest.permission.BLUETOOTH_SCAN);
        if(!permissions.isEmpty())requestPermissions(permissions.toArray(new String[0]),code);
        else refresh();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==PERMISSIONS||request==SCAN_PERMISSIONS){
            continueSearch=request==SCAN_PERMISSIONS&&results.length>0&&canConnect()&&canScan();
            notice=canConnect()&&canScan()?"":tr("Permissões necessárias para listar ou buscar dispositivos.",
                "Permissions are needed to list or find devices.","Se necesitan permisos para listar o buscar dispositivos.");
            ensureProfiles();refresh();
            resumeSearchIfRequested();
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==SCAN_ENABLE){
            continueSearch=result==RESULT_OK&&enabled()&&canScan();
            resumeSearchIfRequested();
        }
    }
    // Only a tap on a search control can continue into discovery after a system dialog.
    private void resumeSearchIfRequested(){
        if(!continueSearch||!resumed||!started||isFinishing()||isDestroyed())return;
        continueSearch=false;
        if(!discoveryOwned&&canConnect()&&canScan())scanAction();
    }
    private void powerAction(){
        if(!canConnect()){requestNearby();return;}
        if(enabled()){openSettings();return;}
        requestEnable(ENABLE);
    }
    private void requestEnable(int code){
        try{startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),code);}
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
            if(profile==BluetoothProfile.LE_AUDIO)leProfile=proxy;
            renderDevices();
        }
        @Override public void onServiceDisconnected(int profile){
            if(profile==BluetoothProfile.A2DP)mediaProfile=null;
            if(profile==BluetoothProfile.HEADSET)callProfile=null;
            if(profile==BluetoothProfile.LE_AUDIO)leProfile=null;
            if(started)renderDevices();
        }
    };
    private void ensureProfiles(){
        if(!started||!enabled()||profilesRequested)return;
        profilesRequested=true;
        try{adapter.getProfileProxy(this,profiles,BluetoothProfile.A2DP);}catch(RuntimeException ignored){}
        try{adapter.getProfileProxy(this,profiles,BluetoothProfile.LE_AUDIO);}catch(RuntimeException ignored){}
        try{adapter.getProfileProxy(this,profiles,BluetoothProfile.HEADSET);}catch(RuntimeException ignored){}
    }
    private void closeProfiles(){
        if(adapter!=null){
            try{if(mediaProfile!=null)adapter.closeProfileProxy(BluetoothProfile.A2DP,mediaProfile);}catch(RuntimeException ignored){}
            try{if(leProfile!=null)adapter.closeProfileProxy(BluetoothProfile.LE_AUDIO,leProfile);}catch(RuntimeException ignored){}
            try{if(callProfile!=null)adapter.closeProfileProxy(BluetoothProfile.HEADSET,callProfile);}catch(RuntimeException ignored){}
        }
        mediaProfile=callProfile=leProfile=null;profilesRequested=false;
    }
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(!started)return;
            String event=intent.getAction();
            if(BluetoothDevice.ACTION_FOUND.equals(event)&&discoveryOwned&&canConnect()&&canScan()){
                BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE,BluetoothDevice.class);
                if(device!=null){
                    try{
                        found.put(device.getAddress(),device);
                        short dbm=intent.getShortExtra(BluetoothDevice.EXTRA_RSSI,Short.MIN_VALUE);
                        if(dbm!=Short.MIN_VALUE)strength.put(device,dbm);
                    }catch(RuntimeException ignored){}
                    renderDevices();
                }
            }else if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(event)&&discoveryOwned){
                discoveryOwned=false;discoveredOnce=true;
                notice=tr("Busca concluída.","Search complete.","Búsqueda completada.");refresh();
            }else if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(event)){
                if(!enabled()){
                    discoveryOwned=false;discoveredOnce=false;found.clear();strength.clear();closeProfiles();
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
                    ||BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED.equals(event)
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
        filter.addAction(BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED);
        // Bluetooth broadcasts originate in the privileged Bluetooth process.
        // Re-query platform state instead of trusting suggested connection state from an Intent.
        try{registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);registered=true;}
        catch(RuntimeException e){registered=false;notice=tr("Atualização automática indisponível. Use as configurações do Android.",
            "Automatic updates unavailable. Use Android settings.","Actualización automática no disponible. Usa los ajustes de Android.");}
        ensureProfiles();
    }
    @Override protected void onResume(){
        super.onResume();resumed=true;ensureProfiles();refresh();resumeSearchIfRequested();
    }
    @Override protected void onPause(){resumed=false;super.onPause();}
    @Override protected void onStop(){
        started=false;continueSearch=false;stopOwnedDiscovery();closeProfiles();
        if(registered){unregisterReceiver(receiver);registered=false;}
        super.onStop();
    }
    private void scanAction(){
        if(!started||adapter==null)return;
        if(discoveryOwned){stopOwnedDiscovery();refresh();return;}
        if(!canConnect()||!canScan()){requestNearby(SCAN_PERMISSIONS);return;}
        if(!enabled()){requestEnable(SCAN_ENABLE);return;}
        if(!registered){openSettings();return;}
        try{
            if(adapter.isDiscovering()){
                notice=tr("O Android já está buscando. Aguarde e tente novamente.",
                    "Android is already searching. Wait and try again.","Android ya está buscando. Espera e inténtalo de nuevo.");
            }else{
                found.clear();strength.clear();discoveredOnce=false;discoveryOwned=adapter.startDiscovery();
                notice=discoveryOwned?tr("Buscando dispositivos…","Searching for devices…","Buscando dispositivos…"):
                    tr("Busca indisponível. Tente novamente nas configurações do Android.","Search unavailable. Try Android settings.","Búsqueda no disponible. Prueba los ajustes de Android.");
            }
        }catch(RuntimeException e){notice=tr("O Android não autorizou a busca.","Android did not allow discovery.","Android no autorizó la búsqueda.");}
        refresh();
        if(!discoveryOwned)Toast.makeText(this,notice,Toast.LENGTH_SHORT).show();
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
            discoveryOwned?tr("Buscando dispositivos…","Searching for devices…","Buscando dispositivos…"):
            on?tr("Bluetooth ativado","Bluetooth is on","Bluetooth activado"):tr("Bluetooth desativado","Bluetooth is off","Bluetooth desactivado"));
        GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
        dot.setColor(connect&&on?secondary:NxGlass.blend(secondary,0xff10222f,.45f));
        dot.setBounds(0,0,dp(9),dp(9));stateLine.setCompoundDrawablesRelative(dot,null,null,null);stateLine.setCompoundDrawablePadding(dp(7));
        power.setVisibility(supported?View.VISIBLE:View.GONE);
        power.setText(on?tr("Gerenciar / desligar no Android","Manage / turn off in Android","Gestionar / apagar en Android"):
            tr("Ativar Bluetooth","Turn on Bluetooth","Activar Bluetooth"));
        authorize.setVisibility(supported&&(!connect||!canScan())?View.VISIBLE:View.GONE);
        info.setText(tr("O Guardian usa as permissões de dispositivos próximos, sem localização. Conexões e pareamento são controlados pelo Android.",
            "Guardian uses nearby device permissions, without location. Android controls connections and pairing.",
            "Guardian usa permisos de dispositivos cercanos, sin ubicación. Android controla las conexiones y el emparejamiento."));
        info.setVisibility(supported?View.VISIBLE:View.GONE);
        deviceName.setText(displayLocalName());
        settings.setEnabled(supported);scan.setEnabled(supported);scanOrb.setEnabled(supported);
        String stop=tr("Parar busca","Stop search","Detener búsqueda");
        String action=discoveryOwned?stop:tr("Buscar dispositivos Bluetooth","Find Bluetooth devices","Buscar dispositivos Bluetooth");
        scanOrb.setContentDescription(action);
        scanOrb.setTooltipText(action);
        scanOrb.setAlpha(supported?1f:.55f);
        scan.setText(discoveryOwned?stop:
            tr("Recarregar · buscar dispositivos","Refresh · find devices","Actualizar · buscar dispositivos"));
        scanState.setText(notice);scanState.setVisibility(notice.isEmpty()?View.GONE:View.VISIBLE);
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
            if(kind!=null&&kind.getDeviceClass()==BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO)return true;
        }catch(RuntimeException ignored){}
        return BluetoothPanelStyle.looksLikeCar(nameOf(device));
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
            if(connected(leProfile,d))state=(media||calls?state+" · ":tr("Conectado · ","Connected · ","Conectado · "))+"LE Audio";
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
            String description=bonding?tr("Pareando…","Pairing…","Emparejando…"):
                tr("Toque para parear","Tap to pair","Toca para emparejar");
            Short dbm=strength.get(d);
            if(dbm!=null)description+=" · "+dbm+" dBm";
            deviceRow(availableRows,d,description,()->pair(d));
        }
        if(available.isEmpty())label(availableRows,discoveryOwned?tr("Aguardando resultados…","Waiting for results…","Esperando resultados…"):
            discoveredOnce?tr("Nenhum novo dispositivo encontrado.","No new devices found.","No se encontraron nuevos dispositivos."):
            tr("Toque no símbolo do Bluetooth ou em Recarregar para procurar.","Tap the Bluetooth icon or Refresh to search.","Toca el símbolo de Bluetooth o Actualizar para buscar."),14,SUB,false);
    }
    private Drawable accessoryIcon(BluetoothDevice device){
        try{
            BluetoothClass category=device.getBluetoothClass();
            if(category!=null){
                int kind=category.getDeviceClass();
                if(kind==BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES||kind==BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET)
                    return BluetoothLiquidGlass.accessory(1,secondary);
                if(kind==BluetoothClass.Device.WEARABLE_WRIST_WATCH)return BluetoothLiquidGlass.accessory(2,secondary);
                if(category.getMajorDeviceClass()==BluetoothClass.Device.Major.AUDIO_VIDEO)return BluetoothLiquidGlass.accessory(3,secondary);
                if(category.getMajorDeviceClass()==BluetoothClass.Device.Major.PHONE)return BluetoothLiquidGlass.accessory(4,secondary);
            }
        }catch(RuntimeException ignored){}
        return symbol(secondary);
    }
    private void deviceRow(LinearLayout parent,BluetoothDevice d,String subtitle,Runnable callback){
        Button b=new Button(this);key(b,10);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x36ffffff),surface(false,10),null));
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setTextSize(15);b.setMinHeight(dp(58));
        String name=nameOf(d);
        SpannableString description=new SpannableString(name+"\n"+subtitle);
        description.setSpan(new StyleSpan(Typeface.BOLD),0,name.length(),0);
        description.setSpan(new RelativeSizeSpan(.78f),name.length()+1,description.length(),0);
        description.setSpan(new ForegroundColorSpan(SUB),name.length()+1,description.length(),0);
        b.setText(description);
        boolean car=carDevice(d);
        Drawable icon=car?getDrawable(NxGlass.carArt(theme)):accessoryIcon(d);
        if(icon!=null)icon.setBounds(0,0,dp(car?78:35),dp(car?38:35));
        GuardianGlyph arrow=new GuardianGlyph(GuardianGlyph.Kind.FORWARD,secondary);arrow.setBounds(0,0,dp(20),dp(20));
        b.setCompoundDrawablesRelative(icon,null,arrow,null);b.setCompoundDrawablePadding(dp(10));
        b.setOnClickListener(v->callback.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(3);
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


