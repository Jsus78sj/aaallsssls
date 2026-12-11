# PRD: NatorMail (Emailnator Android Client)

## Goal
Provide a fast, native, Arabic/English Android client for generating disposable Gmail and 10-minute addresses, monitoring inboxes in real time, and copying extracted OTP codes with one tap.

## Assumptions
- App name & ID: `NatorMail` (`com.natormail.app`).
- Platform: Android phone (`minSdk 24`, `targetSdk 35` — confirm latest Play requirement before store release), Kotlin + Jetpack Compose + Material 3.
- Form factors: Phone primary (Compact) with adaptive NavigationRail / List-Detail support on Medium/Expanded screens.
- Localization / RTL: Arabic (RTL) primary + English (LTR).
- Offline behavior: Offline-first local history via Room (saved addresses + cached message previews/bodies); live network required for generating emails, polling, reading uncached messages, extending, and deleting.
- Sync / conflict policy: Server-wins on inbox refresh; local Room cache preserves deleted/expired history until the user manually clears it.
- Execution mode: Mode B (Phone-First / GitHub Actions CI).
- Architecture scaling: 4 screens -> single `:app` module with clean packages (`core/`, `data/`, `feature/`, `navigation/`).

## MVP Features (6)
1. **Address Generation (Single, Empty-Checked, 10-Min, Bulk):** Generate single addresses using selectable types (`DOMAIN=1`, `PLUS_GMAIL=2`, `DOT_GMAIL=3`, `GOOGLEMAIL=8`), optional empty-inbox check (up to 8 retries), local 10-minute `@tmpnator.live` addresses with `+10 min` extension, and bulk generation (1–100 addresses) with copy-all/export.
2. **Live Inbox & Auto-Watch:** List messages via `/api/message-list`, hide fake `ADSVPN` ad rows by default, flag messages older than 24 hours (`locked`), pull-to-refresh, and foreground polling (`watch`, default 10s interval) with instant OTP detection feedback.
3. **Smart Message Reader & OTP Extractor:** Fetch full message via `/api/message/{id}`, convert HTML to clean readable text, optionally preview raw HTML in a sandboxed JavaScript-disabled `WebView`, and highlight extracted 4–8 digit verification codes (Arabic `كود`/`رمز` and English `code`/`otp`/`pin`/`token`/`passcode`) with one-tap copy.
4. **Inbox Management:** Delete a single message (`/api/delete-message/{id}`) or bulk-clean unlocked/all messages in the current inbox with safe pacing (250ms delay).
5. **Local History (Offline-First):** Automatically persist generated addresses and previously opened messages in Room so users can switch between active mailboxes and inspect cached OTPs offline.
6. **Network Resilience & Diagnostics:** Replicate cookie jar handling, `gzip`, exponential backoff retries (HTTP 408/425/429/5xx and timeouts), challenge/non-JSON error detection, optional custom `Session Cookie` & `Base URL` in Settings, and a `Ping` latency test.

## Screens
| Screen | Purpose | Primary Action |
| :--- | :--- | :--- |
| **Inbox** (`feature/inbox`) | Active address card, type selector chips, 10-min countdown/extend, message list, live Watch toggle | Generate new address / Copy address |
| **Reader** (`feature/reader`) | Message metadata, prominent OTP code chip(s), Clean Text vs Sandboxed HTML toggle, delete action | Copy OTP code |
| **Addresses** (`feature/addresses`) | Local Room history of generated addresses + Bulk Generator (1–100) | Generate bulk / Switch active inbox |
| **Settings** (`feature/settings`) | Base URL, poll interval, hide ads/locked toggles, optional Session Cookie, Ping connectivity test | Run Ping test |

## Permissions
- `android.permission.INTERNET` : Required for Emailnator API requests.
- `android.permission.ACCESS_NETWORK_STATE` : Required to display Offline banner and pause polling offline.

## Non-Goals
- No embedded Python runtime (100% native Kotlin).
- No user accounts, cloud sync, or third-party analytics SDKs.
- No outbound email sending.
- No bypassing provider Premium locks (>24h messages).
