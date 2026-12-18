
<p align="center">

  <img src="docs/branding/vayu_icon_h_full.svg" width="120" alt="Vayu logo">

</p>

<h1 align="center">Vayu</h1>

<p align="center">A lightweight, offline-first music player for Android.<br>No accounts, no ads, no tracking.</p>

<table>

  <tr>

    <td><img src="docs/screenshots/home.jpg" alt="Home"></td>

    <td><img src="docs/screenshots/now-playing.jpg" alt="Now Playing"></td>

    <td><img src="docs/screenshots/lyrics.jpg" alt="Synced lyrics"></td>

  </tr>

  <tr>

    <td align="center">Home</td>

    <td align="center">Now Playing</td>

    <td align="center">Synced lyrics</td>

  </tr>

  <tr>

    <td><img src="docs/screenshots/visualizer.jpg" alt="Visualizer"></td>

    <td><img src="docs/screenshots/focus.jpg" alt="Focus"></td>

    <td><img src="docs/screenshots/bedside.jpg" alt="Bedside"></td>

  </tr>

  <tr>

    <td align="center">Visualizer</td>

    <td align="center">Focus</td>

    <td align="center">Bedside</td>

  </tr>

  <tr>

    <td><img src="docs/screenshots/stats.jpg" alt="Stats"></td>

    <td><img src="docs/screenshots/stats-flat.jpg" alt="Stats, flat style"></td>

    <td><img src="docs/screenshots/playlists.jpg" alt="Playlists"></td>

  </tr>

  <tr>

    <td align="center">Stats</td>

    <td align="center">Stats, flat style</td>

    <td align="center">Playlists</td>

  </tr>

</table>

## What is Vayu?

Vayu plays the music already on your phone. It scans your library, plays it with Media3 ExoPlayer, and keeps everything on your device. The only network use is fetching lyrics for the song you are playing.

It handles the common formats, including lossless files such as FLAC and WAV, and marks hi-res tracks (lossless, above 16-bit or above 48 kHz).

**Supported formats:** FLAC, MP3, M4A, OGG, OPUS, WAV.

## Features

- Library browsing with search, queue, shuffle and repeat

- Playlists, with backup and restore (merge or replace)

- Synced lyrics from embedded tags, sidecar `.lrc`/`.txt` files, LRCLIB, NetEase and lyrics.ovh, plus manual entry

- Audio visualizer on Now Playing

- Home screen widgets, including Resume last

- Listening stats

- Colour themes: wallpaper colours or preset themes, with an AMOLED option

- Reduce motion support and accessibility labels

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

1. Download `Vayu-1.0.0.apk` from the [Releases](https://github.com/Aadi-Perumayan/Vayu/releases) page.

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

