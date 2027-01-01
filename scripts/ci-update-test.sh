#!/usr/bin/env bash
# Runs in the CI emulator: installs the old build, lets the app update itself, checks the result.
set -x
pkg=kg.com.pixelberry.scanremote
mkdir -p shots
shot() { adb exec-out screencap -p > "shots/$1.png"; }
ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml; }
version() { adb shell dumpsys package $pkg | grep -m1 -oE 'versionCode=[0-9]+'; }
tap_text() {
  ui > ui.xml
  xy=$(python3 - "$1" <<'P'
import re, sys
s = open('ui.xml', encoding='utf-8').read()
for n in re.findall(r'<node [^>]*>', s):
    t = re.search(r' text="([^"]*)"', n)
    if t and re.fullmatch(sys.argv[1], t.group(1), re.I):
        a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
        print((a + c) // 2, (b + d) // 2); break
P
)
  [ -n "$xy" ] && adb shell input tap $xy
}
python3 -m http.server --directory served 8900 >/dev/null 2>&1 &
server=$!
# Left running, it would keep the whole job from finishing.
trap 'kill $server' EXIT
adb shell settings put global window_animation_scale 0
adb install -r old.apk
adb shell appops set $pkg REQUEST_INSTALL_PACKAGES allow
adb reverse tcp:8900 tcp:8900
adb logcat -c
adb shell am start -W -n $pkg/.ui.MainActivity
sleep 12; shot 1-offer
ui | grep -oE ' text="[^"]+"'
adb shell input keyevent 20; adb shell input keyevent 23
sleep 3; shot 2-progress
for i in 1 2 3 4 5 6; do sleep 4; [ "$(version)" = versionCode=99 ] && break; tap_text 'update|install'; done
shot 3-after
sleep 8
echo "RESULT $(version)"
adb shell dumpsys activity services $pkg | grep -E "ServiceRecord|isForeground" | head
adb shell am start -W -n $pkg/.ui.MainActivity; sleep 6; shot 4-new
ui | grep -oE ' text="[^"]+"'
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: |Updater|UpdateReceiver|RemoteService|RemoteWebServer" | tail -40
# "Open settings" must really bring another page to the front
tap_text 'open settings'; sleep 6
echo "SETTINGS $(adb shell dumpsys activity activities | grep -m1 -i resumedactivity)"
adb shell am start -W -n $pkg/.ui.MainActivity
# Let the app switch its own control on, as the owner can allow over adb, then restart
adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS
sleep 50; echo "SWITCH $(adb shell settings get secure enabled_accessibility_services)"
echo "WITH CONTROL"; ui | grep -oE ' text="[^"]+"' | head -4
adb shell input keyevent 3
adb reboot; adb wait-for-device; timeout 150 bash -c 'until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d "\r")" = 1 ]; do sleep 3; done'
card=no
for i in $(seq 1 30); do
  if adb shell dumpsys window windows | grep -q ScanRemoteCard; then card=yes; shot 5-card; break; fi
  sleep 2
done
echo "CARD AFTER REBOOT $card"
adb shell dumpsys activity activities | grep -m1 -i resumedactivity
sleep 20; adb shell dumpsys window windows | grep -q ScanRemoteCard && echo "CARD STILL THERE" || echo "CARD GONE"
echo "AFTER REBOOT pid=$(adb shell pidof $pkg)"
adb forward tcp:8765 tcp:8765; echo "PAGE $(curl -s -m 8 -o /dev/null -w '%{http_code}' http://127.0.0.1:8765/)"

# An app that does not answer must not cut the phone off
adb root; sleep 4; adb wait-for-device
hang() {
  adb forward tcp:8765 tcp:8765
  adb shell am start -W -n $pkg/.ui.MainActivity; sleep 5
  pin=$(ui | grep -oE 'text="[0-9]{3} [0-9]{3}"' | tr -dc 0-9); sleep 12
  adb shell am start -W -a android.settings.SETTINGS; sleep 4
  adb shell 'kill -STOP $(pidof com.android.settings)'
  python3 scripts/ci-hang-test.py "$1" "$pin"; code=$?
  adb shell 'kill -CONT $(pidof com.android.settings)'; adb shell am force-stop com.android.settings
  return $code
}
hang new; hang_new=$?
if [ -f compare.apk ]; then
  adb install -r -d compare.apk; adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS
  adb shell am start -W -n $pkg/.ui.MainActivity; sleep 50; hang old
  adb install -r served/ScanRemote.apk
fi
[ "$(version)" = versionCode=99 ] && [ "$card" = yes ] && [ "$hang_new" = 0 ]
