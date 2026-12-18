Vayu: Product, Technical, and UI/UX Specification
1. Product definition

Vayu is a lightweight, Android-only music player for a large collection of audio files already stored on the device, with FLAC as a first-class format. It is not a streaming platform, social app, media server, or media manager.

Distribution: a personal, sideloaded app. The source may be published on GitHub. It is not a Play Store release, which is why broad storage access is acceptable.

Primary priority: minimal overhead. Keep startup time, memory, battery, background activity, storage use, and UI complexity low. Do not rescan the whole library repeatedly. Use incremental updates and cached metadata. Local playback must stay reliable with the UI closed or the device offline.

Design direction: soft, intimate, tactile, atmospheric, quietly expressive. A personal music sanctuary, not a media-management tool.

    Personal: feels like a curated personal space.
    Calm: no visual noise, aggressive colors, or information overload.
    Tactile: controls feel satisfying to touch.
    Immersive: album artwork is the visual centerpiece.
    Functional: beauty never slows down access to playback, queue, or library.

Feature selection rule

A feature is added only if it (1) improves local playback, library navigation, audio quality, or usability, (2) keeps the app lightweight, and (3) does not reduce offline reliability, responsiveness, or privacy. Prefer a few polished features over a long list.
Out of scope

Streaming, accounts, social features, cloud libraries or sync, remote recommendations, analytics, tracking, ads, always-on background analysis, iOS, desktop, web, and metadata editing.
Network rule (single source of truth)

All core functionality (playback, library, playlists, queue, settings) works fully offline. Network access exists only for lyrics retrieval (section 8). Lyrics code is isolated from the playback and library layers. No core feature may depend on the network, and no network failure may affect playback.
2. Technical foundation

   Test device: Samsung Galaxy A35 (Android 14/15, One UI). Test on the physical device, not only an emulator. Use only standard AndroidX and platform APIs so the app runs on any Android 13+ device.
   App ID & release signing: `applicationId` `io.github.aadiperumayan.vayu` (`.debug` suffix for debug), version `1.0.0` (`versionCode = 1`); release builds read `keystore.properties` (not committed) and build unsigned when absent.
   Language/UI: Kotlin, Jetpack Compose, stable Material 3 APIs (including `material3-window-size-class` in Stage 6). Use experimental "Expressive" components only if stable, otherwise build custom equivalents.
   SDK: minSdk 33, compile and target the latest stable SDK.
   Architecture: single module, MVVM, unidirectional data flow, StateFlow with lifecycle-aware collection, repository layer, Hilt (or Koin if lighter).
   Playback: Media3 ExoPlayer in a MediaSessionService (foreground service type mediaPlayback) with a media notification, lock-screen controls, audio focus, headset and Bluetooth controls, and gapless playback where supported.
   Supported formats (Stage 0): FLAC, MP3, M4A/AAC, OGG (Vorbis), OPUS, WAV. Note: an M4A file containing ALAC plays only if the device has an ALAC decoder; otherwise it is treated as unsupported. Any other format is skipped with a clear message, never silently.
   Library index: MediaStore is the source of truth, cached in Room. On launch, show the cache immediately and run an incremental sync (changed or added files only). Never block the UI on a scan. Verify MediaStore returns correct tags for FLAC (title, artist, album, album artist, genre, track number). If fields are missing or wrong, fall back to reading the file's tags lazily.
   Technical audio metadata (codec, bit depth, sample rate, channels): read lazily, only for the playing track or when an info sheet opens. Never for the whole library at scan time.
   Settings: DataStore.
   Images: Coil with downsampling and memory and disk caching. Embedded artwork extraction (including the FLAC PICTURE block) is lazy and cached.
   Dynamic colors: custom pure-Kotlin cover palette engine (`CoverPalette` / `CoverPaletteExtractorEngine`, Stage 7a; replaces Stage 5 `androidx.palette`).
   Lyrics networking: OkHttp plus a lightweight JSON parser. No WorkManager needed.
   Permissions
   Core: READ_MEDIA_AUDIO, POST_NOTIFICATIONS, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, INTERNET.
   Optional (Stage 2): All files access (MANAGE_EXTERNAL_STORAGE), used only to read sidecar .lrc and cover-image files. Requested from a Settings toggle with a plain explanation, never at first launch. The app must work fully without it.
   Samsung battery behavior: One UI can kill background apps. Test screen-off playback for at least an hour. Include a short in-app tip to set Vayu's battery usage to Unrestricted if playback is interrupted.
   Quality bar: fast startup, smooth scrolling with 10,000+ tracks, no leaks, near-zero background work when idle. Baseline Profiles in Stage 5.

