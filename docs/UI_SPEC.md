# Vayu UI Specification

Android · Jetpack Compose · Material 3. Reflects shipped **1.2.0 (Cubane)** screens, components, and constants. Architecture and data contracts live in `docs/DESIGN.md`.

---

## 1. Global Chrome, Surfaces & Motion

### Design tokens

- **Typography** (`VayuTypography.kt`, Sans-Serif, `sp`): Screen title `30–32sp` (bold/semibold, `-0.05em` on tab headers), Now Playing title `24–26sp`, section heading `18–20sp`, track title `15–16sp`, artist/metadata `13–14sp`, supporting labels/badges `11.5–12sp` (tabular numerals `tnum` on times, track numbers, clocks).
- **Spacing** (`VayuSpacing.kt`, `8dp` grid): `4dp` icon gap, `8dp` compact, `12dp` standard, `16dp` component, `20dp` screen horizontal gutter, `24dp` section, `32dp` large section, `48dp` minimum touch target.
- **Shapes** (`VayuShapes.kt`): Adjustable via `CardRoundness` (`NORMAL` default / `SHARP` `4dp` / `ROUND` `~1.5×`). Default radii: small button `16dp`, small card/row `14dp`, card `24dp`, artwork/dialog/dock `28dp`, bottom/top sheet `32dp`, thumbnail `12dp`, pills/play button `CircleShape`.
- **Density & customization** (`AppearanceOptions.kt`, `VayuListDensity.kt`):
  - `list_density`: `COMFORTABLE` (track row `60dp`/`44dp` art, album pill `64dp`/`52dp`, folder `64dp`, playlist `96dp`/`80dp`) or `COMPACT` (`50dp`/`36dp`, `52dp`/`42dp`, `52dp`, `78dp`/`64dp`).
  - `cover_shape`: `ROUNDED` (default), `SQUARE`, `CIRCLE`.
  - `dock_labels`: `ALWAYS` (default), `SELECTED_ONLY`, `NONE`.
  - `progress_bar_style`: `STRAIGHT` (default) or `WAVY` (draw-phase sine wave while playing and visible).
  - `lyrics_text_size`: `SMALL` (`0.85×`), `MEDIUM` (`1.0×` default), `LARGE` (`1.2×`), `EXTRA_LARGE` (`1.4×`).
  - `show_format_badge`: default `ON`.

### Light / Dark / AMOLED base tokens (`VayuColors.kt`)

| Token | Light (fallback) | Dark (fallback) | AMOLED override (Dark only) |
| --- | --- | --- | --- |
| `background` | `#F5F1EA` | `#171513` | `#000000` |
| `primarySurface` | `#FFF9F2` | `#27211E` | `#0E0E0E` |
| `secondarySurface` | `#EAE3D9` | `#302B27` | `#141414` |
| `primaryText` | `#29201B` | `#F5F1EA` | unchanged |
| `secondaryText` | `#665449` | `#CFC1B5` | unchanged |
| `accent` | `#A77C61` | `#C69A7D` | unchanged |
| `accentText` | `#744E3A` | `#E2B69A` | unchanged |
| `divider` / `border` | `#DFD0C4` | `#4A3B32` | `#222222` / `#242424` |

### Surface styles & Glass constants (`VayuGlass.kt`, `VayuGlassSpec`)

Two surface styles: **`Glass`** (default, translucent with diagonal white sheen `#FFFFFF22 → #FFFFFF08 → #FFFFFF16`, 1 px rim, `#FFFFFF28` inner top highlight, and optional `vayuBackdropBlur` on floating pills) and **`Flat`** (fully opaque fills from active surface roles or AMOLED dark greys, zero translucency/sheen/glow, hairline border where needed, disables decorative top cover gradients on Home/tabs/details).

