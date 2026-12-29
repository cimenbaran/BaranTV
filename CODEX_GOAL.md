/goal Develop and validate BaranTV in two strictly sequential phases: first complete a production-ready custom Android TV launcher, then implement an integrated PC game streaming Gaming Hub.

# 1. Project and existing environment

- Project name and GitHub repository name: BaranTV
- Windows repository root: `D:\TCL_TV\BaranTV`
- TV: TCL 55V6C-UK (2025), 55-inch, 4K 60 Hz. Android 14 has been observed; verify firmware, hardware and capabilities on the actual device.
- PC: Windows, RTX 3080 Ti, i7-10700K.
- Wireless ADB is already configured. Inspect the previous debloating work in the existing Codex session / parent folder `D:\TCL_TV`. Preserve existing inventories, scripts, recovery procedures and results; do not redo or overwrite completed work.
- Target input: TV remote, Bluetooth DualSense, keyboard/controller where supported.
- Network: local Hyperoptic router; PC Ethernet preferred. TV Wi-Fi to be tested later.

All new project source, build configuration and project documentation must live below the specified repository root. Inspect existing files before changes. Do not delete or move unrelated material from the parent folder.

# 2. GitHub integration (mandatory)

I will create/configure the GitHub repository named BaranTV. Do NOT create a new remote repository or assume my GitHub username/URL.

- Inspect the repository root, existing Git status/history, active branch, and remote configuration.
- If the folder is not yet a Git repository, initialize it only after confirming the directory is correct and no enclosing unrelated repository is involved.
- Use the existing configured origin if it is the intended BaranTV repository. If missing or ambiguous, ask me for the remote URL; continue local work safely while awaiting it.
- Preserve existing remote history. Never force-push, overwrite remote changes, or change an unrelated remote.
- Add appropriate .gitignore rules: Gradle/Android build outputs, local.properties, caches, signing keys, credentials, personal identifiers, pairing codes, private network/device configuration, and diagnostic logs that contain private data.
- Track relevant source, documentation, test code, the six owner-approved launcher design references and four source branding PNGs. Preserve exact paths and avoid overwriting the supplied originals. Keep dependencies reproducible; do not commit downloaded binaries or large generated artifacts unless explicitly approved.
- Before commits, inspect diff and status. Commit meaningful increments with descriptive messages and phase/milestone prefixes.
- Push completed, tested increments to the configured GitHub remote using the existing authentication when available. Follow the repository's branch/PR rules; if no rules exist, use a dedicated development branch and merge only through the repository's normal process. Do not assume permission to bypass protections.
- Record milestone status, validation outcomes and known limitations in the repository. If GitHub authentication or push fails, preserve local commits and notify me instead of claiming success.

# 3. Absolute phase priority

PHASE 1 — BaranTV Launcher (100% focus):
Design integration, implementation, APK deployment, functional testing, performance and safe default-launcher/recovery behavior. Do not install/configure Sunshine or Moonlight, implement Gaming UI, or spend effort on Phase 2 until Phase 1 passes its completion gate.

PHASE 2 — BaranTV Gaming:
Only start when Phase 1 is complete, its tests have passed, its visual references have been applied/approved, recovery has been proven, and the Phase 1 result has been committed and pushed if remote access is available. Report Phase 1 results and any unresolved blockers. Do not bypass the gate to create the appearance of progress. If a manual test or design approval is required, ask me and wait before proceeding to Phase 2.

# 4. UI design reference contract

Read the updated `docs/UI_DESIGN.md` in full before implementing the UI. It is the authoritative visual and interaction specification, including screen-by-screen layouts, state, D-pad navigation, settings behaviors, asset integration and acceptance criteria. All six Phase 1 mockups and all four branding assets are already supplied in this handoff package. Use exact names and paths, relative to the repository root:

Launcher (Phase 1 — approved, supplied):
- `docs/ui-design/launcher/01_home.png`
- `docs/ui-design/launcher/02_all_apps.png`
- `docs/ui-design/launcher/03_search.png`
- `docs/ui-design/launcher/04_app_management.png`
- `docs/ui-design/launcher/05_settings.png`
- `docs/ui-design/launcher/06_recovery.png`

