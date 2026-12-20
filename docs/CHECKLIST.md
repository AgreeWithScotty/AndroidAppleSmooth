# Smooth Apple Plus · Android TV checklist

**Current verdict**   Version 0.3.0 opens [Apple’s web experience](https://support.apple.com/en-euro/guide/tvplus/apdc0cb7ad64/web) inside Smooth. The TV remote reaches Apple’s email form and keyboard. Completing sign-in and playing paid titles remain unverified. Native public previews work.

**Scope**   Android TV and Google TV, US storefront, English, remote first. Apple now calls the subscription Apple TV. The Apple TV app also offers content outside that subscription. Check each offer before describing a title as included. See [Apple’s service overview](https://www.apple.com/tv-pr/about/) and [official Android listing](https://play.google.com/store/apps/details?id=com.apple.atve.androidtv.appletv&hl=en_US).

**Review method**   I examined the installed Apple TV 17.0.5 Android TV base APK, Apple’s public guides, developer documentation, US catalog and 16 title pages. Smooth tests used an Android TV API 36 emulator without Apple TV. The static package review used a separate connected TV. I did not open the official app, access account data or test an Apple subscription.

**How to use this list**   A checked item records a specific implementation or observation in this build. Open items require work or proof. P0 blocks the identified launch claim. P1 covers daily use and parity. P2 covers extensions that depend on market, rights and device. These priorities and targets are proposed for Smooth Apple Plus.

| Launch decision | Evidence required | Current position |
| --- | --- | --- |
| Private preview testing | Installable signed APK, real public video, remote operation and explicit fallback | Ready on the emulator |
| Apple website sign-in | Complete an existing subscriber login, return to a title, sign out and check the next session | Email form verified |
| Independent paid streaming | Documented access, authenticated entitlement, license, decoded frames and durable resume for the chosen title | Unverified on web, blocked for native |
| Distribution | Rights and naming review, privacy, production signing, physical device and store qualification | Pending |

## 01 · Provider access and product boundaries

The [Apple TV Feed](https://developer.apple.com/documentation/appletvfeed/) documents catalog metadata and partner access. The [Video Partner Program](https://developer.apple.com/programs/video-partner/) connects providers’ own services to Apple’s discovery surfaces. Neither source documents how this Android app can obtain subscriber playback rights.

- [x] **P0** Separate previews from protected playback. Never pass a preview off as a movie or episode.
- [x] **P0** Keep Apple sign-in within the website. Never read website cookies, form fields or keys into Smooth’s native code.
- [ ] **P0** Obtain written confirmation of supported Android TV integration, territories, product identifiers, app signing requirements and permitted playback paths.
- [ ] **P0** Confirm rights for listings, promotional images, previews, deep links and use of the product name before distribution.
- [ ] **P0** Obtain authorized account, subscription, content authorization, playback and DRM documentation plus sandbox credentials through approved channels.
- [ ] **P0** Obtain test users covering active, trial, expired, family, managed, restricted, wrong-region and concurrency-limited states.
- [ ] **P0** Confirm allowed devices, required hardware security, output protection, watermarking, permitted renditions and any certification obligations.
- [ ] **P0** Define a server boundary for protected integration credentials, rotation, revocation and approved rate limits. Scan a built APK for secrets.
- [x] **P0** Set the product target to standalone playback and eliminate the official-app dependency.

## 02 · Installation and standalone operation

Apple explains [TV setup and sign-in](https://support.apple.com/en-us/102472). Android defines [TV launcher, navigation and playback quality](https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality).

- [x] **P0** Install a signed TV APK with a Leanback entry, branded launcher resources, no required touchscreen and a separate package ID.
- [x] **P0** Remove external title intents, package launchers and store prompts. Validate title and episode paths locally.
- [x] **P0** Show an error when no WebView is installed or the Apple page cannot load.
- [ ] **P0** Test supported physical hardware with and without Apple TV installed. Verify the exact film and episode play within Smooth, including cold and warm launches.
- [ ] **P0** Recover cleanly from canceled sign-in, an app update, a wrong storefront or a removed title. Never silently open a different episode.
- [ ] **P0** Verify Back after a protected Apple stream restores the exact title, episode and selection.
- [ ] **P1** Test restricted profiles, disabled apps, low storage, first install, same-key upgrade and reinstall. Verify settings retention or explicit reset.

## 03 · Sign-in, profiles and parental controls

Use [Apple’s profile guide](https://support.apple.com/guide/tvapp/add-and-manage-profiles-atvba197d343/web) and [profile settings](https://support.apple.com/guide/tvapp/adjust-settings-for-profiles-atvbb113057f/web) as the reference. These account functions currently stay in Apple TV.

- [x] **P0** Open Apple’s email form and Android TV keyboard from Smooth with the remote. Require no separate registration or pairing service.
- [ ] **P0** Complete sign-in on tv.apple.com with an existing subscription. Confirm two-factor authentication, cancellation and sign-out on a TV.
- [ ] **P0** Use an approved TV subscription activation flow with QR and readable code where offered. Verify cancellation, expiry, refresh, rejection and slow networks.
- [ ] **P0** Require a successful account response before showing signed-in state. Verify two-factor challenges only in provider-controlled UI.
- [ ] **P0** Restore an authorized session after cold start. Test expiry, clock skew, refresh races, revoked device and forced sign-out.
- [ ] **P0** Sign out, remove device access and reset all profiles without retaining another household member’s history or entitlements.
- [ ] **P0** Enforce profile locks, parental ratings, purchase restrictions and unknown ratings on every route, including deep links, autoplay, trailers and search.
- [ ] **P0** Prevent mature previews from leaking into restricted profiles. Local previews in 0.3.0 have no Apple profile controls.
- [ ] **P1** Add, edit, select, lock and remove supported account and managed profiles. Refresh all personalized rows after switching.
- [ ] **P1** Isolate language, caption preferences, recommendations, queue, watched status, saved titles and cached data per profile.
- [ ] **P1** Test shared subscription access without assuming all profiles can use the same purchases or channels.

## 04 · Subscription, store and eligibility

Apple’s [Google Play listing](https://play.google.com/store/apps/details?id=com.apple.atve.androidtv.appletv&hl=en_US) distinguishes subscription content from other services and transactions. The [TV setup guide](https://support.apple.com/guide/tvplus/watch-on-smart-tvs-and-streaming-devices-apda10aaed81/web) describes device-dependent purchase options.

- [ ] **P0** Verify actual access per user, profile, region, device, offer and time window before playing. Never infer access from a title page or preview.
- [ ] **P0** Distinguish included, free, trial, coming soon, purchase, rental, channel, expired, blacked out and unavailable states.
- [ ] **P0** Handle lapsed billing, cancellations, restoration, refunds, grace periods and simultaneous-stream limits without repeated purchase prompts.
- [ ] **P0** Present prices, terms, renewals and purchase confirmation only through applicable provider and store flows. Test devices without transaction support.
- [ ] **P1** Surface the correct subscription management destination for the original biller. Verify switching accounts changes ownership.
- [ ] **P2** If licensed, add a separate purchase and rental library, rental start and expiry clocks, ownership refresh and region changes.

## 05 · Catalog, discovery and search

Compare with Apple’s [navigation](https://support.apple.com/guide/tvapp/navigate-the-apple-tv-app-atvb5e608b5e/web) and [discovery guide](https://support.apple.com/guide/tvapp/find-things-to-watch-atvbb35c9fc3/web). The TV guide shows a sidebar. Smooth uses a top menu and horizontal shelf.

- [x] **P0** Display 16 curated starter titles and merge public US listings by stable ID. Retain the last parsed shelf for failed refreshes.
- [x] **P0** Browse Home, Series and Movies with a remote. Update the selected hero, metadata and actions consistently with the card.
- [x] **P1** Search locally by available title, genre, year and cast. Show an empty result and allow recovery. Search covers loaded metadata only.
- [x] **P1** Provide a manual refresh, visible fallback state and local data reset with confirmation.
- [ ] **P0** Replace page parsing with an authorized, versioned catalog service. Confirm feed access and availability refresh rules using the [feed export guide](https://developer.apple.com/documentation/appletvfeed/requesting-a-feed-export).
- [ ] **P0** Preserve provider IDs across localization and title changes. Handle deletion, duplicate entries, dates, countries and absent artwork.
- [ ] **P0** Test offline startup, captive portals, HTTP throttling, partial feeds, schema drift and stale caches without showing false availability.
- [ ] **P1** Add provider-backed search across titles, actors, crew, sports, teams and collections with suggestions, voice input, normalization and pagination.
- [ ] **P1** Support separate latest, popular, genre, kids, editorial, upcoming, related and personalized shelves when the feed supplies them.
- [ ] **P1** Support view-all grids and long lists. Verify canceling a request or rapidly changing selection never shows the prior item’s information.
- [ ] **P1** Provide localized text, storefront-specific links, ratings and artwork. Verify long names, right-to-left layouts and fallback language.

## 06 · Details, episodes, lists and continuation

The public [Severance detail page](https://tv.apple.com/us/show/severance/umc.cmc.1srk2goyh2q2zdxcx605w8vtx) shows the distinction between individual episode links, trailers, bonus material, cast and available languages.

- [x] **P0** Show the selected title, description, genres, year, cast, rating and runtime when available. Verify the returned content ID before enabling preview playback.
- [x] **P1** Show selected episode names and descriptions in Smooth and retain the provider’s episode ID. Avoid claiming the list includes every season.
- [x] **P1** Save and remove local titles by ID, verify persistence through process restart, and confirm clearing data removes the local watchlist.
- [ ] **P0** Fetch all seasons and episodes, including specials, released and upcoming items. Verify sort order and selection by actual episode ID.
- [ ] **P0** Distinguish Start, Resume, Restart, Next Episode and Unavailable. Confirm the selected title, edition, audio and episode remain correct.
- [ ] **P0** Save playback position periodically and on seek, pause, Home, disconnect and shutdown. Prevent stale writes from undoing completion.
- [ ] **P0** Verify continue-watching and next-episode transitions across season boundaries, no next episode, missing episode, credits and series finale.
- [ ] **P1** Sync watchlist and history using an authorized profile service. Test offline changes, retries, conflicts and multiple devices.
- [ ] **P1** Add remove from Continue Watching, mark watched or unwatched, clear history, privacy opt-out, progress bars and remaining time.
- [ ] **P1** Show supported formats, advisories, full synopsis, cast and crew pages, trailers, extras, related titles, release schedule and sharing options.
- [ ] **P1** Offer optional skip intro, recap, credits and autoplay countdown only with reliable boundaries and a clear cancel action.

## 07 · Streaming, DRM and controls

Use [Apple’s playback controls](https://support.apple.com/guide/tvapp/control-playback-atvb5e386e66/web) as the interaction reference. [Media3 format support](https://developer.android.com/media/media3/exoplayer/supported-formats) and [Media3 DRM](https://developer.android.com/media/media3/exoplayer/drm) describe player capabilities. The provider must identify the approved streaming and licensing configuration.

- [x] **P0** Play a real public HLS preview in Media3. Confirm first frame, advancing position and natural end on a series preview.
- [x] **P0** Test a movie preview with media pause, ten-second forward seek and resume. Stop the player and release its session when the activity stops.
- [x] **P0** Keep the preview activity private, reject unrecognized preview URLs, cap preview resolution at 1080p and expose retry or exit on failure.
- [x] **P0** Verify protected playback on a public Media3 Widevine test stream. Require a license event, rendered frame and at least three seconds of playback.
- [x] **P0** Reject identity-only responses, mismatched asset IDs, expired grants, unknown formats and unapproved hosts. Do not open a different app on failure.
- [ ] **P0** Request the exact asset’s authorized playback session after entitlement. Verify asset, profile, session ID, language, expiry and concurrency rules.
- [ ] **P0** Implement the provider-approved manifest, DRM system, license requests, renewals, secure surface, device provisioning, output rules and session teardown.
- [ ] **P0** Confirm the correct title’s license is granted and the first video frame renders with advancing audio and video. Record only redacted evidence.
- [ ] **P0** Prove denial for expired, unauthorized, revoked and unsupported devices. Respect output restrictions and explain supported recovery.
- [ ] **P0** Measure cold start, rebuffering, dropped frames, AV sync and seek latency under changing bandwidth. Test recovery from CDN, DNS and connection failures.
- [ ] **P0** Exercise play, pause, replay, seek, hold-to-scan, timeline, media keys, audio focus, screensaver, Back, Home, standby and return across supported remotes.
- [ ] **P0** Verify no background video or audio after Home, no duplicate session after resume and no dead controls after switching audio output.
- [ ] **P1** Test adaptation across codecs and qualities with actual device capabilities. Verify SDR, HDR10, Dolby Vision, 4K, stereo, surround and Atmos only where licensed and supported.
- [ ] **P1** Test HDMI receiver changes, Bluetooth, frame-rate changes, display mode switches and safe fallback on decoder errors.
- [ ] **P1** Validate subtitle selection, audio descriptions, alternate language, forced tracks, caption timing, persistent preferences and rewatch captions.
- [ ] **P1** Add compact retry, restart, relink or support actions for each failure category without silently changing asset, quality entitlement or security level.

## 08 · Sports and platform-specific features

Check current territory coverage against [Apple’s feature guide](https://support.apple.com/guide/tvapp/find-things-to-watch-atvbb35c9fc3/web). The [Android mobile guide](https://support.apple.com/guide/tvapp-android/watch-apple-tv-devfa2267c4b/web) has a different navigation and download model from TV.

- [ ] **P1** Confirm included sports by country and season, including MLS, Formula 1 in the US and Friday Night Baseball where offered. Separate sports from similarly named films.
- [ ] **P1** Show upcoming, live, delayed, postponed, interrupted, completed, replay and highlights states in the local time zone.
- [ ] **P1** Verify live edge, start over, return to live, DVR limits, resume after outage, overtime, replay transition and seek bounds.
- [ ] **P1** Check regional rules, language and commentary feeds, favorite teams, spoiler controls, score visibility, reminders and notification consent.
- [ ] **P2** Add alternate feeds or multiview only with licensed streams and verified decoder and bandwidth limits.
- [ ] **P2** Evaluate Android TV system search, launcher recommendations and Watch Next with actual availability, opt-out and accurate deep links.
- [ ] **P2** Scope mobile casting, offline downloads, offline licensing and storage management separately. Exclude mobile-only features from TV acceptance unless explicitly supported.

## 09 · Remote, accessibility and privacy

Follow [Android TV navigation](https://developer.android.com/training/tv/get-started/navigation), [Apple TV accessibility](https://support.apple.com/guide/tvapp/change-accessibility-settings-atvbaeff85db/web) and [Apple’s privacy controls](https://support.apple.com/guide/tvapp/atvb2eb91635/web).

- [x] **P0** Verify initial focus, horizontal scrolling, opening details and restoring selection on Back.
- [x] **P0** Keep saved titles in app-private preferences, disable backup of preferences and keep native catalog search local.
- [ ] **P0** Complete every screen with only D-pad, Center and Back. Verify large lists, long press, rapid key repeats, keyboard dismissal, nested dialogs and return to launcher.
- [ ] **P0** Verify readable text at viewing distance, overscan, contrast on bright art, safe focus rings, long titles, larger fonts and reduced motion.
- [ ] **P0** Test TalkBack ordering, unique actionable labels, focus announcements, subtitle styling, SDH, audio description and supported sign-language tracks.
- [ ] **P0** Document all device and network data flows. Include image requests, title lookups on focus, preview hosts, local preferences, retention and deletion.
- [ ] **P0** Verify no sensitive sessions, codes, signed URLs, personal identifiers or viewing history in logs, screenshots, analytics, backups or crash reports.
- [ ] **P0** Review vendor redirects and trust boundaries, account reset, TLS and SDK dependencies. Verify clear data during an in-flight refresh.
- [ ] **P1** Provide in-app privacy choices, language and autoplay preferences, support details and an accessible redacted diagnostic export.

## 10 · Verification and release

- [x] **P0** Compile the TV app, run the catalog tests, run Android lint and exercise the installed test package.
- [ ] **P0** Run the real-device matrix below. Record app, Apple TV app and OS versions, model, region, profile class, network, expected result and actual outcome.
- [ ] **P0** Compare signed-in reference flows on a supported TV. Record availability and UX differences without capturing private account screens.
- [ ] **P0** Verify install and upgrade signatures, unique package, dependency inventory, rollback build, release notes, support contacts and separate production signing.
- [ ] **P0** Confirm app naming, content permissions, store descriptions, accessibility, age rating, child protections and data disclosures before submission.
- [ ] **P0** Test a long viewing session with repeated seeks, app switches, episode changes and network loss. Verify stable memory, no ANRs and no orphaned sessions.
- [ ] **P1** Add repeatable UI tests for focus, search, empty lists, cached startup, player recovery, failed intents and activity recreation.
- [ ] **P1** Collect opt-in redacted timings by stage and attempt, error class, response status, DRM result, first frame and playback completion. Never log raw media requests.
- [ ] **P1** Monitor provider changes and preview failures with bounded retries, service-status messaging and a way to disable a broken integration.
- [ ] **P1** Set performance budgets from measurements. Suggested starting targets are p95 cold browse under 3 seconds, p95 input response under 100 ms, p95 first frame under 5 seconds and rebuffering under 1% on stable broadband.

## Acceptance matrix

| Run | Setup | Required proof |
| --- | --- | --- |
| A · Public preview | Fresh Android TV emulator without Apple TV | Browse, play preview, seek, end, return to title, in-app access status |
| B · Entry | Physical Android TV and Google TV | Connect, cancel, sign out, reconnect and restore the selected episode without opening another TV app |
| C · Eligibility | Authorized test accounts in each target region | Allow and deny cases match the official app, including expiry and family restrictions |
| D · Protected playback | Certified HD and 4K devices, direct and receiver HDMI paths | Exact asset, valid grants, first frame, advancing position, track change and renewal |
| E · Continuation | Two devices, two profiles, show spanning seasons | Resume, completion, next episode, clear history and no profile leakage |
| F · Network | Offline, throttled, intermittent and restored network | Useful cached UI, bounded waits, retry, correct resume, no wrong-title fallback |
| G · Accessibility | Basic remote, media remote, TalkBack, captions, larger text | Complete tasks without touch, audible and visible focus, no clipped controls |
| H · Live | Eligible live event and replay | Correct clocks, live edge, seek limits, delayed start, interruptions and event end |
| I · Longevity | Low-memory device, two-hour run, restart and upgrade | No crash, lost queue, leaked audio, resource growth or duplicate playback |

Preserve evidence per run. Passing A does not establish B through I. A public trailer never establishes full-title entitlement.
