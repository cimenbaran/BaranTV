# BaranTV Gaming · integration and setup

## 2.0.1 on TCL · 2026-12-30

The [combined trial](QA_REPORT.md#combined-201-home) verified the manual PC check, external Moonlight 12.2 launch, return to game details and existing pairing with the installed Sunshine service. Leave that service in place. Avoid starting the earlier portable host alongside it. The HEVC menu tests covered 20, 30 and 40 Mbps targets. No sustained gaming profile has passed acceptance. The initial inventory below predates this setup.

## G0 review · 2026-12-29

The [owner decision](MILESTONES.md) permits development while the TV is in use. No TV interrogation, installation, pairing, waking, game launch, network probe or streaming test was performed in this review. All five [Gaming designs](ui-design/gaming/DESIGN_NOTES.md) were inspected individually. The six Launcher references, four original assets and HDMI extension remain applicable.

| Component | Verified source and local evidence | What remains open |
|---|---|---|
| Sunshine | Official [Windows release v2026.914.233613](https://github.com/SunshineStream/Sunshine/releases/tag/v2026.914.233613) via the LizardByte repository redirect. [Project and GPL-3.0 license](https://github.com/SunshineStream/Sunshine). Windows 10 Education 19045, Core i7-10700KF and GeForce RTX 3080 Ti reported locally. No Sunshine or Moonlight entry found in the checked Windows uninstall keys or services. Default Sunshine executable absent. | Portable copies are possible. Check with owner before installation. Confirm GPU driver, capture source and NVENC in an approved trial. |
| Moonlight for Android | Official [v12.2](https://github.com/moonlight-stream/moonlight-android/releases/tag/v12.2), [GPL-3.0 project](https://github.com/moonlight-stream/moonlight-android), [non-root package and minimum API 21](https://github.com/moonlight-stream/moonlight-android/blob/v12.2/app/build.gradle). Previous [TCL inventory](QA_REPORT.md) observed Android 14, 32-bit ARM and a 1080p logical surface on a 4K60 panel. | API level is sufficient. Confirm store availability, installed version, architecture, hardware decoding, output and real performance on this firmware. No inference from panel resolution. |

Both latest tags were cross-checked against the official GitHub release endpoints. They are candidates for validation, not an installed or tested combination. BaranTV packages neither project, copies no client code, and uses no custom streaming stack. Keep the official applications separate and unmodified.

## Capability boundaries

| Capability | Supported path and decision |
|---|---|
| Client | Resolve only the exported, enabled [Leanback front door](https://github.com/moonlight-stream/moonlight-android/blob/v12.2/app/src/main/AndroidManifest.xml) in the standard package. Recheck before dispatch. Report missing or denied access. A package match does not attest its signing provenance. Use the official distribution. |
| Discovery, selection | Use Moonlight discovery or its **Add PC Manually** action. BaranTV keeps a separate list of trusted private IPv4 addresses, selected by stable local ID. Selecting one never changes the PC in Moonlight. No subnet scan, cloud account or DNS lookup. |
| Reachability | On request, attempt a bounded TCP connection to the selected local address on [Sunshine's default base port](https://docs.lizardbyte.dev/projects/sunshine/latest/md_docs_2configuration.html#port) 47989. Send no application data. A listener establishes endpoint reachability only. A refusal or timeout can also mean a firewall or custom port. Unsupported network or missing evidence stays unknown. Use **Open Moonlight** on PC connection for custom configurations. |
| Pairing and sessions | No documented public observation channel verified. Pair and check session state in Moonlight. BaranTV never handles the PIN, secrets or host certificates. Opening an activity proves only local dispatch. |
| Desktop, Steam and games | The [Windows defaults](https://github.com/SunshineStream/Sunshine/blob/v2026.914.233613/src_assets/windows/assets/apps.json) contain Desktop and Steam Big Picture. Actual entries may differ. The exported [shortcut helper](https://github.com/moonlight-stream/moonlight-android/blob/v12.2/app/src/main/java/com/limelight/ShortcutTrampoline.java) relies on client identities or cached names and can automatically transmit wake packets. No trusted mapping, public catalog or wake consent is established. Use **Open Moonlight** and select the intended PC and item there. Never guess IDs or send shortcut extras. |
| Wake-on-LAN | Unconfigured. No wake, shutdown, BIOS or power changes. If the owner separately configures and verifies wake, use the client's own controls. |
| Settings | No exported settings activity or supported configuration write verified. Use the client gear. [Client preferences](https://github.com/moonlight-stream/moonlight-android/blob/v12.2/app/src/main/res/xml/preferences.xml) and [labels](https://github.com/moonlight-stream/moonlight-android/blob/v12.2/app/src/main/res/values/strings.xml) inform manual guidance. Keep applied and tested state separate from requests. |
| Artwork, catalog and history | The owner manages local names and optional PC assignments. Use ambient artwork and neutral title cards. No scraping or fabricated installed games. Local history records successful Moonlight dispatches associated with a game request. Never infer gameplay or duration. |

## Owner-led setup during an agreed window

1. Confirm the intended trusted home LAN and devices. Review the [official setup guide](https://github.com/moonlight-stream/moonlight-docs/wiki/Setup-Guide). Check for existing installs first. Obtain specific approval before installing official stable Sunshine on Windows, Moonlight from the TV store, or any driver. Keep the current monitor layout, firewall and Google TV. Leave internet hosting, UPnP and forwarding off.
2. In Sunshine on the host, the owner sets credentials privately and checks capture, NVENC and the Applications list. Ensure desired entries exist. Keep the current display mode. In Moonlight select the detected PC or use **Add PC Manually** and enter its LAN address. Verify the machine before pairing. Only the owner enters the client PIN on Sunshine's PIN page. Never place it in BaranTV or a report.
3. Under **Gaming → PC connection**, add a private PC label and trusted LAN IPv4 address. Check the selected PC. Confirm pairing separately in Moonlight. Select the correct PC there every time. The independent client action works even when the local check cannot reach the default port.
4. Add local game titles, associate each with its intended PC, and use Details to edit, star or remove. Match the actual host entry yourself in the client. If a request fails, check the selected host, port and client, then retry once. Back before dispatch cancels local work. After handoff use Moonlight's own return or disconnect controls.
5. Request **Performance** first. In Moonlight's PC list open the gear. Set **Video resolution**, **Video frame rate**, then **Video bitrate**. Check **Surround sound configuration** for stereo and keep HDR off. Leave codec automatic for baseline. Only use HEVC where both ends are confirmed under **Change codec settings**. Inspect the delivered codec separately. Do not force unsupported choices. Test under the agreed plan before progressing.

No profile has a measured stability result. Actual rendering resolution, stream resolution, decoder, drops, latency, input and audio remain unknown.
