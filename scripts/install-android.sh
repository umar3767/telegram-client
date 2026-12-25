#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME}"
version() { bash scripts/read-property.sh version.properties "version.$1"; }
# Hosted runners may have the SDK installed without its CLI on PATH.
manager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -x "$manager" ]]; then
  manager=$(command -v sdkmanager || true)
fi
if [[ -z "$manager" && ${GITHUB_ACTIONS:-} == true ]]; then
  tools=$(mktemp -d)
  trap 'rm -rf -- "$tools"' EXIT
  curl -fsSL --retry 2 https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip -o "$tools/sdk.zip"
  echo "4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583  $tools/sdk.zip" | sha256sum -c -
  unzip -q "$tools/sdk.zip" -d "$tools"
  manager="$tools/cmdline-tools/bin/sdkmanager"
fi
"${manager:?Install Android command-line tools}" --sdk_root="$ANDROID_HOME" --install \
  "platforms;android-$(version sdk_compile).0" "platform-tools" "platforms;$(version sdk_package)" "build-tools;$(version build_tools)" \
  "cmake;$(version cmake)" "ndk;$(version ndk_primary)" "ndk;$(version ndk_legacy)"
for dir in "platforms/android-$(version sdk_compile).0" "platform-tools" "platforms/$(version sdk_package)" "build-tools/$(version build_tools)" \
  "cmake/$(version cmake)" "ndk/$(version ndk_primary)" "ndk/$(version ndk_legacy)"; do
  test -f "$ANDROID_HOME/$dir/source.properties" || { echo "Missing $dir" >&2; exit 1; }
done
