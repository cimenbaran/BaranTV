# BaranTV

**2.0.1 Home (4) · untested candidate.** The combined release includes the 1.2.0 wallpaper, focus and optional Home routing changes alongside Gaming. Both earlier branches used version code 3. The signed Home package keeps `dev.barantv` and its existing data locations. The [packaging record](docs/QA_REPORT.md#combined-201-home) describes what is still pending. No 2.0.1 deployment has been performed.

An offline-first Android TV launcher designed for a remote. The first run opens an empty Favorites lane. Choose **Open Apps**, highlight a TV app and hold OK to pin it. Select an app with OK to open it. Use **Settings → Applications** for the same management actions without a long press. Hiding is local to BaranTV. The Android package remains available through **Hidden apps**.

The [milestone tracker](docs/MILESTONES.md) records verified progress and the release gate. The [design contract](docs/UI_DESIGN.md) and [architecture](docs/ARCHITECTURE.md) describe the six Launcher screens, HDMI extension and five Gaming screens. Physical acceptance is pending. There is no cloud service, universal content search, voice recording or uninstall control.

## Gaming

The [approved exception](docs/MILESTONES.md) permits development while both device acceptance gates remain open. Use **Apps → Gaming** in the header. Under **PC connection** add a trusted PC on the same local network. An explicit check can test its default Sunshine TCP endpoint. The normal Launcher works without a network. Pairing, discovery and streaming belong to the official external Moonlight client.

Use **Add game** for a local title. Select a game to assign or edit its PC, mark it as a favorite, remove it or open Moonlight. Choose the correct computer and item in Moonlight, including Desktop and Steam Big Picture. **Moonlight requests** records up to ten local game handoffs. A handoff gives no play-time or streaming data.

**Streaming settings** previews four presets. OK saves a request only. Start at Performance and apply settings manually in Moonlight. **Validation** records owner observations during a supervised test. Read the [capability matrix and setup](docs/GAMING.md) and [combined acceptance plan](docs/ACCEPTANCE_PLAN.md) before testing. No stream quality or direct game launch is certified.

## Optional Home routing

**TCL G10 AU02 on 1.2.0** — The service worked during the active session. The firmware blocked binding after reboot even though the permission remained listed. The trial ended with the service disabled. Use the BaranTV tile to launch it. See [device results](docs/QA_REPORT.md).

On the tested TCL, Android can record BaranTV as Home while the firmware still opens Google TV. The signed Home variant adds **Settings → System & recovery → Home routing**. Select BaranTV in Android's Home chooser and enable **BaranTV Home** in Android Accessibility only if you want this behavior. The service checks for the Google TV Home window. It has no window-content or key-filtering capability. A brief Google TV transition may be visible.

**Recovery & System → Open Stock Launcher** pauses routing and opens Google TV. Reopen the BaranTV app and choose **Home routing → Resume** to restore routing. See [recovery](docs/RECOVERY.md) for the independent off switch. The normal build disables the Home alias and service.

## HDMI inputs

Open **Inputs**, highlight a physical port and hold OK. Choose **Add to favorites** and press Back. Use the same menu on Home to remove it or move it among your apps. For a short-press alternative choose **Settings → Home screen → Manage favorites**. Pins stay in order when the cable is unplugged. A missing port can still be removed.

Press OK on a port to request a switch. BaranTV checks for an accessible TCL TV player and the same port again before dispatch. Use the remote’s INPUT button if the TV cannot switch directly. Hardware switching still needs a trial on the target firmware. The standard build lists only ports Android reports and saved entries. An emulator without HDMI hardware can show an empty list.

## Build on Windows

Use JDK 17 with JAVA_HOME set, Android SDK Platform 35, Build Tools 35.0.0, current platform-tools and PowerShell 7.2+. Set ANDROID_HOME to the SDK or use an ignored local.properties with escaped Windows separators. Run from the repository root.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

For an additional headless API 34 run of the navigation scenarios and local Gaming layout samples, use `.\gradlew.bat -PjvmNavigation=true :app:testDebugUnitTest`. This opt-in path uses Robolectric and fixture data. It requires no Android deployment. Reports and simulated frames live under `app/build/reports`. Device execution and TV approval are separate.

Gradle generates the Android resources from assets/branding automatically. The debug artifact is `app/build/outputs/apk/debug/app-debug.apk`. The package is `dev.barantv.debug`. For a distribution build use the local signing helper. Use the initialization command **only once**, when there is no existing signing identity.

```powershell
.\scripts\Build-Release.ps1 -InitializeKey
```

Subsequent release builds and offline inspection use these commands.

```powershell
.\scripts\Build-Release.ps1
.\scripts\Test-LauncherPackage.ps1 -Apk .\app\build\outputs\apk\release\app-release.apk -Package dev.barantv
```

Keep the ignored private directory secure. The PKCS12 signing file and Windows user-bound DPAPI secret must remain accessible to sign updates. Back up the signing identity securely before changing machines. A plain Gradle release build without a signing environment produces an unsigned artifact. Never publish private files.

An existing signing directory can be reused across local worktrees with `-SigningDirectory` and an absolute path. The optional Home build uses `Build-Release.ps1 -EnableHome` and requires `-ExpectHome` in package verification.

## Installation and use

Follow [the explicit-target checks](docs/DEVICE_TESTS.md) and [rollback guide](docs/RECOVERY.md). Run the dry run first. Substitute `dev.barantv` and the release path for a signed release. The standard build adds a TV app tile and leaves Google TV as Home. Trialing a HOME candidate requires a separate build, approval and verified fallback. Keep only the intended variant on the physical TV. Debug and release have separate data.

Move with the arrows. OK activates a control. Back closes the current editor or panel before returning to the previous section. Reorder a pinned app with Left/Right, save with OK or cancel with Back. Search works locally over visible app names. Use **Settings → System & recovery → Recovery & System** for Android Settings, BaranTV details, stock Home and confirmed local preference reset.

Read [QA evidence](docs/QA_REPORT.md) for verified builds, device limits and outstanding manual tests. Generated APKs, configuration, captures and private evidence stay out of Git.
