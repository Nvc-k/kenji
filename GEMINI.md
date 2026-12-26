# Kenji Workspace Rules

## Personal Context & Grounding
Kenji is a personal app built around the user's real goals, constraints, and study schedule. Before proposing features, UX flows, or domain models, read:
- [me.md](file:///mnt/G/Life/me.md) — user background, constraints, priorities, and decision framework
- [Schedule.md](file:///mnt/G/Life/hobbies%20and%20fun%20stuff/languages/Schedule.md) — language study schedule, tools (Anki/AnkiDroid/Yomitan), and timelines
- [roadmap_2027.md](file:///mnt/G/Life/roadmap_2027.md) and [study_plan_2028.md](file:///mnt/G/Life/study_plan_2028.md) — when scheduling or study-load trade-offs matter

## Tech Stack
- **Android (`android/`):** Kotlin, Jetpack Compose, Material 3, ViewModel + `StateFlow` (Unidirectional Data Flow), Room + DataStore, Ktor (OkHttp), kotlinx.serialization, Lucide icons (`compose-icons-lucide`).
- **Backend (`backend/`):** TypeScript, Hono on Cloudflare Workers (`wrangler`), D1 SQLite migrations (`backend/migrations/`), Vitest (`npm test`, `npm run typecheck`).

## Android Architecture Standards (from Now in Android)
- **UI:** Pure Jetpack Compose + Material 3; keep composables stateless where possible and hoist state to screen-level `ViewModel`s.
- **State:** Single immutable `UiState` (or sealed state) exposed via `StateFlow`; collect with `collectAsStateWithLifecycle()`.
- **Data:** Repository pattern mediating Room/DataStore (offline-first/local cache) and Ktor remote calls. Never call Ktor or Room directly from composables.
- **Performance:** Follow `.agents/skills/jetpack-compose-performance/SKILL.md` (primitive `key` + `contentType` on lazy lists, lambda-deferred modifiers for animations/scrolls, no backwards writes).

## Quality Gates for Subagents & Features
1. **Before coding any new feature or redesign:**
   - Run `spec-driven-development` (`.agents/skills/spec-driven-development/SKILL.md`) to define the objective, assumptions, and acceptance criteria.
   - Run `code-architect` (`.agents/skills/code-architect/SKILL.md`) to map exact files, data flow, and Android↔backend contracts (`api-and-interface-design`).
   - For UX/UI work, run `impeccable` (`shape`) and benchmark real-app patterns with `mobbin` (`best-practices`, `search`, `redesign-screen`).
2. **After building or editing Android UI:**
   - Visually verify with `compose-preview` or `android-device-hub`, and run `impeccable` (`critique` / `reference/audit.native.md`) + `jetpack-compose-performance`.
3. **Before claiming done:**
   - Run peer review across `code-review-and-quality`, `silent-failure-hunter`, `type-design-analyzer`, and `code-simplifier`.
   - Verify with actual builds/tests (`./gradlew testDebugUnitTest` / `npm test` / `npm run typecheck`).
