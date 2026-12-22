# Vayu: Architecture & Behaviour Specification

Version documented: **1.2.0** (`versionCode = 3`, nickname **Cubane**).  
This document describes the architecture and runtime behaviour of the shipped codebase. Screen layout, dimensions, and component visuals live in `docs/UI_SPEC.md`.

---

## 1. Overview

Vayu is an offline-first, local-only Android music player for audio files already stored on the device, with FLAC as a first-class format. It is a personal, sideloaded/GitHub-distributed app (GNU GPLv3), not a streaming client, social platform, media server, or tag editor.

- **Platform & SDK**: Android only, `minSdk = 33` (Android 13+), `compileSdk = 37`, `targetSdk = 37`.
- **Supported formats**: `FLAC`, `MP3`, `M4A` (AAC; ALAC only if the device provides a decoder), `OGG` (Vorbis), `OPUS`, `WAV`. Unsupported or corrupt files are skipped with a quiet message and never crash or stall playback.
- **Hi-res definition**: Defined in `AudioInfoFormatter.isHiRes` (`core/model/AudioInfoFormatter.kt`) as lossless formats (`FLAC` or `WAV`) where `bitDepth > 16` (`STANDARD_BIT_DEPTH = 16`) **or** `sampleRateHz > 48_000` (`HI_RES_MIN_SAMPLE_RATE_HZ = 48_000`). Lossy formats never count as hi-res.
- **No accounts, no cloud, no ads**: All core functionality (library indexing, playback, queue, playlists, favourites, stats, settings, backup/restore) works completely offline.
- **Network rule**: Network access exists solely for optional lyrics lookups when playing (Section 5). Lyrics networking is isolated in `lyrics/` and never blocks or affects playback.
- **Audio fidelity rules**: No deliberate transcoding, compression, or downsampling. Technical info (`codec`, `bitDepth`, `sampleRateHz`, `channels`, `bitrateBps`) is read lazily—never for the entire library at scan time—and never guessed when unknown (`M4A` reports `"Unknown"` until inspected).

---

## 2. Stack & Module Layout

Single app module (`:app`) plus `:baselineprofile` (Macrobenchmark / Baseline Profile generation). Architecture uses MVVM, unidirectional data flow, `StateFlow` with lifecycle-aware collection, and repository interfaces bound via Hilt.

| Area | Technology / Library |
| --- | --- |
| Language & UI | Kotlin `2.2.10`, Jetpack Compose (BOM `2026.02.01`), Material 3 + `material3-window-size-class` |
| DI | Hilt `2.60.1` (KSP `2.3.6`, `androidx.hilt:hilt-navigation-compose`) |
| Navigation | Navigation Compose `2.10.2` |
| Playback | Media3 `1.11.1` (`media3-exoplayer`, `media3-session`, `media3-common`) in a `MediaSessionService` |
| Persistence | Room `2.8.5` (schema export enabled), DataStore Preferences `1.3.0` |
| Images | Coil 3 `3.3.0` (`coil-compose`) with memory/disk caching and lazy embedded artwork extraction |
| Networking | OkHttp `4.12.0` (lyrics lookup only; `org.json` in unit tests) |
| Background | WorkManager `2.10.0` (optional monthly recap notification scheduling) |
| Widgets | Jetpack Glance `1.2.0` (`androidx.glance:glance-appwidget`) |
| Startup | `androidx.profileinstaller` `1.4.1` + `:baselineprofile` |

### Package map (`com.example.vayu`)