| Constant | Value | Used for |
| --- | --- | --- |
| `PILL_BLUR_RADIUS` | `12.dp` | Region-scoped backdrop blur behind Glass floating pills, dock, and mini player |
| `TOP_PILL_SCROLL_THRESHOLD_DP` | `48.dp` | Scroll distance interpolating top floating pills from rest alpha to scrolled alpha |
| `TOP_PILL_REST_DARK_GLASS_ALPHA` / `LIGHT` / `AMOLED` | `0.95f` / `0.95f` / `0.95f` | Firmer tint on top floating pills at rest (`scrollOffsetPx <= 0`) |
| `DARK_PILL_GLASS_ALPHA` | `0.94f` | Bottom dock, mini player, and scrolled top pills (Dark) |
| `LIGHT_PILL_GLASS_ALPHA` | `0.88f` | Bottom dock, mini player, and scrolled top pills (Light) |
| `AMOLED_PILL_GLASS_ALPHA` | `0.82f` | Pure-black (`Color.Black`) Glass pills & bars in AMOLED Dark mode |
| `SHEET_DIALOG_VEIL_ALPHA` | `0.90f` | Modal bottom/top sheets and dialogs |
| `DYNAMIC_LIGHT_VEIL_ALPHA` | `0.55f` | White veil over dynamic light palettes |
| `OverlayScrimColor` | `#A0000000` | Backdrop scrim behind sheets and dialogs |

- **Navigation dock & rail** (`VayuNavigationDock.kt`, `VayuNavigationRail.kt`): Up to 6 tabs in fixed order — `Home`, `Tracks` (both always visible), `Albums`, `Artists` (default OFF), `Stats`, `Playlists`. Compact widths show a floating pill dock (`48×28dp` indicator pill, `20dp` icons, `14sp` labels, horizontal finger-scrub selection with `64dp` vertical cancel threshold); Medium/Expanded widths switch to a navigation rail.
- **Mini player** (`MiniPlayer.kt`): Floating Glass pill stacked `8dp` above the dock (hidden when nothing is loaded), `64dp` min height, `44dp` thumbnail (`12dp` radius), title/artist, optional Jump-to-current icon, Play/Pause, Next, and `3dp` bottom progress line (`6dp` when WAVY). Tap or swipe up (`72px`) opens Now Playing; swipe left/right (`96px`) skips track.
- **Content under pills & edge fades**: Scrolling content runs behind the status bar, top floating pills, mini player, and bottom dock (`VayuAppScaffold` provides live `VayuDockOverlayMetrics` clearance padding). Shared `Modifier.verticalEdgeFade` (`VERTICAL_EDGE_FADE_HEIGHT = 24.dp`) lives in `VerticalEdgeFade.kt` (note: library tabs currently pass `enableTopFade = false, enableBottomFade = false`, while `LyricsScreen` applies `lyricsVerticalEdgeFade`).
- **Status bar handling**: Edge-to-edge enabled in `MainActivity`. Light/dark system bar icons follow `targetColors.isLight`; `VayuAlwaysDarkScope` forces light icons on Now Playing, Lyrics, Focus, and Bedside and restores them on exit.
- **Transitions & shared elements** (`VayuNavigationTransitions.kt`): Tab switching slides horizontally (`TAB_SWITCH_DURATION_MS = 280 ms`, `25%` width offset) with fade — there is no `HorizontalPager` swipe between tabs. Detail screens use slide + fade or flying shared-element cover bounds (`sharedCoverBounds`, keyed by `cover:now_playing`, `cover:album:<id>`, `cover:artist:<id>`, `cover:playlist:<id>`, `cover:smart_playlist:<id>`). `shouldEnableTabSharedElement` prevents duplicate shared-element keys when two tabs are simultaneously composed.

### Motion constants (`VayuMotion.kt`)

