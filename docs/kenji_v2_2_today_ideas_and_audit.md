# Kenji Today v2.2 — UX Ideation, Dead-Code & Performance Audit

> [!NOTE]
> Grounded in [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt), [LiquidComponents.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/LiquidComponents.kt), [StudyTimerService.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/StudyTimerService.kt), [DeadlineAlarmScheduler.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/DeadlineAlarmScheduler.kt), [DeadlineAlarmReceiver.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/DeadlineAlarmReceiver.kt), [TodayRepository.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/data/repository/TodayRepository.kt), [me.md](file:///mnt/G/Life/me.md), and [Schedule.md](file:///mnt/G/Life/hobbies%20and%20fun%20stuff/languages/Schedule.md).

---

## 1. Dead Code, UI Inconsistencies & Performance Audit

### 1.1 Dead / Unused Code in `TodayViewModel.kt` & `TodayScreen.kt`
| Symbol | Location | Issue | Action |
|---|---|---|---|
| `setDayMode(mode)` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L435-L441) | Mode bar was removed in v2.1; never called from UI | Delete method |
| `logThirtyMinSolve()` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L476-L488) | Never called anywhere | Delete method |
| `toggleLangBlock(blockKey, defaultMinutes)` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L548-L557) | Replaced by `ScheduleBlockEntity`; never called | Delete method |
| `softDeleteSession(sessionId)` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L713-L719) | Only `ProgressViewModel.softDeleteSession` is wired in `KenjiAppShell` | Delete method |
| `clearStatusMessage()`, `statusMessage` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L144) | `TransientTodayState.statusMessage` is never written or read | Remove field & method |
| `tierBlockTemplates`, `TierBlockTemplate`, `blockTemplatesFor(...)` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L67-L71) | Never read in `TodayScreen.kt` (only mocked in `KenjiPreviews.kt`) | Remove from `TodayUiState` & `TodayViewModel` |
| `TodayUiState.timerElapsedSec` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L139) | Stale snapshot at `combine` time; `ActiveTimerChip` & `TimerSheetContent` compute live elapsed from `timerStartedAtMs` | Remove field |
| `TodayUiState.videoSec`, `solveSec` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L94-L95) | Computed in `combine` but unused in `TodayScreen.kt` | Keep **only** if used for the 2:1 balance bar (Section 6.1), else remove |
| `logBacklogBlock` | [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt#L646-L648) | Redundant 1-line alias for `confirmScheduleBlock` | Replace with `confirmScheduleBlock(..., loggedAtMsOverride)` |
| `linkedQuickLogBlock` | [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L183) | Set to `null` and never assigned non-null; `QuickLogSheetContent` `linkedBlock != null` branch is unreachable | Wire to Hero/Backlog "Edit & Log" or remove |

### 1.2 UI Truncation, Clipping & Button Inconsistencies
1. **Button Truncation (`TimerSheetContent`):**
   - `CBSE_MODE_OPTIONS.take(3)` ([TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L2392-L2401)) squeezes `"Solve (Pen)"`, `"Solve (No Pen)"`, and `"Video"` into a single 3-column `Row` (~101dp per chip on a 360dp phone). `"Solve (No Pen)"` and `"Solve (Pen)"` clip with ellipsis.
2. **Button Wall & Truncation (`QuickLogSheetContent`):**
   - `CBSE_MODE_OPTIONS.chunked(3)` ([TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L1780-L1801)) creates a dense 3×3 grid where `"Solve (No Pen)"` and `"NCERT / Formula"` truncate, and `OTHER_PRESET_OPTIONS` truncates `"Tooling / Setup"`.
   - `DURATION_PRESETS` + `"Custom"` ([TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L1919-L1945)) mixes `weight(1f)` chips with an unweighted `"Custom"` chip, making widths uneven.
3. **Cramped `BacklogMakeupSheetContent` Row:**
   - [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L2273-L2318) puts `title` + `"Skip Today"` + `"Log Now"` in one horizontal `Row`, squeezing `block.title` to ~110dp on 360dp devices.
4. **Inconsistent Button Heights & Styles:**
   - `KenjiCapsuleButton` is `52.dp` (`RoundedCornerShape(26.dp)`), while `QuickLogSheetContent` `Save` ([TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L1983)) and `ScheduleEditorSheetContent` `Add Block` ([TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L1644)) duplicate custom `Row` buttons.
   - `ScheduleEditorSheetContent` action icons (`ArrowUp`, `ArrowDown`, `On/Off`, `Trash2` at `32.dp`–`34.dp`, lines `1561–1611`) are below the `44.dp` minimum touch target.
   - `LiquidChip` `minHeight` varies ad-hoc across sheets (`36.dp`, `40.dp`, `44.dp`).

### 1.3 Adreno 610 Compose Performance Audit
1. **`Modifier.liquidPress` uses `Modifier.composed` (`LiquidComponents.kt`):**
   - [LiquidComponents.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/LiquidComponents.kt#L207-L243) wraps every button and chip in `Modifier.composed { ... }`, creating per-node subcompositions.
   - **Fix:** Migrate `liquidPress` to `ModifierNodeElement` + `DelegatingNode` (`DrawModifierNode` + `PointerInputModifierNode` + `CompositionLocalConsumerModifierNode`) with persistent `Animatable`s launched in `onAttach()`, eliminating subcomposition overhead.
2. **1-Second Ticker Recomposition Scope (`TimerSheetContent` & `ActiveTimerChip`):**
   - [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt#L2347-L2364) stores `liveElapsedSec` at the top of `TimerSheetContent`, recomposing the entire sheet (including all mode/subject chips) every second.
   - **Fix:** Isolate the 1-second `LaunchedEffect` inside a leaf `@Composable fun StudyTimerDial(startedAtMs: Long, targetSec: Int, ...)` and pass a `() -> Float` progress lambda into `Modifier.drawWithCache` so only the `Text` readout recomposes and only the `onDrawBehind` pass runs every second.
3. **Custom Drawing Rule (`drawWithCache`):**
   - For the redesigned timer dial, never allocate `Stroke`, `Brush`, or tick `Offset`s inside `onDrawBehind` or a bare `Canvas`. Compute geometry and `Stroke` objects once inside `Modifier.drawWithCache { ... }` and read the elapsed progress inside `onDrawBehind { ... }`.

---

## 2. Visual `StudyTimer` Clock Redesign (`TimerSheetContent`)

Replace the cramped text readout + truncated 3-chip row with a calm, editorial dial:

### 2.1 `StudyTimerDial` Composable (`192.dp` diameter)
- **Implementation (`Modifier.drawWithCache`):**
  - Cache `trackStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)`, `arcStroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)`, `tickStroke = 1.5.dp.toPx()`, and 12 radial tick `Offset` pairs once per size change.
  - Inside `onDrawBehind`:
    - Draw full circle track in `KenjiColors.SurfaceInset` / `HairlineSubtle`.
    - Draw 12 subtle radial ticks (`Muted` for minor, `HairlineTop` for 12/3/6/9).
    - Draw progress arc (`startAngle = -90f`, `sweepAngle = 360f * progressProvider()`) in `KenjiColors.Sage`.
- **Center Readout (isolated leaf composable):**
  - `KenjiTabular` (`38.sp`, `Bold`, `KenjiColors.Primary`) formatted via `KenjiFormatters.formatChronometer(elapsedSec)`.
  - Sub-label in `MaterialTheme.typography.labelMedium` (`KenjiColors.Secondary`): e.g. `"Math · Pen > Screen"` or `"3-hr Mock · 180m"`.

### 2.2 Clean Mode & Subject Controls (Zero Truncation)
- **3-Mode `KenjiSegmentedControl`:**
  - `Pen > Screen` (`SessionKind.SOLVE_PEN`, target = active CBSE block or `60m`)
  - `3-hr Mock` (`SessionKind.MOCK`, target = `180m`)
  - `Language` (`SessionKind.IMMERSION`, target = `30m`)
- **Subject Selector (shown when `Pen > Screen` or `3-hr Mock` is selected):**
  - Single-row `horizontalScroll` strip of `LiquidChip`s (`minHeight = 44.dp`, `contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)`) for `Math`, `Chem`, `Phys`, `CS`, `Eng`, `Paint`. No 3-column squeezing.
- **Footer Actions (`52.dp` height):**
  - Idle: Full-width `KenjiCapsuleButton(text = "Start Timer", isPrimary = true)`.
  - Running: `KenjiCapsuleButton("Discard", isPrimary = false, weight(1f))` + `KenjiCapsuleButton("Finish & Log", isPrimary = true, weight(1f))` (or `Sage` accent capsule).

---

## 3. Un-Cluttered `QuickLog` UX Redesign (`QuickLogSheetContent`)

Eliminate the 3×3 button grid and uneven duration row in favor of a scannable, editorial layout:

1. **3-Tab `KenjiSegmentedControl`:** `CBSE` | `Language` | `Other`.
2. **CBSE Subject Strip:**
   - Replace the 2×3 grid with a clean `horizontalScroll(rememberScrollState())` row of `LiquidChip`s (`Math`, `Chem`, `Phys`, `CS`, `Eng`, `Paint`, `minHeight = 44.dp`, `16.dp` horizontal padding).
3. **Vertical List-Card Activity Selector (`KenjiInsetGroup`):**
   - Replace all `chunked(3)` activity grids with a single `KenjiInsetGroup(cornerRadius = 16.dp)` of clean `52.dp` rows (`Icon` + `Title` + `1-line hint` + `Sage` check/dot):
     - **CBSE:**
       - `Pen > Screen` (`SOLVE_PEN`) — *"Written problem solving (counts 2:1)"*
       - `Mental / Oral` (`SOLVE_NO_PEN`) — *"Reading solutions without pen"*
       - `Video Lecture` (`VIDEO`) — *"Requires 2:1 pen solving"* (subtle `Terracotta` dot)
       - `Mock Exam` (`MOCK`) — *"Timed paper (counts toward pen)"*
       - `Review / NCERT` (`REVIEW` / `CONCEPT`) — *"Error log review or NCERT formulas"*
       - `Custom` (`CUSTOM`) — *"Other CBSE study"* (expands `KenjiTonalField`)
     - **Language:**
       - `Anki` (`ANKI`) — *"Due reviews first (22m brake)"*
       - `Immersion` (`IMMERSION`) — *"Audio-first CI, walks or PC"*
       - `Reading` (`READING`) — *"Audio-first text + Yomitan"*
       - `Output` (`OUTPUT`) — *"Shadowing, speaking, or -요 texting"*
       - `Custom` (`CUSTOM`) — *"Other language practice"*
     - **Other:**
       - `Reading`, `Tooling / Setup`, `Exercise`, `Planning`, `Custom` — clean 1-line rows, zero truncation.
4. **Even Duration & Mode Rows:**
   - Duration: 5 equal `weight(1f)` chips (`15m`, `30m`, `45m`, `60m`, `Other`) — tapping `Other` reveals numeric `KenjiTonalField`.
   - Mode Tag: 4 equal `weight(1f)` chips (`Normal`, `Crunch`, `Floor`, `Rest`).
   - Footer: `KenjiCapsuleButton("Close", isPrimary = false)` + `Sage` primary `Save ${finalMinutes}m` button (`52.dp` height, unified style).

---

## 4. Intuitive `Earlier Today` + `Log Now` vs `At Scheduled Time`

Currently `TodayRepository.logStudySession` hardcodes `loggedAtMs = clock.nowEpochMs()` and `loggedHourIst` from `nowMs`, which misattributes morning/midday blocks logged later in the day.

### 4.1 Domain & Repository Support
- Add `IstDate.epochMsAtIstTime(date: IstDate, hhmm: String): Long?` (parses `"HH:mm"` in `IstDate.IST_ZONE` on `date.toLocalDate()`).
- Extend `TodayRepository.logStudySession(...)` and `TodayViewModel.quickLog(...)` / `confirmScheduleBlock(...)` with:
  ```kotlin
  loggedAtMsOverride: Long? = null
  ```
  When non-null, set `loggedAtMs = loggedAtMsOverride` and `loggedHourIst = Instant.ofEpochMilli(loggedAtMsOverride).atZone(IstDate.IST_ZONE).hour`.

### 4.2 `Earlier Today` (`BacklogMakeupSheetContent`) Redesign
Replace the cramped single-row layout with a **2-line card per waiting block** inside `KenjiInsetGroup`:
- **Row 1:** `${block.startTimeIst} · ${block.title}` (`Primary`, `bodyMedium`) + `${targetMin}m` (`KenjiTabularCounter`, `Secondary`).
- **Row 2 (`44.dp` minHeight, `spacedBy(8.dp)`):**
  - `Skip` (`SurfaceInset`, `Secondary` text) → `onSkipToday(block)`
  - `At ${block.startTimeIst}` (`SurfaceElevated` + `HairlineTop`, `Primary`) → logs with `loggedAtMsOverride = epochMsAtIstTime(todayIst, block.startTimeIst)`
  - `Log Now` (`SageSurface` + `SageRim`, `Sage`) → logs with `clock.nowEpochMs()`

### 4.3 `QuickLogSheetContent` Time Selector
- Add a compact 2-pill row (`Log for Now` vs `At ${linkedBlock?.startTimeIst ?: customTime}`) so manual logs can also be back-dated to the actual IST study hour.

---

## 5. Schedule-Driven Duolingo-Style Notifications

Mirror [DeadlineAlarmScheduler.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/DeadlineAlarmScheduler.kt) and [DeadlineAlarmReceiver.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/DeadlineAlarmReceiver.kt) with `ScheduleAlarmScheduler` + `ScheduleAlarmReceiver`.

### 5.1 Infrastructure
- **Channel:** `KenjiApplication.CHANNEL_SCHEDULE = "kenji_schedule"` (`"Study Schedule"`, `NotificationManager.IMPORTANCE_DEFAULT`).
- **Exact Alarm + Fallback:** `AlarmManager.setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true, falling back to `setAndAllowWhileIdle`.
- **Reschedule Triggers:**
  - `BOOT_COMPLETED`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` in `AndroidManifest.xml`.
  - `TodayViewModel.saveScheduleBlock`, `toggleScheduleBlock`, `deleteScheduleBlock`, and `ScheduleAlarmReceiver` after each ping.
- **Smart Suppression (in `ScheduleAlarmReceiver.onReceive` before `notify`):**
  1. Skip if `block.isEnabled == false` or `daysMask` doesn't match today's IST day (`WEEKDAY` / `WEEKEND`).
  2. Skip if today's `DailyStateEntity.dayMode == REST`.
  3. Skip if already logged today (`loggedSecByBlockId >= block.targetMin * 60 * 0.8`).

### 5.2 Calm, Encouraging Micro-Copy (Never Scolding)
| Block ID | Time (IST) | Notification Title | Body Copy |
|---|---|---|---|
| `sched_morning_anki` | `07:00` | `7:00 AM · Morning Korean Anki (12m)` | *"Due reviews first keeps your streak effortless."* |
| `sched_walks_audio` | `08:30` | `8:30 AM · Walks Audio` | *"Replay audio you already watched—zero extra desk time."* |
| `sched_midday_cbse` | `11:00` | `11:00 AM · CBSE Core (Pen > Screen)` | *"Start with 15m of Math pen-solving. Momentum follows."* |
| `sched_lunch_reading` | `13:30` | `1:30 PM · Lunch Audio-First Reading` | *"Listen along once, then tap unknown words with Yomitan."* |
| `sched_evening_pc` | `17:30` | `5:30 PM · Evening PC Immersion` | *"25–30m of Korean CI + 5m shadowing. Keep it light."* |
| `sched_night_anki` | `21:30` | `9:30 PM · Pre-Sleep Anki Wrap` | *"10m to clear any leftover cards before bed."* |
| Custom blocks | `startTimeIst` | `${startTimeIst} · ${title} (${targetMin}m)` | *"Ready when you are—even 5 minutes counts."* |

### 5.3 1-Tap Notification Actions & Deep-Link
- **Content Intent:** Opens `MainActivity` with `EXTRA_START_TAB = "today"`.
- **Action 1 — `Confirm ${targetMin}m`:** `PendingIntent.getBroadcast` (`ACTION_QUICK_CONFIRM`) → logs session in background (`loggedAtMsOverride` at `block.startTimeIst`) and dismisses notification.
- **Action 2 — `Open Anki` / `Start Timer`:** Launches AnkiDroid (`com.ichi2.anki`) for `ANKI` blocks, or deep-links to `Today` with `EXTRA_OPEN_TIMER = true` for `CBSE`/`IMMERSION` blocks.

---

## 6. Curated `Today` Page Ideas (Grounded in `me.md` & `Schedule.md`)

1. **Inline `Pen > Screen` 2:1 Balance Bar (CBSE Hero Card):**
   - When `block.pillar == Pillar.CBSE`, render a slim `4.dp` two-tone bar (`Sage` for `solveSec` vs `HairlineTop`/`Terracotta` for `videoSec * 2`) directly below `HeroProgressBar` so the 2:1 rule is visible *before* a deficit alert fires.
2. **1-Tap `"Log 7am"` Chip on Single-Item `BacklogStrip`:**
   - When `waitingBlocks.size == 1`, show the block's `startTimeIst` + a direct `At ${startTimeIst}` action chip on `BacklogStrip` itself (tapping the row still opens `Earlier Today`) — turns morning Anki confirmation into 1 tap.
3. **Anki `22m` Brake Ceiling Indicator:**
   - In the `ANKI & LANG` secondary card (and Anki Hero), show `${ankiMin}m / 22m` when Anki > 0m so the `Schedule.md` `>22m → 0 new cards` rule is transparent before hitting the lock.
4. **Quiet Evening Wrap-Up State (`>= 21:30` IST & `waitingBlocks.isEmpty()`):**
   - Replace `"All caught up"` in `BacklogStrip` with a calm 1-line summary: `"Today · ${cbseMin}m CBSE · ${langMin}m Korean"` in `KenjiColors.Secondary`.
