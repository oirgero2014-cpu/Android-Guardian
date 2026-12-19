"""Exercise the signed app against a separate low-level tone on a disposable, silent AVD."""
from pathlib import Path
import sys
import re
import time

sys.path.insert(0, str(Path(__file__).parent/"youtube-test"))
import playback as device
from playback import ui, tap, lookup, picture, shell

device.PKG = sys.argv[1] if len(sys.argv)>1 else "org.androidguardian.app.autocar107r2"
assert device.PKG in ("org.androidguardian.app.autocar107r2","org.androidguardian.app.nx49volume","org.androidguardian.app.nx49escudo")
NX = device.PKG.endswith(("nx49volume","nx49escudo"))
EXTRA="Ganho adicional de áudio"
NORMAL="Volume de mídia do telefone"
UP="Aumentar ganho extra"
DOWN="Diminuir ganho extra"

def slide(label,fraction):
    node=lookup(ui(),(label,))
    assert node["enabled"]=="true",node
    l,t,r,b=map(int,re.findall(r"\d+",node["bounds"]))
    x=int(l+(r-l)*fraction)
    print("Slide",label,fraction)
    shell("input","swipe",l+20,(t+b)//2,x,(t+b)//2,330)
    time.sleep(.7)

def options(nodes):
    return [n.get("text") or n.get("content-desc") for n in nodes if
            any(fragment in (n["text"]+" "+n["content-desc"]) for fragment in
                ("Ganho","ganho","Booster","efeito","Efeito","dB","Volume normal","Volume extra","Android •","aguardando"))]

def confirm():
    prompt=ui()
    lookup(prompt,("Ganho escolhido de ",))
    positive=lookup([n for n in prompt if n["class"]=="android.widget.Button"],("Ativar","ATIVAR"))
    assert positive["enabled"]=="false"
    tap("Entendo os riscos")
    tap("Ativar","ATIVAR")

def level(nodes):
    desc=lookup(nodes,("Volume extra solicitado",))["content-desc"]
    numbers=re.findall(r"[0-9]+(?:[.,][0-9]+)?",desc)
    return int(numbers[0]),float(numbers[1].replace(",","."))

def normal(nodes):
    return lookup(nodes,("Mídia do Android •",))["text"]

def test():
    assert "1" in (shell("getprop","ro.kernel.qemu"),shell("getprop","ro.boot.qemu"))
    shell("am","start","-W","-n","org.androidguardian.fixture/.Player")
    device.wait_fixture()
    shell("settings","put","system","screen_off_timeout","900000")
    device.enter()
    if NX:
        tap("Booster")
        picture("booster-panel")
        lookup(ui(),("Microfone desligado",))
        slide("Sensibilidade de detecção",.85)
        threshold=lookup([n for n in ui() if "Limiar" in n["text"]],tuple(str(i)+"%" for i in range(75,101)))
        assert not device.service(), "Sensitivity started recording"
        print("Threshold before reset",threshold["text"])
        tap("Restaurar 50%")
        lookup(ui(),("50%  ·  Limiar -42 dBFS",))
        print("PASS: sensitivity changes and resets without opening the microphone")
    # Reproduce the screenshot with no playback. No high-volume playback in the test.
    slide(NORMAL,.995)
    time.sleep(1)
    screen=ui()
    print("Initial",options(screen))
    lookup(screen,("Volume normal do Android: 100 por cento",))
    for label in [UP,EXTRA]:
        assert lookup(screen,(label,))["enabled"]=="true"
    assert level(screen)==(0,0.)
    picture("booster-before")
    tap(UP)
    lookup(ui(),("Ganho escolhido de 1%",))
    tap("Cancelar","CANCELAR")
    assert level(ui())==(0,0.)
    assert "PLAY command" not in device.player()
    print("PASS: plus works at 100% normal, cancellation leaves zero and no playback")
    slide(NORMAL,.32)
    time.sleep(1)
    screen=ui()
    prior=normal(screen)
    assert "100 por cento" not in lookup(screen,("Volume normal do Android",))["content-desc"]
    slide(EXTRA,.3)
    confirm()
    waiting=ui()
    selected,confirmed=level(waiting)
    print("Waiting",options(waiting))
    assert 15<=selected<=40 and confirmed==0, (selected,confirmed)
    assert "PLAY command" not in device.player()
    picture("booster-waiting")
    tap("Tocar música")
    device.assert_playing(1)
    time.sleep(1.4)
    active=ui()
    print("Playing",options(active))
    picture("booster-active")
    requested,db=level(active)
    assert requested==selected and 0<db<=6.02,(requested,db)
    assert normal(active)==prior
    print("PASS: queued bar value applied, confirmed by Android",requested,db,prior)
    tap(UP)
    higher=ui()
    assert level(higher)[0]==selected+1 and level(higher)[1]>db and normal(higher)==prior
    tap(DOWN)
    assert level(ui())==(selected,db)
    if NX:
        tap("Zerar ganho extra")
        assert level(ui())==(0,0.) and normal(ui())==prior
        tap(UP)
        assert level(ui())[0]==1
        print("PASS: bypass cleared the effect without changing stream volume")
    slide(EXTRA,.01)
    assert level(ui())==(0,0.)
    tap("Desativar Booster")
    assert level(ui())==(0,0.)
    print("PASS: plus, minus, zero and off independent of media volume")
    tap(UP)
    confirm()
    time.sleep(.8)
    direct=ui()
    print("Plus during playback",options(direct))
    assert level(direct)[0]==1 and level(direct)[1]>0 and normal(direct)==prior
    tap("Pausar música")
    time.sleep(2)
    ended=ui()
    assert level(ended)==(0,0.) and normal(ended)==prior
    assert not device.service()
    print("PASS: a single step starts on a live track, then clears on pause")
    # This APK has no Shizuku on the clean emulator. No player session must mean
    # zero gain while the recorder and the external player's clock keep running.
    for permission in ["RECORD_AUDIO","POST_NOTIFICATIONS"]:
        shell("pm","grant",device.PKG,"android.permission."+permission)
    tap("Iniciar gravador ao tocar")
    tap("Tocar música")
    time.sleep(3)
    assert device.service(),options(ui())
    ready=ui()
    if NX:
        lookup(ready,("Pico  ·  48000 Hz  ·  PCM16",))
        print("PASS: live microphone format visible")
    lookup(ready,("Gravador ativado",))
    for label in [UP,EXTRA,"Ativar Booster"]:
        assert lookup(ready,(label,))["enabled"]=="true",label
    before=len(device.player())
    tap(UP)
    confirm()
    safe=ui()
    reason=lookup(safe,("Sessão da música não encontrada",))["text"]
    assert "Shizuku" in reason,reason
    assert level(safe)==(0,0.) and normal(safe)==prior
    assert device.service()
    lookup(safe,("Gravador ativado",))
    # Check the same player for two minutes after refusal, including real input reads.
    began=time.monotonic()
    while time.monotonic()-began<121:
        assert device.service(),"microphone stopped after unavailable session"
        time.sleep(3)
    log=device.player()
    fresh=log[before:]
    heads=re.findall(r"state=(\d+) head=(\d+)",fresh)
    assert len({pos for state,pos in heads if state=="3"})>1,fresh[-400:]
    assert all(state=="3" for state,_ in heads)
    times=list(map(int,re.findall(r"state=3 head=\d+ ms=(\d+)",fresh)))
    assert len(times)>120 and times[-1]-times[0]>=120000,times[-4:]
    assert max(b-a for a,b in zip(times,times[1:]))<3000
    for i in range(len(heads)-3):
        assert len({p for _,p in heads[i:i+4]})>1,heads[i:i+4]
    trace=shell("logcat","-d","-s","GuardianContinuity:I")
    reads=re.findall(r"elapsedMs=(\d+) samples=(\d+) maxGapMs=(\d+) ready=true waiting=false focus=false",trace)
    assert len(reads)>=110 and int(reads[-1][0])-int(reads[0][0])>=120000,trace[-600:]
    assert all(int(n)>0 and int(gap)<2000 for _,n,gap in reads)
    assert trace.count("start original=")==1 and "stop elapsedMs=" not in trace
    print("PASS: no session, playback ms",times[-1]-times[0],"mic ms",reads[-1][0])
    assert log.count("PLAY command")==2 and log.count("PAUSE command")==1
    print("PASS: with no session, no global gain, live mic and external playback continue")
    picture("booster-recorder")
    tap("Pausar música")
    time.sleep(1)
    assert device.service(), "Pause must leave the authorized recorder running"
    lookup(ui(),("Gravador ativado",))
    tap("Iniciar gravador ao tocar")
    time.sleep(1)
    assert not device.service(), "Explicit microphone off must stop capture"
    print("PASS: media pause is independent of explicit recorder shutdown")

try:
    test()
except Exception:
    picture("booster-error")
    print("Failure screen",options(ui()))
    print(shell("logcat","-d","-b","crash")[-800:])
    print("\n".join(l[-200:] for l in shell("logcat","-d","-t","1500").splitlines()
        if "Loudness" in l or "AudioEffect" in l or "createEffect" in l)[-1500:])
    raise