Runtime branding (Phase 1 — supplied, for actual application resources):
- `assets/branding/ambient_mountains.png` — 3840 × 2160 wallpaper master (upscaled artwork); sample/cache for target RAM.
- `assets/branding/barantv_logo.png` — transparent 2172 × 724 wordmark; maintain aspect ratio.
- `assets/branding/app_icon.png` — 1024 × 1024 icon source; generate density-specific Android resources and verify mask.
- `assets/branding/tv_banner.png` — 320 × 180 TV app banner.
- Read included `assets/branding/ASSET_NOTES.md` and `docs/ui-design/launcher/DESIGN_NOTES.md`. Keep supplied originals in the repository; import the runtime artwork into appropriate Android drawable/mipmap resources via reproducible documented steps. Use supported manifest icon/banner configuration. Never bundle the six design mockups as UI bitmaps or mine their app logos.

Gaming (Phase 2 — reserved paths, pending; do not implement early):
- `docs/ui-design/gaming/01_gaming_hub.png`
- `docs/ui-design/gaming/02_game_details.png`
- `docs/ui-design/gaming/03_pc_connection.png`
- `docs/ui-design/gaming/04_streaming_settings.png`
- `docs/ui-design/gaming/05_launch_status.png`

At kickoff, verify every Phase 1 path and inspect the actual image files. If a required Phase 1 reference/asset is missing, report the exact path; proceed with independent safe setup and nonvisual logic, but do not invent replacements or claim final visual sign-off. Absence of Gaming references is expected in this package and is not a Phase 1 blocker. Do not create fake Gaming images or ask for them before the launcher is ready.

Approved visual direction: Cinematic Ambient, premium dark blue mountain background, cyan focus outline and restrained glow, original consistent header, real app icons, no ads. The accepted Home design is the original **single horizontal Favorites row**, NOT the later two-row variant. Recovery is the standalone four-card page, not a composite Settings/Recovery screen.

Use shared native Compose for TV components, semantic theme tokens, lazy lists/grids, responsive dp/sp, safe margins, high-contrast focus, and real device/app values. Treat mockup app lists, timestamps, counts, versions, storage and illustrative simultaneous focus borders as examples only. Preserve a single D-pad focus owner. If an illustrated feature is unsupported, implement the documented safe fallback/conditional behavior; record actual limitations. Compare deployed screenshots against each reference, fix visual defects and document material deviations. Preserve an original distinct design rather than copying a proprietary interface.

# 5. Phase 1 — Launcher engineering requirements

Use Kotlin, Jetpack Compose for TV, Gradle, native Android APIs and an appropriate verified SDK setup. Optimize for the device's limited RAM. Implement modular, testable architecture, lazy layouts and cached icons. Require no root, custom firmware, security bypass or WebView-based main UI. Document build, deployment and architecture conventions in AGENTS.md or extend existing conventions.

Implement **all six screen specifications in docs/UI_DESIGN.md**, not just functional skeletons:
- L01 Home: shared navigation, cinematic wallpaper and wordmark, live local clock/date, real network status, single horizontally scrolling Favorites row (roughly six wide cards visible at reference size), compact recently opened row (record BaranTV launch history only). Do not add Gaming navigation or seed fake apps.
- L02 All Apps: dynamically discover launchable TV apps, actual labels/icons, lazy responsive five-column target grid, A–Z / Favorites / Recently installed controls with available metadata, direct launch via supported intents. Exclude non-launchable middleware and hidden items; handle package changes and missing icons.
- L03 Search: local app search, real results/count, remote-friendly QWERTY keyboard, clear, supported recent searches, hardware input and conditional microphone only if supported. No universal streaming-content search or nonfunctional keyboard controls.
- L04 App management: contextual side action panel with real app identity/metadata, open, pin/unpin, reorder using D-pad, hide/unhide local BaranTV preference, application information. Keep hidden-app recovery accessible through Settings. Optional uninstall may open only the standard Android user-confirmed UI for eligible user-removable third-party apps, with explicit consent and verified support; otherwise omit. No silent uninstall, ADB-driven removal, package disable, privileged or system-package operations.
- L05 Settings: two-pane categories and real appearance controls (dark theme, wallpaper, accent, clock format, focus animation, reduce motion), Home/app/search/accessibility preferences, About/build information, system settings and recovery entry. Persist all preferences using DataStore, apply consistently and handle state changes.
- L06 Recovery: independent full-screen route with four cards (Open Stock Launcher, Android Settings, BaranTV App Info, Restore Preferences). Verify stock route or present honest tested fallback. Confirm and reset only BaranTV local preferences, never system state.
- Input: predictable D-pad/OK/Back, one clear focus owner, separate selected/active navigation state, stable focus/scroll restoration, accessible long-press management and alternate menu route, keyboard/controller where supported, no touch dependency. Handle grid/pane/overlay boundaries and app disappearance safely.
- Build reusable shell, theme, cards, chips, keyboard/settings rows, app management dialog/action panel, and meaningful loading/empty/error/offline states. No ads, recommendations, unnecessary telemetry, fake data, dead controls or placeholder Gaming features.
- Import and validate all four runtime branding assets. Measure memory use and responsiveness; maintain original sources and render sampled wallpaper, not full-screen mockup images.
- Use shared reactive app and preference state, scoped discovery, stable application IDs, bounded history/cache, atomic preference updates, and testable launch/recovery intent resolution. Unit/Compose tests and physical-device validation as specified in the UI document.

