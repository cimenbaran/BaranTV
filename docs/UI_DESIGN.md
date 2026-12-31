# BaranTV — UI Design & Implementation Specification

**Project:** BaranTV  
**Target:** TCL 55V6C-UK (2025), 55-inch 4K 60 Hz, Google TV / Android 14 (verify firmware and capabilities on device)  
**Repository:** `BaranTV`  
**Project root:** `D:\TCL_TV\BaranTV`  
**Document location:** `docs/UI_DESIGN.md`  
**Status:** All 11 approved UI references and four branding assets supplied. Implementation and physical-device acceptance require actual evidence. Gaming implementation remains locked until the Launcher gate passes.
**Visual direction:** Cinematic Ambient — approved original single-row Favorites variant.

## 1. Design contract and phase boundaries

- **Phase 1 is Launcher only.** Implement, deploy, validate, and recover the launcher before any Gaming work. See the completion gate in `CODEX_GOAL.md`.
- **Phase 2 is BaranTV Gaming.** All five Phase 2 reference images are now supplied, but this is design preparation only. No Gaming implementation, streaming setup or testing in Phase 1.
- All eleven screen images are owner-approved visual references. Inspect the relevant actual PNGs before each phase implementation; the six Launcher screens remain the only Phase 1 implementation scope. They are **not** backgrounds, pre-rendered UI, or runtime screenshots. Build an original, native, interactive Kotlin/Compose for TV UI with real controls.
- This document specifies behavior, accessibility and safety; images specify visual composition. Sample times, app names, counts, versions, storage, and multiple simultaneous focus effects in concept art are not literal data or behavior requirements. When a firmware limitation or conflict exists, document it and offer the safest functional alternative, asking for approval if a material visual/functional deviation is needed.
- Match exact paths and case. Keep the references and source branding assets versioned; do not include private data or unlicensed third-party artwork.
- Do not recreate another proprietary launcher. No ads, recommendation feed, promotional tiles, tracking, unnecessary accounts, or fabricated controls.

## 2. Repository assets and runtime integration

### 2.1 Approved launcher references (not Android resources)

| ID | Screen | Exact repository path | Status |
|---|---|---|---|
| L01 | Home | `docs/ui-design/launcher/01_home.png` | Supplied — original one-row Favorites |
| L02 | All Applications | `docs/ui-design/launcher/02_all_apps.png` | Supplied |
| L03 | Search | `docs/ui-design/launcher/03_search.png` | Supplied |
| L04 | App Management | `docs/ui-design/launcher/04_app_management.png` | Supplied |
| L05 | Appearance / Settings | `docs/ui-design/launcher/05_settings.png` | Supplied |
| L06 | Recovery & System | `docs/ui-design/launcher/06_recovery.png` | Supplied — standalone screen |

All six reference PNGs are 1672 × 941 (approximately 16:9). They must remain in the documentation directory, not bundled into the app APK. `docs/ui-design/launcher/DESIGN_NOTES.md` records the approved variants.

### 2.2 Runtime branding assets

| Asset | Exact repository path | Format / source size | Runtime purpose |
|---|---|---|---|
| Ambient mountain wallpaper | `assets/branding/ambient_mountains.png` | PNG, 3840 × 2160 (upscaled from generated artwork) | Default cinematic background; sample/downscale for available memory |
| BaranTV wordmark | `assets/branding/barantv_logo.png` | Transparent RGBA PNG, 2172 × 724 | Top navigation logo on every launcher screen |
| App icon master | `assets/branding/app_icon.png` | PNG, 1024 × 1024 | Android launcher/app icon source |
| Android TV banner | `assets/branding/tv_banner.png` | PNG, 320 × 180 | Android TV app tile/banner |

[Wallpaper](../assets/branding/ambient_mountains.png) · [Wordmark](../assets/branding/barantv_logo.png) · [App icon](../assets/branding/app_icon.png) · [TV banner](../assets/branding/tv_banner.png)

**Implementation:**

- Keep these four source files unchanged in `assets/branding/`. Use deterministic, documented import/generation into the application module's Android resources (e.g. `drawable-nodpi` for appropriately sized wallpaper/logo/banner and density-specific `mipmap` assets for app icon). Resource names must be valid Android identifiers. Use the import pipeline, not absolute Windows paths at runtime.
- Use the default wallpaper as a full-screen, center-cropped 16:9 background with a dark blue/black scrim; stronger scrim behind dense content, brighter horizon behind the Home clock. Do not generate a different mountain image for each screen. Variations between mockups are illustrative.
- Preserve the wordmark aspect ratio and transparency; visually size it to the navigation row, not to its raw pixels. Do not duplicate it with a second text label.
- Generate correctly sized conventional launcher icon resources from the master. If using an adaptive icon, verify safe mask bounds, foreground/background, legibility and clipping. Configure application/activity icons and the TV banner through supported manifest resources; test appearance in the stock launcher.
- Avoid decoding a full 4K PNG repeatedly: an uncompressed 4K RGBA bitmap alone is about 31.6 MiB. Sample to suitable render dimensions, cache/reuse it and measure memory pressure on actual hardware. Keep the source master for future scaling.
- Use actual installed-app icons/available banners from the Android package manager. For unavailable/low-resolution icons, use a neutral icon or initials and real app label. Do not cut app logos, graphics or text out of the screenshots. Do not download third-party artwork without permission.

## 3. Shared visual language and components

### 3.1 Design tokens

Use a shared Compose theme and semantic tokens; the following are implementation starting values derived from the approved visual direction, not pixel-exact measurements. Tune on the real TV while preserving the intended composition.

