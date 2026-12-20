# Team ZG Play (Android Project)

Complete Android Studio project for **Team ZG Play** (esports tournament hub) with the separated **Team ZG Admin** management console.

## App Overview & Package Structure

- **Application ID:** `com.aistudio.dropzonearena.gqrcag`
- **Namespace:** `com.example`
- **Launcher Name:** `Team ZG Play` (player home screen shows only this icon)
- **Admin Console:** `Team ZG Admin` (`com.example.admin.AdminActivity`) — separated in its own package, hidden from regular players' home screen launcher, and accessible inside the app when signed in with the verified admin Google account (`Profile → Launch Admin App` or `Arena → Manage`).

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Team ZG Play entry point & adaptive navigation
├── admin/                           # Separated Team ZG Admin console
│   ├── AdminActivity.kt
│   ├── AdminAdsTab.kt               # AdMob Revenue tracker, unit IDs & eCPM calculator
│   ├── AdminAuthScreen.kt           # Admin Google Sign-In & access denied screens
│   ├── AdminDialogs.kt
│   ├── AdminOverviewSection.kt
│   ├── AdminPanelScreen.kt          # Dark sidebar drawer + light card dashboard
│   ├── AdminSections.kt             # Tournaments, promotions, leaderboards, UPI settings
│   ├── AdminSponsorSection.kt       # Direct Sponsor Ads CRUD (FamPay-paid banners)
│   └── AdminTheme.kt
├── ads/
│   └── AdManager.kt                 # Google Mobile Ads (Banner, App Open, Interstitial, Rewarded)
├── auth/
│   └── GoogleAuthHelper.kt          # Google Sign-In via Jetpack Credential Manager
├── data/
│   ├── DropZoneRepository.kt        # Named Firestore DB repository
│   ├── FirestoreErrorHandler.kt
│   └── FirestoreModels.kt           # Models including SponsorAd, Tournament, AppConfig
└── ui/
    ├── DropZoneViewModel.kt
    ├── components/EsportsComponents.kt
    ├── screens/                     # Player screens (Arena, Ranks, Wallet, Profile, Auth, Details)
    └── theme/                       # Material 3 colors, typography, shapes
```

## Toolchain & Dependencies

- **Gradle:** `9.3.1` (`gradle/wrapper/gradle-wrapper.properties`)
- **Android Gradle Plugin (AGP):** `9.1.1`
- **Kotlin:** `2.4.21` (with KSP `2.3.14` and Jetpack Compose plugin)
- **JDK:** `21` (Temurin recommended)
- **SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`
- **Key Libraries:** Jetpack Compose BOM `2026.06.01`, Material 3, Firebase BOM `35.1.0` (Firestore + Auth), Credential Manager + Google ID, Google Play Services Ads (AdMob), Retrofit/Moshi, Secrets Gradle Plugin.
- Full dependency definitions: `gradle/libs.versions.toml` and `app/build.gradle.kts`.

## Build Instructions (Android Studio)

1. **Unzip** this project and open the root folder in **Android Studio** (JDK 21).
2. **SDK setup:** Make sure **Android SDK Platform 37** (`platforms;android-37.0`) and **Build-Tools 37.0.0** are installed via *SDK Manager*.
3. **Environment config:** Copy `.env.example` to `.env`:
   - Default AdMob IDs in `.env.example` are Google's official **test** AdMob IDs (`3940256099942544`) — safe for debugging.
   - Replace with your production AdMob IDs before distributing a live monetized build.
4. **Debug keystore:**
   - This ZIP intentionally excludes `debug.keystore`, `debug.keystore.base64`, `.env`, and `local.properties` so no private keys or passwords are included.
   - To build a debug APK, generate a debug keystore at the project root:
     ```bash
     keytool -genkeypair -noprompt \
       -keystore debug.keystore \
       -storepass android \
       -alias androiddebugkey \
       -keypass android \
       -keyalg RSA -keysize 2048 -validity 10000 \
       -dname "CN=Android Debug,O=Android,C=US"
     ```
5. **Sync & Build APK:**
   - Let Gradle sync, then run **Build → Build Bundle(s) / APK(s) → Build APK(s)**, or run:
     ```bash
     ./gradlew :app:assembleDebug
     ```
   - Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
6. **Release signing (optional):** Set environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` before running `./gradlew :app:assembleRelease`.

## Build Instructions (GitHub Actions — No PC Required)

This project includes `.github/workflows/build-apk.yml`.
- Push the project to GitHub (`main` or `master` branch) — the workflow installs JDK 21 and Android SDK 37, generates a debug keystore if none exists, builds `:app:assembleDebug`, prints the APK's SHA-1 fingerprint, uploads `Team-ZG-Play-APK` as an artifact, and publishes `Team-ZG-Play.apk` to GitHub Releases.

## Firebase & Google Sign-In Notes

- **Named Firestore Database:** Configured in `app/src/main/res/values/firebase_applet_config.xml` and `firebase.json` (`ai-studio-android-dropzone-ebae7eb9-3c48-4a4a-a722-e0e7c641cd6a`). Always initialize Firestore with that database ID rather than the default instance.
- **Security Rules:** `firestore.rules` (with schema metadata in `firebase-blueprint.json` and local test file `firestore.test.js`).
- **Google Sign-In:** Uses Jetpack `CredentialManager` with `app/google-services.json` (which contains only the public Android client config, not a private server key or keystore password).
  - **Important:** When you build with a new debug or release keystore, add that keystore's **SHA-1** fingerprint in **Firebase Console → Project Settings → Your apps → `com.aistudio.dropzonearena.gqrcag`** so Google Sign-In succeeds.
  - Get SHA-1 from a keystore with:
    ```bash
    keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android
    ```

## What Is Excluded From This Export

- Private keys / keystores (`debug.keystore`, `debug.keystore.base64`, `*.jks`)
- Local secrets (`.env`, `local.properties`)
- Build caches and generated binaries (`.gradle/`, `build/`, `app/build/`, `.build-outputs/`, `.kotlin/`)
- Chat screenshot uploads (`public/assets/aistudio/`)
- Duplicate typo file `app/google-services. json` (identical to `app/google-services.json`)

## Resources & Assets Included

- **Fonts:** `res/font/inter.ttf`, `res/font/jetbrains_mono.ttf`, `res/font/rajdhani.ttf`
- **Images & Drawables:** `img_hero_arena.jpg`, `img_map_bermuda.jpg`, `img_map_clash.jpg`, `img_trophy_banner.jpg`, `img_fampay_qr.jpg`, `ic_dropzone_fg.jpg`, and adaptive launcher icons (`ic_launcher*`, `ic_admin_launcher*`).
- **XML Configs:** `AndroidManifest.xml`, `res/values/{colors,strings,themes,firebase_applet_config}.xml`, `res/xml/{backup_rules,data_extraction_rules}.xml`.
