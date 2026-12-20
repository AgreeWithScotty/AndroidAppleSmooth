# Apple TV service notes

Verified 20 December 2026 against the public `tv.apple.com` web client and `uts-api.itunes.apple.com`. Apple does not publish these catalog routes. They can change without notice.

This app uses public catalog and artwork endpoints, plus public preview playlists. It does not bypass DRM, scrape paid streams, or mint Apple licenses.

## What the catalog contains

Apple TV (channel `tvs.sbd.4000`) exposes:

- Apple Originals: series, movies, documentaries, kids and family
- Curated shelves and rooms (collections, genre rooms, Top 10 charts)
- Live and recent sports on dedicated channels: MLS (`tvs.sbd.7000`) and Formula 1 (`tvs.sbd.241000`)
- Search across shows and movies
- Series → seasons → episodes
- Continue Watching and Up Next shelves, which stay empty until an Apple user token is present
- Profiles, which are part of the signed-in Apple TV experience

US storefront `sf=143441`, locale `en-US`. Storefront metadata is public at `/uts/v3/storefronts`.

## Bootstrap

1. `GET https://tv.apple.com/`
2. Read `serialized-server-data` → `UtsConfigureIntent.configureParams`
3. Fields used: `developerToken` (JWT), `caller=web`, `pfm=web`, `locale`, `sfh` (storefront), `v` (API version, currently `102`), `baseUrl=https://tv.apple.com/api`
4. The same HTML also contains `utsk`, required on UTS calls

Catalog requests send:

- `Authorization: Bearer <developerToken>`
- Query: `caller`, `locale`, `pfm`, `sf`, `v`, `utsk`
- `Origin` / `Referer`: `https://tv.apple.com`

`https://tv.apple.com/api/uts/...` and `https://uts-api.itunes.apple.com/uts/...` both answered for the routes below. The app calls `uts-api.itunes.apple.com`.

Unauthenticated calls without `utsk` return `400 Missing required param: utsk`.

## Catalog endpoints

| Purpose | Route | Notes |
| --- | --- | --- |
| Tabs | `GET /uts/v3/tabs` | Apple TV, Formula 1, MLS |
| Home canvas | `GET /uts/v3/canvases/channels/tvs.sbd.4000` | First shelf page; canvas `nextToken` is a shelf offset such as `10` |
| Home page 2 | same route + `nextToken=10` | Includes Browse by Category rooms |
| Room | `GET /uts/v3/canvases/rooms/{roomId}` | TV Shows, Movies, Kids, genre rooms |
| Shelf page | `GET /uts/v3/shelves/{shelfId}` | `nextToken` looks like `1:0:20` |
| Search | `GET /uts/v3/search?searchTerm=` | Parameter is `searchTerm`, not `term` |
| Search landing | `GET /uts/v3/search/landing` | |
| Show | `GET /uts/v3/shows/{umc.cmc…}` | seasons map, badges, preview playables |
| Show episodes | `GET /uts/v3/shows/{id}/episodes?nextToken={skip}:{take}` | Default window is 6; `0:50` returned all 44 Ted Lasso episodes |
| Movie | `GET /uts/v3/movies/{umc.cmc…}` | |
| Season metadata | `GET /uts/v3/seasons/{seasonId}/metadata` | |
| Sports list | `GET /uts/v3/sports` | |
| Leagues | `GET /uts/v3/leagues` | Formula 1 and MLS |
| MLS canvas | `GET /uts/v3/canvases/channels/tvs.sbd.7000` | Sporting events, clubs |
| F1 canvas | `GET /uts/v3/canvases/channels/tvs.sbd.241000` | Races and grands prix |
| Watchlist | `GET /uts/v3/watchlist` | `405` without a user session |

### Room ids used by the app

- TV Shows: `edt.item.690d376a-3d01-4c9f-825e-79e3f8ba78ea`
- Movies: `uts.room.movies-on-apple-tv`
- Kids & Family: `uts.room.kids-tv-plus`
- Comedies: `edt.item.6452ad5e-06aa-4fcf-9411-ea551f0bf88a`
- Dramas: `edt.item.6452b08d-74b7-469c-8398-16932e421e67`
- Sci-Fi: `edt.item.650b3154-accd-4b87-9f89-6bde117cee31`
- Thrillers: `edt.item.690cf573-8799-46cd-afb2-5e05e157044f`
- Crime: `edt.item.690cf4c6-9eb0-458d-bf61-9e834befe4fb`
- Nonfiction: `edt.item.645ac94d-2a19-439b-8a72-c8588eb16067`
- Action Adventure: `edt.item.690d34b6-2288-4c14-a4bd-8c8b2073b1e5`

