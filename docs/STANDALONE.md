# Standalone Apple TV feasibility and implementation

**Version 0.3.0**   Smooth opens [tv.apple.com](https://tv.apple.com/) inside Android System WebView. Apple handles its account prompts and web player. The native catalog, local watchlist and public preview player remain separate. No additional server, pairing or Apple TV app launch is involved. Full paid playback is unverified. See [test results](VERIFICATION.md).

## What the installed Apple TV app exposes

I reviewed the base APK of the [official Android package](https://play.google.com/store/apps/details?id=com.apple.atve.androidtv.appletv&hl=en_US) already installed on a connected Android TV. I inspected the package without opening it, reading its application data, or accessing a user session. This was a static review of that installed version. I did not evaluate its native ABI split or run a signed-in comparison.

| Evidence | Observation | Relevance to Smooth |
| --- | --- | --- |
| Package and signature | com.apple.atve.androidtv.appletv, version 17.0.5, code 170500, min API 26, target API 36. APK v3 signature verification passed. | Identifies this specific reference build. No claim that it is the latest version. |
| Manifest | MainActivity is the Leanback launcher and handles HTTPS links for tv.apple.com. Other components include TV recommendations, continuation updates and Android infrastructure. | Opening the published title link starts another app. I found no exported interface that provides an Apple TV session, entitlement, manifest or playback license. |
| Packaged English UI resources | QR sign-in, remote sign-in, code expiration, wrong-account and confirmation errors, two-factor verification, expired sessions and removing a user. | Model cancellation, expiration, confirmation and recovery. These strings do not document a reusable login protocol. |
| Playback UI resources | Unavailable content, regional restrictions, expired rentals, HTTP 403 and device concurrency limits. | Each failure needs its own action. Do not auto-select another asset. |
| Android framework references | The base DEX references Android MediaDrm and MediaSession. | This supports investigating standard DRM and Android media controls. It does not establish Apple’s license format, accepted app identities or use of a particular player library. |

The base APK’s SHA-256 was `6b55871b0a37db86116f460a70540c5f7578cb8d1b3565367aea5c14ca65504b`. The official APK, program code, localization resources and signing material are excluded from the deliverables.

## How sign-in works

**Sign in** loads the Apple TV homepage. **Watch** and the episode buttons open validated Apple title links in the same WebView profile. A remote pointer supports clicking and scrolling. Android’s keyboard handles text entry. The app uses the default user agent, accepts only HTTPS Apple subdomains for top-level navigation and limits protected media permission to tv.apple.com. It has no script bridge or native access to field values. Settings can clear local web data.

[Apple’s web guide](https://support.apple.com/en-euro/guide/tvplus/apdc0cb7ad64/web) covers existing subscriptions in a browser. It does not promise compatibility with embedded Android TV WebView or availability of every product purchased through another Apple interface. The earlier 0.2.0 identity experiment is retired. Its [Sign in with Apple flow](https://developer.apple.com/documentation/signinwithapple/incorporating-sign-in-with-apple-into-other-platforms) only established identity for a separate app.

## Requirements for a separate native subscription player

Apple’s [TV catalog feed](https://developer.apple.com/documentation/appletvfeed/) is a metadata service. The [partner integration guide](https://tvpartners.apple.com/support/3705-integrating-your-app-with-apple-tv-app) describes how providers publish their own availability and subscription status to Apple. The [eligibility page](https://tvpartners.apple.com/support/3660-video-app-integrations-partnership-requirements) covers Apple-platform integrations. I found no public agreement or API in those materials that authorizes a separate Android package to play Apple’s subscription library. Whether a private arrangement is available to this project is unknown.

Before implementing a working Apple TV adapter, obtain an explicit answer from Apple covering the following points.

- Can this package and its signing identity be registered to distribute Apple TV subscription content on Android TV in the intended territories?
- Which supported authentication or device-linking flow identifies an Apple TV subscriber? Can it be associated with a Smooth identity, or is a different account mechanism required?
- What service returns per-profile, per-asset rights, regional eligibility, concurrency limits, approved renditions, playback sessions and revocation signals?
- Which player SDK, DRM, provisioning, secure output and license-renewal rules apply? Is Media3 supported? Which service hosts and signing requirements apply to this package?
- What test accounts, entitled and denied assets, device certification, audit and distribution permissions are available?

The app’s internal grant format is an isolated test format for the Google test stream. The reference implementation accepts a validated asset ID, authorization status, expiry in Unix seconds, format, approved manifest URL and license URL. The Android code checks exact asset binding, expiration, HTTPS, allowed hosts and the configured DRM type, then passes a one-time in-memory handle into a private player activity. A series ID cannot silently select an episode. It is possible that an approved integration would require a different SDK or format. Replace the interface accordingly.

The current player uses [Android Media3 DRM](https://developer.android.com/media/media3/exoplayer/drm) with Widevine for a compatibility test. It keeps platform provisioning separate from the content hosts, uses the specified license URI, and does not override the device’s security level. The [official Media3 test catalog](https://github.com/androidx/media/blob/release/demos/main/src/main/assets/media.exolist.json) supplies the test stream. Its URLs occur only in the Android test source.

**Final proof required**   A real authorized Apple account must select a specific paid episode, receive an entitlement and approved playback session, obtain a license on the supported device, render the correct title, advance video and audio, seek, resume and stop cleanly. A second, ineligible account must be denied. Neither a successful identity login nor a Google DRM test proves Apple TV subscription playback.