Audio quality rules

    Play local FLAC, including hi-res (for example 24-bit/96kHz), wherever the device decoder and output path allow.
    Never deliberately transcode, compress, or downsample files.
    Show codec, bit depth, sample rate, and channels only when reliably known. Never invent or imply a quality level.
    Do not claim "lossless" or "bit-perfect" unless verified. Distinguish source-file quality from device output capability. Android's mixer, the output route, and Samsung system sound effects can change what is actually heard; Vayu cannot control or detect all of these, and the Audio Info sheet says so.
    Mixed formats and sample rates must work. Corrupt or unsupported files are skipped with a quiet error and never crash or stall the library.

Repository hygiene

    API keys (Musixmatch) go in local.properties (git-ignored) and are exposed via BuildConfig. Provide a local.properties.example with placeholders. Never commit keys.

3. Design system
   3.1 Colors

Default colour theme (`color_theme`, default `WALLPAPER`): Material You wallpaper colours (`dynamicLightColorScheme` / `dynamicDarkColorScheme`, falling back to `CLASSIC` if dynamic colour is unavailable). Additional choices: `CLASSIC` (the warm cream/brown palette below) and six single-seed accent schemes (`ACCENT_BLUE`, `ACCENT_GREEN`, `ACCENT_PURPLE`, `ACCENT_RED`, `ACCENT_ORANGE`, `ACCENT_TEAL`) with low-chroma accent-tinted neutral surfaces and >= 4.5:1 contrast for body text and button labels. An optional switch `tint_covers_with_theme` (default OFF, enabled only with `WALLPAPER`) uses the wallpaper scheme's `primaryContainer`, `secondaryContainer`, and `tertiaryContainer` to drive Home/tab and Now Playing/Lyrics glows instead of the cover sampler (skipping neutral haze).

Classic palette:
Element	Light	Dark
Background	#F5F1EA	#171513
Primary surface	#FFFDF8	#24211E
Secondary surface	#EAE3D9	#302B27
Primary text	#302A25	#F4EEE7
Secondary text	#83796F	#A69B90
Accent	#A77C61	#C69A7D
Accent container	#E8D3C2	#49382D
Divider	#E8E0D7	#39332E

Theme modes (Appearance): Light, Dark, System.
Theme palette (`Settings -> Theme`, DataStore `KEY_THEME_ENGINE_DYNAMIC_ARTWORK`, default `true`):
- **Default**: consistent warm neutral tokens (`LightVayuColors` / `DarkVayuColors`) above. Also used when nothing is loaded or the current track has no artwork.
- **Dynamic artwork**: `CoverPalette.toVayuColors()` maps 4-corner mesh colors, contrast-adjusted `accent` / `accentText` / `onAccent`, `glassSurface`, `selectedFill`, `veil`, `glow`, `border`, and `foreground` into a single `State`-backed `VayuColors` instance exposed via `LocalVayuColors` (`VayuThemeTokens.colors`). Draw-phase primitives (`VayuColorText`, `VayuTintedIcon`, `drawBehind`) read color tokens without recomposing scrolling lists.
- **Appearance decision**: manual `Light` / `Dark` / `System` setting (`resolveCoverAppearance(themeMode)`) decides whether the extracted palette uses dark-adaptive (`0.16–0.34` lightness, `#FFFFFF` foreground) or light-adaptive (`0.82–0.92` lightness, `#111111` foreground) mode—never the cover's average luminance.
- **Mesh background layer (`VayuMeshBackground`)**: single root `graphicsLayer` + `drawWithCache` behind `NavHost` and screen overlays (screens are transparent; `BedsideScreen` stays `#000000` and hides the mesh). Renders `lerp(TR, BL, 0.5f)` base fill, four elliptical corner gradients (TL `8%/8%` fading by `68%`, TR `92%/10%` by `70%`, BL `3%/92%` by `72%`, BR `96%/95%` by `72%`), `35%` scrim (`#0A0A0C` dark / `#FFFFFF` light), and `3%` `128×128` tiled film-grain `BitmapShader`; cross-fades cleanly with solid Default background.
3.2 Typography

Modern, readable sans-serif. Medium or semibold for important titles. Avoid excessive uppercase.
Element	Size
Screen title	28-32sp
Now Playing title	24-28sp
Section heading	18-22sp
Track title	15-17sp
Artist/metadata	12-14sp
Supporting labels	11-12sp
3.3 Spacing (8dp system)

4dp icon gap, 8dp compact, 12dp standard, 16dp component, 24dp section, 32dp large section, 20dp screen horizontal padding.
3.4 Shapes

Small buttons 16dp, cards 24dp, artwork 28-32dp, bottom sheets 28-32dp, navigation dock 28dp, main play button circular, pills fully rounded.
3.5 Motion

