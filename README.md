# Smooth Apple Plus

Android TV and Google TV test app, version 0.3.0. Android 8.0 or later and Android System WebView are required for the website. [Download the signed test APK](packages/android-tv/0.3.0/SmoothApplePlus-0.3.0-tv-test.apk?raw=true) or [verify its checksum](packages/android-tv/0.3.0/SHA256SUMS.txt). It shares the 0.2.0 test certificate.

**Playback status**   The Apple sign-in screen opened in the TV emulator. A web trailer failed to play. Paid playback is unverified.

## Sign in and watch

1. From **Watch**, press Right and select **Sign in**. Smooth opens tv.apple.com inside the app.
2. Check that the pointer is over Apple’s **Sign In** button, then press OK. Choose **Email** and follow Apple’s instructions using the account that already pays for TV. Skip the trial offers.
3. Browse there or press Back to return to Smooth. **Watch** opens the selected title on Apple’s site. Select a specific episode in **Details**. **Preview** uses Smooth’s separate native player.

Use the arrows to move the pointer. Hold an arrow for faster movement. Move beyond the top or bottom to scroll. If the pointer fades, press OK to show it again. Back dismisses the keyboard, exits full screen or goes back.

Apple hosts the login and web player. No Smooth account, server, activation code or official Apple TV app is required to reach the form. [Apple’s web instructions](https://support.apple.com/en-euro/guide/tvplus/apdc0cb7ad64/web) describe existing subscription sign-in. Apple does not specifically confirm TV WebView compatibility there. Paid playback, purchases, add-ons and account persistence are unverified. See [test results](docs/VERIFICATION.md).

## Shared TVs and privacy

- Android WebView stores site data, including cookies, in this installation. Smooth does not read login fields or copy Apple session cookies into its native player. Everyone using this installation shares the web session. Sign out on Apple’s website. **Settings → Clear data** deletes local cookies, site storage, cached listings and the Smooth watchlist.
- Native browsing uses public US listing and artwork requests. Search within Smooth uses the local catalog. Search and sign-in within Apple’s pages go to Apple. Native previews do not use Apple’s profile restrictions.
- The local catalog is partial. Use Apple’s website for titles missing from Smooth. This is an independent test project. Review rights, branding and privacy before distribution.

[Interactive checklist](docs/CHECKLIST.html) · [Checklist sources](docs/CHECKLIST.md) · [Official app findings](docs/STANDALONE.md) · [Android project](source/android-tv/)

## Build from source

Open `source/android-tv` in Android Studio or use the Gradle wrapper there. Set `JAVA_HOME` and `ANDROID_HOME` for a compatible JDK and Android SDK. This build used Temurin 27.0.1.1+4, Gradle 9.9.4, Android Gradle Plugin 9.5.3, Android platform 37.2, Build Tools 37.0.0 and Java 17 bytecode. The initial build needs dependency downloads or a populated cache.

```powershell
.\gradlew.bat assembleRelease assembleDebug assembleDebugAndroidTest testDebugUnitTest lintRelease lintDebug
```

On Linux or macOS use `sh gradlew` with the same tasks. The test APK appears under `app/build/outputs/apk/release/`. This project intentionally uses the local debug certificate for both variants. The debug package adds `.debug`. A different certificate cannot update an existing install signed by this build. No signing keys are included.

The source includes thirteen self-contained Android project unit tests and an optional test against locally captured public pages. Set `APPLE_PUBLIC_PAGES` to a folder with `home.html` and the 16 title pages named by their URL slug, such as `severance.html`. That test skips when the folder variable is unset. Page captures are excluded from the archive. See the verification record for the separate device test.

Run `python tools/checklist.py` to regenerate the interactive tracker after editing the Markdown checklist.

## Branches

- `main` = new builds
- `testing` = test channel
- `release` = public/live channel

Updates go `main` -> `testing` -> `release`, never straight to `release`.

## Downloads

- Test: https://github.com/AgreeWithScotty/AndroidAppleSmooth/releases/download/testing/AndroidAppleSmooth-testing.apk
- Public: https://github.com/AgreeWithScotty/AndroidAppleSmooth/releases/latest/download/AndroidAppleSmooth.apk

These release URLs stay empty until **Update repository** publishes an APK. Commit the signed file as `packages/android-tv/<version>/*.apk` or `dist/AndroidAppleSmooth-<version>.apk` on `testing` or `release`.

## Install with Downloader

1. On the Android TV, install **Downloader** by AFTVnews from the Play Store if it is not already installed.
2. Open Downloader.
3. Enter the test URL or the public URL above and start the download.
4. When the APK finishes, install it. If Android asks, allow Downloader to install unknown apps, then install again.
5. Open **Smooth Apple Plus** from the app list.

## Actions

**Build APK** runs on pushes to `main` and `testing`, and manually. It succeeds with a notice when the branch has no Android project, or when the project has no Gradle wrapper yet.

**Update repository** runs manually from Actions (`workflow_dispatch` on `main`). It publishes the newest `packages/android-tv/<version>/*.apk` on `testing`, falling back to `dist/AndroidAppleSmooth-*.apk`, as the `testing` prerelease (`AndroidAppleSmooth-testing.apk`, not Latest). When `release` has an APK, it publishes `v<version>` as Latest, including `AndroidAppleSmooth.apk`.