Genre browse opens the room, then walks every shelf `nextToken` until Apple returns no further token. Comedy “All Comedy TV Shows” paginated to 34 unique titles in two pages during verification.

### Pagination

- Canvas shelves: `nextToken` on the canvas (`10` on Apple TV home)
- Shelf items: `nextToken` on the shelf (`1:0:20`, then the next page, until the field is absent)
- Episodes: `nextToken={skip}:{take}`

The app fetches the first page for the current screen and requests the next page when focus nears the end of a list.

## Artwork

Image objects include a `url` template and native `width` / `height`. Replace `{w}`, `{h}`, and `{f}`:

```
https://is1-ssl.mzstatic.com/image/thumb/…/{w}x{h}sr.{f}
https://is1-ssl.mzstatic.com/image/thumb/…/{w}x{h}.{f}
https://is1-ssl.mzstatic.com/image/thumb/…/{w}x{h}CA.TVA23C01.{f}
```

Verified variants on titles such as Ted Lasso and Interstellar:

| Field | Typical size | Use |
| --- | --- | --- |
| `posterArt` | 2000×3000 (2:3) | Poster tiles |
| `contentImage16X9` | 3840×2160 (16:9) | Key art, episode-style stills |
| `shelfItemImage` | shelf-specific | Home and room lockups |
| `contentLogo` | wide transparent logo | Title treatment |
| `contentImage` | 4320×3240 | Backdrop |
| `contentImageTall` | 1680×3636 | Tall backdrop |
| Episode `contentImage` | 3840×2160 | Episode still |

The app requests exact pixel sizes for the tile, caches with Coil, and fits art inside the tile aspect ratio so title treatment stays visible.

## Sign-in

Official Apple TV apps on Android TV and Google TV offer:

- Sign in on this TV with the remote
- Sign in on a mobile device: QR code, or `link.apple.com` plus an on-screen code

Apple Support: [Get the Apple TV app on your smart TV](https://support.apple.com/en-us/102472).

There is no public third-party device-code or QR API. Apple Account sign-in, two-factor prompts, and `media-user-token` minting belong to Apple’s own clients. This app does not reverse those flows and does not collect Apple ID passwords.

What this app does:

- Shows a TV sign-in screen that explains Apple’s official device sign-in and records a local profile for this installation
- Persists that local session in EncryptedSharedPreferences
- Opens Home on the next launch when a stored session exists
- Keeps Up Next and resume points on device, because Apple watchlist and play-history routes require an Apple user token this client cannot obtain

Purchases and subscriptions are not available from Android TV in Apple’s own app either. An existing Apple TV subscription is managed on another device.

## Playback and DRM

Entitled movies and episodes return `isEntitledToPlay: false` and no stream assets when the caller has no Apple user token.

Public preview objects (`previewVideoWide`, trailers) include an `hlsUrl` on `play-edge.itunes.apple.com`. The Ted Lasso preview master playlist and a selected variant playlist contained no `EXT-X-KEY` tags. Those preview playlists are clear HLS with separate audio and subtitle renditions. Media3 ExoPlayer can play them, including track selection and seek.

Feature playback is different:

- Apple’s web player uses FairPlay (`fpsKeyServerUrl` on `play-edge.itunes.apple.com`)
- Android clients use Widevine (`wideVineCertificateUrl` on `play.itunes.apple.com`)
- License requests need Apple entitlement and Apple’s license servers

This app wires Media3 ExoPlayer and Widevine support for a licensed MediaItem when a lawful stream URL and license URI are available. It does not call Apple license servers with forged credentials, does not strip DRM, and does not play subscription features without entitlement.

Live sports events appear in the MLS and Formula 1 canvases. Playback of those events has the same entitlement and DRM limits as other Apple TV features.

## Honest limits

- Catalog, search, artwork, seasons, and episodes work without an Apple Account
- Apple Continue Watching, Up Next sync, and profiles need an Apple user token
- Subscription feature playback and live sports playback need Apple’s official client entitlement and Widevine or FairPlay licenses
- Public trailers and previews can play in this app
- Apple can change tokens, `utsk`, routes, or shelf ids at any time
