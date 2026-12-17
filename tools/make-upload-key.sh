#!/usr/bin/env bash
# Creates the Play Store upload key (once), on your own computer, and prints the values
# to store as GitHub secrets. Keep the .jks file and the password somewhere safe:
# without them you cannot publish updates.
set -euo pipefail

OUT="${1:-notchess-upload.jks}"
ALIAS="notchess"
if [ -e "$OUT" ]; then
  echo "$OUT already exists: not overwritten." >&2
  exit 1
fi
read -r -s -p "Password for the key (at least 6 characters): " PASSWORD
echo
keytool -genkeypair -v -keystore "$OUT" -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PASSWORD" -keypass "$PASSWORD" -dname "CN=Notchess"
echo
echo "Key created: $OUT"
echo "Add these secrets in GitHub (Settings > Secrets and variables > Actions):"
echo "  NOTCHESS_KEYSTORE_BASE64   = the output of: base64 -w0 $OUT"
echo "  NOTCHESS_KEYSTORE_PASSWORD = your password"
echo "  NOTCHESS_KEY_ALIAS         = $ALIAS"
echo "  NOTCHESS_KEY_PASSWORD      = your password"
