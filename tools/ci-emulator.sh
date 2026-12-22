#!/usr/bin/env bash
# Run by CI once the emulator is up: instrumented tests (real Stockfish,
# a game played by touch), then collects the screenshots and the log.
set -uo pipefail
PKG="io.github.nambininasafidison.notchess"
OUT="build/emulator"
mkdir -p "$OUT"

# Screen awake and unlocked, no system dialog on top: otherwise touch injection
# can be refused ("Failed to inject touch input").
ready_screen() {
  adb shell svc power stayon true || true
  adb shell input keyevent KEYCODE_WAKEUP || true
  adb shell wm dismiss-keyguard || true
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null || true
}
adb shell settings put system screen_off_timeout 2147483647 || true
adb logcat -c || true
ready_screen
# Keep the app installed after the tests: its screenshots are in its external folder.
./gradlew :app:connectedGithubDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
status=$?
if [ $status -ne 0 ]; then
  # One more try: the emulator sometimes refuses the first touches after boot.
  echo "Instrumented tests failed, retrying once"
  sleep 20
  ready_screen
  ./gradlew :app:connectedGithubDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
  status=$?
fi

adb pull "/sdcard/Android/data/$PKG/files/shots" "$OUT/" ||
  echo "No screenshots to collect"
adb logcat -d >"$OUT/logcat.txt" || true
exit $status
