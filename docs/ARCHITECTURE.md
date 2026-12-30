# Launcher architecture

## Build and boundaries

One Android application module, namespace `dev.barantv`. Java 17, Gradle 8.13, Android Gradle Plugin 8.10.0, Kotlin 2.1.21, compile and target API 35, minimum 28. The versions in the build scripts are pinned. The Gradle distribution is checksum-pinned and the wrapper JAR was verified against the published SHA-256. Android Studio is optional. [AGP compatibility](https://developer.android.com/build/releases/agp-8-10-0-release-notes) and [Compose for TV](https://developer.android.com/jetpack/androidx/releases/tv) informed the toolchain choice.

| Path under app/src/main/java/dev/barantv | Responsibility |
|---|---|
| Contract.kt | Immutable activity identity, network, preferences, state, events and Launcher boundary |
| MainActivity.kt | Single task, lifecycle-aware collection and resume refresh |
| core/LauncherModel.kt | Conflated refresh requests and mutex-serialized preference updates, dispatch and feedback |
| core/AppCatalog.kt, Catalog.kt | Scoped Leanback discovery, deterministic sort and local ranked search |
| core/AndroidActions.kt, Actions.kt | Resolve a supported action, verify its exact target, then dispatch or report a failure |
| core/PreferenceStore.kt, PreferenceRules.kt | Atomic DataStore edits and local reconciliation |
| core/IconCache.kt, NetworkMonitor.kt | 4 MiB LRU with at most two simultaneous loads, connectivity callbacks |
| ui/BaranTV.kt, Theme.kt, Navigation.kt, Wallpaper.kt | Shared TV shell, tokens, focus management, device clock and wallpaper |
| core/HomeRedirectService.kt, HomeRedirectPolicy.kt | Optional Google TV Home detection and bounded return to the selected Home activity |
| ui/Home.kt, Apps.kt, AppCards.kt | One horizontal favorites lane, compact recents, adaptive lazy grid, banner or icon and initials fallback |
| ui/Search.kt, SearchInput.kt, Management.kt | Local keyboard and results, app actions and cancellable reorder draft |
| ui/Settings.kt, Recovery.kt | Settings categories, application directory and independent four-card recovery route |

## Interaction and storage

The UI collects one state stream and sends events through Launcher. Short-lived route and focus state is saveable. A tile’s ID uses the full component name. The current item’s ordinal supplies the fallback if it disappears. Lazy layouts reveal pending destinations before focus. The header separates selection from focus. An OK hold, or the platform long-press event, opens management and suppresses the release. Leaving the tile cancels a pending hold. Controller A selects and B sends Back to the active window so a dialog closes before the underlying page. The menu in Applications works without a hold.

The app reads local Leanback activities, excludes itself and skips inaccessible components. Package changes and resume trigger refreshes. Empty or failed reads cannot erase personalization. Search caches sorted, normalized labels for the current catalog and locale, including Turkish dotted and dotless I. Each query filters the current hidden set and groups matches in exact, prefix and substring order. Completed searches and successful BaranTV launch requests are capped at ten each. Turning off search history stops collection and display. The two histories can be independently erased.

DataStore schema 1 supplies defaults for missing fields and blocks writes on an unknown newer schema. Corruption recovery returns defaults with feedback. A successful Reset advances a revision so the UI goes Home only after the write. Default settings are cinematic dark, mountain wallpaper, cyan accent, 24-hour clock, date, focus animation, recent launches and search history on. Reduced motion and high visibility are off. Both suppress motion when enabled. All collections start empty. There is no upload, usage access, package management permission or microphone. ACCESS_NETWORK_STATE allows the header to report the current transport.

## HDMI input contract

The [Android TV input manager](https://developer.android.com/reference/android/media/tv/TvInputManager) supplies live input changes. BaranTV reads visible HDMI passthrough ports with no parent, ignoring tuners and child devices. It also scans on resume and refresh. The verified TCL G10 mapping supplies physical socket numbers and retains custom labels. Other models use provider labels. Standby, disconnected and unknown are distinct from a missing port.

LauncherItem is implemented by TvApp and HdmiInput. Schema 1 keeps existing flattened application IDs and namespaces the input service ID with `hdmi:`. Package scans never remove these keys. The UI can unpin a missing entry, but the launch path only accepts a present input. Opening a port does not update app launch history.

An explicit user action requests the [passthrough channel URI](https://developer.android.com/reference/android/media/tv/TvContract#buildChannelUriForPassthroughInput(java.lang.String)) with the channel item MIME type. The resolver only accepts an accessible system TCL TV player and the driver revalidates the physical input. An untyped intent on the target device resolved to a browser, so it is never used. A dispatched intent alone cannot prove that the screen changed. No HDMI control permission, key injection or automatic input change is involved.

## Artwork and safety

The Gradle generateArtwork task scales the four masters into generated Android resources automatically. It checks proportions and uses staged bicubic resampling. The 1920 × 1080 wallpaper matches the measured Android surface and requires about 7.91 MiB at four bytes per pixel. Home, dense and pure-dark tones are composited offline as opaque PNGs. A serialized worker decodes them with a two-entry cache, keeping the previous image visible during a miss. Switching the wallpaper off releases both references. A 320 × 180 preview avoids another large decode. The 432 × 144 logo retains transparency. The TV banner is copied verbatim. Conventional square icons use 48/72/96/144/192 px from mdpi to xxxhdpi. No adaptive foreground mask or reference artwork is packaged.

## Home routing and focus

The Home variant exposes a service guarded by Android's BIND_ACCESSIBILITY_SERVICE permission. The system config delivers window-state changes from LauncherX only. The service compares package and class against the single known Google TV Home component. It reads event time, role, interactive and keyguard state, and a local pause flag. There is no hierarchy, key, gesture, screenshot, boot receiver, polling or network access. A missing role, stale event, lock, pause or unexpected class leaves the system alone. Startup consequently depends on Android binding the service before Google TV emits a matching event.

Requests open the existing Home alias. A new Home intent closes transient management UI and restores the Home tab. Ordinary Back preserves the originating route. A 1.2-second cooldown suppresses duplicate events unless BaranTV observed its own window gaining focus between requests. The two-launch limit rearms after five seconds without eligible events or a confirmed return followed by 1.5 seconds of stability. Recovery stores a separate persistent pause before launching stock. Local diagnostic counts reset with the service.

Grid and lane scroll requests observe pending focus inside small composables. A snapshot flow remembers the latest Apps position without rebuilding the entire grid during ordinary arrow navigation.

Standard builds expose Leanback only. A disabled HOME activity alias is compiled in. Explicitly opting in at build time enables the alias without choosing a default. Recovery targets only an accessible system LauncherX HomeActivity on this firmware. It never sends an implicit HOME back to itself. See [Recovery](RECOVERY.md).