| Package | Responsibility |
| --- | --- |
| `MainActivity.kt`, `MainViewModel.kt`, `VayuApplication.kt` | Edge-to-edge host, permissions, intro gate, theme wiring, delete request launcher, widget/recap intent routing |
| `core/backup` | Streaming JSON backup/restore codec, models, and track matcher (`BackupJsonCodec`, `BackupTrackMatcher`) |
| `core/designsystem` | State-backed `VayuColors`, Material scheme mapping, `VayuGlass` (`GlassSurface`, `vayuSurface`, backdrop blur), `CoverGradient`, `VayuMeshBackground`, `VerticalEdgeFade`, `VayuMotion`, `VayuShapes`, `VayuSpacing`, `VayuTypography`, `VayuListDensity`, `VayuIcons`, `OklabColor` |
| `core/model` | Domain models & pure logic: `Track`, `AudioFormat`, `AudioInfoFormatter`, `ColorTheme`, `ColourSource`, `SurfaceStyle`, `ThemeMode`, `AppearanceOptions`, `CoverGradientStrength`, `NowPlayingBackground`, `HomeLayout`, `LibrarySortAndFilter`, `LibraryScope`, `SmartPlaylists`, `LibraryStatistics`, `MonthlyStatistics`, `MonthlyHeatmap`, `PlaylistStatsModels`, `StatsMonthBrowser`, `SongPostcard`, `ReplayGain`, `PlaybackSpeedPitch`, `SavedPositionPolicy`, `AutoResumePolicy`, `LyricsTimingNudge`, `SleepTimerModels`, `EqualizerModels`, `BedsideModels` |
| `core/palette` | Pure-Kotlin cover palette engine (`CoverPaletteExtractorEngine`, `CoverColorSampler`, `CoverGradientSampler`, `CoverPaletteCache`, `OklabMath`) |
| `core/share` | Off-main-thread PNG card renderer, cache pruning, and `FileProvider` share helper (`ShareCardRenderer`) |
| `data/local/db` | `VayuDatabase` (v11), entities, DAOs, migrations, and dynamic query builder (`TrackQueryBuilder`) |
| `data/mediastore` | `MediaStoreAudioSource`, `FlacTagReader`, `NonMusicAudioFilter` |
| `data/preferences` | `AppPreferencesDataStore` (`vayu_preferences`) |
| `data/repository` | `LibraryRepository`, `PlaylistRepository`, `PreferencesRepository`, `BackupRestoreRepository`, `PlaylistCoverStorage` |
| `di` | Hilt modules: `DatabaseModule`, `LyricsModule`, `RepositoryModule` |
| `lyrics/` | Isolated `embedded/`, `sidecar/`, `provider/` (`LrcLibProvider`, `NetEaseLyricsProvider`, `LyricsOvhProvider`), `parser/`, `repository/`, `session/`, `model/` |
| `playback/` | `VayuPlaybackService`, `PlaybackController`, `PlaybackPersistenceManager`, `PlaybackSourceRepository`, `PlaybackAudioToolsBridge`, `SessionAudioEffectsController`, `ReplayGainReader`, `ReplayGainAudioProcessor`, `VisualizerAudioProcessor`, `VisualizerAudioAnalyzer`, `VisualizerFeatures`, `TrackFingerprintAccumulator`, `ShuffleQueueOrder`, `ListeningHistoryRecorder`, `ListeningHistoryTracker`, `PlaySessionTracker`, `AudioTechnicalInfoReader`, `EmbeddedArtworkLoader`, `SidecarCoverLoader`, `TrackArtworkFetcher`, `CollageArtworkFetcher`, `VayuBitmapLoader` |
| `recap/` | `RecapNotificationScheduler` and `RecapNotificationWorker` |
| `ui/adaptive` | `WindowSizeClass` helpers and adaptive column/pane logic |
| `ui/components` | Shared rows (`TrackRow`, `FolderRow`, `LibraryListComponents`), `HomeHero*`, `DetailHero`, `CollapsingHeader`, `MiniPlayer`, `VayuNavigationDock`, `VayuNavigationRail`, `VayuSheet`, `VayuDialog`, `VayuLogoMark`, `SplashLogoAnimation`, `AlphabetScrollStrip`, `JumpToCurrentTrackButton`, `RecapOverlay`, tool/picker sheets |
| `ui/navigation` | `VayuAppScaffold`, `VayuDestination`, `TabVisibility`, `VayuNavigationTransitions` |
| `ui/onboarding` | `IntroScreen`, `WelcomePermissionScreen`, `PermissionViewModel` |
| `ui/player` | `NowPlayingScreen`, `NowPlayingOptionsSheet`, `ModesPanel`, `DockPanelHost`, `LyricsScreen`, `LyricsDockPanel`, `LyricCard`, `QueueScreen`, `FocusModeScreen`, `FocusStopwatch`, `BedsideScreen`, `BlurredCoverBackdrop`, `CoverVisualizerOverlay`, `CoverVisualizerMath`, `PlayerSeekBar`, `PlayerTransportControls`, `ImmersiveModeEffects` |
| `ui/screens` | `HomeScreen`, `TracksScreen`, `AlbumsScreen`, `ArtistsScreen`, `FoldersScreen`, `PlaylistsScreen`, `FavoritesScreen`, `HistoryScreen`, `StatisticsScreen`, `SongPostcard`, `SettingsScreen`, `OpenSourceLicensesScreen` and corresponding ViewModels |
| `ui/theme` | `ThemePaletteController`, `DynamicArtworkTheme`, `CoverGradientSupport` |
| `widget/` | `VayuWidget`, `VayuCoverWidget`, `VayuWidgetUpdater`, `WidgetPlaybackActions`, `WidgetCoverCache`, `WidgetShapeMasker`, `WidgetColorLogic`, `WidgetLayoutLogic`, `WidgetStateStore`, `WidgetUpdateSignature` |

