# Kenji Today v2.3 — UX Overhaul & Timing Telemetry Spec

> [!NOTE]
> Incorporates user feedback on `v2.0.3` (`Today` sheets) and supersedes the `TimerSheetContent`, `QuickLogSheetContent`, and `BacklogMakeupSheetContent` sections of [kenji_v2_2_today_ideas_and_audit.md](file:///mnt/G/Kenji/docs/kenji_v2_2_today_ideas_and_audit.md).
> Grounded in [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt), [KenjiDatabase.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/KenjiDatabase.kt), [StudySessionEntity.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/entity/StudySessionEntity.kt), [SettingsDataStore.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/SettingsDataStore.kt), [StudyTimerService.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/StudyTimerService.kt), [SyncContracts.kt](file:///mnt/G/Kenji/android/core-domain/src/main/kotlin/com/kenji/domain/sync/SyncContracts.kt), and [sync.ts](file:///mnt/G/Kenji/backend/src/contracts/sync.ts).

---

## 1. `StudyTimer` (`TimerSheetContent`) Redesign

### 1.1 Dial & Typography (`192.dp` `StudyTimerDial`)
- **Smaller Center Readout:** `28.sp` `KenjiTabular` (`FontWeight.Bold`, `lineHeight = 32.sp`, `KenjiColors.Primary`) — generous inner breathing room inside the `192.dp` ring.
- **No Subtitle Inside Dial:** Remove the subject/kind subtitle below the chronometer so the dial center holds a single calm datum (`MM:SS` or `HH:MM:SS`).
- **Smooth Frame-Interpolated Clock Animation (`Modifier.drawWithCache`):**
  - Replace 1-second stepped arc updates with continuous sub-second frame interpolation:
    - When `timerRunning && timerStartedAtMs != null`:
      - Run a `LaunchedEffect(startedAtMs)` loop using `withInfiniteAnimationFrameMillis` updating a `mutableFloatStateOf` `sweepProgress` (`((System.currentTimeMillis() - startedAtMs) / (cycleSec * 1000f)) % 1f`) so the `KenjiColors.Sage` progress arc sweeps smoothly at display refresh rate.
      - Add a subtle breathing outer halo (`rememberInfiniteTransition` `animateFloat` between `0.06f` and `0.18f` alpha, `2400ms` `FastOutSlowInEasing` `RepeatMode.Reverse`), read **only** inside `onDrawBehind`.
    - Cache `Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)` and the 12 radial tick `Offset`s inside `drawWithCache` (zero per-frame allocations on Adreno 610).
    - Isolate the `Text` chronometer inside a tiny leaf composable (`TimerDialReadout(startedAtMs)`) that ticks once per second (`delay(1000L - (elapsedMs % 1000L))`), so the rest of `TimerSheetContent` never recomposes.

### 1.2 Minimal Controls (Zero Subject/Mode Button Grids)
Remove `Pen > Screen / 3-hr Mock / Language` and the 6 subject chips (`Math`, `Chem`, `Phys`, `CS`, `Eng`, `Paint`). Replace with:
1. **3-Stop Segmented Slider (`KenjiSegmentedControl`):**
   - Options: **`Language`** | **`Study`** | **`Others`**
   - Session mapping on `Start`:
     - `Language` → `Pillar.LANGUAGE`, `SessionKind.IMMERSION`, dial cycle = `30m` (`1800s`)
     - `Study` → `Pillar.CBSE`, `SessionKind.SOLVE_PEN`, dial cycle = `60m` (`3600s`)
     - `Others` → `Pillar.OTHER`, `SessionKind.OTHER`, dial cycle = `30m` (`1800s`)
2. **Prominent Note Field (`KenjiTonalField`):**
   - Label: `"Focus Note"` · Placeholder: `"What are you focusing on?"`
   - Persist `timerNote` in `SettingsDataStore` (`KEY_TIMER_NOTE`) and pass via `StudyTimerService.EXTRA_NOTE` so `stopAndSaveTimer()` saves it directly to `StudySessionEntity.note` (surviving process death).
3. **Action Buttons (`52.dp` `KenjiCapsuleButton`):**
   - **Idle:** Full-width `KenjiCapsuleButton("Start Timer", isPrimary = true)`.
   - **Running:** `KenjiCapsuleButton("Discard", isPrimary = false, weight(1f))` + `KenjiCapsuleButton("Stop & Log", isPrimary = true, weight(1f))`.

---

## 2. `Earlier Today` → `Waiting` + Auto-Backlog (Zero `Skip`!) + Time Toggle

### 2.1 Copy & Auto-Backlog Rules
- **Rename:**
  - `BacklogStrip`: `"Earlier today waiting (N)"` → **`"Waiting (N)"`**.
  - `BacklogMakeupSheetContent` header: `"Earlier Today"` → **`"Waiting"`**.
- **Remove `Skip` Completely:**
  - Delete `Skip Today` / `Skip` from `BacklogMakeupSheetContent` and remove `onDismissBacklogBlock` / `dismissBacklogBlock` calls from `TodayScreen.kt`. Unlogged past blocks remain in `Waiting` and roll into Backlog automatically until logged.

### 2.2 Shared `LogTimingSelector` (`Log Now` vs `Custom Time` + Headroom)
Replace the separate `At 07:00` / `Log Now` buttons with a clean toggle used in **both** `Waiting` and `QuickLog`:
- **Enum:** `enum class LogTimingMode { LOG_NOW, CUSTOM_TIME }`
- **UI:**
  - 2-stop `KenjiSegmentedControl`: **`Log Now`** | **`Custom Time`**.
  - When `Custom Time` is selected:
    - Compact `HH:mm` `KenjiTonalField` (defaults to `block.startTimeIst` in `Waiting` or when `linkedBlock != null`; defaults to current IST `HH:mm` in `QuickLog`).
    - Compact 4-chip **Variance / Headroom** row (`LiquidChip`, `weight(1f)`): **`Exact`** (`0m`), **`±15m`** (`15`), **`±30m`** (`30`), **`±1h`** (`60`) — records that the timestamp was estimated rather than logged on the dot.
- **`Waiting` Sheet Layout (`BacklogMakeupSheetContent`):**
  - Top: `LogTimingSelector` (defaults to `Custom Time` + `Exact` or `±15m`) + compact 4-stop `Mode` `KenjiSegmentedControl` (`Normal` | `Crunch` | `Floor` | `Rest`).
  - List (`KenjiInsetGroup`): Each pending block row shows `${block.startTimeIst} · ${block.title}` + `${targetMin}m` + one clean **`Log`** `LiquidChip(selected = true, minHeight = 44.dp)` (no `Skip` button).
  - Footer: `KenjiCapsuleButton("Close", isPrimary = false, fillMaxWidth())`.

---

## 3. `QuickLog` (`QuickLogSheetContent`) Complete Overhaul

Eliminate button walls across all 3 tabs (`Study`, `Language`, `Others`).

### 3.1 Tab-Specific Compact Selectors (Zero Grids)
- **3-Tab `KenjiSegmentedControl`:** **`Study`** (`Pillar.CBSE`) | **`Language`** (`Pillar.LANGUAGE`) | **`Others`** (`Pillar.OTHER`).
- **Tab 1 — `Study` (CBSE):**
  - Replace the 6 subject buttons + 7 activity buttons with **2 compact selector rows** inside a single `KenjiInsetGroup(cornerRadius = 16.dp)` (`minHeight = 52.dp` each, separated by `KenjiHairlineDivider`):
    1. **`Subject`** → `"Math (041) ▾"` (tapping opens a clean single-select modal/sheet or inline expandable list: `Math (041)`, `Chem (043)`, `Phys (042)`, `CS (083)`, `Eng (301)`, `Paint (049)`).
    2. **`Type`** → `"Solve (Pen) ▾"` (tapping opens single-select picker: `Solve (Pen)`, `Solve (No Pen)`, `Video`, `Mock Exam`, `Review`, `NCERT / Formula`, `Custom`).
  - If `Video` is selected, show a subtle 1-line `KenjiColors.Terracotta` caption: `"2:1 Pen solving required"`.
  - If `Custom` is selected, reveal `KenjiTonalField("Custom Activity")`.
- **Tab 2 — `Language` & Tab 3 — `Others`:**
  - Single compact selector row inside `KenjiInsetGroup(cornerRadius = 16.dp)`:
    - `Language`: **`Activity`** → `"Anki ▾"` (`Anki`, `Immersion`, `Reading`, `Output`, `Custom`).
    - `Others`: **`Type`** → `"Reading ▾"` (`Reading`, `Tooling / Setup`, `Exercise`, `Planning`, `Custom`).
  - `Custom` reveals `KenjiTonalField("Custom Label")`.

### 3.2 Shared Controls (Clean, Tactile, Low-Clutter)
1. **Duration Slider (replaces 5-button duration row):**
   - Header row: `"Duration"` (`labelSmall`, `Muted`) left + **`"${durationMin}m"`** (`24.sp` `KenjiTabular`, `Bold`, `Primary`) right.
   - Material 3 `Slider`: `valueRange = 5f..180f`, `steps = 34` (`5m` increments), styled with `KenjiColors.Sage` active track/thumb and `KenjiColors.SurfaceInset` inactive track.
2. **Mode Tag:**
   - Single compact 4-stop `KenjiSegmentedControl`: `Normal` | `Crunch` | `Floor` | `Rest`.
3. **Time Toggle:**
   - `LogTimingSelector` (`Log Now` vs `Custom Time` + `Exact` / `±15m` / `±30m` / `±1h`).
4. **Optional Note:**
   - Single-line `KenjiTonalField(label = "Note (Optional)", placeholder = "Chapter, topic, or context...")`.
5. **Footer (`52.dp` `KenjiCapsuleButton`s):**
   - `KenjiCapsuleButton("Close", isPrimary = false, weight(1f))` + `KenjiCapsuleButton("Save ${durationMin}m", isPrimary = true, weight(1f))`.

---

## 4. Schema, Sync & Repository Changes (`Room v3` + `D1 0003`)

### 4.1 `StudySessionEntity` & Room Migration (`2 -> 3`)
Add 2 columns to `study_sessions` in [StudySessionEntity.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/entity/StudySessionEntity.kt) and bump [KenjiDatabase.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/local/KenjiDatabase.kt) `version = 3`:
- `@ColumnInfo(name = "log_source") val logSource: String = "LOG_NOW"` (`"LOG_NOW" | "CUSTOM_TIME"`)
- `@ColumnInfo(name = "time_variance_min") val timeVarianceMin: Int = 0` (`0 | 15 | 30 | 60`)

```kotlin
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE study_sessions ADD COLUMN log_source TEXT NOT NULL DEFAULT 'LOG_NOW'")
        db.execSQL("ALTER TABLE study_sessions ADD COLUMN time_variance_min INTEGER NOT NULL DEFAULT 0")
    }
}
```

### 4.2 Cloudflare D1 Migration (`backend/migrations/0003_log_timing_telemetry.sql`)
```sql
ALTER TABLE study_sessions ADD COLUMN log_source TEXT NOT NULL DEFAULT 'LOG_NOW';
ALTER TABLE study_sessions ADD COLUMN time_variance_min INTEGER NOT NULL DEFAULT 0;
```

### 4.3 Sync Contracts & Backend Mappers
1. **`SyncContracts.kt` (`StudySessionPayload`):**
   - `val logSource: String = "LOG_NOW"`
   - `val timeVarianceMin: Int = 0`
2. **`backend/src/contracts/sync.ts` (`StudySessionPayloadSchema`):**
   - `logSource: z.enum(['LOG_NOW', 'CUSTOM_TIME']).optional().default('LOG_NOW')`
   - `timeVarianceMin: z.number().int().min(0).max(180).optional().default(0)`
3. **`backend/src/sync/push.ts` & `mappers.ts`:**
   - Bind `log_source` and `time_variance_min` in `INSERT ... ON CONFLICT(id) DO UPDATE` and include in `dbRowToPayload('study_session', row)`.
4. **`TodayRepository.logStudySession` & `TodayViewModel`:**
   - Accept `loggedAtMsOverride: Long? = null`, `logSource: String = "LOG_NOW"`, `timeVarianceMin: Int = 0`.
   - Compute `loggedAtMs = loggedAtMsOverride ?: clock.nowEpochMs()` and `loggedHourIst = Instant.ofEpochMilli(loggedAtMs).atZone(IstDate.IST_ZONE).hour`.
