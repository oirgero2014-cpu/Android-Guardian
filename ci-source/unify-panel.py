from pathlib import Path
import re
root = Path("Guardian48-Fonte-116-r11-revisada")
app = root / "app/src/main/java/org/androidguardian/app"
tests = root / "app/src/screenTest/java/org/androidguardian/app"
p = app / "CarMicActivity.java"
s = p.read_text()
def replace(old,new):
    global s
    assert s.count(old) == 1, old[:150]
    s=s.replace(old,new)
def section(start,end,new):
    global s
    a=s.index(start)
    b=s.index(end,a+len(start))
    s=s[:a]+new+s[b:]
replace("    private UniversalBluetoothPanel universalBluetooth;\n","")
replace("    private boolean draggingVolume,draggingExtra;\n","    private boolean draggingVolume,draggingExtra;\n    private VolumeOutput draggingOutput;\n")
replace("            refreshUniversalBluetooth();\n            ui.postDelayed(this,400);","            ui.postDelayed(this,400);")
replace("        addVolumeControls(body);","        universalRoute=new BluetoothVolumeRoute(this,()->{if(resumed)refreshVolume();});\n        addVolumeControls(body);")
replace("        // but place the two most-used panels immediately after the header.\n","        // but place the music controls immediately after the header.\n")
replace("        addUniversalBluetoothControls(body,2);\n","")
section("    private void addUniversalBluetoothControls(","    // User-initiated connection management", "")
replace("            refreshUniversalBluetooth();openUniversalBluetoothSettings();","            refreshVolume();openUniversalBluetoothSettings();")
section("    // Follow Android's media stream, just like the phone's physical volume keys.","    private void testUniversalSynchronization(){",'''    // Single volume target: Android media first, confirmed Bluetooth receiver only
    // when the Android stream cannot be written. Never infer a receiver's own volume.
    private static final class VolumeOutput {
        final UniversalMediaVolume.State media;
        final BluetoothVolumeRoute.Reading receiver;
        final boolean verified, direct;
        VolumeOutput(UniversalMediaVolume.State media,BluetoothVolumeRoute.Reading receiver,boolean verified){
            this.media=media;this.receiver=receiver;this.verified=verified;
            direct=!media.writable()&&verified&&receiver.canControl(true);
        }
        boolean valid(){return direct?receiver.valid():media.valid;}
        boolean writable(){return direct||media.writable();}
        boolean seekable(){return direct||media.seekable();}
        boolean muted(){return direct?receiver.muted:media.muted;}
        int min(){return direct?receiver.min:media.min;}
        int max(){return direct?receiver.max:media.max;}
        int current(){return direct?receiver.current:media.current;}
        int progress(){return valid()?current()-min():0;}
        boolean same(VolumeOutput other){
            return other!=null&&valid()&&other.valid()&&direct==other.direct
                &&min()==other.min()&&max()==other.max()&&receiver.key.equals(other.receiver.key)
                &&(direct?receiver.same(other.receiver):media.sameOutput(other.media));
        }
        String label(){
            if(direct)return "Volume da saída confirmado · "+current()+"/"+max();
            return valid()?"Mídia do Android • "+current()+"/"+max()+(media.fixed?" · fixo pelo Android":""):
                "Volume indisponível nesta rota.";
        }
    }
    private VolumeOutput readVolumeOutput(){
        BluetoothVolumeRoute.Reading receiver=universalRoute==null?
            BluetoothVolumeRoute.Reading.unavailable():universalRoute.read();
        boolean verified=volumeSync.observe(receiver);
        if(!receiver.key.equals(mutedRoute)){mutedRoute="";mutedRestore=-1;}
        return new VolumeOutput(UniversalMediaVolume.read(getSystemService(AudioManager.class),null),receiver,verified);
    }
    private void volumeFeedback(String message){
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
    }
    // The existing dial opens the transferred options; no extra visible controls.
    private void showVolumeOptions(){
        VolumeOutput output=readVolumeOutput();
        String device=output.receiver.name.isEmpty()?"Saída Bluetooth não confirmada":output.receiver.name;
        if(checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            device+=" · autorize dispositivos próximos";
        else if(output.receiver.valid())device+=output.verified?" · sincronização verificada":" · sincronização a confirmar";
        new android.app.AlertDialog.Builder(this)
            .setTitle(device)
            .setItems(new CharSequence[]{
                output.muted()?"Desmutar":"Silenciar",
                "Conectar ou trocar dispositivo Bluetooth",
                "Testar sincronização do volume",
                "Selecionar saída de áudio",
                "Volume do Android"
            },(dialog,which)->{
                switch(which){
                    case 0:changeUniversalVolume(-1,0,true,false);break;
                    case 1:requestUniversalBluetooth();break;
                    case 2:testUniversalSynchronization();break;
                    case 3:if(!universalRoute.showOutputSwitcher())requestUniversalBluetooth();break;
                    case 4:
                        try{startActivity(new Intent(android.provider.Settings.Panel.ACTION_VOLUME));}
                        catch(RuntimeException unavailable){volumeFeedback("Use os botões de volume do celular.");}
                        break;
                }
            }).setNegativeButton("Fechar",null).show();
    }
    private void changeUniversalVolume(int progress,int delta,boolean toggleMute,boolean animate){
        AudioManager audio=getSystemService(AudioManager.class);
        VolumeOutput output=readVolumeOutput();
        UniversalMediaVolume.State media=output.media;
        BluetoothVolumeRoute.Reading receiver=output.receiver;
        try{
            if(media.writable()){
                if(toggleMute){
                    if(!media.muted&&(extraGain.active()||activation.pending()))
                        stopExtraGain("Mudo acionado. O ganho foi zerado.");
                    UniversalMediaVolume.toggleMute(audio,media,0);
                }else if(delta!=0)UniversalMediaVolume.step(audio,media,delta);
                else {
                    int target=AutoCarVolumePolicy.target(media.min,media.max,progress);
                    if((extraGain.active()||activation.pending())&&!AutoCarExtraGainPolicy.allowed(media.min,media.max,target,media.fixed))
                        stopExtraGain("Ganho extra encerrado: volume ou rota indisponível.");
                    UniversalMediaVolume.set(audio,media,progress);
                }
            }else if(output.direct){
                if(toggleMute){
                    if(extraGain.active()||activation.pending())stopExtraGain("Mudo acionado. O ganho foi zerado.");
                    if(!receiver.muted){mutedRoute=receiver.key;mutedRestore=receiver.progress();receiver.set(0);}
                    else if(receiver.key.equals(mutedRoute)&&mutedRestore>0)receiver.set(mutedRestore);
                    else {volumeFeedback("Use + para aumentar o volume a partir de zero.");return;}
                }else {
                    if(extraGain.active()||activation.pending())stopExtraGain("Ganho extra encerrado: volume ou rota indisponível.");
                    if(delta!=0)receiver.step(delta);else receiver.set(progress);
                }
            }else{
                volumeFeedback("O Android informou volume fixo ou indisponível. Use o controle do equipamento.");
                return;
            }
            checkExtraGain();
        }catch(RuntimeException unavailable){
            volumeFeedback("O Android não aceitou o comando nesta saída.");
        }finally{
            refreshVolume(animate,output.valid()?output.current():-1);
        }
    }
''')
replace("            refreshUniversalBluetooth();\n            universalBluetooth.showFeedback(synced?","            refreshVolume();\n            volumeFeedback(synced?")
replace('catch(RuntimeException unsupported){universalBluetooth.showFeedback("Procure Volume absoluto nas configurações Bluetooth do celular.");}',
        'catch(RuntimeException unsupported){volumeFeedback("Procure Volume absoluto nas configurações Bluetooth do celular.");}')
