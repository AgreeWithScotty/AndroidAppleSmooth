# Android Apple Smooth 0.1.0 — TV spec

Target: onn 4K Google TV box, 10-foot viewing, D-pad remote.

## Design direction: Projection Room

The interface is a dark screening room, not a hero-carousel store.

- A left **ticket rail** holds destinations as large words. The current room stays lit.
- The main floor is a **program board**: one featured title as a letterboxed 16:9 plate, then poster colonnades of 2:3 art.
- Focused titles update a **standee** panel: logo or title, type, year or season count, rating.
- Detail pages are a lobby split: tall poster on the left, program notes and actions on the right.
- Genre browse is a poster wall, five across, with lazy pagination to the last title.
- Overscan margin is 48 dp. Type is large. Focus is a 3 dp warm-white frame plus a slight lift. Nothing relies on color alone.

Home never opens on a full-screen spinner or a wait label. Empty tiles keep the final shape and fill in as shelves arrive.

## Navigation graph

```
SignIn ──(stored session)──► Home
Home
 ├─ TV Shows ──► Series ──► Player
 ├─ Movies ──► Movie ──► Player
 ├─ Collections ──► Collection / Genre wall ──► Series or Movie
 ├─ Sports ──► Event detail ──► Player (trailer or entitlement notice)
 ├─ Up Next ──► Series or Movie
 ├─ In Progress ──► Player resume
 ├─ Search ──► Series or Movie
 └─ Settings / Sign-in
```

Start destination is chosen from EncryptedSharedPreferences before the first frame. A stored session opens Home. Sign-in never flashes in that case.

Back from a detail returns to the previous board and restores the last focused tile. Back from a top-level room returns to Home. Back from Home leaves the app. Focus is never trapped: every control has a D-pad exit.

## Screens and data

| Screen | Data |
| --- | --- |
| Home | Apple TV canvas pages, cached then refreshed; featured plate; poster colonnades; category rooms |
| TV Shows | TV Shows room shelves, first page immediately, later pages on approach |
| Movies | Movies room shelves |
| Collections | Browse-by-category rooms plus named collections |
| Sports | MLS and Formula 1 canvases |
| Up Next | Local watchlist |
| In Progress | Local resume points |
| Genre wall | Every title in the room, paged to the end |
| Series | Show metadata, season picker, full episode list |
| Movie | Movie metadata, trailer action |
| Search | On-screen keyboard, `searchTerm` results |
| Player | Media3 ExoPlayer, audio, subtitles, seek |
| Settings | Session, storefront note, sign out |

## onn 4K remote map

| Key | Behavior |
| --- | --- |
| D-pad | Move focus. Left from the first tile enters the ticket rail. Right from the rail returns to the board. |
| OK / DPAD_CENTER | Open the focused title, confirm a season, or activate a button |
| Back | Close player chrome, then leave the screen, restoring focus |
| Home | System Home |
| Play/Pause | Toggle playback on the player; from a detail, start the trailer when one exists |
| Rewind / Fast-forward | Seek 10 seconds on the player |
| Long-press D-pad | Repeat focus movement; long lists keep scrolling while the key is held |
| Media keys | Handled on the player |

Focus is always visible. After a background refresh, the focused tile stays put.

## Performance

- Warm start: cached Home tiles on screen in under 2 seconds
- Cold first install: first real tiles in under 5 seconds on the emulator when the network is reachable
- Shelves load in parallel and render as each response arrives
- Only the first page is requested until focus nears the end
