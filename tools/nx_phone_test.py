"""Check the real jump buttons on a phone viewport in the disposable Actions emulator."""
from pathlib import Path
import sys
import time

sys.path.insert(0, str(Path(__file__).parent / "youtube-test"))
import playback as device

device.PKG = "org.androidguardian.app.nx49volume"
assert "1" in (device.shell("getprop", "ro.kernel.qemu"), device.shell("getprop", "ro.boot.qemu"))
device.shell("wm", "density", 400)
device.shell("wm", "size", "900x1950")
legacy = device.shell("getprop","ro.build.version.sdk") == "33"
time.sleep(15 if legacy else 1)


def screen():
    # On API 33 a slow System UI start can leave a system dialog over the app.
    # Never dismiss or hide a Guardian error.
    nodes = device.ui()
    if legacy and any(n["text"].startswith("System UI isn't responding") for n in nodes):
        print("System UI not ready. Waiting once for Android to finish startup.")
        device.tap("Wait")
        time.sleep(6)
        nodes = device.ui()
    return nodes


try:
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
except Exception:
    device.picture("nx-phone-error")
    raise
