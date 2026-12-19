"""Tap the real controls of the standalone APK on a disposable Android emulator."""
import re
import sys
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

def adb(*args):
    return subprocess.check_output(["adb", *map(str,args)],timeout=25)

def shell(*args):
    return adb("shell",*args).decode("utf-8","replace").strip()

def capture(name):
    Path("bluetooth-"+name+".png").write_bytes(adb("exec-out","screencap","-p"))

def ui():
    for _ in range(4):
        if "dumped" in shell("uiautomator","dump","/sdcard/ui.xml"):
            root=ET.fromstring(shell("cat","/sdcard/ui.xml"))
            return [n.attrib for n in root.iter("node")]
        time.sleep(.5)
    raise AssertionError("No UI hierarchy")

def find(nodes,*names):
    for node in nodes:
        if any(node["text"].startswith(n) or node["content-desc"].startswith(n)
               or node["resource-id"].endswith("/"+n) for n in names):
            return node
    raise AssertionError((names,[n["text"][:50] or n["content-desc"] for n in nodes]))

def tap(node):
    assert node["enabled"]=="true" and node["clickable"]=="true",node
    l,t,r,b=map(int,re.findall(r"\d+",node["bounds"]))
    print("Tap",node["class"],node["content-desc"] or node["text"][:32],node["bounds"])
    shell("input","tap",(l+r)//2,(t+b)//2)
    time.sleep(.45)

def running(nodes):
    stop=find(nodes,"Stop search","Parar busca")
    assert stop["class"]=="android.widget.ImageButton",stop
    find(nodes,"Searching for devices","Buscando dispositivos")
    assert any(n["text"] in ("Stop search","Parar busca") for n in nodes)
    return stop

def idle(nodes):
    orb=find(nodes,"Find Bluetooth devices","Buscar dispositivos Bluetooth")
    assert orb["class"]=="android.widget.ImageButton",orb
    return orb

def test():
    assert "1" in (shell("getprop","ro.kernel.qemu"),shell("getprop","ro.boot.qemu"))
    package=sys.argv[1] if len(sys.argv)>1 else shell("pm","list","packages","org.androidguardian.app.autocar").split("package:")[-1]
    assert re.fullmatch(r"org\.androidguardian\.app\.(autocar\d+r2|nx49escudo)",package)
    shell("am","start","-W","-n",package+"/org.androidguardian.app.MainActivity")
    time.sleep(2)
    tap(find(ui(),"Universal Bluetooth","Bluetooth Universal","Bluetooth center","Central Bluetooth"))
    before=ui()
    if package.endswith("nx49escudo"):
        find(before,"Controle Bluetooth")
        find(before,"Volume vertical de mídia")
        find(before,"Extra vertical de áudio")
        capture("universal")
        tap(find(before,"Configurações Bluetooth"))
        before=ui()
        find(before,"ESMERALDA NX 2027")
        find(before,"EXPECTED MEDIA OUTPUT","SAÍDA PREVISTA PARA MÍDIA")
        find(before,"Android sound panel","Painel de áudio do Android")
    find(before,"Waiting for permission","Aguardando autorização")
    tap(idle(before))
    dialog=ui()
    buttons=[n for n in dialog if n["clickable"]=="true" and (
        n["resource-id"].endswith("/permission_allow_button")
        or n["text"].strip().casefold() in ("allow","permitir"))]
    assert len(buttons)==1,[(n["text"],n["resource-id"]) for n in dialog]
    tap(buttons[0])
    time.sleep(.8)
    active=running(ui())
    capture("active")
    print("PASS: first tap continued discovery after nearby devices authorization")
    tap(active)
    done=ui()
    idle(done)
    find(done,"Search stopped","Busca interrompida")
    print("PASS: second tap stopped the same search")
    tap(find(done,"Center appearance","Aparência da Central"))
    tap(find(ui(),"Aurora NX"))
    tap(find(ui(),"Close appearance","Fechar aparência"))
    current=ui()
    capture("idle")
    tap(idle(current))
    active=running(ui())
    tap(active)
    again=ui()
    idle(again)
    print("PASS: orb works after theme change and without another permission prompt")
    tap(find(again,"Refresh · find devices","Recarregar · buscar dispositivos"))
    active=running(ui())
    tap(active)
    idle(ui())
    print("PASS: lower search button and orb stay in sync")

try:
    test()
except Exception:
    capture("error")
    print(shell("logcat","-d","-b","crash")[-1200:])
    raise