| Token | Proposed default / behavior |
|---|---|
| Background | `#050E19` with blue mountain artwork and dark scrim |
| Card surface | `#101F2E`, with subtle lighter top/border; stronger opaque surface for dense lists |
| Raised panel | `#0D2434` |
| Accent / focus | `#00DDEB` cyan; user-selectable accent later in Settings |
| Primary text | `#F4F7FA` |
| Secondary text | `#BAC6D2`; preserve contrast on photo |
| Divider / border | Muted blue-gray, e.g. `#2B4255` |
| Destructive action | Red, with icon and text; not communicated by color alone |
| Typography | Android sans-serif, regular/medium/semibold; clock light weight if supported |
| TV sizing | Start with 12–16 sp body/labels, 18–22 sp section titles and 26–32 sp screen titles, 52–64 sp Home clock at a typical TV logical density. Verify sofa readability and scale with configuration. |
| Layout | 16:9, responsive dp/sp; approximately 3–5% screen-edge safe area, no cropped focus glow. Base spacings 8/12/16/24 dp and modest 8–16 dp corners; tune to fit actual TV. |
| Focus | 2–3 dp visible accent stroke + optional glow and small scale (~1.03); use brighter surface and/or stroke even with motion off. |
| Motion | 100–180 ms focus/transition starting range; avoid expensive animated blur, parallax, or persistent effects. Reduce Motion suppresses optional movement. |

Reference canvas is nominally 1920 × 1080 at 16:9; the physical TV can be 4K while Android logical dimensions differ. Use responsive constraints, not reference-image pixels or fixed text sizes in pixels. Do not force a resolution/display-mode change. Keep labels readable and avoid clipping at larger font scale.

### 3.2 Persistent shell

- **Background:** shared wallpaper and scrim, optionally solid dark when selected by the user. Dense screens use darker surfaces.
- **Header:** left BaranTV wordmark; Home, Apps, Search, Settings in a consistent horizontal sequence; optional small navigation icons as shown on Search/Settings; right real network indicator and compact clock on secondary screens. Home displays its large clock in the hero, so no redundant small clock.
- Selected top-level route has an accent underline and emphasized label; focused navigation control has a separate visible focus treatment. Changing focus does not automatically navigate. Settings stays selected on Recovery, Apps stays selected on management.
- Use reusable section headings with the small vertical cyan rule shown in references, not redundant headings.
- Shared app card: subtle dark blue rounded rectangle, centered real app icon/banner and legible label, optional favorite star at upper-right; smaller variant for recent apps; common card state: default, focused, pressed, unavailable. Keep labels accessible even if visually truncated.
- Reusable filter chip, settings row (leading icon, title, optional help text and real trailing control), action row, confirmation dialog, status/error component and empty state.
- Always make only **one** control the actual D-pad focus owner. Selection, favorite membership and focus are distinct even where artwork shows more than one border. A focused row/card has the highest visual prominence.

### 3.3 Remote input and navigation

- Primary input is D-pad arrows, OK/select and Back on the physical TV remote. Verify Bluetooth DualSense and keyboard/controller navigation where hardware/key mappings allow.
- On first launch: Home → first favorite if present, else Apps/empty-state action. Later restore last valid focus for each screen by stable item ID, including scroll position.
- Header can be reached from the first content row with Up; Left/Right between header items; Down returns to the last valid content control. OK activates navigation.
- D-pad focus must move smoothly between grid cells, horizontal rows, filter bars, settings panes and keyboard/results. At boundaries, map explicitly when default traversal is ambiguous; avoid wrap-around surprises and inescapable controls.
- OK on app tile launches it. Implement an accessible management entry from the tile: long-press OK (~450–600 ms, verify actual remote key behavior), plus a visible alternative action via Applications settings. Consuming a hold must suppress normal launch on key-up. Do not rely on touch, pointer or proprietary remote buttons.
- Dialogs and management panes trap focus until dismissed. Back closes the active overlay/edit mode, then returns to the prior section; at top-level return to Home. Do not intercept unsupported system HOME keys or trap the user in the app. Restore focus after system activities and app launches; if target disappeared, choose nearest valid item.
- Use Compose focus tools and stable lazy item keys, explicit restore strategy, debounced physical key handling and accessible semantics for labels, selected/toggled states and action roles.

## 4. Phase 1 — screen-by-screen implementation

### Owner-requested extension · HDMI favorites · 2026-12-29

The owner requested HDMI sources alongside favorite applications. Append **Inputs** after Settings while keeping the original four tabs in order and all six reference compositions. This extension has no separate reference PNG. Use the same wallpaper, single selection, accent focus, D-pad handling and contextual panel. Inputs shows physical HDMI ports, their reported state, and a clear refresh or remote fallback when unavailable. Do not seed production with example ports.

A short OK requests switching only when a port is available. Hold OK for pin, unpin and reorder, with the existing Settings favorites editor as the alternative. Display pins in the same single horizontal lane as apps. Keep them out of app history, application details and app hiding. A missing port must remain removable. Verify each cable state, mixed order after restart, safe switching and return with the owner before device acceptance.

### L01 — Home

![L01 Home — approved reference](ui-design/launcher/01_home.png)

**Visual structure**

1. Persistent navigation header.
2. Hero in the upper-left: large current local time, date beneath, background landscape visible on the right. Keep the central sky/mountain area uncluttered.
3. **Favorites: exactly one horizontal row.** At the nominal reference width, roughly six wide app cards are visible. Scroll sideways for additional favorites; do not switch to two rows. The focused tile remains inside the safe area.
4. Recently opened: compact landscape chips with icon and label, one horizontal row below Favorites. Use recent unique launches; show only as many as fit (reference shows three); make additional entries reachable by scrolling.

**Behavior and data**

- Time/date from device clock, locale and preference (12/24-hour; date visibility in Home settings). Refresh on minute/timezone/configuration changes; do not poll every frame. Never hardcode 19:42 or Mon 29 Dec.
- Real connectivity status: differentiate known Wi-Fi, Ethernet, disconnected or unknown when possible. Header indicator is informational unless a real, supported network settings shortcut is provided.
- Favorite app order from persisted package/activity IDs; only available and non-hidden launchable apps appear. Add/remove/reorder via L04. Empty Favorites: concise message and focusable Open Apps/Manage Favorites action.
- Track recently launched apps **through BaranTV** on successful launch requests, deduplicate, cap list (e.g. 10), remove unavailable/hidden entries. Do not request usage-access permission merely to mimic global activity. Empty history: omit row or show useful empty text; never seed fake apps.
- Long-press opens management for the chosen app. Back from an external application restores its originating card if still available.
- No Gaming tab, fake recommendations or forced Live TV tile. If a legitimate installed TV app exists, it can appear as a normal app/favorite.

