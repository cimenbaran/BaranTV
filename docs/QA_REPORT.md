# Launcher verification

## L0-01 · Read-only baseline, 2026-12-29

Reviewed AGENTS, CODEX_GOAL, UI_DESIGN, both asset notes, all six 1672 × 941 references and all four branding masters. Dimensions match the contract, including transparent RGBA wordmark. Original Home has one favorites lane. Recovery stands alone. No prior source or Git history. Origin matched the supplied public repository and returned no refs or open issues at kickoff.

TCL G10, Android 14 UTT2.250416.001 AU02, June 2026 patch, RTD2875P, armeabi-v7a, 384m heap setting. 1,908,812 kB RAM, 530,956 kB available at sampling. Data partition 5,601,780 KiB available of 8,316,928. 3840 × 2160 panel at 60 Hz, Android override 1920 × 1080 at 320 dpi (960 × 540 dp). No mode changes. 20 Leanback activities, 169 installed packages, none disabled.

The parent folder holds a pre-cleanup backup, checksums and instructions for restoring individual apps. Preserved outside Git. Prior session removed eight packages for the current user. Comparing current package names against the 175-package backup shows six absent. E-Sticker and Waterfall are listed again. No changes made to that state.

ADB resolution only: Google TV LauncherX HomeActivity is default. Android Settings, HomeSettingsActivity and package details resolve. Dispatch, rollback and device functionality remain untested. No interactive actions taken.

## Local integration · 2026-12-29

- Android API 35 and Build Tools 35.0.0 installed through the existing licensed SDK. Gradle 8.13 and its wrapper JAR verified by SHA-256. Java 17, build versions in [Architecture](ARCHITECTURE.md).
- Debug app and instrumentation APKs assembled. 24 JVM tests passed, including Windows-compatible AndroidX Okio-backed DataStore file reopen/corruption tests and a 1,000-item catalog. The Android runtime uses preferencesDataStore. The first JVM attempt exposed a Windows file replacement failure with the standard JVM backend. Android persistence still needs separate verification.
- Debug lint passed with 0 errors and 11 dependency update warnings. Local SDK path escaping was corrected. No lint baseline or test exclusions.
- A dedicated headless x86_64 Android 14 phone image used the 1080p TV device profile, 320 dpi. Initial system UI ANR and touch mode invalidated the first focus trial. After explicit focus handling 9/10 passed. A partially visible final favorite was treated as fully visible. After adjusting viewport calculations 10/10 passed. Instrumentation uses a fake catalog. This is not TCL firmware evidence.
- Manual emulator checks with a real package manager found the other installed BaranTV variant and Android System Tracing. Verified debug activity dispatch from release and Back to the prior app tile. Inspected empty Home, Apps, Search, Settings and standalone Recovery. Recovery text reflow initially shifted the icons. The revised layout reserves two lines for all descriptions.
- Optional microphone, unsupported content search, storage totals, third-party artwork and uninstall are omitted. Keyboard edits, local app search, app info and hidden-app recovery are provided. The four action cards include honest stock guidance on unsupported systems.
- The release package audit checks signature, manifest permissions, HOME disabled, icon/banner bindings, compiled resource dimensions and absence of full-size masters or reference mockups. The preflight dry run sees Google TV as default. An approved physical installation has not occurred.

## Validation record · release 1.0.0 (version code 1)

The release is generated locally at `app/build/outputs/apk/release/app-release.apk` from 8db3a42. The signed APK is 3,877,289 bytes, SHA-256 `1DD7E6F86044655E0172458DD3DDC747DE2A7BF6DC1CAD9AD6EB9D60FA032A1F`. The signing identity and protected password are local only. Preserve the original key to update an installation.

| Check | Actual result |
|---|---|
| Clean Git archive from fce9235, no local.properties, Android SDK from ANDROID_HOME, Gradle --no-build-cache | Debug APK, test APK, JVM tests and debug lint successful. All 81 tasks executed. Subsequent cold-start change tested separately. |
| gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest | 24 JVM tests, zero failures. Final local lint had 0 errors and 11 newer-version notices. Debug APKs assembled. |
| Explicit emulator target, am instrument -w dev.barantv.debug.test/androidx.test.runner.AndroidJUnitRunner | 14 passed in 60.995 s, no failures. Includes 43-item grid, final partial row, edge favorites, editing, search visibility, missing icons, hold suppression, reorder draft, accent selection, last hidden app, recovery, reset acknowledgement and loading-to-favorites focus. |
| Build-Release.ps1 and Test-LauncherPackage.ps1 | R8 release built, v2 signature valid, nine PNGs, no source-size mockups, only expected visibility and permissions, HOME alias off. Conventional icon, banner and transparent wordmark rendered in local inspection. |
| Install-BaranTV.ps1 -WhatIf with release | Target verified, release absent, Google TV still default. No install requested. |

### Manual emulator results

The explicit Android 14 virtual target was independent of the TV. It used two virtual CPUs, software graphics and the 1920 × 1080 density-320 profile. Debug and release were both present for cross-app testing. A platform long-press initially launched a tile early. Handling the framework long-press flag fixed the issue. A subsequent panel check showed only the dialog action highlighted. The release retained a pinned app and recent entry after package update, and setting a 12-hour clock survived process termination and restart. Cancel preserved the selection and clock. Confirm restored defaults, empty Home and 24-hour time. Home and relaunch returned to BaranTV successfully on this emulator.

One final-build cold start measured 1,167 ms and 46,021 KiB PSS after initial rendering. A second cold start after the clock change took 990 ms. Returning from emulator Home took 112 ms (HOT). After the interaction sequence, PSS was 47,031 KiB and RSS 135,688 KiB. The emulator reported 74 janky frames out of 232, frame times p50 24 ms, p90 40 ms, p95 65 ms and p99 300 ms. Rendering on this software emulator is uneven. These are diagnostic samples only. They do not establish TCL performance or a sustained frame rate.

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
