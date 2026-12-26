# K.E.N.J.I. v1 Native Android & Edge SQLite Implementation Plan

**Goal:** Build v1 of K.E.N.J.I. — a native Kotlin + Jetpack Compose (M3 Expressive) + Room Android app (`android/`) synced to a Cloudflare Workers (Hono) + D1 SQLite backend (`backend/`), with in-app GitHub Release updates and GitHub Actions CI/CD (`.github/workflows/`).

**Spec:** `/mnt/G/Kenji/docs/superpowers/specs/2026-12-26-kenji-native-design.md`

## Shared API & Domain Contract (Strict 1:1 Match)

- **Timezone:** All `date` strings (`YYYY-MM-DD`) computed in `Asia/Kolkata` (IST).
- **Auth:** `Authorization: Bearer <KENJI_API_KEY>` (constant-time check) on all `/v1/*` except `/v1/health`.
- **`POST /v1/sync/push`**
  - Request: `{ mutations: [{ mutation_id: string, date: string, version: number, day_type: "weekday"|"weekend", schedule_tier: "tier_2_open"|"tier_1_job", day_mode: "normal"|"crunch"|"floor"|"rest", active_lang: "ko"|"ja"|"both", energy: number, note: string|null, items: [{ item_key, pillar, status, target_min, actual_min, skip_reason?, lang?, new_cards?, subject?, problems?, project?, git_commit? }], extras: [{ id, pillar, label, min, lang?, is_deleted }] }] }`
  - Response `200`: `{ results: [{ mutation_id, date, status: "applied"|"duplicate"|"conflict", sync_seq, version }] }`
- **`GET /v1/sync/pull?cursor=<sync_seq>`**
  - Response `200`: `{ cursor: number, logs: [{ date, sync_seq, version, day_type, schedule_tier, day_mode, active_lang, energy, note, items: [...], extras: [...] }] }`
- **`GET /v1/export.jsonl`**
  - Response `200` (`application/x-ndjson`): one JSON object per line matching `app.md` (`date`, `day_type`, `schedule_tier`, `day_mode`, `active_lang`, `energy`, `items`, `extras`, `summary`, `note`).
- **`POST /v1/mcp`**
  - Read-only `SELECT` SQL query tool for Antigravity against D1 (`daily_logs`, `log_items`, `extras`, `daily_summary_v`).

---

### Track A: Backend (`backend/`) + Worker CI (`.github/workflows/worker-deploy.yml`)
- `backend/package.json`, `backend/tsconfig.json`, `backend/wrangler.jsonc` (`compatibility_date: "2026-11-24"`, D1 binding `DB`)
- `backend/migrations/0001_init.sql` (`daily_logs`, `log_items`, `extras`, `sync_mutations`, `sync_state`, `settings`, `daily_summary_v` view, indexes on `date`, `sync_seq`, `pillar`)
- `backend/src/index.ts` (Hono app with `env.DB.batch([...])`, constant-time Bearer auth, `/v1/health`, `/v1/sync/push`, `/v1/sync/pull`, `/v1/export.jsonl`, `/v1/mcp`)
- `backend/tests/api.test.ts` (Vitest tests with mock D1 verifying auth `401`, idempotent `mutation_id`, `version` conflict `conflict`, soft-delete tombstones, and NDJSON export)
- `.github/workflows/worker-deploy.yml` (typecheck, `vitest run`, `wrangler d1 migrations apply kenji-db --remote`, `wrangler deploy`)

### Track B: Native Android (`android/`) + Android CI (`.github/workflows/android-release.yml`)
- Gradle Kotlin DSL (`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `app/build.gradle.kts` with `arm64-v8a` split, R8 minify/shrink, `VERSION_CODE`/`VERSION_NAME`, release keystore signing from env/CI)
- Adaptive Launcher Icon (`ic_launcher`, `ic_launcher_round`, `ic_launcher_monochrome` generated from `/home/yuan/.gemini/antigravity/brain/1bd1a910-4ccf-4783-989f-62f5fff22044/kenji-icon-v2.svg`) + bundled `Plus Jakarta Sans` & `JetBrains Mono` fonts (or Google Fonts / downloaded TTFs in `res/font/`)
- `domain/` (`Models.kt`, `SchedulePresets.kt`, `RollupEngine.kt` with IST date keys, Anki >22m guardrail, streak rules, JSONL serializer) + JUnit unit tests
- `data/local/` (Room entities, DAOs, `KenjiDatabase.kt`, `PendingMutationEntity` outbox, `SettingsDataStore.kt`)
- `data/remote/` (`KenjiApiClient.kt` using Ktor + `kotlinx.serialization`, `AppUpdateChecker.kt` checking `Nvc-k/kenji` latest GitHub Release + `DownloadManager`/`FileProvider` APK installer)
- `ui/` (`Theme.kt` with `#21201C`/`#232323`/`#F2F0EB`/`#A8A6A1`/`#C96A5B`, `TodayScreen.kt`, `TopStatusStrip.kt`, `DayHeader.kt`, `PillarCard.kt`, `ExtrasSheet.kt`, `SettingsSheet.kt`, `UpdateBanner.kt`) using `MotionScheme.expressive()` `spring()`, `AnimatedVisibility`, `SharedTransitionLayout`, `LocalHapticFeedback`, 48dp touch targets
- `.github/workflows/android-release.yml` (JDK 17, Android SDK, `gradle/actions/setup-gradle`, `./gradlew testDebugUnitTest assembleRelease`, GitHub Release upload of `kenji.apk`)