### Permissions

- **Core**: `READ_MEDIA_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `INTERNET`, `ACCESS_NETWORK_STATE`, `BLUETOOTH_CONNECT`.
- **Optional**: `MANAGE_EXTERNAL_STORAGE` (All files access), requested only from Settings with a plain explanation—never at first launch—to read sidecar `.lrc`/`.txt` lyrics, folder artwork (`folder.jpg`, `cover.jpg`), and allow direct deletion of confirmed files. All other features work without it.
- **Library indexing**: MediaStore is the source of truth cached in Room. Launches show the cache immediately and run incremental syncs (added/modified files only). `NonMusicAudioFilter` excludes ringtones, notifications, alarms, podcasts, recordings, and default non-music folder names (reviewable/toggleable in Settings → Library).

---

## 3. Playback

- **Service & session**: `VayuPlaybackService` extends `MediaSessionService` (`foregroundServiceType="mediaPlayback"`) hosting a single `ExoPlayer` instance, media notification/lock-screen controls (`VayuBitmapLoader`), audio focus, `setHandleAudioBecomingNoisy(true)`, and custom session actions defined in `PlaybackAudioToolsBridge`.
- **Controller**: `PlaybackController` binds to the session via `MediaController`, exposes immutable `PlaybackUiState` and a `positionMs` `StateFlow`, handles queue mutations, resume prompts, and `reshuffleQueue()`.
- **Audio sink processor chain**: `DefaultAudioSink.Builder` attaches `[replayGainAudioProcessor, visualizerAudioProcessor]` in that order (`VayuPlaybackService.kt`), with float output and playback params passed through.
- **Queue behaviour & Home cover tap**:
  - Standard queue operations: play now, play next, add to queue, remove, multi-select remove, tap to jump, drag-to-reorder (when shuffle is off), save queue as playlist, and clear.
  - **Cover tap keeps the queue**: Tapping a cover (or the play-random triangle) on the Home hero calls `PlaybackController.playOrInsertNext(track)`. If the queue is empty it starts a single-item queue; if the track is already in the queue it jumps to that item; otherwise it inserts the track right after `currentMediaItemIndex` and plays it without wiping the queue.
  - **Shuffled queue order**: When `shuffleModeEnabled` is on, `PlaybackController` derives `shuffledUpNextIndices` on `Dispatchers.Default` from ExoPlayer's `Timeline.getNextWindowIndex` (respecting `RepeatMode.ALL` wrap-around). `reshuffleQueue()` sends `ACTION_RESHUFFLE_QUEUE`, applying `ShuffleQueueOrder.buildCurrentFirstShuffleOrder` via `DefaultShuffleOrder` without interrupting the active track or position.
  - **Queue persistence**: `queue_items` plus `queue_current_index`, `queue_position_ms`, `shuffle_enabled`, `repeat_mode`, and `queue_source_playlist_id` persist across restarts.
- **Gapless playback**: Always on via the single `ExoPlayer` + `DefaultExtractorsFactory` (preserving MP3 LAME/Xing gapless headers, MP4 edit lists / `iTunSMPB`, and Ogg/Opus pre-skip). Crossfade is intentionally omitted to preserve single-session EQ, exact shuffle order, and single-record play history.
- **ReplayGain**: Optional switch (`replay_gain_enabled`, default `false`). `ReplayGainReader` parses track gain/peak (`REPLAYGAIN_TRACK_GAIN`, `R128_TRACK_GAIN` converted from Q7.8 to −18 LUFS reference via `+5.0 dB`, ID3 `TXXX`, MP4 freeform). `ReplayGainCalculator` enforces clipping protection (`gain × peak <= 1.0`, capping positive gain at `0 dB` when peak is absent) and skips tracks with `opusHeaderGainApplied`. Applied in `ReplayGainAudioProcessor`.
- **Skip silence**: Optional switch (`skip_silence_enabled`, default `false`), applied directly to `ExoPlayer.skipSilenceEnabled`.
- **Speed & pitch**: Independent controls in `NowPlayingOptionsSheet` via `PlaybackSpeedPitch` (`0.5x–2.0x` in `0.05` steps, `-6..+6 st` in `0.5` steps converted with `2^(st/12)`) plus Reset, applied via `PlaybackParameters`.
- **Sleep timer**: Backed by the service (`SleepTimerState`): timed presets (`15`, `30`, `45`, `60` min) or custom (`1–720` min), `"Stop after this track"` (`SleepTimerMode.END_OF_TRACK`, cancelled on manual track skip or timer cancel), extend, cancel, and optional gradual fade-out over a configurable duration.
- **Equalizer**: `SessionAudioEffectsController` attaches Android's system `Equalizer`, `BassBoost`, and `Virtualizer` (when supported) to the player's audio session ID, with built-in and saved custom presets. UI notes that Samsung/system sound effects operate independently of Vayu.
- **Auto-resume & remembered positions**:
  - `AutoResumePolicy`: optional (`auto_resume_enabled`, default `false`), event-driven reconnect within `RECONNECT_WINDOW_MS = 5 min` for the same `AudioOutputKind` (`WIRED_OR_USB` / `BLUETOOTH`), using `BLUETOOTH_CONNECT`.
  - `SavedPositionPolicy`: tracks with duration `>= 10 min` (`MIN_LONG_TRACK_DURATION_MS`) save position every `30 s` when `>= 15 s` in and `> 15 s` before end (cleared near end/finish, capped at `MAX_SAVED_POSITIONS = 200`). Explicit picks prompt before resuming.
- **Playback source tracking**: `PlaybackSourceRepository` tracks `queue_source_playlist_id` (persisted in DataStore and validated against Room on restore), clearing it on non-playlist queue replacements or queue clear, and resolving `sourcePlaylistName` reactively for display at the top of Now Playing (tapping opens that playlist).

---

## 4. Data

### Room database (`vayu_library.db`)

- **Current version**: **`11`** (`exportSchema = true`, schemas written to `app/schemas`).
- **Migrations**: Real, explicit `Migration` objects `MIGRATION_1_2` through `MIGRATION_10_11` in `VayuDatabase.kt`, all registered in `DatabaseModule.provideVayuDatabase`. **No destructive fallback** is used.

| Entity | Table | Purpose |
| --- | --- | --- |
| `TrackEntity` | `tracks` | Cached MediaStore index, normalized path, visibility flag, lazy audio info (`verifiedCodec`, `bitrateBps`, `sampleRateHz`, `bitDepth`, `audioInfoChecked`) |
| `QueueItemEntity` | `queue_items` | Ordered persisted playback queue |
| `RecentPlayEntity` | `recent_plays` | Recent play timestamps and play counts |
| `FavoriteEntity` | `favorites` | Favourited track IDs with path/name fallback metadata |
| `PlaybackHistoryEntity` | `playback_history` | Lightweight history entries for the History screen |
| `PlayHistoryEntity` | `play_history` | Per-session listening records (`startedAt`, `utcOffsetMinutes`, `listenedMs`, `durationMs`, `endReason`, `counted`, snapshot metadata) |
| `PlaylistEntity` | `playlists` | User playlists (name, description, timestamps, `customCoverPath`, `pinnedAt`) |
| `PlaylistTrackEntity` | `playlist_tracks` | Ordered tracks inside playlists (`ON DELETE CASCADE` from `playlists`) |
| `LyricsContentEntity` | `lyrics_content` | Content-hash-deduplicated lyrics payloads (`plainText`, `syncedLrc`, `isInstrumental`, source, `isUserProvided`) |
| `TrackLyricsEntity` | `track_lyrics` | Per-track lyrics link, lookup `status` (`FOUND`, `INSTRUMENTAL`, `NOT_FOUND`), `lastCheckedAtMs`, `matchQuality` |
| `SavedPositionEntity` | `saved_positions` | Resume positions for long tracks (`>= 10 min`) |
| `LyricsOffsetEntity` | `lyrics_offsets` | Per-track synced lyrics timing nudge (`±5.0 s`, `0.1 s` steps) |
| `TrackFingerprintEntity` | `track_fingerprint` | Visualizer audio fingerprint (`bassShare`, `midShare`, `trebleShare`, `onsetRate`, `onsetRegularity`, `dynamicRange`, `avgLoudness`, `version`, `measuredAt`) |

### DataStore preferences (`vayu_preferences`)

`AppPreferencesDataStore` stores appearance/theme options (`theme_mode`, `color_theme`, `colour_source`, `surface_style`, `amoled_black`, `list_density`, `card_roundness`, `cover_shape`, `show_format_badge`, `dock_labels`, `progress_bar_style`, `lyrics_text_size`, `now_playing_background`, `cover_gradient_enabled`, `cover_gradient_strength`, `lyrics_style`, tab visibility, `home_section_order`/`home_hidden_sections`), playback/audio options (`resume_playback_enabled`, `auto_resume_enabled`, `replay_gain_enabled`, `skip_silence_enabled`, `playback_speed`, `playback_pitch_semitones`, `visualizer_enabled`, EQ and sleep timer settings, Bedside/Focus settings), library scope rules & sort specs, lyrics provider order/disabled set, listening history/monthly flags (`record_listening_history`, `monthly_stats_enabled` default `false`, `recap_notification_enabled`), onboarding flags, and queue state keys. Legacy appearance values are mapped forward on read via `migrateColourSource` and `SurfaceStyle.fromStoredValue`.

### Backup & restore

`BackupRestoreRepository` + `BackupJsonCodec` export/import streaming JSON (`BACKUP_FORMAT_VERSION = 1`). Includes playlists (with `pinnedAt`), favourites, `play_history`, `saved_positions`, `lyrics_offsets`, and DataStore preferences. Excluded device-local keys (`EXCLUDED_BACKUP_PREFERENCE_KEYS`): `intro_seen`, `has_seen_welcome`, `has_prompted_notifications`, `has_seen_scope_explanation`, `queue_current_index`, `queue_position_ms`, `queue_source_playlist_id`, `recap_last_shown_period`. Restore supports `MERGE` and `REPLACE` modes and matches tracks against the current library via `BackupTrackMatcher`.

---

## 5. Lyrics

- **Trigger & cancellation**: `LyricsSessionCoordinator` starts lookup only while playing, after a `PLAYBACK_DEBOUNCE_MS = 1_750L` ms delay to avoid spamming during rapid skips. Changing tracks or pausing cancels in-flight jobs. Transient failures auto-retry with backoff (`1_000L`, `3_000L`, `8_000L` ms, max `LYRICS_MAX_AUTO_RETRIES = 3`); offline tracks listen for a one-shot connectivity callback only while the lyrics UI is visible.
- **Sources & default order** (`DEFAULT_LYRICS_PROVIDER_ORDER` in `AppPreferencesDataStore.kt`, bound in `LyricsModule.kt`):
  1. `embedded` — **Embedded tags** (local, offline: ID3/Vorbis lyrics tags via `EmbeddedLyricsProvider`).
  2. `sidecar` — **Sidecar .lrc / .txt** (local, offline: requires All files access, `SidecarLyricsProvider`).
  3. `lrclib` — **LRCLIB** (network, synced + plain, `LrcLibProvider`).
  4. `netease` — **NetEase Cloud Music** (network, marked `isUnofficial = true`, synced + plain, `NetEaseLyricsProvider`).
  5. `lyrics_ovh` — **lyrics.ovh** (network, plain only, `supportsSynced = false`, `LyricsOvhProvider`).
  All providers can be individually toggled and reordered in Settings → Lyrics. No API keys are used or required.
- **Caching**: Room-backed deduplication by SHA-256 `contentHash` (`lyrics_content` + `track_lyrics`). Negative cache (`NOT_FOUND`) TTL is `NEGATIVE_CACHE_TTL_MS = 5 days`; plain-text lyrics retry for a synced upgrade after `PLAIN_UPGRADE_RETRY_MS = 7 days`. User-imported (`.lrc` file via document picker, max 512 KB), pasted, or manually selected results (`isUserProvided = true`) are kept when clearing the automatic lyrics cache.
- **Sync & timing nudge**: Parsed by `LrcParser`. Per-track timing nudge (`LyricsTimingNudge`, `lyrics_offsets` table) ranges `±5.0 s` (`MIN_OFFSET_MS = -5_000L`, `MAX_OFFSET_MS = 5_000L`) in `0.1 s` (`STEP_MS = 100L`) steps; effective position is `playerPositionMs - offsetMs`.
- **Selection mode & lyric cards**: Full-screen `LyricsScreen` supports long-press or Share-button selection of up to `MAX_SELECTED_LYRIC_LINES = 4` non-blank/non-instrumental lines (`LyricSelectionState`) rendered to a `1080×1080` PNG card via `drawLyricCard` and `ShareCardRenderer`.

---

## 6. Visualizer

- **Audio tap (no microphone permission)**: `VisualizerAudioProcessor` sits last in `DefaultAudioSink` (after ReplayGain, speed/pitch, and skip silence), passing 16-bit/float PCM through untouched while copying mono-mixed samples into a lock-free ring buffer (`DEFAULT_RING_CAPACITY = 32768`) **only** when `isPlaying && isVisualizerSurfaceActive` (lifecycle at `RESUMED`).
- **Analysis**: `VisualizerAudioAnalyzer` reads a `~75 ms` delayed overlapping window (`DEFAULT_OUTPUT_DELAY_MS = 75`), applies a 1024-pt Hann-windowed radix-2 FFT (`FFT_SIZE = 1024`), and outputs 5 log bands (`40–120`, `120–400`, `400–1.5k`, `1.5k–5k`, `5k–16k Hz`), 64 waveform points, and 7 smoothed features in `VisualizerFeatures` with zero per-frame heap allocation:
  - `kick` (`20–150 Hz`), `mids` (`250–4000 Hz`), `treble` (`4–16 kHz`): gated, slow auto-gain + `tanh` soft-limited, asymmetric attack/release envelopes.
  - `onset` & `kickOnset`: adaptive spectral-flux pulses (mean + std threshold, `100 ms` refractory period, fast exponential decay; suppressed under Reduce motion).
  - `brightness`: log-normalized spectral centroid (`150–10_000 Hz`).
  - `loudness`: auto-gained, soft-limited RMS energy.
- **Visual mapping (`CoverVisualizerOverlay` + `CoverVisualizerMath`)**: One unified cover-clipped canvas (`~60 fps` frame pacing, zero per-frame allocations) combining:
  - **5 concentric rings**: radii driven by delayed `kick` (`RING_DELAY_FRAMES = 1`, strictly ordered) with `loudness` spread scaling; outer ring adds `treble` harmonic ripples scaled by `brightness` and a short `onset` flick.
  - **Ring pulses**: fixed pool (`MAX_RING_PULSES = 6`, `520 ms` lifetime) expanding outward on `kickOnset` rising edges, tapering stroke and fading alpha.
  - **2 opposing waves**: 48-point low-passed waveform blended with mids-driven opposing travelling sines, edge-tapered, `brightness`-controlled peak sharpness (smooth quadratic → sharp segments), fine `treble` ripples, damped `onset` peak burst, and soft-knee compression.
  - **Trails**: filled vertical-gradient ghost bands (`GHOST_TRAIL_ALPHA = 0.20f`) hugging peaks instantly and relaxing monotonically (`GHOST_RELAX_TAU_MS = 200f`, ~600 ms ease-out).
  - **Lifecycle & rest**: `activity` (`0..1`) eases in (~400 ms) and relaxes (~800 ms) before stopping the frame loop once settled within `ACTIVITY_REST_EPSILON`. Under Reduce motion, pulses, onsets, and trails are disabled and amplitude scales to `0.40f` with slower smoothing.
- **Fingerprint seeding**: `TrackFingerprintAccumulator` collects raw band shares, onset rate/regularity, loudness dynamic range (P90−P10 across 64 bins), and average loudness over the first `~12 s` (`DEFAULT_TARGET_DURATION_MS = 12_000f`, minimum `DEFAULT_MIN_DURATION_MS = 8_000f` flushed on pause/track change) into `track_fingerprint`. On subsequent plays of the same track, `VisualizerFeatures.seedFromFingerprint` gently initializes auto-gain and band balance and fades out (`SEED_DECAY_TAU_MS = 2500f`) as live analysis takes over.
- **Surfaces**: Now Playing cover (session-only toggle in `ModesPanel`, crossfades over `BlurredCoverStrength.MEDIUM`) and Focus mode artwork (`FocusOverlay.VISUALIZER`, mutually exclusive with `FocusOverlay.LYRICS`).

---

## 7. Stats & Sharing

- **Stored vs computed**: Raw listening sessions (`play_history`) are recorded by `ListeningHistoryRecorder` / `PlaySessionTracker` only when `record_listening_history` is enabled (default `true`). Each row stores its `utcOffsetMinutes` so day/month boundaries match the zone where the track was played. Library and listening statistics are computed **on demand** by pure functions (`LibraryStatistics.kt`, `PlaylistStatsModels.kt`, `MonthlyStatistics.kt`, `MonthlyHeatmap.kt`, `SongPostcard.kt`) from lightweight projections, only while the Stats tab is visible.
- **Named constants**:
  - `MIN_STATS_TRACK_MS = 60_000L` (ignores tracks under 60 s for shortest and average length).
  - `MIN_SESSIONS_FOR_RANKING = 3` (skip-rate / ranking threshold).
  - `FORGOTTEN_MIN_AGE_DAYS = 30` (minimum age for forgotten gems).
  - `MIN_STREAKS_COUNTED_PLAYS = 1`, `MIN_PEAK_HOURS_LISTENED_MS = 10 min`, `PLAYLIST_STATS_COLLAPSED_LIMIT = 5`.
  - Monthly calculation constants retained in `MonthlyStatistics.kt`: `REPEAT_GAP_MS = 120_000L`, `OBSESSION_MIN_PLAYS = 2`, `MIN_PLAYS_FOR_RATIO = 5`, `MOVERS_TOP_N = 10`, `MIN_CLIMB = 2`. Device zone is used for `dateAdded` `YearMonth` conversion.
- **Month browser & per-playlist stats**: `StatisticsScreen` filters listening sessions and playlist play counts by a selected `YearMonth` or `"All time"` (`selectedMonth == null`), with `Listening` and `Library` sub-tabs. Note: `monthly_stats_enabled` (default `false`) remains in `AppPreferencesDataStore` alongside `MonthlyStatistics.kt` and `RecapNotificationScheduler` (optional WorkManager monthly notification, previewable from Settings → Danger zone → Experimental); the main Stats screen currently displays the month browser, listening streaks, heatmap, peak hours, skip rate, forgotten gems, top rotation, library footprint, per-playlist stats, audio quality, musical eras, length extremes, storage heavyweights, and added-this-month cards.
- **Sharing (`ShareCardRenderer` & `FileProvider`)**:
  - Renders PNGs off the main thread (`Dispatchers.Default`) into `cacheDir/share_cards` (`SHARE_CARDS_DIR = "share_cards"`).
  - Prunes before every write via `selectExpiredShareCards`: deletes files older than `MAX_CACHE_AGE_MS = 24 h` and anything beyond the newest `MAX_CACHED_CARDS = 5`.
  - Shares via `FileProvider` (`${applicationId}.fileprovider`, paths in `res/xml/share_card_file_paths.xml`) with `FLAG_GRANT_READ_URI_PERMISSION`.
  - Supported share cards: **Lyric card** (`1080×1080`, `LyricCard.kt`) and **Song postcard** (`1080×1350`, `SongPostcard.kt`, accessible from Stats song rows and the Now Playing `⋮` menu).

---

## 8. Theming

- **Colour source (`ColourSource` / `ColorTheme`)**:
  - Settings exposes **Colour theme** with two choices: **`Wallpaper`** (`ColorTheme.WALLPAPER` → `ColourSource.WALLPAPER`, Material You dynamic scheme on Android 12+, falling back to `LightVayuColors` / `DarkVayuColors`) and **`Classic`** (`ColorTheme.CLASSIC` → `ColourSource.TRACK`, colours extracted from the active track's artwork via `CoverPaletteExtractorEngine`, falling back to wallpaper when no track/artwork is present).
  - Note on naming: in the current code, `ColorTheme.CLASSIC` intentionally selects track-derived artwork colours (`MainActivity.kt` and `VayuTheme.kt`).
- **Cover palette engine (`core/palette`)**: Pure Kotlin downscales artwork to `<= 64 px`, samples a `4×4` HSL grid into TL/TR/BL/BR quadrants, filters neutrals (`STRICT_SATURATION_THRESHOLD = 0.15f`, soft-floor retry `0.05f`, lightness `0.08–0.92`), boosts saturation `1.25×` (clamped `0.30–0.85`), remaps lightness (`0.16–0.34` dark / `0.82–0.92` light), rotates dark-mode yellow/amber hues (`45–65°`) by `-9°`, selects `accent` and contrast-steps `accentText` to `>= 4.5:1`. Cached in 64-entry LRU + 128-entry negative cache on `Dispatchers.Default`.
- **Surface styles (`SurfaceStyle`)**:
  - **`GLASS`** (default): translucent frosted surfaces with diagonal white sheen, 1 px rim, inner top highlight, and optional region-scoped backdrop blur (`vayuBackdropSource` + `vayuBackdropBlur`) on floating pills/dock/mini player.
  - **`FLAT`**: fully opaque solid surface fills (`resolveFlatSurfaceFill`), zero translucency/sheen/glow, hairline borders where needed, and disables decorative top cover gradients on Home/tabs/detail pages via `decorativeGradientsEnabled`.
- **Appearance modes**: `ThemeMode` (`LIGHT`, `DARK`, `SYSTEM`) plus `amoled_black` (true `#000000` backgrounds with `#0E0E0E` / `#141414` elevated dark surfaces in `AmoledSurfaceColors`, Dark mode only).
- **Tint constants (`VayuGlassSpec`)**: Controls glass veil alphas for standard pills, top floating pills at rest vs scrolled, bottom dock/mini player, AMOLED black pills, and sheets/dialogs (exact table in `UI_SPEC.md`).
- **Transitions**: Single `State`-backed `VayuColors` instance in `LocalVayuColors` animated in OKLab/OKLCH (`OklabColor.kt`): `420 ms` `EaseOut` on track changes, `240 ms` `EaseOut` on appearance toggles, read in the Draw phase so scrolling lists do not recompose.

