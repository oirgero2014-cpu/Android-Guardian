"""Only for the disposable CI emulator. Validate the installed APK and a separate test player."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "org.androidguardian.app.autocar102r2"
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
    print("Controls:",[n["text"][:70] or n["content-desc"][:70] for n in nodes
                       if n["clickable"]=="true" or "YouTube" in n["text"] or "Android" in n["text"]][-80:])
    raise AssertionError(labels)

def tap(*labels):
    n=lookup([node for node in ui() if node["clickable"]=="true"],labels)
    assert n["clickable"]=="true" and n["enabled"]=="true",n
    l,t,r,b=map(int,re.findall(r"\d+",n["bounds"]))
    print("Tap",labels[0],n["bounds"])
    shell("input","tap",(l+r)//2,(t+b)//2)
    time.sleep(.55)

def player():
    return shell("logcat","-d","-s","GuardianFixture:I")

def service():
    data=shell("dumpsys","activity","services",PKG)
    return "CarMicService" in data and "isForeground=true" in data

def enter():
    shell("am","start","-W","--activity-clear-top","-n",PKG+"/org.androidguardian.app.MainActivity",
          "-a","org.androidguardian.app.OPEN_AUDIO")
    time.sleep(2)

def select():
    # The exact shortcut matters. A similarly named music app is not the target.
    tap("YouTube, abrir aplicativo instalado")
    time.sleep(2)
    if sys.argv[1]=="release":
        # This no-session case starts with a fresh system image. Close the player's
        # first-run notification prompt and leave no YouTube session by design.
        shell("input","keyevent","4")
        shell("am","force-stop","com.google.android.youtube")
        time.sleep(.8)
    enter()
    screen=ui()
    if not any(n["text"]=="Controle direto • YouTube" for n in screen):
        enter()
        screen=ui()
    lookup(screen,("Controle direto • YouTube",))
    assert not service()

def wait_fixture():
    for _ in range(25):
        if "READY" in player():return
        time.sleep(.6)
    raise AssertionError(player()[-500:])

def assert_playing(expected):
    # Emulators can dispatch media keys asynchronously. Never press Play again:
    # wait for the one real command and advancing audio, or fail with diagnostics.
    deadline=time.monotonic()+8
    log=""
    live=[]
    while time.monotonic()<deadline:
        log=player()
        count=log.count("PLAY command")
        assert count<=expected, "Unexpected duplicate PLAY command: "+log[-800:]
        if count==expected:
            live=re.findall(r"state=(\d+) head=(\d+)",log.split("PLAY command")[-1])
            if len({pos for state,pos in live if state=="3"})>1:
                break
        time.sleep(.5)
    assert log.count("PLAY command")==expected, log[-800:]
    assert len({pos for state,pos in live if state=="3"})>1,live
    assert not service()

def test_apk():
    enter()
    select()
    shell("am","start","-W","-n","org.androidguardian.fixture/.Player")
    wait_fixture()
    enter()
    tap("Tocar música")
    nodes=ui()
    if not any(n["text"]=="Tocar no YouTube" for n in nodes):
        time.sleep(3)
        nodes=ui()
    picture("release-options")
    lookup(nodes,("Tocar no YouTube",))
    assert "PLAY command" not in player()
    print("PASS: signed APK offers a choice before affecting another player")
    tap("Cancelar","CANCELAR")
    assert "PLAY command" not in player()
    tap("Tocar música")
    time.sleep(4)
    tap("Usar Android","USAR ANDROID")
    lookup(ui(),("Tocar: comando enviado ao Android",))
    assert_playing(1)
    picture("release-android")
    tap("Pausar música")
    assert player().count("PAUSE command")==1
    print("PASS: Android mode starts a paused session once, audio advances, Pause stops it, no mic")
    # Verify that granting control never authorizes a different package.
    grant()
    tap("Modo Android • controlar o player")
    tap("Tocar música")
    time.sleep(3)
    screen=ui()
    lookup(screen,("Sem sessão do YouTube","O YouTube não confirmou","O vídeo continua pausado"))
    assert player().count("PLAY command")==1
    print("PASS: unrelated player excluded in direct mode on signed APK")

def grant():
    listener=PKG+"/org.androidguardian.app.MediaSessionAccess"
    shell("cmd","notification","allow_listener",listener)
    time.sleep(1)
    print("CI requested session access for the disposable emulator")

def test_fixture():
    # Standalone CI copy redirects only the YouTube package to an offline tone generator.
    enter()
    select()
    wait_fixture()
    grant()
    count=player().count("PLAY command")
    tap("Tocar música")
    assert_playing(count+1)
    lookup(ui(),("YouTube • Reproduzindo",))
    picture("fixture-playing")
    tap("Tocar música")
    assert_playing(count+1)
    tap("Pausar música")
    time.sleep(.8)
    assert "PAUSE command" in player().split("PLAY command")[-1]
    assert "state=2" in player().split("PAUSE command")[-1]
    print("PASS: session Play, true playing state, no duplicate Play, Pause on synthetic target")
    tap("Tocar música")
    assert_playing(count+2)
    tap("Pausar música")
    print("PASS: resume from paused again, without recorder")

if __name__=="__main__":
    import sys
    assert "1" in (shell("getprop","ro.kernel.qemu"),shell("getprop","ro.boot.qemu"))
    try:
        if sys.argv[1]=="release":test_apk()
        elif sys.argv[1]=="fixture":test_fixture()
        else:raise ValueError("Unknown test mode")
    except Exception:
        picture("error-"+sys.argv[1])
        print(player()[-600:])
        print(shell("logcat","-d","-b","crash")[-1200:])
        raise
