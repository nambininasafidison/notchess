#!/usr/bin/env bash
# Run by CI once the emulator is up: instrumented tests (real Stockfish,
# a game played by touch), then collects the screenshots and the log.
set -uo pipefail
PKG="io.github.nambininasafidison.chesscoach"
OUT="build/emulator"
mkdir -p "$OUT"

adb logcat -c || true
# Keep the app installed after the tests: its screenshots are in its external folder.
./gradlew :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
status=$?

adb pull "/sdcard/Android/data/$PKG/files/shots" "$OUT/" ||
  echo "No screenshots to collect"
adb logcat -d >"$OUT/logcat.txt" || true
exit $status
