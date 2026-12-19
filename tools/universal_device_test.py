"""Run the optional panel against the real media stream and another process in an AVD."""
from pathlib import Path
import re
import sys
import time

sys.path.insert(0, str(Path(__file__).parent / "youtube-test"))
import playback as device
from playback import ui, tap, shell, picture, lookup

device.PKG = "org.androidguardian.app.nx49escudo"
assert "1" in (shell("getprop", "ro.kernel.qemu"),shell("getprop", "ro.boot.qemu"))
NORMAL = "Volume vertical de mídia"
EXTRA = "Extra vertical de áudio"


def read():
    text = shell("cmd", "media_session", "volume", "--stream", "3", "--get")
    match = re.search(r"volume is (\d+)", text, re.I)
    assert match, text
    return int(match.group(1))


def slide(label, fraction):
    node = lookup(ui(), (label,))
    assert node["enabled"]=="true",node
    l,t,r,b = map(int,re.findall(r"\d+",node["bounds"]))
    shell("input", "swipe", (l+r)//2, b-40, (l+r)//2, int(b-(b-t)*fraction), 370)
    time.sleep(.6)


def delivered(command):
    for _ in range(12):
        log = device.player()
        if command in log:
            assert log.count(command)==1, log[-1000:]
            return
        time.sleep(.25)
    raise AssertionError((command,device.player()[-1000:]))


def test():
    shell("am","start","-W","-n","org.androidguardian.fixture/.Player")
    device.wait_fixture()
    device.enter()
    tap("Volume opcional")
    lookup(ui(), ("Controle Bluetooth",))
    picture("nx-universal")
    assert not device.service() and "PLAY command" not in device.player()
    for profile in ("Multimídia","Rádio automotivo","Som residencial","Caixa Bluetooth"):
        # A similarly named output title is not a profile button.
        node = lookup([n for n in ui() if n["content-desc"] == profile],(profile,))
        l,t,r,b = map(int,re.findall(r"\d+",node["bounds"]))
        shell("input","tap",(l+r)//2,(t+b)//2)
        lookup(ui(),(profile+" · saída de áudio",))
        tap("Fechar","FECHAR")
        assert lookup([n for n in ui() if n["content-desc"] == profile],(profile,))["selected"]=="true"
    tap("Reconexão automática")
    lookup(ui(),("Escolher saída no Android",))
    tap("Fechar","FECHAR")
    switch = lookup(ui(),("Reconexão automática",))
    assert switch["checked"]=="false",switch
    print("PASS: profile route choices and no false reconnection on an AVD without Bluetooth speakers")
    slide(NORMAL,.34)
    initial = read()
    assert initial>0, initial
    tap("Aumentar volume")
    assert read()==initial+1
    tap("Diminuir volume")
    assert read()==initial
    tap("Mudo")
    lookup(ui(),("Ativar som",))
    assert read()==0
    tap("Ativar som")
    assert read()==initial
    print("PASS: vertical media volume, volume up/down and mute restored",initial)
    tap("Aleatório")
    lookup(ui(),("Para consultar os comandos",))
    tap("Cancelar","CANCELAR")
    shell("cmd","notification","allow_listener",device.PKG+"/org.androidguardian.app.MediaSessionAccess")
    time.sleep(1)
    tap("Reproduzir")
    device.assert_playing(1)
    for label, command in [("Anterior","PREVIOUS command"),("Próxima","NEXT command")]:
        tap(label)
        delivered(command)
    for label, option, command in [("Aleatório","Embaralhar fila","MODE fixture_shuffle"),
                                   ("Repetir","Repetir faixa","MODE fixture_repeat")]:
        tap(label)
        # AlertDialog delegates clicks on the text row to its parent ListView.
        row = lookup(ui(),(option,))
        l,t,r,b = map(int,re.findall(r"\d+",row["bounds"]))
        assert row["enabled"]=="true",row
        shell("input","tap",(l+r)//2,(t+b)//2)
        delivered(command)
    print("PASS: separate player received play, previous, next, shuffle and repeat commands")
    slide(EXTRA,.29)
    prompt=ui()
    lookup(prompt,("Ganho escolhido de ",))
    tap("Entendo os riscos")
    tap("Ativar","ATIVAR")
    time.sleep(2)
    applied=lookup([n for n in ui() if "Ganho confirmado" in n["text"]], ("Extra  ",))["text"]
    db=float(re.search(r"\+([\d,.]+) dB",applied).group(1).replace(",","."))
    assert 0<db<=6.02 and read()==initial,applied
    picture("nx-universal-active")
    print("PASS: independent vertical gain",applied,"system volume",initial)
    tap("Pausar")
    delivered("PAUSE command")
    lookup(ui(),("Ativar Extra",))
    assert read()==initial and not device.service()
    print("PASS: pause delivered once and effect cleared without microphone")
    shell("input","keyevent","4")
    time.sleep(1)
    lookup(ui(),("Sensibilidade",))
    print("PASS: navigation returns to AutoCAR")


try:
    test()
except Exception:
    picture("nx-universal-error")
    print("Screen", [(n["text"] or n["content-desc"])[:100] for n in ui() if n["text"] or n["content-desc"]][-45:])
    print(shell("logcat","-d","-b","crash")[-1300:])
    raise
