# Tikk — Offline Android To-Do App with Progress

Tikk is a fast, minimal, 100% offline Android to-do app built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Jetpack Glance.

- **Zero tracking / zero network**: No `INTERNET` permission, no ads, no analytics, no accounts.
- **Reactive progress ring**: Smoothly animates as you tick tasks and subtasks.
- **Subtasks & lists**: Nested subtasks with fractional progress, custom lists with emoji & color, swipe-to-complete/delete with 5s Undo, and long-press drag-and-drop reordering.
- **Home-screen widget**: Jetpack Glance widget showing today's progress and top 3 open tasks.
- **Local backup/restore**: Export and import all data as JSON via Android's Storage Access Framework.

---

## Requirements

- Android Studio Ladybug (2024.2+) or newer
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`)

---

## Build & Test

1. Open `d:\PROJECTS\todo` in Android Studio (or ensure `local.properties` points `sdk.dir` to your Android SDK).
2. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## Generate a Signed Release APK

1. Generate a release keystore (one-time):
   ```bash
   keytool -genkey -v -keystore tikk-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tikk
   ```
2. Either use Android Studio (**Build → Generate Signed Bundle / APK → APK**) or pass signing properties to Gradle:
   ```bash
   ./gradlew assembleRelease \
     -Pandroid.injected.signing.store.file=/path/to/tikk-release.jks \
     -Pandroid.injected.signing.store.password=YOUR_STORE_PASSWORD \
     -Pandroid.injected.signing.key.alias=tikk \
     -Pandroid.injected.signing.key.password=YOUR_KEY_PASSWORD
   ```
3. R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) are enabled for `release` builds.
   Output: `app/build/outputs/apk/release/app-release.apk`

