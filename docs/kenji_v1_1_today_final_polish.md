# Kenji Today v1.1 — Final Comprehensive Polish Spec

> [!NOTE]
> Final polish pass for **Today** covering alternating streak freezes, morphing Note ↔ Custom Time, simplified Anki UI, smooth draggable schedule with adaptive time, and human notification copy.
> Grounded in [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodaySchedulePlanner.kt](file:///mnt/G/Kenji/android/core-domain/src/main/kotlin/com/kenji/domain/engine/TodaySchedulePlanner.kt), [Theme.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/Theme.kt), [LiquidComponents.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/LiquidComponents.kt), and [ScheduleAlarmReceiver.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/platform/ScheduleAlarmReceiver.kt).

---

## 1. Alternating Streak Freeze (`2 -> 1 -> 2 -> 1`) + Multi-Week Streak Sheet

### 1.1 Domain Rules (`TodaySchedulePlanner.kt` & `TodayRepository.kt`)
- **Day State Enum (`StreakDayState`):**
  - `ACTIVE`: `studySec >= 120 || ankiSec >= 120 || ankiReviews > 0 || modeTag == REST`
  - `FROZEN`: Missed day covered by an active freeze window
  - `MISSED`: Missed day after freeze allowance is exhausted
  - `UPCOMING`: Future IST date (`date > todayIst`)
- **Alternating Freeze Algorithm (`2 -> 1 -> 2 -> 1...`):**
  - Walk chronologically from the earliest recorded date up to `todayIst`:
    - Maintain `currentStreak = 0`, `freezeAllowance = 2` (starts at 2), `consecutiveFrozen = 0`, `usedFreezeInSegment = false`.
    - On `ACTIVE` day:
      - `currentStreak += 1`
      - If `usedFreezeInSegment` is `true`, toggle `freezeAllowance = if (freezeAllowance == 2) 1 else 2` and reset `usedFreezeInSegment = false`.
      - Reset `consecutiveFrozen = 0`.
    - On non-`ACTIVE` day (skipping `todayIst` if day hasn't ended yet, unless evaluating historical):
      - If `currentStreak > 0 && consecutiveFrozen < freezeAllowance`:
        - Mark day `FROZEN` (does **not** increment `currentStreak`, keeps streak alive).
        - `consecutiveFrozen += 1`, `usedFreezeInSegment = true`.
      - Else:
        - Mark day `MISSED`, `currentStreak = 0`, `consecutiveFrozen = 0`, `usedFreezeInSegment = false`, `freezeAllowance = 2`.
- **`StreakEvaluation` Model:**
  - `val dayStatesByIso: Map<String, StreakDayState>` (covers up to 90 days back so multi-week browsing is instant)
  - `val nextFreezeAllowance: Int` (`1` or `2` — shown subtly in `StreakSheetContent` as `"Freeze buffer: ${nextFreezeAllowance}d"`)
  - `StreakStatus.FROZEN` when `todayIst` is not yet `ACTIVE` and yesterday used/is within freeze, or `PROTECTED` when `REST`/freeze active.

### 1.2 Visual Tokens (`Theme.kt`) & Header Alignment
- **New Cool-Slate Freeze Tokens in `KenjiColors`:**
  - `val Frozen = Color(0xFF8FA4B8)`
  - `val FrozenSurface = Color(0xFF1E2329)`
  - `val FrozenRim = Color(0xFF36424F)`
- **Dot Rendering:**
  - `ACTIVE` → `KenjiColors.Sage` filled circle
  - `FROZEN` → `KenjiColors.Frozen` filled circle (or `FrozenSurface` + `FrozenRim` border)
  - `MISSED` → `HairlineTop` ring
  - `UPCOMING` → `HairlineSubtle` dashed/dimmed ring (`0.4f` alpha)
- **Header Alignment (`TodayHeaderRow`):**
  - Align `StreakPill` (Left) and underlined `DD · YYYY · MMM` date (Right) on the exact same vertical center (`verticalAlignment = Alignment.CenterVertically` in a `Row(minHeight = 52.dp)`), with the `"Good morning"` / `"Done for today"` greeting tucked cleanly below the right-hand date underline.

### 1.3 Multi-Week `StreakSheetContent`
- Add `weekOffset by remember { mutableIntStateOf(0) }` (`0` = current Mon–Sun week, `-1`, `-2`, ... = past weeks, `+1` = next week).
- Header row inside the 7-day `KenjiInsetGroup`: **`<`** (`Lucide.ChevronLeft`, `44.dp`) | **`Dec 21 – Dec 27`** (or `"This Week"` / `"Next Week"`) | **`>`** (`Lucide.ChevronRight`, `44.dp`, enabled up to `weekOffset < 1`).
- Smooth `AnimatedContent` horizontal slide when switching weeks.

---

## 2. Morphing Note ↔ Custom Time & Fluid `KenjiDropdown`

### 2.1 Morphing `Note` ↔ `Custom Time` (`QuickLogSheetContent` & `BacklogMakeupSheetContent`)
- **Remove `"Using current time"` text box completely.**
- When `LogTimingMode.LOG_NOW` is active:
  - `Note` (`KenjiTonalField`) occupies **100% width** (`weight(1f)`).
  - `Custom Time` (`HH:mm` input) collapses smoothly to `0.dp` width / `0f` alpha (or sits in a single `Row` where `timeFieldWeight` animates `0.001f -> 0.36f` via `animateFloatAsState(KenjiMotion.expressiveSpring)`).
- **Zero-Crash Implementation Pattern:**
  - Never wrap `BasicTextField` inside `AnimatedVisibility(expandVertically)` + `animateContentSize`.
  - Keep **one constant-height `Row(height = 68.dp)`**:
    - Left (`Modifier.weight(1f)`): `KenjiTonalField(value = noteText, ...)` — naturally narrows as the right sibling expands!
    - Right: `AnimatedVisibility(visible = timingMode == CUSTOM_TIME, enter = fadeIn(tween(150)) + expandHorizontally(KenjiMotion.expressiveSpring), exit = fadeOut(tween(120)) + shrinkHorizontally(KenjiMotion.expressiveSpring))` wrapping a fixed-width `112.dp` `KenjiTonalField(value = customTimeText, label = "Time", placeholder = "07:00")`.
  - Validation error (`"Invalid HH:mm"`) renders in a fixed-height `16.dp` slot below the `Row` (using `alpha` rather than adding/removing layout height).

### 2.2 Fluid `KenjiDropdown` (`LiquidComponents.kt`)
- Inside `KenjiDropdown`'s `Popup`:
  - Wrap the menu `Column` in `MutableTransitionState(false).apply { targetState = true }` + `AnimatedVisibility` (or `animateFloatAsState` on `scaleY`, `alpha`, and `translationY`) with `transformOrigin = TransformOrigin(0.5f, 0f)` inside `Modifier.graphicsLayer { ... }` using `KenjiMotion.expressiveSpring` so the menu unfurls smoothly downward from the trigger.

---

## 3. Intuitive Anki Card & `AnkiConfirmSheetContent`

- **Remove** the 3 cryptic deck buttons (`Korean`, `Korean Extra`, `Korean Mine`) from `AnkiConfirmSheetContent`.
- **Clean Single-Deck UX:**
  - Show **1 active deck** (`AnkiDeckMapper.toDisplayName(activeDeck)`, e.g. **`Korean · 500 Words`**) + live due count (**`14 due`** in `KenjiTabularCounter`).
  - If `deckOptions.size > 1`, allow switching via **one compact `KenjiDropdown`** (`Korean · 500 Words (14) ▾`) — zero multi-button row.
  - Remove redundant subtitle clutter; keep only:
    1. Header: `"Confirm Anki"` + `14 due`
    2. Compact `Minutes` / `Reviews` / `New Cards` / `Lapses` fields
    3. `Close` + `Confirm` `KenjiCapsuleButton`s (`52.dp`).
- **Hero Anki Card (`TimeAwareHeroCard`):**
  - Clean 2-action row: **`Open Anki`** (`LiquidButtonStyle.SECONDARY`) + **`Confirm 12m`** (`SageSurface` + `SageRim`).

---

## 4. Working Draggable `Daily Schedule` + Adaptive Time + Long-Press Edit

### 4.1 Fix Stuck Drag-and-Drop (`ScheduleEditorSheetContent`)
- **Root Cause:** `localBlocks.forEachIndexed { idx, b -> ... pointerInput(b.id, localBlocks.size) }` lacked `key(b.id)` AND passed `localBlocks.size` as a `pointerInput` key, causing Compose to reuse slots and cancel/restart `detectVerticalDragGestures` mid-drag!
- **Fix:**
  1. Wrap each row in **`key(b.id)`**.
  2. Key `pointerInput(b.id)` **only** on `b.id` (never `idx` or `localBlocks.size`), reading `currentBlocks by rememberUpdatedState(localBlocks)` and `currentOnReorder by rememberUpdatedState(onReorderBlocks)`.
  3. Keep `draggedId by remember { mutableStateOf<String?>(null) }` and `dragOffsetY by remember { mutableFloatStateOf(0f) }`, applying `Modifier.zIndex(if (isDragged) 2f else 0f).graphicsLayer { translationY = if (isDragged) dragOffsetY else 0f; scaleX = if (isDragged) 1.02f else 1f; scaleY = if (isDragged) 1.02f else 1f }`.

### 4.2 Adaptive Time & Window on Reorder
- When a block is dropped at new index `newIdx` in `localBlocks`, automatically adapt its `window` and `startTimeIst` based on its neighbors:
  - Interpolate between `prev?.startTimeIst` and `next?.startTimeIst` (midpoint rounded to nearest 5 minutes, clamped `[05:00..23:30]`), or if moved to index `0` use `(nextTime - 60m).coerceAtLeast(06:00)`, or if moved to `lastIndex` use `(prevTime + 60m).coerceAtMost(22:30)`.
  - Recompute `window = TodaySchedulePlanner.windowFor(newTime)`.
  - Persist both updated `sortOrder` and adapted `window` + `startTimeIst` in `TodayViewModel.reorderScheduleBlocks(...)`.

### 4.3 Long-Press to Edit & Clean `Add / Edit Block` Form
- Replace `.clickable { ... }` on each schedule row with `Modifier.combinedClickable(onClick = { ... }, onLongClick = { ... })` (haptic feedback + opens edit form).
- **Clean `Add / Edit Block` Form (inside `AnimatedContent(targetState = showForm)`):**
  - `Block Title` (`KenjiTonalField`)
  - Side-by-side `Start Time` (`HH:mm`, strictly validated) + `Minutes` (`KenjiTonalField`, numeric)
  - 2-column `KenjiDropdown` row: **`Category`** (`Study` | `Language` | `Others`) | **`Repeat`** (`Every day` | `Weekdays` | `Weekends`) — replacing the heavy segmented controls and 6-button target preset row!
  - `Delete Block` (`TerracottaSurface`, shown when editing) + `Cancel` / `Save Block` `KenjiCapsuleButton`s.

---

## 5. Human, Non-AI Notification Copy (`ScheduleAlarmReceiver.kt`)

Replace AI-sounding copy with short, natural, human reminders:

| Trigger | Notification Title | Body Copy |
|---|---|---|
| `sched_morning_anki` (`07:00`) | `Morning Anki · 12m` | `"Clear your due cards first."` |
| `sched_walks_audio` (`08:30`) | `Walks Audio · 55m` | `"Replay audio you already watched."` |
| `sched_midday_cbse` (`11:00`) | `CBSE Study · 11:00` | `"Time for a quick solve session."` |
| `sched_lunch_reading` (`13:30`) | `Lunch Reading · 20m` | `"Listen along, then check new words."` |
| `sched_evening_pc` (`17:30`) | `Evening Korean · 30m` | `"Watch a video and shadow for 5m."` |
| `sched_night_anki` (`21:30`) | `Pre-sleep Anki · 21:30` | `"Wrap up any leftover cards."` |
| Evening nudge (`20:00`, if unlit) | `8:00 PM` | `"Still time to log a quick session today."` |
| Custom block | `${block.title} · ${block.startTimeIst}` | `"${block.targetMin}m block starting now."` |
