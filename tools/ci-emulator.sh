#!/usr/bin/env bash
# Lancé par la CI une fois l'émulateur démarré : tests instrumentés (vrai Stockfish,
# partie jouée au doigt), puis récupération des captures et du journal.
set -uo pipefail
PKG="io.github.nambininasafidison.chesscoach"
OUT="build/emulator"
mkdir -p "$OUT"

adb logcat -c || true
# Garder l'app installée après les tests : ses captures sont dans son dossier externe.
./gradlew :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
status=$?

adb pull "/sdcard/Android/data/$PKG/files/shots" "$OUT/" ||
  echo "Pas de captures à récupérer"
adb logcat -d >"$OUT/logcat.txt" || true
exit $status
