#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME}"
version() { bash scripts/read-property.sh version.properties "version.$1"; }
sdkmanager --sdk_root="$ANDROID_HOME" --install \
  "platforms;android-$(version sdk_compile).0" "platform-tools" "platforms;$(version sdk_package)" "build-tools;$(version build_tools)" \
  "cmake;$(version cmake)" "ndk;$(version ndk_primary)" "ndk;$(version ndk_legacy)"
for dir in "platforms/android-$(version sdk_compile).0" "platform-tools" "platforms/$(version sdk_package)" "build-tools/$(version build_tools)" \
  "cmake/$(version cmake)" "ndk/$(version ndk_primary)" "ndk/$(version ndk_legacy)"; do
  test -f "$ANDROID_HOME/$dir/source.properties" || { echo "Missing $dir" >&2; exit 1; }
done
