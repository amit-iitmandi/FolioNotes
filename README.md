# Folio Notes

A fast, private, offline-first Android note-taking app built with **Kotlin**, **Jetpack Compose**, **Material 3 / Material You**, and **Room**.

## Features
- **Plain text notes & instant search** across titles, bodies, checklists, folders, and tags
- **Checklists / to-do items** with inline toggle right from note cards
- **Color coding, pinning, folders & tags** (plus Archive & Trash with restore)
- **Dark mode & Material You** dynamic theming (Android 12+)
- **Markdown formatting toolbar & live preview** (headings, bold, italic, strikethrough, lists, quotes, code, links)
- **Reminders & notifications** with Daily / Weekly / Monthly repeat & boot persistence
- **App Lock** with salted SHA-256 PIN and Biometric unlock
- **JSON Backup & Restore** (merge or replace via Android Storage Access Framework) + `.md` export & share

## Tech Stack
- Kotlin 2.1.21, AGP 8.10.1, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`
- Jetpack Compose (Material 3) + Navigation Compose
- Room 2.7.2 (with KSP)
- DataStore Preferences
- AndroidX Biometric
- `kotlinx.serialization` JSON

## Build & Test
```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build Play Store release bundle (after configuring keystore.properties)
./gradlew bundleRelease
```

See [PLAY_STORE_GUIDE.md](PLAY_STORE_GUIDE.md) for signing and publishing instructions.
