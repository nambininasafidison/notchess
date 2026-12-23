#!/usr/bin/env bash
# Run by CI once the emulator is up: the app as published, updated to the build under test.
#  1. Version 2.2.0 (signed with the public key) updates to this build (signed with a
#     throwaway private key, through the rotation of tools/sign-apk.sh) and keeps its data.
#  2. Android 9 and later then refuse the same app signed with the public key alone.
#  3. An older version, closed, announces the newest release on GitHub by a notification,
#     which opens the app on it.
#  4. It then downloads the release and installs it.
set -euo pipefail
PKG="io.github.nambininasafidison.notchess"
APKS="dist/update-test"
OUT="build/update"
PREFS="/data/data/$PKG/shared_prefs/notchess.xml"
mkdir -p "$OUT"
SDK=$(adb shell getprop ro.build.version.sdk | tr -d '\r')

finish() {
  status=$?
  adb exec-out screencap -p >"$OUT/end.png" || true
  adb logcat -d >"$OUT/logcat.txt" || true
  exit $status
}
trap finish EXIT

step() { echo; echo "== $*"; }
fail() { echo "::error::Android API $SDK: $*"; exit 1; }
version() { adb shell dumpsys package "$PKG" | tr -d '\r' | sed -n 's/^ *versionName=//p' | head -1; }

install() {
  # Older Android versions print the failure without an error status.
  answer=$(adb install -r "$1" 2>&1 || true)
  echo "$answer" | tail -2
  [[ "$answer" == *Success* ]]
}

# Whether $1 is in the text on the input. Reads it all: with pipefail, a "grep -q" that
# stops at the first match makes a long answer from the phone count as a failure.
contains() { [ "$(grep -cF -- "$1" || true)" -gt 0 ]; }

# What is on screen, as XML.
screen() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/ui.xml 2>/dev/null | tr -d '\r' || true
}

# Waits until the emulator finds GitHub's address, two minutes at most: its network can come
# up late, or not at all until it is turned off and on again.
wait_for_network() {
  local try found
  for try in $(seq 24); do
    # The address is what counts: emulators often lose the answer to the ping itself.
    found=$(adb shell ping -c 1 -W 2 api.github.com 2>&1 | head -1 | tr -d '\r' || true)
    case "$found" in
      # Not GitHub: the phone itself. Its network has to come up again to ask once more.
      *"(127."* | *"(0.0.0.0)"*) echo "A wrong address for GitHub: $found" ;;
      *"PING "*) return 0 ;;
    esac
    if [ "$try" = 6 ] || [ "$try" = 15 ]; then
      echo "No network yet: turned off and on again."
      adb shell svc wifi disable || true; adb shell svc data disable || true
      sleep 3
      adb shell svc wifi enable || true; adb shell svc data enable || true
    fi
    sleep 5
  done
  return 1
}

# GitHub's anonymous requests left for this address, which the emulator and other runners share.
requests_left() {
  curl -fsS https://api.github.com/rate_limit | tr -d ' \n' | sed -n 's/.*"core":{[^}]*"remaining":\([0-9]*\).*/\1/p' || true
}

# Where this machine, then the phone, find GitHub.
names() {
  echo "This machine finds GitHub at:"
  getent ahosts api.github.com | awk '{print $1}' | sort -u | tr '\n' ' '; echo
  grep -n github /etc/hosts || echo "  nothing about GitHub in its hosts file"
  grep -v '^#' /etc/resolv.conf || true
  resolvectl query api.github.com 2>&1 | head -8 || true
  resolvectl status 2>&1 | grep -iE "dns server|dns domain|link|global" | head -12 || true
  sudo ss -lntup 2>/dev/null | grep -E "127\.0\.0\.|:53 |:443 " | head -12 || true
  echo "The phone finds it at:"
  for _ in 1 2 3; do adb shell ping -c 1 -W 1 api.github.com 2>&1 | head -1 || true; done
  adb shell ping -c 1 -W 1 github.com 2>&1 | head -1 || true
  adb shell dumpsys connectivity | tr -d '\r' | grep -oE "DnsAddresses: \[[^]]*\]" | sort -u || true
}

