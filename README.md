# Velocity 4.43

Velocity 4.43 (version code 74)
- v4.40: Google Cloud YouTube API setup guide at bottom of Settings.
- v4.41–4.43: independent Recall Timer with default 30 seconds, selectable 10/20/30/60/120 seconds; tap start/pause/resume, reset inside timer box. Portrait exit retained in fullscreen.
- Integrates v4.38 and v4.39: embedded YouTube controls disabled, capture before pausing and wait for overlays to fade, watch history thumbnails, logical/reasoning and data interpretation classifications only for DILR, VARC-specific only for VLRC.
- Video Recall screenshot viewer: tap, pinch, double tap, pan, fit, plus/minus up to 600%; native Back closes dialog.
- Native screenshot and recall clipboard/share bridge: recall image contains video link and timestamp heading; clipboard includes image URI and text; share includes image and text. Receiving apps may accept only one format. Copy All remains text-only.
- Uses existing PixelCopy capture (Android 8+); YouTube overlays or protected content may remain or be black.
- Retains application ID, encryption, alarms and storage origin from v4.37. No credentials or signing keys included.
- JavaScript syntax and ZIP integrity checked; Android compilation and device testing not performed.

Build with Java 17, Android SDK 35 and compatible Gradle (AGP 8.7.3). Run gradle assembleDebug from Velocity/ after setting SDK path in local.properties. APK: app/build/outputs/apk/debug/app-debug.apk. Back up study data before upgrading using the same signing key.