**Acceptance:** one Favorites row at all supported sizes; real clock/network; valid app launch; focus restoration; favorites/recent history persist and update after management actions. Check zero, one, six and more-than-six favorites.

### L02 — All Applications

![L02 All Applications — approved reference](ui-design/launcher/02_all_apps.png)

**Visual structure**

- Shared header, upper-left “All apps” with accent rule.
- Right-aligned filter/sort chips: A–Z (default), Favorites, Recently installed.
- Main responsive lazy grid: approximately five columns and four visible rows at nominal 16:9, with vertical scrolling for additional rows. Use wide tiles, clear labels and star indicators. Adjust capacity with actual constraints to avoid clipping.

**Behavior and data**

- Query launchable activities with the supported TV launcher intent/category and scoped package visibility declarations; verify actual TV results. Ordinary phone-only apps should be included only if their launch/controls are appropriate and explicitly supported; never expose internal middleware as regular apps.
- Use stable package + activity identity; launch resolved activity with supported Android intents. Verify intent resolution and handle app removal, disablement or launch failure with actionable feedback. Listen for relevant package updates or refresh on resume; no heavy continuous scans.
- A–Z = locale-aware alphabetical order. Favorites = existing favorite order. Recently installed = descending available install timestamp, deterministic fallback for ties/unknown dates; if not available, explain/omit that filter. Labels/counts reflect real data.
- Default list omits hidden apps; unhide through Applications Settings. Favorite star updates instantly from shared state.
- OK launches, long-press opens L04. Provide a keyboard/remote-accessible management route via Settings even on devices without long-press support.
- Grid focus follows row/column intuitively, auto-scrolls focused items into view, returns to last valid app when filters are dismissed/changed where possible. Up at first row reaches controls.
- Empty grid/filter, missing icon, stale app entry and refresh failure require explicit states. No hardcoded list of mockup apps or assumed installations.

**Acceptance:** filter counts/order consistent; app grid works with small and long real lists; item install/uninstall/hide changes refresh; each app launches or explains failure; D-pad can reach every tile and filter.

### L03 — Search

![L03 Search — approved reference](ui-design/launcher/03_search.png)

**Visual structure**

- Upper-left Search heading and concise purpose, full-width search field with text, clear icon and optional microphone.
- Two-column content below field: left remote-friendly on-screen QWERTY keyboard, right “Search results (N)” with app cards and “Recent searches” compact entries. Around half width per pane. Allow result scrolling, maintain safe margin.
- Keyboard includes letters, Shift, Backspace, Space, number/symbol toggle, cursor controls; language selector only if actually supported. No inert controls.

**Behavior and data**

- Local case-insensitive search over indexed launchable app labels; trim whitespace, handle locale sensibly. Search only visible apps and explicitly supported system destinations (e.g. Network Settings if a resolved shortcut works). No internet or cross-service movie/content search.
- Implement in-app D-pad keyboard matching reference, or a verified native IME fallback when an input method/locale requires it. Support hardware keyboard text entry, deleting, cursor motion and submitting. Do not show overlapping keyboards. Microphone action is conditional on a verified speech-recognition provider and permission; otherwise omit it. Never auto-enable or record audio.
- Update results immediately or with a short debounce, cancel stale work; rank exact/prefix matches before substring matches, stable tie order. Real result count. Empty query: prompt/recent searches; no match: “No applications found” and clear/search option.
- Default focus search field/keyboard; explicit left/right traversal across panes, Down/Up within pane; Back dismiss keyboard/edit mode first if applicable. Clear resets query and preserves usable focus. OK on result launches; long-press opens app management where appropriate.
- Recent searches persist only completed user searches/selected results (not each keystroke), deduplicated and capped (e.g. 10). Selecting a suggestion populates and runs the query or reopens the selected app if clearly labeled. Clear history in Search settings; optional history toggle. Do not silently track global activity.

**Acceptance:** remote can enter, edit, clear text, reach results and launch; empty/no-match and search history clear work; no fake microphone, unavailable settings shortcut or universal search claim.

### L04 — App Management

![L04 App Management — approved reference](ui-design/launcher/04_app_management.png)

**Visual structure**

- Contextual right-side raised panel over or beside the current app grid. Preserve context behind it, dim or de-emphasize underlying content, keep selected route Apps when opened from Apps.
- Underlying management grid may show All Apps, Favorites, System and Installed filter chips as in the mockup. Counts must be computed. System means launchable system apps only; Installed means eligible non-system/user-installed apps; hidden apps can be managed via Applications Settings.
- Panel header: actual icon, label, available version, optional real storage value; omit inaccessible storage rather than inventing it. Divider, action rows, separate destructive-action area if applicable, Back hint.

| Action | Required implementation |
|---|---|
| Open application | Resolve and launch the selected app; handle failure; close panel only as appropriate. |
| Add/remove favorites | Toggle membership immediately, update Home and star indicators, preserve deterministic favorite order and focus. |
| Reorder | Show when selected app is a favorite; enter remote reorder mode, move with D-pad Left/Right, confirm with OK; Back cancels unsaved change. Persist final order atomically. |
| Hide from launcher / Unhide | Local BaranTV preference only; hides from Home, recent, search and All Apps. Keep safe access through Hidden Apps in Settings; never disable Android package. If hiding a favorite, remove it from visible order and choose nearest focus. |
| Application information | Open supported Android Application Details activity for this package. If not resolved, explain and provide system settings route. |
| Uninstall application | Optional, only for eligible, user-removable third-party apps and only if supported. Invoke standard Android user-confirmed uninstall UI after explicit selection/confirmation. Never silently uninstall, use ADB to uninstall, remove a system app, or request elevated privileges. If unsupported/not approved, omit and leave Application information. Refresh on return; cancel leaves state unchanged. |

**Behavior and data**

- Only action panel is focusable while open; initial focus on useful safe action (Open or favorite toggle); underlying selected app may remain highlighted but is not focused.
- Actions update all screens from shared state. App availability can change while panel open: dismiss/reconcile safely. No fabricated version/storage values. Failure/cancel does not corrupt preferences.
- Management remains available for hidden apps through Settings, including unhide, without re-exposing hidden entries in normal search.

