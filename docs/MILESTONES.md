# BaranTV progress

2026-12-30 · **2.0.1 Home (4) installed · both acceptance gates NOT PASSED**

The [combined trial](QA_REPORT.md#combined-201-home) covered release 37a8d1a on `dev/release-2.0.1`. The retained `work/BaranTV-2.0.1-Home.apk` passed the signed update check. The standard recovery build was exercised on the emulator. 104 JVM and 34 emulator cases passed. TCL blocked Home routing on reboot, so the permission was turned off. The TV is asleep. No sustained 60 FPS profile is verified.

| Task | Status | Scope | Next step |
|---|---|---|---|
| G4-03 | PENDING_VERIFICATION | 37a8d1a · Combined physical Home update, G01–G04, recovery, boot, performance and Moonlight menu trials | Recheck first-save focus and grid timing. Boot routing, physical input, live HDMI and gameplay remain open |

## Earlier portable Gaming menu trial · 2026-12-30

The owner authorized physical Moonlight trials with portable Sunshine, local pairing, the Steam Big Picture and Mini Metro menus and a direct 4K60 50 Mbps comparison. This superseded the earlier deferral for these tests only. See [measurements and cleanup](QA_REPORT.md#gaming--wi-fi-menu-trial--2026-12-30). The best provisional menu profile was 1080p60 20 Mbps AVC with low latency. No profile has demonstrated sustained gameplay at 60 FPS. In that window, the integrated APK was exercised on an emulator only. Both gates remain **NOT PASSED**.

## Physical Launcher window · 2026-12-30

The owner approved standalone Launcher tests after a verified backup and then requested a retained HOME selection via the system picker. See [physical results](QA_REPORT.md#standalone-launcher--physical-tv--2026-12-30). BaranTV is selected but Home still opens Google TV. No integrated deployment, games or streaming. The earlier deferral below remains historical.

## Owner decision · 2026-12-29 (historical)

The owner explicitly authorized Phase 2 implementation before Phase 1 physical acceptance. This exception overrides the sequencing clauses in AGENTS, CODEX_GOAL and UI_DESIGN for development, local checks, documentation and Git only. Defer L3–L4 hardware acceptance, installation, G1 and G3. No APK deployment to any target, TV interaction, pairing, streaming or desktop interruption. Ask for availability with a combined acceptance plan before testing. This does not authorize HOME or other system changes.

## Gaming work

Five tasks done and six pending verification including G4-03. The [combined plan](ACCEPTANCE_PLAN.md) still needs real controller input, sustained gameplay and integrated TV acceptance. The [earlier 2.0.0 record](QA_REPORT.md#release-audit) covers `app/build/outputs/apk/release/app-release.apk` from d61016f. The one-row Home, mixed HDMI pins, standalone Recovery, device safety policy and earlier evidence remain in place.

| Task | Scope and exit evidence | Owner | Depends on | Status | Evidence / commit | Next step |
|---|---|---|---|---|---|---|
| G0-01 | References, current releases, capability matrix and contracts | Lead | Owner exception | DONE | All five 1672 × 941 PNGs and notes inspected, [official releases and boundaries](GAMING.md) · aa3b065 | Recheck if upgrading |
| G0-02 | Installed components, compatibility and authorized setup | Lead | G0-01 | DONE | Existing Moonlight 12.2 pairing also worked with the installed Sunshine service | Retain the service and avoid running a second host |
| G1-01 | Pairing, baseline video, audio and input | Lead | G0-02 | PENDING_VERIFICATION | 1080p60 menu, sound and resume worked | Sustained gameplay and TV controller input |
| G2-01 | Host, catalog, preferences and provenance rules with JVM tests | Core | G0-01 | DONE | c7c12fb · 14 additional JVM tests including DataStore, bounded history, host identity and profile policy | Integrate with G2-02 and G2-03 |
| G2-02 | G01–G05, focus, editors and visual states | UI | G0-01 | PENDING_VERIFICATION | 37a8d1a · G01–G04 compared on TCL. First-save focus moved to header | Recheck focus, physical remote, IME and G05 failure state |
| G2-03 | Shell, Android adapters, launch lifecycle, tests and release controls | Lead | G0-01 | PENDING_VERIFICATION | 37a8d1a · Local PC check, external client and return worked | Validate physical controls and failure paths |
| G2-04 | Navigation and Launcher regression scenarios | QA | G0-01 | DONE | d61016f · 34 shared navigation tests plus 2 JVM rendering tests passed. Instrumentation APK built | Hardware and Android execution tracked by G4-02 |
| G3-01 | Progressive tests and measured limits | Lead | G1-01 | PENDING_VERIFICATION | 37a8d1a · HEVC menu trials at 1080p, 1440p and 4K. 4K60/40 averaged 51.02 surface updates/s | Establish a sustained baseline before higher bitrates |
| G4-01 | Combined acceptance plan and candidate package checks | Lead + QA | G2 | DONE | d61016f · Standard signed 2.0.0 (3) verified, combined matrix and rollback reviewed | Ask for availability, no automatic deployment |
| G4-02 | Physical visual, functional, performance and rollback acceptance | Lead | G1–G4-01 | PENDING_VERIFICATION | 37a8d1a · Emulator 34/34, physical combined update, recovery and client return checked | Resolve boot, focus and frame timing. Verify input and live HDMI |

## Launcher 1.2.0 window · 2026-12-30

Phase 1 Launcher 1.2.0 · **NOT PASSED**. Release 6bb4427 installed on the TCL. This build passed 40 JVM and 24 emulator tests. All three measured navigation runs were below 2% late frames. Automatic Home routing after reboot is blocked. See [QA results](QA_REPORT.md) for the exact test scope. No Phase 2 work in that window.

| Task | Scope | Owner | Depends on | Status | Required evidence |
|---|---|---|---|---|---|
| L2-04 | Single-pass wallpaper and focus | UI | L2-02 | DONE | Three TV runs, 10/892 late frames with the wallpaper on. Previously 100/298 |
| L3-02 | Optional Google TV home routing | Lead / Core | L3-01 | BLOCKED | Standard permission UI, single and double Home, pause, stock escape and resume passed. TCL blocked service binding after reboot. Service turned off |
| L4-04 | Release audit and validation | Lead / QA | L2-04, L3-02 | BLOCKED | Signed APK audit, physical update, sleep and local report done. Automatic restart, owner remote and visual verification remain open |

The Android Home role remains assigned to BaranTV. On this firmware the Home key ends at Google TV while the optional service is off. The next investigation is a supported, user-visible startup setting for the specific app. No forced default or background grants. Prior UI, HDMI and approval requirements still apply.

## Previous 1.1.0 session baseline

| Task | Scope and exit evidence | Owner | Depends on | Status | Evidence / commit | Next step |
|---|---|---|---|---|---|---|
| L0-01 | Repository, handoff and device audit | Lead | — | DONE | eacb55a · [baseline](QA_REPORT.md) | Repeat read-only preflight before deployment |
| L1-01 | Build, contracts and lifecycle | Lead | L0 | DONE | d305a94 · clean source build at fce9235 and retest after 8db3a42 | Keep builds reproducible |
| L1-02 | Discovery, explicit actions and DataStore | Core | L1-01 contracts | DONE | d305a94 · 18 JVM tests, launch and persistence on emulator | Device acceptance in L4 |
| L1-03 | HDMI discovery, safe dispatch and persistence | Core | L1-02 | DONE | f70cddd · six additional JVM tests, three TCL routes resolved | Live dispatch pending in L4-02 |
| L2-01 | Shell, navigation, Home, Apps, Search and Management | UI | L1 | PENDING_VERIFICATION | d305a94, 8db3a42, 852a11e, 098b7d1 · 7 UI JVM tests and combined emulator suite | Physical grid and returns verified. Investigate ambient wallpaper frame loss |
| L2-02 | Branding, settings and standalone recovery | Lead | L1 | PENDING_VERIFICATION | d305a94, 098b7d1 · 9 PNG resources, dialogs, settings, reset and large text checked locally | Six frames, settings and recovery checked. Owner review and physical large text pending |
| L2-03 | Inputs tab and shared HDMI/app favorites | Lead | L1-03 | PENDING_VERIFICATION | f70cddd · six HDMI navigation tests and local snapshot preview | Ports and mixed pins checked. Active signal and return pending |
| L3-01 | HOME registration and independent recovery | Lead | L1–2 | BLOCKED | Standard and HOME candidate tested. Role and actual Home disagree | Preserve stock and seek fallback acceptance |
| L4-01 | Diagnostics, packaging and automated tests | QA | L0 | DONE | fce9235, 8db3a42, 852a11e, 098b7d1 · 25 JVM and 18 emulator tests pass, lint 0 errors, signed package audit and preflight pass | Use deployment and rollback scripts during approved trials |
| L4-02 | Release and physical acceptance | Lead | L1–3 | PENDING_VERIFICATION | [QA report](QA_REPORT.md) · release 1.1.0 from f70cddd built locally | Live HDMI, remaining hardware checks, performance and owner acceptance pending |
| L4-03 | HDMI regression and package verification | QA | L1-03, L2-03 implementation | DONE | f70cddd · 31 JVM and 24 emulator tests passed, signed release verified | See physical checks in L4-02 |

## Phase 2 gate · NOT PASSED

| Milestone | Current state | Exit requirements and remaining evidence |
|---|---|---|
| G0 | PENDING_VERIFICATION | Official source, matrix, designs and approved host/client setup checked under the owner exception. Phase 1 remains open. |
| G1 | PENDING_VERIFICATION | Local pairing, menu video and sound confirmed. Sustained gameplay and controller evidence remain open. |
| G2 | PENDING_VERIFICATION | Client, LAN, return, ten visual comparisons and Launcher regression checked. Physical input, G05 failure, first-save focus and live HDMI remain open. |
| G3 | PENDING_VERIFICATION | Menu samples at three resolutions recorded. Stable gameplay and acceptance of limits remain open. |
| G4 | PENDING_VERIFICATION | Signed update, stock escape and performance measured. Both checklists, startup behavior and owner sign-off remain open. |

Section 8 of UI_DESIGN remains open for physical evidence. The pre-gate coding order is an owner-approved exception, never retrospective evidence of gate passage. The client handoff, optional wake limitation, manual settings and no-art fallback are documented in [Gaming](GAMING.md).

## Phase 1 gate evidence · NOT PASSED

- Build, release, offline audit, emulator navigation, preference writes and smoke tests are documented in [QA_REPORT.md](QA_REPORT.md). All ten handoff PNGs checked against Git. The initial UI checklist item is complete. The hardware-dependent items in [UI_DESIGN.md](UI_DESIGN.md) stay open.
- Physical window completed in part. Stock recovery, six screen comparisons, process restart, launcher preferences and performance were exercised. Home still targets Google TV after the supported selection.
- Use [device procedure](DEVICE_TESTS.md) and [rollback](RECOVERY.md) in later windows. Remaining blockers and untested cases are in the physical QA report.

## Changelog

- 2026-12-30 · G4-03 merged a6c2975 and 9e2a8f1 as 37a8d1a, version 2.0.1 (4). After the initial packaging-only request the owner authorized the combined trials above.

- 2026-12-30 · G0-02 verified, G1-01 and G3-01 measured in part, G4-02 emulator rerun passed. Steam session ended, temporary host and network access stopped, TV standby verified.

- 2026-12-30 · L2-01 through L4-02 received standalone physical evidence. L3-01 blocked by actual stock HOME routing. No Phase 2 trials.

- 2026-12-29 · G4-01 reviewed after d61016f. The candidate signature matches the preserved 1.1.0 baseline and the standard HOME alias is disabled. Published aa3b065, c7c12fb and d61016f to the dedicated dev/gaming branch. No device deployments, host changes or physical evidence. G4-02 awaits owner availability.

- 2026-12-29 · Integrated Gaming in version 2.0.0, code 3. After editor sizing, test window activation, detail strip and enlarged type fixes, all 95 JVM checks passed, including the full Launcher and HDMI regression. Standard debug, instrumentation assembly and 59 regular JVM tests passed. Debug lint had 0 errors and 11 version notices. Three Gaming tasks done, one in progress, four pending verification and two blocked.

- 2026-12-29 · First combined JVM pass including simulated Android navigation found 7 failures in 90 cases. Three text editor idling timeouts and four modal navigation problems require diagnosis. No devices used. Two tasks done, three in review, one in progress, two pending verification and two blocked.

- 2026-12-29 · G2-01 isolated archive of aa3b065 plus the seven Gaming model and test files passed 45/45 JVM tests, assembleDebug and lintDebug with 0 errors and 10 warnings. Two tasks done, three in progress, one in review, two pending verification and two blocked.

- 2026-12-29 · Approved sequencing exception recorded. Reviewed the updated handoff, preserved HDMI scope, checked releases and assigned G2-01 through G2-04 with immutable Library, GamingState and GamingEvent contracts. Phase 2 has one done, four in progress, two pending verification, two blocked and one not started. No new physical evidence.

- 2026-12-29 · Empty public repository, no existing rulesets, issues or linked Projects found. First push eacb55a established dev/launcher. Origin HEAD points there. No merge or settings changes. Owner's full name was omitted from the public AGENTS header, with a local copy retained outside Git. The original extensionless gitignore remains as supplied, with active rules in .gitignore.
- 2026-12-29 · Implemented L1–L2. Added signed artifact checks, recovery workflow and explicit device targeting. Resolved Windows DataStore test storage incompatibility, dialog focus bleed, remote long press and scrolling along partially visible cells. First ten, then thirteen emulator scenarios passed.
- 2026-12-29 · Cold startup could leave focus on the header after asynchronous catalog arrival. Fixed in 8db3a42, verified by the fourteenth test and signed emulator cold start. No change to the phase boundary.
- 2026-12-29 · Two failing emulator cases exposed stale holds and missing controller Back. Fixed both in 852a11e, added a dialog check and reused normalized search labels. Verified the signed update on the emulator and repeated read-only TCL preflight. Still awaiting the first owner-approved test window.
- 2026-12-29 · 098b7d1 fixed short label truncation and focus clipping with large text. The signed emulator update passed the disconnected launch, return and reconnection checks. No physical acceptance claimed. Remaining tasks require an approved window with the owner.
- 2026-12-29 · The owner requested HDMI sources in the single Favorites lane. Implemented in f70cddd. Added the Inputs tab after Settings and a short-press management route. The local emulator preview is separate from the signed release. Actual source switching requires an agreed window.
