# Kenji Today v2.4 — Polish, Life & Flow Spec

> [!NOTE]
> Resolves the `Today` page audit findings (P0/P1) and elevates the visual craft, motion language, and sheet ergonomics while staying strictly within the 4-color palette ([Theme.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/Theme.kt)).
> Grounded in [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt), [KenjiAppShell.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/KenjiAppShell.kt), and [kenji_v2_3_today_ux.md](file:///mnt/G/Kenji/docs/kenji_v2_3_today_ux.md).

---

## 1. Giving `Today` Life & Vitality (Zero Clutter, 4-Color Palette)

### 1.1 Living Time-of-Day Header & Hero Rhythm
- **Editorial `Newsreader` Time-Rhythm Greeting (Right-aligned under Date or Left above Hero):**
  - Derive a quiet 2–3 word editorial greeting from `state.schedulePlan.window` (and `allBlocksDone`):
    - `MORNING` → `"Quiet morning"`
    - `MIDDAY` → `"Deep work window"`
    - `EVENING` → `"Evening immersion"`
    - `NIGHT` → `"Wind-down wrap"`
    - All blocks done → `"Day complete"` (tinted `KenjiColors.Sage`)
  - Render in `KenjiSerif` (`13.sp`, `FontWeight.Normal`, `KenjiColors.Secondary`) right below the `DD · YYYY · MMM` underlined date so the top bar feels alive and human without adding a single extra card.
- **Animated `HeroProgressBar` & Calm Completion State:**
  - Animate `progress` with `animateFloatAsState(targetValue = progress, animationSpec = KenjiMotion.SmoothSpring, label = "hero_progress")`.
  - Pass the animated `Float` via `Modifier.drawWithCache` / `drawBehind` (`drawRoundRect` width `size.width * animProgress`) so the bar glides smoothly on `Confirm` / `Save` without recomposing `TimeAwareHeroCard`.
  - When `block.isCompleted`: tint the Hero's `NOW · ...` dot `KenjiColors.Sage`, switch the progress bar to full `Sage`, and show a crisp `Check` + `"Confirmed"` badge in `SageSurface` + `SageRim`.

### 1.2 Fluid Motion Language
- **Directional Tab Transitions ([KenjiAppShell.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/KenjiAppShell.kt#L175-L187)):**
  - Replace the static `scaleIn + fadeIn` with directional horizontal slide + fade based on `targetState.ordinal > initialState.ordinal`:
    - Forward (`target > initial`): `slideInHorizontally(spring) { it / 8 } + fadeIn(SmoothSpring)` togetherWith `slideOutHorizontally(spring) { -it / 8 } + fadeOut(SmoothSpring)`.
    - Backward (`target < initial`): mirrored sign (`-it / 8` → `+it / 8`).
    - Keep `reduceMotion` fallback (`EnterTransition.None togetherWith ExitTransition.None`).
- **`AnimatedVisibility` on Expanding Content:**
  - Wrap all conditional/expanding panels (Custom Time `HH:mm` input, `Video` 2:1 hint, `Custom` activity label field, `ScheduleEditor` inline form) in `AnimatedVisibility(enter = fadeIn() + expandVertically(KenjiMotion.expressiveSpring), exit = fadeOut() + shrinkVertically(KenjiMotion.expressiveSpring))`.
- **Smooth `animateContentSize` on All Sheets:**
  - Ensure `TimerSheetContent`, `QuickLogSheetContent`, `BacklogMakeupSheetContent`, `ScheduleEditorSheetContent`, `AnkiConfirmSheetContent`, and `StreakSheetContent` all apply `Modifier.animateContentSize(animationSpec = KenjiMotion.expressiveSpring)` on their root `Column`.

### 1.3 Plain-English Mode Clarity
- Keep `Normal / Crunch / Floor / Rest` as tags, and add a 1-line helper caption below the 4-stop `KenjiSegmentedControl` (updates dynamically for the selected `DayMode`):
  - `Normal` → *"Standard daily targets"*
  - `Crunch` → *"Tight day — essentials only"*
  - `Floor` → *"2-minute minimum to keep streak"*
  - `Rest` → *"Recovery day — streak protected"*

---

## 2. `Waiting` & `Custom Time` Rules (Fixes P0s)

### 2.1 Default to `Log Now` + Per-Block `startTimeIst` Binding
- **`Waiting` (`BacklogMakeupSheetContent`) Defaults to `Log Now`:**
  - Fix the multi-block `07:00` bug: each block row in `Waiting` binds its **own** `block.startTimeIst` when `LogTimingMode.CUSTOM_TIME` is selected (never a single shared hardcoded `"07:00"` state).
  - When `LogTimingMode.LOG_NOW` is selected (default), tapping `Log` on any row uses `clock.nowEpochMs()` and `logSource = "LOG_NOW"`, `timeVarianceMin = 0`.
  - When `LogTimingMode.CUSTOM_TIME` is selected, each row displays/uses its own editable or pre-filled `block.startTimeIst` (or a per-block override map `customTimeByBlockId[block.id] ?: block.startTimeIst`).

### 2.2 Remove Variance Chips + Automatic Odd-Minute Variation
- **Remove `Exact / ±15m / ±30m / ±1h` chips completely** from both `Waiting` and `QuickLog`.
- **Automatic Odd-Minute Variation on `CUSTOM_TIME`:**
  - When `logSource == "CUSTOM_TIME"`, parse the validated `HH:mm` (`hour in 0..23`, `minute in 0..59`).
  - If `minute % 2 == 0` (even), automatically shift by `+1` minute (or `+3` if preferred; e.g. `07:00` → `07:01`, `23:58` → `23:59`; if `minute == 59` keep `59` since `59` is already odd) and record `timeVarianceMin = 1` (or `3` — always odd `> 0`, e.g. `1` when shifted by `+1m`, `3` when already odd or shifted by `+3m`, so `time_variance_min` is **strictly odd** for `CUSTOM_TIME` and `0` for `LOG_NOW`).
  - **Recommended deterministic rule:**
    - `val adjustedMinute = if (minute % 2 == 0) (minute + 1).coerceAtMost(59) else minute`
    - `val varianceMin = if (minute % 2 == 0) 1 else 3` (always odd, unmistakably separating `CUSTOM_TIME` from `LOG_NOW` where `timeVarianceMin == 0`).
- **Strict `HH:mm` Validation (Fixes P0 Silent Parse Failure):**
  - Validate with `Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")` (or `hour in 0..23 && minute in 0..59` after parsing).
  - When `LogTimingMode.CUSTOM_TIME` is active and `HH:mm` is invalid:
    - Show inline `KenjiColors.Terracotta` helper `"Enter valid time (HH:mm)"`.
    - Disable `Save` / `Log` button (`enabled = false`) — **never** silently fall back to `nowMs` or `12:00`.

---

## 3. Readable, Uncrushed `ScheduleEditorSheetContent` (Fixes P1)

- **Remove `"IST"` & Format Jargon:**
  - Sheet title: `"Daily Schedule (IST)"` → **`"Daily Schedule"`**.
  - Form field label: `"Start (HH:mm)"` → **`"Start Time"`** (placeholder `"07:00"`, still strictly validated `00:00..23:59` before enabling `Save Block`).
- **Clean 2-Line Block Card (`KenjiInsetGroup`):**
  - **Left (`Modifier.weight(1f)`):**
    - Line 1: `${b.startTimeIst} · ${b.targetMin}m` (`KenjiTabularCounter`, `12.sp`, `KenjiColors.Secondary`)
    - Line 2: `${b.title}` (`bodyMedium`, `FontWeight.Medium`, `KenjiColors.Primary`, `maxLines = 1`, `overflow = TextOverflow.Ellipsis` — full width, zero squeezing!)
  - **Right:** Only the **`On` / `Off` toggle pill** (`minHeight = 36.dp`, wrapped in `48.dp` touch target).
- **Move `Move Up` / `Move Down` / `Delete` Inside Tap-to-Edit Form:**
  - Tapping any block card opens the inline edit form (animated with `AnimatedVisibility`), which includes a clean utility row at the bottom of the form:
    - `Move Up` (`ArrowUp`), `Move Down` (`ArrowDown`), and `Delete` (`Trash2` in `TerracottaSurface` + `TerracottaRim`), all with `44.dp` minimum height.

---

## 4. Compact, Non-Scrollable `QuickLogSheetContent` (Fixes P1 Vertical Bloat)

Keep `QuickLogSheetContent` fitting comfortably on a 360dp phone **without** turning into a long scrolling list:

1. **3-Tab `KenjiSegmentedControl`:** `Study` | `Language` | `Others`.
2. **Compact Popover `DropdownMenu`s (Zero Height Expansion):**
   - **Tab 1 — `Study`:** Single `Row(spacedBy(10.dp))` with **2 equal `weight(1f)` compact selector pills** (`48.dp` height, `SurfaceInset` + `HairlineSubtle` border):
     - Left: **`Math (041) ▾`** → opens a styled `DropdownMenu` (`KenjiColors.SurfaceElevated` background) listing the 6 subjects (`Math`, `Chem`, `Phys`, `CS`, `Eng`, `Paint`).
     - Right: **`Solve (Pen) ▾`** → opens a styled `DropdownMenu` listing the 7 types (`Solve (Pen)`, `Solve (No Pen)`, `Video`, `Mock Exam`, `Review`, `NCERT / Formula`, `Custom`).
   - **Tab 2 — `Language` & Tab 3 — `Others`:** Single full-width selector pill (`48.dp` height):
     - `Language`: **`Anki ▾`** (`Anki`, `Immersion`, `Reading`, `Output`, `Custom`).
     - `Others`: **`Reading ▾`** (`Reading`, `Tooling / Setup`, `Exercise`, `Planning`, `Custom`).
   - Only `Custom` (revealing `KenjiTonalField`) or `Video` (1-line `Terracotta` `"2:1 Pen solving required"` caption) expands inline via `AnimatedVisibility`.
3. **Duration `Slider` (`5m..180m`, `5m` steps):**
   - Compact header (`"Duration"` + `"${durationMin}m"` in `22.sp` `KenjiTabular`) + `Slider`.
4. **Compact `Mode` Selector:**
   - 4-stop `KenjiSegmentedControl` (`Normal` | `Crunch` | `Floor` | `Rest`) + 1-line helper caption.
5. **Compact `Log Now` / `Custom Time` Toggle:**
   - 2-stop `KenjiSegmentedControl` (`Log Now` | `Custom Time`); `Custom Time` expands a single compact `HH:mm` `KenjiTonalField` (strictly validated, no variance chips).
6. **1-Line `Note` + `Close` / `Save ${durationMin}m` `KenjiCapsuleButton`s (`52.dp`).**

---

## 5. P0/P1 Audit Cleanup Checklist
- Delete dead `TodayUiState.timerElapsedSec` & `TodayViewModel` `langBlocks` dead references if unused.
- Ensure `QuickLogSheetContent` `HH:mm` and `ScheduleEditorSheetContent` `startTimeIst` both use the shared `parseStrictIstTime(input: String): LocalTime?` validator so invalid times disable `Save` instead of silently failing.
