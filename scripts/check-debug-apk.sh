#!/usr/bin/env bash
# Verify the signed APK before handing it to the emulator.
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
"$tools/zipalign" -c -P 16 4 "$apk"
badging=$("$tools/aapt2" dump badging "$apk")
grep -E "^package: name='dev\.umar\.tgclient'" <<<"$badging"
grep -E "^launchable-activity: name='org\.thunderdog\.challegram\.ApiSetupActivity'" <<<"$badging"
if [[ ${1:-} == --candidate ]]; then
  if grep -Eq '^application-debuggable|^application-testOnly' <<<"$badging"; then
    echo 'Refusing a debuggable or test-only candidate' >&2
    exit 1
  fi
  grep -F "application-label:'Unofficial Telegram Z'" <<<"$badging"
  grep -F "versionCode='1822300'" <<<"$badging"
  grep -Fx "native-code: 'arm64-v8a' 'armeabi-v7a'" <<<"$badging"
  grep -F "application: label='Unofficial Telegram Z'" <<<"$badging"
else
  grep '^application-debuggable' <<<"$badging"
fi
files=$(unzip -Z1 "$apk")
grep -Fx 'classes.dex' <<<"$files"
for abi in arm64-v8a armeabi-v7a; do
  for lib in tdjni tgxjni tgcallsjni leveldbjni; do
    grep -Fx "lib/$abi/lib$lib.so" <<<"$files"
  done
done
sha256sum "$apk"