**Acceptance:** pin/unpin, remote-only reorder, hide/unhide round-trip, app info, close/back and focus restore; system apps never offer destructive actions. If optional uninstall is implemented, test cancel and permitted removal only within an approved test window on a disposable app.

### L05 — Settings / Appearance

![L05 Settings — approved reference](ui-design/launcher/05_settings.png)

**Visual structure**

- Shared header with Settings selected, title/subtitle; two-pane layout with category menu left (~27–30%), detail panel right.
- Category list: Appearance, Home screen, Applications, Search, Accessibility, System & recovery. Clear selected category and single focus owner.
- Appearance detail: six stacked full-width rows shown by reference; leading icon, primary label, one-line help text, visual value/dropdown/thumbnail/swatches/switch on right. All rows must be functional; do not render fake options.

| Appearance row | Required behavior |
|---|---|
| Theme | Dark/Cinematic Ambient default; provide a real supported dark alternative (e.g. Pure Dark/solid dark) if implemented. Do not claim unsupported light/system theme. |
| Wallpaper | Preview current artwork; allow approved bundled ambience or solid dark. If user image selection is implemented, use a supported Android picker and persisted permission/private copy; fallback on missing/invalid image; no broad storage access. |
| Accent color | Cyan default; swatches for purple, blue, green, orange, pink as shown. Apply to focus, underline and section accent consistently; verify contrast, use outline as non-color focus cue. |
| Clock format | 24-hour/12-hour selection, persist and update Home/secondary clock immediately. Respect locale date formatting. |
| Focus animation | Enables optional focus scale/glow animation; disabling preserves a clear static outline. |
| Reduce motion | Suppresses optional animations and transitions even if focus animation setting is on; report effective state consistently. |

**Category details / minimum functionality**

- Home screen: toggle date visibility and Recently opened; clear recent launches with confirmation; manage Favorites via supported remote UI. Home keeps single-row Favorites; no row-count setting.
- Applications: manage apps and favorites, view hidden apps and unhide, refresh installed app list if useful, system app settings shortcut. No system package debloat, disable or forced uninstall controls.
- Search: recent-search history on/off and clear history with confirmation. Do not claim voice search unless supported.
- Accessibility: shortcuts/controls for reduced motion and static high-visibility focus; use shared preference values (not separate conflicting toggles). Respect Android text scaling; test navigation with real remote.
- System & recovery: activates the separate L06 route. Display version/build and relevant factual About information in this category or a small supported About subsection, not at the expense of the Recovery screen.
- Left category focus vs selected category: OK or Right opens corresponding detail; Left returns to category; Up/Down moves row-by-row; dropdowns use remote-friendly choice dialog and return focus. Back dismisses an open value editor, then returns to prior section.
- Preferences through shared DataStore and reactive state. Apply visual settings immediately; persist reliably across process death/restart. For unavailable picker/system action, show a useful fallback or omit unsupported controls.

**Acceptance:** appearance matches the reference's two-column structure; each visible control updates its real value and persists; default theme matches Home; Reduce Motion wins; no dead controls or conflicting settings. Open independent recovery screen from Settings.

### L06 — Recovery & System (standalone page)

![L06 Recovery & System — approved standalone reference](ui-design/launcher/06_recovery.png)

**Visual structure**

- Full-screen route, Settings active in header. Landscape remains behind upper title “Recovery & System” and short subtitle.
- One centered horizontal row of four large action cards, each with prominent line icon, title and short purpose. No embedded Appearance settings, extra settings pane or modal overlay. Preserve clear spacing and the reference's uncluttered lower region.
- Left/right traverses cards; restore focus on return; Back returns to Settings → System & recovery. Only actual selected control gains focus glow.

| Card | Required behavior |
|---|---|
| Open Stock Launcher | Detect and use an independently verified, supported dispatch to the existing original launcher, avoiding recursive HOME resolution back to BaranTV. If unsupported, show accurate firmware-specific manual instructions and accessible settings route. Never disable/erase the stock launcher. |
| Android Settings | Resolve native settings activity and open it; if unavailable, give tested fallback guidance rather than a dead button. |
| App Info | Open Android Application Details for **BaranTV**, not the selected third-party app. This gives user-supported app settings access. |
| Restore Preferences | Confirmation explains it resets only BaranTV appearance, favorites/order, hidden state, history and other launcher-local preferences to documented defaults. Cancel leaves data unchanged. On confirmation reset atomically, clear invalid focus, and return to predictable default Home/Recovery. No factory reset, app removal, firmware modification, network/Google account reset or system-default launcher change. |

**Recovery contract**

- Verify a safe independent recovery route before modifying HOME/default selection; keep stock launcher and essential TV functions intact. Use only supported OS mechanisms. Do not change defaults, settings or launch activities during active viewing without consent.
- Firmware may prevent a stock-launcher shortcut. Document exact observed limitation, verified alternative and manual rollback steps in the recovery guide and UI; do not assume a universal intent/package.
- No claim that Recovery is proven until the physical-TV test successfully returns to a working stock/alternate launcher and back via agreed process.

**Acceptance:** standalone route visually matches four-card reference, Android Settings and App Info work, preference confirmation/cancel both work, stock/fallback navigation verified without leaving TV unusable.

## 5. Implementation architecture and state

Use native Kotlin and Compose for TV with a modular, testable structure fitting the existing project. The following responsibility names are suggestions; adapt to established code conventions.

| Responsibility | Implementation direction |
|---|---|
| Launcher shell + theme | Shared background, navigation, semantic color/typography tokens, route focus restoration. |
| App repository | Discover TV-compatible launchable activities, package changes/refresh, real metadata and icon cache; expose immutable UI state. |
| Preferences repository | DataStore versioned defaults/migrations: ordered favorite IDs, hidden IDs, appearance, clock, Home/Search preferences, local capped histories. Atomic updates. No credentials/private device network details. |
| App actions | Resolve and launch supported intents, metadata lookup, app info, optional user-confirmed uninstall. Handle security/activity-not-found exceptions. |
| Screen state / view models | Unidirectional data flow, explicit events for navigation, filters, key actions, dialogs, errors and recovery. Shared data rather than per-screen duplicate state. |
| Focus coordinator | Stable keys, remembered focus by route, scroll restoration, nearest fallback after list edits, modal/overlay focus containment. |
| Recovery service/guide | Verified original launcher and settings resolution, local-only preference reset, capability flags and documented user fallback. |