Default launcher:
- Register appropriate HOME activity and confirm what TCL firmware allows using supported mechanisms.
- Test replacement app before modifying default HOME handling.
- Preserve original Google TV launcher and at least one verified recovery route.
- If firmware prevents default-launcher selection, document the limitation and implement the safest supported launch flow. Do not claim default status without testing.
- Never leave the TV without a working HOME activity.

Phase 1 milestones:
L0 — Repository audit, read full goal/UI spec, inspect all ten PNGs and asset notes, ADB/device inventory, baseline RAM/storage, confirm recovery and Git setup.
L1 — Android project, architecture, application discovery/launch, persistence, input and functional navigation.
L2 — Import runtime branding assets, establish theme/shell, implement all six approved launcher screens, shared components, D-pad interactions, preferences and conditional/empty/error states according to the UI document.
L3 — Safe launcher registration, stock fallback and recovery.
L4 — Device verification in agreed windows, restart/resume, physical-remote tests, performance optimization, side-by-side visual QA of all six references, complete UI checklist, documentation, release APK, milestone Git commit/push.

Phase 1 completion gate:
- A reproducible build and installable APK.
- Home, apps, search, favorites, management, settings and recovery are functional.
- TV remote navigation works; controller mappings verified where hardware is available.
- Preferences persist; app launching, returning, resume and restart are validated.
- TV maintains baseline core functionality and a tested fallback.
- All six supplied approved UI references implemented and visually tested on actual hardware; confirm exact one-row Favorites and standalone four-card Recovery. All four runtime branding assets correctly incorporated, including manifest icon/banner and sampled wallpaper; no reference screenshots in APK/UI.
- Complete the Phase 1 design and device acceptance checklist in docs/UI_DESIGN.md with evidence. Confirm every visible control works or is a documented safe fallback; clear focus, real state, empty/error cases, hide/unhide, app management, search, settings persistence and local reset tested. Record material differences and seek owner approval when required.
- Performance/resource measurements and remaining limitations documented honestly.
- Git commits complete and pushed if the remote is available. Report authentication/remote blockers explicitly.
- No Phase 2 code or setup yet.

# 6. Phase 2 — BaranTV Gaming (after gate ONLY)

Use official Sunshine host and Moonlight client, not a custom video encoder/decoder or streaming protocol. Start with unmodified versions and verify documentation, current compatible release sources, integration mechanisms and licenses.

Implement an original Gaming Hub integrated into the launcher:
- Gaming PC online/offline status, host name, connection status.
- Game library with permitted artwork or fallback; favorites, recent games when supported.
- Desktop and Steam Big Picture shortcuts.
- Host discovery and pairing guidance; optional Wake-on-LAN with explicit local configuration.
- Game Details, PC Connection and Streaming Settings screens. Launch feedback only where useful.
- Direct game launching and configured game library synchronization only through verified, supported interfaces. If unavailable, implement a configurable local library and a reliable Moonlight app launch flow.
- Do not rely on brittle UI automation as a permanent feature.
- Use supported APIs for streaming profile changes; when not exposed, provide accurate Moonlight configuration guidance rather than fake controls.
- Provide safe return to launcher and clear failure/retry states.
- No public port forwarding, UPnP port forwarding, firewall disablement, plaintext credentials or secrets in Git.