replace("        normalDial=new BoosterInstrument(this,boosterTheme,false);",
        "        normalDial=new BoosterInstrument(this,boosterTheme,false);\n        normalDial.setOnClickListener(v->showVolumeOptions());")
replace('        volumeLabel=text(normal,"Consultando volume…",13,false);',
        '        volumeLabel=text(normal,"Consultando volume…",13,false);\n        volumeLabel.setOnClickListener(v->showVolumeOptions());')
replace("            public void onStartTrackingTouch(SeekBar bar){draggingVolume=true;}",
        "            public void onStartTrackingTouch(SeekBar bar){draggingOutput=readVolumeOutput();draggingVolume=true;}")
replace("            public void onStopTrackingTouch(SeekBar bar){draggingVolume=false;setMediaVolume(bar.getProgress(),false);}",
        '''            public void onStopTrackingTouch(SeekBar bar){
                draggingVolume=false;
                VolumeOutput started=draggingOutput;draggingOutput=null;
                if(started!=null&&started.same(readVolumeOutput()))setMediaVolume(bar.getProgress(),false);
                else {refreshVolume();volumeFeedback("A saída de áudio mudou; ajuste o volume novamente.");}
            }''')
a=s.index("    private void refreshVolume(){")
b=s.index("    private void setMediaVolume(",a)
end=s.index("\n    }",b)+len("\n    }")
s=s[:a]+'''    private void refreshVolume(){refreshVolume(false,-1);}
    private void refreshVolume(boolean animate,int previousVolume){
        if(volumeSlider==null||draggingVolume)return;
        lastVolumeAt=android.os.SystemClock.elapsedRealtime();
        try{
            VolumeOutput output=readVolumeOutput();
            if(!output.valid())throw new IllegalStateException("Volume range unavailable");
            volumeSlider.setMax(output.max()-output.min());
            volumeSlider.setProgress(output.progress(),animate&&android.animation.ValueAnimator.areAnimatorsEnabled());
            volumeSlider.setEnabled(output.seekable());
            if(output.writable()&&previousVolume>=0&&output.current()!=previousVolume)volumeSlider.confirmAdjustment();
            volumeDown.setEnabled(output.writable()&&output.current()>output.min());
            volumeUp.setEnabled(output.writable()&&output.current()<output.max());
            int actualPercent=AutoCarVolumePolicy.percent(output.progress(),output.max()-output.min());
            normalPercent.setText(actualPercent+"%");
            normalDial.updateNormal(actualPercent,true,false);
            volumeLabel.setText(output.label());
            volumeLabel.setContentDescription(output.label()+". Toque para opções Bluetooth.");
            refreshExtraEligibility();
        }catch(RuntimeException e){
            volumeSlider.setEnabled(false);volumeDown.setEnabled(false);volumeUp.setEnabled(false);
            normalPercent.setText("—");normalDial.updateNormal(0,false,false);volumeLabel.setText("Volume indisponível nesta rota.");
            volumeLabel.setContentDescription("Volume indisponível nesta rota. Toque para opções Bluetooth.");
        }
    }
    private void stepVolume(int delta){changeUniversalVolume(-1,delta,false,true);}
    private void setMediaVolume(int progress,boolean animate){changeUniversalVolume(progress,0,false,animate);}'''+s[end:]
