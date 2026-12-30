# BaranTV verification

## Combined 2.0.1 Home

**2026-12-30 · 37a8d1a · G4-03 · PENDING_VERIFICATION.** The owner subsequently authorized the combined update, reboot, normal Home permission controls and menu-only testing with the already installed Sunshine service and existing pairing. Both acceptance gates remain **NOT PASSED**.

### Package, tests and recovery artifact

- The retained `work/BaranTV-2.0.1-Home.apk` matches the packaging digest below. Verified version, HOME registration, signer continuity, permissions and wallpapers with `scripts/Test-LauncherPackage.ps1`. Pulled the installed 1.2.0 Home binary before updating. Saved its hash, inventory, launcher state, a pre-update frame and a signed same-code Standard recovery APK locally. The backup excludes private app data.
- Offline Gradle tasks `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug` passed. The 68 JVM tests are included in the **104/104** total with `:app:testDebugUnitTest -PjvmNavigation=true` (34 navigation and two rendering cases added). Android 14 instrumentation on an isolated emulator passed **34/34** (18 Launcher, six HDMI, ten Gaming). Navigation scenarios overlap across runtimes.
- On the emulator, an in-place signed 1.2.0 Home → 2.0.1 Home → 2.0.1 Standard sequence kept a changed clock preference. The last generic Gradle release output is **Standard** (HOME disabled), SHA-256 `353CAD096E3EF740B4D91375BD60DD45293ABDB070BE714FB4D70A34E557B988`. The physical unit stayed on the separately retained **Home** build.

### Physical update and recovery

TCL G10 AU02, Android 14, 1920 × 1080 logical UI at 320 dpi. Verified stock, Settings and app details routes. The signed update preserved five pins. The installed APK matched the retained Home build. Cold launch was 1,436 ms, warm return 79 ms and first measured post-reboot launch 987 ms. Sampled PSS was 126,470 KiB after the game and 104,756 KiB at the end. No BaranTV crash appeared in the checked logs.

Enabled BaranTV Home via the ordinary permission dialog. The service bound and handled single and repeated ADB Home events. Open Stock Launcher paused redirection. Home stayed at Google TV until BaranTV was reopened and routing resumed. After a verified reboot, the Android Home role still named BaranTV and permission was enabled, but the service was unbound. The TCL startup log reported a forbidden service bind. Repeated Home arrived at Google TV. Disabled the service in Settings as requested and verified both the UI and service state. The app tile works. Stock packages and the existing role were preserved.

Apps grid measurements used a warm-up and three sets of three loops (right ×4, down ×2, left ×4, up ×2). Per-process `gfxinfo` deltas showed 37, 31 and 16 janky frames per 324 before reboot (84/972, 8.64%) and 32, 23 and 13 after (68/972, 7.00%). The earlier standalone 10/892 used a different session and workload. Recheck frame timing under matched conditions before attributing the change.

### Side-by-side review

| Reference | Physical observation |
|---|---|
| L01 Home | Ambient background, local date, one row of five real favorites, recents, plus Gaming and Inputs in the header. |
| L02 Apps | Five-column grid, 15 items, filters and focused tile visible. |
| L03 Search | On-screen keyboard and local results. The query `moon` returned only Moonlight and could be cleared. |
| L04 Management | Hold OK opened the right-hand panel over the current screen. Destructive uninstall omitted. |
| L05 Settings | Two columns, visible appearance, wallpaper, clock and focus controls. |
| L06 Recovery | Four actions and Back worked for navigation. Tested stock escape. No preference reset. |
| Inputs | Three standby ports. Pinned HDMI 3 sixth, verified it, then removed it. Live switching remains open. |
| G01 Gaming | Real PC and one title with a neutral tile. First save moved focus to the Home header while Gaming remained selected. Down returned to content. |
| G02 Details | Favorite toggle restored. Open Moonlight handed off to the external client. Back restored detail focus. Repeated requests deduplicated. |
| G03 Connection | Explicit check showed online. Status later expired. Pairing and PC selection remained in Moonlight. |
| G04 Profiles | Reviewed four requests and Maximum eligibility. Performance remained requested. Applied settings were controlled manually in Moonlight. |
| G05 Status | Successful client handoff was immediate. No separate physical frame captured for the transient or failure states. |

Five favorites, the PC, Mini Metro and one request remained after reboot. A request conveys no proof of play time. All TV navigation used ADB. Physical remote, gamepad, large-text acceptance on TV and live HDMI remain open.

### HEVC menu measurements

The installed Sunshine service and Moonlight 12.2 used the existing pairing. The same Mini Metro menu session resumed between trials. Bitrates are requested targets. Means are from short samples. The last column uses the Moonlight SurfaceView's valid SurfaceFlinger presentation timestamp intervals, independent of client counters.