Host/client setup:
- Inspect existing Sunshine/Moonlight installations first.
- Install from official sources only, with my approval for privileged installations, drivers or persistent Windows modifications.
- Configure NVIDIA NVENC and hardware decoding where supported. Verify actual TV codecs and display modes.
- Pair the host and client; ask me to handle required PIN/authentication.
- Do not change existing monitor resolution/layout or install virtual display drivers without approval.
- Wake-on-LAN optional; no BIOS or OS power changes without approval, no automatic PC shutdown.

Streaming validation, progressively:
- 1080p60 at 15–20 Mbps.
- 1440p60 at 25–35 Mbps.
- 4K60 at 40 Mbps using HEVC where available, HDR off.
- 4K60 at 60 Mbps, then 80 Mbps only if earlier tests remain stable.
- Record actual host rendering/encoding performance, delivered stream FPS, dropped frames, network latency/jitter, decoder latency, RAM and relevant diagnostics where measurable.
- Distinguish actual game rendering resolution from the video stream resolution. If the source PC does not render at native 4K, report it.
- Test audio, controller input, pause/terminate/reconnect and return to launcher.
- Determine the highest stable profile on real hardware, compare wired networking if Wi-Fi is insufficient, and document limitations. Do not claim 4K60 until observed.

Phase 2 milestones:
G0 — Host/client compatibility and approved installation.
G1 — Pairing and stable baseline stream with input/audio.
G2 — Gaming Hub reference design and supported integration.
G3 — Progressive performance benchmarks, optimization and failure handling.
G4 — Final device validation, documentation, release APK and milestone Git commit/push.

# 7. Safety, concurrency and user availability

I will continue using my PC and television during development.

- Coding, builds, read-only ADB inspection and other noninteractive work may continue.
- Do not commandeer my desktop, send input, switch display modes, run games, create streaming sessions, change default launcher settings, reboot the TV, or interrupt active viewing without coordinating with me first.
- Ask for a specific manual test window when actions may interfere. Continue independent noninteractive work when safe while waiting.
- Avoid sustained heavy GPU/CPU benchmarks until approved.
- Preserve Google Play, DRM/Widevine, existing streaming apps, HDMI/input switching, display and audio middleware, Wi-Fi/Bluetooth, TV remote functionality, Android settings and OTA updates.
- Never bulk-disable unidentified packages, factory reset, root, exploit device vulnerabilities, or modify protected system partitions.
- Capture affected configuration before changes and keep a tested rollback procedure. Do not erase or overwrite previous debloat results.
- Restrict debugging/streaming to trusted local devices; no internet-facing ADB or Sunshine.
- Use no copyrighted artwork or external assets without appropriate permission; use approved references and asset fallbacks.

# 8. Deliverables and operating rules

Maintain:
- Full source code and reproducible Gradle setup.
- Updated `docs/UI_DESIGN.md` and exact design folder structure, six approved Phase 1 reference images, and four original branding source PNGs under `assets/branding/`. Document reproducible runtime asset import and any intentional design decisions.
- AGENTS.md with architecture, coding and phase rules.
- README, architecture and installation guidance.
- ADB deployment and capability/verification scripts, with configuration excluded from Git if private.
- Recovery/rollback documentation.
- Launcher acceptance report and build APK (release artifact location documented; do not commit build output).
- Gaming setup and benchmark reports only in Phase 2.
- Milestone status and known limitations.

Run relevant automated checks, real-device tests in approved windows and code/build verification. Do not fabricate results; clearly distinguish verified, unverified, pending manual, and firmware-limited features.

Do not stop after writing a plan. Execute Phase 1 first. Report blockers and seek my input for missing design references, privileged operations, required interactive tests or ambiguous Git setup. Do not start Phase 2 until the Phase 1 completion gate has been met.