Spring-based, subtle, physical. No layout jumps. Respect reduced-motion settings. Animations must never block input or interrupt playback.
Color palette and solid/mesh transitions use interruptible OKLab/OKLCH shortest-hue interpolation (`OklabColor.kt`, `VayuTheme.kt`, `VayuMotion.kt`): `420 ms` `EaseOut` (`PALETTE_TRANSITION_DURATION_MS`) on track/palette changes, `240 ms` `EaseOut` (`MODE_TRANSITION_DURATION_MS`) on appearance or Default/Dynamic toggles, and instant `snapTo` when `reducedMotion` is active.
3.6 General UI rules

    Centralize color, type, spacing, shape, and animation tokens in one reusable Compose design system.
    Avoid excessive cards, borders, gradients, and decoration. Avoid generic settings-page looks.
    Touch targets are at least 48dp, with accessibility semantics throughout.
    Every visible control must work. No decorative placeholder buttons.
    No glass or blur per row: scrolling list rows (`TrackRow`, `FolderRow`, `AlbumPillRow`) render flat translucent fills and 1px borders strictly in the draw phase (`drawBehind` / `drawWithCache`) using `VayuColors` state tokens—never `GlassSurface`, backdrop blur, or per-row shadows/glows—and never read playback position ticks or animated color states during composition.

4. Navigation

Five tabs, in this order: Home, Tracks, Albums, Stats, Playlists. The app opens on Home.
Navigation dock

    Floating rounded container (about 28dp corners) with subtle elevation, slightly different from the background.
    Selected tab gets a soft pill background. Icon and label are both visible.
    Animated selection. Respects system gesture and navigation insets.

Mini-player

Sits directly above the dock and is hidden when nothing is loaded.

    44-52dp thumbnail, title, artist, play/pause, next, thin progress line.
    Tap or swipe up expands Now Playing. Swipe horizontally changes track. Playback continues during navigation.

Other entry points

    Settings: icon in the Home header.
    Queue: from Now Playing and the mini-player.
    Search: icon in screen headers.

5. Stages

Each stage must build and run on the physical device before the next begins. Stage 0 is the minimum viable player. Later stages layer on top without breaking it.
Stage 0: Core player (basic app, FLAC included)

Goal: a fast, reliable local player with the basic screens that plays FLAC properly.

Foundation

    First launch: short welcome and audio permission explanation. Permission-denied screen with a clear retry. Empty-library state with a scan action.
    MediaStore index, Room cache, and incremental sync (section 2).
    Design system, light/dark/system theme, and the five-tab dock.

Format support (required in Stage 0)

    Play FLAC, MP3, M4A/AAC, OGG, OPUS, and WAV through Media3 with correct duration, accurate seeking, and no audible glitches at track starts or ends.
    Read FLAC tags (Vorbis comments) for title, artist, album, album artist, track number, and genre. Read embedded cover art (PICTURE block).
    Mixed sample rates and bit depths (for example 16/44.1 and 24/96) play correctly, one after another in the same queue.
    Corrupt or unsupported files are skipped with a quiet message, and playback continues.
    Test set required: FLAC at several sample rates and bit depths, MP3, M4A, OGG, OPUS, and WAV files, a corrupt file, a file with no tags, a file with no artwork, and a file with unusual characters in its name.

Playback

    Media3 service, background playback, notification and lock-screen controls, audio focus.
    Queue: play now, play next, add to queue, remove, tap to play, reorder by drag, clear. The queue and playback position persist across app restarts.
    Shuffle (off/on) and repeat (off/all/one).

Library
    **Non-music audio is never indexed.** Exclude ringtones, notifications,
    alarms, podcasts, and recordings (by MediaStore flags), plus a built-in
    list of non-music folders (messaging-app voice notes such as WhatsApp,
    Telegram, and Signal; voice recorders; call recordings). Do not rely on
    IS_MUSIC alone, since legitimate music can have it unset.

Mini-player and Now Playing (basic)

    Layout, top to bottom: top bar (collapse, "NOW PLAYING", more menu), large rounded square artwork (80-88% of width, max about 380dp, 28-32dp corners, soft shadow), title (large, semibold), artist, album (secondary), a standard seek bar with elapsed and remaining time (for example 01:24 and -03:46), and controls.
    Controls: shuffle, previous, a prominent play/pause (68-76dp), next, repeat. Shuffle and repeat show clear state.
    More menu: Add to playlist, Add to queue, Go to album, Go to artist, Share file, Track information.
    Track information (basic): file name and path, size, format/codec label, duration, and tags. Detailed technical audio info arrives in Stage 1.
    Attractive generated placeholder artwork when none exists.

Home tab

    Greeting header with a Settings icon.
    A prominent Shuffle all action.
    Recently Played (a small horizontal or compact list). A concise Recently Added is optional, only if it costs no meaningful performance.
    No recommendation feed. Fast, uncluttered, skippable.

