#!/usr/bin/env bash
# Run by CI on main: publishes the signed APK as the "latest" pre-release and, the first
# time for a version, as its own release, with the patches from the previous versions
# that the app's updates use (see core/.../update/ApkPatch.kt).
#
#   GH_TOKEN=... GITHUB_SHA=... tools/publish-release.sh notchess.apk
set -euo pipefail

APK="$1"
KEEP=5 # versions to update from with a patch
version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

gh release delete latest --yes --cleanup-tag || true
gh release create latest "$APK" \
  --title "Notchess $version · latest" \
  --notes "Version $version, APK construit automatiquement depuis main (${GITHUB_SHA::7})." \
  --prerelease

# Later pushes leave the app of a version as it is; they only add the patches it lacks.
published=""
if gh release view "v$version" >/dev/null 2>&1; then
  published=$(gh release view "v$version" --json assets --jq '.assets[].name')
  gh release download "v$version" --pattern notchess.apk --output "$work/new.apk"
else
  cp "$APK" "$work/new.apk"
fi

# Gradle downloads what it needs, and its servers sometimes turn GitHub's machines away.
make_patch() {
  local try
  for try in 1 2 3 4; do
    if ./gradlew -q :core:apkPatch -Pold="$1" -Pnew="$2" -Ppatch="$3"; then return 0; fi
    [ "$try" = 4 ] || sleep $((try * 30))
  done
  return 1
}

# A patch missing or too big is no problem: the app then downloads the whole APK.
patches=()
for tag in $(gh release list --exclude-pre-releases --exclude-drafts --limit $((KEEP + 1)) --json tagName --jq '.[].tagName'); do
  old="${tag#v}"
  [ "$old" != "$version" ] || continue
  # Versions before 2.3.0 do not update themselves.
  [ "$(printf '%s\n2.3.0\n' "$old" | sort -V | head -1)" = 2.3.0 ] || continue
  patch="$work/notchess-from-$old.patch"
  if grep -qxF "$(basename "$patch")" <<<"$published"; then continue; fi
  if gh release download "$tag" --pattern notchess.apk --output "$work/old.apk" --clobber &&
    make_patch "$work/old.apk" "$work/new.apk" "$patch" &&
    [ "$(($(stat -c %s "$patch") * 2))" -lt "$(stat -c %s "$work/new.apk")" ]; then
    patches+=("$patch")
  else
    echo "::warning::No patch from $old"
  fi
done

if [ -n "$published" ]; then
  echo "v$version is already published; patches added: ${#patches[@]}."
  [ "${#patches[@]}" = 0 ] || gh release upload "v$version" "${patches[@]}"
  exit 0
fi

notes="release-notes/$version.md"
if [ ! -f "$notes" ]; then
  notes="$work/notes.md"
  echo "Notchess $version." >"$notes"
fi

gh release create "v$version" "$APK" "${patches[@]}" \
  --title "Notchess $version" \
  --notes-file "$notes" \
  --target "$GITHUB_SHA"
