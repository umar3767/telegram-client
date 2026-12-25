#!/usr/bin/env bash
# Run only on the disposable hosted Linux runner, against the APK from the build job.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
if [[ ! -w /dev/kvm ]]; then
  sudo chgrp "$(id -gn)" /dev/kvm
  sudo chmod g+rw /dev/kvm
fi
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
mkdir -p "$ANDROID_AVD_HOME"
image='system-images;android-35;google_apis;x86_64'
sdkmanager --install 'emulator' 'platform-tools' "$image"
echo no | avdmanager create avd -n foundation35 -k "$image" -d pixel_6
if [[ ! -f "$ANDROID_AVD_HOME/foundation35.ini" ]]; then
  profile=$(find "$HOME" -name foundation35.ini -print -quit)
  test -n "$profile"
  export ANDROID_AVD_HOME="$(dirname "$profile")"
fi
emulator -list-avds | grep -Fx foundation35
adb start-server
emulator -avd foundation35 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader -feature -Vulkan -cores 2 -memory 3072 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
for i in {1..120}; do
  if ! kill -0 "$pid"; then tail -30 "$RUNNER_TEMP/emulator.log"; exit 1; fi
  if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]]; then break; fi
  sleep 2
done
[[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
python3 -u scripts/startup-smoke.py || {
  timeout 8 adb shell dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity' | head -3 || true
  tail -15 "$RUNNER_TEMP/emulator.log"
  timeout 8 adb logcat -d -b crash | grep -E 'FATAL EXCEPTION|Caused by:|Exception:|Error:|at org.thunderdog' | tail -25 || true
  exit 1
}
