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
tap "Step 4 of 4: keep him running"
sleep 2
shot 2-autostart
tap "IT IS DONE"
[ -z "$XY" ] && tap "It is done"
sleep 6
shot 3-ready

echo "== daily call" >> $O/state.txt
adb root; sleep 3; adb wait-for-device
adb shell settings put global auto_time 0
adb shell date -u "$(date -u +%m%d)1658$(date -u +%Y).30"
tap "Daily call: off"
sleep 2
shot 4-pick-time
tap "OK"
sleep 2
tap "Daily call: 17:00"
sleep 1
adb shell input keyevent 4
T0=$(date +%s)
DAILY=no
for i in $(seq 1 60); do
  if adb shell dumpsys activity activities | grep -m1 -E "topResumed|ResumedActivity" | grep -q RingActivity; then DAILY=yes; break; fi
  [ $i = 2 ] && adb shell input keyevent 223
  sleep 5
done
note "daily rang=$DAILY at $(adb shell date +%H:%M:%S | tr -d '\r')"
shot 5-daily
tap "Answer"
sleep 18
adb shell input keyevent 3
sleep 2
adb shell date -u "$(date -u +%m%d%H%M%Y.%S)"
adb shell input keyevent 224; adb shell input swipe 500 1800 500 400 300; adb shell input text 1234; adb shell input keyevent 66; sleep 2

echo "== asleep, locked, app closed" >> $O/state.txt
adb shell input keyevent 3
sleep 2
adb shell am kill $P
adb shell dumpsys battery unplug
adb shell input keyevent 223
sleep 6
adb shell dumpsys deviceidle force-idle
awake "before the call:"
shot 6-asleep
bash .github/test-call.sh "test-$(date +%s)"
T0=$(date +%s)
note "call sent"
RANG=0
for i in $(seq 1 130); do
  if adb shell dumpsys activity activities | grep -m1 -E "topResumed|ResumedActivity" | grep -q RingActivity; then
    RANG=$((RANG + 1))
    note "ring $RANG after $(( $(date +%s) - T0 )) seconds, heard: $(adb shell run-as $P cat shared_prefs/chairman.xml | grep -oE '"seen">[^<]*' | tr -d '\r')"
    adb shell dumpsys audio | grep -E "USAGE_NOTIFICATION_RINGTONE" | head -1 | cut -c1-120 >> $O/state.txt
    if [ $RANG = 1 ]; then shot 7-ringing; tap "Answer"; sleep 20; shot 8-answer; adb shell input keyevent 3; adb shell input keyevent 223; sleep 6; adb shell dumpsys deviceidle force-idle; awake "asleep again:"; else shot 9-ringing-again; break; fi
  fi
  sleep 7
done
adb logcat -d | grep -E "FATAL|AndroidRuntime|$P" | cut -c1-240 | tail -60 > $O/log.txt
for f in $O/*.png; do convert "$f" -resize 360x "$f" || true; done
cat $O/state.txt
[ "$RANG" = 2 ] && [ "$DAILY" = yes ]