# What is in front when the app does not show what it should.
in_front() {
  echo "In front:"
  adb shell dumpsys window | tr -d '\r' | grep -E "mCurrentFocus|mFocusedApp" | sort -u || true
  echo "The screen, as read:"
  adb shell uiautomator dump /sdcard/ui2.xml 2>&1 | tail -3 || true
  adb shell cat /sdcard/ui2.xml 2>/dev/null | tr -d '\r' | grep -oE '(text|content-desc)="[^"]+"' | head -30 || true
  echo "The app: process $(adb shell pidof "$PKG" | tr -d '\r')"
  adb logcat -d | tr -d '\r' | grep -E "ANR in|FATAL|isn.t responding|Displayed |am_|ActivityTaskManager|AndroidRuntime|Skipped .* frames|$(adb shell pidof "$PKG" | tr -d '\r' | awk '{print $1}') " | tail -50 | cut -c1-260 || true
}

# How the job stands for Android: what it waits for, and when it ran.
job() {
  adb shell dumpsys jobscheduler "$PKG" | tr -d '\r' >"$OUT/job.txt" || true
  sed -n '/JOB #u/,/^ *$/p' "$OUT/job.txt" | head -60
  grep -nE "Pending queue|Active jobs|(START|STOP).*$PKG|Slot #.*$PKG" "$OUT/job.txt" | tail -12 || true
  adb shell cmd jobscheduler get-job-state "$PKG" 1 2>&1 | tail -3 || true
  adb shell dumpsys package "$PKG" | tr -d '\r' | grep -E "stopped=|userId" | head -3 || true
}

# What goes through the network while the app looks for a new version once more.
listen() {
  echo "The app looks once more:"
  sudo timeout 12 tcpdump -n -i any -l "port 53 or port 443" >"$OUT/network.txt" 2>"$OUT/tcpdump.txt" &
  sleep 3
  adb shell cmd jobscheduler run -f "$PKG" 1 || true
  sleep 10
  grep -iE "github|\.443" "$OUT/network.txt" | cut -c1-200 | head -60 || true
  tail -3 "$OUT/tcpdump.txt" || true
  echo "The same request from this machine:"
  curl -sS -m 20 -o /dev/null -D - https://api.github.com/repos/nambininasafidison/notchess/releases/latest 2>&1 | tr -d '\r' | grep -iE "^HTTP|ratelimit-(remaining|reset|limit)|content-length" || true
}

# What GitHub answers to the phone, then to the app's own user, whose network Android can hold back.
github_for_the_phone() {
  local url="https://api.github.com/repos/nambininasafidison/notchess/releases/latest" uid ask
  uid=$(adb shell stat -c %u "/data/data/$PKG" | tr -d '\r')
  ask="curl -sS -m 20 -o /dev/null -D - -A Notchess-CI $url 2>&1"
  echo "GitHub, asked by the phone:"
  adb shell "$ask" | tr -d '\r' | grep -iE "^HTTP|ratelimit-(remaining|reset)|curl|not found" || true
  echo "GitHub, asked as the app (user $uid):"
  adb shell "su $uid sh -c '$ask'" | tr -d '\r' | grep -iE "^HTTP|ratelimit-(remaining|reset)|curl|not found|su:" || true
  echo "The network rules for the app:"
  adb shell dumpsys netpolicy | tr -d '\r' | grep -E "UID=$uid|uid=$uid|Restrict|Device idle|Restrict background" | head -12 || true
  echo "The app's process:"
  adb shell dumpsys activity processes "$PKG" | tr -d '\r' | grep -iE "frozen|curProcState|procState|lastActivity|standby" | head -12 || true
  echo "The app's jobs, as Android ran them:"
  adb shell dumpsys jobscheduler | tr -d '\r' | grep -E "(START|STOP).*$PKG" | tail -20 || true
  echo "Its log:"
  adb logcat -d | tr -d '\r' | grep -E " $(adb shell pidof "$PKG" | tr -d '\r' | awk '{print $1}') " | tail -60 || true
}