| Constant | Value | Usage |
| --- | --- | --- |
| `SPRING_STIFFNESS` / `SPRING_DAMPING_RATIO` | `280f` / `0.84f` | Shared view, sheet, indicator, and placement spring |
| `QUICK_PRESS_STIFFNESS` / `QUICK_PRESS_DAMPING_RATIO` | `900f` / `0.88f` | Snappy toggles and quick-press feedback |
| `PRESS_SCALE` / `PRESS_IN_DURATION_MS` | `0.96f` / `105 ms` | Tactile press shrink |
| `SHORT_FADE_MS` / `MEDIUM_FADE_MS` / `SHEET_EXIT_MS` | `150` / `250` / `160 ms` | Crossfades, sheet/dialog enter & exit |
| `PALETTE_TRANSITION_DURATION_MS` | `420 ms` | OKLab track-change palette & gradient crossfade |
| `MODE_TRANSITION_DURATION_MS` | `240 ms` | OKLab theme/surface toggle crossfade |
| `NAV_INDICATOR_TRANSITION_MS` | `200 ms` | Active dock indicator timing |

- **Reduce motion**: Follows the system animator setting (`!ValueAnimator.areAnimatorsEnabled() || ANIMATOR_DURATION_SCALE == 0f`), refreshed on `ON_RESUME`. No in-app toggle. Collapses springs/tweens to `snap()` or instant/fade-only transitions and scales visualizer amplitude down while removing pulses/trails.

---

## 2. Home (`HomeScreen.kt`, `HomeHero.kt`, `HomeHeroSelection.kt`)

- **Top bar**: Left `40dp` rounded (`9dp`) `ic_logo_tile` badge; right `48dp` touch target (`40dp` circle) Settings button (`#000000` at `40%` dark / `#FFFFFF` at `65%` light, 1 dp border).
- **Hero (`HomeHero`)**: Rounded bottom corners (`24dp`), `18dp` shadow, 1 dp bottom border.
  - **Backdrop**: Precomputed blurred artwork (`BlurredCoverStrength.MEDIUM`) scaled `1.05×` at `75%` alpha with `500 ms` crossfade, under top wash + bottom readability scrims (Dark: top `50%→20%` black, bottom `0%→75%` black; Light: top `55%→25%` white, bottom `0%→80%` white).
  - **Five-cover V stage (`256dp` height, `16dp` side padding)**:

| Slot | Size | Corner radius | Position | Highlight ring |
| --- | --- | --- | --- | --- |
| `TOP_LEFT` | `64dp` | `12dp` | `x = 0dp, y = 0dp` | `2dp` `colors.accent` (default `1dp` border) |
| `TOP_RIGHT` | `64dp` | `12dp` | `x = end, y = 0dp` | same |
| `MID_LEFT` | `72dp` | `12dp` | `x = 60dp, y = 72dp` | same |
| `MID_RIGHT` | `72dp` | `12dp` | `x = end - 60dp, y = 72dp` | same |
| `APEX` | `96dp` | `16dp` | bottom-center (`zIndex = 20f`) | same |

  - **Rotation & tap**: `HERO_BATCH_INTERVAL_MS = 90_000L` (90 s new 5-track batch, excluding current/last track); `HERO_HIGHLIGHT_INTERVAL_MS = 20_000L` (20 s highlight cycle `APEX → MID_LEFT → MID_RIGHT → TOP_LEFT → TOP_RIGHT`, static under Reduce motion). `400 ms` cover crossfade. Tapping a cover plays it via `playOrInsertNext` (keeps the queue) and replaces only that slot without resetting the 90 s timer.
  - **Play-random triangle**: Centered `52dp` glyph (`56dp` touch target, `bottom = 112dp`, `zIndex = 30f`, `0.85f` alpha). Visible and interactive only when at least one V-stage track is drawn **and** playback is not currently playing (`isHeroPlayTriangleVisible`). Fades over `300 ms`.
  - **Title pill**: Highlighted slot title (`14sp`) above a Glass pill (`28dp` radius, min `180dp`, max `90%` width) for the current/last track title (`24sp` bold, max 2 lines). An invisible reservation prevents height shifts; when playing, an inner `NOW PLAYING` pill with `6dp` dot expands in over `300 ms`.
  - **Scroll flatten & fade** (`HeroScrollMotion`, collapse distance `220dp`): `p ∈ [0, 0.6]` linearly flattens covers vertically onto the apex centre line; `p ∈ [0.4, 1.0]` cubic ease-out scales `1.0 → 0.7` and fades alpha `1.0 → 0.0` (triangle hides by `p = 0.5`; covers disable clicks below `0.2` alpha).