**States and resilience**

- Stable normal, loading, empty, error, unavailable, offline/unknown states where relevant. Loading must not block recovery or show artificial wait. Preserve previous usable data if refresh fails.
- Reconcile persisted state with changing packages and preference versions. Never crash if a package, activity, label/icon or wallpaper disappears. Keep focus target visible after filtering or deleting.
- No unnecessary network permission, accessibility service, usage-access or package-management privileges; use least-privilege supported APIs. If a feature needs an extra permission, explain why and verify need first.
- Work offline for normal launcher functionality. System settings activities and app launches may depend on device capabilities; represent unsupported actions accurately.
- Use lazy grids/rows, cached/downsampled images, bounded icon and history caches, background IO for expensive metadata, avoid full-screen repeated gradient/blur compositing. Measure cold start, resume, scrolling/focus responsiveness, memory, APK size and failures on target TV; report actual results, not assumptions.
- Tests: unit tests for filtering, ordering, search, preference persistence/migration, hide/unhide, history, capability/intent failure paths; Compose navigation/focus tests where feasible; real-device tests for remote key handling, activity return, install/remove refresh, settings and recovery.

## 6. Phase 2 — Gaming design and implementation

**Phase boundary:** all five approved Gaming mockups are now supplied. They describe a future phase; their presence does not unlock implementation. Do not create Gaming code, install/configure streaming components, add navigation or run streaming tests until the Phase 1 gate in `CODEX_GOAL.md` has passed. Read this specification for context during Phase 1; inspect the actual Gaming references and begin implementation only at G0.

### 6.1 Approved Gaming references and shared shell

| ID | Screen | Exact repository path | Priority | Status |
|---|---|---|---|---|
| G01 | Gaming Hub | `docs/ui-design/gaming/01_gaming_hub.png` | Required | Supplied |
| G02 | Game Details | `docs/ui-design/gaming/02_game_details.png` | Required | Supplied |
| G03 | PC Connection / Pairing | `docs/ui-design/gaming/03_pc_connection.png` | Required | Supplied |
| G04 | Streaming Settings | `docs/ui-design/gaming/04_streaming_settings.png` | Required | Supplied |
| G05 | Connection / Launch Feedback | `docs/ui-design/gaming/05_launch_status.png` | Conditional | Supplied |

All five reference PNGs are 1672 × 941 (approximately 16:9). Keep them in documentation, never use the complete image as a runtime UI bitmap. Read `docs/ui-design/gaming/DESIGN_NOTES.md`. Reuse the four branding masters in Section 2, the theme, semantic colors, typography, safe-area behavior and D-pad components from Phase 1. Do not create an unrelated visual system.

**Navigation and presentation**

- Only after the Phase 1 gate passes, extend the existing shared header to **Home → Apps → Gaming → Search → Settings**, with Gaming between Apps and Search, as in all five references. Keep Gaming active (cyan underline) throughout G01–G05. Preserve Home's original single-row Favorites and existing Launcher functionality.
- The Gaming Hub is the top-level Gaming route. Game Details, PC Connection and Streaming Settings are child destinations. Launch Feedback is a transient route/state used only when useful. Maintain actual route stack and stable focus restoration (including game/host ID and horizontal scroll).
- Reuse the ambient mountain wallpaper and dark scrim on G01, G03 and G04. G02 and G05 use a suitably darkened selected-game hero image **only if real, permitted artwork exists**; otherwise use the shared ambient backdrop with the real game title. No fictional sample game names or imagery should be shipped as real catalog data.
- Use cyan focus outline/glow (static high-contrast outline with Reduce Motion), selected-state checkmarks distinct from actual focus, and concise textual statuses alongside colors. Green is a verified positive state, red an actual failure, neutral gray a pending/unavailable/unknown state. One D-pad focus owner, no reliance on pointer/touch, no focus traps. Render large typography and avoid clipping on a 55-inch TV.
- All examples of "Gaming PC", Online, Paired, 4K60, games and the clock are illustrative. Render capabilities and state from verified data; label unknowns instead of inferring. Do not represent a selected request as a successfully applied or measured stream.

### G01 — Gaming Hub

![G01 Gaming Hub — approved reference](ui-design/gaming/01_gaming_hub.png)

**Visual composition**

1. Shared header, title “Gaming” and small subtitle “Play from your PC” on the left.
2. Top-right compact host card: computer icon, selected real PC name, online/offline/unknown indicator and PC connection action leading to G03.
3. One quick-action row: large **Desktop** and **Steam Big Picture** cards, plus **Streaming settings** card. Use clear monitor/controller/sliders icons and native focus behavior.
4. “Your games” single horizontally scrollable row: roughly five wide cover cards visible at reference density. Real label on dark gradient over permitted art; favorite indicator if appropriate. Additional entries are reachable by scrolling, not squeezed.
5. “Recently played” one compact horizontal row of game entries, shown only from actual supported history. If only launch requests are observable, label it “Recently opened” instead.

**Behavior**

- Host selection is shared with G02–G05. When none exists, show “No PC connected” and a focusable setup action leading to G03. Show Online only on verified reachability, Offline when an observed check fails according to timeout policy, Unknown when no reliable result. Online is not paired or streaming.
- Desktop/Steam Big Picture launch the corresponding verified host entry or supported client flow. When a host entry cannot be resolved, offer explicit setup guidance or a clearly labeled Open Moonlight fallback. Do not claim Desktop or Steam launch directly merely because Moonlight was opened. Do not install or configure host apps automatically.
- Build the game list from supported host app/catalog integration if verified. Otherwise allow a small owner-editable local catalog with game label, optional authorized artwork reference, host/entry identity if known, and honest launch capability. Provide a remote-accessible add/edit/remove route (e.g. a compact Manage games action in empty state or context menu) only when local catalog management is required. Do not scrape Steam, reverse-engineer a proprietary API, or fabricate installed games.
- Real cover/hero artwork may use owner-provided assets or a permitted source verified for this integration; if absent, display neutral title/icon cards with ambient color. The mockup's Ashen Depths, Neon Circuit, Frostline, Orbitfall and Verdant Wilds are fictional visual examples, not required titles or artwork assets.
- OK on a game opens G02. If host changes or a game becomes unavailable, update controls and retain accessible details; show a reason/setup route, never a false launch success. Game favorites use separate game IDs and state, not launcher app IDs; reflect favorite status consistently. Initially preserve a deterministic catalog order or place favorites first only when documented; restore focus on reorder changes.
- History is capped, deduplicated, and persisted only for supported actual play/launch events. Do not infer that passing an Android intent means the game session started. Offer a clear-history action if history is stored.
- All rows scroll lazily; D-pad Up/Down moves between rows and PC card/header predictably. Restore last focus after G02, G03, G04, app return, disconnect or removal. Keep local UI usable offline.

