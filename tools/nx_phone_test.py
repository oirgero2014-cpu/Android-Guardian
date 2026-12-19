"""Check the real jump buttons on a phone viewport in the disposable Actions emulator."""
from pathlib import Path
import re
import sys
import time

sys.path.insert(0, str(Path(__file__).parent / "youtube-test"))
import playback as device

device.PKG = "org.androidguardian.app.nx49escudo"
assert "1" in (device.shell("getprop", "ro.kernel.qemu"), device.shell("getprop", "ro.boot.qemu"))
device.shell("wm", "density", 400)
device.shell("wm", "size", "900x1950")
legacy = device.shell("getprop","ro.build.version.sdk") == "33"
time.sleep(15 if legacy else 1)


def screen():
    # On API 33 a slow System UI start can leave a system dialog over the app.
    # Never dismiss or hide a Guardian error.
    nodes = device.ui()
    for _ in range(3):
        if not legacy or not any(n["text"].startswith("System UI isn't responding") for n in nodes):
            break
        print("System UI not ready. Waiting for Android to finish startup.")
        device.tap("Wait")
        time.sleep(8)
        nodes = device.ui()
    return nodes


def start_home():
    device.shell("am","force-stop",device.PKG)
    device.shell("am","start","-W","-n",device.PKG+"/org.androidguardian.app.MainActivity")
    time.sleep(2)
    return screen()


def choose_artwork(current, option, result):
    device.tap(*current)
    # Android ListView handles row taps even if the text node has no click action.
    choice = device.lookup(screen(),option)
    assert choice["enabled"] == "true", choice
    l,t,r,b = map(int,re.findall(r"\d+",choice["bounds"]))
    device.shell("input","tap",(l+r)//2,(t+b)//2)
    time.sleep(2)
    device.lookup(screen(),result)
    assert not device.service(), "Artwork started the microphone"


def test_home():
    shield=("A shield · Esmeralda NX","Escudo A · Esmeralda NX")
    lightning=("Lightning · Esmeralda NX","Raio · Esmeralda NX","Rayo · Esmeralda NX")
    banner=device.lookup(start_home(),shield)
    assert banner["class"]=="android.widget.ImageView" and banner["clickable"]=="true",banner
    l,t,r,b=map(int,re.findall(r"\d+",banner["bounds"]))
    assert 1.60<(r-l)/(b-t)<1.70, banner
    device.picture("nx-escudo")
    print("PASS: default Esmeralda A shield, entire banner visible",banner["bounds"])
    choose_artwork(shield,("Esmeralda NX · Lightning","Esmeralda NX · Raio","Esmeralda NX · Rayo"),lightning)
    device.lookup(start_home(),lightning)
    device.picture("nx-raio")
    choose_artwork(lightning,("Esmeralda NX · A shield","Esmeralda NX · Escudo A"),shield)
    device.lookup(start_home(),shield)
    assert not device.service()
    print("PASS: both Esmeralda artworks persist after process restart without capture")


def check_launcher():
    # Check what the OS displays for the installed package, independently of the home banner.
    label = "Guardian Escudo 0.22.49-dev"
    device.shell("am", "start", "-W", "-a", "android.settings.APPLICATION_DETAILS_SETTINGS",
                 "-d", "package:" + device.PKG)
    time.sleep(2)
    device.lookup(screen(), (label,))
    device.picture("nx-app-info")
    print("PASS: Android Settings identified the installed build", label)
    device.shell("input", "keyevent", "KEYCODE_HOME")
    time.sleep(3)
    device.shell("input", "swipe", 450, 1600, 450, 240, 450)
    time.sleep(2)
    device.picture("nx-launcher")


try:
    test_home()
    for shortcut, target in [
        ("Booster", "Volume normal do Android"),
        ("Sensibilidade", "Sensibilidade de detecção do microfone"),
        ("Bluetooth", "Controle Bluetooth"),
        ("Volume opcional", "Controle de Volume"),
    ]:
        device.shell("am", "force-stop", device.PKG)
        device.enter()
        if legacy:
            device.lookup(screen(), (shortcut,))
        device.tap(shortcut)
        nodes = screen()
        device.lookup(nodes, (target,))
        assert not device.service(), "Opening a panel started the recorder"
        if shortcut in ("Bluetooth", "Volume opcional"):
            for control in ("Reconexão automática","Anterior","Reproduzir","Pausar","Próxima","Aleatório","Repetir",
                            "Volume vertical de mídia","Extra vertical de áudio","Aumentar volume","Diminuir volume",
                            "Mudo","Multimídia","Rádio automotivo","Som residencial","Caixa Bluetooth"):
                device.lookup(nodes, (control,))
        device.picture("nx-" + shortcut.lower().replace(" ", "-"))
        print("PASS: 360dp shortcut", shortcut, "opened", target, "without starting capture")
    if legacy:
        check_launcher()
except Exception:
    device.picture("nx-phone-error")
    raise
