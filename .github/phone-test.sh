#!/bin/bash
# Talks to him inside the app, checks that his voice makes a sound, and rings the phone while it is locked and asleep.
P=com.zeusclaup.chairman
O=shots
mkdir -p $O
rm -f ring-now
python3 .github/pretend-server.py &
SERVER=$!
adb install -r Test.apk
for g in POST_NOTIFICATIONS RECORD_AUDIO; do adb shell pm grant $P android.permission.$g || true; done
adb shell appops set $P USE_FULL_SCREEN_INTENT allow || true
adb shell dumpsys deviceidle whitelist +$P
adb shell cmd media_session volume --stream 3 --set 8 || true
adb logcat -c

GOOD=yes
shot() { adb exec-out screencap -p > "$O/$1.png"; }
screen() { adb shell rm -f /sdcard/u.xml; adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml > $O/u.xml 2>/dev/null; }
note() { echo "$*" | tee -a $O/state.txt; }
want() { if [ "$2" = yes ]; then note "PASS $1"; else note "FAIL $1"; GOOD=no; fi; }
tap() { for k in 1 2 3; do screen; XY=$(python3 .github/tap.py "$1"); [ -n "$XY" ] && break; sleep 2; done; [ -n "$XY" ] && adb shell input tap $XY || note "no button '$1'"; }
sees() { for k in 1 2 3 4 5; do screen; grep -q "$1" $O/u.xml && { echo yes; return; }; sleep 2; done; echo no; }
top() { adb shell dumpsys activity activities | grep -m1 -E "topResumed|ResumedActivity" | grep -q "$1" && echo yes || echo no; }
heard() { adb logcat -d -s Chairman:I | grep -c "voice speaks"; }
rings() { for i in $(seq 1 $1); do [ $(top RingActivity) = yes ] && { echo yes; return; }; sleep 3; done; echo no; }

note "== first use"
adb shell am start -W -n $P/.MainActivity; sleep 5
shot 01-first
tap "Call him"; sleep 2; shot 02-code
adb shell input text WRONG99; tap "Connect"; sleep 3; tap "CONNECT" >/dev/null; want "a wrong code is refused" $(sees "did not work")
shot 03-wrong
tap "Your code"; adb shell input text GOOD123; sleep 1; tap "Connect"; sleep 4
tap "Step 6 of 6: keep him running"; sleep 2; tap "It is done"; sleep 5
shot 04-home
want "home screen is ready" $(sees "He can ring this phone")

note "== his voice"
tap "Check his voice"; sleep 14; shot 05-voice
PEAK=$(adb logcat -d -s Chairman:I | grep -oE "voice peak [0-9]+" | tail -1 | grep -oE "[0-9]+$")
note "loudest point of his voice: ${PEAK:-none} of 32767"
want "his voice makes a sound" $([ "${PEAK:-0}" -gt 1000 ] && echo yes || echo no)
want "it asks whether he was heard" $(sees "Did you hear him")
tap "Yes"; sleep 1

note "== call him"
N=$(heard); T=$(date +%s%N); tap "Call him"
for i in $(seq 1 40); do [ $(heard) -gt $N ] && break; sleep .3; done
note "he spoke $(( ($(date +%s%N) - T) / 1000000 )) ms after the search for the button began"
want "Call him speaks at once" $([ $(heard) -gt $N ] && echo yes || echo no)
want "the call is inside the app" $(top CallActivity)
adb shell dumpsys audio | grep -E "state:started" | grep -E "SPEECH|MEDIA" | head -2 >> $O/state.txt
shot 06-call; sleep 7; shot 07-listening
tap "Type to him"; adb shell input text "I%swill%ssell%sair"; sleep 1; N=$(heard); shot 08-typing; tap "Send"; sleep 5
want "typing brings an answer" $(sees "a better one")
want "the answer is spoken" $([ $(heard) -gt $N ] && echo yes || echo no)
shot 09-answer
adb shell input keyevent 4; sleep 1; [ $(top CallActivity) = yes ] && tap "End"; sleep 2
tap "Write to him"; sleep 4; want "writing shows the old talk" $(sees "Old answer"); shot 10-write; tap "Close"; sleep 2

note "== the test ring, with the phone locked"
adb shell locksettings set-pin 1234
tap "Let him ring now"; sleep 1; adb shell input keyevent 223
want "the test button rings a locked phone" $(rings 20)
shot 11-test-ring; N=$(heard); tap "Answer"; sleep 5
want "Answer speaks the test message" $([ $(heard) -gt $N ] && echo yes || echo no)
want "the test message is on the screen" $(sees "This was only a test"); shot 12-test-answer
tap "End"; sleep 2

note "== a real ring: locked, deep sleep, app closed"
adb shell input keyevent 3; adb shell am kill $P; adb shell dumpsys battery unplug; adb shell input keyevent 223; sleep 6; adb shell dumpsys deviceidle force-idle
echo "ring-$(date +%s)" > ring-now; T0=$(date +%s)
want "a real call rings" $(rings 250)
note "it rang after $(( $(date +%s) - T0 )) seconds"
shot 13-ring; want "the reason is on the screen" $(sees "A buyer said yes")
kill $SERVER   # no internet when he answers: the message must be on the phone already
N=$(heard); tap "Answer"; sleep 5; shot 14-message
want "Answer speaks the real message" $([ $(heard) -gt $N ] && echo yes || echo no)
want "the whole message is there without internet" $(sees "very last sentence of my message")
want "it is still inside the app" $(top CallActivity)
sleep 16; shot 15-after; tap "End"; sleep 2

note "== a phone without a voice"
adb shell input keyevent 224; adb shell input swipe 500 1800 500 400 300; adb shell input text 1234; adb shell input keyevent 66; sleep 2
for v in $(adb shell cmd package query-services --brief -a android.intent.action.TTS_SERVICE | grep / | cut -d/ -f1 | tr -d ' \r' | sort -u); do note "voice switched off: $v"; adb shell pm disable-user --user 0 $v >/dev/null; done
adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity; sleep 4
tap "Call him"; sleep 11; want "it says that no voice is installed" $(sees "no voice installed"); shot 16-no-voice
tap "End"; sleep 2; tap "Check his voice"; sleep 12; want "the voice check says it too" $(sees "no voice installed"); shot 17-no-voice-check

adb logcat -d | grep -E "FATAL|AndroidRuntime|Chairman" | cut -c1-260 | tail -80 > $O/log.txt
grep -q "FATAL" $O/log.txt && want "no crash" no || want "no crash" yes
for f in $O/*.png; do convert "$f" -resize 360x "$f" || true; done
[ $GOOD = yes ]
