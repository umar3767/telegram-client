#!/usr/bin/env bash
# Check the packaged output even when the variant has no JVM test sources.
set -euo pipefail
cd "$(dirname "$0")/.."
tools="${ANDROID_HOME:?}/build-tools/$(bash scripts/read-property.sh version.properties version.build_tools)"
shopt -s nullglob
apks=(app/build/outputs/apk/latestUniversal/debug/*.apk)
if (( ${#apks[@]} != 1 )); then
  echo "Expected one LatestUniversal debug APK, found ${#apks[@]}" >&2
  exit 1
fi
apk=${apks[0]}
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c 4 "$apk"
badging=$("$tools/aapt2" dump badging "$apk")
grep -E "^package: name='dev\.umar\.tgclient'" <<<"$badging"
grep '^launchable-activity:' <<<"$badging"
grep '^application-debuggable' <<<"$badging"
files=$(unzip -Z1 "$apk")
grep -Fx 'classes.dex' <<<"$files"
for abi in arm64-v8a armeabi-v7a; do
  for lib in tdjni tgxjni tgcallsjni leveldbjni; do
    grep -Fx "lib/$abi/lib$lib.so" <<<"$files"
  done
done
sha256sum "$apk"
