#!/usr/bin/env bash
# Run by CI on main: publishes the signed APK as the "latest" pre-release and, the first
# time for a version, as its own release. Each of them has two files, no more:
#
#   notchess.apk                 the whole app, for a first installation
#   notchess-from-<version>.patch  only what changed: the app takes it by itself to update,
#                                from this version or any later one (see core/.../update/ApkPatch.kt)
#
#   GH_TOKEN=... GITHUB_SHA=... tools/publish-release.sh notchess.apk
set -euo pipefail

APK="$1"
SINCE=3.0.1 # before it, an app only takes the patch made for its own version
KEEP=8      # versions that one patch can start from
version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

APK_LABEL="Première installation : l'app complète (notchess.apk)"
PATCH_LABEL="Mise à jour : téléchargée par l'app elle-même, rien à ouvrir"

# The versions already published, newest first.
published=$(gh release list --exclude-pre-releases --exclude-drafts --limit 30 --json tagName --jq '.[].tagName' | sed 's/^v//' | sort -Vr)

# Gradle downloads what it needs, and its servers sometimes turn GitHub's machines away.
make_patch() {
  local try
  for try in 1 2 3 4; do
    if ./gradlew -q :core:apkPatch -Pold="$1" -Pnew="$2" -Ppatch="$3"; then return 0; fi
    [ "$try" = 4 ] || sleep $((try * 30))
  done
  return 1
}

# Makes the one patch to $1 in the folder $2, from as many versions before $3 as it can serve
# while it stays small. Without it (a new Stockfish network, for example), the app downloads
# the whole APK.
update_file() {
  local new="$1" folder="$2" before="$3" old olds="" from="" count=0
  mkdir -p "$folder"
  for old in $published; do
    [ "$old" != "$before" ] || continue
    [ "$(printf '%s\n%s\n' "$old" "$SINCE" | sort -V | head -1)" = "$SINCE" ] || break
    count=$((count + 1))
    [ "$count" -le "$KEEP" ] || break
    if [ ! -f "$work/$old.apk" ] && ! gh release download "v$old" --pattern notchess.apk --output "$work/$old.apk"; then
      echo "::warning::Notchess $old could not be downloaded" >&2
      break
    fi
    olds="${olds:+$olds:}$work/$old.apk"
    if ! make_patch "$olds" "$(realpath "$new")" "$work/try.patch" >&2; then
      echo "::warning::No patch from $old" >&2
      break
    fi
    if [ "$(($(stat -c %s "$work/try.patch") * 2))" -ge "$(stat -c %s "$new")" ]; then break; fi
    mv "$work/try.patch" "$work/best.patch"
    from="$old"
  done
  [ -n "$from" ] || return 0
  mv "$work/best.patch" "$folder/notchess-from-$from.patch"
  echo "$folder/notchess-from-$from.patch"
}

files=("$APK#$APK_LABEL")
patch=$(update_file "$APK" "$work/new" "")
[ -z "$patch" ] || files+=("$patch#$PATCH_LABEL")

gh release delete latest --yes --cleanup-tag || true
gh release create latest "${files[@]}" \
  --title "Notchess $version · latest" \
  --notes "Version $version, APK construit automatiquement depuis main (${GITHUB_SHA::7})." \
  --prerelease

# Later pushes leave a version as it is; they only add its patch if it could not be made.
if grep -qxF "$version" <<<"$published"; then
  if gh release view "v$version" --json assets --jq '.assets[].name' | grep '\.patch$' >/dev/null; then
    echo "v$version is already published."
    exit 0
  fi
  [ -f "$work/$version.apk" ] || gh release download "v$version" --pattern notchess.apk --output "$work/$version.apk"
  patch=$(update_file "$work/$version.apk" "$work/again" "$version")
  if [ -n "$patch" ]; then gh release upload "v$version" "$patch#$PATCH_LABEL"; fi
  echo "v$version is already published${patch:+; its patch is added}."
  exit 0
fi

notes="release-notes/$version.md"
if [ ! -f "$notes" ]; then
  notes="$work/notes.md"
  echo "Notchess $version." >"$notes"
fi

gh release create "v$version" "${files[@]}" \
  --title "Notchess $version" \
  --notes-file "$notes" \
  --target "$GITHUB_SHA"
