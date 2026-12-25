#!/usr/bin/env bash
# Linux x86_64 Codex bootstrap. Only download missing tools.
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/cloud-env.sh
mkdir -p "$ANDROID_USER_HOME/cache" "$ANDROID_HOME/cmdline-tools"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
cd "$tmp"
if [[ ! -x "$JAVA_HOME/bin/javac" ]]; then
  curl -fsSL 'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.2%2B10/OpenJDK25U-jdk_x64_linux_hotspot_25.0.2_10.tar.gz' -o jdk.tar.gz
  echo '987387933b64b9833846dee373b640440d3e1fd48a04804ec01a6dbf718e8ab8  jdk.tar.gz' | sha256sum -c -
  tar xzf jdk.tar.gz
  mv jdk-25.0.2+10 "$JAVA_HOME"
fi
if [[ ! -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]]; then
  curl -fsSL https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip -o sdk.zip
  echo '4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583  sdk.zip' | sha256sum -c -
  unzip -q sdk.zip
  mv cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"
fi
javac -version
sdkmanager --version