Tracks tab

    Header "Tracks" with a track count, search icon, and a more icon.
    Rows: 48-56dp artwork, title, "artist · album", three-dot menu. Light, uncluttered, 12-16dp vertical spacing.
    Local search across title, artist, album, album artist, folder, and genre, with an expanding field, clear button, and "no results" state.
    Row menu: Play, Play next, Add to queue, Add to playlist, Go to album, Go to artist, View file information.

Albums tab

    Grid: 2 columns on phones, square artwork, title, artist.
    Album detail: large artwork, title, artist, year (if available), duration, track count, Play All, Shuffle, track list.

Folders tab

    Browsable directory hierarchy built from MediaStore paths. Each folder shows its name, audio file count, and a chevron.
    Folder detail: subfolders and tracks, with Play all and Shuffle.

Playlists tab

    List or cards with cover (generated from track artwork), name, track count, duration. Prominent "Create playlist".
    Create (name, optional description), add tracks, rename, delete.
    Playlist detail: cover, name, count, Play All, Shuffle, Add Tracks, drag-to-reorder, remove tracks. Changes persist locally.

States required in Stage 0: first launch, permission denied or revoked, empty library, scanning in progress, no artwork, no search results, empty queue, empty playlist, corrupt file, missing file, unsupported format.
First-run intro: 4-page walkthrough shown before permissions when `intro_seen` is false (`intro_seen` excluded from backup/restore), and replayable from Settings -> About.
Stage 1: Audio fidelity and information

    Audio Info badge on Now Playing: codec/container plus bit depth and sample rate when known. Tapping opens an Audio Information sheet (codec, bit depth, sample rate, channels, bitrate if known, file size) with a clear note on source quality versus device output (section 2).
    Gapless playback where the format supports it.
    Optional ReplayGain support if tags are present, with an on/off setting.
    Robust edge-case handling for odd tags and unusual sample rates.
    - Gapless is on by default in Stage 1 (no setting yet). The on/off toggle
    arrives with the Stage 4 playback settings sheet. ReplayGain gets one
    simple on/off switch in Settings → Audio, since Settings already exists.

Stage 2: Lyrics and sidecar files

See section 8 for the full design.

    Lyrics view on Now Playing, plain and time-synced display.
    Fetch on play through the source chain, with local cache and negative cache, plus manual retry, choose another result, import .lrc, paste.
    Optional All files access toggle in Settings, enabling sidecar .lrc/.txt lyrics and folder cover images (folder.jpg, cover.jpg) as an artwork fallback. Everything works without it.

Stage 3: Library power features

    Sort (title, artist, album, recently added, recently played, most played, duration, file size) and filter (format, genre, folder, favorites, lossless) via a bottom sheet.
    Favorites.
    Multi-select via long press: add to queue, add to playlist, remove from queue.
    Folder management: included and excluded folders, exclude subfolders, restore defaults, rescan selected. Excluded folders never appear in the library.
    Folder detail extras: sort, search within folder, add folder to queue.
    Recently Added on Home (if not done in Stage 0).
    Playback history (recent songs and albums, clear history).
    Delete from device: own confirmation dialog, then direct deletion via All files access if granted, otherwise the system delete request (MediaStore). Afterward, remove the track from queue, playlists, and cache.
    The built-in default exclusions from Stage 0 are shown in Settings →Library as a list the user can review and remove from (for example, if they keep real music in a folder named "Recordings").

Stage 4: Audio tools

    Sleep timer (sheet): 15, 30, 45, 60 minutes, or custom. Shows remaining time, with cancel and extend. Optional gradual volume fade in the last N seconds (configurable).
    Equalizer: Android's system Equalizer attached to the player's audio session, showing however many bands the device reports. Enable switch, band sliders with frequency and dB labels, presets (Flat, Bass Boost, Treble Boost, Vocal, Classical, Jazz, Rock, Custom), reset. Bass boost and virtualizer only if the device supports them. Note in the UI that Samsung's system sound effects are separate and not controlled by Vayu.
    Playback settings sheet: gapless, resume playback, ReplayGain.
    Settings screen, grouped with clear headers and descriptions: Appearance, Theme, Playback, Audio, Library, Queue, Lyrics (provider toggles, sidecar access), Timer, Storage and cache, Privacy, About.

Stage 5: Visual polish and performance

    Dynamic artwork theming: extract colors from embedded artwork with Palette (dominant, muted, vibrant, dark muted). Influence only the Now Playing ambient background, progress color, active controls, mini-player tint, and small accents. App identity and text contrast stay intact. Optional blurred, low-opacity artwork background that never competes with the cover. Restore the default theme when there is no artwork.
    Custom waveform or squiggly seek bar: accent-colored played portion, muted remainder, tactile handle, tap and drag to seek, selective haptics.
    Shared-element artwork transition between mini-player and Now Playing with spring motion. Artwork crossfade on track change. Heart animation on favorite. Spring play/pause with icon morph.
    Artwork collage covers (2x2 grid or single dominant cover) for playlists and albums without artwork.
    Baseline Profiles, Macrobenchmark, LeakCanary checks, accessibility review.