**Acceptance:** actual PC status, valid setup route, all quick actions working or explicitly supported fallback, empty and populated catalogs, long lists and no-art fallback, favorites/history behavior, focus restoration and no invented games, play history or stream status.

### G02 — Game Details

![G02 Game Details — approved reference](ui-design/gaming/02_game_details.png)

**Visual composition**

- Cinema hero background based on selected game's permitted artwork, dark gradient on left/bottom; ambient wallpaper fallback. Shared header; breadcrumb “Gaming / Your games”.
- Large real title, optional genre and concise description **only if available**. Do not generate invented metadata, ratings, playtime, achievements or publisher.
- Prominent focused **Play** control on left, adjacent star toggle “Add to favorites” / “Remove from favorites”; one actual focus owner.
- Lower strip: selected/requested streaming profile and Streaming settings action. Right compact host card with actual selected PC, truthful state and PC connection action. Back to games returns to exact origin.
- If text is long, wrap or truncate accessibly within safe margins; use title fallback, never show illegible text over artwork.

**Behavior**

- Load details by stable game ID. If removed/unavailable, show an actionable unavailable state with Back. Host status is observed and shared; selecting a different host reconciles game-to-host mapping.
- Play initiates a single launch request; perform nonblocking capability and host checks. If host offline or unpaired, show connection/pairing guidance and route G03 (or user-initiated Wake-on-LAN if verified and configured). Prevent duplicate launch on rapid OK presses.
- For supported direct game entry dispatch, launch through the verified integration. Otherwise make the CTA explicit (e.g. “Open Moonlight”) and explain that the user must choose the game in Moonlight; preserve known game context without claiming a particular game launched.
- Store game favorite membership atomically. Star and label update immediately and remain consistent across Hub and Details. Profile is the selected/requested preference, not current stream quality. If it is only a recommendation, label it as such and explain manual application in G04.
- G05 appears only for meaningful asynchronous work/feedback before handoff. On return from Moonlight, restore previous game and focus; do not claim the game was played unless confirmed. Do not force-close external client or the PC game.

**Acceptance:** title/art fallback, favorite toggle/persistence, offline/unpaired/unavailable client flows, verified dispatch or honest fallback, repeated Play protection, return/focus and real requested-profile description.

### G03 — PC Connection / Pairing

![G03 PC Connection — approved reference](ui-design/gaming/03_pc_connection.png)

**Visual composition**

- Shared header, title “PC connection” and short subtitle.
- Left (~38–42%): “Available PCs” with vertically scrollable host rows; monitor/tower icon, actual display name, concise reachability and pairing state. Buttons **Scan again** and **Add PC manually**, plus useful empty/scanning/error states.
- Right: selected-host detail panel with icon/name, connection and pairing status, streaming host/client identity if verified, **Open Moonlight** action and conditional **Wake-on-LAN** row indicating setup/availability. Short message “Pairing is managed in Moonlight” when that is the supported route.
- Keep two-pane navigation predictable: Up/Down within pane, Right/Left between pane and host list, Back closes editor then returns to previous screen. A selected host and focused item are distinct. Use a remote-friendly address editor and real validation rather than showing personal addresses in public screenshots.

| State/action | Required behavior |
|---|---|
| Discover / Scan again | Use only documented, supported discovery for trusted local hosts if available. Bounded, cancellable work; show scanning, found, none or timeout. If discovery is not supported from BaranTV, direct user to supported Moonlight discovery instead. Do not sweep arbitrary networks or attempt unapproved hosts. |
| Add PC manually | Accept a user-supplied trusted local address/hostname, validate input and handle failure; store only necessary local configuration. Never expose private host addresses in committed logs/screenshots. If direct integration is unsupported, offer exact manual steps in Moonlight instead. |
| Host selection | Persist selected stable host ID locally; reflect actual reachability and stale last-check state. Refresh on user action/resume with reasonable bounded polling, paused when inactive. |
| Connection status | Online/offline/unknown separate from pairing, client installation and streaming status. Use only verified observable results and explain unknown state. |
| Pairing status | Paired/unpaired only if the integration exposes a reliable observation; otherwise “Check in Moonlight”/unknown. Pair only with the owner's trusted host; PIN/authentication entered by the user in supported flow. Never read, persist, forward or display pairing secrets in BaranTV. |
| Open Moonlight | Resolve supported Android activity/client route. If missing, offer official installation guidance and request approval as required. Do not silently install, use UI automation as a production API, or imply opening the client verifies pairing. |
| Wake-on-LAN | Optional, only on trusted LAN with owner-configured/verified compatible host and supported dispatch; show Not configured/Unavailable otherwise and provide setup guidance. No BIOS/power settings changes, automatic wake or shutdown without owner approval. |

**Runtime safety:** do not bypass host authentication/TLS/security, open ports, expose ADB/Sunshine to the Internet, disable firewall or save credentials. No hardcoded PC IP, MAC or PIN in app resources, Git or shared reports. Handle multiple hosts, disappearing host, unreachable/unknown status, unpaired state, failed connection and missing client. Do not let stale host selection trigger wrong-device launch.

**Acceptance:** discovery/manual or explicitly supported client fallback, host selection persistence, status distinctions, safe pairing flow, missing Moonlight handling, optional WOL truthful controls, offline/resume and D-pad/editor navigation. Test real hosts only in approved window.

### G04 — Streaming Settings

![G04 Streaming Settings — approved reference](ui-design/gaming/04_streaming_settings.png)

**Visual composition**