- **Sections** (reorderable/hideable via `HomeLayoutConfig` except `HERO`):
  - Quick actions row: `Shuffle all` (highlighted), `Favorites · N`, `History`.
  - **Recently added**: Horizontal snapping shelf of track covers (`useSeeAllIcon = true` renders the **☰** `VayuIcons.Menu` button, not a text link).
  - **On repeat**: 3 compact track rows with the **☰** `VayuIcons.Menu` button.
  - **Recently played**: Horizontal mini-card carousel + track rows, with a `History` text button.

---

## 3. Library Screens

### Collapsing header & floating pill row (Tracks, Albums, Artists, Playlists)

- Header (`32sp` bold title, `14sp` count subtitle, `76dp` min height) tracks list scroll **1:1** via `CollapsingHeaderState` + non-consuming `NestedScrollConnection`, clipping cleanly out of view when scrolling down and returning immediately on upward scroll.
- `FloatingPillsRow` (`16dp` side padding, `8dp` gap) has **no background strip, scrim, or blur behind it**. Each pill renders its own Glass surface (`PILL_BLUR_RADIUS = 12.dp`) whose tint firms up at the top (`0.95f` rest → `0.94f`/`0.88f`/`0.82f` scrolled).

### Screen specifics

- **Tracks (`TracksScreen.kt`)**: Floating pills: `Shuffle`, `Sort`, `Folders` (pushes `FoldersScreen`), and `Search` (expands inline pill). Rows (`TrackRow`): thumbnail, bold title (`accentText` when active), artist, optional format/hi-res pill badge, trailing `⋮` (or checkbox in multi-select). **`showDuration = false` — no song length is shown on Tracks rows.** Alphabet scroll strip on the right when available. Long-press enters multi-select (Play, Play next, Add to queue, Add to playlist, Favorite, Delete).
- **Albums (`AlbumsScreen.kt`)**: Adaptive `LibraryCardGrid` (2 columns on compact phones), floating `Sort` pill. Shared-element cover bounds transition into `AlbumDetailScreen` (hero cover, `ALBUM` pill, Play all / Shuffle, track-numbered rows, artist link, Sort menu).
- **Artists (`ArtistsScreen.kt`, optional tab, default OFF)**: Adaptive `LibraryCardGrid` with alphabet scroll strip, subtitle `"N albums · N songs"`. Shared-element transition into `ArtistDetailScreen` (hero cover, Albums shelf, Tracks list with multi-select and Jump-to-current).
- **Folders (`FoldersScreen.kt`, pushed page from Tracks/Settings)**: `FolderRow` full-width `32dp` pills with name, count, chevron. `FolderDetailScreen` shows subfolders and tracks with Play all, Shuffle, sort, and in-folder search.
- **Playlists (`PlaylistsScreen.kt`)**: Floating `New playlist` pill. Expandable `SmartListsPill` plus user playlists (pinned-first by `pinnedAt` desc, pin icon). Each card shows artwork/collage, name, count, **`Shuffle` round button** alongside Play, `⋮` menu (Pin/Unpin, Edit, Delete), and an **active playing playlist highlight** (`isPlaylistCardActive` with animated `PlaylistEqualizerIndicator`, hidden under Reduce motion). `PlaylistDetailScreen` shows `DetailHero`, 3-card info block (Songs / Length / Size), Play/Shuffle, drag-to-reorder mode, and Undo snackbar on remove.

---

## 4. Stats (`StatisticsScreen.kt`)

