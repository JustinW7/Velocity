#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if [[ ! -f "$SDK/platforms/android-35/android.jar" ]]; then
  printf 'Android SDK platform 35 not found at %s. Check ANDROID_HOME or install Android SDK Platform 35.\n' "$SDK" >&2
  exit 1
fi
if ! command -v gradle >/dev/null 2>&1; then
  echo 'Gradle not found. Install a compatible Gradle such as 8.11.1 and add it to PATH.' >&2
  exit 1
fi
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
printf 'sdk.dir=%s\n' "$SDK" > local.properties
gradle assembleDebug
mkdir -p "$HOME/Downloads"
cp app/build/outputs/apk/debug/app-debug.apk "$HOME/Downloads/Velocity_v4.59.apk"
printf '\nAPK ready: %s\n' "$HOME/Downloads/Velocity_v4.59.apk"
