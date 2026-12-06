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

