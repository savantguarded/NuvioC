# Official 1.2.0-beta.7 merge (2026-12-16)

Real git merge of tag `1.2.0-beta.7` (`0beceef`) into the fork on branch `beta7-merge`. The owner decided every conflict (plan `claude/beta7-merge-plan.md`, design canvas "Nuvio C: Beta 7 merge", boards S1 / S2). Switches are in the "Beta.7 merge" block of `app/src/main/java/com/nuvio/tv/NuvioCFeatures.kt`.

## Owner's decisions
1. Launch: official's Lottie launch animation plays first, before profiles; after a profile is picked, our splash over the profile backdrop, held for half the old minimum (`SPLASH_SHORT_B7`), then Home. `MainActivity.kt`, `StartupSplashScreen.kt`, `NuvioCStartupSweep.kt`.
2. Subtitle sync: official's sync engine. Official's Sync panel, drawn in our Modern panel look on the left where the Subtitles panel was (`SYNC_PANEL_B7`, `ui/screens/player/NuvioCSyncPanelB7.kt`): "SUBTITLE SYNC" heading, subtitle name under it, no Close button (Back closes), status line, official's numbers in a box (rows only when there is a value), official's options as our two-line rows, changing with the sync state. Our "Sync to audio now" rows (More list and Subtitles panel) retire. Holding OK on the CC pill turns subtitles off / on, Default and Modern controls (`CC_HOLD_B7`).
3. Library: official's status tabs; our Nuvio Sync "Library" list retires (`LIBRARY_WATCHED_LOCAL` off); Random pick kept. Official's list chooser replaces our source-first picker (`NuvioCLibraryPicker.kt` deleted; it used a helper official removed).
4. Next episode: our round 76 kept-list logic plus official's prefer-last-add-on (`PlayerRuntimeControllerStreams.kt`).
5. Home loading: official's pipeline and its batched MDBList ratings (`HOME_RATINGS_BATCH` off); our display-order sweep kept.
6. Modern Home rows fade under the hero (`MODERN_ROWS_FADE_B7`).
7. Catalog order and Collections settings moved to Settings > Content & Discovery as official did; Service health stays on the Add-ons page.
8. Search: official's keep-the-query fix, our empty-query guard dropped, our results layout kept.
9. Details hero: ours by default; official's slide-away only with "Hide logo during trailer" on (`HERO_SLIDE_B7`); official's Play focus-ring fix taken.
- Left out: official's Calendar / premieres files and their tests (our Calendar stays); `values-v31/themes.xml` removed as official did.

## Decided during the merge (no owner question needed)
- Modern Subtitles panel: OK on the subtitle that is already ticked opens the Sync panel (only for add-on subtitles, only with auto sync on). The Default controls keep official's long-press to open it.
- Library sync button follows official's new `isSourceAvailable` (official dropped `isTrackingAuthenticated`).
- Modern Home hero follows the focused row as official now does (official removed the separate hero item state).
- Official's new Home tests: the `CalendarRepository` mocks left out (our `HomeViewModel` takes `calendarComingUp` instead).
- Official's new German and Dutch Calendar strings (5 each) taken out of `values-de/strings.xml` / `values-nl/strings.xml`: our `strings_calendar.xml` already has them, and two copies stop the build.
- Test builds: `nuvio-c.yml` gained `publish` (off = APK kept as a run artifact, no release, no issues) and `all_tests` (whole unit suite). The merge test build ran with publish off, so the TV's updater does not see it until the owner says yes.

## TV checks after the merge
- Cold start: launch animation, profiles, short splash, Home; nothing flashes.
- Player, Modern controls: open Subtitles, OK on the ticked add-on subtitle opens SUBTITLE SYNC on the left, focus on the first option, Up / Down stay inside, Back closes; nothing clipped; numbers box only shows rows with values. Hold OK on CC: subtitles off, hold again: back on (Default controls too).
- Library: official status tabs, list chooser, Random pick still there.
- Modern Home: rows fade under the hero; hero follows the focused row.
- Details: with "Hide logo during trailer" on, logo and buttons slide away during the trailer; off, our dimmed hero.

## Full unit test suite (first run ever on the fork, run 49848960841)
5,256 tests, 8 failed, none of them NuvioC, Calendar or Search tests (the usual publish gate passes).
- Fork behaviour on purpose: `SimklProjectionsTest` x2 (Simkl's Completed tab is "Watched" and hidden by `LIBRARY_NO_WATCHED`); `TmdbMetadataServiceTest` person filmography x2 (cast filmography patch).
- Official test against untouched official code: `SimklLibraryServiceTest` "dropped titles" (new in beta.7; its mock has no `state`, which the service reads on creation); `AutoSyncReliabilityAndEdgeCasesTest` forced PGS (engine and test not edited by the fork).
- Not pinned down from the log: `PlayerSettingsDiagnosticsIsolationTest` (null file in the test's fake context; the subtitle font lookup on that path has a fork hook); `TraktLibraryServiceDiskCacheTest` profile switch (timeout; the fork only adds a read function there).
