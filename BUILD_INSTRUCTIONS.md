# Ludo King Star — APK & Play Store Build Instructions

## Project Details
- **App Name:** Ludo King Star
- **Application ID (Package Name):** `com.ludokingstar.game`
- **Min SDK:** 24 | **Target / Compile SDK:** 36
- **Architecture:** Kotlin, Jetpack Compose (Material 3), MVVM, Room Database, Jetpack DataStore, Navigation Compose, Google AdMob SDK

## 1. Before Publishing to Google Play
1. Open `app/src/main/res/values/strings.xml` and replace the official Google AdMob **test** IDs (`admob_app_id`, `admob_banner_unit_id`, `admob_rewarded_unit_id`) with your live AdMob App ID and Ad Unit IDs from your AdMob console.
2. Ensure your release upload keystore (`my-upload-key.jks`) and signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) are configured in CI or your local environment (or export directly via the AI Studio APK/AAB export menu).

## 2. Build Debug APK (Testing)
In Android Studio or a terminal with Gradle installed:
```bash
gradle :app:assembleDebug
```
Output location:
`app/build/outputs/apk/debug/app-debug.apk`

## 3. Build Signed Release AAB (Google Play Store)
```bash
gradle :app:bundleRelease
```
Output location:
`app/build/outputs/bundle/release/app-release.aab`

## 4. Run Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```