Stage 6: Focus, Bedside, adaptive layouts, and queue extras

    Focus mode: distraction-free Now Playing (large artwork, title, artist, seek bar, previous/play-pause/next) following the Palette-based ambient background, with a clear Exit control, Back support, and an optional "Keep screen on in Focus" setting (off by default; releases on exit, pause after a 10s grace period, or background).
    Bedside preset: true-black OLED screen with a large minute-boundary clock, small title and artist, play/pause, in-app window brightness reduction (Low / Very low, restored on exit, no WRITE_SETTINGS), automatic screen-on while visible, minute-interval burn-in pixel shifting, tap-to-reveal controls with auto-hide, and optional auto-start of the Stage 4 service sleep timer. Settings live in Settings -> Bedside and Focus.
    Adaptive layouts (via WindowSizeClass): navigation rail on Medium/Expanded widths, side-by-side landscape layouts for Now Playing (including lyrics), Focus, and Bedside, adaptive column counts for Albums and Playlists grids, centered max content width for single-column lists on wide screens, and a master-detail two-pane layout for Albums and Playlists on Expanded non-compact-height screens.
    Queue extras: "Save queue as playlist" (new playlist defaulted to "Queue, <date>" or add to an existing playlist with duplicate warnings) and a collapsible "Previously played" section derived from the player's timeline above "Currently playing" and "Up next".

Stage 7a: Cover palette engine and mesh atmosphere

    Cover palette engine (`core/palette`): pure-Kotlin `CoverPalette.extract(bitmap | CoverPixels, CoverAppearance, CoverPaletteOptions)` downscales to max 64px, samples a 4×4 box-averaged HSL grid into TL/TR/BL/BR quadrants, filters neutral/mud cells (`STRICT_SATURATION_THRESHOLD = 0.15f`, lightness `0.08–0.92`), computes saturation-weighted quadrant colors (`1.25x` saturation boost clamped `0.30–0.85`, lightness mapped to `0.16–0.34` dark or `0.82–0.92` light), picks the highest-saturation valid cell as `accent`, and steps `accentText` lightness to >= 4.5:1 contrast against the scrimmed worst-case tile. Artwork with zero usable cells uses `CoverPalette.FALLBACK` (`#1C1C22` / `#0E0E12`, `#E4E4E7` accent).
    Optional refinements (both ON by default via `CoverPaletteOptions` constants in `CoverPaletteModels.kt`): `enableSoftFloorRetry` retries once at `SOFT_FLOOR_SATURATION_THRESHOLD = 0.05f` before falling back; `enableYellowAmberRotation` shifts dark-mode hues in `45–65°` (`YELLOW_HUE_MIN_DEGREES`..`YELLOW_HUE_MAX_DEGREES`) by `YELLOW_AMBER_ROTATION_DEGREES = -9f` to avoid olive tones.
    Cover cache (`CoverPaletteCache` & `ThemePaletteCache`): 64-entry thread-safe LRU cache keyed by `CoverPaletteCacheKey(coverIdentity, appearance, options)`, paired with a 128-entry negative no-artwork cache and off-main-thread `CoverPaletteExtractor` running on `Dispatchers.Default`.
    Theme tokens, OKLab transitions, and mesh backdrop: `VayuColors` + `VayuTheme` + `VayuMeshBackground` animate derived tokens and solid/mesh cross-fades in the draw phase without recomposing lists or redrawing during scroll or playback ticks.

Stage 7c-1: Shared list components

    Track row (`ui/components/TrackRow.kt`): min height 60dp (grows to wrap titles up to 2 lines at >=150% font scale), 14dp radius, 44dp thumbnail (12dp radius, 128px Coil request), 16sp bold title (`accentText` when active), 14sp muted artist, optional verified-FLAC pill badge (`12sp bold`, `0.05em` tracking, `selectedFill` + `accentText`), tabular-numbers muted duration, 48dp trailing action (`VayuIcons.More`, `Play`/`Pause` when wired on current track, `VayuIcons.Check` in selection mode), `pressScale`, and flat draw-phase `glassSurface` + `selectedFill` active/selected tinting. Applied across Home, Tracks, Album/Artist/Folder details, Favorites, and History.
    Folder row (`ui/components/FolderRow.kt`): full-width pill (`RoundedCornerShape(32.dp)`, min 64dp), flat translucent `glassSurface` fill + 1px `border` in `drawWithCache`, 16sp bold folder name, 14sp muted track count, trailing chevron, and `pressScale`. Applied in `FoldersScreen` and `FolderDetailScreen`.
    Preview-ready library components (`ui/components/LibraryListComponents.kt`, for Stage 7c-2/7c-3): `AlbumPillRow` (64dp min pill, 52dp circular cover, flat `glassSurface` / `selectedFill`), `VayuSearchPill`, tool-row pills (`LibraryPlayPausePill`, `LibraryCircleIconButton`, `LibraryToolRow`), and `ActiveFiltersBannerPill`. No `GlassSurface` or blur per row.

