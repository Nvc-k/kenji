# K.E.N.J.I. — Native Android & Edge SQLite Design Spec

**Date:** 2026-12-26
**Project:** K.E.N.J.I. (Keeping Everything Neat, Just Incase)
**Source Spec:** `/mnt/G/Life/hobbies and fun stuff/languages/app.md`

---

## 1. Intent & Why

Build a locked-90fps, offline-first **native Android** daily life logger for **Oppo A76** (Snapdragon 680 / Adreno 610 / Android 13 ColorOS 13) that takes **<20–30 seconds/day** across **Languages + CBSE 12th + Tech/Job**, syncs cleanly to **Cloudflare Workers + D1 (SQLite)**, includes an **in-app GitHub Release updater at launch**, and exposes `life_log.jsonl` + read-only SQL/MCP so Antigravity can generate reports automatically.

---

## 2. Tech Stack (Locked)

### Android App (`android/`)
- **Language & UI:** **Kotlin** + **Jetpack Compose** + **Material 3 Expressive** (`MotionScheme.expressive()`).
- **Animations & Haptics:** Native Compose `spring()` physics, `AnimatedContent`, `AnimatedVisibility`, `SharedTransitionLayout` morphs, phase-deferred `GraphicsLayer`/`drawBehind` (no live scrolling blurs on Adreno 610), and native `LocalHapticFeedback` / `HapticFeedbackConstants`.
- **Icons & Fonts:**
  - Launcher Icon: Approved folded-ribbon **K** (`kenji-icon-v2.svg`, `#232323` circle, `#F2F0EB`/`#A8A6A1`) packaged as Android Adaptive Icons (`ic_launcher`, `ic_launcher_round`, `ic_launcher_monochrome`).
  - UI Icons: **`compose-icons:lucide`** (trimmed by R8).
  - Fonts: Bundled `Plus Jakarta Sans` + `JetBrains Mono` (`tabular-nums`) in `res/font/`.
- **Local Storage:** **Room (KSP) + SQLite** (source of truth + transactional `pending_sync` outbox) + **Jetpack DataStore** (API URL, Bearer key, `schedule_tier`, baseline `ko`/`ja` hours).
- **Networking & Serialization:** **Ktor Client** (`OkHttp` engine) + **`kotlinx.serialization`**.
- **In-App Updater & Offline Export:** `FileProvider` + `DownloadManager` / Ktor stream:
  - On app launch, checks GitHub Releases (`GET https://api.github.com/repos/Nvc-k/kenji/releases/latest` or Worker `/v1/version.json`) against `BuildConfig.VERSION_CODE`.
  - If newer, shows a compact **"Update available → Update"** banner; tapping downloads `kenji.apk` and triggers Android's package installer (`ACTION_INSTALL_PACKAGE`) to update in-place.
  - 1-tap offline `life_log.jsonl` share/save via `FileProvider`.
- **Build & Minification:** Gradle Kotlin DSL, pinned **JDK 17/21** in CI, R8 full-mode minify + resource shrinking, `arm64-v8a` ABI split (~8–14 MB APK), signed with a persistent release keystore so in-place updates always succeed.

### Backend, Database & AI (`backend/`)
- **Runtime & API:** **Cloudflare Workers** + **Hono** (TypeScript) using raw `env.DB.prepare(...)` + atomic **`env.DB.batch([...])`**.
  - `GET /v1/health` — public healthcheck.
  - `POST /v1/sync/push` — idempotent mutation batch (`mutation_id`, server-assigned `sync_seq`, optimistic `version`, `is_deleted` tombstones).
  - `GET /v1/sync/pull?cursor=<sync_seq>` — delta sync including tombstones.
  - `GET /v1/export.jsonl` — authenticated (`Authorization: Bearer`, constant-time check) `life_log.jsonl` stream.
  - `POST /v1/mcp` — ~30-line `SELECT`-only remote MCP endpoint for Antigravity (`createMcpHandler`).
- **Cloud Database:** **Cloudflare D1 (SQLite)** created with `--location=apac`, `Asia/Kolkata` (IST) `YYYY-MM-DD` date keys, explicit `lang` (`ko` | `ja`) on language items/extras, and `daily_summary_v` SQL view.

### CI/CD (`.github/workflows/`)
- `android-release.yml`: Builds signed `arm64-v8a` `kenji.apk` on `ubuntu-latest` (JDK 17 + `gradle/actions/setup-gradle`) and publishes a GitHub Release.
- `worker-deploy.yml`: Runs TypeScript check + Vitest → `wrangler d1 migrations apply kenji-db --remote` → `wrangler deploy`.

---

## 3. Design System & Domain Rules

- **Color Palette:** `#21201C` canvas, `#232323` card/surface, `#2B2A27` pressed, `#343330` border, `#F2F0EB` primary text/done, `#A8A6A1` secondary/partial, `#6E6C68` muted, `#C96A5B` missed/Anki `>22m` guardrail.
- **Layout & Touch:** `16dp` gutter, `4dp` grid, `16dp` card radius, `48dp` minimum touch targets.
- **Domain (`app.md`):**
  - Pillars: `lang_morning_anki`, `lang_deadtime_audio`, `lang_midday_read`, `lang_evening_block`, `lang_presleep_anki`, `lang_weekend_block`, `cbse_study` (`subject`, `problems`), `tech_block` (`project`, `git_commit`).
  - `day_mode` (`normal` | `crunch` | `floor` | `rest`), `schedule_tier` (`tier_2_open` | `tier_1_job`), `active_lang` (`ko` | `ja` | `both`), `energy` (`1..5`), `skip_reason` chips, `extras`, 1-line `note`.
  - Streak: `normal`/`crunch`/`floor` with >=1 `done`|`partial` item increment; `rest` pauses/preserves; absent day breaks.
  - Anki Guardrail: `lang_morning_anki + lang_presleep_anki > 22m` flashes `#C96A5B` banner.