- **Header**: `"Stats"` title (no recap button).
- **Month browser (`MonthBrowserBar`)**: `ChevronLeft`, month label (or **`All time`** when `selectedMonth == null`), `ChevronRight`, and toggleable **`All time`** chip. Crossfades content over `150 ms`.
- **Sub-tabs** (`VayuSegmentedSelector`):
  - **Listening**: `ListeningStreaksCard`, `MonthlyHeatmapCard`, `PeakListeningHoursCard`, `SkipRateCard`, `ForgottenGemsCard`, `TopRotationCard` (metric + range selectors). Shows a subtle notice when history recording is off or a month has no sessions.
  - **Library**: `FootprintCard`, `PlaylistsStatsCard` (collapsed to `PLAYLIST_STATS_COLLAPSED_LIMIT = 5` rows with **`Show all (N)`** / `Show less` toggle; tapping a row opens the playlist), `AudioQualityCard` (lossless donut chart), `MusicalErasCard`, `LengthExtremesCard`, `StorageHeavyweightsCard`, `AddedThisMonthCard`.
- **Song postcard button**: `SongPostcardIconButton` (`40dp` min target) sits on song rows in `LengthExtremesCard`, `SkipRateCard`, `ForgottenGemsCard`, and `TopRotationCard`, opening `SongPostcardSheet`.

---

## 5. Now Playing (`NowPlayingScreen.kt`)

- Always dark (`VayuAlwaysDarkScope`). Adaptive layout: Portrait, `TWO_PANE_LANDSCAPE`, or `TWO_PANE_EXPANDED`. Background options (`NowPlayingBackground`): `COVER_FILL` (precomputed blurred cover), `GRADIENT_MESH` (`VayuMeshBackground`), or `PLAIN_BLACK`.
- **Top bar**: Collapse chevron (left), **source playlist label** (`NowPlayingSourcePlaylistLabel` with playlist icon, shown whenever `sourcePlaylistId != null` and name is non-blank; tapping opens the playlist), and `⋮` options button (right, dot badge when speed/pitch modified).
- **Artwork**: `24dp` rounded (respects `cover_shape`), max `310dp` (compact/landscape) or `420dp` (expanded), `180 ms` crossfade, double-tap left/right flashes and skips `±10 s`, swipe down (`120px`) collapses. When visualizer mode is active, crossfades (`300 ms`) to `BlurredCoverStrength.MEDIUM` + `25%` black dim + `CoverVisualizerOverlay`.
- **Metadata, seek bar & controls**: Title (`24sp` bold), artist, clickable codec tag pill (`AudioInfoSheet`). Favourite button (`#FF4D8D` pink burst with 6 floating hearts over `600 ms`, colour-only under Reduce motion). `PlayerSeekBar` (`STRAIGHT` or `WAVY`) with elapsed/remaining tabular times. Transport row (`Previous`, morphing `Play/Pause`, `Next`) with optional full-screen draw-phase ripple.
- **Bottom capsule dock (`DockPanelHost`)**: `Lyrics` preview/expand, `Queue`, and `Modes` (`ModesPanel`: `Focus`, `Bedside`, `Visualizer` On/Off, `Sleep timer`, and split `Repeat` / `Shuffle` row).
- **`⋮` menu (`NowPlayingOptionsSheet`, `VayuTopSheet`)**:
  - `Speed & pitch` sliders + `Reset`
  - `Add to playlist`, `Add to queue`, `Go to album`, `Go to artist`, `Share file`, **`Song postcard`**, `Track information`
  - `Equalizer`, `Playback settings`
  - `Delete from device` (destructive)
- **Queue (`QueueScreen.kt`)**: Collapsible `Previously played`, highlighted `Currently playing`, and `Up next`. Shows `"Shuffle on"` + `"Reshuffle"` button when shuffle is active (lists real shuffled order, drag-reorder disabled while shuffled). Supports tap-to-play, drag handle reorder (when unshuffled), remove, multi-select, Save queue as playlist, Clear queue, and Jump-to-current.