Stage 15e-1: Playback behaviour

    Stop after this track: sleep timer mode at the top of the sleep timer sheet (`"Stop after this track"`), backed by `pauseAtEndOfMediaItems`, cancelled on manual track change or timer cancel, while still recording play history for the finished track.
    Remembered positions (`saved_positions` Room table, version 10): saves positions for tracks >= 10 minutes (at least 15s in, cleared within last 15s or on finish, capped at 200 entries) and prompts `"Resume where you left off?"` before playback on explicit user picks.
    Auto-resume on headphones/Bluetooth (`auto_resume_enabled`, default `false`, in Settings → Playback pill placed after Appearance): event-driven `AudioDeviceCallback` resumes within 5 minutes when the same device kind reconnects without user playback changes; requires `BLUETOOTH_CONNECT`.
    Lyrics timing nudge (`lyrics_offsets` Room table, version 10): ±5.0 s in 0.1 s steps from the Lyrics top-bar `"Timing"` action (synced lyrics only); `+` shows lyrics later and `−` shows them earlier (`effectivePosition = playerPosition - offsetMs`).
    Backup (formatVersion 1): optional `"savedPositions"` and `"lyricsOffsets"` sections matched via `BackupTrackMatcher`.

Stage 15e-2: Playback engine

    Lyrics timing button: moved from the Lyrics top-bar menu to a small round surface button right-aligned just above the bottom play controls (shown only for time-synced lyrics, `"Lyrics timing"` content description).
    Speed and pitch (`playback_speed` default `1.0`, `playback_pitch_semitones` default `0.0`): independent sliders in Now Playing Options (`0.5x–2.0x` in `0.05` steps, `-6..+6 st` in `0.5` steps converted via `2^(st/12)`) + Reset, applied via `PlaybackParameters` in `VayuPlaybackService`, with a dot badge and TalkBack state on the Options button.
    Playback pill rows: ReplayGain (single switch, `replay_gain_enabled`), Skip silence (`skip_silence_enabled`, default `false`, applied immediately and at service start), followed by auto-resume.
    ReplayGain: always uses track gain (`REPLAYGAIN_TRACK_GAIN` / `R128_TRACK_GAIN` / ID3 `TXXX` / MP4 `----` freeform) with clipping protection (`gain × peak <= 1.0`, positive gain capped at `0 dB` when peak is missing); applied in `DefaultAudioSink` via `ReplayGainAudioProcessor` with a 15 ms ramp for click-free transitions.
    Gapless: always on; single `ExoPlayer` and `DefaultAudioSink` instance with preloading and extractor encoder delay/padding (MP3, M4A, FLAC, OGG, OPUS, WAV) preserved across track boundaries.
    Crossfade: dropped cleanly (Media3 has no built-in crossfade, and a dual-player facade would risk breaking single-session EQ, shuffle order, and single-record play history).

Stage 15f: Home screen widgets

    Two Jetpack Glance widgets (`androidx.glance:glance-appwidget`):
    - **Vayu** (`VayuWidget`, default 5×2, resizable down to 3×1): responsive `FULL` (>= 90dp height) and `STRIP` (< 90dp) layouts, dropping artist then Previous when narrow. `FULL` renders a 28dp-rounded blurred cover background with a 1dp 13% white border, a bordered square cover (20dp corner via `CoverShape`), title, `"Artist · Album"`, 4dp progress bar with `m:ss`/`h:mm:ss` elapsed/total times (hidden if duration unknown, dropped first when short), and spread controls (36dp 8% white Previous/Next, 46dp accent Play/Pause). `STRIP` renders a frosted pill (`height / 2` corner, 62% dark blurred cover, 1dp 13% white border), a 1.3x center-zoomed circular thumbnail, title/artist, and right controls (32dp 85% white Previous/Next, 40dp accent Play/Pause) with no progress bar.
    - **Vayu cover** (`VayuCoverWidget`, fixed 2×2, non-resizable): playing state shows the shape-masked cover with a baked radial scrim (22%–78% dark) and 1dp 16% white border, a separate cached `PathMeasure` progress-ring bitmap (capped 300px, inset 2dp, clockwise from top), nudged controls (28dp dark-circle Previous/Next, 36–40dp accent Play/Pause), and bottom-centred title/artist (dropping artist first if tight); idle state shows a 28dp `#141318`/AMOLED card with 1dp 11% white border, 56dp `ic_logo_tile`, `"Nothing playing"`/`"Tap to play"`, and a `"Resume last"` accent pill.
    - **Actions & updates**: Glance `ActionCallback`s connect a `MediaController` to `VayuPlaybackService`, send the command, and release; tapping Resume/Play with an empty queue restores the saved queue or remembered `lastPlayedTrackId` at `0:00` (non-shuffled, no dialog), falling back to shuffle-all or opening the app if the library is empty; tapping the cover/title opens Now Playing via `EXTRA_OPEN_NOW_PLAYING`. Updates run on track/play-state/seek/service-stop/appearance changes, skip when the update signature (including `progressPercent` and `elapsedSeconds`) is unchanged, and do nothing when no widget is placed. While playing with screen on and at least one widget placed, a service-side `Handler` ticks every 5s to update progress and times without recomputing cover bitmaps or colours.

