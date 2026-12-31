# Launcher device checks

These are procedures, not test results. Keep actual outcomes and limitations in [QA_REPORT.md](QA_REPORT.md). Review [RECOVERY.md](RECOVERY.md) first. Use one designated operator. Obtain a specific window for any install, update, launch, screenshot, input, reboot or configuration change. Stop when the owner resumes viewing or the window expires.

## Preflight and local checks

Use PowerShell 7.2+, JDK 17 and Android SDK platform-tools with Build Tools 35.0.0. Work from the repository root. Use the running ADB installation to avoid mismatched clients. Select the exact paired local device from `devices -l` after checking its identity with the owner. The scripts require an explicit serial and verify TCL G10, API 34 and user 0. They never select the first available transport. Do not put identifiers in Git.

```powershell
. .\scripts\Tv.Common.ps1
$adb = Get-TvAdb
& $adb devices -l
$serial = Read-Host 'Exact paired TV serial'
$target = @{ Serial = $serial; AdbPath = $adb; Package = 'dev.barantv.debug' }
$baseline = .\scripts\Test-Tv.ps1 @target -Metrics
$baseline | Format-List
```

Review firmware, enabled stock HOME, default, independent settings routes, installed version, display, RAM, free space and app counts. A missing component or metric appears blank. Resolve unexpected differences before proceeding. Preserve previous debloat work and local backups. Do not log raw device dumps. The probe can run without BaranTV installed.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

The instrumentation suite uses a fake launcher. It checks activity-local key handling, focus restoration, filtering, missing icons, offline/empty states, search, management and Recovery. Its actions cannot validate a real Android launch or persistence. Run only on an isolated approved test target. Avoid a connected test task that could affect every attached device. If using a dedicated emulator, select its exact serial separately and use the same approved debug build with the standard alias disabled. Never send these commands to the production television during viewing.

```powershell
# Run only after confirming this is an isolated test emulator.
$emulator = Read-Host 'Isolated emulator serial'
if ($emulator -notmatch '^emulator-\d+$' -or (& $adb -s $emulator shell getprop ro.kernel.qemu) -ne '1') { throw 'Expected emulator' }
& $adb -s $emulator install -r -t .\app\build\outputs\apk\debug\app-debug.apk
if ($LASTEXITCODE) { throw 'Debug install failed' }
& $adb -s $emulator install -r -t .\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
if ($LASTEXITCODE) { throw 'Test install failed' }
& $adb -s $emulator shell am instrument -w -r dev.barantv.debug.test/androidx.test.runner.AndroidJUnitRunner
```

Confirm every test finished and inspect individual failures. An instrumentation command can return success even if an assertion failed. Record the image, API, resolution and font scale. Repeat on a TV emulator at larger text scale when available.

## Offline APK check

Run this against the final signed build, even without a connected TV. Use the debug package name and APK for a debug inspection. Add the explicit `-ExpectHome` flag only for a separately approved candidate.

```powershell
.\scripts\Test-LauncherPackage.ps1 -Apk .\app\build\outputs\apk\release\app-release.apk -Package dev.barantv
```

The check verifies the APK signature, package and entry point, Leanback and touchscreen declarations, visibility list, permissions and HOME alias. It follows compiled resource IDs to the icon and banner and checks the packaged PNG dimensions for five icon sizes, wordmark, banner, wallpaper and thumbnail. It rejects known reference paths and mockup-sized PNGs. Visual fidelity, real launcher behavior, icon masking and actual memory use need independent checks.

## Physical installation

Use the normal debug build for development. Set `$target.Package = 'dev.barantv'` and point to a separately signed release APK for release validation. Recheck preflight after changing variants. No automatic signing, input or HOME-role changes occur in this script.

```powershell
$apk = '.\app\build\outputs\apk\debug\app-debug.apk'
$review = .\scripts\Install-BaranTV.ps1 @target -Apk $apk
$review | Format-List
```

The default run performs verification only. Review the expected package, file hash, signature validity, version and alias status. Signature verification proves integrity, not publisher identity. Confirm this file came from the reviewed local build. The standard APK must show `HomeCandidate = False`. Once the exact install or update is approved and the recovery preconditions are satisfied, run the following command during that window.

```powershell
.\scripts\Install-BaranTV.ps1 @target -Apk $apk -Apply -WindowApproved -ExpectedSha256 $review.Sha256
```

The script saves before/after observations under ignored `diagnostics/` and verifies launchable activity, version, alias and unchanged stock default. Installation does not launch the app. On failure, check current state before retrying. A completed install can still fail post-install verification. For a later explicitly approved HOME candidate trial, rebuild with the alias enabled, repeat the dry run and include `-HomeTrialApproved` on both the review and apply commands after the separate safety checks in [RECOVERY.md](RECOVERY.md).

## Timing and resource samples

During an approved launch window use the exact variant under test. Start with Google TV visible and no BaranTV process for the cold sample. For the second command, first return to Google TV with the physical Home button while the BaranTV process remains alive. Run separately.

```powershell
.\scripts\Measure-BaranTV.ps1 @target -Mode Cold -LaunchApproved | ConvertTo-Json -Depth 4
.\scripts\Measure-BaranTV.ps1 @target -Mode Resume -LaunchApproved | ConvertTo-Json -Depth 4
```

Only the explicit launch flag permits a foreground start. The script never kills a process. Use Android’s reported launch state rather than the requested label. Record TotalTime, WaitTime, visible readiness and any failed starts separately. A warm launch is different from resume. Do not infer perceived latency solely from ADB timing.

