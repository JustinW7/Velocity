# Velocity 1.1
Android WebView project, same application ID com.velocity.study.

## Linux Mint build
Extract ZIP, enter Velocity, set local.properties to your SDK location, then run `gradle assembleDebug`. Requires JDK 17, Gradle 8.9 and Android SDK 35. APK: app/build/outputs/apk/debug/app-debug.apk. No wrapper included.

## Changes
Dashboard tracks elapsed playback time; 53 CAT topics; full titles; saved default speed; native landscape top button and portrait return control; launcher icon. Existing local storage key and asset origin retained. Existing app data should survive an update signed with the same key. Fresh installations have no sample video.

## Test on device
Check YouTube title import, embedded playback, supported rates, top landscape button, portrait return and Android back, completion ticks, dashboard timing and persistence. YouTube's own fullscreen button is controlled by YouTube; native custom fullscreen is kept in portrait, and a separate portrait control returns to normal layout.

## Limitations
Android SDK/Gradle unavailable in creation environment: no compilation, APK or device testing. YouTube playback, speed and title lookup depend on network and video permissions. No offline YouTube downloads or background playback.
