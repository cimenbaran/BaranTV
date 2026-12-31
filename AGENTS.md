# BaranTV — Repository Instructions for Codex

Scope: the entire BaranTV repository. These rules apply to the main agent and every subagent.

Repository: `BaranTV`  
Windows working directory: `D:\TCL_TV\BaranTV`  
Target: TCL 55V6C-UK (2025), 55-inch 4K 60 Hz Google TV; verify actual Android version, firmware and capabilities.  
Owner: BaranTV repository owner.

> Owner-authorized sequencing exception of 2026-12-29. See [the decision record](docs/MILESTONES.md#owner-decision--2026-12-29). The owner permits Phase 2 development and offline verification while hardware acceptance remains pending. Keep the approval and safety rules for all device operations.

## 1. Read before working

At the beginning of every session, read:

1. `AGENTS.md` (this file).
2. `CODEX_GOAL.md` — authoritative scope, environment, safety rules, phase gates and deliverables.
3. `docs/UI_DESIGN.md` — authoritative UI behavior and design specification.
4. `docs/MILESTONES.md`, if it exists — live execution state.
5. The relevant source files, architecture notes, test evidence, and existing Git status/history.

During the first audit, inspect all six Launcher design PNGs and four branding PNGs listed in the UI specification, plus their design and asset notes. All five Gaming PNGs are now supplied; inspect them and their notes at G0 only after the Phase 1 gate. Do not invent absent references. If resuming existing work, reconcile this updated spec with actual code/commits and retain existing valid milestone and test evidence. Verify the existing ADB setup and prior debloating records under `D:\TCL_TV` without modifying unrelated files. Keep all new project files under the BaranTV root.

The goal and UI specification must be respected. If instructions materially conflict, stop the affected work, explain the conflict, and ask the owner for a decision; continue independent safe work.

## 2. Phase rule — non-negotiable

- **Phase 1: BaranTV Launcher is the only implementation priority.**
- No Gaming source code, UI, streaming setup, Sunshine/Moonlight installation, pairing or streaming tests before the Phase 1 gate passes.
- All five Phase 2 reference images are now supplied and approved. Their presence is design preparation only; it does not unlock Gaming tasks. No reference-image issue in Phase 2 becomes a Phase 1 blocker.
- Progress automatically through unblocked tasks within the active phase. Do not stop after creating a plan, writing specifications, or achieving an initial build.
- Do not begin Phase 2 before recording the complete Phase 1 gate evidence, satisfying the goal's acceptance requirements, and obtaining any required owner approvals.

## 3. Agent organization and parallel work

Use subagents when parallelism is useful. Default team: one Lead Architect plus up to three active specialist subagents. Use high reasoning effort for architecture, UI and core implementation and medium for routine QA if supported by the current agent tooling. Adapt to actual capability and workload; do not spawn idle agents.

| Role | Primary ownership |
|---|---|
| Lead Architect / main agent | Architecture, contracts, work allocation, shared files, milestone tracker, reviews, integration, Git, final validation and owner communication. |
| UI Developer | Compose for TV, theme, shell, UI components, screen layouts, navigation, focus, accessibility and visual comparison. |
| Android Core Developer | App discovery and launch APIs, app metadata, preferences/DataStore, package changes, domain logic, connectivity, capability checks, supported HOME and recovery integration. |
| QA & Device Engineer | Automated checks, regression cases, read-only ADB inventory, test plans, approved device validation, resource measurements and recovery evidence. |

### Coordination

- Main agent first defines module boundaries, shared models/events and interfaces. Then divide independent tasks. Use the established project structure; do not introduce redundant architecture just to split work.
- Each assignment includes task ID, milestone, owned paths, dependencies, expected behavior, tests, constraints and completion criteria. Every subagent must read the relevant specifications.
- Assign non-overlapping write scopes. Use isolated branches/worktrees when supported and necessary; never allow multiple agents to edit the same files concurrently. Main agent owns shared build files, contracts and final integration unless explicitly delegated.
- Specialists report changed files, test commands/results, limitations, decisions and blockers to the Lead. No agent declares a milestone complete independently.
- Main agent reviews diffs and resolves interface conflicts, runs integration checks, maintains tracker and makes final milestone commits/pushes. Do not let subagents independently push competing branches or change global Git configuration.
- One designated agent at a time may control the actual TV or run interactive ADB actions, only in an agreed owner-approved window. Other agents continue local noninteractive work.
- Once the Phase 1 gate is PASS, reuse the team for Gaming. Lead owns capability/integration decisions and host/client verification plan. UI Developer owns G01–G05 and shared navigation/focus updates; Android Core Developer owns host/catalog/profile preference state and verified external-client adapters; QA & Device Engineer owns test matrix, regression and approved progressive streaming measurements. No additional persistent streaming worker is necessary unless a bounded, independent task genuinely benefits.
- If subagents are unavailable or an assignment is small, main agent performs the task directly. Do not block progress solely because parallelism is unavailable.

## 4. Engineering and code quality

### Technology and architecture

- Use native Kotlin, Jetpack Compose for TV, Gradle, Android SDK and supported Android APIs. Verify compatible SDK/toolchain versions and device capabilities before selecting dependencies; respect existing versions where possible.
- Use a simple modular structure with separation of UI, state/presentation, domain behavior, repositories, persistence and platform intent/ADB/device integration. Prefer feature-oriented packages within a manageable module layout; create additional Gradle modules only where they serve a real purpose.
- Use shared contracts for app identity, launch result, capabilities, UI events and preferences. Use immutable UI state, unidirectional data flow and lifecycle-aware state collection. Keep composables free of direct expensive package queries, file IO and business logic.
- Implement reactive shared state for favorites, hidden apps, history, filtering and settings. DataStore writes must be atomic; define defaults and migration/reconciliation behavior. Use stable app/activity identifiers and stable lazy-list keys.
- Use Kotlin null safety and readable naming: PascalCase types/composables, camelCase functions/properties, UPPER_SNAKE_CASE constants, lowercase Android resource identifiers. Avoid unnecessary abstractions, large god classes, duplicate state, hidden side effects, unsafe non-null assertions and unexplained magic values.
- Use coroutine structured concurrency and appropriate dispatchers for expensive IO. Avoid blocking the main thread, unbounded caches, repeated package scans and excessive recomposition. Handle exceptions specifically and preserve usable state on failure.
- Use scoped package queries and least-privilege permissions. Resolve supported intents and handle unavailable activities, changed/removed packages and denied actions. Never insert broad privileges to hide implementation errors.
- Pin dependency versions in the established Gradle setup. Prefer stable compatible libraries, avoid unnecessary dependencies, and record important technical tradeoffs in `docs/ARCHITECTURE.md`.
- Keep comments intentional (why, constraints, failure cases). Do not suppress lint/tests to make a milestone look complete. Fix root causes, not symptoms.

### UI and asset rules

- Implement native composables using the approved Cinematic Ambient design. Follow `docs/UI_DESIGN.md` for L01–L06 in Phase 1 and G01–G05 after the gate. L01–L06/G01–G05 are screen IDs; L0–L4/G0–G4 below are development milestone IDs. G05 is conditional rather than an artificial delay.
- Home uses exactly one horizontal Favorites row. Recovery is its own four-card page. No ads, fake recommendations, mock data presented as real, dead controls or Phase 2 placeholder navigation.
- Use shared theme tokens, typography, spacing, focus treatments, reusable TV components, responsive dp/sp constraints and safe margins. Do not hard-code reference-image pixel coordinates.
- Make every visible interactive control reachable with D-pad/OK/Back. Keep one actual focus owner, distinguish selected route from focus, and test restoration, long press, dialog containment and fallback when a target disappears. Respect Reduce Motion and readable text scaling.
- Keep all eleven reference images in documentation and all four original branding masters under `assets/branding/`. Import runtime artwork reproducibly into Android resources; verify TV banner/icon and sample the wallpaper to suitable memory usage. Never bundle/render full reference screenshots as the interface.
- Use actual installed-app metadata/icons, not logos copied from mockups. Conditional features (e.g. microphone, system shortcuts, user-confirmed uninstall) must be supported and behave honestly. Follow the UI specification's permissions and recovery rules.
- Verify performance on the target TV. Optimize layout and image decoding; do not assume 4K panel resolution equals Android logical layout size or decoding capability.

### Gaming engineering rules (Phase 2 ONLY)

- At G0 inspect all five approved Gaming references and notes. Verify official current Sunshine/Moonlight releases, licenses, target compatibility and supported integration capabilities before assigning dependent tasks. Do not implement a custom streaming protocol, encoder/decoder, reverse-engineered API, brittle UI automation or privileged workaround.
- Add Gaming between Apps and Search only after Phase 1 gate. Preserve existing Launcher app state, recovery, navigation and design. Reuse the shared theme and branding. All five mockups are reference visuals, not runtime art; fictional game titles and covers must be replaced with real supported/owner-managed catalog data and permitted artwork or neutral fallback.
- Keep host reachability, pairing state, client availability, external activity handoff and stream/game start independently modeled. Unknown is not online, paired or active; successful intent dispatch does not prove streaming. If direct game launch, discovery, pairing observation, session state or profile settings API is unavailable, implement the exact labeled Moonlight fallback/guidance from the UI specification.
- Desktop and Steam Big Picture shortcuts must resolve a verified supported entry or give honest setup/client flow. Persist separate game favorites, local catalog and capped observed history; call it Recently played only if actual play is observable. Never infer gameplay from an external app handoff.
- Profile definitions: Performance 1080p60/20 Mbps, Balanced 1440p60/30 Mbps, Quality 4K60/40 Mbps, conditional Maximum 4K60/80 Mbps. Treat requested preferences, verified/user-confirmed applied settings and measured stream results as distinct. Start with safe baseline; validate 40→60→80 Mbps only after earlier stable tests. HDR off, HEVC only where supported. Do not guarantee native 4K rendering or delivered 4K60. Document highest stable real profile and unobserved metrics.
- G05 is an optional event-driven status route, with single-flight request ID, bounded async work, cancellation/duplicate handling, errors/retry and restoration on external return. Before handoff cancel local work; after handoff use the external client's supported stop/return flow. No fake progress, indefinite spinner, fabricated confirmation or force-termination.
- Limit discovery and host status checks to the owner's trusted LAN with verified supported integration; keep polling bounded and paused when not needed. Host selection and local addresses are private; no secrets, host identifiers or raw captures in commits. Pairing stays in approved trusted client workflow and owner enters PIN. Wake-on-LAN only if verified owner-configured; no automatic wake/shutdown, public ports or monitor/driver/BIOS/power changes without approval.
- Verify PC/TV game launch and performance in owner-approved windows. Test disconnects, typed failure states, unsupported profiles and external return; confirm full Launcher regression, including stock recovery. Use real observations rather than inferred metrics.

### Security and privacy

- No root, custom firmware, factory reset, protected partition modification, exploit, forced package removal, bulk disablement, public ADB/streaming exposure or firewall bypass.
- Preserve Google TV/stock launcher, Google Play, DRM/Widevine, HDMI/input, TV settings, audio, display, networking, Bluetooth, remote and OTA behavior.
- Hiding an app in BaranTV changes only local launcher preferences. Any optional uninstall must use the standard Android user-confirmed path for eligible third-party apps and obey the UI document; no silent or ADB-driven removal.
- Never hard-code or commit credentials, signing keys, pairing codes, private IP/device identifiers, raw device dumps, unrelated screenshots or personal data. Use ignored local config and sanitized evidence.
- Do not introduce copyrighted external artwork or assets without permission. Keep license notices for approved dependencies and assets.

## 5. Build, test and physical device policy

### Local validation

- On Windows use the repository's Gradle Wrapper (`gradlew.bat`). Inspect existing build setup and available tasks; use actual module/variant names rather than assuming them.
- For a conventional Android application, typical checks are `.\gradlew.bat assembleDebug`, `.\gradlew.bat testDebugUnitTest`, and `.\gradlew.bat lintDebug`; adapt to verified project tasks. Run relevant checks after each coherent change and a full applicable build/test/lint pass at milestone boundaries.
- Track Gradle wrapper and shared build configuration. Do not commit build output/APKs, machine-specific SDK configuration or signing material.
- Add targeted tests alongside implementation: app sorting/filtering, search, favorites and reorder, history, hidden-app reconciliation, persistence/migrations, intent/capability failure and reset defaults. Exercise Compose navigation/focus where supported. In Phase 2 add tests for host/catalog state and identity, capability/fallback, profile selection vs applied/observed state, history provenance, launch request deduplication/cancellation/timeouts and external return. Mocked tests validate logic, not physical streaming performance.
- Test zero/small/large lists, missing apps/icons, offline state, process resume, configuration changes and permission/intent failure. Keep tests meaningful and reproducible. Do not claim unexecuted tests pass.

### Device and desktop access

The owner continues using both the PC and television. Noninteractive source work, builds, modest local checks and read-only ADB inspection may continue. Avoid sustained heavy workloads without coordination.

Before installing/updating/uninstalling the APK on the TV, sending key/input events, opening activities, changing HOME/defaults, restarting/rebooting, modifying settings, capturing screenshots during viewing, starting games/streams, changing monitors or performing intensive benchmarks:

1. State the specific action and approximate test window; obtain owner approval.
2. Verify the intended device, current state, recovery route and rollback steps. Stop on ambiguity.
3. Designate one operator and execute only agreed actions.
4. Restore normal state where appropriate; capture sanitized evidence and report the result.

Never interfere with active TV/PC use or change global settings without approval. If a manual test is pending, mark it as such and keep working on independent tasks. If a firmware capability is blocked, document observed limitations; do not bypass security or fabricate success.

Default HOME registration must be tested safely; preserve a working stock launcher and a verified independent fallback before changing default handling. A supported fallback is acceptable only as defined by the goal and owner acceptance; never claim BaranTV is the default if unverified.

## 6. Git and GitHub workflow

- Inspect `git status`, existing history, branch and configured remotes before any work. Do not create a new remote repository or assume the owner's GitHub URL. Use only the confirmed BaranTV repository.
- Respect existing repository branch rules. If none exist, use a dedicated development branch (e.g. `dev/launcher`), then normal PR/merge workflow; no force pushes or protection bypass. Detect unrelated local changes and preserve them. Do not overwrite, discard or reset owner changes.
- Use focused, reviewable commits. Suggested format: `[L2][L2-03] Implement app management focus and actions`. Include actual milestone/task ID; do not commit per trivial edit.
- Review staged diff, check for secrets, unwanted generated artifacts and unrelated changes; verify relevant tests before committing. Track source, tests, Gradle wrapper, documentation, all eleven UI references and four branding masters.
- Main agent integrates specialist changes, checks builds, records commit hashes in the tracker, and pushes validated increments when origin/authentication are available. If push fails, preserve commits and report the blocker. Never claim a successful push without verification.
- If GitHub Issues/Projects already exist and are accessible, link task IDs/commits to relevant issues and synchronize status. Do not create or reorganize a remote project without owner direction. The repository tracker is the canonical execution record; remote availability must not prevent safe local progress.

## 7. Milestones and live progress tracking

At kickoff, create or resume `docs/MILESTONES.md`. This is the single source of truth for live execution status. Do not overwrite existing valid progress. Audit actual code, commits and test evidence before setting statuses; the plan below describes intended work, not proof that any milestone is already complete.

### Phase 1 — Launcher

| ID | Scope | Completion evidence required |
|---|---|---|
| L0 | Repository/environment audit | Goal/design read; 10 Phase 1 PNGs inspected (six Launcher plus four branding); Git status/remote; current device/firmware/ADB capabilities, RAM/storage baseline, previous debloat/recovery inventory documented; safe plan. |
| L1 | Functional foundation | Reproducible Android build, shared architecture/contracts, app discovery and launch, preferences/persistence, navigation and input foundation; targeted tests. |
| L2 | UI and interactions | All six approved screens, four runtime branding assets, reusable theme/shell, real state and actions, focus/accessibility, settings, offline/empty/error/failure cases; relevant UI/core checks. |
| L3 | Launcher registration and recovery | Verified supported HOME behavior or documented firmware-limited alternative; tested stock/independent fallback, settings/app info and local-only reset; rollback guide and approved test evidence. |
| L4 | Device acceptance and release | Physical-TV tests, six side-by-side visual comparisons, remote/controller checks where available, restart/resume, performance and memory measurements, full applicable build/test/lint, installable APK, completed UI checklist and report; commit and push if remote available. |

### Phase 2 — Gaming (locked until Phase 1 gate passes)

| ID | Scope | Completion evidence required |
|---|---|---|
| G0 | Host/client compatibility and approved setup | Phase 1 gate PASS; all five Gaming PNGs and notes read; official Sunshine/Moonlight versions/compatibility/license, integration capability matrix and no-API fallbacks; approved installation. |
| G1 | Baseline stream | Trusted local pairing, stable 1080p60 baseline video/audio and available controller input; actual measurements. |
| G2 | Gaming UI and integration | Required G01–G04 plus conditional G05; native shared theme/focus, actual host/catalog, game actions/favorites/history, requested profiles, supported integration and honest fallbacks; identified conditional status route; automated checks and Launcher regression. |
| G3 | Performance | Progressive 1080p60/1440p60/4K60 tests per goal, 40→60→80 Mbps only if stable; actual stream vs rendered resolution/FPS, latency/drop/resource evidence, unsupported profiles and failure/cancel/return handling. |
| G4 | Final release | Physical-TV visual comparisons and Phase 2 acceptance checklist, full Launcher regression including recovery, documented actual highest stable profile/limitations, reproducible build/release artifact, Git commit/push if available. |

### Tracker format

Use stable tasks such as `L1-01`, `L2-03`, and `G3-01`. Keep the scope and IDs consistent across commits, reports and existing issues.

Each milestone summary contains: ID, scope, status, accountable owner/agent, dependencies, exit criteria, verified tasks, pending tests/approvals, and blockers. Each task entry contains:

| Task ID | Description | Owner | Depends on | Status | Evidence / commit | Next action / blocker |
|---|---|---|---|---|---|---|
| L0-01 | Audit repository and specifications | Lead | — | NOT_STARTED | — | Inspect actual workspace |

Allowed statuses:

- `NOT_STARTED` — no confirmed implementation work.
- `IN_PROGRESS` — assigned and active.
- `IN_REVIEW` — implementation requires integration or review.
- `PENDING_VERIFICATION` — code may be ready; required evidence is missing.
- `BLOCKED` — dependency, device, owner approval, credentials or capability issue; record cause, responsible party and unblock action.
- `DONE` — implementation, review and all required acceptance evidence are complete.
- `LOCKED` — Phase 2 only, until Phase 1 gate is confirmed.

Do not treat an agent's report, a screenshot, a build alone, or an estimated completion percentage as proof of milestone completion. Mark incomplete physical-device checks explicitly. Do not mark a task done if a mandatory check is blocked; a documented unsupported capability must be accepted according to the goal before it can satisfy an exit criterion.

Update the tracker at kickoff, task assignment, material state change, integration/check completion, blocker discovery and milestone closeout. Summarize current milestone, task counts by status, actual commits, verified tests and precise next steps. If using a percentage, compute it from a clearly defined verified task set and report blocked/verification-pending counts separately; it is not a time forecast. Keep a dated changelog of milestone decisions. Do not edit this AGENTS.md just to update live progress.

### Phase 1 hard gate

Lead must explicitly review every requirement in `CODEX_GOAL.md` and `docs/UI_DESIGN.md`, including:

- reproducible build/installable APK; all six functional screens and real actions;
- four runtime branding assets, original single-row Home and standalone Recovery, visual/device acceptance;
- actual remote navigation, persistence, app launch/return, restart/resume, offline and error behavior;
- safe default-launcher behavior/fallback with proven recovery, baseline TV functions preserved;
- automated checks and actual measured performance/resource evidence;
- documented limitations, required owner approvals and Git commits/push if remote is available (report remote blockers).

Record a gate report in the tracker with evidence links, unresolved issues and `PASS` or `NOT PASSED`. If any required evidence is missing, leave the gate `NOT PASSED`, keep Phase 2 locked, and request a specific test/approval when needed. A missing or inaccessible remote alone is handled as specified in the goal, not by fabricating a push.

### Phase 2 completion review

When G0–G4 are implemented, review Phase 2 gate in `CODEX_GOAL.md` and Section 8 checklist in `docs/UI_DESIGN.md`. Verify required G01–G04 and conditional launch feedback/failure behavior (document meaningful G05 bypass), real host and supported client/fallback, profile provenance, actual baseline and progressive benchmark evidence, physical UI/controller testing and existing Launcher regression. Document limitations and required owner acceptance (including if 4K60 is not stable). Record evidence, gate status, actual highest stable profile and commit/artifact paths in the live tracker. Do not mark work complete when mandatory tests are still pending; never treat reference images or theoretical network throughput as performance proof.

## 8. Required project documentation and handover

Maintain these documents, adapting existing equivalents without duplication:

- `README.md`: project purpose, setup, build, installation, usage and known limitations.
- `docs/ARCHITECTURE.md`: package/module layout, key contracts, toolchain, data flow, significant decisions.
- `docs/MILESTONES.md`: live progress and phase-gate record.
- `docs/RECOVERY.md`: verified supported recovery/rollback instructions and capability limitations.
- `docs/QA_REPORT.md`: build/test commands, outcomes, approved physical-device validation, visual comparison, performance measurements and remaining issues. Use sanitized evidence. After Phase 1 gate, include Gaming capability/compatibility matrix, setup/fallback instructions and progressive stream benchmark report (or link dedicated docs).
- Deployment/capability scripts: reproducible, explicit target verification and safe defaults. Never hide destructive actions or personal configuration.
- Keep the original `CODEX_GOAL.md`, `docs/UI_DESIGN.md`, approved references and branding masters intact unless the owner approves a substantive change. Document intentional deviations instead of silently rewriting acceptance criteria.

At each milestone closeout and session end, report:
1. Current phase/milestone and progress (verified tasks vs pending/blocked).
2. Implemented functionality and changed files.
3. Tests actually run with outcomes and pending manual verification.
4. Relevant commits, remote push status and artifact path (if produced).
5. Remaining limitations/risks, required owner decisions and next concrete action.

If a blocker prevents part of the work, continue safe independent work. When work cannot continue, explain exactly what is needed from the owner. Never fabricate completed implementation, test results, remote changes, or performance numbers.