| Target | Mbps | Samples | In FPS | Client FPS | Network ms | Decode ms | Surface updates/s |
|---|---:|---:|---:|---:|---:|---:|---:|
| Steam Big Picture 1080p60 | 20 | 3 | 60.12 | 60.12 | 2.67 | 6.06 | 45.73 |
| Mini Metro 1080p60 | 20 | 4 | 60.10 | 60.09 | 2.75 | 6.24 | 46.31 |
| Mini Metro 1440p60 | 30 | 4 | 60.04 | 60.04 | 2.25 | 1.34 | 47.10 |
| Mini Metro 4K60 | 40 | 4 | 59.98 | 60.10 | 2.00 | 17.54 | 51.02 |
| 4K frame cap | 40 | 4 | 59.03 | 59.04 | 2.00 | 18.21 | 50.76 |
| 4K cap repeat | 40 | 3 | 59.01 | 59.01 | 3.67 | 18.85 | 51.31 |

Network drops read 0% in all 22 samples. Additional windows without screenshots averaged 43.77, 51.17 and 50.88 updates/s for 1440p, 4K and capped 4K. The idle Steam screensaver may have affected some samples. The cap repeat followed a fresh foreground menu check. A 60 Hz frame lasts 16.67 ms. Mean 4K decode exceeded that interval and the cap did not bring observed presentation to 60/s. These are menu measurements without optical or input-latency verification. No stable gameplay profile established. Stopped escalation at 40 Mbps.

An active unmuted stereo 48 kHz track was present. No listening test or gameplay. Closed Mini Metro and ended the Big Picture stream. Restored Moonlight's original 4K60, 80 Mbps, HEVC, lowest latency, HDR off and statistics off. The 80 Mbps setting was restored only. Steam and the existing Sunshine service remained running. No driver, firewall or monitor changes. Verified TV asleep and screen off.

### Initial packaging

**2026-12-30 · G4-03 · packaging stage.** The owner requested the combined Home APK and deferred all testing and TV deployment. The source combines dev/gaming at a6c2975 with dev/launcher-1.2 at 9e2a8f1. Both predecessors used code 3. The new release uses package `dev.barantv`, version 2.0.1, code 4 and the existing local signing identity.

The offline Gradle 8.13 wrapper ran `:app:packageRelease` with `-PenableHome=true`, the existing private signing inputs and `-x :app:lintVitalRelease` for this packaging-only request. Normal build settings remain unchanged. R8 packaging succeeded. Gradle reported deprecated features and left symbols in two native dependency libraries. Output `app/build/outputs/apk/release/app-release.apk` was delivered as `BaranTV-2.0.1-Home.apk` (5,826,241 bytes). SHA-256 `0E90DEF6DCFDDA2F9015F9AAD22D0C64ED18E3B0C96CF0A873846D1F6CDF32B6`.

The initial packaging step preceded the owner's authorization for the trials above. Older results below describe separate sessions.

## Gaming · Wi-Fi menu trial · 2026-12-30

The owner authorized a portable Sunshine v2026.914.233613 test, stock Moonlight 12.2 on the TCL G10 and the Steam Big Picture and Mini Metro menus. Release assets matched their upstream digests. The owner paired locally. No controller driver, new display or Windows service was installed. The TV ran the standalone 1.2.0 launcher, so this trial does not establish a working integrated launcher handoff.

The source game reported 3840 × 2160 fullscreen. The panel reported 60 Hz. Both ends were on Wi-Fi. An initial 40-ping check returned all packets with a 1 ms median. Audio was stereo. The owner confirmed Steam picture and sound and responsive movement in the 1080p game menu. Moonlight resumed the session successfully. No gameplay, save, TV gamepad forwarding or input-to-photon measurement was performed.

| Source and target | Samples | Mean incoming FPS | Mean Moonlight rendering FPS | Mean network ms | Mean decode ms |
|---|---:|---:|---:|---:|---:|
| Steam 1080p60 20 Mbps AVC | 4 | 59.91 | 59.79 | 2.25 | 0.65 |
| Mini Metro 1080p60 20 Mbps AVC, including resume | 7 | 60.06 | 59.85 | 2.00 | 0.99 |
| 4K60 50 Mbps HEVC, lowest latency | 5 | 60.13 | 60.13 | 2.40 | 15.42 |
| 4K60 50 Mbps HEVC, balanced | 4 | 59.92 | 58.20 | 2.75 | 16.11 |
| 4K60 50 Mbps HEVC, smoothest | 4 | 60.30 | 59.80 | 3.00 | 19.27 |