Stage 15g: Audio visualizer

    - **Setting**: `visualizer_enabled` DataStore boolean (default `false`, backed up automatically), toggled via the `"Visualizer"` mode row (`ActionRow` with `"On"`/`"Off"` state, alongside Focus, Bedside, Sleep timer, and split Repeat / Shuffle) in the Now Playing bottom Options pill (`ModesPanel`).
    - **Audio tap (no mic permission)**: `VisualizerAudioProcessor` sits last in `DefaultAudioSink` (after ReplayGain, speed/pitch, and skip silence), passes audio through unchanged without altering formats or gapless playback, and taps 16-bit/float PCM into a lock-free ring buffer only while an atomic collection flag is active (`isPlaying` and a visualizer surface visible at `RESUMED` lifecycle). `VisualizerAudioAnalyzer` reads a ~75 ms delayed overlapping window and computes a 1024-pt Hann-windowed FFT mapped to 5 log bands (40–120, 120–400, 400–1.5k, 1.5k–5k, 5k–16k Hz) with lowered noise gate, faster-decaying peak normalisation, and crisp active attack/release (`ATTACK_ALPHA = 0.85`, `RELEASE_ALPHA = 0.32`).
    - **Shared look**: `CoverVisualizerOverlay` draws 5 concentric rings driven by pre-gained `sqrt`-shaped bass (`BASS_ATTACK_ALPHA = 0.88`, `BASS_RELEASE_ALPHA = 0.34`) with an outward ~16.7 ms/ring ripple (`RING_DELAY_FRAMES = 1`, strictly ordered, static at rest) and two layered smooth quadratic-curve waves (low-passed decimated waveform + level-responsive opposing travelling sines, edge-tapered, taller peak up to ~26% cover height) inside one `Canvas` (`drawWithCache`, zero per-frame allocations, ~60 fps cap; static rest state when Reduce motion is on). A shared `activity` (`0..1`) eases in over ~400 ms on start and relaxes to rest over ~800 ms on pause/off/exit (stopping the loop once within epsilon of rest), tinted by `CoverColorSample` vivid zone colours (white and 55% white fallback when `IS_NEUTRAL`) and clipped to the cover shape. On Now Playing, enabling the mode crossfades (~300 ms) the sharp cover to a medium-strength cached blurred cover (`BlurredCoverStrength.MEDIUM`).
    - **Focus mode**: `FocusOverlay` adds `VISUALIZER` (`NONE` / `LYRICS` / `VISUALIZER`, mutually exclusive and session-only), toggled by a `"Visualizer"` pill next to `"Lyrics"` in the bottom row and drawn over the dimmed blurred cover inside `FocusArtworkCard`.

Stage 15h: Shuffled queue

    - **Real shuffle order**: When `shuffleModeEnabled` is on, `PlaybackController` derives `shuffledUpNextIndices` off the main thread (`Dispatchers.Default`) from the player's `Timeline.getNextWindowIndex` (respecting `RepeatMode.ALL` wrap up to the current item and `RepeatMode.OFF`/`ONE` tail), updating live on shuffle, track, timeline, and reshuffle changes without polling. When shuffle is off, the normal sequential queue view is unchanged.
    - **Queue UI & actions**: When shuffle is on, the Queue header shows a `"Shuffle on"` indicator (with `VayuIcons.Shuffle`) and a `"Reshuffle"` button (`"Reshuffle upcoming songs"`, hidden on empty or one-song queues); `"Up next"` lists all remaining items in the real shuffled order keyed by unique `queueUid`, drag-reorder is disabled only while shuffle is on, and tapping an item jumps directly to its real window index without reshuffling.
    - **Reshuffle**: `PlaybackController.reshuffleQueue()` sends `ACTION_RESHUFFLE_QUEUE` to `VayuPlaybackService`, which builds a current-first permutation (`ShuffleQueueOrder.buildCurrentFirstShuffleOrder`) and applies `DefaultShuffleOrder` to `ExoPlayer` without interrupting the currently playing track or its position.

6. Bottom sheets

