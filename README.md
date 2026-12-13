# SMART Play Companion

Independent Android prototype for experimenting with LEGO SMART Play NFC tags.

## Included
- Kotlin Android app
- ISO 15693 / NFC-V reader mode
- Tag UID and technology reporting
- Best-effort read-only system information and memory-block scan
- Basic phone sound/screen feedback demo
- GitHub Actions workflow that builds and uploads a debug APK

## Download the APK
1. Open the repository's Actions tab.
2. Select Build Android APK.
3. Open the latest successful run.
4. Download the smartplay-debug-apk artifact.
5. Extract it and install app-debug.apk on an NFC-capable Android phone.

## Scan
Enable NFC in Android Settings, open the app, tap START NFC SCAN, then hold a LEGO SMART Tag against the back of the phone. Move it slowly to find the NFC antenna.

## Limitations
This is an early interoperability prototype, not a complete SMART Brick replacement. It does not yet decode LEGO's proprietary SMART Play content or reproduce the complete play engine. The 66-block read is best-effort and read-only. NFC-V support depends on the phone's hardware.

## Build locally
Use JDK 17, Android SDK 35, and Gradle 8.9:
gradle assembleDebug

APK: app/build/outputs/apk/debug/app-debug.apk

Unofficial project. LEGO is a trademark of the LEGO Group; this project is not affiliated with or endorsed by LEGO.
