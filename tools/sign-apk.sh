#!/usr/bin/env bash
# Signs an APK with the app's private key, in a way that installs over the versions
# signed with the old public key (up to 2.2.0), without losing the player's data:
# Android 9 and later follow the proof of rotation from one key to the other; Android 8
# only knows the old key. Afterwards, Android 9 and later refuse an APK signed with the
# old key alone.
#
#   NOTCHESS_KEYSTORE=... NOTCHESS_KEYSTORE_PASSWORD=... NOTCHESS_KEY_ALIAS=... NOTCHESS_KEY_PASSWORD=... \
#     tools/sign-apk.sh in.apk out.apk
set -euo pipefail

IN="$1"
OUT="$2"
OLD_KEYSTORE="$(cd "$(dirname "$0")/.." && pwd)/app/debug.keystore"
: "${NOTCHESS_KEYSTORE:?}" "${NOTCHESS_KEYSTORE_PASSWORD:?}" "${NOTCHESS_KEY_ALIAS:?}" "${NOTCHESS_KEY_PASSWORD:?}"
export NOTCHESS_KEYSTORE_PASSWORD NOTCHESS_KEY_PASSWORD

APKSIGNER="${APKSIGNER:-$(ls -d "${ANDROID_HOME:?}"/build-tools/*/apksigner | sort -V | tail -1)}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

OLD=(--ks "$OLD_KEYSTORE" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android)
NEW=(--ks "$NOTCHESS_KEYSTORE" --ks-key-alias "$NOTCHESS_KEY_ALIAS" --ks-pass env:NOTCHESS_KEYSTORE_PASSWORD --key-pass env:NOTCHESS_KEY_PASSWORD)

# The old key vouches for the new one; it keeps no right to replace the app afterwards.
"$APKSIGNER" rotate --out "$WORK/lineage" \
  --old-signer "${OLD[@]}" --set-rollback false \
  --new-signer "${NEW[@]}"
"$APKSIGNER" sign --in "$IN" --out "$OUT" \
  --lineage "$WORK/lineage" --rotation-min-sdk-version 28 \
  "${OLD[@]}" --next-signer "${NEW[@]}"
rm -f "$OUT.idsig"
"$APKSIGNER" verify --verbose --print-certs "$OUT" | grep -v "^WARNING"
