#!/usr/bin/env bash
set -euo pipefail

SERIAL="${1:-emulator-5554}"
ADB="${ADB:-${ANDROID_HOME:-$HOME/Android/Sdk}/platform-tools/adb}"
APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
PKG="com.googlefitmute"
NOTIF_SVC="${PKG}/${PKG}.service.FitNotificationListenerService"
ACC_SVC="${PKG}/${PKG}.service.FitAccessibilityService"

get_music_volume() {
    "$ADB" -s "$SERIAL" shell cmd media_session volume --stream 3 --get \
        | grep -oE 'volume is [0-9]+' \
        | awk '{print $3}'
}

assert_volume() {
    local expected="$1"
    local label="$2"
    local actual
    actual="$(get_music_volume)"
    echo "[$label] STREAM_MUSIC volume=$actual (expected=$expected)"
    if [ "$actual" != "$expected" ]; then
        echo "FAIL: $label expected $expected but got $actual" >&2
        exit 1
    fi
}

echo "==> Installing $APK_PATH on $SERIAL"
"$ADB" -s "$SERIAL" install -r "$APK_PATH"

echo "==> Enabling Notification Listener and Accessibility Service"
"$ADB" -s "$SERIAL" shell cmd notification allow_listener "$NOTIF_SVC"
"$ADB" -s "$SERIAL" shell settings put secure enabled_accessibility_services "$ACC_SVC"
"$ADB" -s "$SERIAL" shell settings put secure accessibility_enabled 1

sleep 2

echo "==> Checking service bindings"
"$ADB" -s "$SERIAL" shell dumpsys notification --noredact | grep -q "FitNotificationListenerService" \
    || { echo "FAIL: FitNotificationListenerService not registered in dumpsys notification" >&2; exit 1; }
"$ADB" -s "$SERIAL" shell dumpsys accessibility | grep -q "FitAccessibilityService" \
    || { echo "FAIL: FitAccessibilityService not bound in dumpsys accessibility" >&2; exit 1; }
echo "OK: Both services registered/bound"

echo "==> Launching MainActivity"
"$ADB" -s "$SERIAL" logcat -c
"$ADB" -s "$SERIAL" shell am start -W -n "${PKG}/.ui.MainActivity"

echo "==> Reading initial STREAM_MUSIC volume"
INITIAL_VOL="$(get_music_volume)"
echo "Initial STREAM_MUSIC volume=$INITIAL_VOL"
if [ -z "$INITIAL_VOL" ] || [ "$INITIAL_VOL" -le 0 ]; then
    echo "FAIL: initial STREAM_MUSIC volume must be > 0 (got '$INITIAL_VOL')" >&2
    exit 1
fi

echo "==> Session 1: start workout"
"$ADB" -s "$SERIAL" shell am broadcast -a "${PKG}.DEBUG_WORKOUT_EVENT" -n "${PKG}/.debug.DebugWorkoutBroadcastReceiver" --es action start --es key session-1 >/dev/null
sleep 1
assert_volume 0 "Session 1 started"

echo "==> Session 1: stop workout"
"$ADB" -s "$SERIAL" shell am broadcast -a "${PKG}.DEBUG_WORKOUT_EVENT" -n "${PKG}/.debug.DebugWorkoutBroadcastReceiver" --es action stop >/dev/null
sleep 1
assert_volume "$INITIAL_VOL" "Session 1 stopped"

echo "==> Session 2: start workout"
"$ADB" -s "$SERIAL" shell am broadcast -a "${PKG}.DEBUG_WORKOUT_EVENT" -n "${PKG}/.debug.DebugWorkoutBroadcastReceiver" --es action start --es key session-2 >/dev/null
sleep 1
assert_volume 0 "Session 2 started"

echo "==> Session 2: stop workout"
"$ADB" -s "$SERIAL" shell am broadcast -a "${PKG}.DEBUG_WORKOUT_EVENT" -n "${PKG}/.debug.DebugWorkoutBroadcastReceiver" --es action stop >/dev/null
sleep 1
assert_volume "$INITIAL_VOL" "Session 2 stopped"

echo "==> FitMuteService logs:"
"$ADB" -s "$SERIAL" logcat -d -s FitMuteService

echo "PASS: Emulator verification succeeded on $SERIAL"
