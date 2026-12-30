# Handover

## The app
Mark You: a Markdown notes app for Android 12+, Kotlin and Jetpack Compose. IDs `com.ay.markyou` and `com.ay.markyou.nightly`.

## How to work
1. Ask before every commit or push.
2. Ask questions before building a feature; show a PNG mock-up for anything visual.
3. Keep FEATURES.md updated in the same commit.
4. Watch every build to the end; on "commit and build", send the APK and list what to test.
5. Plain language.
6. Experiments go on a test branch (builds a Nightly); merging to `main` makes a release.
7. If something causes more issues, remove it entirely.

## Builds
GitHub Actions: `build.yaml` (main, release) and `test.yaml` (other branches, Nightly). Changes to `.md` files only do not build.

## Signing
Repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` (alias `markyou`). The key is not in the repository.
Never lose it: without it, new builds cannot update installed copies.

## Code
- `Notes.kt` files through the system folder picker (no permissions). `Text.kt` plain rules, unit tested.
- `Welcome.kt`, `Home.kt` screens. `Theme.kt`, `Parts.kt` shared look. `PageBlur.kt`, `PressFeel.kt` from Muslim You.

## Open points
- No licence file chosen for the repository yet.
- Quick note names use `14.05`, not `14:05`: shared storage does not allow a colon.
- "Create a new folder" needs one "Use this folder" tap on Documents.
