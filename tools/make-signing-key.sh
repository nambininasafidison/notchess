#!/usr/bin/env bash
# Creates the app's private signing key (once), on your own computer, and stores it in
# the repository's GitHub secrets, or prints what to store. See docs/SIGNATURE.md.
#
#   tools/make-signing-key.sh [notchess-key.jks]
#
# Keep the .jks file and its password in two safe places: without them, no update can
# ever be installed over the published app.
set -euo pipefail

OUT="${1:-$HOME/notchess-key.jks}"
ALIAS="notchess"
REPO="nambininasafidison/notchess"

command -v keytool >/dev/null || { echo "Java is needed (keytool): https://adoptium.net" >&2; exit 1; }
if [ -e "$OUT" ]; then
  echo "$OUT already exists: not overwritten." >&2
  exit 1
fi
if root=$(git rev-parse --show-toplevel 2>/dev/null); then
  case "$(cd "$(dirname "$OUT")" && pwd)/" in
    "$root"/*) echo "Keep the key out of the repository, which is public." >&2; exit 1 ;;
  esac
fi

read -r -s -p "New password for the key (at least 12 characters): " PASSWORD; echo
[ "${#PASSWORD}" -ge 12 ] || { echo "Too short." >&2; exit 1; }
read -r -s -p "Same password again: " AGAIN; echo
[ "$PASSWORD" = "$AGAIN" ] || { echo "The two passwords differ." >&2; exit 1; }

# The password goes through the environment, not the command line, which other programs can read.
export PASSWORD
keytool -genkeypair -keystore "$OUT" -storetype PKCS12 -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 36500 \
  -storepass:env PASSWORD -dname "CN=Notchess"
chmod 600 "$OUT"
echo "Key created: $OUT"
echo

if command -v gh >/dev/null && gh auth status >/dev/null 2>&1; then
  read -r -p "Store it now in the secrets of $REPO? [y/N] " answer
  if [ "$answer" = y ] || [ "$answer" = Y ]; then
    base64 <"$OUT" | tr -d '\n' | gh secret set NOTCHESS_KEYSTORE_BASE64 --repo "$REPO"
    printf %s "$PASSWORD" | gh secret set NOTCHESS_KEYSTORE_PASSWORD --repo "$REPO"
    printf %s "$PASSWORD" | gh secret set NOTCHESS_KEY_PASSWORD --repo "$REPO"
    printf %s "$ALIAS" | gh secret set NOTCHESS_KEY_ALIAS --repo "$REPO"
    echo "Done. Keep $OUT and its password in two safe places."
    exit 0
  fi
fi

base64 <"$OUT" | tr -d '\n' >"$OUT.base64.txt"
chmod 600 "$OUT.base64.txt"
cat <<TEXT
Add these four secrets on https://github.com/$REPO/settings/secrets/actions
  NOTCHESS_KEYSTORE_BASE64    the whole content of $OUT.base64.txt
  NOTCHESS_KEYSTORE_PASSWORD  your password
  NOTCHESS_KEY_PASSWORD       your password
  NOTCHESS_KEY_ALIAS          $ALIAS
Then delete $OUT.base64.txt, and keep $OUT and its password in two safe places.
TEXT