---

## 9. Privacy & Performance Rules

- **No analytics or tracking**: Zero telemetry SDKs, ads, remote artwork calls, or account identifiers.
- **No sensitive logging**: Production code does not log track titles, artists, albums, file paths, lyrics, or playlist names (debug-only motion logs record booleans/scales; widget error logs record exception class names only). `ShareCardRenderer` and `SongPostcard` explicitly emit no metadata logs.
- **Idle & battery discipline**: No polling or always-on background audio analysis. Lyrics lookup waits for playback and cancels on pause/skip. Visualizer PCM tap and frame loop run only while playing and `RESUMED`. Widget progress ticker (`WIDGET_PROGRESS_TICK_MS = 5_000L`) runs only while playing, screen is interactive, and at least one widget is placed. Home hero batch/highlight timers run inside `repeatOnLifecycle(STARTED)` only while Home is visible.
- **Draw-phase rendering**: Scrolling list rows avoid live blur and per-row shadows; animated theme colours and header/pill alphas are read inside `drawBehind`/`drawWithCache`/`graphicsLayer`. Precomputed blurred cover bitmaps (`BlurredCoverBitmapCache`, max 6 entries, `BLUR_SOURCE_MAX_DIM_PX = 144`) are generated off the main thread once per cover.
- **Large libraries**: MediaStore sync is incremental; stats projections are lightweight; backup export/import streams JSON in batches of 500 rows.

