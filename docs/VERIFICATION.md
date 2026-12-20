# Smooth Apple Plus 0.3.0 test record

**Status**   Apple’s email form and on-screen keyboard opened inside Smooth. No Apple account, password, payment method or verification code was entered. Subscriber authentication, session retention, account switching, paid playback and access to other purchases have not been verified.

## Android TV results

- Built release, debug and instrumented APKs with the Gradle wrapper version and local dependencies. Android lint reported no issues in either variant. All 14 JVM tests passed, including 3 web navigation tests and the optional test against public page captures.
- Verified version code 3 and APK Signature Scheme v2 with the local test certificate. APK SHA-256 is `aacc6eb92d17948cf3205b5553f3e15add0623b7360db0d416d101b0901e7632`.
- The signed APK upgraded an existing 0.2.0 installation. The remote opened the TV keyboard in AppleSiteActivity. Smooth’s separate native preview rendered video and paused at 4.8 seconds.
- Tested an isolated Android TV emulator with WebView 143.0.7499.24 at 1280 × 720. The remote reached **Sign in**, Apple’s **Continue with Email** dialog and the TV keyboard. Back returned to Smooth. **Watch** opened the correct Severance page and selecting S1 E1 opened **Good News About Hell**. Front-end checks used an unsigned-in debug session before enabling screen capture protection in both build types.
- The website’s **Return to Office: Season 2** trailer failed to show moving video. Android WebView logged a protected-media initialization error. A separate native Google Widevine sample passed on the same emulator. These observations do not establish the cause of Apple’s failure or compatibility with a physical TV.
- A physical-device acceptance test needs an existing subscriber to complete Apple’s own prompts privately. Choose a known included episode, verify picture, sound and seeking, reopen the app to check session persistence and confirm sign-out on the shared TV. Skip new trials and purchases.

## Repeat the native test

```text
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s SERIAL shell am instrument -w com.agreewithscotty.smoothappleplus.debug.test/androidx.test.runner.AndroidJUnitRunner
```

The instrumentation test uses Google’s [Media3 demo catalog](https://github.com/androidx/media/blob/release/demos/main/src/main/assets/media.exolist.json) and checks license delivery, first frame and at least three seconds of playback. No Apple account is needed.

The earlier identity-service experiment remains in the 0.2.0 source archive. This APK does not contact it.
