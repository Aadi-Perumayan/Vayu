<p align="center">
  <img src="docs/branding/vayu_icon_h_full.svg" width="120" alt="Vayu logo">
</p>

<h1 align="center">Vayu</h1>

<p align="center">
  A calm, offline-first music player for Android, built around your own files.<br>
  FLAC is a first-class format. No accounts, no tracking, no cloud.
</p>

<p align="center">
  <a href="../../releases/latest">Download</a> ·
  <a href="#features">Features</a> ·
  <a href="#privacy">Privacy</a> ·
  <a href="#build-from-source">Build</a>
</p>

---

## Screenshots

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/home.jpg" width="220" alt="Home"><br><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/screenshots/now-playing.jpg" width="220" alt="Now Playing"><br><sub><b>Now Playing</b></sub></td>
    <td align="center"><img src="docs/screenshots/lyrics.jpg" width="220" alt="Lyrics"><br><sub><b>Synced lyrics</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/visualizer.jpg" width="220" alt="Visualizer"><br><sub><b>Visualizer</b></sub></td>
    <td align="center"><img src="docs/screenshots/focus.jpg" width="220" alt="Focus mode"><br><sub><b>Focus mode</b></sub></td>
    <td align="center"><img src="docs/screenshots/bedside.jpg" width="220" alt="Bedside mode"><br><sub><b>Bedside mode</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/stats.jpg" width="220" alt="Stats"><br><sub><b>Stats</b></sub></td>
    <td align="center"><img src="docs/screenshots/stats-flat.jpg" width="220" alt="Stats in Flat style"><br><sub><b>Stats, Flat style</b></sub></td>
    <td align="center"><img src="docs/screenshots/playlists.jpg" width="220" alt="Playlists"><br><sub><b>Playlists</b></sub></td>
  </tr>
</table>

## What is Vayu?

Vayu (Sanskrit for "wind" or "air") plays the music already on your phone. It is dark, cover-driven and quiet: backgrounds and tints are drawn from the album art that is playing. It is made for people who keep a local library and want a good player for it, not a streaming service.

Formats: **FLAC, MP3, M4A, OGG, OPUS, WAV**. Android 13 or newer.

## Features

**Library**
- Tracks, Albums, Artists (optional), Playlists and Stats tabs. Albums, Artists, Stats and Playlists can be shown or hidden.
- Smart lists: Recently played, Most played, Never played.
- Track details with file, audio, tag and library info, plus format badges and a hi-res marker.
- Playlist info (songs, length, size), pinning, multi-select, and a warning when you add duplicates.
- Backup and restore of playlists, history and settings as a JSON file, with Merge or Replace.

**Playback**
- Gapless playback, ReplayGain (track gain, with clipping protection), skip silence, speed and pitch.
- Sleep timer, including "Stop after this track".
- Remembers your place in long tracks (10 minutes or more).
- Optional auto-resume when headphones or Bluetooth reconnect.
- Shuffle shows the real upcoming order in the queue, with a Reshuffle button.

**Lyrics**
- Synced lyrics from embedded tags, `.lrc` or `.txt` files next to the song, or fetched online.
- Per-song timing nudge in 0.1 second steps.

**Screens and modes**
- Now Playing with a straight or wavy seek bar, and an Options pill for Focus, Bedside, Sleep timer, Repeat, Shuffle and Visualizer.
- Full-screen Lyrics, Focus (clock, battery, stopwatch), and Bedside (a dimming night-stand clock with large controls).
- Visualizer: five rings that pulse with the bass and two flowing waves, drawn in the cover's colours. It reads audio inside the player, so it needs no microphone permission.
- Stats with a listening heatmap and a monthly recap.

**Look**
- Colour themes: Wallpaper (Material You, the default), Classic (cream and brown) and six accents.
- Glass or Flat surfaces, an AMOLED black option, and a choice of cover shapes.
- Home screen widgets: a resizable player and a 2x2 cover widget.
- A Reduce motion setting is respected everywhere.

## Privacy

- Vayu is offline-first. It has no accounts, no analytics and no tracking.
- Your music, playlists and listening history stay on your phone.
- The **only** network use is fetching lyrics when a song plays. For that, Vayu sends the **title, artist and duration** of the current song to the lyrics services below, and nothing else. Lyrics are then saved on your phone.
- Backups are files you create and keep yourself.

## Permissions

| Permission | Why |
|---|---|
| All files access | To find music in any folder on your phone |
| Notifications | For the playback notification and controls |
| Bluetooth (nearby devices) | Only if you turn on auto-resume on Bluetooth reconnect |
| Internet | Only for lyrics lookups |

## Install

1. Download the latest `.apk` from the [Releases page](../../releases/latest).
2. Open it on your phone. Android will ask you to allow installing apps from your browser or file manager. Allow it for that app.
3. Open Vayu, grant the permissions it asks for, and let it scan your music.

To update, install the newer APK over the old one. Updates only work between versions signed with the same key, so always get Vayu from this page.

## Build from source

You need Android Studio (recent stable) and JDK 17 or newer, which Android Studio includes.

```bash
git clone https://github.com/Aadi-Perumayan/Vayu.git
cd Vayu
./gradlew assembleDebug
```

On Windows use `.\gradlew assembleDebug`. The debug APK is in `app/build/outputs/apk/debug/`, with the ID `io.github.aadiperumayan.vayu.debug`, so it installs beside a release build.

A release build reads `keystore.properties` from the project root, which is not in the repo. Without it, `assembleRelease` produces an unsigned APK.

## Tech stack

Kotlin, Jetpack Compose with Material 3, Media3 (ExoPlayer and MediaSession), Room, DataStore, WorkManager, Jetpack Glance (widgets), Coil, and Navigation Compose. See `docs/DESIGN.md` and `docs/UI_SPEC.md` for the design notes.

## Known limitations

- Android only. There is no iOS, desktop or web version.
- Vayu reads tags but does not edit them.
- There is no crossfade. Gapless playback is supported.
- There is no streaming, no cloud sync and no social features, by design.
- Online lyrics come from unofficial third-party services that can change or stop working. Not every song will have lyrics.
- It has been tested mainly on a Samsung Galaxy A35. Other devices may show layout or battery-optimisation quirks. Please report them.
- Auto-resume only works while the app process is alive.

## Reporting bugs

Open an [issue](../../issues/new/choose). Please include your phone model, Android version, and the output of **Settings → About → Copy diagnostic info**. It contains no song titles, artists or file paths.

## Contributing

Bug reports and small, focused pull requests are welcome. For larger changes, open an issue first so we can agree on the direction. Please read `docs/DESIGN.md` before changing the UI or the playback engine.

## Credits and licence

- Lyrics: [LRCLIB](https://lrclib.net) (open, no key), plus NetEase Cloud Music and lyrics.ovh. Vayu is not affiliated with any of them, and their availability is not guaranteed. Lyrics belong to their respective rights holders.
- Built with the open-source libraries listed in **Settings → About → Open-source licences**.

Vayu is free software, released under the [GNU General Public License v3.0](LICENSE).