---

## 10. Build & Release

- **Identity & versioning** (`app/build.gradle.kts`):
  - `applicationId`: `io.github.aadiperumayan.vayu` (debug adds `.debug` suffix and `-debug` version suffix).
  - Current release: `versionName = "1.2.0"`, `versionCode = 3`, UI nickname `RELEASE_NICKNAME = "Cubane"` (`SettingsScreen.kt`).
- **Signing**: Release signing reads `keystore.properties` from the repo root (git-ignored; **never commit it**). If `keystore.properties` is absent, release builds proceed unsigned.
- **R8 & shrinking**: Release enables `isMinifyEnabled = true` and `isShrinkResources = true` with `app/proguard-rules.pro`, keeping `MainActivity`, `VayuApplication`, `VayuPlaybackService`, Glance widgets/receivers/`ActionCallback`s, and `com.example.vayu.widget.**`. `benchmark` build type mirrors `release` with debug signing.
- **Release steps (brief)**:
  1. Bump `versionCode`, `versionName`, and `RELEASE_NICKNAME` (`SettingsScreen.kt`).
  2. Run unit tests and build the signed release APK/AAB (`./gradlew assembleRelease`) with local `keystore.properties`.
  3. Smoke-test on a physical Android 13+ device (One UI background playback, widgets, upgrade migration).
  4. Tag the release commit on `main` (`vX.Y.Z`) and publish release notes/artifact.
