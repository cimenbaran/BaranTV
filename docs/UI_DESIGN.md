# BaranTV — UI Design & Implementation Specification

**Project:** BaranTV  
**Target:** TCL 55V6C-UK (2025), 55-inch 4K 60 Hz, Google TV / Android 14 (verify firmware and capabilities on device)  
**Repository:** `BaranTV`  
**Project root:** `D:\TCL_TV\BaranTV`  
**Document location:** `docs/UI_DESIGN.md`  
**Status:** Phase 1 visual references and branding assets supplied; implementation and physical-TV acceptance pending. Phase 2 designs pending.  
**Visual direction:** Cinematic Ambient — approved original single-row Favorites variant.

## 1. Design contract and phase boundaries

- **Phase 1 is Launcher only.** Implement, deploy, validate, and recover the launcher before any Gaming work. See the completion gate in `CODEX_GOAL.md`.
- **Phase 2 is BaranTV Gaming.** The Phase 2 filenames and requirements below are reserved; its reference images have not been supplied. No Gaming implementation, streaming setup or testing in Phase 1.
- The six Phase 1 images are owner-approved visual references. Inspect every actual PNG before implementation. They are **not** backgrounds, pre-rendered UI, or runtime screenshots. Build an original, native, interactive Kotlin/Compose for TV UI with real controls.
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

## 6. Phase 2 — Gaming screen references

All Gaming design files are pending and intentionally absent from this bundle. The paths below are reserved for owner-approved future designs. Do not implement these screens before the Phase 1 completion gate in the goal prompt.

| ID | Screen | Exact image file | Priority | Status |
|---|---|---|---|---|
| G01 | Gaming Hub | `docs/ui-design/gaming/01_gaming_hub.png` | Required | Pending |
| G02 | Game Details | `docs/ui-design/gaming/02_game_details.png` | Required | Pending |
| G03 | PC Connection / Pairing | `docs/ui-design/gaming/03_pc_connection.png` | Required | Pending |
| G04 | Streaming Settings | `docs/ui-design/gaming/04_streaming_settings.png` | Required | Pending |
| G05 | Connection / Launch Feedback | `docs/ui-design/gaming/05_launch_status.png` | Optional | Pending |

### G01 — Gaming Hub

![G01 Gaming Hub — owner-supplied mockup](ui-design/gaming/01_gaming_hub.png)

- Gaming PC status, game library, recently played games where supported, Desktop, Steam Big Picture, connection/settings access.
- Game cards with permitted artwork or text/icon fallback.
- Clearly distinguish online, offline and unknown states.
- No claim that a game can launch directly until the integration is tested.

### G02 — Game Details

![G02 Game Details — owner-supplied mockup](ui-design/gaming/02_game_details.png)

- Game name, artwork if available, primary launch action, favorite control, host status.
- When direct game launching is unsupported, honestly offer the appropriate Moonlight flow.

### G03 — PC Connection / Pairing

![G03 Connection — owner-supplied mockup](ui-design/gaming/03_pc_connection.png)

- Host discovery/manual local address, connection status, pairing guidance, retry, optional Wake-on-LAN.
- No displayed or persisted secrets. User completes manual PIN on trusted devices.
- No public-network access or port-forwarding functionality.

### G04 — Streaming Settings

![G04 Streaming Settings — owner-supplied mockup](ui-design/gaming/04_streaming_settings.png)

- 1080p60 Performance, 1440p60 Balanced, 4K60 Quality, conditional 4K60 Maximum profiles.
- Show actual tested capability and limitations.
- If Moonlight does not provide a supported settings API, explain which settings must be applied in Moonlight; do not show profile controls as applied if they are only recommendations.

### G05 — Connection / Launch Feedback

![G05 Launch Status — owner-supplied mockup](ui-design/gaming/05_launch_status.png)

- Connecting, ready, failed, retry, cancel, and return states as appropriate.
- Use a status screen only when useful; avoid an artificial loading screen when Moonlight can launch immediately.

## 7. Phase 1 design and device acceptance checklist

- [x] All six reference PNGs and four source branding PNGs exist by exact path; each has been inspected before implementation.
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
