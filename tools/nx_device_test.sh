#!/usr/bin/env bash
# Only run inside a disposable Android AVD. No physical device is targeted.
set -euo pipefail
pkg=org.androidguardian.app.nx49escudo
[[ "$(adb shell getprop ro.boot.qemu)" == 1 || "$(adb shell getprop ro.kernel.qemu)" == 1 ]]
if [[ "$1" == external ]] && adb shell pm path org.androidguardian.app.nx49volume | grep -q '^package:'; then
    pkg=org.androidguardian.app.nx49volume
fi
adb shell pm path "$pkg" | grep '^package:'
adb shell settings put system screen_off_timeout 900000
case "$1" in
  android13)
    [[ "$(adb shell getprop ro.build.version.sdk)" == 33 ]]
    python3 -u tools/nx_phone_test.py
    ;;
  bluetooth)
    adb shell wm density 300
    adb shell wm size 900x3500
    adb shell svc bluetooth enable
    python3 -u tools/bluetooth_device_test.py "$pkg"
    python3 -u tools/nx_phone_test.py
    ;;
  universal)
    adb shell wm density 400
    adb shell wm size 900x1950
    (cd tools/youtube-test && bash fixture.sh)
    adb install "$RUNNER_TEMP/player-dex/player.apk"
    python3 -u tools/universal_device_test.py
    ;;
  external)
    # Keep both the Booster and microphone controls visible with 1:1 input coordinates.
    adb shell wm density 160
    adb shell wm size 540x2400
    sleep 5
    (cd tools/youtube-test && bash fixture.sh)
    adb install "$RUNNER_TEMP/player-dex/player.apk"
    python3 -u tools/booster_device_test.py "$pkg"
    ;;
  normal|original)
    adb shell pm grant "$pkg" android.permission.RECORD_AUDIO
    adb shell pm grant "$pkg" android.permission.POST_NOTIFICATIONS
    adb install probe/*.apk
    adb logcat -c
    adb shell am instrument -w -e mode "$1" "$pkg.test/org.androidguardian.app.RecorderBoosterProbe" | tee "$RUNNER_TEMP/probe.txt"
    adb logcat -d -s GuardianContinuity:I > "$RUNNER_TEMP/continuity.txt"
    tail -6 "$RUNNER_TEMP/continuity.txt"
    grep -F 'probe=PASS_RECORDER_AND_BOOSTER' "$RUNNER_TEMP/probe.txt"
    grep -F 'checks=PASS_REAL_GAIN_AND_RECORDING' "$RUNNER_TEMP/probe.txt"
    python3 - "$RUNNER_TEMP/continuity.txt" <<'PY'
import re,sys
data=open(sys.argv[1]).read()
assert data.count("start original=")==1 and "reopening dead recorder" not in data
rows=[tuple(map(int,m)) for m in re.findall(r'elapsedMs=(\d+) samples=(\d+) maxGapMs=(\d+) ready=true waiting=false focus=false',data)]
assert len(rows)>110 and rows[-1][0]-rows[0][0]>=120000, (len(rows),data[-600:])
assert all(n>0 and gap<2000 for t,n,gap in rows)
assert all(0<b[0]-a[0]<2800 for a,b in zip(rows,rows[1:]))
print("PASS: continuous microphone reads ms",rows[-1][0]-rows[0][0],"max gap ms",max(r[2] for r in rows))
PY
    ;;
  *) exit 2 ;;
esac