# Waits until something with exactly this text (any case) is on screen, $2 seconds at most.
wait_for() {
  local end=$((SECONDS + $2)) shown stuck
  while [ $SECONDS -lt $end ]; do
    shown=$(screen)
    if [ "$(grep -ciE "(text|content-desc)=\"$1\"" <<<"$shown" || true)" -gt 0 ]; then return 0; fi
    # On a slow machine, another app (the launcher, most often) stops answering and Android
    # covers the screen with its window. Notchess itself has no such excuse.
    stuck=$(grep -oE 'text="[^"]*(t responding|keeps stopping|has stopped)"' <<<"$shown" | head -1 || true)
    if [[ "$stuck" == *Notchess* ]]; then fail "the app is stuck: $stuck"; fi
    if [ -n "$stuck" ]; then
      echo "Another app's window is closed: $stuck"
      tap "Wait" || tap "Close app" || true
    fi
    sleep 1
  done
  return 1
}

tap() {
  local bounds x y
  bounds=$(screen | sed 's/>/>\n/g' | grep -iE "(text|content-desc)=\"$1\"" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | tail -1)
  [ -n "$bounds" ] || return 1
  read -r x1 y1 x2 y2 <<<"$bounds"
  x=$(((x1 + x2) / 2)); y=$(((y1 + y2) / 2))
  adb shell input tap $x $y
}

# Starts the app and checks that it is still there, on its journey, a few seconds later.
start() {
  adb logcat -c || true
  adb shell am force-stop "$PKG"
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  wait_for "$1" 60 || { screen >"$OUT/screen.xml"; in_front; fail "the app does not show \"$1\""; }
  sleep 3
  [ -n "$(adb shell pidof "$PKG" | tr -d '\r')" ] || fail "the app stopped"
  if adb logcat -d | grep -A 20 "FATAL EXCEPTION"; then fail "the app crashed"; fi
  if adb logcat -d | grep -A 20 "ANR in $PKG"; then fail "the app does not respond"; fi
}

# A player past the welcome screen, with a mark to find again after the update.
write_player() {
  local uid
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 8
  adb shell am force-stop "$PKG"
  cat >"$OUT/player.xml" <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="onboarded">yes</string>
    <string name="ci_mark">kept</string>
</map>
XML
  adb push "$OUT/player.xml" /data/local/tmp/player.xml >/dev/null
  uid=$(adb shell stat -c %U "/data/data/$PKG" | tr -d '\r')
  adb shell "mkdir -p /data/data/$PKG/shared_prefs && cp /data/local/tmp/player.xml $PREFS && chown -R $uid:$uid /data/data/$PKG/shared_prefs && chmod 771 /data/data/$PKG/shared_prefs && chmod 660 $PREFS && restorecon -R /data/data/$PKG/shared_prefs"
}

adb root >/dev/null
adb wait-for-device
adb shell settings put system screen_off_timeout 2147483647 || true
adb shell svc power stayon true || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true

names
step "The app published before the private key, then this build"
install "$APKS/2.2.0.apk" || fail "2.2.0 does not install"
write_player
install "$APKS/rotated.apk" || fail "the update from 2.2.0 is refused"
echo "Version $(version)"
[ "$(version)" != 2.2.0 ] || fail "still 2.2.0"
start "Journey"
adb exec-out screencap -p >"$OUT/updated.png"
adb shell cat "$PREFS" | contains 'name="ci_mark">kept' || fail "the player's data is lost"
echo "The player's data is kept."

step "The app signed with the public key alone"
if [ "$SDK" -lt 28 ]; then
  # Android 8 does not know about rotation: it goes on with the first key.
  install "$APKS/public.apk" || fail "Android 8 cannot go on with the first key"
elif install "$APKS/public.apk"; then
  fail "an app signed with the public key is accepted"
else
  [[ "$answer" == *INSTALL_FAILED_UPDATE_INCOMPATIBLE* ]] || fail "refused for another reason: $answer"
  echo "Refused, as it should be."
fi