The owner requested 4K at 50 Mbps directly. The 1440p and 40/60/80 Mbps ladder was not validated. On the first 4K AVC attempt the Realtek codec reported errors and Moonlight exited with a native crash. Enabling HEVC on the host and preferring HEVC on the client yielded a verified 3840 × 2160 stream via NVENC and the Realtek HEVC decoder. The owner still reported slight stutter. Snapshot network loss read 0% throughout the measured windows. Loading samples were excluded, including 27.8 FPS at game startup and 97.43 ms decode immediately after connecting at 4K. A 50 Mbps request did not exercise continuous 50 Mbps traffic. The entire TV Wi-Fi receive counter averaged 14.34 Mbps in one eight-second 4K interval.

Presentation was measured separately as the number of intervals divided by the time between first and last valid present timestamps from the Moonlight SurfaceView BLAST layer. The 4K low-latency, balanced and smoothest averages were 46.62, 38.02 and 55.90 updates/s over four short windows each. With the overlay off, smoothest averaged 52.40 over six windows and 44.44 over three later windows. These are compositor observations, not optical panel measurements. The 1080p60 20 Mbps repeats with the overlay disabled averaged 48.36 updates/s for AVC low latency, 47.88 for AVC smoothest and 44.52 for HEVC low latency, five windows each. The observed menu motion and low decode time favor AVC low latency for the next baseline. Continuous 60 presentations/s was not established at either resolution.

The combined debug/test builds and lint passed with 11 dependency notices. An isolated Android 14 emulator first reported 33/34 with a wrong-thread exception in a profile validation dialog case. The gaming-only repeat passed 10/10. A later clean full rerun passed 34/34. The initial failure remains an intermittent risk. Emulator work overlapped the initial Steam session. It had finished before the 4K trials.

Steam applied an approximately 37 MB Mini Metro update before launch. At the owner’s request the operator closed the game, ended the Big Picture session, removed both temporary TV-only Private network rules and stopped the portable host. The Steam client remained running. Windows still reported 3840 × 2160 at 143 Hz. Moonlight retained the pairing and the 1080p60 20 Mbps AVC low-latency profile with HDR and statistics off. After returning to BaranTV, the TV entered standby with the screen verified off. A future stream needs the portable host running with local connectivity restored. Both gates remain open. Further evaluation should use an agreed sustained gameplay workload with physical input, stable frame pacing and audio checks.

## Standalone Launcher · physical TV · 2026-12-30

L2-01 to L4-02, TCL G10 / Android 14 AU02, 60 Hz, 1920×1080 logical, 320 dpi. The owner approved a Launcher-only window, then requested a retained BaranTV selection through the Android picker. The new local preflight backup and its integrity check completed before installation. One operator used the paired transport. The integrated build, Gaming, PC and streaming were outside the window. No personal captures or backup data belong in Git.

**HOME outcome · blocked.** An ordinary signed 1.1.0 installed with its alias disabled. The independent Home and Settings routes worked with ADB and the owner confirmed both physical buttons. The TV tile, Android Settings, package-specific application details, local reset and explicit stock return worked before the candidate trial. The signed version-code 2 candidate from f70cddd with enableHome=true passed package checks. Its signing certificate and code matched the standard package. Only AndroidManifest.xml and version-control metadata differed inside the APK.

The operator selected BaranTV in the supported HOME settings screen at the owner's request. Reopening showed BaranTV selected, with dev.barantv holding the HOME role. The default MAIN/HOME resolver still returned the stock package, priority 2. Setup recovery had priority 1 and BaranTV 0. Two injected Home presses from Android Settings went to stock, even after dev.barantv/.HomeEntry ran as type=home. Owner button results above predate this change. No shell default assignment, remap, stock disablement, forced uninstall or reboot. The role remains selected as requested. Rechecked the Google TV application tile, stock dispatch and Settings return, then left the clean BaranTV Home screen visible. All other installed and enabled package sets and the 19 compared system settings were unchanged. No app crash or ANR surfaced in the retained Android events.

| Case | Observed on standalone 1.1.0 |
|---|---|
| L01, L02 | Verified 0, 1, 6 and 8 favorites, one scrolling lane, actual 14-tile Android TV catalog, partial last row, A–Z, favorite and recently installed filters, empty favorite action, app return and recents deduplication. |
| L03 | Checked remote keyboard, Shift, symbols, space, cursor edits, clearing, mixed case, empty result, recall, ten distinct searches and no additional entry while history disabled. Settings and Play Store returned to the search result. Play Store took two Back events. |
| L04, L05 | Long OK, short OK, modal cancel, alternate management directory, app details identity, mixed reorder cancel/save, local hide/search exclusion and unhide, refresh, scroll bounds, appearance choices, six accents, both clocks, visibility controls, motion override, accessibility, history confirmations and About worked. |
| L06 | Exercised all four cards. Canceled then confirmed a reset of fresh test preferences only. Restart of the cached app process preserved test preferences and mixed HDMI order before reset. Package-only implicit start failed. Explicit component and real Google TV tile launches worked. |
| Inputs | Three standby ports. Added ports 1 and 3, reordered port 3, removed port 1, checked input-specific actions and persistence. No signal or cable manipulation. |
| Visual review | Compared all six private frames with the originals. Single-row Home, five columns, right panel, settings panes and standalone cards fit. Lighter clock, real banners, Inputs header, subtler focus and localized app names differ. No voice/language controls or direct uninstall. |

