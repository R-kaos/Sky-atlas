#!/usr/bin/env bash
# Only the disposable CI emulator. Fresh app, no credentials or screen-sharing grant.
set -euo pipefail
[[ "${GITHUB_ACTIONS:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]]
mkdir -p build/preview
app=com.atlassky.app
adb install -r app/build/outputs/apk/debug/app-debug.apk
function capture_atlas_home {
  local name=$1
  adb shell am force-stop "$app"
  adb shell am start -W -n "$app/.MainActivity" > "build/preview/$name.txt"
  for attempt in {1..20}; do
    adb shell uiautomator dump /sdcard/atlas-launch.xml >/dev/null 2>&1 || continue
    if adb shell cat /sdcard/atlas-launch.xml | grep -q 'Conversar'; then break; fi
  done
  adb shell 'wm size; wm density; settings get system font_scale; dumpsys activity top | grep -m1 mCurrentConfig' >> "build/preview/$name.txt" || true
  adb exec-out screencap -p > "build/preview/$name.png"
}
case "$1" in
  33) adb shell wm density 540; capture_atlas_home mobile-320 ;;
  34) adb shell wm density 443; capture_atlas_home mobile-390 ;;
  35) adb shell wm density 225; capture_atlas_home tablet-768
      adb shell wm size 1440x1080
      adb shell wm density 160
      capture_atlas_home wide-1440 ;;
esac
