# Kenji Today v2.1 — UX & Data Architecture Blueprint

> [!NOTE]
> Grounded in [Schedule.md](file:///mnt/G/Life/hobbies%20and%20fun%20stuff/languages/Schedule.md), [study_plan_2028.md](file:///mnt/G/Life/study_plan_2028.md), [Theme.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/Theme.kt), [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt), [KenjiDatabase.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/KenjiDatabase.kt), and [0001_init.sql](file:///mnt/G/Kenji/backend/migrations/0001_init.sql).

---

## 1. Strict 4-Color Palette (`Theme.kt`)

Remove all gold/amber (`Amber`, `AmberSurface`, `AmberRim`) and harsh red (`#D87A6C`) tokens. Standardize on **2 Base Colors + 1 Primary Accent + 1 Contrast Accent**:

| Role | Token Name | Hex | Usage |
|---|---|---|---|
| **Base 1: Warm Dark** | `Backdrop` / `SurfaceInset` / `Canvas` / `SurfaceCard` / `SurfaceCardTop` / `SurfaceElevated` | `#161512` – `#2F2E2A` | App background, cards, sheets, hairline borders (`#31302C`, `#3D3C38`) |
| **Base 2: Warm Ivory** | `Primary` / `Secondary` / `Muted` / `OnPrimary` | `#F2F0EB` / `#A6A39D` / `#6F6D68` / `#1B1A17` | Primary text, secondary labels, timestamps, dark text on light fills |
| **Primary Accent: Sage** | `Sage` / `SageSurface` / `SageRim` | `#8FA895` / `#202621` / `#39473C` | Active streak lit state, `Confirm` / `Log` / `Save` CTAs, progress fill, active schedule block badge |
| **Contrast Accent: Muted Terracotta** | `Terracotta` (`Danger`) / `TerracottaSurface` (`DangerSurface`) / `TerracottaRim` (`DangerRim`) | `#C97A6E` / `#2B201E` / `#4E3430` | Pen>Screen deficit alert, Anki >22m brake, deadline alert, `Crunch` tag, destructive actions |

### Token Migration Rules
- Delete `Amber`, `AmberSurface`, `AmberRim` from `KenjiColors` in `Theme.kt`.
- Update `Danger = Color(0xFFC97A6E)`, `DangerSurface = Color(0xFF2B201E)`, `DangerRim = Color(0xFF4E3430)`.
- Replace all `KenjiColors.Amber` usages in `TodayScreen.kt` (streak at-risk, Pen>Screen ratio warning, Video 2:1 hint, active timer dot):
  - Active timer dot → `KenjiColors.Sage`
  - Pen>Screen deficit / Video 2:1 hint → `KenjiColors.Terracotta`
  - Streak at-risk → `KenjiColors.Terracotta` (with `TerracottaSurface` + `TerracottaRim`)

---

## 2. Today Screen Layout & UX Architecture (`TodayScreen.kt`)

### 2.1 Symmetrical Top Header (Streak Left, Date Right)
- **Left — Redesigned Streak Pill:**
  - Displays flame/shield icon + `${streakDays}d` + **7-day consistency micro-dots** (7 × `5.dp` circles for the last 7 IST days: `Sage` filled for active/rest day, `HairlineTop` ring for missed).
  - States: `LIT` (`SageSurface` bg + `SageRim` border + `Sage` text/icon), `PROTECTED` (`SurfaceElevated` + `HairlineTop`), `AT_RISK` (`TerracottaSurface` + `TerracottaRim`), `UNLIT` (`SurfaceInset` + `HairlineSubtle`).
  - **Tap Action:** Opens `StreakSheetContent` inside `KenjiSheetOverlay` — pure minimal view showing:
    1. Current streak (`Nd`)
    2. 7-day consistency row (day initial + date + status dot)
    3. Longest streak (`Nd`)
    - **No** `"2m floor keeps it alive"` or preachy copy anywhere.
  - **Streak Rule:** Any non-deleted `StudySessionEntity` with `durationSec >= 120` (`>= 2m`), OR Anki snapshot with `durationSec >= 120` or `reviewCount > 0`, OR a `Rest`-tagged session (`modeTag == "REST"`), keeps the streak alive for that IST date.

- **Right — Underlined Date:**
  - Format: **`DD · YYYY · MMM`** (e.g. `27 · 2026 · Dec`) via `DateTimeFormatter.ofPattern("dd · yyyy · MMM", Locale.ENGLISH)` in `KenjiFormatters.formatHeaderDate(date)`.
  - Styled with `KenjiSerif` (`headlineMedium` / `20.sp`) in `Primary` (`#F2F0EB`), with a clean `1.dp` underline (`HairlineTop` `#3D3C38` or `SageRim` `#39473C`, `4.dp` below baseline). No weekday prefix, no subtitle.

### 2.2 Prominent `Log` Trigger (Replaces Mode Bar)
- **Remove** the `Normal / Crunch / Floor / Rest` `KenjiSegmentedControl` and `modeMicroHint` (`"Balance · 80m CBSE..."`) from `TodayScreen`.
- **Replace Slot 2** with a balanced, full-width action row (`height = 48.dp`, `10.dp` gap):
  - **Primary (`weight(1f)`):** `Log` button (`SageSurface` / `Sage` or `Primary` capsule with `Lucide.Plus` + `"Log Session"`, `minHeight = 48.dp`) → opens `QuickLogSheetContent`.
  - **Secondary (`width = 112.dp`):** `Timer` pill (`SurfaceElevated` + `HairlineTop` border, `Lucide.Clock` + `"Timer"` / `"Running"`, `minHeight = 48.dp`) → opens `TimerSheetContent`.

### 2.3 Time-Aware Hero Card + Confirmation + Schedule Hook
- **Header Row:**
  - Left: `NOW · ${window.label}` (e.g. `NOW · MORNING (07:00)`) in `labelSmall` (`Muted`).
  - Right: **`Schedule`** pill button (`minHeight = 36.dp`, `SurfaceElevated` + `HairlineTop` border, `Lucide.CalendarClock` + `"Schedule"`) → opens `ScheduleEditorSheetContent`.
- **Body:**
  - Current active block's `title` (`titleLarge`, `Primary`) + target/logged progress (`displaySmall` tabular, e.g. `0m / 80m` or `12 due · Korean`).
  - `HeroProgressBar` using `Sage` (`#8FA895`) fill over `SurfaceInset`.
  - If `timerRunning`: inline `ActiveTimerChip`.
- **Action Row (`48.dp` minHeight, balanced contrast):**
  - Left (`weight(1f)`): Secondary action (`Start Timer` for CBSE/Immersion, or `Open Anki` for Anki blocks) in `SurfaceElevated` with `HairlineTop` rim.
  - Right (`weight(1f)`): **`Confirm`** (or **`Confirm ${targetMin}m`**) in `SageSurface` with `SageRim` border and `Sage` text/check icon (or `Sage` solid fill with `OnPrimary` text for primary emphasis). Tapping `Confirm` logs a session linked to `scheduledBlockId = block.id` (or opens `AnkiConfirmSheetContent` for Anki blocks) and marks the block complete for today.
- **Unconfirmed Past Blocks → Backlog:**
  - Any enabled `ScheduleBlockEntity` whose `window` has passed in IST (e.g. `MORNING` when current IST is `MIDDAY`+) and has no linked `StudySessionEntity` (or `loggedSec < targetSec * 0.8` / not dismissed) appears in `waitingBlocks` → surfaces in `Earlier today waiting (N)` strip → opens `BacklogMakeupSheetContent`.

### 2.4 Highlighted Key Buttons & Hit Targets
- Every interactive button (`Log`, `Confirm`, `Schedule`, `Close`, `Save`, `Skip Today`) enforces `heightIn(min = 48.dp)` (or `44.dp` minimum for compact sheet chips).
- `Close` buttons on all sheets (`BacklogMakeupSheet`, `StreakSheet`, `ScheduleEditorSheet`, `DeadlineChecklistSheet`, `QuickLogSheet`) use `SurfaceElevated` (`#2F2E2A`) with a visible `1.dp` `HairlineTop` (`#3D3C38`) border and `Primary` (`#F2F0EB`) text so they never blend into the sheet background.

---

## 3. Extracted Full Daily Schedule (Seed Data)

Extracted directly from [Schedule.md](file:///mnt/G/Life/hobbies%20and%20fun%20stuff/languages/Schedule.md) and [study_plan_2028.md](file:///mnt/G/Life/study_plan_2028.md) across all 4 IST windows:

| `id` | `window` | `startTimeIst` | `title` | `pillar` | `defaultKind` | `targetMin` (Tier 2 / Tier 1) | `daysMask` | `sortOrder` |
|---|---|---|---|---|---|---|---|---|
| `sched_morning_anki` | `MORNING` | `07:00` | `Morning Korean Anki` | `LANGUAGE` | `ANKI` | `12` / `12` | `ALL` | `10` |
| `sched_walks_audio` | `MORNING` | `08:30` | `Walks / Commute Audio` | `LANGUAGE` | `IMMERSION` | `55` / `40` | `ALL` | `20` |
| `sched_midday_cbse` | `MIDDAY` | `11:00` | `CBSE Core (Pen > Screen)` | `CBSE` | `SOLVE_PEN` | `80` / `50` | `ALL` | `30` |
| `sched_lunch_reading` | `MIDDAY` | `13:30` | `Lunch Audio-First Reading` | `LANGUAGE` | `READING` | `20` / `15` | `WEEKDAY` | `40` |
| `sched_evening_pc` | `EVENING` | `17:30` | `Evening PC Immersion` | `LANGUAGE` | `IMMERSION` | `30` / `25` | `WEEKDAY` | `50` |
| `sched_wknd_am` | `MORNING` | `09:30` | `Weekend Grammar & CI (AM)` | `LANGUAGE` | `IMMERSION` | `45` / `45` | `WEEKEND` | `25` |
| `sched_wknd_pm` | `EVENING` | `17:30` | `Weekend Mined Cards & CI (PM)` | `LANGUAGE` | `OUTPUT` | `50` / `45` | `WEEKEND` | `55` |
| `sched_night_anki` | `NIGHT` | `21:30` | `Pre-Sleep Anki Wrap` | `LANGUAGE` | `ANKI` | `10` / `10` | `ALL` | `60` |

> [!TIP]
> Seeding `targetMin` uses Tier 2 defaults on initial DB creation (and respects `ScheduleTier` or user edits thereafter — once edited in `ScheduleEditorSheet`, user-customized `targetMin`, `startTimeIst`, `title`, `isEnabled`, and `sortOrder` are preserved in `schedule_blocks`).

---

## 4. `ScheduleEditorSheet` & `QuickLogSheet` Redesign

### 4.1 `ScheduleEditorSheetContent`
- Accessible from the Hero Card's `Schedule` button.
- **List View:** `KenjiInsetGroup` showing all `schedule_blocks` ordered by `sortOrder` (grouped or badged by `MORNING` / `MIDDAY` / `EVENING` / `NIGHT`).
  - Each row displays: `startTimeIst` (`KenjiMono`), `title`, `${targetMin}m · ${pillar}`, up/down reorder buttons (or drag/step), enable/disable toggle (`Sage` when enabled), and tap-to-edit.
- **Add / Edit Inline Form:**
  - `title` (`KenjiTonalField`)
  - `window` (`MORNING`, `MIDDAY`, `EVENING`, `NIGHT` chips)
  - `startTimeIst` (`HH:mm` `KenjiTonalField`)
  - `targetMin` (preset chips `10m`, `15m`, `30m`, `45m`, `60m`, `80m` + custom input)
  - `pillar` (`CBSE`, `LANGUAGE`, `OTHER`) + `defaultKind`
  - `daysMask` (`ALL`, `WEEKDAY`, `WEEKEND`)
- **Footer:** `Close` (visible `SurfaceElevated` + `HairlineTop`) + `+ Add Block` (`SageSurface` + `SageRim`).

### 4.2 `QuickLogSheetContent` (3 Categories + Mode Tags + Telemetry)
- **Header:** `"Log Session"` + optional `"Linked: ${block.title}"` badge when opened from Hero `Confirm` or `BacklogMakeupSheet`.
- **Category Segmented Control (3 Categories):**
  - `CBSE` (`Pillar.CBSE`) | `Language` (`Pillar.LANGUAGE`) | `Other` (`Pillar.OTHER`)
- **Category-Specific Controls:**
  1. **CBSE:**
     - 2×3 Subject grid: `Math (041)`, `Chem (043)`, `Phys (042)`, `CS (083)`, `Eng (301)`, `Paint (049)`.
     - Activity/Mode grid (2×4 or clean 3-col):
       - `Solve (Pen)` → `SessionKind.SOLVE_PEN`
       - `Solve (No Pen)` → `SessionKind.SOLVE_NO_PEN`
       - `Video` → `SessionKind.VIDEO` (shows subtle `Terracotta` `"2:1 Pen solving required"` note)
       - `Mock Exam` → `SessionKind.MOCK`
       - `Review` → `SessionKind.REVIEW`
       - `NCERT / Formula` → `SessionKind.CONCEPT`
       - `Custom` → `SessionKind.CUSTOM` (reveals `customLabel` `KenjiTonalField`)
  2. **Language:**
     - Activity chips: `Anki` (`ANKI`), `Immersion` (`IMMERSION`), `Reading` (`READING`), `Output` (`OUTPUT`), `Custom` (`CUSTOM` → reveals `customLabel` field).
  3. **Other:**
     - Preset chips: `Reading`, `Tooling / Setup`, `Exercise`, `Planning`, `Custom` (`SessionKind.OTHER` with `customLabel` prefilled from preset, or `SessionKind.CUSTOM` with editable `customLabel` field).
- **Mode Tag (`modeTag`) Row:**
  - 4 equal chips: `Normal` (`NORMAL`), `Crunch` (`CRUNCH`), `Floor` (`FLOOR`), `Rest` (`REST`).
  - Defaults to `NORMAL` (or `state.dayMode` if set), stored on every logged `StudySessionEntity`.
- **Duration Row:**
  - `15m`, `30m`, `45m`, `60m` + `Custom` (reveals numeric `KenjiTonalField`).
- **Optional Note:**
  - Single-line `KenjiTonalField(label = "Note (Optional)", placeholder = "Chapter, topic, or context...")`.
- **Footer:**
  - `Close` (`SurfaceElevated` + `HairlineTop`) + `Save ${finalMinutes}m` (`Sage` accent button).

### 4.3 `BacklogMakeupSheetContent`
- Includes a compact 4-chip `modeTag` selector (`Normal`, `Crunch`, `Floor`, `Rest`) at the top of the sheet so backlog makeup logs also carry `modeTag` + `scheduledBlockId` + `loggedAtMs` + `loggedHourIst`.
- `Close` button styled with `SurfaceElevated` + `HairlineTop` rim.

---

## 5. Domain Enums & Contracts (`Enums.kt`, `SyncContracts.kt`, `sync.ts`)

### 5.1 `Pillar` & `SessionKind` Updates
In `android/core-domain/src/main/kotlin/com/kenji/domain/model/Enums.kt` and `backend/src/contracts/sync.ts`:

```kotlin
@Serializable
enum class Pillar {
    CBSE,
    LANGUAGE,
    OTHER,
    TECH,     // kept for backward compatibility
    FINANCE   // kept for backward compatibility
}

@Serializable
enum class SessionKind {
    VIDEO,
    SOLVE,        // legacy alias treated identically to SOLVE_PEN
    SOLVE_PEN,
    SOLVE_NO_PEN,
    MOCK,
    REVIEW,
    CONCEPT,
    ANKI,
    IMMERSION,
    READING,
    OUTPUT,
    CUSTOM,
    OTHER
}
```

> [!IMPORTANT]
> Update `PenOverScreenCalculator.kt` and `DailySubjectPenScreenView` (`ProgressViews.kt`) + `daily_summary_v` (`0002_today_v2_telemetry.sql`) so `mode IN ('SOLVE', 'SOLVE_PEN')` counts toward pen solving, while `SOLVE_NO_PEN` does **not**. Also set `penVerified = kind == SessionKind.SOLVE_PEN || kind == SessionKind.SOLVE || kind == SessionKind.MOCK`.

---

## 6. Room v2 Migration (`1 -> 2`) & Entities

Bump `KenjiDatabase` `version = 2` and register `ScheduleBlockEntity::class` + `MIGRATION_1_2` in `KenjiDatabase.create(...)` (non-destructive, preserving all existing data).

### 6.1 `StudySessionEntity` Additions
Add 6 columns to `study_sessions`:
- `logged_at_ms: Long` (`NOT NULL DEFAULT 0` — populated with `clock.nowEpochMs()` on log)
- `logged_hour_ist: Int` (`NOT NULL DEFAULT 0` — `0..23` IST hour from `ZonedDateTime`)
- `mode_tag: String` (`NOT NULL DEFAULT 'NORMAL'` — `NORMAL | CRUNCH | FLOOR | REST`)
- `custom_label: String?` (`NULL` — custom activity/other title)
- `note: String` (`NOT NULL DEFAULT ''`)
- `scheduled_block_id: String?` (`NULL` — links to `schedule_blocks.id` when confirming/making up a block)

### 6.2 New `ScheduleBlockEntity` (`schedule_blocks`)
```kotlin
@Entity(
    tableName = "schedule_blocks",
    indices = [Index(value = ["sort_order"], name = "idx_schedule_blocks_order")]
)
data class ScheduleBlockEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "window") val window: String,          // MORNING | MIDDAY | EVENING | NIGHT
    @ColumnInfo(name = "start_time_ist") val startTimeIst: String, // "HH:mm"
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "pillar") val pillar: String,          // CBSE | LANGUAGE | OTHER
    @ColumnInfo(name = "default_kind") val defaultKind: String,
    @ColumnInfo(name = "target_min") val targetMin: Int,
    @ColumnInfo(name = "days_mask") val daysMask: String,     // ALL | WEEKDAY | WEEKEND
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "deleted_at_ms") val deletedAtMs: Long? = null
)
```

### 6.3 `MIGRATION_1_2` SQL
```sql
ALTER TABLE study_sessions ADD COLUMN logged_at_ms INTEGER NOT NULL DEFAULT 0;
ALTER TABLE study_sessions ADD COLUMN logged_hour_ist INTEGER NOT NULL DEFAULT 0;
ALTER TABLE study_sessions ADD COLUMN mode_tag TEXT NOT NULL DEFAULT 'NORMAL';
ALTER TABLE study_sessions ADD COLUMN custom_label TEXT;
ALTER TABLE study_sessions ADD COLUMN note TEXT NOT NULL DEFAULT '';
ALTER TABLE study_sessions ADD COLUMN scheduled_block_id TEXT;

CREATE TABLE IF NOT EXISTS schedule_blocks (
  id TEXT PRIMARY KEY NOT NULL,
  window TEXT NOT NULL,
  start_time_ist TEXT NOT NULL,
  title TEXT NOT NULL,
  pillar TEXT NOT NULL,
  default_kind TEXT NOT NULL,
  target_min INTEGER NOT NULL,
  days_mask TEXT NOT NULL,
  is_enabled INTEGER NOT NULL,
  sort_order INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  deleted_at_ms INTEGER
);
CREATE INDEX IF NOT EXISTS idx_schedule_blocks_order ON schedule_blocks (sort_order);
-- Plus INSERT OR IGNORE INTO schedule_blocks (...) for the 8 seeded blocks above
```

---

## 7. Cloudflare D1 Migration (`0002_today_v2_telemetry.sql`) & Sync Contracts

### 7.1 `backend/migrations/0002_today_v2_telemetry.sql`
- `ALTER TABLE study_sessions` adding `logged_at_ms`, `logged_hour_ist`, `mode_tag`, `custom_label`, `note`, `scheduled_block_id` (matching Room `MIGRATION_1_2` 1:1).
- `CREATE INDEX IF NOT EXISTS idx_study_sessions_block ON study_sessions (scheduled_block_id);`
- `CREATE TABLE IF NOT EXISTS schedule_blocks (...)` + `idx_schedule_blocks_order` + `idx_schedule_blocks_updated` + `INSERT OR IGNORE` seed rows.
- `DROP VIEW IF EXISTS daily_summary_v; CREATE VIEW daily_summary_v AS ...` updating `solve_sec` to `s.mode IN ('SOLVE', 'SOLVE_PEN')`.

### 7.2 Sync Contract & Backend Mapper Updates
1. **`SyncContracts.kt` (`core-domain`) & `backend/src/contracts/sync.ts`:**
   - Extend `StudySessionPayload` / `StudySessionPayloadSchema` with optional-defaulted telemetry fields (`loggedAtMs = 0`, `loggedHourIst = 0`, `modeTag = NORMAL`, `customLabel = null`, `note = ""`, `scheduledBlockId = null`) for backward compatibility with older queued mutations.
   - Add `ScheduleBlockPayload` / `ScheduleBlockPayloadSchema` and `SyncMutationInput.ScheduleBlockMutation` (`entityType = "schedule_block"`, `op = SyncOp`).
2. **`backend/src/sync/push.ts`:**
   - Update `study_session` `INSERT ... ON CONFLICT(id) DO UPDATE` to bind and update the 6 new telemetry columns.
   - Add `case 'schedule_block':` in `buildUpsertStatement` and `fetchExistingRow`.
3. **`backend/src/sync/mappers.ts` & `pull.ts`:**
   - Add `{ tableName: 'schedule_blocks', entityType: 'schedule_block', idColumn: 'id' }` to `ALL_ENTITY_TABLES` (picked up automatically by `pull.ts`).
   - Update `dbRowToPayload('study_session', row)` and add `case 'schedule_block':`.
