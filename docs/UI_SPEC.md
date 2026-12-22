\# Vayu UI Spec (from the Figma design study "Vayu in glass.")



Android, Material 3, Jetpack Compose. Frame 412 x 892 dp. Values are exact. Section numbers match the original full spec. Omitted here: studio wrapper page, sample data, 390x844 layout.



Precedence: Section 19 (cover color pipeline) overrides sections 8 and 12.1. Prototype-only items that are NOT built: fake status bar, gesture-bar pill, "200% text" state dropdown, sample tracks.



\## 1. What this is

A local music player with a warm, quiet "liquid glass" look. The whole UI is tinted by the current song's cover art. By default the base colour theme uses Material You wallpaper colours (`color_theme = WALLPAPER`), with choices for Classic warm cream/brown (`CLASSIC`) and six accent swatches (`ACCENT_BLUE`, `ACCENT_GREEN`, `ACCENT_PURPLE`, `ACCENT_RED`, `ACCENT_ORANGE`, `ACCENT_TEAL`), plus an optional `tint_covers_with_theme` switch so Home and Now Playing glows use wallpaper colours instead of the cover's. Setting "Dynamic artwork" (default ON) tints from the cover; OFF uses the chosen colour theme's base tokens.



\## 3. Brand mark / app icon

64x64 rounded square, radius 18, fill #30221C. One cream stroke (#F5E6D7, 5px, round caps/joins) forms a "V" like a sound-wave: short horizontal tick upper-left (x15 to x20, y22), curves down into a V bottoming near x35/y42, rises to a high peak at right (x46, y21). Small copper dot (#C69A7D, radius 3) at lower right (x48, y42). Used as launcher icon and Home header logo (44px).



\## 4. Design tokens

Typography: Roboto 400/500/600/700. Base 16/1.35. Scale (sp): 32/40 screen titles, 24/32 player title, 20/28 section titles, 16/24 body, 14/20 supporting, 12/16 badges. Screen titles bold, letter-spacing -0.05em. Eyebrow labels tiny bold uppercase \~0.16em tracking.



Light theme: Background #F5F1EA; Text #29201B; Muted #665449; Accent #A77C61 (decorative fills, progress, play button); Accent text #744E3A (6.45:1, AA); Surface #FFF9F2; Line #DFD0C4; Selected #E9D7C7; Rim #FFFBF4.

Dark theme: Background #171513; Text #F5F1EA; Muted #CFC1B5; Accent #C69A7D; Accent text #E2B69A; Surface #27211E; Line #4A3B32; Selected #4B362D; Rim #FFF5E3.

OLED (Bedside only): Background #000000; text #E0D7CF; muted #B8AAA0; surface #171513; line #36302C. No artwork tint.

AMOLED black mode (`amoled_black` ON in Dark theme): pure `#000000` window/screen backgrounds and status/nav bar areas on top of whichever colour theme is active, with cover gradients and fades still drawn on top of the black base (except when Flat surface style is active). Cards, sheets, dialogs, menus, dock, and mini-player use central neutral dark greys (`#0A0A0A`–`#181818`). Now Playing and Lyrics keep `now_playing_background`. No effect in Light theme.



Hero/overlay: hero base #211710, cream text #FFF8EC, "Play now" button #F9EDDF with text #39271C.



Shapes: full pill (999) for buttons, 48dp icon buttons, search field, settings rows, switches, chips, nav bar, mini player, banners, album list rows. 32dp: bottom sheets (top corners), full-size player/detail cover, lyrics dock. 24-28dp: playlist tiles (24), centered Now Playing cover (24), cover mosaic tiles (26), shelf cards (26), center dialog (28). 12-14dp: track-row thumbnails (12), track rows (14), mini-player thumbnail (12).

Spacing: 8dp grid, 20dp screen gutters, minimum 48dp touch targets.