step "A new version is announced while the app is closed"
adb uninstall "$PKG" >/dev/null
install "$APKS/older.apk" || fail "the older version does not install"
write_player
adb shell appops set "$PKG" REQUEST_INSTALL_PACKAGES allow
before=$(version)
latest=$(curl -fsS https://api.github.com/repos/nambininasafidison/notchess/releases/latest | sed -n 's/.*"tag_name": *"v\([^"]*\)".*/\1/p' || true)
if [ -z "$latest" ]; then
  # The runners share their address, and GitHub's anonymous limit.
  echo "::warning::GitHub does not answer from this machine: self-update not tested"
  exit 0
fi
wait_for_network || fail "the emulator has no network"
[ "$SDK" -lt 33 ] || adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
adb shell input keyevent KEYCODE_HOME
# What Android tells an app it has just updated: the daily look is set up without opening it.
adb shell am broadcast -f 32 -a android.intent.action.MY_PACKAGE_REPLACED -n "$PKG/app.notchess.platform.NoticeReceiver" >/dev/null
announced=""
for try in $(seq 30); do
  if [ "$try" = 8 ] || [ "$try" = 18 ]; then
    echo "Nothing yet. The job:"; job
    if [ "$try" = 18 ]; then
      echo "The app is closed and told once more that it has been updated."
      adb shell am kill "$PKG" || true
      adb shell am broadcast -f 32 -a android.intent.action.MY_PACKAGE_REPLACED -n "$PKG/app.notchess.platform.NoticeReceiver" >/dev/null
      sleep 5
    fi
  fi
  # Android's answer is an error as long as the job is not there.
  adb shell cmd jobscheduler run -f "$PKG" 1 || true
  sleep 3
  if adb shell dumpsys notification --noredact | contains "Notchess $latest is available"; then announced=yes; break; fi
done
if [ -z "$announced" ] && [ "$(requests_left)" = 0 ]; then
  echo "::warning::GitHub's limit is reached for this machine: notification and self-update not tested"
  exit 0
fi
if [ -z "$announced" ]; then
  echo "Requests left at GitHub: $(requests_left)"
  adb shell ping -c 1 -W 2 api.github.com 2>&1 | head -3 || true
  names
  listen
  github_for_the_phone
  echo "What the app knows:"
  adb shell cat "$PREFS" | grep -E 'name="update_(checked_at|announced|automatic|notifies)"' || echo "  no look at GitHub went through"
  echo "Its notifications:"
  adb shell dumpsys notification --noredact | grep -A 12 "NotificationRecord.*$PKG" || echo "  none"
  echo "Its job:"
  adb shell dumpsys jobscheduler "$PKG" | tail -60 || true
  fail "the new version is not announced"
fi
adb shell cmd statusbar expand-notifications
wait_for "Notchess $latest is available" 30 || { screen >"$OUT/screen.xml"; fail "the notification is not shown"; }
sleep 1
adb exec-out screencap -p >"$OUT/notification.png"
tap "Notchess $latest is available" || fail "the notification cannot be tapped"
wait_for "Update" 60 || { screen >"$OUT/screen.xml"; fail "the notification does not open the new version"; }
echo "Announced once closed, and opened by a tap."

step "The app updates itself from GitHub"
start "Update"
adb exec-out screencap -p >"$OUT/sheet.png"
tap "Update" || fail "no button to update"
# Android's own screen, once the file is downloaded and checked.
installer=""
for _ in $(seq 150); do
  if adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity|ResumedActivity" | contains packageinstaller; then installer=yes; break; fi
  sleep 2
done
[ -n "$installer" ] || { screen >"$OUT/screen.xml"; fail "Android's installation screen does not open"; }
sleep 2
adb exec-out screencap -p >"$OUT/installer.png"
tap "Update" || tap "Install" || { screen >"$OUT/screen.xml"; fail "no button on Android's installation screen"; }
for _ in $(seq 60); do
  [ "$(version)" = "$before" ] || break
  sleep 2
done
echo "From $before to $(version)"
[ "$(version)" = "$latest" ] || fail "version $(version) instead of $latest"
adb shell cat "$PREFS" | contains 'name="ci_mark">kept' || fail "the player's data is lost"
echo "Updated from GitHub, the player's data is kept."