Sample `.\scripts\Test-Tv.ps1 @target -Metrics` at idle, after a repeatable pass through the app list and after returning from an app. Record signed APK bytes, PSS/RSS, Java/native heap PSS, CPU sample, cumulative rendered and janky frames, frame percentiles and observed delays. Use frame counter differences only within the same `GfxSinceNs` interval. If counters reset or no frames advanced, report the sample as unavailable. Compare memory after several similar passes for cache growth. Note cold vs warm, device state, number of launches, thermal symptoms, failures and any different conditions. Do not compare debug timings to release as if identical.

## Visual comparisons

After approval, use the remote to reach each screen with real data. Keep unrelated overlays, accounts, notifications and sensitive search terms out of captures. Check the screen directly before each capture. The script checks for a resumed and focused BaranTV window immediately before and after reading a single PNG. It cannot identify a specific route or guarantee the absence of overlays. Stop if uncertain. The default command without the approval flag only checks preconditions.

```powershell
$run = Get-Date -Format 'yyyyMMdd-HHmmss'
.\scripts\Save-LauncherFrame.ps1 @target -RunId $run -Screen 01_home -CaptureApproved
```

Repeat one screen at a time with the **same** run ID, replacing the screen name with `02_all_apps`, `03_search`, `04_app_management`, `05_settings` and `06_recovery`. No prior frame is overwritten. Keep PNGs private. Generate an offline paired view after reviewing all six files.

```powershell
.\scripts\Compare-Launcher.ps1 -RunId $run
```

Open the resulting local HTML in the ignored captures directory when convenient. The viewer checks PNG headers and aspect ratios, then presents each pair on equal 16:9 canvases. A human must check actual fidelity. Record differences by screen, device density, font scale, focus state, fixes and retest. Compare the supplied wallpaper, wordmark proportions, outline thickness, glow, edge spacing, text contrast and clipping. Verify stock app tile/banner and icon separately. Never commit private captures.

## HDMI acceptance

Check the Inputs catalog and the Favorites editor before any physical switching. Confirm the three reported socket numbers against hardware, custom labels, displayed states, mixed ordering with apps, persistence, and unpin after a port is no longer available. The test APK must be the signed standard release. An emulator preview or a successful intent resolution cannot demonstrate a cable signal.

Get an explicit window for switching the source. Record the current source and verify the remote can return to it. Select one agreed input, confirm the actual image, then restore the starting source. Test standby, disconnection and reconnection only with the owner. No source should switch automatically. Check denied or unsupported paths for useful INPUT guidance. Record the result separately for each port and confirm Google TV remains functional.

## Acceptance matrix

For each row record build/variant, test input, expected vs observed outcome, deviations, owner acceptance where needed and date in the QA report. Use the [complete UI checklist](UI_DESIGN.md) for final sign-off.

| Scope | Required checks |
|---|---|
| Home | Zero, one, six and more than six favorites in one lane. Header focus vs selection. Reach the last item and return. Local clock, date switch, network state, recently opened through BaranTV only and persistence. |
| Apps | Compare with actual Leanback activities. Verify active counts, A–Z, favorites in order, recent installs, scrolling, hidden entries, changed/failed launch and missing icon fallback. Use a designated disposable app for owner-approved install/remove refresh. |
| Search | Empty, no-match, case, spaces, symbols, Shift, deletion, cursor, typing, clear, submit and launch. Check pane boundaries, history limit and disabled history. Hidden items never appear. |
| Management | Hold OK for about half a second and release. Verify no accidental launch. Pin, unpin, move and cancel, move and confirm, hide, unhide through Settings, verify details, dismiss on app loss, restore nearest focus. |
| Settings | All categories and each appearance row, accent in every route, 12/24-hour time, motion override and static focus. Verify Home toggles, clear/cancel both histories, hidden list, refresh, app settings, About and persistence on return and restart. |
| Recovery | Standalone four cards. Check stock launch and independent exit, Settings, BaranTV details, cancel and confirm on disposable preferences only. Verify no system state changes. Follow the rollback guide before any optional HOME trial. |
| Input and lifecycle | Physical remote, Back stack, one focus owner, modal containment, keyboard and available paired controller. Check key repeat, long labels, activity return, process restart and resumed package changes. Reboot or configuration changes require separate approval. |
| Health | Verify offline use without disrupting active networking or the recovery connection. Use an isolated device for forced offline checks. Verify TV remote, Google Play, streaming/DRM playback, HDMI, audio, Bluetooth, networking, display modes, Settings and access to updates with the owner. Do not apply an update as a test. |

Finish with a usable stock Home and verified Settings unless the owner expressly requested a different tested default. Evidence from an emulator cannot substitute for physical acceptance.

## Combined release

Follow [the combined plan](ACCEPTANCE_PLAN.md) for scheduling and proposed tests. Existing Launcher commands remain valid. For consented Gaming visual checks, Save-LauncherFrame.ps1 also accepts 01_gaming_hub, 02_game_details, 03_pc_connection, 04_streaming_settings and 05_launch_status. Use only sanitized BaranTV views and the standard foreground checks. Never capture an address editor, PIN, client screen or private title. Use the offline comparison command after the approved individual captures.

```powershell
.\scripts\Compare-Launcher.ps1 -RunId $run -Section gaming
```

The viewer requires five frames. Only when the client handoff was immediate, add `-ImmediateHandoff` to compare four and record the bypass. Exercise real failure/return separately within the agreed scope.
