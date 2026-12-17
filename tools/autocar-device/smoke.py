"""Only for the disposable CI emulator. Validate the installed APK and a separate test player."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "org.androidguardian.app.autocar100r2"
def adb(*args):
    return subprocess.check_output(["adb", *map(str,args)], timeout=25)

def shell(*args):
    return adb("shell",*args).decode("utf-8", "replace").strip()

def picture(name):
    Path(name+".png").write_bytes(adb("exec-out","screencap","-p"))

def ui():
    for _ in range(4):
        out=shell("uiautomator","dump","/sdcard/ui.xml")
        if "dumped" in out:
            root=ET.fromstring(shell("cat","/sdcard/ui.xml"))
            return [n.attrib for n in root.iter("node")]
        time.sleep(1)
    raise RuntimeError(out)

def lookup(nodes,labels):
    for n in nodes:
        if any(n[k].startswith(s) for s in labels for k in ("text","content-desc")):
            return n
    print("Controls:",[n["text"][:60] or n["content-desc"][:60] for n in nodes][-60:])
    raise AssertionError(labels)

def tap(*labels):
    n=lookup(ui(),labels)
    assert n["enabled"]=="true",n
    l,t,r,b=map(int,re.findall(r"\d+",n["bounds"]))
    print("Tap",labels[0],n["bounds"])
    shell("input","tap",(l+r)//2,(t+b)//2)
    time.sleep(.55)

def player():
    return shell("logcat","-d","-s","GuardianFixture:I")

def service():
    data=shell("dumpsys","activity","services",PKG)
    return "CarMicService" in data and "isForeground=true" in data

def check_audio():
    # Wait for the emulator audio HAL, including a cold-start retry by the service.
    for _ in range(30):
        if shell("getprop","init.svc.audioserver")=="running" and "Output thread" in shell("dumpsys","media.audio_flinger"):
            break
        time.sleep(1)
    time.sleep(5)
    shell("am","start","-W","-n","org.androidguardian.fixture/.Player")
    for _ in range(40):
        if "READY" in player():
            break
        time.sleep(1)
    assert "READY" in player(),player()[-500:]
    shell("am","start","-W","-n",PKG+"/org.androidguardian.app.MainActivity","-a","org.androidguardian.app.OPEN_AUDIO")
    time.sleep(2)
    picture("before")
    assert not service()
    tap("Iniciar gravador ao tocar")
    tap("Testar foco original")
    assert not service()
    tap("Tocar música","Tocar")
    time.sleep(2)
    screen=ui()
    print([n["text"] for n in screen if "Gravador" in n["text"] or "comando enviado" in n["text"]])
    assert "CarMicActivity" in shell("dumpsys","activity","activities")
    picture("auto-car")
    start=time.monotonic()
    last_count=0
    for second in (0,6,10,30,60):
        time.sleep(max(0,start+second-time.monotonic()))
        log=player()
        samples=re.findall(r"state=(\d+) head=(\d+)",log)
        print("second",second,"player",samples[-2:],"Play count",log.count("PLAY command"))
        assert service(),"Recorder stopped"
        assert log.count("PLAY command")==1,log[-900:]
        # MODE_STATIC can wrap at a loop boundary. Check fresh observations for movement.
        live=re.findall(r"state=(\d+) head=(\d+)",log.split("PLAY command")[-1])
        assert len(live)>last_count and all(state=="3" for state,_ in live),log[-500:]
        assert len(set(head for _,head in live[last_count:]))>1,log[-500:]
        last_count=len(live)
        capture=[line for line in shell("dumpsys","audio").splitlines() if "source client=MIC" in line and PKG in line]
        if not capture:
            capture=[line for line in shell("dumpsys","audio").splitlines() if "source client=" in line]
        assert any("silenced:false" in line and PKG in line for line in capture),capture
    tap("Pausar música","Pausar")
    time.sleep(1)
    assert not service()
    assert "PAUSE command" in player()
    print("PASS: one Play, 60 seconds of advancing playback and unsilenced capture, release on Pause")
    shell("input","keyevent","4")

def check_gear():
    time.sleep(1)
    tap("Central Bluetooth","Bluetooth center","Centro Bluetooth")
    gear=("Aparência da Central","Center appearance","Apariencia del centro")
    tap(*gear)
    for theme in ("Titanium Blue NX","Esmeralda NX","Aurora NX"):
        tap(theme)
        assert lookup(ui(),(theme,))["checked"]=="true"
    picture("bluetooth")
    tap("Fechar aparência","Close appearance","Cerrar apariencia")
    assert not any("Aurora NX" in n["text"] for n in ui())
    shell("input","keyevent","4")
    time.sleep(1)
    tap("Central Bluetooth","Bluetooth center","Centro Bluetooth")
    tap(*gear)
    assert lookup(ui(),("Aurora NX",))["checked"]=="true"
    print("PASS: gear, all three themes, close and persist")

try:
    assert "1" in (shell("getprop","ro.kernel.qemu"),shell("getprop","ro.boot.qemu"))
    try:
        check_audio()
    finally:
        picture("after-audio")
        shell("am","start","-W","--activity-clear-top","-n",PKG+"/org.androidguardian.app.MainActivity")
        check_gear()
except Exception:
    picture("last")
    print(player()[-700:])
    print(shell("logcat","-d","-b","crash")[-1800:])
    raise
