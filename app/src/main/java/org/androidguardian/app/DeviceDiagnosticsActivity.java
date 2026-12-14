package org.androidguardian.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.widget.LinearLayout;

/** Capability inventory, not a hardware pass/fail test. No capture or activation. */
public final class DeviceDiagnosticsActivity extends Activity {
    private GuardianToolScreen ui;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ui=new GuardianToolScreen(this,"Diagnóstico do aparelho","Inventário dos recursos informados pelo Android. Detectado não significa testado ou funcionando. Nenhum sensor, microfone ou câmera será ativado.");
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        LinearLayout screen=ui.card(ui.body);
        screen.addView(ui.text("Tela",18,true));
        screen.addView(ui.text("Área disponível: "+m.widthPixels+" × "+m.heightPixels+" px",14,false));
        screen.addView(ui.text("Densidade: "+m.densityDpi+" dpi",14,false));
        PackageManager pm=getPackageManager();
        feature(pm,"Multitoque",PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH);
        feature(pm,"Microfone",PackageManager.FEATURE_MICROPHONE);
        feature(pm,"Saída de áudio",PackageManager.FEATURE_AUDIO_OUTPUT);
        feature(pm,"Câmera",PackageManager.FEATURE_CAMERA_ANY);
        feature(pm,"Lanterna",PackageManager.FEATURE_CAMERA_FLASH);
        feature(pm,"Bluetooth",PackageManager.FEATURE_BLUETOOTH);
        feature(pm,"GPS",PackageManager.FEATURE_LOCATION_GPS);
        feature(pm,"NFC",PackageManager.FEATURE_NFC);
        feature(pm,"Impressão digital",PackageManager.FEATURE_FINGERPRINT);
        SensorManager sm=getSystemService(SensorManager.class);
        sensor(sm,"Proximidade",Sensor.TYPE_PROXIMITY);
        sensor(sm,"Luminosidade",Sensor.TYPE_LIGHT);
        sensor(sm,"Acelerômetro",Sensor.TYPE_ACCELEROMETER);
        sensor(sm,"Giroscópio",Sensor.TYPE_GYROSCOPE);
        sensor(sm,"Magnetômetro",Sensor.TYPE_MAGNETIC_FIELD);
        android.os.VibratorManager vm=getSystemService(android.os.VibratorManager.class);
        try{item("Vibração",vm==null?null:vm.getDefaultVibrator().hasVibrator());}catch(RuntimeException e){item("Vibração",null);}
    }
    private void feature(PackageManager pm,String name,String key){try{item(name,pm.hasSystemFeature(key));}catch(RuntimeException e){item(name,null);}}
    private void sensor(SensorManager manager,String name,int type){try{item(name,manager==null?null:manager.getDefaultSensor(type)!=null);}catch(RuntimeException e){item(name,null);}}
    private void item(String name,Boolean present){
        LinearLayout c=ui.card(ui.body);c.addView(ui.text(name,16,true));
        c.addView(ui.text(present==null?"Indisponível":present?"Detectado · teste físico pendente":"Não reportado pelo Android",14,false));
    }
}