- **Branch & tag conventions**: Default branch is `main`; historical feature/stage branches use names such as `stage-*` and `tweaks-*`; release tags use `v<semver>` (shipped: `v1.0.0`, `v1.0.1`, `v1.2.0`).

---

## 11. Known Limitations

- **Reduce motion follows the system setting only**: `isReducedMotionEnabled(context)` (`core/designsystem/VayuMotion.kt`) checks `!ValueAnimator.areAnimatorsEnabled() || Settings.Global.ANIMATOR_DURATION_SCALE == 0f`, refreshed on `ON_RESUME` in `VayuTheme`. There is **no in-app Reduce motion toggle**.
- **No crossfade between tracks**: Dropped to preserve single-`ExoPlayer` gapless accuracy, single-session EQ, exact shuffle ordering, and single-record play history.
- **Android output & Samsung sound effects**: System mixer resampling, Bluetooth codecs, and OEM effects (e.g. Dolby Atmos/EQ on One UI) operate outside Vayu's control; Vayu cannot guarantee bit-perfect output.
- **ALAC playback**: Depends on whether the device ships a hardware/software ALAC decoder.
- **One UI background limits**: Aggressive battery optimization can kill background playback unless Vayu is set to Unrestricted (tip surfaced in Settings → Playback).
- **Unofficial lyrics provider**: NetEase Cloud Music uses an undocumented endpoint that may break at any time; `lyrics.ovh` returns plain text only.
- **Monthly stats UI wiring**: `monthly_stats_enabled` and `MonthlyStatistics` / recap preview tooling remain in the codebase, while the Stats tab focuses on the month browser and core listening/library cards (no monthly toggle is currently surfaced in Settings).
- **Unused hero variant scaffolding**: `HomeHeroVariants.kt` / `HeroVariant` (`COLLAGE` / `FULL_BLEED`) remain referenced by `HomeViewModel`, though the rendered `HomeHero` always shows the 5-cover V stage.