- Shared header, title “Streaming settings” and subtitle.
- Two-column layout: left four large stacked profile cards with icon, name, summary, selected checkmark; cyan glow only for actual focus. Right raised “Profile details” panel with resolution, frame rate, bitrate, codec preference, HDR and audio. Display actual selected/requested preference values, not live measurements.
- Discreet validation/status line and real **Open Moonlight settings** action; helper explains manual settings when direct configuration is unsupported. If no direct settings route exists, label the action “Open Moonlight” and provide exact manual navigation. Back restores caller (G01/G02) and focus.

| Profile | Target video stream | Requested starting bitrate | Availability |
|---|---|---|---|
| Performance | 1920 × 1080 at 60 FPS | 20 Mbps | Baseline; validate at 15–20 Mbps |
| Balanced | 2560 × 1440 at 60 FPS | 30 Mbps | Validate progressively at 25–35 Mbps |
| Quality | 3840 × 2160 at 60 FPS | 40 Mbps | Test HEVC where supported, HDR off |
| Maximum | 3840 × 2160 at 60 FPS | 80 Mbps | Conditional; test 60 Mbps first, then 80 only after lower profiles remain stable |

These are proposed preference presets, **not promises of supported resolution, delivered FPS or bandwidth**. Keep initial baseline safe (Performance unless owner selects another); Quality selected in mockup is illustrative only. Values may be refined based on measurements, with intentional documented changes. Maximum may be shown with “Requires validation” and explanatory selection/guidance; it must not be applied automatically before verified support and owner-coordinated testing.

**Behavior and state**

- Track three distinct concepts: **requested profile** (user preference), **applied configuration** (only if observable via supported integration or explicitly user-confirmed manual setup, with verification provenance), and **measured stream performance** (actual test result). Never collapse these into one label. Unknown/unverified should remain visible.
- Profile selection updates displayed details and persists preference, with no automatic external change merely from moving focus. OK commits selection; actual apply only via verified supported API/explicit confirmation. If no settings API, show recommended values and let the user configure in Moonlight. Do not simulate buttons/sliders that cannot alter real values.
- Codec preference defaults to HEVC where verified supported for higher profiles; use verified supported fallback and label actual codec if observable. HDR off by default for this user's project. Audio defaults to stereo; display or allow other supported preferences only if capability and actual behavior are verified. Do not add advanced controls without corresponding implementation or explicit guidance.
- Validation information is tied to relevant host/client/TV/network/codec/profile context; if configuration changes or evidence is stale, mark unverified rather than repurposing old results. Allow manual test result presentation from sanitized real observations without fabricating metrics.
- On unavailable profile or incompatibility, say why and suggest safe lower tested preset. User may review all reference presets even when not usable. Do not auto-change display modes, games, monitor configuration, host encoder settings or active streams.
- Follow progressive benchmark plan in goal; measure delivered stream vs rendering resolution, FPS, decoder latency, drops, network latency/jitter, host encode/render and audio/controller reliability where observable. Indicate unavailable metrics, not guessed numbers.

**Acceptance:** all four profile entries, independent focus/selection, preference persistence, genuine supported apply or accurate Moonlight guidance, unverified/failed/stable status and capability constraints, 60→80 Mbps progression only after stable lower profiles. No claims of 4K support or stable performance without evidence.

### G05 — Launch Status (conditional)

![G05 Launch Status — approved reference](ui-design/gaming/05_launch_status.png)

**Visual composition**

- Shared header and darkened selected-game hero/ambient fallback. Center large translucent status card with “Launching [game]” or appropriate Desktop/Steam title, concise actual current status.
- Use the pictured vertical status sequence (PC available, Opening Moonlight, Stream started) only to the extent supported by actual observable events. Green completed, cyan current with reduced-motion-friendly indicator, gray pending; no fake numerical percentages, timers or cosmetic waiting.
- Show selected host and requested profile context. Large **Cancel** focus action during cancellable pre-handoff work; Back may perform same cancel/navigation as appropriate. On error, replace current status with concise reason and **Retry**, **PC connection** or **Back** as appropriate. Do not show Retry in ongoing in-progress state.

**State machine and ownership**

| State | Required UI/behavior |
|---|---|
| Idle / preflight | Validate chosen host, mapping and client availability; no outgoing request before user action. |
| Checking host | Show only if asynchronous and useful; bounded/cancellable check. |
| Dispatching | Indicate opening verified client/entry; guard duplicate launches. |
| Handed off to client | External Moonlight owns stream/session. Activity launch success is handoff only; do not claim "Stream started" unless reliable supported observation exists. If not observable, finish status at “Opened Moonlight” or defer to Moonlight; never leave fake pending spinner indefinitely. |
| Streaming confirmed (optional) | Only if a supported integration actually confirms a live stream. No fabricated telemetry or game start. |
| Failed / timed out | Meaningful error, safe actionable retry/connection/settings/back. Retry revalidates state and does not create overlapping sessions. |
| Cancelled / returned | Before external dispatch, cancel in-flight work. After handoff, cancellation does not imply remote stream/game termination; user uses supported Moonlight stop/return flow. Restore previous route/focus on normal return. |

- Use unique request ID, single launch in flight, lifecycle-aware cancellation and bounded timeouts. Ignore stale async completion after cancellation, host change or navigation. Do not force-kill apps or PC processes.
- If immediate external launch is available, skip G05 with a brief honest handoff/error message as appropriate. G05 is a supplied visual reference for meaningful async feedback and failure, not a requirement to manufacture a loading delay or unsupported status API.
- Record history only from observed/explicitly labeled launch events. Cancel before dispatch does not create launch history. Missing telemetry is unknown, not success. Motion preferences suppress decorative progress animation; maintain readable state text.

**Acceptance:** verify connecting→handoff/confirmed/failed paths appropriate to actual integration; missing client, late/no response, offline host, double-OK, cancel, retry, Back and return without stale callback. No false stream confirmation, no forced termination, no fake progress.

### 6.2 Gaming integration architecture and lifecycle (Phase 2 only)

Do not implement any of these responsibilities in Phase 1. Use the verified compatible official Sunshine host and Moonlight Android TV client, not a custom encoder/decoder/streaming protocol. At G0, inspect official current documentation, available release/capability and license information; document what is supported by the actual versions/firmware. Do not assume Moonlight exposes public discovery, direct game launch, settings or session-status APIs.

