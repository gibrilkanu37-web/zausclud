#!/bin/bash
# The hard case: PIN lock, screen off, deep sleep, app not on the screen. A call comes in over the internet.
P=com.zeusclaup.chairman
O=shots
mkdir -p $O
adb install -r Test.apk
adb shell pm grant $P android.permission.POST_NOTIFICATIONS || true
adb shell appops set $P USE_FULL_SCREEN_INTENT allow || true
adb shell dumpsys deviceidle whitelist +$P
adb shell locksettings set-pin 1234
adb logcat -c

shot() { adb exec-out screencap -p > "$O/$1.png"; }
screen() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > $O/u.xml; }
note() { echo "$*" >> $O/state.txt; }
tap() { screen; XY=$(python3 .github/tap.py "$1"); note "button '$1' at $XY"; if [ -n "$XY" ]; then adb shell input tap $XY; fi; }
awake() { note "$1 $(adb shell dumpsys power | grep -m1 mWakefulness= | tr -d ' \r') locked=$(adb shell dumpsys window | grep -m1 -oE 'mDreamingLockscreen=(true|false)|isKeyguardShowing=(true|false)' | tr -d '\r') doze=$(adb shell dumpsys deviceidle get deep | tr -d '\r')"; }

echo "== setup on a TECNO kind of phone" > $O/state.txt
adb shell am start -W -n $P/.MainActivity
sleep 6
shot 1-step4
tap "Step 4 of 4: stop the phone from closing him"
sleep 2
shot 2-autostart
tap "IT IS DONE"
[ -z "$XY" ] && tap "It is done"
sleep 6
shot 3-ready

echo "== asleep, locked, app closed" >> $O/state.txt
adb shell input keyevent 3
sleep 2
adb shell am kill $P
adb shell dumpsys battery unplug
adb shell input keyevent 223
sleep 6
adb shell dumpsys deviceidle force-idle
awake "before the call:"
shot 4-asleep
bash .github/test-call.sh "test-$(date +%s)"
T0=$(date +%s)
note "call sent"
RANG=no
for i in $(seq 1 75); do
  if adb shell dumpsys activity activities | grep -m1 -E "topResumed|ResumedActivity" | grep -q RingActivity; then RANG=yes; break; fi
  sleep 8
done
note "rang=$RANG after $(( $(date +%s) - T0 )) seconds"
awake "while ringing:"
adb shell dumpsys audio | grep -E "USAGE_NOTIFICATION_RINGTONE" | head -2 >> $O/state.txt
shot 5-ringing
tap "Answer"
sleep 4
shot 6-answer
adb logcat -d | grep -E "FATAL|AndroidRuntime|$P" | cut -c1-240 | tail -60 > $O/log.txt
for f in $O/*.png; do convert "$f" -resize 360x "$f" || true; done
cat $O/state.txt
[ "$RANG" = yes ]
