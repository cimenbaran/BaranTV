# BaranTV combined acceptance plan

**2.0.1 Home (4) was tested on the TCL.** See the [combined results](QA_REPORT.md#combined-201-home) for checks completed on the emulator and TV. Recheck first-game focus, grid frame times, physical input, active HDMI, boot routing and sustained gameplay before sign-off. Both physical gates remain open. This plan authorizes no deployment, including to an emulator. Use the [project goal](../CODEX_GOAL.md) and [design checklists, sections 7 and 8](UI_DESIGN.md) for sign-off. Record actual results in [QA_REPORT.md](QA_REPORT.md) and update the [tracker](MILESTONES.md).

## Agree on the window

Offer each stage separately. Before a stage, confirm the local start and end time, target, build, operator, exact actions, any saved changes, permitted captures and return state. The owner can skip or split stages. No approval carries over to another action or device. One operator controls the TV at a time. Pause for the owner to use the remote, enter credentials or review changes.

| Stage | Estimated time | Proposed actions requiring approval |
|---|---|---|
| A · Optional isolated device run | 10–20 min | Deploy debug and test APKs to a named disposable emulator only. Run the complete instrumented suite. Exercise migration, large font, missing-client and offline cases there. |
| B · Launcher on TCL | 35–50 min | Verify stock and independent exit first. Install the reviewed standard Launcher release if needed, open from Google TV, run L01–L06, take agreed individual frames, time launch and return. |
| C · TV extensions | 15–30 min | Check each agreed HDMI source and return. Request separate consent for cable or standby changes, test-app install/removal, process restart, reboot, preference reset or an optional HOME trial. |
| D · Integrated release | 30–45 min | After Launcher review, update to the signed combined APK, verify preservation, repeat the full Launcher matrix, exercise Gaming locally and capture approved screens. |
| E · Client and host | 20–35 min | Confirm matching trusted devices and current software. Agree separately on any installations or persistent host changes. Owner pairs in Moonlight. Exercise a selected PC check, client handoff, catalog actions and return. |
| F · Streaming | 15–20 min per step | Agree on the PC workload, TV, controller, audio, network, exact preset, permitted diagnostics and session end. Start at 1080p60. Confirm availability and the previous result before each higher load. |
| G · Closeout | 10–15 min | Finish the session, restore agreed settings and source, repeat stock and independent recovery checks and review any remaining changes with the owner. |

Reserve closeout time in every window. Stop immediately if either device is needed, the approved time expires, the target changes, a credential prompt appears, a recovery route fails, an unexpected default or installation is proposed, or audio, video, thermal or resource problems occur. End only the approved test activity by normal controls. Do not send further input when the owner takes over. Report the last known state, pending restoration and any blocker.

## Before touching a device

1. Identify the candidate by source commit, variant, package, version code, APK bytes, SHA-256 and known local signing identity. Record wrapper, JDK, SDK, build/test/lint tasks and results. Run the package audit against that APK. Confirm permissions and package visibility, the expected HOME alias and service state for the chosen variant, manifest icon/banner, scaled logo and wallpaper, and absence of full mockups, preview data and private configuration. Check all six Launcher PNGs, five Gaming PNGs and four branding originals against the repository paths.
2. Preserve the standalone Launcher baseline separately from the integrated release. Use the recorded 1.2.0 Home identity in [QA_REPORT.md](QA_REPORT.md) for comparison. Verify the actual file before use. Test upgrade with retained preferences and clean install on separate disposable state. Never overwrite existing owner data for a clean-start check or downgrade an installed release. A missing standalone run remains an explicit gap until reviewed.
3. Follow [DEVICE_TESTS.md](DEVICE_TESTS.md) and [RECOVERY.md](RECOVERY.md). Match the exact trusted transport, model, firmware, API, active user, screen density, logical size, output mode, free storage, RAM and supported recovery activities. Stop on mismatches. Keep device identifiers local. Record current input, sound, controller, connectivity, Google TV HOME and installed version. Preserve previous debloat results and backups.
4. Verify the physical Home key reaches functional Google TV and the remote opens Settings independently. Check access to app details and stock return. Review install dry run, package and signature continuity before the approved install. Use the signed `dev.barantv` variant approved for that window. The combined Home package needs explicit Home approval. Neither deployment nor opening the app authorizes changing defaults or enabling the accessibility service. Verify the actual installed version, unchanged stock default and Leanback tile afterwards. Keep debugging confined to the trusted LAN.
5. Run the combined app's JVM tests, lint and package checks again after integration changes. When deployment is approved, run Launcher, HDMI and Gaming instrumentation on the named isolated target. Report actual methods executed, failures, skips and reruns separately. A test APK build, simulated client state or prior Launcher-only result cannot establish combined behavior on the TV.

## Physical Launcher matrix · B, C and D

Run each applicable row on the standalone candidate and repeat on the integrated release, including independent recovery. Preserve an example favorite order, hidden item, search, app history and nondefault appearance across the upgrade. Check the new header order **Home → Apps → Gaming → Search → Settings → Inputs** in D. The standalone header omits Gaming. Moving focus leaves the selected page unchanged until OK.

| Case | Exercise and pass condition |
|---|---|
| L01 · Home | Confirm logo, ambient wallpaper, actual date, clock format and network status. Test zero, one, six and overflow favorites in exactly one horizontal lane. Traverse both ends. Launch a real app and return to the same tile. Recently opened contains only successful local app requests, deduplicated, bounded and reconciled after hiding or removal. |
| L02 · Apps | Compare actual Leanback activities, counts, labels and icons. Check A–Z, favorite order, recently installed, long names, missing icon, scrolling and short final row. Refresh after approved changes to a disposable app. Check disappearance, unavailable launch and empty filters with a safe nearest focus. |
| L03 · Search | Test on-screen and available physical keyboard, case, spaces, Shift, symbols, cursor, backspace, clear, no match and result navigation. Launch and return. Verify hidden items stay absent. Only committed queries enter bounded, deduplicated history. Test recall, disabled history and cancel/confirm clear. |
| L04 · Management | Short OK launches once. Hold OK opens the panel without a trailing launch. Check alternate entry through Settings, all actions, app info identity, favorite toggle, reorder cancel/save, hide, unhide, missing target, Back and focus restoration. Hiding changes local visibility only. |
| L05 · Settings | Exercise every row and both panes. Test theme, wallpaper, six accents, 12/24-hour clock, focus animation, reduced motion override, static high visibility, date, recent visibility, favorites, application management/refresh, history toggles and clear confirmations, About and recovery entry. Recheck after return and restart. |
| L06 · Recovery | Settings remains selected. Confirm standalone four-card layout, working Stock Launcher, Android Settings and BaranTV App Info, plus cancel and separately approved confirm on disposable Launcher preferences. Verify documented defaults, usable Home and intact Gaming data, Android settings, accounts, packages and HOME role. |
| HDMI | Check physical socket numbering, labels, reported states, refresh and missing-input guidance. Test app/HDMI pins together, reorder, restart, unavailable pin removal and exclusion from app info, hiding and app history. No switch on focus or status change. With explicit consent per source, select, verify the actual picture and sound, then restore the starting source. Check standby, disconnected, reconnected and denied paths safely. |
| Navigation | Traverse every route with remote arrows, OK, repeat, long press and Back. Check keyboard and available DualSense/controller. Each dialog contains focus, safe cancel works and Back restores the caller. Test boundaries, rapid presses, lazy scrolling, large text, contrast, accessibility labels and motion off. Every visible control must work or provide accurate supported guidance. |
| Lifecycle and health | Check resume, process restart and separately approved reboot, stale app and input loss, offline operation and reconnection. Use an isolated target for induced failures. Keep the live recovery link intact. Confirm Google Play, existing DRM playback, HDMI, audio, display, Wi-Fi, Bluetooth, remote, Settings and update access with the owner. Do not apply updates. |

Trial HOME only after the standard build and independent exit paths work. Follow [the rollback procedure](RECOVERY.md) for separate approval of candidate installation and any owner-selected default. Verify actual remote Home destination and resolver, then restore Google TV and recheck the standard build. If firmware blocks selection, document the observed limitation, demonstrate the Leanback tile route and obtain owner acceptance. Never disable or clear stock HOME.

## Gaming integration · D and E

Use the [capability matrix and setup guide](GAMING.md). Recheck actual versions, official source and license, client availability, host capture, NVENC and decoder compatibility. The reviewed candidates are Sunshine v2026.914.233613 and Moonlight Android v12.2. Verify any version differences before use. Preserve display modes, monitor layout, drivers, power settings, firewall and existing services. No internet exposure, UPnP, forwarding, wake packets, broad discovery or automatic shutdown. Stop for new approval before any additional change.

| Case | Exercise and pass condition |
|---|---|
| G01 · Hub | Verify empty, populated and long owner-managed libraries, one games row, neutral artwork, actual selected PC and separate game favorites. Desktop, Steam Big Picture and game actions open the verified Moonlight TV entry only. Select the matching PC and existing item manually in Moonlight. No shortcut extras or automatic wake. Verify request history reflects only successful client dispatch for games, deduplicates, persists, caps at ten and clears only after confirmation. |
| G02 · Details | Open from both rows. Verify actual title, ambient fallback, assigned host, requested profile, favorite add/remove and persistence. Test rename, reassign, cancel/confirm removal, missing host, changed selection, missing client and unpaired guidance. Unassigned or mismatched games cannot silently target another PC. Back restores the exact origin or nearest surviving tile. |
| G03 · PC connection | Check both panes, editor validation, duplicates, multiple saved PCs, explicit selection versus focus, persistence, edit/remove and surviving unassigned titles. Test only the agreed private IPv4 endpoint with an explicit bounded TCP check on 47989. A listener proves reachability alone. Check unknown, failure, stale result and resume. Pairing and session remain unknown in BaranTV. Owner verifies the machine and enters any PIN privately in Moonlight/Sunshine. Check missing client guidance, manual discovery and unavailable WOL. |
| G04 · Settings | Preview all four cards. OK commits an eligible local request. Verify persistence and details, manual gear navigation, HDR off, stereo and supported codec guidance. Keep requested, owner-confirmed application and measured results distinct. Verify Maximum remains gated, failure blocks progression and changed host, client, network or codec context requires fresh evidence. Never mark a stage stable to unlock a test. |
| G05 · Launch | Check bounded preflight, repeated OK, cancellation before dispatch, missing client, timeout, offline host, late completion, retry after failure, PC connection and Back. Use fakes for unsafe failure injection. One dispatch per request, no stale completion or canceled history. Normal client return restores focus. External dispatch must never claim a live stream. Record an immediate handoff if no meaningful wait exists. Verify the failure route separately. |

## Visual and resource evidence

For each route compare reviewed physical captures side by side with its exact [Launcher](ui-design/launcher/) or [Gaming](ui-design/gaming/) reference at equal aspect ratio. Use the approved capture workflow only for supported screens. Obtain consent for each frame, inspect the visible screen first and exclude overlays, personal titles, addresses and account data. For G05 use a genuine wait or failure, or document the bypass. Never delay a launch to capture progress. Check icon masking, banner, wallpaper sampling, wordmark proportions, typography, spacing, scrim, contrast, selected versus focused state and uncropped outlines at the observed density. Record every material difference, owner decision, fix and retest.

Use [timing and resource sampling](DEVICE_TESTS.md) before and after integration on comparable signed builds. Record actual cold, warm and hot classifications, visible readiness, idle and after repeated app and game row passes, external return and memory recovery. Compare frame deltas only within one collection interval. Investigate crashes, ANRs, lost focus, sustained growth or repeatable stalls before acceptance.

| Build / run / route | Start type / count | Total / wait / ready ms | CPU % / PSS / RSS / heap KiB | Janky / total frames | p50 / p90 / p95 / p99 ms | Observed issues |
|---|---|---|---|---|---|---|
| | | | | | | |

## Streaming trials · F

Use the same owner-approved scene, camera movement and controller sequence. Suggested trial length is two minutes of warm-up, ten minutes of sampling and a reconnect check. Agree on duration and acceptable drop and latency limits before each series. Log actual duration and any changes. Keep HDR off, audio stereo, use automatic baseline codec and HEVC for 4K where supported. Inspect actual codec, hardware encode and decode, host rendering, delivered video and TV output independently. Do not change monitor configuration to meet a target.

| Step | Requested stream | Requested Mbps | Advance condition |
|---|---|---|---|
| 1 · Performance | 1920 × 1080, 60 FPS | 20 within 15–20 | Trusted pairing and approved baseline window |
| 2 · Balanced | 2560 × 1440, 60 FPS | 30 within 25–35 | Stable step 1 |
| 3 · Quality | 3840 × 2160, 60 FPS | 40 | Stable step 2 |
| 4 · Intermediate trial | 3840 × 2160, 60 FPS | 60 | Stable step 3 |
| 5 · Maximum | 3840 × 2160, 60 FPS | 80 | Stable steps 1–4 in this context |

For each step the owner checks the applied settings in Moonlight before recording confirmation. Verify video at the target stream resolution and frame rate across the agreed interval, sustained audio sync, usable controller input, pause, normal disconnect, reconnect and return. Use only approved client statistics and host observations. Log exact sources and units. Verify safe session termination through Moonlight with the owner. Do not force-stop processes or quit unrelated work.

Advance only if observed performance meets the agreed limits, with no unexpected disconnect, recurring stutter, audio breakup or input loss. Mark inconclusive evidence pending. Stop on a failure or unsupported profile, record why and offer the last proven lower setting. Compare wired with Wi-Fi if needed and approved, starting a fresh series when conditions change. Report the highest repeatably stable **stream** in its tested context, including any lower render resolution. Unobserved 4K60 remains unverified.

### Blank evidence sheet

Copy per environment. Include date and duration, candidate, firmware, host GPU/driver, client and host versions, link type, output mode, workload alias, agreed limits, metric sources and measurement interval. Match rows by run ID. Use “unavailable” with a reason for missing counters. Leave unrun trials blank.

| Run / step | Applied resolution / FPS / Mbps and confirmation | Render resolution / FPS | Delivered stream resolution / FPS / Mbps | Codec / encoder / decoder | HDR / audio |
|---|---|---|---|---|---|
| | | | | | |

| Run | Encode / decode ms | Network delay / jitter ms | Lost / dropped / total frames | Host CPU / GPU % and RAM MiB | TV CPU % and RAM MiB | Audio / controller / reconnect | Outcome and limit |
|---|---|---|---|---|---|---|---|
| | | | | | | | |

## Closeout and gate decision

Restore the agreed PC session, Moonlight settings, TV input, audio, network and Google TV default. Confirm the remote, stock launcher, independent Settings path and previous viewing source work. Record retained installations, pairings and any pending restoration. Obtain separate consent before any removal or loss of data. Follow [RECOVERY.md](RECOVERY.md) on failure.

| Date / window / case | Candidate / target class | Expected and observed | Evidence / limitation | Outcome | Owner decision / retest |
|---|---|---|---|---|---|
| | | | | | |

For every checklist item record **pass**, **fail**, **pending** or **unsupported**, with observed evidence and owner acceptance of material limitations. Keep raw files private. Publish only sanitized summaries without identifiers, private addresses, credentials, PINs, keys, dumps or captures. Link results, known limitations, signed artifact location, hashes, commits and verified push status or blocker in the tracker. Evaluate each gate separately. Record the sequencing exception explicitly. Any missing mandatory evidence keeps that gate **NOT PASSED**.