assert "UniversalBluetoothPanel" not in s and "universalBluetooth" not in s and "refreshUniversalBluetooth" not in s
p.write_text(s)
# Remove only the retired duplicate UI and replace its now-obsolete view tests.
(app / "UniversalBluetoothPanel.java").unlink()
assert not any("UniversalBluetoothPanel" in f.read_text() for f in app.rglob("*.java"))
(tests / "UniversalBluetoothPanelTest.java").unlink()
p=tests/"AutoCarSettingsNavigationTest.java"
s=p.read_text()
replace('            assertNull(find(main,"GUARDIAN UNIVERSAL"));','            noText(main,"GUARDIAN UNIVERSAL");')
section('            UniversalBluetoothPanel bluetooth=','            android.graphics.Bitmap image=', '''            noText(body,"CONTROLE DE VOLUME BLUETOOTH");
            View booster=org.robolectric.util.ReflectionHelpers.getField(a,"boosterShell");
            assertNotNull(booster);
''')
replace('body.getHeight()-bluetooth.getTop()','body.getHeight()-booster.getTop()')
replace('canvas.translate(0,-bluetooth.getTop())','canvas.translate(0,-booster.getTop())')
p.write_text(s)
(tests/"UnifiedBoosterPanelTest.java").write_text('''package org.androidguardian.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import com.google.common.collect.ImmutableList;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.AudioDeviceInfoBuilder;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import static org.androidguardian.app.GuardianScreenCheckTest.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="pt-rBR-sw412dp-w412dp-h915dp-port-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class UnifiedBoosterPanelTest {
    private static final AudioAttributes MEDIA=new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private static void route(Context c,int type){
        shadowOf(c.getSystemService(AudioManager.class)).setAudioDevicesForAttributes(MEDIA,
            ImmutableList.of(AudioDeviceInfoBuilder.newBuilder().setType(type).build()));
    }
    private static <T> T field(CarMicActivity a,String name){return ReflectionHelpers.getField(a,name);}
    private static void refresh(CarMicActivity a){ReflectionHelpers.callInstanceMethod(a,"refreshVolume");}
    private static AlertDialog options(CarMicActivity a){
        View dial=field(a,"normalDial");assertTrue(dial.performClick());
        AlertDialog dialog=(AlertDialog)ShadowDialog.getLatestDialog();
        assertNotNull(dialog);assertTrue(dialog.isShowing());return dialog;
    }
    private static void select(AlertDialog d,int pos){
        ListView list=d.getListView();
        View row=list.getAdapter().getView(pos,null,list);
        assertTrue(list.performItemClick(row,pos,list.getAdapter().getItemId(pos)));
    }
    @Test public void onlyOriginalEmeraldPanelAndTwoHorizontalSliders() throws Exception {
        Context app=RuntimeEnvironment.getApplication();
        app.getSharedPreferences("guardian_ui",Context.MODE_PRIVATE).edit().putInt(BoosterPanelStyle.KEY,GuardianPanel.preference(0)).commit();
        try(ActivityController<CarMicActivity> c=Robolectric.buildActivity(CarMicActivity.class).setup()){
            CarMicActivity a=c.get();ViewGroup main=root(a);ViewGroup booster=field(a,"boosterShell");
            int titles=0;for(TextView t:texts(main)){
                String value=t.getText().toString();
                assertNotEquals("CONTROLE DE VOLUME BLUETOOTH",value);
                if(value.equals("Volume Booster"))titles++;
            }
            assertEquals(1,titles);assertNotNull(find(booster,"Aparência: Esmeralda NX  ▾"));
            assertTrue(booster.getBackground().getClass().getName().contains("EmeraldBackdrop"));
            assertNotNull(find(booster,"Proteção sonora"));assertNotNull(find(booster,"Ativar Booster"));
            int w=a.getResources().getDisplayMetrics().widthPixels,h=a.getResources().getDisplayMetrics().heightPixels;
            measure(main,w,h);
            SeekBar normal=field(a,"volumeSlider"),extra=field(a,"extraSlider");
            assertTrue(normal.getWidth()>normal.getHeight());assertTrue(extra.getWidth()>extra.getHeight());
            png(booster,"Guardian116-Volume-Booster-unificado");
        }
    }
    @Test public void nativeVolumeFollowsAndroidAndWorksBeforeBluetoothVerification(){
        try(ActivityController<CarMicActivity> c=Robolectric.buildActivity(CarMicActivity.class).setup()){
            CarMicActivity a=c.get();AudioManager audio=a.getSystemService(AudioManager.class);
            shadowOf(audio).setStreamMaxVolume(15);
            route(a,AudioDeviceInfo.TYPE_BLUETOOTH_A2DP);
            audio.setStreamVolume(AudioManager.STREAM_MUSIC,8,0);refresh(a);
            SeekBar slider=field(a,"volumeSlider");assertTrue(slider.isEnabled());assertEquals(8,slider.getProgress());
            View up=field(a,"volumeUp"),down=field(a,"volumeDown");
            assertTrue(up.performClick());assertEquals(9,audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            assertTrue(down.performClick());assertEquals(8,audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            route(a,AudioDeviceInfo.TYPE_BUILTIN_SPEAKER);
            audio.setStreamVolume(AudioManager.STREAM_MUSIC,5,0);refresh(a);
            assertEquals(5,slider.getProgress());assertTrue(up.performClick());assertEquals(6,audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            ReflectionHelpers.callInstanceMethod(a,"setMediaVolume",
                ReflectionHelpers.ClassParameter.from(int.class,3),ReflectionHelpers.ClassParameter.from(boolean.class,false));
            assertEquals(3,audio.getStreamVolume(AudioManager.STREAM_MUSIC));assertEquals(3,slider.getProgress());
            assertFalse(a.extraGain.active());
        }
    }
    @Test public void transferredActionsAvailableViaExistingDialWithoutExtraPanel(){
        try(ActivityController<CarMicActivity> c=Robolectric.buildActivity(CarMicActivity.class).setup()){
            CarMicActivity a=c.get();AudioManager audio=a.getSystemService(AudioManager.class);
            shadowOf(audio).setStreamMaxVolume(15);audio.setStreamVolume(AudioManager.STREAM_MUSIC,8,0);refresh(a);
            select(options(a),0);assertTrue(audio.isStreamMute(AudioManager.STREAM_MUSIC));
            select(options(a),0);assertFalse(audio.isStreamMute(AudioManager.STREAM_MUSIC));
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT);
            select(options(a),1);
            assertEquals(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,shadowOf(a).getNextStartedActivity().getAction());
            select(options(a),2);
            AlertDialog diagnostic=(AlertDialog)ShadowDialog.getLatestDialog();
            assertTrue(diagnostic.isShowing());
            assertEquals("Sincronização do volume Bluetooth",shadowOf(diagnostic).getTitle().toString());
            diagnostic.dismiss();
        }
    }
}
''')
print("Consolidated volume logic; removed duplicate view; original Booster layout retained.")
