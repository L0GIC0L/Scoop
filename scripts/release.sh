#!/usr/bin/env bash
# Signs the release APK, checks it, and writes the text of the release. For .github/workflows/release.yml.
#   release.sh version                    the version in the build file
#   release.sh sign <in> <out> <key>      <in> holds app-release-unsigned.apk
set -euo pipefail
cd "$(dirname "$0")/.."
die() { echo "::error::$*" >&2; exit 1; }
field() { sed -nE "s/^ *$2 = \"?([^\"]+)\"?$/\1/p" "$1/build.gradle.kts"; }

VERSION=$(field app versionName)
CODE=$(field app versionCode)
[[ $VERSION =~ ^[0-9]+(\.[0-9]+)+$ && $CODE =~ ^[0-9]+$ ]] || die "no version can be read from app/build.gradle.kts"
NEWS=fastlane/metadata/android/en-US/changelogs/$CODE.txt
[ -s "$NEWS" ] || die "$NEWS is missing: it says what is new"

case ${1:-} in
  version) echo "$VERSION" ;;
  sign)
    IN=$2 OUT=$3 KEY=$4
    TOOLS=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 | sort -V | tail -n 1)
    mkdir -p "$OUT"
    name=material-news-$VERSION.apk
    # The password is the one of every debug key. What must stay secret is the file. Android only installs an update
    # that was signed with the same key, so it has to be kept.
    "$TOOLS/apksigner" sign --ks "$KEY" --ks-pass pass:android --out "$OUT/$name" "$IN/app-release-unsigned.apk" ||
      die "signing failed: is the secret RELEASE_KEY the whole text of the key?"
    rm -f "$OUT/$name.idsig"
    badge=$("$TOOLS/aapt2" dump badging "$OUT/$name" | sed -n 1p)
    [[ $badge == *"versionCode='$CODE' versionName='$VERSION'"* ]] || die "$name is not version $VERSION: $badge"
    cat "$NEWS" - >"$OUT/notes.md" <<END

**To install** (Android 8.0 or later): download \`material-news-$VERSION.apk\` below, open it, and allow the browser to install apps if Android asks.

No ads, accounts or tracking.
END
    echo "$VERSION ($CODE) is signed"
    ;;
  *) die "release.sh version | sign <in> <out> <key>" ;;
esac
