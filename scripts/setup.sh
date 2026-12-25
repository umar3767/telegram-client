#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -d /workspace/telegram-client && -z ${CI:-} ]]; then
  bash scripts/cloud-tools.sh
  source scripts/cloud-env.sh
fi
git lfs version
javac -version
echo '238e777fcddd7e34f9708186085def2abd6e08e658505b38718d79d74c21abd5  gradle/wrapper/gradle-wrapper.jar' | sha256sum -c -
./gradlew --version
: "${ANDROID_HOME:?Set ANDROID_HOME}"
if [[ ! -e local.properties ]]; then
  printf 'sdk.dir=%s\napp.disable_signing=true\n' "$ANDROID_HOME" > local.properties
fi
bash scripts/install-android.sh
# Chromium third_party is large. Fetch the exact gitlink and the WebRTC sources and headers.
rtc=$(git config -f .gitmodules --get submodule.rtc_third_party.path)
if [[ ! -e "$rtc/.git" ]]; then
  git submodule init -- "$rtc"
  pin=$(git rev-parse ":$rtc")
  git clone --no-checkout --depth=1 --filter=blob:none \
    "$(git config --get submodule.rtc_third_party.url)" "$rtc"
  git -C "$rtc" sparse-checkout set --cone rnnoise pffft opus/src/include \
    dav1d/libdav1d/include jni_zero libaom/source/libaom/aom libevent \
    openh264/codec/api/wels protobuf/src/google/protobuf
  git -C "$rtc" fetch --depth=1 --filter=blob:none origin "$pin"
  git -C "$rtc" checkout --detach "$pin"
  git submodule absorbgitdirs -- "$rtc"
fi
git submodule sync --recursive
GIT_LFS_SKIP_SMUDGE=1 git submodule update --init --recursive --depth 1 --jobs 4
git -C tdlib lfs install --local --skip-repo
if ! git -C tdlib lfs pull; then
  python3 scripts/tdlib-lfs.py
fi
git -C tdlib lfs fsck
status=$(git submodule status --recursive)
if grep -E '^[+U-]' <<<"$status"; then
  echo 'Unexpected submodule revisions' >&2
  exit 1
fi
