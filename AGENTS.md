# AGENTS.md: NatorMail

## Overview
Native Android disposable-email and OTP reader client for the Emailnator API, built in Kotlin + Jetpack Compose + Material 3 (single `:app` module, MVVM + UDF, Room + DataStore + Hilt).

## Commands
- Debug APK: `./gradlew assembleDebug --console=plain -q`
- Unit tests: `./gradlew testDebugUnitTest --console=plain -q`
- Lint: `./gradlew lintDebug --console=plain -q`

## Structure
- `docs/`: Source of truth (`PRD.md`, `DESIGN.md`, `TASKS.md`, `FINDINGS.md`, `PROGRESS.md`, `preview.html`).
- `app/src/main/java/com/natormail/app/`:
  - `core/designsystem/`: Material 3 theme tokens, typography, shapes, reusable components.
  - `core/model/`: Immutable domain models (`Address`, `EmailType`, `Message`, `MessageDetail`, `AppError`).
  - `core/common/`: `OtpExtractor`, `HtmlCleaner`, dispatchers, `Result` helpers.
  - `data/`: OkHttp API client, CookieJar, DTOs, Room DB/DAOs, DataStore, Repositories.
  - `feature/<inbox|reader|addresses|settings>/`: `Route`, stateless `Screen`, `ViewModel`, `UiState`, `Action`.
  - `navigation/`: Type-safe `@Serializable` routes and top-level host.
- `.github/workflows/android-ci.yml`: Phone-first CI build, test, lint, and Debug APK artifact upload.

## Non-Negotiable Rules
- Read `docs/DESIGN.md`, `docs/PROGRESS.md`, and `docs/TASKS.md` before modifying UI or architecture.
- No hardcoded colors, spacing, or user-facing strings in composables; enforce Arabic RTL (`start`/`end`) and `enableEdgeToEdge()`.
- Pin all dependency versions in `gradle/libs.versions.toml` only; mark unverified ones `# VERIFY`.
- Never enable JavaScript in `WebView` when previewing untrusted HTML emails.
- Update `docs/TASKS.md` and `docs/PROGRESS.md` after every completed task.
