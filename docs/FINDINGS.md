# FINDINGS: NatorMail

## Architecture & Library Decisions
- [2026-12-11] Decision: Native Kotlin rewrite (OkHttp + Kotlinx Serialization + Compose) instead of packaging Python (`emailnator.py`) | Reason: `emailnator.py` uses only Python stdlib for HTTP/JSON/Regex; native Kotlin produces a lightweight APK (<10MB) with instant cold start and Room offline caching.
- [2026-12-11] Decision: Single `:app` module with clean package layering (`core/`, `data/`, `feature/`, `navigation/`) | Reason: 4-screen MVP fits single-module scaling rule and keeps GitHub Actions CI fast.
- [2026-12-11] Decision: Type-safe `navigation-compose` (`@Serializable` routes) over Navigation3 for T1 pin | Reason: Executed without web search to verify Navigation3 Maven coordinates; `navigation-compose` provides stable, verified artifact resolution on CI. Can be migrated to Navigation3 in a dedicated `MIGRATE` task once coordinates are confirmed.
- [2026-12-11] Decision: `android:allowBackup="false"` and `android:usesCleartextTraffic="false"` | Reason: Protects optional user `Session Cookie` and disposable inbox history from unencrypted traffic and automatic cloud backup.

- [2026-12-11] Decision: `NatorMailTheme` supports Material You Dynamic Color on Android 12+ (`Build.VERSION_CODES.S`) with `dynamicColor = false` default | Reason: Preserves the WCAG-verified Pine Teal + Copper Amber OTP contrast identity by default while allowing an opt-in Dynamic Color toggle.
- [2026-12-11] Decision: `LoadingSkeleton` checks `Settings.Global.ANIMATOR_DURATION_SCALE` via `rememberReducedMotionEnabled()` | Reason: Satisfies Resilience Rule #5 (Motion Accessibility) by replacing infinite shimmer with a static tonal surface when reduced motion is enabled.

- [2026-12-11] Decision: Rely on OkHttp transparent `gzip` decompression instead of manually setting `Accept-Encoding: gzip` header | Reason: OkHttp's `BridgeInterceptor` adds `Accept-Encoding: gzip` and transparently decompresses responses ONLY when the caller does not set that header manually.
- [2026-12-11] Decision: Pure-Kotlin `HtmlCleaner` and `Long` epoch timestamps (no `android.text.Html`, no `java.time.*`) | Reason: Avoids Android Lint `NewApi` errors on `minSdk 24` and enables fast pure-JVM unit testing without Robolectric.
- [2026-12-11] Decision: Preserve cached `htmlContent` / `plainText` across `refreshMessages()` merges | Reason: Inbox list API returns summaries only; merging preserves previously read message bodies for offline viewing.

- [2026-12-11] Decision: `SandboxedHtmlSection` disables `javaScriptEnabled`, `domStorageEnabled`, `databaseEnabled`, `allowFileAccess`, `allowContentAccess`, and sets `blockNetworkLoads = true` + `WebViewClient.shouldOverrideUrlLoading = { true }` with `onRelease { destroy() }` | Reason: Untrusted disposable email HTML cannot execute scripts, fetch tracking pixels, or hijack navigation.
- [2026-12-11] Decision: `ReaderViewModel` reads initial `messageId`/`email` from `SavedStateHandle` AND supports `bindMessage()` | Reason: Keeps T5A+T5B directly testable in `MainActivity` staging host while ensuring seamless process-death survival and clean wiring into Navigation Compose in T6.

- [2026-12-11] Decision: `NatorMailAppHost` uses `BoxWithConstraints` (`>= 600.dp` -> `NavigationRail`, `< 600.dp` -> `NavigationBar`) with `WindowInsets(0, 0, 0, 0)` on the outer shell `Scaffold` | Reason: Prevents double status-bar inset padding when nested with screen-level `TonalTopBar`, while adapting seamlessly to tablets, foldables, and landscape split-screen without adding extra window-size-class dependencies.
- [2026-12-11] Decision: `SettingsViewModel` clears `EmailnatorCookieStore` whenever network settings (`Base URL` or `Session Cookie`) are saved | Reason: Prevents stale cookies from a previous base URL or expired session from colliding with freshly configured credentials.

## Version Pins Needing Verification (`# VERIFY`)
All versions below were pinned without live web release-note verification (Rule 7) and must be confirmed on the first GitHub Actions CI run:
- Gradle wrapper: `8.11.1` `# VERIFY`
- AGP (`com.android.application`): `8.7.3` `# VERIFY`
- Kotlin / Compose Compiler / Serialization plugin: `2.0.21` `# VERIFY`
- KSP (`com.google.devtools.ksp`): `2.0.21-1.0.28` `# VERIFY`
- Hilt (`com.google.dagger.hilt.android`): `2.52` `# VERIFY`
- Compose BOM (`androidx.compose:compose-bom`): `2024.12.01` `# VERIFY`
- `androidx.core:core-ktx`: `1.15.0` `# VERIFY`
- `androidx.activity:activity-compose`: `1.9.3` `# VERIFY`
- `androidx.lifecycle:*`: `2.8.7` `# VERIFY`
- `androidx.navigation:navigation-compose`: `2.8.5` `# VERIFY`
- `androidx.hilt:hilt-navigation-compose`: `1.2.0` `# VERIFY`
- `androidx.room:*`: `2.6.1` `# VERIFY`
- `androidx.datastore:datastore-preferences`: `1.1.1` `# VERIFY`
- `com.squareup.okhttp3:okhttp`: `4.12.0` `# VERIFY`
- `org.jetbrains.kotlinx:kotlinx-serialization-json`: `1.7.3` `# VERIFY`
- `org.jetbrains.kotlinx:kotlinx-coroutines-*`: `1.9.0` `# VERIFY`
- `junit:junit`: `4.13.2` `# VERIFY`
- `app.cash.turbine:turbine`: `1.2.0` `# VERIFY`
- `com.google.truth:truth`: `1.4.4` `# VERIFY`
- GitHub Actions (`checkout@v4`, `setup-java@v4`, `gradle/actions/setup-gradle@v4`, `upload-artifact@v4`) `# VERIFY`

## Resolved Issues & Gotchas
- [2026-12-11] Mode B Wrapper Strategy: Phones cannot easily generate binary `gradle-wrapper.jar`; `.github/workflows/android-ci.yml` installs Gradle `8.11.1` via `gradle/actions/setup-gradle@v4` and runs `gradle wrapper --gradle-version 8.11.1` automatically when `gradlew` is absent.
