# Android Apple Smooth

Native Android TV and Google TV app for Apple TV, version 0.1.0. Built for the onn 4K Google TV box and its remote.

[Download the signed APK](packages/android-tv/0.1.0/AndroidAppleSmooth-0.1.0-tv-private.apk?raw=true) or [verify its checksum](packages/android-tv/0.1.0/SHA256SUMS.txt).

The app browses Apple’s public TV catalog: Home, TV Shows, Movies, Collections, genre walls, Sports, Search, series seasons and episodes. Public trailers play in the Media3 player. Subscription features and live sports playback need Apple’s official TV app entitlement and Widevine or FairPlay licenses. See [service notes](docs/SERVICE.md) and the [TV spec](docs/SPEC.md).

## Sign in and watch

1. Open **Android Apple Smooth**. The first launch shows the TV sign-in screen.
2. Choose **Continue on this TV**. The session stays on this installation and later launches open Home directly.
3. Browse with the D-pad. OK opens a title. Back returns and restores focus.
4. **Play trailer** starts a public preview when Apple publishes one. Audio, subtitles, and seek are on the player.

Apple’s official Android TV app can sign in with the remote or with a QR code at `link.apple.com`. Apple does not publish that device-code service for other apps. This project does not collect Apple ID passwords.

## Build from source

Open `source/android-tv` and use the Gradle wrapper. JDK 21 and an Android SDK with platform 35 are enough.

```bash
cd source/android-tv
./gradlew assembleRelease testDebugUnitTest
```

The release APK is written under `app/build/outputs/apk/release/`. The committed package is `packages/android-tv/0.1.0/AndroidAppleSmooth-0.1.0-tv-private.apk`.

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
5. Open **Android Apple Smooth** from the app list.

## Actions

**Build APK** runs on pushes to `main` and `testing`, and manually. It succeeds with a notice when the branch has no Android project, or when the project has no Gradle wrapper yet.

**Update repository** runs manually from Actions (`workflow_dispatch` on `main`). It publishes the newest `packages/android-tv/<version>/*.apk` on `testing`, falling back to `dist/AndroidAppleSmooth-*.apk`, as the `testing` prerelease (`AndroidAppleSmooth-testing.apk`, not Latest). When `release` has an APK, it publishes `v<version>` as Latest, including `AndroidAppleSmooth.apk`.