Icons: custom line icons on 24x24 grid, 1.5px stroke, round caps/joins, currentColor. Filled glyphs for Play, Next, Previous, Rewind, Forward, Favorite. Pause = two thick bars. More = three vertical dots.



\## 7. Global structure and glass

Top to bottom: atmosphere background; header (min 76dp, 20dp padding, optional round Back button, title bold 32sp, optional trailing icon button); scrolling content (20dp side padding); dock (non-player screens, 12dp side padding): mini player stacked above navigation bar; sheet overlay (dark scrim + bottom sheet).



Glass material (mini player, nav bar, bottom sheets, lyrics dock, player-header buttons):

\- Fill: diagonal white sheen gradient (#FFFFFF22 to #FFFFFF08 to #FFFFFF16) over a veil of surface at 73% (dark veil #181416B8).

\- Border: 1px gradient rim, bright top-left (#FFFFFF66) fading to #FFFFFF10, slightly brighter bottom-right (#FFFFFF30). On dark/immersive: rgb(255 255 255 / 15%).

\- Inner top highlight: inset 0 1px #FFFFFF28.

\- Backdrop blur 48px, saturate 145%.

Cards (hero, album, playlist tile, player art) get a soft colored shadow: 0 12px 50px -16px at 42% of the current wash/accent color.

Surface styles (`surface_style`, default Glass; legacy stored `classic`/`wallpaper` migrate to `GLASS`/`FLAT`, distinct from the "Wallpaper colours" colour source):
\- Glass: translucent frosted fills, subtle glass rim and highlight sheen, and soft ambient glow on floating surfaces.
\- Flat: fully opaque solid fills from the active theme's surface container roles (or central AMOLED dark greys when AMOLED is active), zero translucency, no sheen/highlight gradient, no shadow or glow, and hairline outlines where needed so controls do not vanish into the background. Flat also disables decorative cover gradients, fades, and haze on Home, tabs, and detail pages without altering stored `cover_gradient_enabled` or `cover_gradient_strength`. Now Playing and Lyrics retain their `now_playing_background` setting; only controls/overlays on top become Flat.

Appearance options (Settings -> Appearance):
\- `list_density` (`COMFORTABLE` default / `COMPACT`): tightens list row heights, vertical padding, and thumbnails by ~15-20% while keeping 48dp touch targets.
\- `card_roundness` (`NORMAL` default / `SHARP` 4dp / `ROUND` ~1.5x): adjusts corner radii of cards, grid cards, stat cards, sheets, dialogs, and menus (pills, round buttons, dock, and mini player keep their shapes).
\- `cover_shape` (`ROUNDED` default / `SQUARE` / `CIRCLE`): applies to track-row thumbnails and album, artist, and playlist rows/cards while leaving player headers, Home hero, and Artist header unchanged.
\- `dock_labels` (`ALWAYS` default / `SELECTED_ONLY` / `NONE`): controls bottom navigation label visibility while keeping 48dp touch targets and measured dock height.
\- `progress_bar_style` (`STRAIGHT` default / `WAVY`): switches Now Playing, Focus, Bedside, and mini-player progress lines to a sine-wave played segment (animated in draw phase only while playing, visible, and Reduce motion off).
\- `lyrics_text_size` (`SMALL` 0.85x / `MEDIUM` 1.0x default / `LARGE` 1.2x / `EXTRA_LARGE` 1.4x): scales lyric text and line height on Lyrics with wrapping preserved.
\- `show_format_badge` (default ON): toggles the format/bit-depth badge on shared track rows.
\- Now Playing favourite button fills fixed `#FF4D8D` pink, pops on quick press spring when favourited by tap, emits 5-6 fading floating hearts over 600ms (color-only under Reduce motion), and announces `"Added to favourites"` / `"Removed from favourites"`.



\## 8. Dynamic artwork atmosphere (overridden by 19 where overlapping)

Full-bleed background layer behind all content.

Light mode, library screens: soft colored wash that fades to cream by the lower third.

Dark mode / Now Playing: 35% black overlay + four corner radial gradients (mesh) + film grain at 3%.

On Now Playing the fade veil starts higher so color is more visible.

Dynamic OFF: neutral Default theme, no mesh. Bedside: pure black.



\## 9. Screens

Navigation: up to 6 bottom tabs in fixed order (Home, Tracks, Albums, Artists, Stats, Playlists). Home and Tracks are always shown; Albums, Artists (default OFF), Stats, and Playlists can be toggled in Settings -> Appearance -> Tabs. Settings from the Home header. Now Playing from mini player or hero "Play now".



9.1 Home: header floats over hero (logo 44px left; settings icon button right, dark circle #201814 with cream icon). Hero 430dp tall, full-bleed, tilted 3x3 collage of the current cover (26dp tiles, 12dp gaps, rotated -16deg), vertical dark gradient (#130F12A6 top to #130F12E8 near text, melting into background). Hero text bottom-left: eyebrow "CONTINUE LISTENING", song title (32-44sp bold, -0.065em, cream), artist 14sp, "Play now" pill (48dp). Sections: "Recently added" with "See all" (goes to Albums), horizontal snap shelf of album covers (\~39% screen width, min 112dp, 21dp radius, title bold, artist muted, no card background); "On repeat" with "See all" (goes to Tracks) then 3 track rows.

9.2 Tracks: header 110dp bottom-aligned, title "All songs", subtitle "On device - N tracks", More button. Tool row: "Play"/"Pause" pill (selected fill, bold), circular Sort and Filters buttons (Filters highlighted when a filter is on). Search pill (surface fill, 1px border, magnifier, placeholder "Find a song by title or artist", X when text). Active filters banner pill e.g. "Lossless - Favorites \[Clear]". Track row (60dp min, 14dp radius): 44dp cover (12dp radius), title bold 16sp ellipsis, artist 14sp muted, optional format badge (e.g. `FLAC 24-bit`, `FLAC`, `MP3`, `M4A`; accent color for lossless hi-res `>16-bit` or `>48 kHz`), duration (tabular numbers, muted), trailing 48dp button (More; pause/play on current; check in selection mode). Active/selected row: selected fill with glass tint; playing title uses accent text. Selection mode (Tracks, Albums, Playlists, Smart lists, Artist detail): top selection bar replaces header with Close, "N selected", "Select all", and bottom selection bar with Play, Play next, Add to queue, Add to playlist, Favorite, Remove from playlist (user playlists only, with Undo), and Delete from device. Empty search: music-note icon, "No matching tracks", "Try another search or clear your filters."

9.3 Albums: single-column list of pill rows (glass-tinted, 64dp min): 52dp circular cover, title bold 16sp, artist muted. Tap opens Album detail.

9.3b Artists (optional tab, default OFF): single-column list of pill rows (64dp min, 52dp circular cover, artist name, "N albums · N songs", alphabet scroll strip), sorted alphabetically via `AlphabeticalSort`. Tapping opens Artist detail (hero cover, Play/Shuffle, Albums shelf, Tracks list with Jump to current).

9.4 Folders: full-width pill rows (surface fill, 1px line border, title + muted subtitle, chevron).

9.5 Playlists: 2-column grid of tiles (112dp min, 24dp radius, 1px border, diagonal gradient from 55% wash/surface mix to surface). Name + count label top-left (max 70% width); two small rotated cover thumbnails (48dp, 12dp radius, -16deg and +9deg) overlapping bottom-right. User playlists can be pinned (`Pin to top` / `Unpin` in ⋮ menu, ordered pinned-first by `pinnedAt` descending with a pin icon).

9.6 Album / Playlist detail: round Back + title. Hero 275dp min full-bleed: cover fills background, gradient from near-opaque #211710 bottom to transparent top. Outlined pill label ALBUM or PLAYLIST (#211710DF, faint cream border), title bold up to 44sp, artist. Playlist and Smart list detail pages show an equal-width three-card info block (Songs, Length, Size) that reflows cleanly without blank spaces at narrow widths. User playlist rows use the ⋮ menu ("Remove from this playlist" with Undo snackbar) instead of per-row X buttons. Track rows below.

9.13b Track details sheet: scrollable modal bottom sheet of full-width stacked cards (File with Copy path, Audio with Hi-res tag and "Scanning…" while unchecked, Tags omitting empty rows, Library with date added, counted plays, last played, favourite, and playlist count).

9.7 Now Playing (immersive): canvas #0A0A0C, white text, mesh background + grain. Top drag-dismiss handle (96x6 pill, 1px white 27% border). Cover centered up to 310dp, 24dp radius, shadow 0 18px 58px -12px #0A0A0CBB, scale-in on song change. Title row: title 24sp bold (right-edge fade if long) + outlined codec tag (FLAC/OPUS, 6dp radius, 1px border, 12sp); artist below in #DED9D7. Right: two 48dp frosted circle buttons (#FFFFFF1F fill, 15% white border): Favorite (solid + accent when on) and Playback options (chevron up). Scrubber: 5dp rail (#FFFFFF38), filled part in accent, 12dp white thumb; times row below (tabular, #DED9D7). Transport (evenly spaced): Rewind 10s, big Play/Pause, Forward 10s, 64dp buttons with 49dp glyphs, white, no filled circle. Lyrics dock pinned at bottom: glass capsule (32dp radius, #FFFFFF1F fading, 1px #FFFFFF35 border). Collapsed: action row only. Expanded: header "Synced lyrics" + Expand icon, then current line (sung words white, upcoming dimmer). Action row: Lyrics, Queue, Modes (icon + label). Active toggle color = accent.

9.8 Lyrics fullscreen: glass-pill Close, eyebrow "LYRICS", glass-pill More. Body: muted line "Title - Synced lyrics", lines at 24sp left-aligned and tappable (tap seeks); current line bold full-contrast, others muted.

9.9 Lyrics not found: music-note icon, "Lyrics not found", "No lyrics were found in the configured sources."

9.10 Focus: Close, minute-boundary clock + lifecycle-aware battery indicator (icon + percentage, charging bolt, error tint below 15% unplugged), Stopwatch toggle. Large cover (up to 344dp, 24dp radius) with a single-slot `FocusOverlay` (`NONE` / `LYRICS` toggled by the bottom Lyrics pill, rendering the cached blurred cover + contrast scrim + synced/plain lyrics). Uses compact shared Now Playing seek bar (`progress_bar_style`) and transport row (Previous, Play/Pause with icon morph, Next), deeper quick-press spring (0.90 scale), and a draw-phase full-screen circular ripple on transport press (disabled under Reduce motion).

9.11 Bedside: true black #000, no atmosphere. Header: Close, Moon button (sleep timer). Center: huge clock (56sp regular), "Sleep - 30 min" muted, title bold, artist, progress line, and always-visible transport (Previous, Play/Pause, Next). Controls fade to a dim state after timeout; while dim (and no accessibility service is active), single tap wakes only and double tap (~300 ms) activates; while awake or with accessibility enabled, single tap activates immediately. Transport actions trigger the same full-screen draw-phase ripple and 0.90 quick-press spring (unless Reduce motion is on).

9.12 Settings: Back + "Settings". Main collapsible pills (both main and nested sub-pills start collapsed on entry; `About` stays always expanded; `Experimental` stays inside `Danger zone`), grouping dense sections into two-level collapsible sub-pills (e.g. Appearance -> Colours & surfaces, Layout & covers, Tabs; Playback -> Sound, Queue & resume, Timer, Bedside & Focus, Device & notifications; Library -> Folders & scope, Scanning & backup; Danger zone -> Library & cache, Experimental). Appearance includes Colour theme (Wallpaper chip, Classic chip, six accent swatches), "Wallpaper colours also tint covers" switch (enabled with Wallpaper), Theme mode (System/Light/Dark), AMOLED black switch, Artwork (Default/Dynamic), Now Playing background, Cover gradients, and Tabs. Tinted banner for the battery tip. Switch: 48x28 pill; off = transparent fill, muted border, 20dp muted knob left; on = accent fill, accent border, high-contrast knob right.

9.13 Sheets and dialogs: slide up over scrim #100B08A0; 32dp top corners; glass material; 36x4 drag handle; header row (24sp semibold title + circular Close); max height 87%. Chips/pills: 48dp min height, full-round, bg = background, selected = selected fill. Center dialog: 28dp radius, 20dp margin, no handle. Bottom Options pill (`ModesPanel`): Focus, Bedside, Visualizer (`On`/`Off`), Sleep timer, and one split row with Repeat (left) and Shuffle (right). Sleep timer: presets 15/30/45/60, End of current track, custom minutes (1-720) + Start, Gradual fade-out switch, fade duration slider. Equalizer: switch, preset chips, vertical band sliders (138dp tall) with Hz labels and live values, bass boost and virtualizer sliders, Samsung note banner. Playback settings: Resume playback, ReplayGain switches, Track/Album mode radio. Filters and Sort sheets as in the app.

9.14 Dock: Mini player (glass pill, \~64dp): 44dp cover (12dp radius), title bold + artist, Play/Pause and Next; 3dp accent progress line along the bottom, width = progress (implement as scaleX from left). In dark mode nearly opaque #151416EB. Tap left part opens Now Playing. Nav bar (glass pill, 4dp padding, 5 equal columns): icon inside a 48x28 pill + 14sp label; active = selected-fill icon pill, accent-text label, bold; fill transitions 200ms. Nav bar only on the 5 main tabs; mini player stays on other non-player screens.

9.15 States: Empty ("Nothing here yet", "Music added to your device will appear here."); Loading ("Scanning library..." + four 56dp full-round skeleton bars in selected fill); large text: rows grow and scroll, layout reflows.



\## 10. Animations and interactions

Spring: stiffness 280, damping 28, mass 1 (damping ratio \~0.84). Used for view transitions, press-scale, sheets.

Content enter: fade in + rise 8dp. Cover change: Now Playing cover scales 97.5% to 100% and fades 55% to 100%; title block fades in rising 8dp. Bottom sheet slides up 28dp while fading in; scrim fades in. Press feedback: scale to 96% on press (fast in, spring back); inner buttons stay 100%. Progress advances once per second on Now Playing/Lyrics. Hover/press on icon buttons fills with selected color. Focus-visible: 2px outline, 2px offset. Reduced motion: collapse all animation to \~0.



\## 11. Accessibility

Light accent #A77C61 on #F5F1EA is only 3.27:1: decorative fills only; use #744E3A for light-theme accent text (6.45:1). Dark accent #C69A7D. Type in sp, layout in dp; rows must grow and scroll at 200% text. Touch targets at least 48dp.

Performance: pre-blur a small cover bitmap once per cover change, cache by cover ID, share across pills, composite a fixed scrim over it; never blur scrolling content. Bedside bypasses artwork.



\## 12. Tonal system (rules)

Background must never look like raw washed-out cover colors: always deep, rich, saturated jewel tones so white UI is crisp.

12.2 Background layer stack (bottom to top):

1\. Base fill: even mix of the TR and BL mesh colors.

2\. Four diffused radial gradients (ellipses fading to transparent): TL at 8% x / 8% y, fades out by 68%; TR at 92% / 10%, by 70%; BL at 3% / 92%, by 72%; BR at 96% / 95%, by 72%.

3\. Dark scrim: flat #0A0A0C at 35% opacity (light mode: white at 35%).

4\. Film grain: tileable noise at 3% opacity.

12.3 Accent: used sparingly: filled portion of the scrubber, and active/on states (favorite heart on; Lyrics/Queue/Modes when open). Not for text, backgrounds, borders or decoration on Now Playing.



\## 13. Foreground and contrast (Now Playing)

Primary text and icons #FFFFFF. Secondary text #DED9D7 (white is also fine). Frosted containers: white at \~12% (#FFFFFF1F), 1px border white at 15% (lyrics dock border #FFFFFF35). Scrubber rail white at 22% (#FFFFFF38), thumb 12dp white.



\## 15. Motion system

Spring: stiffness 280, damping 28, mass 1. Compose: spring(dampingRatio about 0.84, stiffness 280f). Settles in about 0.29s, overshoot about 0.8%.

Rules: use springs for movement, press feedback, sheets and shared-element morphs; avoid linear/ease-in-out for movement. Interactions are interruptible (continue from current position/velocity). Gesture-driven motion inherits release velocity. Press feedback: scale 96% (about 105ms in, 175ms back). Respect reduced motion.



\## 16. Shared-element morphing (last stage, only if stable APIs exist)

cover-<album> (album row circle to detail hero), album-title-<album>, play-control (mini player to Now Playing), track-metadata (mini player to Now Playing), lyrics-dock. Recommended: cover-current (mini-player thumbnail to Now Playing cover), mini-player container to Now Playing background.



\## 17. Glass and glow

17.1 Glass: blur 40-60px (48px), saturation 145%; white sheen 13%/3%/9% over a dark/colored veil (73% surface mix; #181416B8 dark); 1px rim gradient (#FFFFFF66, #FFFFFF10, #FFFFFF30); inner top highlight #FFFFFF28.

17.2 Glow: 0 12px 50px -16px in the cover's accent/wash color at about 42% opacity behind hero, album rows, playlist tiles and the player cover. Optional: slow mesh drift (translation only, 20-40s loop).



\## 18. Performance

Animate only compositor-friendly properties (scale, translation, rotation, alpha); do not animate width/height/padding. Never blur scrolling content; pre-blur a small cover bitmap once per cover, cache by cover ID. Memoize processed artwork. Prototype-vs-target: replace fixed tweens with the spring except the color transitions in 19.8; progress bar as scaleX; add drag-to-dismiss with velocity hand-off (optional); mini-player cover shared name (optional).



\## 19. Cover color extraction and dynamic theming pipeline (NEWEST, takes precedence)

Principle: no fixed brand color theme in Dynamic mode. Almost every colored surface (background mesh, glass tint, selected fills, accent, switches, progress, nav highlight, glows) is derived from the current album cover and re-derived on every track change. Only a neutral fallback exists for covers with no usable color. Everything stays glass-like, never flat opaque color blocks. Only color extraction and mapping change; blur/shader/glass rendering just receives the new colors.



19.1 Step 1: spatial grid sampling

Downsample the cover to a 4x4 grid with bilinear filtering (16 cells). Convert each cell to HSL (hue 0-360, saturation 0-1, lightness 0-1). Group cells into four 2x2 quadrants: TL, TR, BL, BR.



19.2 Step 2: neutral and mud filtering

Discard any cell with saturation < 0.15, or lightness < 0.08, or lightness > 0.92. If no cells remain, use the fallback palette: background TL #1C1C22, TR #0E0E12, BL #1C1C22, BR #0E0E12; accent #E4E4E7; foreground white.



19.3 Step 3: background palette vs accent swatch

Background palette (up to 4 colors): per quadrant, blend its valid cells into one color (saturation-weighted, hue averaged on the color circle). If a quadrant has no valid cell, copy the nearest valid quadrant. Two quadrant colors are "not distinct" if hues differ by < 10 degrees and saturation and lightness each differ by < 0.08. The mesh always has four corners, so duplicates repeat a neighbor. Boost saturation by 1.25x, clamped to 0.30-0.85.

Accent swatch (one color): the single highest-saturation valid cell (ties: lightness closest to 0.60). Clamp saturation to 0.55-0.95 and lightness to 0.55-0.72. Used for: scrubber/progress fill, active lyric line, primary buttons, active toggles, active highlight of tabs and chips.



19.4 Step 4: luminance-safe lightness clamping and foreground inversion

Default (dark-adaptive): compress all background colors into lightness window 0.16-0.34 (linear remap keeping light-to-dark ordering). Foreground text, icons and glass borders white #FFFFFF (borders white at \~15%).

Optional light mode: backgrounds compressed into 0.82-0.92, foreground text/icons/borders dark #111111 (borders #111111 at \~15%).

PRODUCT DECISION FOR VAYU: the manual Appearance setting (Light/Dark) decides the mode, NOT the cover's average lightness. Dark appearance = deep window + white foreground. Light appearance = pastel window + #111111 foreground.



19.5 Verified results (reference implementation, dark mode, TL / TR / BL / BR)

\- Golden hills: 16/16 valid cells; bg #87500B #724718 #58320C #54320F; accent #F3C07C (hsl 34, 0.83, 0.72). White contrast about 6.6:1 on lightest tile, about 10:1 with the 35% scrim.

\- Ocean dusk: 10/16 valid; bg #273548 #263647 #1D374C #23394E; accent #4D94CB (hsl 207, 0.55, 0.55). Less saturated because the source is muted (0.30 floor applies).

\- Red canyon: 16/16 valid; bg #613113 #6D3910 #5A2207 #53220D; accent #E16B37 (hsl 18, 0.74, 0.55).

\- Misty lake: 0/16 valid; fallback #1C1C22 #0E0E12 #1C1C22 #0E0E12, accent #E4E4E7.

Synthetic edge cases: solid bright yellow gives #766B0A with accent #F9E41F; solid crimson #6E0918 with accent #E4354F; solid violet #301070 with accent #7547D1; very pale lilac in auto-light mode gives background #EBDDF7, accent #B990DF, foreground #111111; pure black or gray gradient gives the fallback.

Design notes from the test:

\- Very muted covers fall to the neutral palette under the strict 0.15 rule. Optional soft floor: if nothing passes, retry once with saturation threshold 0.05 before the fallback. (Strict rule is the spec; soft floor is an optional refinement.)

\- Yellow hues turn olive when darkened. Optionally rotate hues between about 45 and 65 degrees toward amber by 8-10 degrees after clamping.

\- Accent legibility: accent against the lightest background tile is about 2.8-4.0:1 without scrim and 4.0-6.3:1 with the 35% scrim. Fine for graphics (3:1). For accent-colored TEXT (4.5:1) raise accent lightness in 0.01 steps up to the 0.72 cap until it reaches 4.5:1 against the lightest background tile after scrim. Example: rust #E16B37 becomes #E57B4D.

\- Text on accent fills: white fails (about 1.7:1 to 3.3:1). Use near-black #111111 (about 5.7:1 to 11.4:1). Generally pick whichever of #FFFFFF / #111111 has higher contrast against the accent.

\- Light mode accent text: darken lightness until 4.5:1 (example: #B990DF on #EBDDF7 is 2.0:1; becomes #853DC7, 4.65:1). Use the unmodified accent only for fills and graphics.



19.6 Reference algorithm

See docs/reference/palette\_reference.py (runnable Python using PIL). Pseudo-code:

&#x20;   cells = bilinear\_resize(cover, 4, 4) -> HSL

&#x20;   valid = cells with s >= 0.15 and 0.08 <= l <= 0.92

&#x20;   if valid is empty: return FALLBACK

&#x20;   for each quadrant q in \[TL, TR, BL, BR]:

&#x20;       rep\[q] = saturation-weighted blend of valid cells in q (circular hue mean)

&#x20;       if q has none: rep\[q] = nearest quadrant that has one

&#x20;   (lo, hi) = (0.82, 0.92) if light else (0.16, 0.34)

&#x20;   for each q:

&#x20;       s' = clamp(rep\[q].s \* 1.25, 0.30, 0.85)

&#x20;       l' = lo + (clamp(rep\[q].l, 0.08, 0.92) - 0.08) / 0.84 \* (hi - lo)

&#x20;       bg\[q] = hsl(rep\[q].h, s', l')

&#x20;   a = valid cell with max saturation

&#x20;   accent = hsl(a.h, clamp(a.s, 0.55, 0.95), clamp(a.l, 0.55, 0.72))

&#x20;   accent\_text = adjust accent lightness (cap 0.72 dark) until contrast >= 4.5 vs lightest bg (after scrim)

&#x20;   fg = #111111 if light else #FFFFFF



19.7 Theme mapping (applies to every screen)

bg\[0..3] = mesh colors, bgMean = their average, accent = swatch.

\- Screen background: the 4-point diffused mesh (12.2) on every screen, plus 35% #0A0A0C scrim and 3% grain in dark mode (light mode: white scrim at about 35%).

\- Hero/header tint, ambient glows: bg colors lightened slightly (about 42% opacity, 50px blur, negative spread).

\- Cards, rows, inputs, chips (surface): glass, white at about 8-12% over the mesh, never opaque; light mode white at about 45-60%.

\- Selected/active row, active nav pill, hover: accent at about 22-28% opacity over the surface.

\- Borders and dividers: white at 15% (dark) or #111111 at 15% (light); glass edge gradient as in 17.

\- Floating glass (mini player, nav bar, sheets, lyrics dock): blur 48px, saturation 145%, veil = bgMean darkened to lightness about 0.10-0.14 at 70% opacity (dark mode), white sheen and gradient rim on top.

\- Primary text, icons: #FFFFFF (dark) or #111111 (light). Secondary text: foreground at about 72%.

\- Accent uses: scrubber fill, active lyric, primary buttons, switches on, favorite on, active tab label; accent-colored text uses the contrast-adjusted accentText.

\- Text/icon on an accent-filled button: whichever of #FFFFFF / #111111 has higher contrast (usually #111111).

\- Unfilled rails, switch off: foreground at 22%.

\- Fallback (no usable color): backgrounds #1C1C22 / #0E0E12, accent #E4E4E7, white foreground; glass look unchanged.

"Dynamic artwork" setting defaults ON. OFF = Default theme (warm neutral tokens from section 4).

Vayu rule: with nothing loaded, or no artwork at all, use the Default theme (not the gray fallback).



19.8 Smooth transitions on track change

\- Animate all derived colors together (four mesh colors, accent, accentText, glass veil, glow, foreground if it flips) over 350-500 ms (use about 420), ease-out. This is the one place fixed-duration easing is intended; position/size changes stay on the spring.

\- Interpolate in OKLab/OKLCH rather than RGB/HSL. If only HSL/RGB is available, a straight cross-fade of old and new background layers is acceptable.

\- Hue shortest path; the light/dark foreground flip is a cross-fade of the foreground layer.

\- Interruptible: a new track mid-transition starts from the current on-screen colors.

\- Compute the palette once per cover on a background thread, cache by cover ID, apply on the next frame; never recompute while scrolling or animating.

\- Reduced motion: instant or very short cross-fade.



19.9 What changes vs the prototype

\- Palette source: 4 hard-coded presets become computed from any cover at runtime.

\- Background: lightness 0.16-0.34 (or 0.82-0.92 light), saturation boosted 1.25x clamped 0.30-0.85.

\- Accent: highest-saturation cover color, saturation 0.55-0.95, lightness 0.55-0.72.

\- No-color covers: dark neutral #1C1C22 / #0E0E12 with #E4E4E7 accent.

\- Library-screen surfaces: derived from the cover (19.7) instead of fixed warm tokens (fixed tokens remain as the Default theme).

\- Color transition: 350-500 ms ease-out on all derived colors.