Modal bottom sheets for small actions instead of new screens: track options, add to playlist, sort and filter, audio info, sleep timer, equalizer, folder settings, playback settings. Style: 28-32dp top corners, drag handle, spring entrance, dimmed background, swipe-down dismiss, scrollable content, consistent typography and buttons.
7. Queue screen (basic in Stage 0, extended in Stage 6)

Sections: Previously Played (collapsible, above Currently Playing), Currently Playing, Up Next. The current song is highlighted with the accent color. Rows have artwork, title, artist, drag handle (for Up Next), and a remove button. Interactions: drag to reorder Up Next, remove, multi-select, tap to play, save queue as playlist, clear queue.
8. Lyrics design (Stage 2)

Goals: fast, lightweight, never blocking, highest realistic coverage. No source covers every song, so the design maximizes coverage and handles misses gracefully.
Trigger

Lyrics are fetched when a track starts playing. No prefetch, no batch job. To avoid hammering providers during rapid skipping, start the lookup after about 1.5-2 seconds of playback, and cancel in-flight requests when the track changes.
Resolution chain (asynchronous; cheapest and fastest first; stop at the first good result)

    Local cache (Room): instant, offline. Stores plain text, sync timing, source attribution.
    Embedded lyrics: ID3 USLT/SYLT and FLAC/Vorbis LYRICS/UNSYNCEDLYRICS tags, read lazily.
    Sidecar file: .lrc (or .txt) next to the audio file, only if All files access is granted.
    LRCLIB (primary online source): open, documented API, no key. Exact lookup by title, artist, album, duration; then a search query fallback. Accept a match only if duration is within about 2 seconds and title/artist match after normalization. Send an identifying User-Agent.
    Musixmatch (second source, owner-provided API key): official API. Before implementing, verify the current free-tier terms, especially whether local caching of lyrics is permitted, and respect the daily call limits. If terms disallow caching, this provider displays lyrics without persisting them.
    NetEase Cloud Music (opt-in, off by default, labeled unofficial): large catalog with synced lyrics. Uses an undocumented endpoint that may break at any time. Enabled only by the user in Settings.

All providers sit behind one adapter interface, are ordered, and can each be enabled or disabled in Settings. Short timeouts, one lightweight request per attempt. Keys in local.properties, never committed.
Matching quality

    Normalize before searching: strip "feat./ft.", bracketed text like "(Remastered)", "(Live)", "(Deluxe)", extra whitespace, and case. If the exact search fails, retry with primary artist only, then without album.
    Prefer synced lyrics. If only plain lyrics exist, show those; upgrade to synced when found later.
    Never silently merge lyrics from different providers. Show the source. Let the user retry, pick another result, import an .lrc file, or paste lyrics manually.
    Detect and label instrumentals (LRCLIB flags them) so the app stops searching for them.

Speed and overhead

    Lyrics loading never delays playback start. Quiet loading state in the lyrics area.
    Cache every success. Negative-cache misses (retry after several days or on manual retry). Respect provider rate limits.
    Store identical lyrics once, with source info retained.
    No background lyrics work when nothing is playing.

**NetEase Cloud Music** (unofficial, undocumented, may break at any
   time; enabled by default, user can disable in Settings): large catalog
   with synced lyrics. Isolated in its own adapter.

6. **lyrics.ovh** (plain text only, last-resort fallback; verify it is
   still available before implementing).
9. Interaction and animation reference
   Interaction	Animation
   Open/close Now Playing	Shared artwork expand/collapse (Stage 5), simple slide before then
   Change track	Artwork crossfade
   Play/pause	Spring scale and icon morph
   Shuffle/repeat	Soft color or icon state transition
   Bottom sheet	Spring slide-up
   Tab switch	Smooth content transition
   Add to queue	Small confirmation
   Favorite	Heart scale
   Seek	Responsive progress movement
10. Implementation rules for the AI

Process

    Build one stage at a time. A stage begins only after the previous one builds and runs on the Galaxy A35.
    Do not add dependencies beyond section 2 without asking.
    Do not implement features from later stages early.
    The project must always build.
    Before implementing any lyrics provider, verify its current API and terms.

Code quality

    Centralized design tokens and reusable components: track row, album card, playlist card, playback controls, mini-player, progress indicator, navigation dock, bottom sheet.
    UI state separate from business logic. StateFlow and Navigation Compose.
    Adaptive layouts only from Stage 6.

Completion

    Every button, menu item, and slider does what it advertises. Bottom sheets scroll and dismiss. Queue reordering and playlist editing work.
    Loading, empty, permission, and error states exist for every screen.
    The UI works with empty libraries and with 10,000+ tracks.
    Verify all navigation paths and playback interactions before reporting a stage as done.

Privacy and repo hygiene

    Keep artwork and metadata local. No remote artwork services, analytics, tracking, ads, cloud sync, or streaming.
    API keys only in git-ignored local.properties, with a committed local.properties.example.
