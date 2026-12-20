# Android Apple Smooth

Android TV app repository. Source and signed APKs land here as the app is built.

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