### Physical measurements

Cold total/wait 1692/1745 ms, hot 166/172 ms, restarted cold 1314/1322 ms. One sample each. Direct candidate alias COLD 896 ms. First idle PSS/RSS 91604/142256 KiB, return PSS 93327 KiB. Brief CPU snapshots 0% and 1%. The mixed first process recorded 563/2080 janky frames, p50/p90/p95/p99 25/48/65/113 ms. These include transitions.

The isolated grid sequence used one warm-up and three passes of right ×4, down ×2, left ×4, up ×2 for each wallpaper. Same 14 apps, default motion, same gfx collection interval. Frame deltas and end PSS below.

| Wallpaper | Janky / rendered | PSS KiB |
|---|---:|---:|
| Ambient | 100 / 298 | 119976 |
| Solid | 1 / 298 | 102885 |
| Ambient repeated | 100 / 297 | 111082 |

The difference reproduced. The cause within the rendering pipeline remains unproven. Restored the original ambient wallpaper. A separate 13-item dark configuration with reduced motion and high visibility produced 0/30 janky frames. Do not compare it as a controlled single-variable run.

Ran the archived f70cddd Launcher wrapper offline with JDK 17, Gradle 8.13, testDebugUnitTest, assembleDebugAndroidTest and lintDebug. All 31 JVM cases passed and lint reported no issues. The instrumentation APK was built only. Earlier emulator results remain separate. Pending physical coverage includes a live HDMI signal and return, unplug, reboot, true offline recovery, package loss, large fonts and external keyboard/controller. Actual Home routing and reproducible frame loss prevent full sign-off.

## Combined 2.0.0 candidate · 2026-12-29 · d61016f

The [owner-approved exception](MILESTONES.md) permits implementation and offline verification. The [combined acceptance plan](ACCEPTANCE_PLAN.md) lists the unexecuted steps. Both gates remain **NOT PASSED**. No ADB access, deployment to a TV or emulator, pairing, host endpoint probing, external client dispatch, streaming, capture of a user screen, display changes or HOME changes occurred in this phase.

| Offline check | Result |
|---|---|
| Source assets | Fifteen Git blobs match the supplied PNGs. All five Gaming designs and notes reviewed before implementation. |
| Standard Windows wrapper tasks | `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug` succeeded. 59 JVM tests, 0 failed or skipped. Lint had 0 errors and 11 dependency/tool version notices. The instrumentation APK was compiled only. |
| Headless rerun | `.\gradlew.bat --max-workers=2 -PjvmNavigation=true :app:testDebugUnitTest` passed 95/95 with no errors or skips. Those comprise the same 59 tests plus 34 shared Compose navigation cases and two JVM rendering cases. No Android instrumentation runner on a device. |
| Logic | 31 pre-existing Launcher, HDMI and UI logic cases, 12 Gaming catalog and storage cases, 2 profile rules cases, 14 controller and platform policy cases. Simulated reachability, denied actions, repeated OK, stale callbacks, retry, timeout, activity return and evidence expiry. No packets or real client required. |
| Navigation | 18 Launcher, 6 HDMI and 10 Gaming cases ran in Robolectric API 34 with fixtures. App selection, management, remote key handling, restoration, favorite ordering, HDMI alternatives, editor validation, handoff/cancel and profile gates exercised. The test harness supplies dialog window activation on Robolectric when absent. No focus selection is simulated by that callback. |
| Visual review | Two 1920 × 1080 fixture runs at 960 × 540 dp, font factors 1 and 2, native graphics. Reviewed G01–G05, including checking and error states. The local samples are generated under `app/build/reports/gaming-render`. They use test titles and simulated client state. These are software renders, never TCL screenshots. |
| Tooling | PowerShell scripts parsed successfully. The offline comparison script produced six Launcher sections, five Gaming sections, and four for an explicit immediate handoff in a scratch directory. Device commands remain unexecuted. |

