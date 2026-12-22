<p align="center"><img src="docs/branding/vayu_icon_h_full.svg" width="120" alt="Vayu logo"></p>

<h1 align="center">Vayu</h1>

<p align="center">A lightweight, offline-first music player for Android.<br>No accounts, no ads, no tracking.</p>

| Home | Now Playing | Synced lyrics |
|:---:|:---:|:---:|
| <img src="docs/screenshots/home.jpg" width="260" alt="Home"> | <img src="docs/screenshots/now-playing.jpg" width="260" alt="Now Playing"> | <img src="docs/screenshots/lyrics.jpg" width="260" alt="Synced lyrics"> |

| Visualizer | Focus | Bedside |
|:---:|:---:|:---:|
| <img src="docs/screenshots/visualizer.jpg" width="260" alt="Visualizer"> | <img src="docs/screenshots/focus.jpg" width="260" alt="Focus"> | <img src="docs/screenshots/bedside.jpg" width="260" alt="Bedside"> |

| Stats | Stats, flat style | Playlists |
|:---:|:---:|:---:|
| <img src="docs/screenshots/stats.jpg" width="260" alt="Stats"> | <img src="docs/screenshots/stats-flat.jpg" width="260" alt="Stats, flat style"> | <img src="docs/screenshots/playlists.jpg" width="260" alt="Playlists"> |
## What is Vayu?

Vayu plays the music already on your phone. It scans your library, plays it with Media3 ExoPlayer, and keeps everything on your device. The only network use is fetching lyrics for the song you are playing.

It handles common audio formats, including MP3, M4A, OGG, Opus, FLAC and WAV, and marks hi-res tracks (lossless, above 16-bit or above 48 kHz).

**Supported formats:** MP3, M4A, OGG, Opus, FLAC, WAV.

## Features

### What's new in 1.2.0

- New Home: a hero with a blurred cover backdrop and five random covers in a V (tap one to play it, the queue is kept), a play-random button, and a title pill that grows when music plays. The V flattens and fades as you scroll.
- Lyric cards: long-press lyric lines (up to 4) and share them as an image card.
- Stats: a live Current session card and a shareable Last session receipt.
- Song postcards: a per-song history (first and latest play, obsession week, longest streaks), shareable as an image. Open it from Stats or from the Now Playing ⋮ menu.
- Visualizer: kick, vocals, hi-hats and drum hits each drive a different part of the picture, with smooth trails on horizontal lines and thicker rounded circles.
- Floating filter and sort pills on Tracks, Albums, Artists and Playlists, and headers that hide as you scroll.
- Page content now runs under the tab bar and mini player, which are lightly blurred glass.
- Smoother animations across the app, and Artists open and close like Albums.
- Tracks no longer show song length, and Home shelves use a ☰ button instead of "See all".

### 1.0.1

- Widget fixes: taps work, artwork refreshes, text fits.
- Smoother back animations, with Artist back shrinking into its tile.
- Stats: month browser with "All time", and a per-playlist stats card.
- Lyrics: better positioning, a smoother Focus scroll, and a draggable seek bar.
- Playlist name shown at the top of Now Playing, and the playing playlist highlighted in the Playlists tab.
- Cleaner ⋮ menu, and a shuffle button on the Playlists tab.
- Bedside: a tap only wakes the screen, and shows battery level.
- Colour themes simplified to Wallpaper and Classic, with Glass and Flat surface styles and black AMOLED pills.

- Library browsing with search, queue, shuffle and repeat

- Playlists, with backup and restore (merge or replace)

- Synced lyrics from embedded tags, sidecar `.lrc`/`.txt` files, LRCLIB, NetEase and lyrics.ovh, plus manual entry

- Audio visualizer on Now Playing

- Home screen widgets, including Resume last

- Listening stats

- Colour themes: Wallpaper and Classic, with Glass and Flat surface styles and an AMOLED option

- Accessibility labels

- Short first-run intro, replayable from About

## Privacy

- No accounts, analytics or ads.

- Your library, playlists and stats never leave the device.

- Lyrics lookups send only the title, artist and duration of the song being played to the lyrics services.

## Permissions

| Permission | Why |

|---|---|

| All files access | Find music and sidecar `.lrc` files in your folders |

| Notifications | Playback controls |

| Internet | Fetching lyrics |

| Bluetooth | Only for auto-resume on Bluetooth connect, if you turn it on |

## Install

1. Download `Vayu-1.2.0.apk` from the [Releases](https://github.com/Aadi-Perumayan/Vayu/releases) page.

2. Open it on your phone and allow installs from your browser if asked.

Requires Android 13 or newer. Updates install over the existing app because every release is signed with the same key.

## Build from source

git clone https://github.com/Aadi-Perumayan/Vayu.git

cd Vayu

./gradlew assembleDebug



The debug build installs beside the release build as `io.github.aadiperumayan.vayu.debug`. For a signed release build, create a `keystore.properties` file in the project root (it is gitignored) and run `./gradlew assembleRelease`.

## Tech stack

Kotlin, Jetpack Compose, Material 3, Media3 ExoPlayer in a MediaSessionService, Room, DataStore, WorkManager, Glance widgets, Coil, Navigation Compose.

## Known limitations

- No crossfade between tracks.

- Tested mainly on a Samsung Galaxy A35.

- Auto-resume works only while the app process is alive.

## Reporting bugs

Open an [issue](https://github.com/Aadi-Perumayan/Vayu/issues). In Settings > About, use **Copy diagnostic info** and paste it in. It contains no titles or paths.

## Contributing

Bug reports and focused pull requests are welcome. Please open an issue first for larger changes.

## Licence

Vayu is free software under the [GNU GPLv3](LICENSE).




