# Rules for Vayu
- The product spec is docs/DESIGN.md. Follow it strictly.
- Work on the current stage/chunk only. Never build later-stage features early.
- Do not add dependencies beyond DESIGN.md section 2 without asking me.
- Show a plan and wait for approval before writing code.
- After changes, run ./gradlew assembleDebug and fix errors before reporting done.
- Never commit API keys. Keys go in local.properties only.
- Kotlin, Jetpack Compose, MVVM, StateFlow, Media3, Room, DataStore, Coil.
- Do not claim something works unless it was built. List anything unfinished.
- Now Playing may show a precomputed blurred cover bitmap as its background (built once per track off the main thread); no live blur effects anywhere else.
- List edge fades use a single mask per list through the shared modifier, with no per-row effects, and the gradient is built from three cached cover colours with the strength applied when the brush is built.
- The Home hero has five looks fitting the same artwork bounds; the look is picked per song change by pickNextVariant, never repeats, and crossfades 420ms; no shared-element key may be composed twice.
- Folders is a pushed page, the tabs are Home, Tracks, Albums, Stats and Playlists; statistics are computed on demand from one lightweight projection by pure functions, only while the Stats tab is visible, and tracks under MIN_STATS_TRACK_MS are ignored for shortest and average.
- Listening statistics come from play_history through pure functions, computed only while the Stats tab is visible, using each row's stored utcOffsetMinutes for day boundaries; only counted sessions count as plays.
- Top rotation and skip rules use MIN_SESSIONS_FOR_RANKING and FORGOTTEN_MIN_AGE_DAYS as named constants.
- Monthly statistics are an opt-in section (monthly_stats_enabled, off by default), computed from the cached play_history rows and library projection only while Stats is visible and the toggle is on, using stored utcOffsetMinutes for month and day boundaries, device zone for dateAdded YearMonth conversion, and named constants MIN_PLAYS_FOR_RATIO, MOVERS_TOP_N and MIN_CLIMB.

