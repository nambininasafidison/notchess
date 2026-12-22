#!/usr/bin/env bash
# Fails if Android 9 and later would see the APK as signed with the public debug key.
#
#   tools/check-signature.sh notchess.apk
set -euo pipefail
APKSIGNER="${APKSIGNER:-$(ls -d "${ANDROID_HOME:?}"/build-tools/*/apksigner | sort -V | tail -1)}"
certs=$("$APKSIGNER" verify --min-sdk-version 28 --print-certs "$1")
grep "certificate DN" <<<"$certs"
# What Android 9 and later read is the last signer of the newest scheme.
if grep "certificate DN" <<<"$certs" | tail -1 | grep -q "Android Debug"; then
  echo "::error::$1 is signed with the public debug key." >&2
  exit 1
fi