Keep streaming external to the launcher unless a supported integration is explicitly verified. Preserve the existing launcher process/lifecycle and stock recovery. Prefer the simplest proven integration and capability flags over intrusive Android permissions, UI automation, reverse engineering or embedded forks. Do not promise direct control where only a normal client launch exists.

Suggested responsibilities (adapt to existing architecture):

| Responsibility | Contract |
|---|---|
| Host repository | Stable local host identity, selected host, discovery/manual candidate list, observed reachability, separate pairing observation with timestamps/provenance. |
| Integration capability resolver | Verified Moonlight/Sunshine version/availability and independently known support for discovery, direct launch, profile apply, session observation, WOL. Unknown/unsupported must be distinct from available. |
| Game catalog repository | Supported host entries or owner-managed local catalog; stable game/host identity, metadata and authorized art cache; no fabricated catalog. |
| Gaming preferences repository | Separate versioned state for favorites, bounded observed history, selected host and requested profile. Keep host address/config private and separate from versioned/shared files. No pairing secrets or credentials. |
| Profile/capability and evidence model | Separate desired values, applied/confirmed values and actual measured observations tied to environment; unavailable/untested/failed/stable status. |
| Client launch adapter | Resolve supported external activity/entry routes; explicit fallback, single flight, cancellation and bounded timeouts. Distinguish handoff from session. |
| Gaming UI route/state | Reuse the shell and navigation/focus coordinator, render immutable state and semantic controls, recover from stale inputs and external activity return. |

**Performance and security**

- Use bounded host checks, background I/O, lazy game rows and a bounded image cache. Avoid sustained host polling while app is not visible and avoid resource-heavy art decoding on limited TV RAM.
- Pairing remains on the trusted LAN through supported owner-confirmed client flow. No secret logging, certificate/authentication bypass, public port forwarding or broad host scanning. No automatic installs, monitor modes, OS/BIOS power or firewall changes.
- Test using fakes for repository/unit/state reducers without claiming device capability. Validate supported integration routes and actual stream behavior on the physical TV in approved windows, without disrupting active PC/TV use.
- Keep Launcher preferences/navigation/recovery unchanged when adding Gaming. Test full Phase 1 regression after integration.


## 7. Phase 1 design and device acceptance checklist

- [ ] All six reference PNGs and four source branding PNGs exist by exact path; each has been inspected before implementation.
- [ ] Android runtime uses the branding assets correctly; no full reference mockup is bundled/rendered as UI; icon/banner and wallpaper sampling verified.
- [ ] All six screens match the approved visual composition, including single-row Favorites and standalone Recovery. Compare actual device screenshots side-by-side at the same aspect ratio; document any intentional deviations.
- [ ] Shared header, typography, surfaces, scrim, focus/selection, spacing and accent are consistent. No clipping, overlap, tiny metadata or edge-cropped focus at target TV resolution/logical density.
- [ ] Every visible control is functional or clearly follows a documented supported fallback. Illustrative data replaced with actual app/device state.
- [ ] D-pad traverses the entire UI with one focus owner, no focus traps, no touch dependency; OK, long press, Back, return from apps, keyboard and available controller tested appropriately.
- [ ] Favorites, hidden-app recovery, app list refresh, sorting, app text search, history, settings persistence and preference reset verified including empty/error states.
- [ ] Default-launcher behavior follows actual firmware capability and recovery proven before any change to HOME handling.
- [ ] Restart/resume, offline operation, CPU/RAM/performance and failure handling checked; actual measures recorded. Noninteractive work first, device tests during agreed windows.
- [ ] Build, install and tests reproducible; visual decisions, fallback, known limitations and test evidence recorded. Commit/push per Git rules in goal prompt.
- [ ] Phase 1 completion gate met and any required owner approval received before Phase 2. Gaming not present in Phase 1 UI or code.


## 8. Phase 2 design, integration and device acceptance checklist

Use only after the Phase 1 gate is recorded as PASS. G05 may be skipped if external handoff requires no meaningful interim feedback; record the reason and validate failure/return behavior instead. All other screens are required.

- [ ] At G0, inspect all five Gaming reference PNGs by exact path. Verify supported official host/client setup, actual capabilities/limitations, privacy and permitted artwork sources. Record integration contracts before coding dependent functionality.
- [ ] G01–G04 match approved references and G05 is implemented when useful, using shared theme, one focus owner, no layout clipping, native D-pad navigation and real data. Compare physical-TV screenshots side by side and document deviations/conditional routes.
- [ ] Gaming tab is added only after the Launcher gate; existing six screens, preferences, HOME behavior and recovery still pass regression.
- [ ] Host discovery/manual add or documented Moonlight fallback; actual online/offline/unknown and pairing states; user-confirmed trusted pairing; client unavailable/lost-host handling; optional WOL honest and verified if supported.
- [ ] Desktop/Steam Big Picture and game launches verified through supported interfaces or explicit working Moonlight fallback; catalog uses real supported or owner-managed game data, artwork fallback, game favorites, truthfully labeled local history and focus restore.
- [ ] Four streaming presets, independent requested/applied/measured state, preference persistence, supported application or accurate manual guidance, capability/validation behavior; no guaranteed stream quality claims.
- [ ] Launch preflight, handoff, observed session only where supported, failure/retry, bounded waits, pre-handoff cancel, duplicate suppression, normal external return; no fake progress or forced app/game termination.
- [ ] Test 1080p60 then 1440p60 then 4K60 at prescribed bitrates in approved windows. Increase 40→60→80 Mbps only when prior tests are stable. Record actual rendered and delivered resolution/FPS, errors, network/decoder/host latency and resource use, dropped frames, audio and DualSense/controller input where observable; record unavailable measurements honestly.
- [ ] Highest stable profile and limits documented, including Wi-Fi vs wired comparison if needed and actual tested context; unresolved 4K capability is not reported as a success.
- [ ] Automated state/repository/focus checks, physical-TV validation, full Launcher regression, sanitized evidence, reproducible build/release artifact, Git commit/push and known limitations documented, required owner approvals obtained.
