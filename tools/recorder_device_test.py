"""Recorder-only release check on a disposable silent Android 16 emulator."""
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent/"youtube-test"))
import playback as device
from playback import ui, tap, lookup, picture, shell

device.PKG = "org.androidguardian.app.autocar106r2"
ARM = "Iniciar gravador ao tocar"
ORIGINAL = "Testar foco original"
SECONDS = 120

def log():
    return shell("logcat","-d","-s","GuardianFixture:I","GuardianContinuity:I")

def check_controls(screen):
    for label in ("Ativar Booster","Aumentar ganho extra","Ganho adicional de áudio"):
        assert lookup(screen,(label,))["enabled"]=="false",label
    assert lookup(screen,("Volume de mídia do telefone",))["enabled"]=="true"
    lookup(screen,("Desligado · teste do gravador",))

def continuity(original):
    # The initial Play comes from the same on-screen checkbox and button as on the phone.
    tap(ARM)
    if original:
        tap(ORIGINAL)
    shell("logcat","-c")
    tap("Tocar música")
    time.sleep(3)
    assert device.service(),log()[-1500:]
    screen=ui()
    lookup(screen,("Gravador ativado",))
    check_controls(screen)
    picture("recorder-original" if original else "recorder-normal")
    began=time.monotonic()
    while True:
        data=log()
        assert data.count("PLAY command")==1 and "PAUSE command" not in data,data[-1400:]
        assert data.count("start original=")==1 and "start original="+str(original).lower() in data
        assert "stop elapsedMs=" not in data and "reopening dead" not in data,data[-1400:]
        assert "focus refused" not in data and "inputActive=false" not in data.split("PLAY command")[-1]
        current=data.split("PLAY command")[-1]
        track=[tuple(map(int,m)) for m in re.findall(r"state=(\d+) head=(\d+) ms=(\d+)",current)]
        mic=[tuple(map(int,m)) for m in re.findall(
            r"elapsedMs=(\d+) samples=(\d+) maxGapMs=(\d+) ready=true waiting=false focus=false",current)]
        assert len(track)>=2 and len(mic)>=2,current[-1400:]
        assert all(s==3 for s,_,_ in track),track[-10:]
        assert len(mic)==current.count(" samples="),current[-1400:]
        assert all(n>0 and gap<2000 for _,n,gap in mic),mic[-10:]
        assert max(b[0]-a[0] for a,b in zip(mic,mic[1:]))<2800
        assert max(b[2]-a[2] for a,b in zip(track,track[1:]))<2800
        # Static AudioTrack wraps. Require moving head in every four-sample window.
        for i in range(len(track)-3):
            assert len({p for _,p,_ in track[i:i+4]})>1,track[i:i+4]
        assert device.service(),"foreground recorder lost"
        media_ms=track[-1][2]-track[0][2]
        capture_ms=mic[-1][0]-mic[0][0]
        print("original",original,"media ms",media_ms,"capture ms",capture_ms,
              "largest read gap ms",max(m[2] for m in mic))
        if min(media_ms,capture_ms)>=SECONDS*1000:
            break
        assert time.monotonic()-began<136,"not enough continuous samples"
        time.sleep(4)
    print("PASS: continuous 120s playback and capture with Booster off; original =",original)
    tap("Pausar música")
    time.sleep(1.8)
    after=log()
    assert after.count("PAUSE command")==1 and device.service(),after[-800:]
    paused=after.split("PAUSE command")[-1]
    assert "state=2 " in paused and "ready=true" in paused,paused[-600:]
    lookup(ui(),("Gravador ativado",))
    tap("Tocar música")
    time.sleep(3)
    resumed=log()
    assert resumed.count("PLAY command")==2 and resumed.count("start original=")==1
    assert "stop elapsedMs=" not in resumed and device.service()
    assert len(set(re.findall(r"state=3 head=(\d+)",resumed.split("PLAY command")[-1])))>=2
    tap("Pausar música")
    tap(ARM)
    time.sleep(1)
    assert not device.service(),log()[-1000:]
    assert "stop elapsedMs=" in log()
    print("PASS: pause, resume without recorder restart and explicit mic shutdown")

def test():
    assert "1" in (shell("getprop","ro.kernel.qemu"),shell("getprop","ro.boot.qemu"))
    shell("settings","put","system","screen_off_timeout","900000")
    for permission in ("RECORD_AUDIO","POST_NOTIFICATIONS"):
        shell("pm","grant",device.PKG,"android.permission."+permission)
    shell("am","start","-W","-n","org.androidguardian.fixture/.Player")
    device.wait_fixture()
    device.enter()
    assert not device.service()
    check_controls(ui())
    for original in (False,True):
        continuity(original)

if __name__=="__main__":
    try:
        test()
    except Exception:
        print(log()[-2200:])
        print(shell("logcat","-d","-b","crash")[-1000:])
        picture("recorder-error")
        raise
