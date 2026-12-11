# Velocity 4.28
Android WebView source based on v4.25 native project and v4.28 HTML. Native vibration remains 10 seconds. See REQUESTED_CHANGES_v4.28.txt for latest requirements. Version code 59; application ID com.velocity.study unchanged.

Build with JDK 17, Gradle 8.9, Android SDK 35. No Gradle wrapper included.

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
gradle clean assembleDebug
```
APK: app/build/outputs/apk/debug/app-debug.apk

Install over the existing app using the same signing key; do not uninstall if preserving data. Export a backup first if possible. Native JSON backup export uses Android document picker; import uses existing file chooser. Native vibration permission added. Foreground WebView timer alerts are not guaranteed when the app is backgrounded, screen locked or killed. Music volume depends on device settings. JavaScript syntax and archive checks only; Android compilation/device tests not performed here. Existing CAT weightages are estimates. YouTube and Excel import may require internet. Ads blocked not tracked.