---

## 6. Lyrics (`LyricsScreen.kt`) & Modes

- **Full-screen Lyrics**: Always-dark backdrop matching `NowPlayingBackground`. Top bar: Back circle, centred title/artist, Share (enters selection mode when selectable lines exist), and `⋮` menu (`Retry lookup`, `Choose another result`, `Import .lrc file`, `Paste lyrics`).
- **Line anchor & styles**: Both `FANCY` (default: active `28sp` bold, inactive scaled to `19sp`, `36sp` line height, radius `3`, distance alpha `1.0 / 0.70 / 0.45 / 0.22 / 0`) and `CLASSIC` anchor the active line at **`CURRENT_LINE_ANCHOR_FRACTION = 0.38f`** of viewport height (`450 ms` scroll animation; instant if jump `> 8` items or Reduce motion). Text scales by `LyricsTextSize`. Tapping a synced line seeks. User scrolling enters browse mode with a `Jump to current` pill and auto-returns after **`FANCY_LYRICS_BROWSE_TIMEOUT_MS = 4_000L`** (4 s).
- **Timing nudge**: Small round `Stopwatch` button (`"Lyrics timing"`) right-aligned directly above the bottom playback pill on synced lyrics only; opens `LyricsTimingNudgeSheet` (`−0.1 s` / `+0.1 s` / `Reset`, hold to repeat).
- **Bottom floating pill**: Houses the draggable `NowPlayingFlatSeekBar` (`8dp` drag height, seek hold up to `1_000 ms` / `500 ms` match tolerance) and transport controls.
- **Selection mode & lyric card**: Triggered by top Share icon or long-pressing a selectable line. Replaces bottom pill with count (`N of 4 selected`), Cancel, and Share. Caps at `MAX_SELECTED_LYRIC_LINES = 4`.
- **Focus mode (`FocusModeScreen.kt`)**: Distraction-free player with minute-boundary clock, battery indicator, optional stopwatch bar, cover (max `344dp` / `420dp`), compact seek bar & transport, and bottom toggle pills for mutually exclusive cover overlays: **`Lyrics`** (synced auto-return timeout **`FOCUS_LYRICS_BROWSE_TIMEOUT_MS = 3_000L`**, anchor **`0.5f`**) and **`Visualizer`**.

---

## 7. Bedside, Settings, Widgets & Overlays

- **Bedside (`BedsideScreen.kt`)**: Pure `#000000` OLED screen, no artwork tint, in-app window brightness (`LOW` / `VERY_LOW`, no `WRITE_SETTINGS`), minute-boundary clock (`56sp` regular `tnum`) + battery + sleep timer label, minute-interval burn-in shift reserved inside system insets, track title/artist, progress bar, and transport. Controls fade dim after timeout; while dim (and no accessibility service is active), first tap wakes and double-tap within `BEDSIDE_DOUBLE_TAP_WINDOW_MS = 400L` activates.
- **Settings (`SettingsScreen.kt`)**: Searchable two-level collapsible pills (`About` stays always expanded; other sections start collapsed):
  - **Appearance**: `Colours & surfaces` (`Colour theme` picker with **`Wallpaper`** and **`Classic`** only, Theme mode `System`/`Light`/`Dark`, `AMOLED black`, `Surface style` `Glass`/`Flat`, Now Playing background, Cover gradient toggle & strength), `Layout & covers` (density, roundness, cover shape, format badge, dock labels, progress bar style, lyrics text size, Home layout editor), `Tabs`.
  - **Playback**: `Sound` (ReplayGain, Skip silence, Equalizer), `Queue & resume` (Auto-resume on headphones/BT, Resume playback, Playback settings sheet, Saved queue), `Timer, Bedside & Focus`, `Device & notifications` (battery Unrestricted tip, notification permission, monthly recap notification).
  - **Library**: `Folders & scope`, `Scanning & backup`.
  - **Lyrics**: Lyrics style (`Fancy`/`Classic`), All files access toggle, Lyrics sources sheet (enable + reorder), network privacy note.
  - **Listening history**: Record toggle, counted play count, Clear history.
  - **Danger zone**: `Library & cache` (Rebuild, Restore defaults, Clear queue/artwork/lyrics cache), `Experimental` (monthly/yearly recap previews).
  - **About**: `Vayu`, `1.2.0 · FLAC, MP3, M4A, OGG, OPUS, WAV`, nickname **`Cubane`**, GitHub link, Open-source licences, Lyrics sources note, Copy diagnostic info, Show intro again.
