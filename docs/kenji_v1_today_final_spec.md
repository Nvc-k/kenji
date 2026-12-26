# Kenji Today v1.0 — Final UX, Motion & Adaptive Backlog Spec

> [!NOTE]
> Final implementation-ready specification for **Today**, combining high-craft UX upgrades with root-cause crash/lag fixes.
> Grounded in [TodayScreen.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/today/TodayScreen.kt), [TodayViewModel.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/viewmodel/TodayViewModel.kt), [LiquidComponents.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/LiquidComponents.kt), [TodaySchedulePlanner.kt](file:///mnt/G/Kenji/android/core-domain/src/main/kotlin/com/kenji/domain/engine/TodaySchedulePlanner.kt), [KenjiAppShell.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/KenjiAppShell.kt), and [MainActivity.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/MainActivity.kt).

---

## 1. Simple Warm Greetings

Replace AI-sounding phrases (`"Quiet morning"`, `"Deep work window"`, `"Wind-down wrap"`) in the top-right `KenjiSerif` (`13.sp`) subtitle below the underlined date with simple, human greetings:

| Condition (IST) | Greeting Text | Color |
|---|---|---|
| All enabled today blocks completed | `"Done for today"` | `KenjiColors.Sage` |
| `05:00 – 11:59` (`MORNING`) | `"Good morning"` | `KenjiColors.Secondary` |
| `12:00 – 16:59` (`MIDDAY`) | `"Good afternoon"` | `KenjiColors.Secondary` |
| `17:00 – 20:59` (`EVENING`) | `"Good evening"` | `KenjiColors.Secondary` |
| `21:00 – 04:59` (`NIGHT`) | `"Night"` | `KenjiColors.Secondary` |

---

## 2. Zero-Lag `Log Now` ↔ `Custom Time` & `SheetPortalState` Fix

### 2.1 Eliminate `SideEffect` Churn in `KenjiSheetOverlay` ([LiquidComponents.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/ui/LiquidComponents.kt#L621-L658))
- **Root Cause:** `SideEffect { portal.upsert(entryKey, ...) }` allocates a new `Entry` and mutates `entries` (`mutableStateMapOf`) on *every* parent recomposition, forcing `KenjiSheetHost` to recompose open sheets and `BasicTextField`s continuously.
- **Fix:**
  - Make `SheetPortalState.Entry` a `@Stable` class with `var visible by mutableStateOf(visible)`, `var onDismiss by mutableStateOf(onDismiss)`, `var onProgressChange by mutableStateOf(onProgressChange)`, and `var content by mutableStateOf(content)`.
  - Register `entryKey` once in `DisposableEffect(portal, entryKey)` (`portal.register(entryKey, entry)` / `onDispose { portal.remove(entryKey) }`).
  - Update `entry.visible = visible` inside `LaunchedEffect(visible)` (and update callback/content refs without touching `portal.entries` map keys).

### 2.2 Collision-Free `LogTimingSelector` & Scroll Safety
- **Root Cause:** Nesting `animateContentSize` on the sheet `Column` + `AnimatedVisibility(expandVertically)` around `BasicTextField` (`KenjiTonalField`) causes competing layout passes and IME/focus frame drops on `Log Now` ↔ `Custom Time`.
- **Fix:**
  - Remove `AnimatedVisibility(expandVertically)` around the `HH:mm` `KenjiTonalField`.
  - Keep a **fixed-height slot** (`height = 68.dp` when `Custom Time` is active, or `Crossfade(targetState = timingMode, animationSpec = tween(140))` between a compact `"Using current time"` muted caption and the `HH:mm` `KenjiTonalField`) — zero vertical layout thrashing.
  - Wrap `QuickLogSheetContent` root `Column` in `Modifier.verticalScroll(rememberScrollState()).imePadding()` so small viewports never clip when the soft keyboard opens.

---

## 3. Custom Kenji Anchored Dropdown (`KenjiDropdown`)

Replace raw Material `DropdownMenu` in `QuickLogSheetContent` (`Study`: `Subject` + `Type`; `Language`: `Activity`; `Others`: `Type`) with a dedicated **`KenjiDropdown<T>`** in `LiquidComponents.kt`:

- **Anchoring (Zero Misalignment, Zero `onGloballyPositioned` Overhead):**
  - Wrap trigger + popup in a `Box`. Measure trigger height once via `Modifier.onSizeChanged { triggerHeightPx = it.height }` and `triggerWidthPx = it.width`.
  - When expanded, render a Compose `Popup(alignment = Alignment.TopStart, offset = IntOffset(0, triggerHeightPx + gapPx), properties = PopupProperties(focusable = true), onDismissRequest = ...)`.
  - Result: drops down **directly below the trigger** with matching width, cleanly covering controls behind it.
- **Visual Spec:**
  - Container: `SurfaceElevated` (`#2F2E2A`), `RoundedCornerShape(16.dp)`, `1.dp` `HairlineTop` (`#3D3C38`) border, `shadowElevation = 8.dp`.
  - Rows (`48.dp` minHeight, `KenjiHairlineDivider` between items): label in `Primary` (`Sage` + `Lucide.Check` when selected), subtle `SageSurface` highlight on selected row.

---

## 4. Draggable `Daily Schedule` + Consistent `KenjiSwitch`

### 4.1 Vertical Drag-and-Drop Reordering (`ScheduleEditorSheetContent`)
- Remove `ArrowUp` / `ArrowDown` icon buttons completely.
- Add a **`Lucide.GripVertical`** drag handle on the left of each block row (`44.dp` touch target) using `Modifier.pointerInput(blocks) { detectDragGesturesAfterLongPress(...) }` (or `detectVerticalDragGestures` on the handle).
- **Performance:** Track `draggedIndex` and `dragOffsetY` in `mutableFloatStateOf`; apply `Modifier.graphicsLayer { translationY = if (isDragged) dragOffsetY else 0f; scaleX = if (isDragged) 1.02f else 1f; scaleY = if (isDragged) 1.02f else 1f }` so dragging runs in Draw phase at 60fps on Adreno 610. On drag end, commit new `sortOrder` via `onReorderScheduleBlocks(orderedIds: List<String>)`.
- Keep `Delete` inside the tap-to-edit panel (`48.dp` `TerracottaSurface` + `TerracottaRim` button).

### 4.2 Custom `KenjiSwitch` (`LiquidComponents.kt`)
Replace the `On`/`Off` text pill in `ScheduleEditorSheetContent` with a reusable **`KenjiSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit)`**:
- **Track:** `44.dp × 26.dp` `CircleShape`, animated color (`SageSurface` + `1.dp` `SageRim` when `checked`; `SurfaceInset` + `1.dp` `HairlineSubtle` when unchecked).
- **Thumb:** `20.dp` `CircleShape` (`KenjiColors.Sage` when `checked`, `KenjiColors.Muted` when unchecked), animated horizontal translation via `animateFloatAsState(KenjiMotion.PillSpring)` inside `Modifier.graphicsLayer { translationX = ... }`.
- Wrap in `heightIn(min = 48.dp)` for reliable touch targets.

---

## 5. `Waiting` Card Pager (`1 of N`)

Replace the vertical stack of all waiting blocks in `BacklogMakeupSheetContent` (which lags when multiple `KenjiTonalField`s exist) with a **single-card pager**:
- **Header:** `"Waiting"` + **`"${currentPage + 1} of ${waitingBlocks.size}"`** (`KenjiTabularCounter`, `Secondary`) + crisp `<` / `>` `IconButton`s (`Lucide.ChevronLeft` / `Lucide.ChevronRight`, `44.dp` targets) flanking a `HorizontalPager(state = pagerState)` (only **1** active block card + **1** `LogTimingSelector` in composition at a time).
- **Card Content:** `${block.startTimeIst} · ${block.title}` (`titleMedium`, `Primary`), `${remainingMin}m remaining` (`Secondary`), `LogTimingSelector` (`Log Now` default vs `Custom Time` pre-filled with `block.startTimeIst` + strict `HH:mm` validation + odd-minute variance), `Mode` `KenjiSegmentedControl`, and full-width `KenjiCapsuleButton("Log ${remainingMin}m")`.

---

## 6. Adaptive Backlog Credit System (`AdaptiveBacklogEngine` in `:core-domain`)

Solve `planFromScheduleBlocks` ignoring unlinked study by introducing **`AdaptiveBacklogEngine`** (pure Kotlin in `:core-domain`, unit-tested):

### 6.1 Algorithm
- **Inputs:**
  - `todayIst: IstDate`
  - `todayWaitingBlocks: List<TodayScheduleBlock>` (blocks in earlier windows not yet directly linked/completed)
  - `todaySessions: List<StudySessionRecord>` (unlinked `scheduledBlockId == null` sessions + any surplus above linked blocks' `targetSec`)
  - `rollingHistory14d: List<DailyPillarBalance>` (last 14 IST days `[todayIst - 14d .. todayIst - 1d]`: per `(date, pillar)` surplus = `(loggedSec - scheduledTargetSec).coerceAtLeast(0)`)
- **Credit Allocation (Strict Per-Pillar Isolation: `CBSE`, `LANGUAGE`, `OTHER`):**
  1. For each `pillar`, compute `creditPoolSec = todayExtraSec(pillar) + rollingSurplusSec(pillar)`.
  2. Walk `todayWaitingBlocks` matching `pillar` chronologically (`startTimeIst`):
     - `appliedSec = min(block.remainingSec, remainingPoolSec)`
     - Deduct `appliedSec` from `remainingPoolSec`.
     - If `appliedSec >= block.remainingSec` (or `>= 80%` of `targetSec`), mark block as **auto-credited** (removed from active `Waiting` list).
- **Output (`AdaptiveBacklogSummary`):**
  - `rawBacklogSec: Int`
  - `creditedFromTodaySec: Int`
  - `creditedFromRolling14dSec: Int`
  - `netBacklogSec: Int` (`(rawBacklogSec - totalCreditedSec).coerceAtLeast(0)`)
  - `remainingWaitingBlocks: List<TodayScheduleBlock>`
- **Surfacing on `Today` & `Waiting`:**
  - `BacklogStrip`: `"Waiting (${remainingWaitingBlocks.size}) · Net ${netMin}m"` (with subtle `"Credited -${creditedMin}m"` tag in `KenjiColors.Sage` when `totalCreditedSec > 0`).
  - `Waiting` Sheet Header Card (`SurfaceInset`, `14.dp`): **`Net Backlog: Xm`** + **`Credited: -Ym from extra study`** (`Sage`).

---

## 7. High-Value Today Features (Zero Clutter)

### 7.1 Today's Logged Timeline Pill & Sheet
- **Trigger:** Subtle capsule pill right below `BacklogStrip` (or beside `"Waiting"`): **`"Logged today · ${totalLoggedMin}m"`** (`SurfaceInset`, `HairlineSubtle`, `40.dp` height, `Lucide.History`).
- **Sheet (`TodayLoggedTimelineSheetContent`):**
  - Clean `KenjiInsetGroup` list of today's non-deleted `StudySessionEntity`s (sorted newest first by `loggedAtMs`).
  - Each row (`minHeight = 52.dp`):
    - Top line: Title (`subjectId` + `mode` or `customLabel`) + `durationMin`m (`KenjiTabularCounter`, `Primary`).
    - Bottom line: Formatted IST `HH:mm` + **`Log Now`** / **`Custom Time`** badge + **`Mode`** tag (`Normal`/`Crunch`/`Floor`/`Rest`) + truncated `note` (if non-blank).
    - Optional `Trash2` (`softDeleteSession`) action inside tap-to-inspect or trailing icon.

### 7.2 Notification Deep-Link (`EXTRA_OPEN_TIMER`)
- Wire `ScheduleAlarmReceiver` `"Start Timer"` action → `MainActivity` `Intent`:
  - `putExtra(MainActivity.EXTRA_START_TAB, "today")`
  - `putExtra(MainActivity.EXTRA_OPEN_TIMER, true)`
  - `putExtra(MainActivity.EXTRA_TIMER_PILLAR, block.pillar)`
- In [MainActivity.kt](file:///mnt/G/Kenji/android/app/src/main/java/com/kenji/app/MainActivity.kt) (`onCreate` + `onNewIntent`), hoist `pendingOpenTimer` state into `KenjiAppShell` → `TodayScreen` (`LaunchedEffect(pendingOpenTimer)` sets `selectedTab = KenjiTab.TODAY`, opens `TimerSheetContent` pre-selected to `Language`/`Study`/`Others`, and clears the one-shot flag).
