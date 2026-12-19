# Velocity 4.61

Version code 92. Package ID com.velocity.study. Includes the v4.59 Backup & transfer update and the v4.60–v4.61 Todo interface improvements.

## Build on Linux

Java 17, Android SDK platform 35, and Gradle compatible with AGP 8.7.3 (e.g. Gradle 8.11.1) are required.

From the extracted Velocity directory:

    bash build-apk.sh

The script uses the configured Android SDK, assembles the debug APK without forcing a clean build, and copies the APK to ~/Downloads/Velocity_v4.61.apk.

## Transfer between phones

1. Update both phones to Velocity 4.61 (portable backup format remains compatible with v4.59).
2. Open Settings > Backup & transfer > Export data.
3. Pick categories (all selected by default). Include screenshots and photos is ON by default.
4. Save file or choose Share file and select Mail or Telegram.
5. On the receiving phone, download the JSON attachment. Use Settings > Backup & transfer > Import backup, or choose Share/Open with Velocity when the sending app exposes JSON attachments.
6. Preview the categories, select Merge or Replace selected categories, and confirm the import.

Merge retains unmatched local records and updates matching IDs. Replace affects selected categories only; back up the receiving phone before replacing. Imports restore screenshots into the receiver's local image store and pause transferred timers. The encrypted YouTube API key remains in each device's vault and must be entered separately on a new phone. Backups are unencrypted JSON; share privately. Limit 128 MiB per file; split categories or omit images for smaller attachments. Older schema 1 Velocity backups can also be imported.

## Upgrade and compatibility

Back up your study data before installing. Use the same signing key to install over your existing app; do not uninstall unless you have a backup. The application ID and asset origin are unchanged. No signing keys, credentials, build artifacts or live user data are included.

See REQUESTED_CHANGES_v4.61.txt and REQUESTED_CHANGES_v4.59.txt for the version changelogs. HTML/JavaScript, round-trip logic, rollback, XML/Java syntax and ZIP integrity have been tested. Actual Android compilation and physical-device sharing behavior are not verified in this environment.
