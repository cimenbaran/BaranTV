# Returning to Google TV

## Stop optional Home routing

The stock escape and Accessibility off switch worked on the TCL with both 1.2.0 and 2.0.1 Home. A signed standard 2.0.1 build was verified as a same-code replacement on the emulator only. A local recovery copy is retained. Preserve data and avoid downgrade or uninstall. See [the 2.0.1 trial](QA_REPORT.md#combined-201-home).

**Current TCL result** — The Home service is off. The Google TV Home key and the BaranTV app tile work independently. The TCL startup policy blocked automatic service binding at reboot. If it shows enabled after a package update but Home goes to Google TV, check BaranTV's Home routing status as well. A normal off/on cycle in Accessibility restored binding after an earlier update. Automatic restart remains blocked on AU02.

* **Independent switch** — Use the remote's Android Settings button. Under Accessibility → Services → BaranTV Home, disable the service and confirm. On the tested Turkish UI this is **Erişilebilirlik → Hizmetler → BaranTV Home → Etkinleştir**. Then check Home. Where the OS honors the chosen Home app, also select Google TV in the system Home chooser.
* **Inside BaranTV** — Choose Settings → System & recovery → Recovery & System → Open Stock Launcher. This pauses routing before opening Google TV. Repeated Home presses should stay in Google TV on the tested firmware. Reopen BaranTV from Apps, then use Settings → System & recovery → Home routing → Resume. The pause survives preference resets.
* **Before replacing a build** — Confirm the stock screen and Settings still work. Turn off the service and restore the stock selection first. An older APK is useful for reference, but Android may reject a version downgrade. A signed standard build with an equal or higher version code allows an in-place update without clearing the user's personalization.

## What has been checked

The TCL G10 baseline is in [QA_REPORT.md](QA_REPORT.md). On Android 14 AU02, the enabled system package `com.google.android.apps.tv.launcherx` resolved to `.home.HomeActivity` both as default HOME and as a package-scoped HOME intent. Android Settings, app details, application management and the platform Home settings activity resolved as well. Resolution alone does not establish successful launch, the availability of a Home chooser, or a working escape route. Check the latest physical results before relying on any route.

BaranTV does not disable Google TV or assign itself the Home role. The standard build contains an inactive HOME alias. The Leanback tile and explicit activity are independent of HOME. An optional build property can expose the candidate after safety checks. Registration does not establish default status.

## Before installing or updating

1. Agree a time, permitted actions and one operator. Confirm the paired device locally against the owner’s TV. Use the [preflight](DEVICE_TESTS.md) and keep a local copy of the installed variant, version, default HOME and resolved recovery routes. Keep an existing signed APK for each installed variant when available. Do not downgrade or replace the signing key.
2. Verify that Google TV is enabled and is the actual current HOME. Check that the remote and Settings button work and that the owner can leave BaranTV independently. Stop on any mismatch. Do not disconnect the trusted local debugging route during the trial.
3. Start with the ordinary signed build. Preserve all stock packages. Never clear Google TV, force a HOME selection, uninstall by ADB, or reset the TV. If an update is rejected, investigate signature and version differences first.
4. Use one variant for the trial. Debug and release have separate storage and app tiles. A user changing variants will have separate preferences.

## Prove the exit routes

Only the lead operator acts, in the approved window. Start under the original Google TV default.

1. Open BaranTV. Press the physical Home button. Verify a usable Google TV screen and access to Settings. Return using the BaranTV tile. Check the actual Home destination again.
2. Open **Settings → System & recovery → Recovery & System → Open Stock Launcher**. Confirm Google TV appears and accepts remote input. Relaunch BaranTV. If unavailable, use the displayed guidance. Record the behavior even if manual recovery works.
3. Use **Android Settings** and verify the native settings screen. Back must return to BaranTV. Use **App Info** to verify the details page belongs to the current BaranTV variant. Leave the app installed during testing.
4. With BaranTV closed, independently enter Settings using the TV remote and verify access to the original Home screen. Verify any intended fallback in practice before a HOME trial. Record the actual menu path for the firmware. A manually launched stock activity is a temporary exit and does not alter the default.

If the UI becomes unresponsive, stop automated input. Press the physical Home or Settings button. If the remote route fails and an explicit recovery launch is authorized, use only a previously resolved target on the paired local device. The following PowerShell commands assume the validated variables from [DEVICE_TESTS.md](DEVICE_TESTS.md). Run one intervention at a time.

```powershell
$check = .\scripts\Test-Tv.ps1 @target
if (!$check.StockResolved) { throw 'Stock route changed. Stop.' }
& $adb -s $serial shell am start -W --user 0 -a android.intent.action.MAIN -c android.intent.category.HOME -n $check.GoogleTvHome
```

If needed, after confirming a settings activity still resolves, open Android Settings independently.

```powershell
$check = .\scripts\Test-Tv.ps1 @target
if (!$check.Settings) { throw 'Settings route unavailable.' }
& $adb -s $serial shell am start -W --user 0 -a android.settings.SETTINGS
```

If neither is available, stop and ask the owner before any further action. Do not attempt launcher replacement.

## Optional HOME trial and rollback

- Only after the standard variant has passed its tests, both the independent recovery path and its return have been demonstrated, and the owner has approved a HOME trial. Build with `-PenableHome=true`, repeat signed APK preflight, then follow the separate trial switch in [DEVICE_TESTS.md](DEVICE_TESTS.md). Do not retain this flag for ordinary builds.
- Check the candidate registration and the default separately. If there is an unexpected chooser, select the previously verified Google TV destination and stop the trial. A successful preflight must still show Google TV as the original default.
- Inspect Android Settings for Apps → Default apps → Home app, where available. If the menu is absent, an approved operator can inspect the previously resolved `android.settings.HOME_SETTINGS` destination. Do not assume it permits switching. If the firmware blocks the choice, retain Google TV as HOME, use the BaranTV Leanback tile, document the limitation and seek owner acceptance. No bypass.
- Switching the selected Home app needs explicit approval, separate from candidate installation. Let the owner select it through the supported system UI. Press Home, verify the actual destination and check the resolver. Confirm that Google TV is still enabled. Recheck stock dispatch and physical access to Android Settings.
- To revert a selection, return through the independently proven Settings route, choose Google TV in the supported Home selector and press Home. Verify functional Google TV **before** changing the BaranTV installation. If available, update with the standard signed build of the same variant without the HOME flag and rerun preflight. Recheck that Home works and the alias is absent from resolution. Leave a changed default in place only on explicit owner instruction.
- With Google TV restored and usable, optional removal of **BaranTV only** requires a separate owner decision. Use Android app details and the standard user-confirmed Uninstall action. This loses the removed variant’s local data. Do not rely on a pre-project backup to restore BaranTV.

## Reset local preferences

**Restore Preferences** is for BaranTV personalization. Cancel leaves state untouched. Confirmation resets appearance, favorites/order, hidden apps, histories and local switches to the app defaults. It cannot restore the Android Home choice, installations, device settings or accounts. Prefer a disposable test profile or an empty new instance for this check. Never reset the owner’s existing preferences without consent.

## Gaming and external client

Launcher reset explicitly excludes the separate Gaming database. Remove individual PCs or titles in Gaming, and confirm **Clear history** for local requests. Removing a PC keeps its games unassigned for later editing. It does not remove a pairing or change anything on the host.

Cancel or Back can stop local preflight before dispatch. If Moonlight has taken over, use its normal controls to disconnect and return. Confirm the intended PC and any remaining running game with the owner. Disconnecting may leave a host application running. Never force-stop a client, terminate a game or power down a machine. Return to the original TV source and recheck sound, remote and Google TV. Any pairing removal, driver, host software, configuration or installation changes need separate approval and a record of the previous state. Do not downgrade to the saved Launcher APK over an integrated release.
