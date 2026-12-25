#!/bin/bash
# Installs the app on a virtual phone, lets a real call come in, then rings a locked phone.
P=com.zeusclaup.chairman
O=shots
mkdir -p $O
adb install -r Chairman.apk
adb shell pm grant $P android.permission.POST_NOTIFICATIONS || true
adb shell appops set $P USE_FULL_SCREEN_INTENT allow || true
adb shell dumpsys deviceidle whitelist +$P
adb logcat -c

shot() { adb exec-out screencap -p > "$O/$1.png"; }
screen() { adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb shell cat /sdcard/u.xml > $O/u.xml; }
top() { adb shell dumpsys activity activities | grep -m2 -E "topResumed|ResumedActivity" >> $O/state.txt; }

echo "== a call that comes from the internet" > $O/state.txt
adb shell am start -W -n $P/.MainActivity
sleep 3
shot 1-first
sleep 14
shot 2-call
top
adb shell dumpsys audio | grep -E "USAGE_NOTIFICATION_RINGTONE" | head -3 >> $O/state.txt
screen
XY=$(python3 .github/tap.py "In 30 minutes")
echo "later button at $XY" >> $O/state.txt
if [ -n "$XY" ]; then adb shell input tap $XY; fi
sleep 2

echo "== a call while the phone is locked" >> $O/state.txt
adb shell am start -n $P/.MainActivity
sleep 3
adb shell input swipe 500 1500 500 500 300
sleep 1
shot 3-home
screen
XY=$(python3 .github/tap.py "Let him ring now")
echo "test button at $XY" >> $O/state.txt
if [ -n "$XY" ]; then adb shell input tap $XY; fi
sleep 1
adb shell input keyevent 26
sleep 2
adb shell dumpsys power | grep -m1 mWakefulness= >> $O/state.txt
sleep 11
adb shell dumpsys power | grep -m1 mWakefulness= >> $O/state.txt
shot 4-locked
top
screen
XY=$(python3 .github/tap.py "Answer")
echo "answer button at $XY" >> $O/state.txt
if [ -n "$XY" ]; then adb shell input tap $XY; fi
sleep 3
shot 5-answer
sleep 16
shot 6-after
top
adb logcat -d | grep -E "AndroidRuntime|chairman" | tail -60 > $O/log.txt
for f in $O/*.png; do convert "$f" -resize 360x "$f" || true; done
cat $O/state.txt
exit 0