- **Home screen widgets** (Jetpack Glance, `widget/`, `res/xml/vayu*_widget_info.xml`):

| Widget | Receiver / Size | Modes & visuals | Tap behaviour |
| --- | --- | --- | --- |
| **Vayu** | `VayuWidgetReceiver`, default `5×2`, resizable down to `3×1` (`180×56dp`) | `FULL` (`height >= 90dp`): `28dp`-rounded blurred cover bg, 1 dp border, bordered cover (`CoverShape`), title, artist · album (hidden `< 250dp` width), `4dp` progress bar + times (`>= 102dp`), spread controls (Previous hidden `< 210dp`). `STRIP` (`< 90dp`): pill corner `height / 2`, darker blurred cover, circular thumb, title/artist, compact right controls. | Cover/title opens Now Playing (`EXTRA_OPEN_NOW_PLAYING`); transport runs `ActionCallback` via `MediaController`. |
| **Vayu cover** | `VayuCoverWidgetReceiver`, fixed `2×2` (`110×110dp`, non-resizable) | Playing: shape-masked cover + baked radial scrim + cached `PathMeasure` progress ring (max `300px`), nudged dark-circle side controls + accent Play/Pause, bottom-centred title/artist sized to inscribed square. Idle: `28dp` `#141318` (or `#000000` AMOLED) card, `ic_logo_tile`, `"Nothing playing"`, `"Resume last"` pill. | Cover opens Now Playing; Play/Resume restores saved queue or last track (shuffle-all fallback). Progress ticks every `5 s` while playing with screen on. |

- **Sheets & dialogs** (`ui/components/`): `VayuSheet` (`32dp` top corners, `36×4dp` handle, max `87%` height / `640dp` width), `VayuTopSheet` (`32dp` bottom corners, swipe-up/predictive-back dismiss), `VayuDialog` (`28dp` radius, max `~400dp` width). Instances: `TrackOptionsSheet`, `BasicTrackInfoSheet`, `AudioInfoSheet`, `PlaylistSheets`, `SortAndFilterSheets`, `FolderPickerSheet`, `SleepTimerSheet`, `EqualizerSheet`, `PlaybackSettingsSheet`, `LyricsToolsSheets`, `SongPostcardSheet`, `DeleteTracksDialog`, `SquareCropDialog`.

---

## 8. Share Cards

All share cards render via `ShareCardRenderer` (off main thread, cached under `cacheDir/share_cards`, pruned to max 5 files / 24 h, shared as PNG via `FileProvider`).

| Card | Size (px) | Source & layout |
| --- | --- | --- |
| **Lyric card** | `1080 × 1080` | `LyricCard.kt`. Blurred cover background + `~55%` black scrim (or darkened accent gradient fallback), `8px` vertical accent bar beside auto-sized serif lyrics (1–4 lines, `36–64px`), footer with title, artist, and Vayu mark. |
| **Song postcard** | `1080 × 1350` | `SongPostcard.kt`. Dark background with accent radial glow, warm paper rounded card (`#F6EFE2`, `36px` radius), top-left square cover (`240px`), top-right perforated postage stamp (`132px`), italic serif greeting, title/artist, dashed divider, auto-fit stat rows (First played, Latest play, Total plays, Obsession, Longest repeat, Longest streak), footnote + `"Vayu"` mark. |
