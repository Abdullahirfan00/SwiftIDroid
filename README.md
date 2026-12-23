# Swift iDroid iOS

Swift iDroid iOS is a standalone Android application built with Java and Android SDK views. It is an original Android interface inspired by modern mobile design; it is not a launcher, does not emulate iOS, and does not include Apple's software.

## Features

- An adaptive, scrollable home screen with eleven in-app tools.
- Safari-style browsing using Android WebView; Photos image selection; an in-app camera preview and photo capture.
- Phone number pad with Android-managed call placement, on-device contact browsing and creation, and in-app SMS composition and sending.
- Persistent light/dark appearance, local audio playback, upcoming calendar events and event creation, alarm/timer controls, and a working calculator.
- Runtime permissions are requested only when needed. Android provides the protected telephony, contacts, calendar, media, and notification APIs used by the app; media selection uses Android's system picker.

## Device compatibility

- `minSdk 26` supports Android 8.0 and later. The app compiles and targets API 35 (Android 15); newer releases use Android's compatibility behavior for that target. Android 17 is not compiled or device-tested in this environment, so confirm on an API 37 emulator/device before release.
- The app uses Java and the standard Android SDK only: there are no native libraries, ABI filters, Samsung-specific APIs, or ABI split outputs. The default APK is therefore a single package usable on ARM64 and 32-bit ARM devices, as well as other supported Android ABIs.
- Layout dimensions use density-independent units and text uses scaled pixels. Content scrolls vertically on compact screens; keypad and calculator keys use weighted widths.
- Camera hardware is optional. Camera capture, calling, SMS, contacts, calendar access, and notifications handle missing hardware or denied runtime permissions with an in-app explanation.
- Test Android 8.0 and newer compatibility on API 26 and current emulator images. The compile/target SDK remains API 35 to match the pinned build toolchain.
- Newer Android APIs are used behind SDK checks where required (window insets, notification permission, exact-alarm access, predictive back, and system-bar appearance). Camera preview still uses deprecated Camera1 APIs; media selection uses the deprecated activity-result callback for Android's system picker. The legacy `onBackPressed` and pre-30 window/display calls are retained only as guarded compatibility fallbacks.
- The GitHub Actions workflow can optionally run an API 37 emulator smoke test. On manual dispatch, enable **Android 17 emulator compatibility** to install and open all eleven in-app screens on the emulator. This tests navigation/screen startup, not external device services such as cellular SMS or camera hardware; API 37 image availability depends on Google's SDK repository.

## Build

### Requirements

- Android Studio with JDK 17 selected as the Gradle JDK.
- Android SDK Platform 35 and Android SDK Build-Tools 35.0.0.
- Internet access for the initial Gradle sync, which downloads Android Gradle Plugin 8.6.1 and the Gradle 8.10.2 distribution.
- Network access to Google's Maven repository (`dl.google.com`) and Maven Central (`repo.maven.apache.org`); AGP is published by Google and cannot be resolved from Maven Central alone.

The project has no third-party app-library dependencies. It uses Android SDK APIs, Android Gradle Plugin 8.6.1, and the Gradle 8.10.2 wrapper. The supported build JDK is 17.

### Windows: Android Studio setup

