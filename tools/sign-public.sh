#!/usr/bin/env bash
# Signs an APK with the public debug key alone, for the tests of tools/ci-update.sh.
#
#   tools/sign-public.sh in.apk out.apk
set -euo pipefail
APKSIGNER="${APKSIGNER:-$(ls -d "${ANDROID_HOME:?}"/build-tools/*/apksigner | sort -V | tail -1)}"
"$APKSIGNER" sign --in "$1" --out "$2" --ks "$(cd "$(dirname "$0")/.." && pwd)/app/debug.keystore" \
  --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android
rm -f "$2.idsig"
