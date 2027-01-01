#!/usr/bin/env bash
# Drives Scoop on a running emulator with adb, on the news of the day: reads a story, opens its page without
# ads, searches, follows, saves, looks through the settings and puts the widget on the home screen.
# Usage: app-qa.sh <apk> <output dir> <phone>. Exits 1 if any step failed, or the app crashed or hung.
set -u
APK=$1
OUT=$2
PHONE=${3:-pixel_6}
PKG=io.github.l0gic0l.materialnews
CODE=com.l0gic0l.materialnews
. "$(dirname "$0")/lib.sh"

open_at() { adb shell am start -a android.intent.action.VIEW -f 0x14000000 -n "$PKG/$CODE.MainActivity" --es screen "$1" >/dev/null; sleep 2; }

begin

# ---- First start -------------------------------------------------------------------------------------------
adb shell am start -W -n "$PKG/$CODE.MainActivity" >/dev/null
expect "What do you like to read?"
tap "Technology"
shot 01-welcome
no_keyboard
scroll_to "Done"
tap "Done"
expect "Your briefing" && shot 02-for-you

# ---- Listening ---------------------------------------------------------------------------------------------
tap "Listen to the briefing"; sleep 5; dump
if find_node "Pause the news" >/dev/null; then
  shot 02-listening
  adb shell input keyevent 3; sleep 2
  if adb shell dumpsys activity services "$PKG" | grep -A 25 ListenService | grep -q "isForeground=true"; then log "it reads on behind the home screen"; else fail "it stops reading when the app is left"; fi
  # As a headset does it.
  log "buttons go to: $(adb shell dumpsys media_session | grep -i "media button session is" | head -1 | tr -d '\r')"
  adb shell input keyevent 127; sleep 2; open_at home
  expect "Go on with the news" && tap "Stop the news"
else log "nothing is read aloud: this image has no voice"; expect "Your briefing"; fi
scroll_down; scroll_down; shot 03-picks

# ---- A story -----------------------------------------------------------------------------------------------
# Some pages can only be read in the browser. Of the first three, one must be readable at once.
read=0
for n in 1 2 3; do
  # Begun anew, the app is at the top of its first page. Swiping there would do too, but a busy emulator takes some swipes for taps.
  app_log; adb shell am force-stop "$PKG"; adb shell am start -W -n "$PKG/$CODE.MainActivity" >/dev/null
  expect "Your briefing" || continue
  # Unfolded, the first story's picture leaves the others under the bar and the dock, where a tap would miss them.
  scroll_to "$n"
  tap "$n" || continue
  for _ in $(seq 1 15); do sleep 1; dump && find_node "min read" --contains >/dev/null && read=1 && break; done
  [ $read = 1 ] && break
  shot "04-story-$n-not-readable"
  back
done
if [ $read = 1 ]; then
  log "ok: story $n is readable"
  shot 04-reader
  tap "Save"
  scroll_down; shot 05-reader-further
  ties "before a web page"
  tap "Web"
  sleep 15
  shot 06-web
  ties "on a web page"
  scroll_down; sleep 2; shot 07-web-further
  back
else fail "none of the first three stories could be read"; fi
open_at saved; shot 08-saved
tap "Search what you saved and read"; keyboard
adb shell input text the; sleep 2
expect "Read later" && shot 08-find-again
back; back; open_at saved

# ---- The other pages ---------------------------------------------------------------------------------------
tap "Headlines"; sleep 2; shot 09-headlines
tap "World"; sleep 2; shot 10-world
open_at search; keyboard
for c in c l i m a t e; do adb shell input text $c; sleep 0.4; done; sleep 6
expect "Follow climate" && tap "Follow climate"
shot 11-search
back; open_at following; sleep 3; shot 12-following
expect "Notify me about climate"

# Another app shares an address.
adb shell am start -a android.intent.action.SEND -t text/plain -n "$PKG/$CODE.MainActivity" --es android.intent.extra.TEXT "https://en.wikipedia.org/wiki/Newspaper" >/dev/null
expect "min read" --contains && shot 13-shared
# Words to hide, by the menu of the story.
tap "More about this story"; scroll_to "Hide stories about…"; tap "Hide stories about…"
expect "One word or a few" && shot 13-hide
tap "One word or a few"; keyboard; adb shell input text zyzzyva; sleep 1; no_keyboard
tap "Hide"; expect "Stories about zyzzyva are hidden"
tap "Close"

open_at home; tap "Settings"
expect "Search settings" && shot 14-settings
for page in "Look" "Reading" "Ads and trackers" "Updates and notifications" "About"; do
  scroll_to "$page"; tap "$page"; shot "15-$(echo "$page" | cut -d' ' -f1 | tr 'A-Z' 'a-z')"; back
done

# The widget with the biggest story. What the home screen calls its button changes with Android.
scroll_to "Updates and notifications"; tap "Updates and notifications"
scroll_to "Biggest story widget"; tap "Biggest story widget"; sleep 3; dump; shot 15-widget-offered
for add in "Add to home screen" "Add automatically" "ADD AUTOMATICALLY"; do find_node "$add" >/dev/null && { tap "$add"; break; }; done
sleep 8
if adb shell dumpsys appwidget | grep -A 400 "^Widgets" | grep -q BiggestReceiver; then log "ok: the home screen has the widget"; else fail "the home screen has no widget"; fi
adb shell input keyevent KEYCODE_HOME; sleep 3; shot 15-home-screen
if dump && find_node "Can’t show content" --contains >/dev/null; then fail "the widget shows an error"; fi
open_at home

adb shell cmd uimode night yes; sleep 2; open_at home; shot 16-dark; adb shell cmd uimode night no

# ---- A day later, today's briefing is yesterday's -----------------------------------------------------------
adb shell settings put global auto_time 0
adb shell cmd alarm set-time $(( ($(date +%s) + 86400) * 1000 )) >/dev/null 2>&1; sleep 2
if [ "$(adb shell date -u +%j | tr -d '\r')" = "$(date -u -d '+1 day' +%j)" ]; then
  adb shell am force-stop "$PKG"; adb shell am start -W -n "$PKG/$CODE.MainActivity" >/dev/null
  expect "Your briefing"; sleep 5
  scroll_to "Yesterday and before"; tap "Yesterday and before"
  expect "Yesterday" && shot 17-yesterday
  back
  adb shell cmd alarm set-time $(( $(date +%s) * 1000 )) >/dev/null 2>&1
else log "the clock of this phone cannot be set, so there is no yesterday"; fi
adb shell settings put global auto_time 1

# ---- Without a connection, what is saved can still be read -------------------------------------------------
if [ "$PHONE" = pixel_6 ] && [ $read = 1 ]; then
  adb shell cmd connectivity airplane-mode enable; sleep 3
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$PKG/$CODE.MainActivity" >/dev/null
  expect "Your briefing" && shot 17-offline
  adb shell cmd connectivity airplane-mode disable
fi

check_log
finish