1. Install current Android Studio for Windows and a 64-bit JDK 17. For example, download the JDK 17 Windows x64 MSI from Eclipse Temurin, install it, and note the JDK folder (for example, `C:\Program Files\Eclipse Adoptium\jdk-17...`). Do not assume Android Studio's bundled JBR is JDK 17.
2. Open the `SwiftIDroid` project folder in Android Studio and allow it to use the project's Gradle wrapper.
3. Open **Tools > SDK Manager > SDK Platforms**. Select **Android 15.0 (API 35)**. In **SDK Tools**, enable **Show Package Details** and select **Android SDK Build-Tools 35.0.0** and **Android SDK Platform-Tools**, then click **Apply**.
4. Open **File > Settings > Build, Execution, Deployment > Build Tools > Gradle**. Set **Gradle JDK** to the installed JDK 17 (use **Add JDK** if it is not listed). This controls the Gradle JVM; setting only `JAVA_HOME` in a terminal does not change Android Studio's Gradle JDK.
5. Check network access before syncing. From PowerShell:

   ```powershell
   Resolve-DnsName dl.google.com
   Test-NetConnection dl.google.com -Port 443
   Invoke-WebRequest "https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/8.6.1/gradle-8.6.1.pom" -Method Head
   Test-NetConnection repo.maven.apache.org -Port 443
   ```

   The build machine must resolve and reach Google Maven (`dl.google.com`) and Maven Central (`repo.maven.apache.org`) over HTTPS. If your network uses a proxy, configure it in **File > Settings > Appearance & Behavior > System Settings > HTTP Proxy** (menu wording can vary by Android Studio release), or request firewall/DNS access from your network administrator. For command-line Gradle behind a proxy, put the proxy host and port in `%USERPROFILE%\.gradle\gradle.properties`; add credentials only if your administrator requires them, and never commit credentials. The project already configures `google()`, `mavenCentral()`, and `gradlePluginPortal()`—do not replace repositories or change dependency versions to work around blocked network access.
6. Wait for Gradle sync to complete successfully. Confirm **Gradle 8.10.2**, **AGP 8.6.1**, and **Gradle JDK 17** in the project/sync output before building.
7. Generate a signed universal APK: select **Build > Generate Signed Bundle / APK > APK > Next**. Choose module `app`, then select an existing keystore or click **Create new** and complete the key details. Securely back up the keystore and passwords; they cannot be recovered if lost. Choose the **release** variant, leave signature versions at Android Studio's defaults, then finish the wizard.
8. Use the completion notification's **Locate** link to find the signed APK. The project has no ABI splits or native libraries, so the APK is universal across supported device ABIs. Verify the file exists and, with Build-Tools installed, verify its signature:

   ```powershell
   Test-Path "C:\path\shown\by\Android Studio\app-release.apk"
   & "$env:ANDROID_SDK_ROOT\build-tools\35.0.0\apksigner.bat" verify --verbose "C:\path\shown\by\Android Studio\app-release.apk"
   ```

### Command line

From PowerShell, set `JAVA_HOME` to your installed JDK 17, verify the wrapper/JVM, then build:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17..."
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat --version
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

In `gradlew.bat --version`, verify the launcher and daemon JVM both report version 17. On Ubuntu/Debian, JDK 17 can be installed with `sudo apt install openjdk-17-jdk`; a common `JAVA_HOME` is `/usr/lib/jvm/java-17-openjdk-amd64`.

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk` and is signed with the local Android debug key, so it can be installed for testing. Debug keys are not suitable for public releases or consistent app updates. The command-line release task produces an unsigned APK at `app/build/outputs/apk/release/app-release-unsigned.apk` unless signing environment variables are set. The Android Studio signing wizard can create a signed APK. Never commit the keystore or its passwords.

### GitHub builds and public signed releases

Pushes, manual workflow runs, and GitHub Releases build a signed release APK using the repository's persistent signing key. The workflow verifies the signature and uploads it as `SwiftIDroid-Android-APK`. Pull requests build a debug APK instead, without exposing signing secrets, and upload it as `SwiftIDroid-Android-APK-PR-Debug`. On the workflow run's summary page, download the relevant ZIP from the **Artifacts** section and extract the `.apk`. Signing requires these repository secrets under **Settings > Secrets and variables > Actions**:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded `.jks` keystore.
- `ANDROID_KEYSTORE_PASSWORD`: Keystore password.
- `ANDROID_KEY_ALIAS`: Signing key alias.
- `ANDROID_KEY_PASSWORD`: Signing key password.

Create a GitHub Release from the repository's **Releases** page. Publishing the release starts the workflow; on success, Actions also attaches `app-release.apk` to that release. Keep a secure backup of the keystore and passwords: losing them prevents signing compatible updates.

If Android Studio has not already configured the SDK path, let it create `local.properties`; do not commit that machine-specific file.
