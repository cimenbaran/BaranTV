# BaranTV progress

2026-12-30 · Phase 1 Launcher 1.2.0 · **NOT PASSED**. Release 6bb4427 installed on the TCL. The new signed build passed 40 JVM and 24 emulator tests. All three measured navigation runs were below 2% late frames. Automatic Home routing after reboot is blocked. See [QA results](QA_REPORT.md) for the exact test scope. No Phase 2 work.

| Task | Scope | Owner | Depends on | Status | Required evidence |
|---|---|---|---|---|---|
| L2-04 | Single-pass wallpaper and focus | UI | L2-02 | DONE | Three TV runs, 10/892 late frames with the wallpaper on. Previously 100/298 |
| L3-02 | Optional Google TV home routing | Lead / Core | L3-01 | BLOCKED | Standard permission UI, single and double Home, pause, stock escape and resume passed. TCL blocked service binding after reboot. Service turned off |
| L4-04 | Release audit and validation | Lead / QA | L2-04, L3-02 | BLOCKED | Signed APK audit, physical update, sleep and local report done. Automatic restart, owner remote and visual verification remain open |

The Android Home role remains assigned to BaranTV. On this firmware the Home key ends at Google TV while the optional service is off. The next investigation is a supported, user-visible startup setting for the specific app. No forced default or background grants. Prior UI, HDMI and approval requirements still apply.

## Previous 1.1.0 session baseline

2026-12-29 · Phase 1 Launcher · **NOT PASSED** · Current work is L3–L4 physical verification. Six tasks done, five pending verification. Phase 2 G0–G4 remain LOCKED. No TV installation, interactive test, screenshot or HOME change has occurred.

| Task | Scope and exit evidence | Owner | Depends on | Status | Evidence / commit | Next step |
|---|---|---|---|---|---|---|
| L0-01 | Repository, handoff and device audit | Lead | — | DONE | eacb55a · [baseline](QA_REPORT.md) | Repeat read-only preflight before deployment |
| L1-01 | Build, contracts and lifecycle | Lead | L0 | DONE | d305a94 · clean source build at fce9235 and retest after 8db3a42 | Keep builds reproducible |
| L1-02 | Discovery, explicit actions and DataStore | Core | L1-01 contracts | DONE | d305a94 · 18 JVM tests, launch and persistence on emulator | Device acceptance in L4 |
| L1-03 | HDMI discovery, safe dispatch and persistence | Core | L1-02 | DONE | f70cddd · six additional JVM tests, three TCL routes resolved | Live dispatch pending in L4-02 |
| L2-01 | Shell, navigation, Home, Apps, Search and Management | UI | L1 | PENDING_VERIFICATION | d305a94, 8db3a42, 852a11e, 098b7d1 · 7 UI JVM tests and combined emulator suite | Verify remote, populated grid, app switching and visual fidelity on TV |
| L2-02 | Branding, settings and standalone recovery | Lead | L1 | PENDING_VERIFICATION | d305a94, 098b7d1 · 9 PNG resources, dialogs, settings, reset and large text checked locally | Stock tile, legibility, real settings and screenshot review |
| L2-03 | Inputs tab and shared HDMI/app favorites | Lead | L1-03 | PENDING_VERIFICATION | f70cddd · six HDMI navigation tests and local snapshot preview | Verify detection, cable states, switching and return on TCL with owner |
| L3-01 | HOME registration and independent recovery | Lead | L1–2 | PENDING_VERIFICATION | d305a94, fce9235 · alias disabled in signed standard variant, stock routes resolve | Demonstrate fallback in an approved window before trialing HOME |
| L4-01 | Diagnostics, packaging and automated tests | QA | L0 | DONE | fce9235, 8db3a42, 852a11e, 098b7d1 · 25 JVM and 18 emulator tests pass, lint 0 errors, signed package audit and preflight pass | Use deployment and rollback scripts during approved trials |
| L4-02 | Release and physical acceptance | Lead | L1–3 | PENDING_VERIFICATION | [QA report](QA_REPORT.md) · release 1.1.0 from f70cddd built locally | Owner test window and hardware acceptance required |
| L4-03 | HDMI regression and package verification | QA | L1-03, L2-03 implementation | DONE | f70cddd · 31 JVM and 24 emulator tests passed, signed release verified | See physical checks in L4-02 |

## Gate evidence

- Build, release, offline audit, emulator navigation, preference writes and smoke tests are documented in [QA_REPORT.md](QA_REPORT.md). All ten handoff PNGs checked against Git. The initial UI checklist item is complete. The hardware-dependent items in [UI_DESIGN.md](UI_DESIGN.md) stay open.
- First requested window is about 20 minutes. Only one operator may install the standard signed release, exercise the TV remote flow, launch and return, test fresh BaranTV preference reset, collect approved launcher-only frames and check recovery. No change to default HOME or TV reboot is included. Await explicit owner agreement before starting.
- [Device procedure](DEVICE_TESTS.md) and [rollback](RECOVERY.md) describe preflight, exit routes, measurements and the separate opt-in trial. Actual stock return, maintained TV functionality, controller and physical remote, restart, offline behavior, resource measurements, six visual comparisons and owner sign-off are outstanding. No assumption of firmware restrictions until observed.

## Changelog

- 2026-12-29 · Empty public repository, no existing rulesets, issues or linked Projects found. First push eacb55a established dev/launcher. Origin HEAD points there. No merge or settings changes. Owner's full name was omitted from the public AGENTS header, with a local copy retained outside Git. The original extensionless gitignore remains as supplied, with active rules in .gitignore.
- 2026-12-29 · Implemented L1–L2. Added signed artifact checks, recovery workflow and explicit device targeting. Resolved Windows DataStore test storage incompatibility, dialog focus bleed, remote long press and scrolling along partially visible cells. First ten, then thirteen emulator scenarios passed.
- 2026-12-29 · Cold startup could leave focus on the header after asynchronous catalog arrival. Fixed in 8db3a42, verified by the fourteenth test and signed emulator cold start. No change to the phase boundary.
- 2026-12-29 · Two failing emulator cases exposed stale holds and missing controller Back. Fixed both in 852a11e, added a dialog check and reused normalized search labels. Verified the signed update on the emulator and repeated read-only TCL preflight. Still awaiting the first owner-approved test window.
- 2026-12-29 · 098b7d1 fixed short label truncation and focus clipping with large text. The signed emulator update passed the disconnected launch, return and reconnection checks. No physical acceptance claimed. Remaining tasks require an approved window with the owner.
- 2026-12-29 · The owner requested HDMI sources in the single Favorites lane. Implemented in f70cddd. Added the Inputs tab after Settings and a short-press management route. The local emulator preview is separate from the signed release. Actual source switching requires an agreed window.