The first integrated JVM run recorded 7 failures in 90 cases. Three focused editor tests timed out even with manual clock advancement. A known [Robolectric dialog measurement issue](https://github.com/robolectric/robolectric/issues/8460) matched the failure. Letting the content size the TV editor fixed it with normal clocks. Four Launcher and HDMI panel cases needed the simulation's missing window activation. The complete suite then passed. Visual inspection found an oversized Game Details strip, a wrapped action and a clipped initial PC card with enlarged text. Adjusted weights and spacing and added geometry assertions. All 95 passed again.

| Screen | Implemented behavior and review decision | Pending physical evidence |
|---|---|---|
| G01 | Selected PC, three quick actions, five standard-width titles, single scrolling row, local request history and confirmation. Neutral cards use the real local title. | Real catalog, long labels, couch readability, physical remote and controller |
| G02 | Shared ambient fallback and game title, explicit Open Moonlight, separate star, edit/remove and compact profile and PC strip. No licensed game art supplied. | IME, title entry, actual return and durable edits |
| G03 | Two panes, stored PC selection, private numeric address validation and single-port check. Pairing and discovery delegated to Moonlight. No WOL dispatch. | Actual trusted LAN, pairing, unavailability and external client behavior |
| G04 | Four requests, preview separated from selection, manual workflow, owner reports, conditional 60 Mbps step before Maximum. | Applied codec, supported presets and measured results |
| G05 | Event-driven preflight, cancel, failure and retry with origin restoration. Fast handoffs may omit an interim frame. No simulated stream confirmation. | Client reaction, external activity return, genuine failure and launch timing |

### Release audit

The standard signed candidate is `app/build/outputs/apk/release/app-release.apk`, package `dev.barantv`, version 2.0.0 (3), 4,282,853 bytes. SHA-256 is `B701AACB4566170C3EA5E7EF4FC641D7E2549578E698E32C335B76387BDC6B76`. The existing signing helper built the R8 release with no key or HOME initialization. APK v2 signature verified and the signing certificate matched 1.1.0. The release audit confirmed nine branding PNGs, Leanback entry, disabled HOME alias, no full-size mockups, expected scoped visibility and the reviewed permission set including INTERNET for a selected local TCP endpoint. Debug and preserved standalone audits passed separately. Build products and credentials remain local.

### Benchmark status

No baseline or higher step ran. Highest stable profile, actual rendering resolution, delivered stream, latency, frame drops, decoder, audio, controller and network limits are **unknown**. No 4K60 claim. Use [the staged evidence sheet](ACCEPTANCE_PLAN.md#streaming-trials--f). Official version and license review and capability decisions are in [Gaming](GAMING.md).

## 1.2.0 · TCL G10 AU02 · 2026-12-30

Signed Home release from 6bb4427, version code 3. Local artifact `work/BaranTV-1.2.0-Home.apk` under the release worktree, SHA-256 `04CB24049FF1836EB64B17FBB541AF076D19BE201E317EC7BA6E90FCFF84E468`. The installed APK matched byte for byte. Same certificate as the saved 1.1.0 APK. Existing preferences and five pinned apps were retained. No stock packages were modified.

* Offline Gradle unit tests, debug assembly, Android test assembly and debug lint passed. 40 JVM cases, no lint issues. Android 14 read-only emulator at 1920 × 1080 and 320 dpi ran 24 instrumentation cases successfully (18 launcher and 6 HDMI).
* `Build-Release.ps1 -EnableHome` signed the Home build. `Test-LauncherPackage.ps1` accepted the signed 1.1.0 baseline, normal debug and signed 1.2.0 Home APK. Verified three opaque 1080p assets, no Internet permission and the limited Accessibility configuration. Used the approved install script with a hash-pinned in-place update.
* Android held the BaranTV Home role but resolved HOME to Google TV. The owner authorized the optional service through the Android Settings UI. Settings displayed the generic text-collection notice. The package and implementation restrict processing to LauncherX window identity and timing, without text, keys or content. An in-place update left the service listed but unbound. Turning **BaranTV Home** off and back on in the normal UI restored binding. No privileged setting writes.
* An early build left Google TV in front after a second Home command 450 ms later. The release checks for its own intervening focus with a burst cap. Same sequence returned to BaranTV. On the final build ADB Home from Android Accessibility, the management panel and Search returned to Home. Settings opened the Android settings screen and Back restored the Apps grid focus. Open Stock Launcher paused routing and a further Home stayed on stock. The tile reopened BaranTV. Resume restored routing. Six redirect requests before reboot, zero dispatch exceptions.
* Visual check on the physical TV included Home, 14 apps, search results, management, Home routing, recovery and three standby HDMI ports. Verified the saved screen capture guard with the Home alias. No port changes or playback. Captures and device data remain private.

### Measured focus animation

60 Hz, 1920 × 1080 logical surface, default wallpaper and motion, same Apps grid. Warm up once, then run three laps of four Right, two Down, four Left and two Up key events. Use counter differences with a stable graphics start timestamp for each series. Do not use cumulative launch counters or infer panel FPS.

| Configuration | Late / rendered | Rate |
|---|---:|---:|
| 1.1.0 mountains | 100 / 298 | 33.56% |
| 1.1.0 solid control | 1 / 298 | 0.34% |
| 1.1.0 mountains repeated | 100 / 297 | 33.67% |
| 1.2.0 precomposed first pass, three series | 18 / 891 | 2.02% |
| 1.2.0 final A | 4 / 297 | 1.35% |
| 1.2.0 final B | 3 / 297 | 1.01% |
| 1.2.0 final C | 3 / 298 | 1.01% |
| 1.2.0 final pooled | 10 / 892 | 1.12% |

End PSS readings 108712, 109452 and 108086 KiB. The target was met on this route. This does not measure cold start latency or every screen. The firmware may briefly show Google TV during routing.

### Startup and acceptance

One system reboot. The paired transport reconnected on the second check at about 61 seconds, using 30-second intervals and identity verification. **Automatic routing failed after reboot.** Android retained the selection and permission, but the stock Home activity resumed and the service was unbound. The system recorded TclAppBoot refusing to bind the service. An unrelated AirPlay power prompt was dismissed with Back. The Home key still went to Google TV. BaranTV launch alone did not immediately recover routing. After opening BaranTV and returning to the Accessibility panel the service rebound, and a Home check succeeded. Automatic rebinding was not established. The normal, visible TV menus examined did not expose a specific startup allowance for this app. No bypass or new permission was used.

Because the owner conditioned retention on a successful trial, the operator disabled BaranTV Home through the normal Android UI. Verified the cleared enabled and bound lists, the app's Off indicator, working Google TV Home and the unchanged Android Home selection. Five favorites were still present. The release remained installed, with the BaranTV screen in front before sleep. Two power checks returned Asleep.

Physical remote behavior on this version, waking from extended standby, live HDMI switches and owner visual acceptance remain open. Phase 1 gate remains **NOT PASSED**. No gaming or streaming work.

## Earlier verification

## L0-01 · Read-only baseline, 2026-12-29

Reviewed AGENTS, CODEX_GOAL, UI_DESIGN, both asset notes, all six 1672 × 941 references and all four branding masters. Dimensions match the contract, including transparent RGBA wordmark. Original Home has one favorites lane. Recovery stands alone. No prior source or Git history. Origin matched the supplied public repository and returned no refs or open issues at kickoff.

TCL G10, Android 14 UTT2.250416.001 AU02, June 2026 patch, RTD2875P, armeabi-v7a, 384m heap setting. 1,908,812 kB RAM, 530,956 kB available at sampling. Data partition 5,601,780 KiB available of 8,316,928. 3840 × 2160 panel at 60 Hz, Android override 1920 × 1080 at 320 dpi (960 × 540 dp). No mode changes. 20 Leanback activities, 169 installed packages, none disabled.

The parent folder holds a pre-cleanup backup, checksums and instructions for restoring individual apps. Preserved outside Git. Prior session removed eight packages for the current user. Comparing current package names against the 175-package backup shows six absent. E-Sticker and Waterfall are listed again. No changes made to that state.

ADB resolution only: Google TV LauncherX HomeActivity is default. Android Settings, HomeSettingsActivity and package details resolve. Dispatch, rollback and device functionality remain untested. No interactive actions taken.

## Local integration · 2026-12-29

- Android API 35 and Build Tools 35.0.0 installed through the existing licensed SDK. Gradle 8.13 and its wrapper JAR verified by SHA-256. Java 17, build versions in [Architecture](ARCHITECTURE.md).
- Debug app and instrumentation APKs assembled. The initial 24 JVM tests passed, including Windows-compatible AndroidX Okio-backed DataStore file reopen/corruption tests and a 1,000-item catalog. The Android runtime uses preferencesDataStore. The first JVM attempt exposed a Windows file replacement failure with the standard JVM backend. Android persistence was checked separately in the emulator as described below. Physical persistence is pending.
- Debug lint passed with 0 errors and 11 dependency update warnings. Local SDK path escaping was corrected. No lint baseline or test exclusions.
- A dedicated headless x86_64 Android 14 phone image used the 1080p TV device profile, 320 dpi. Initial system UI ANR and touch mode invalidated the first focus trial. After explicit focus handling 9/10 passed. A partially visible final favorite was treated as fully visible. After adjusting viewport calculations 10/10 passed. Instrumentation uses a fake catalog. This is not TCL firmware evidence.
- Manual emulator checks with a real package manager found the other installed BaranTV variant and Android System Tracing. Verified debug activity dispatch from release and Back to the prior app tile. Inspected empty Home, Apps, Search, Settings and standalone Recovery. Recovery text reflow initially shifted the icons. The revised layout reserves two lines for all descriptions.
- Optional microphone, unsupported content search, storage totals, third-party artwork and uninstall are omitted. Keyboard edits, local app search, app info and hidden-app recovery are provided. The four action cards include honest stock guidance on unsupported systems.
- The release package audit checks signature, manifest permissions, HOME disabled, icon/banner bindings, compiled resource dimensions and absence of full-size masters or reference mockups. The preflight dry run sees Google TV as default. An approved physical installation has not occurred.

## Preserved Launcher release 1.1.0 (version code 2) · HDMI favorites · f70cddd

The original signed APK was preserved at `work/BaranTV-1.1.0.apk` before building the combined candidate, 3,893,745 bytes, SHA-256 `CA8EF4D11218FDA0B317E24114034F9965BF2537F0967BA2076E5B565351F924`. Earlier measurements below refer to 1.0.0. The 1.1.0 build and checks ran on 2026-12-29.

- Unit tests passed 31/31, including six new input tests. Debug lint reported 0 errors and 11 dependency notices. The explicitly targeted Android 14 emulator ran the entire debug instrumentation suite in 70.113 s with 24/24 passing. Six scenarios cover input refresh, signal changes without switching, explicit requests, pin/open/unpin, a missing port, access from Settings and mixed reordering. The switch tests dispatch to a test double.
- The signed standard release built with R8. Its signature, permissions, scoped visibility, nine branding resources and disabled HOME alias passed inspection. Upgrade over 1.0.0 on the isolated emulator succeeded. One cold start took 1,507 ms with PSS 39,949 KiB shortly after launch. On that non-TV Android image the Inputs tab showed the remote fallback and a Refresh button. No simulated ports appeared in the signed release.
- Read-only TCL G10 inspection mapped the system passthrough service hardware IDs 15, 16 and 17 to HDMI 1, 2 and 3. All three channel-typed and package-scoped URIs resolved to the system TCL TV activity. The untyped URI resolved to a browser. The physical dry run showed Google TV still default and BaranTV absent. No input was selected or launched on the TV.
- A separate local QA build used a fixed snapshot of these three ports. Its source switching was disabled. Verified a long Enter on HDMI 2, pin to Home, retention through process restart and the preview message on OK. The emulator-only build uses a separate package and preferences and stays outside Git. Checked the signed APK for absence of the preview labels and package.
- Outstanding hardware evidence includes device-side API visibility and labels, live signal updates, source requests and actual video, physical remote return, app persistence and the full owner acceptance procedure in [Device tests](DEVICE_TESTS.md).

## Validation record · release 1.0.0 (version code 1)

The release is generated locally at `app/build/outputs/apk/release/app-release.apk` from 098b7d1. The signed APK is 3,877,289 bytes, SHA-256 `53299C6C894F720D70FBF4DAEC12D5F76D24FFE47F6940DA547DDE222EBEE691`. The signing identity and protected password are local only. Preserve the original key to update an installation.

| Check | Actual result |
|---|---|
| Clean Git archive from fce9235, no local.properties, Android SDK from ANDROID_HOME, Gradle --no-build-cache | Debug APK, test APK, JVM tests and debug lint successful. All 81 tasks executed. Subsequent cold-start, input, search and text scaling changes tested separately. |
| gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest | 25 JVM tests, zero failures or skips, including visibility changes against a reused search index. Final local lint had 0 errors and 11 newer-version notices. Debug APKs assembled. |
| Explicit emulator target, am instrument -w dev.barantv.debug.test/androidx.test.runner.AndroidJUnitRunner | 18 passed in 58.272 s, no failures. Includes 43-item grid, final partial row, edge favorites, editing, search visibility, missing icons, hold suppression, reorder draft, accent selection, last hidden app, recovery, reset acknowledgement, loading-to-favorites focus, changing cards during a hold, controller A/B, B inside a dialog and 200% text layout. |
| Build-Release.ps1 and Test-LauncherPackage.ps1 | R8 release built, v2 signature valid, nine PNGs, no source-size mockups, only expected visibility and permissions, HOME alias off. Conventional icon, banner and transparent wordmark rendered in local inspection. |
| Install-BaranTV.ps1 -WhatIf with release | Target verified, release absent, Google TV still default. No install requested. |

### Manual emulator results

The explicit Android 14 virtual target was independent of the TV. It used two virtual CPUs, software graphics and the 1920 × 1080 density-320 profile. Debug and release were both present for cross-app testing. A platform long-press initially launched a tile early. Handling the framework long-press flag fixed the issue. A subsequent panel check showed only the dialog action highlighted. The release retained a pinned app and recent entry after package update, and setting a 12-hour clock survived process termination and restart. Cancel preserved the selection and clock. Confirm restored defaults, empty Home and 24-hour time. Home and relaunch returned to BaranTV successfully on this emulator.

On 8db3a42, one cold start measured 1,167 ms and 46,021 KiB PSS after initial rendering. A second cold start after the clock change took 990 ms. Returning from emulator Home took 112 ms (HOT). After the interaction sequence, PSS was 47,031 KiB and RSS 135,688 KiB. The emulator reported 74 janky frames out of 232, frame times p50 24 ms, p90 40 ms, p95 65 ms and p99 300 ms. Rendering on this software emulator is uneven. These are diagnostic samples only. They do not establish TCL performance or a sustained frame rate.

### Input and search retest · 852a11e

Both targeted regression tests failed before the input changes. Moving focus during a hold could open the previous card's panel. Controller B also failed to return from Apps. Both tests passed after the fixes. A third case verifies that B dismisses a dialog and restores the same tile. All 17 tests passed in 47.538 s on that revision. The latest full result above includes all three.

On the same virtual device, the signed release update installed over the previous release. A cold start took 1,424 ms with PSS 41,239 KiB sampled about one second after launch. Controller A opened Search. Typing `bara` found the other installed BaranTV variant. B ended editing, then returned Home. In Apps, a long OK opened the management panel and B closed it with focus on the original tile. These were injected Android key events on the emulator. Hardware input, responsiveness and actual TCL rendering remain unverified.

### Text scaling and offline retest · 098b7d1

The isolated Android 14 emulator used the same 1920 × 1080, 320 dpi profile. With system font scaling set to 150% and 200%, the prior release shortened even the name BaranTV in Recently opened. At 200% the Accessibility label split inside the word and the first Recovery card lost its lower focus edge. The new instrumented test failed on the original truncated name. Increasing width alone still left a 61 px line in a 56 px box. With the scaled minimum height it passed, including the Settings and Recovery assertions and safe Cancel focus. Long names may still ellipsize.

The signed update retained its recent entry. Home showed the full label at 150% and 200%. At 200% Accessibility fit on one line and all four Recovery cards fit with the focus border visible. The Settings panes scroll to reveal additional rows. At the target logical width, Favorites keeps a single row of six at default size, five at 150% and four at 200%. A cold launch at 150% took 1,108 ms with 41,540 KiB PSS shortly after launch. This is a single emulator observation.

On the emulator only, the Android default network changed from Wi-Fi to none and back to Wi-Fi. Airplane mode alone left Wi-Fi active, so the observation used the actual network reported by Android. The header showed disconnected. Opening the other installed BaranTV variant from Apps succeeded with no default network. Back resumed the release on the original tile. The Wi-Fi indicator returned on reconnection. Rechecked the default font scale, radios and default network before closing the emulator. These tests do not prove physical TCL offline, stock launcher or remote behavior. TCL preflight remained read-only with no install.

### Visual review and outstanding acceptance

A local six-pair viewer is under ignored `captures/emulator-review/comparison.html`. The captures are from the release integration pass, with Home recaptured after the cold-start correction. They are explicitly emulator evidence. No private captures or test data enter Git.

| Screen | Emulator observation | TCL verification needed |
|---|---|---|
| L01 | Live clock/date, a single favorites lane and separate compact recent lane. Empty action also inspected. | Empty, one, six and more than six real cards, overscan and return focus |
| L02 | Five-column grid, real banners, label and favorite star. Two other launchable activities on the virtual image. | Full catalog, scrolling, icons, fresh install and removal refresh |
| L03 | Text editing, QWERTY, clear and local match displayed. No microphone or unsupported destinations. | Physical keyboard, D-pad, history and clear round-trip |
| L04 | Dimmed app grid and a single focused action in a right panel. Real version, no guessed sizes or uninstall. | Remote hold duration, actions, hidden recovery and app details |
| L05 | Six categories with six appearance rows, swatches, switches and wallpaper preview. | Text sizes and contrast, all choices, actual volume and settings integration unaffected |
| L06 | Standalone four cards, first card explains unavailable Google TV on emulator. Cancel initially focused, confirmed reset works. | Real Google TV launch and return, system settings, own details and independent escape path |

The same supplied mountain image is used throughout, with a darker overlay on dense screens. Header icons are consistent across routes. Only the active control receives focus glow. Real catalogs replace illustrative content. Physical measurements, verified recovery, owner visual review, hardware input checks, restart and all remaining [UI acceptance items](UI_DESIGN.md#7-phase-1-design-and-device-acceptance-checklist) remain open.
