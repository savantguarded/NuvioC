# Nuvio C architecture map

Read this first in every session. It tells you where things are so you open only the files a task needs.
Fork-specific behaviour (what each tweak does, its switch, its screen) lives in `docs/FORK_CHANGES.md`.
Current state, last build and open issues live in `docs/STATUS.md`.

Last verified against: branch `nuvio-c` (round 89 party / About on official `1.2.0-beta.8`), 2026-12-18. Merge notes: `docs/BETA7_MERGE.md` (beta.8 merged clean apart from official Calendar files, left out).

## 1. What this is

- Nuvio C = savantguarded's fork of official NuvioTV (Android TV app, `NuvioMedia/NuvioTV`). Repo `savantguarded/NuvioC` (renamed from NuvioTV 2026-12-10; GitHub redirects the old name, the CI reads the repository name itself).
- Target device: TCL C655, Android 12, 2 GB RAM, `armeabi-v7a`.
- Installs beside the official app: package `com.nuvio.tv.c`, label "Nuvio C". Both are set at build time by CI, not in the source (source still says `com.nuvio.tv`).
- Uses official Nuvio's backend (Supabase sync, QR login) with the Nuvio team's approval.
- Rule of the fork: official structure stays; every tweak sits behind a switch and can be turned off or reverted on its own.

## 2. Stack

| Area | What |
|---|---|
| Language / UI | Kotlin 2.3, Jetpack Compose (BOM 2026.05.01) + Compose for TV (`tv-foundation`, `tv-material`) |
| DI | Hilt 2.58 (`@HiltViewModel`, modules in `core/di/`) |
| Network | Retrofit + OkHttp + Moshi; Ktor + supabase-kt for Nuvio sync |
| Images | Coil 3 |
| Storage | DataStore (`data/local/`), SharedPreferences for fork settings (`core/nuvioc/NuvioCPrefs.kt` and others) |
| Players | ExoPlayer from local Media3 AARs in `app/libs/`, plus mpv (`mpv-android-lib 0.2.1`), libass AAR for subtitles |
| Native | `app/src/main/cpp/` (Dolby Vision bridge), `DV7/libdovi/` prebuilt libs, `ffmpeg-decoder-downmix/` module |
| Build | AGP 8.13, Gradle Kotlin DSL, versions in `gradle/libs.versions.toml`, SDK compile/target 36, min 24 |

Gradle modules (`settings.gradle.kts`): `:app`, `:baselineprofile`, `:ffmpeg-decoder-downmix`.
Flavors: `full` (sideload, what Nuvio C ships) and `playstore` (unused by the fork). Code under `app/src/full/` and `app/src/playstore/` is flavor-only.

## 3. Folder map

Root (skip anything marked "ignore"):

| Path | What |
|---|---|
| `app/` | The whole app. Almost every task lives here. |
| `app/src/main/java/com/nuvio/tv/` | Source root (1,242 Kotlin files). Called `src/` below. |
| `app/src/test/java/` | JVM unit tests (528 files, 56 are `NuvioC*Test`). |
| `app/src/full/java/com/nuvio/tv/updater/` | In-app updater (fork: `NuvioCUpdateBuild.kt`, `NuvioCUpdatedReceiver.kt`). |
| `app/src/main/res/`, `app/src/main/assets/` | Resources. Fork files are prefixed `nuvio_c_` (icons, fonts, `assets/nuvio_c_subfonts/`). |
| `app/libs/` | Prebuilt AARs (Media3, libass, QuickJS, Nuvio engine). Ignore unless changing a decoder. |
| `.github/workflows/nuvio-c.yml` | The Nuvio C build robot. See section 7. |
| `docs/` | These docs, plus upstream's `essential-mode.md` and `architecture/mdblist-library.md`. |
| `DV7/`, `org/`, `libmpv-android/`, `baselineprofile/`, `.idea/`, `.kotlin/` | Ignore: native/vendored/tooling. |

Inside `src/`:

| Path | What |
|---|---|
| `MainActivity.kt` | App start, startup splash / loading, profile gate, key handling, hosts `NuvioNavHost`. 2,900 lines, heavily forked. |
| `NuvioApplication.kt` | Application class, Hilt entry. |
| `NuvioCFeatures.kt` | **All fork switches** (`const val X = true/false`), grouped by round. |
| `ui/navigation/Screen.kt` | Every route (Home, Detail, Stream, Player, Calendar, Explore (old Shuffle route redirects), Taste, Settings, ServiceHealth / ServiceHealthSources since round 67…). |
| `ui/navigation/NuvioNavHost.kt` | Route to screen wiring. |
| `ui/screens/<feature>/` | One folder per screen: `home`, `detail`, `stream`, `player`, `calendar`, `cast`, `library`, `profile`, `search`, `settings`, `collection`, `explore` (round 85, replaced Roulette), `taste`, `activity` (round 84), `ambient`, `party`, `account`, `addon`, `plugin`, `tmdb`. |
| `ui/components/` | Shared composables (cards, hero carousel, sidebar, trailer player, badges). Fork ones start `NuvioC`. |
| `ui/theme/` | Colours, typography (`Type.kt` holds the extra fonts). |
| `core/` | Non-UI logic: `auth`, `sync`, `tracking`, `calendar`, `player`, `tmdb`, `streams`, `debrid`, `torrent`, `server` (local web config pages), `di`, `network`, `nuvioc` (fork core). |
| `data/` | Data layer: `repository/` (incl. all Trakt services), `remote/` (API + Supabase DTOs), `local/` (DataStores), `mdblist/`, `simkl/`, `trailer/`, `mediaserver/` (Jellyfin/Emby), `nuvioc/` (fork data: ratings, Explore, Taste). |
| `domain/` | Models and repository interfaces. |

## 4. Entry points

- **App start**: `NuvioApplication` then `MainActivity.onCreate` then `setContent`: startup splash (`ui/components/StartupSplashScreen.kt`, `NuvioCOpening.kt`, `core/nuvioc/NuvioCStartup.kt`), then profile picker (`ui/screens/profile/ProfileSelectionScreen.kt`), then `NuvioNavHost` starting at Home.
- **Each screen**: a `*Screen.kt` composable plus a `*ViewModel.kt` (Hilt) in its folder.
- **Player**: `ui/screens/player/PlayerScreen.kt` (UI, 6,000 lines) driven by `PlayerViewModel.kt`, which owns `PlayerRuntimeController.kt`. The controller is split by concern into `PlayerRuntimeController*.kt` files (Initialization, Streams, Tracks, PlaybackEvents, Mpv, EngineFailover…).
- **Background jobs**: `core/sync/StartupSyncService.kt`, `core/calendar/CalendarRefresher.kt`, `core/recommendations/TvRecommendationManager.kt`.
- **Local config web pages** (phone setup over LAN): `core/server/*ConfigServer.kt`.

## 5. Module dependencies

```
ui/screens/*  ->  ViewModels  ->  domain/repository (interfaces)
                                     |
                                     v
                    data/repository/*Impl, data/mdblist, data/simkl, data/nuvioc
                                     |
              data/remote (Retrofit, Supabase)   data/local (DataStore)
core/*  : used by both ui and data (sync, tracking, player helpers, tmdb, calendar)
core/di : Hilt modules binding the above
NuvioCFeatures : read from anywhere a fork tweak branches
```

## 6. Data flow for key features

**Home**
`HomeViewModel` + `HomeViewModelCatalogPipeline` / `PresentationPipeline` / `ContinueWatching` load catalogs from add-ons (`CatalogRepositoryImpl`) and progress from the active tracker. Layouts: `ClassicHomeContent.kt`, `ModernHomeContent.kt` + `ModernHomeHero.kt`, Featured via `NuvioCHomeFeatured.kt`. Grid exists upstream but is hidden by `NO_GRID_LAYOUT`.

**Details page**
`MetaDetailsViewModel` loads meta through `MetaRepositoryImpl` (your meta add-on, e.g. AIOMetadata; TMDB enrichment via `core/tmdb/`). UI: `MetaDetailsScreen.kt`, `HeroSection.kt`, row sections (`EpisodesSection`, `CastSection`, …). Background trailer: `ui/components/BackgroundTrailerLayer.kt` + `core/player/BackgroundTrailerController.kt`; trailer sources in `data/trailer/` (YouTube, IMDb backup `NuvioCImdbTrailerResolver.kt`).

**Play a title**
Details then `ui/screens/stream/StreamScreen.kt` (`StreamRepositoryImpl` asks add-ons, debrid in `core/debrid/`) then `Screen.Player` then `PlayerViewModel`/`PlayerRuntimeController` picks ExoPlayer or mpv (`NuvioMpvSurfaceView.kt`). OSD drawn in `PlayerScreen.kt` plus fork `NuvioCOsd*.kt`. Watch Party panel and top pill: `ui/screens/party/PartyPanel.kt` (Modern content and pill since round 89 in `NuvioCParty89.kt`). Progress and scrobbles go to `core/tracking/` providers.

**Tracking / sync**
`core/tracking/Tracking*Provider.kt` abstract Trakt (`data/repository/Trakt*`), Simkl (`data/simkl/`), MDBList (`data/mdblist/`). Nuvio account sync (library, progress, settings incl. Calendar settings since round 66b, profiles) in `core/sync/*SyncService.kt` over Supabase (`data/remote/supabase/`). Profiles: `core/profile/ProfileManager.kt`; per-profile stores are profile-scoped.

**Calendar / Upcoming**
Official ships its own Calendar (since beta.5, PR #4945); it is left out of Nuvio C (rounds 74 and 78): its screen files lost to ours, its repository / store / Supabase sync / premieres code were removed in the merges, only its data models (`domain/model/CalendarModels.kt`) and the add-on meta schedule call stay, unused. Official's "Show Premieres in Continue Watching" is fed from our Calendar (`ui/screens/home/NuvioCPremieres78.kt`). Trakt watched / dropped shows come from official beta.6's snapshot engine (`data/trakt/TraktSyncRepository.projection`, fork accessors `nuvioCWatchedShowSeeds` / `nuvioCDroppedShowIds` in `TraktSnapshotProjection.kt`). `core/calendar/` (refresh, merge, reminders, TVDB/TVMaze/MDBList/TMDB sources) feeds `ui/screens/calendar/` and the Home Upcoming row (`ui/screens/home/HomeComingUp.kt`). Originally ported from ysosrs123; since 2026-11-20 it is fully Nuvio C code (no longer synced with his fork), edit it like any other fork file.

**Fork-only screens**
Explore `ui/screens/explore/` + `data/nuvioc/NuvioCExplore*.kt` (query builder, TMDB counts / pages / draws, per-profile prefs and saved sets, pure rules; Roulette's floors and enums stay in `NuvioCRouletteRefine.kt`). Taste `ui/screens/taste/` + `data/nuvioc/NuvioCTaste*.kt`. Ratings `data/nuvioc/NuvioCRatingService.kt`. Sidebar pages keep their view model between visits (`restoreState`); to reset one on a fresh sidebar entry, reach its view model from the back stack entry in `MainActivity` after `navigate` (Taste resets to This month that way; Calendar does the same for "today" on a repeat press).

**Library lists for Nuvio Sync**
Official gives the local (Nuvio Sync) source no list tabs. `LibraryViewModel` swaps in two (`NuvioCWatchedLibrary.localTabs`: "Library" uses the official local list key "local", "Watched" the key "nuvioc:watched:local", dropped since round 84 `LIBRARY_NO_WATCHED`) and tags items via `localItems` (saved items + `WatchProgressRepository.watchedItems`). The repository is untouched, so Explore / Taste still read only saved items.

## 7. Build, run, test

**How releases are made (CI, `nuvio-c.yml`)**
1. Manual runs only (round 74 retired the hourly schedule; `force` rebuilds the same release): reads the official release with the highest version number (betas included; not the newest by date, so a hotfix on an older line such as 1.1.1 is ignored).
2. Takes the diff of `nuvio-c` against official and replays it onto that release as patches: a core patch plus three optional patches (trailer, IMDb backup, cast filmography; file lists in the workflow's `TRAILER_PATHS` / `IMDB_PATHS` / `FILMOGRAPHY_PATHS`). An optional patch that conflicts is dropped, not the build.
3. Applies branding (name, `com.nuvio.tv.c`, updater points at this repo, `armeabi-v7a` only) and the `NUVIO_C_OFF` switch list.
4. `./gradlew :app:assembleFullRelease -x lintVitalFullRelease` (CI-only speed-ups in `gradle.properties`: build cache, parallel, 6 GB Gradle + 6 GB Kotlin compiler since round 67), publishes release tag `<official>+nuvioc` with the APK and a one-line note ("Nuvio C, a personal fork of NuvioTV, based on official <tag>.", since round 66c) plus the hidden run number.
5. Opens an issue if upstream edited OSD files listed in `OSD_FILES` (only on a manual run now).
Since round 83 a **Tests** job runs beside the build (`NuvioC*`, `Calendar*`, `Search*` unit tests on this branch, plus `scripts/check-docs.py`, with the build's Gradle speed-ups and cache); the build job's "Wait for the Tests job" step publishes only when it passed. Claude sessions no longer compile or test locally: push, start the run, watch it (`gh run watch`), read `gh run view --log-failed` on a failure.

Manual build: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true`
Pinned base (optional): `-f release=<official tag>` builds on that tag instead of the highest one (added round 65; not needed since the round 66 beta.4 merge).

**Local compile in a Claude session (fallback only: 2 cores, about 7 GB RAM, ~40 min cold; use only when a CI failure needs it)**
- SDK into `/home/claude/android-sdk` (`platforms;android-36`, `build-tools;36.0.0`, `platform-tools`), `local.properties`: `sdk.dir=...`. Dummy `TRAKT_CLIENT_ID` / `TRAKT_CLIENT_SECRET` needed for Trakt tests. Keys list: `local.example.properties`.
- Compile: `./gradlew :app:compileFullDebugKotlin --no-daemon -q --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process "-Dorg.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=768m -XX:+UseSerialGC -Dfile.encoding=UTF-8"`
- Tests (same flags): `:app:testFullDebugUnitTest --tests '*NuvioC*' --tests '*Calendar*' --tests '*Search*'` (the Search tests come from PR #4981)
- Known noise: Maven Central 429 in Claude sessions: a Gradle init script (home Gradle folder, init.d) pointing repo.maven.apache.org at Google's mirror `maven-central.storage-download.googleapis.com/maven2` fixes it (round 74); use `--max-workers=1` and `-Xmx4g` (the shell is OOM-killed above ~6 GB); `checkFullDebugAarMetadata` "path is null" once (retry).

**TV checks**: adb from the owner's PC folder `nuvio-debug`, TV `<TV LAN address>:5555`, `adb connect` on every call. Run perfetto on the TV with `--background` (a client killed with the shell call loses the trace); map the obfuscated res file names in a trace with `aapt2 dump resources` on the pulled APK.
**Installing over adb**: always `adb install-multiple -r <apk> <same-name>.dm` with the release's `-api31.dm` (renamed to match the APK), then `cmd package compile -m speed-profile -f com.nuvio.tv.c`. A bare `adb install` drops the baseline profile: the details page opened with ~1.4 s frames and JIT work (measured 2026-11-22), against ~0.3 s with the profile. The in-app updater already sends the .dm.

## 8. Conventions

- **Switches**: every tweak reads a `NuvioCFeatures` constant. `false` = official behaviour. New work goes in a new `// ---- Round N ----` block. Switches set to `false` are reverted tweaks whose code is still present.
- **Markers**: fork edits inside official files carry a `// [fork]` comment (about 2,400 of them). New fork files are named `NuvioC*.kt`; fork resources `nuvio_c_*`; fork UI text in `app/src/main/res/values/strings_nuvio_c.xml`.
- **Keep official files lean**: put fork logic in a `NuvioC*` file and call it from the official file with a small hook. Fewer edited lines = easier upstream merges.
- **Commits**: `Nuvio C: <what>` or `Nuvio C round N: <what>`; upstream merges as `Merge official <tag> into Nuvio C`. One commit per item where possible.
- **Git**: upstream's `.gitignore` ignores `docs/` and `scripts/*`, so new files there need `git add -f`.
- **Tests**: fork tests are `NuvioC*Test.kt` mirroring the source package.
- **Per profile**: anything personal (Taste, ratings, Explore filters and spins) must be keyed by profile and work for Nuvio-Sync-only profiles.
- **Never**: touch decoder selection for fork features; change official sync payloads; ship partial builds of an approved round.

## 9. Where to look first

| Task | Open first |
|---|---|
| Player controls (OSD), badges, buttons | `ui/screens/player/NuvioCOsd*.kt`, then `PlayerScreen.kt` (`PlayerControlsOverlay`) |
| Subtitles (lift, font, SDH, style) | `player/NuvioCSubtitle*.kt`, `NuvioCSdh.kt`, `SubtitleSelectionOverlay.kt`, `PlayerRuntimeControllerTracks.kt`; mpv styling `NuvioMpvSurfaceView.kt` (official plain / ASS styles since beta.4) |
| Subtitle sync (official auto sync and Sync panel, drawn by `NuvioCSyncPanelB7.kt` in the Modern look) | `player/autosync/`, `player/audiosync/`, `SubtitleSyncSidePanel.kt`, `PlayerRuntimeControllerAutomaticSubtitleSync.kt`, `PlayerRuntimeControllerNuvioCAudioSync.kt` |
| Audio, passthrough, night mode | `player/NuvioCPassthrough.kt`, `NuvioCNightMode.kt`, `AudioSelectionOverlay.kt`, `GainAudioProcessor.kt` |
| HDR / Dolby Vision dim or detection | `player/NuvioCHdrDim.kt`, `NuvioCDecodedColor.kt`, `NuvioCSpsColor.kt` |
| Next episode ready early (round 76: kept list, pick unlocked ahead) | `player/NuvioCNextUp76.kt` (`nuvioCNextEarlyTick`, `nuvioCKeptNextFlow`), hooks in `PlayerRuntimeControllerStreams.kt` (`playNextEpisode`, `loadStreamsForEpisode`) and `…Metadata.kt` (`evaluatePostPlayOverlayVisibility`) |
| Playback start, sources, engine | `PlayerRuntimeControllerStreams.kt`, `…Initialization.kt`, `StreamSourcesSidePanel.kt`, `ui/screens/stream/` |
| Stats / info panel | `player/NuvioCStatsPanel.kt` (round 69 `NuvioCHud69`, `nuvioCHudLines69`), `NuvioCPlayerInfo.kt`, `NuvioCPlaybackStats.kt` |
| Modern player panels (card look) | round 70 tiles and sizes `player/NuvioCPanels70.kt` (`nuvioCPanel70`, `NuvioCPanelTile70`, `NuvioCPanelScroll70`; round 71 one frame `NuvioCPanels70.FRAME_H`, accent focus `focusFill` / `ink` / `focusBorder`, `NuvioCPanels70.ROOM`; round 72 real-dp slot in `nuvioCPanel70` + `LocalNuvioCPanelScaled`, row gap `GAP`; round 73 `BOTTOM` 80 dp and dark `TILE`), Skip Intro hide in `PlayerScreen.kt` (skip interval), older card `player/NuvioCPanels69.kt` (`nuvioCSidePanel69`), `NuvioCPanelLook` in `SubtitleSelectionOverlay.kt`, Details / Crew tab `NuvioCOsdCast.kt` + `NuvioCOsdAbout.kt` |
| Details Reviews (Trakt + IMDb + TMDB) | round 70 row, cards and reader `ui/screens/detail/NuvioCReviews70.kt`; `ui/screens/detail/NuvioCComments69.kt` (leaf VM), `data/nuvioc/NuvioCCommentSources.kt` (fetch, parse, merge rules); official `CommentsSection.kt` only when `COMMENTS_V69` is off |
| Round 69 pure rules (tests) | `core/nuvioc/NuvioCRound69Rules.kt` |
| Library names for nameless history titles (round 73) | `data/nuvioc/NuvioCTitleNames.kt` (TMDB find by IMDb ID, `filesDir/nuvio_c_title_names.json`), hooks in `NuvioCWatchedLibrary.kt` and `LibraryViewModel.nuvioCLocalItems` |
| Featured carousel C2 order, context line colours (round 88) | `ui/screens/home/NuvioCHomeFeatured.kt` (`NuvioCFeaturedTextC2`), rules `core/nuvioc/NuvioCRound88Rules.kt` |
| Round 81 pure rules (tests) | `core/nuvioc/NuvioCRound81Rules.kt` (Featured first sentence, parental worst severity, stats panel value tidy) |
| Details award laurels, watched / rated looks, bell on released films (laurels build) | `ui/screens/detail/NuvioCLaurels.kt`, rules `core/nuvioc/NuvioCLaurelRules.kt`, hooks in `MetaDetailsScreen.kt` (layer after `BackdropLayer`, bell) and `HeroSection.kt` (watched colours) |
| Round 83 pure rules (tests) | `core/nuvioc/NuvioCRound83Rules.kt` (seek knob size, Fade sidebar sizes / fade stops / height) |
| Round 72 pure rules (tests) | `core/nuvioc/NuvioCRound72Rules.kt` (Search layouts, Fade highlight, profile ramp) |
| Round 70 pure rules (tests) | `core/nuvioc/NuvioCRound70Rules.kt` (reviews, panels, message spot, sync memory, where to watch, shorts, poster stacks, re-releases) |
| Search (from upstream PR #4981, our own code since round 72) | `ui/screens/search/SearchScreen.kt`, `SearchResultsContent.kt` (Modern and Default results; Default = `ClassicSearchResults`), `SearchViewModel.kt` + `SearchViewModelDiscoverModern.kt` (enrichment, hero, trailers), `SearchModernSupport.kt`; setting in `LayoutHomeSettings.kt` / `LayoutPreferenceDataStore.kt`; Discover still `DiscoverScreen.kt` + `SearchDiscoverSection.kt` (pre-PR) |
| Where to watch (details) | `ui/screens/detail/NuvioCDetailInfo.kt` (TMDB `watch/providers`, `watchProviders()`), line in `NuvioCDetailExtras.kt` (`WhereToWatchLine`) |
| Player message spot, sync memory | `player/NuvioCMessageSpot.kt`, `player/NuvioCSyncMemory.kt` (hooks in `PlayerRuntimeControllerAutomaticSubtitleSync.kt`, `PlayerRuntimeController.kt`) |
| Home rows, hero, Featured | `ui/screens/home/` (`ModernHome*`, `ClassicHomeContent.kt`, `NuvioCHome*`, `NuvioCHero*`), `ui/components/HeroCarousel.kt` |
| Card sizes, posters | `ui/components/NuvioCCardSize.kt`, `ContentCard.kt`, `PosterCardDefaults.kt` |
| Details page | `ui/screens/detail/MetaDetailsScreen.kt`, `HeroSection.kt`, `NuvioCDetail*.kt` (opening placeholder / fade: `NuvioCDetailOpen.kt`) |
| Series ratings graph (layer over details) | `ui/screens/detail/NuvioCSeriesGraph.kt`, hero button in `HeroSection.kt`, data `data/repository/ImdbEpisodeRatingsRepository.kt`, Mine in `data/nuvioc/NuvioCRatingService.kt` |
| Add-ons page Service health (round 67; round 68 hold, check order) | `core/nuvioc/health/` (rules incl. `holdLeft` / `move` / `toggle` / `usable`, own HTTP client, parsers, checker with `runNow(force)`, `usedServices()` and `NuvioCHealthCombine.combineChain`, per-profile sources), `ui/screens/addon/NuvioCHealth*.kt` (round 68 pages `NuvioCHealthScreen68.kt`, `NuvioCHealthSources68.kt`), hooks in `AddonManagerScreen.kt`; phone field in `core/server/AddonWebPage.kt` + `AddonConfigChangeSanitizer.kt` |
| Details quality badges, editions | `data/quality/` (parser incl. editions, plan, cache, Torrentio / QualiCache, `NuvioCEditionBlocklist.kt`), `ui/screens/detail/NuvioCQualityLine.kt`, digital gate `data/quality/NuvioCDigitalGate.kt` (round 67), logos `res/drawable/nuvio_c_logo_*.xml` (OSD reuses them) |
| Background trailers | `ui/components/BackgroundTrailerLayer.kt`, `NuvioCTrailer*.kt`, `core/player/BackgroundTrailerController.kt`, `data/trailer/` |
| Ratings dialog / sync to trackers | `data/nuvioc/NuvioCRatingService.kt`, `core/tracking/TrackingRatings.kt` |
| Calendar / Upcoming row | `core/calendar/`, `ui/screens/calendar/` (List rows / side card `CalendarScreen.kt`, round 68 sizes and focus room `NuvioCCalendarRound68.kt`, Month cell posters and round 78 motion `CalendarMonthView.kt`, art fallbacks `NuvioCCalendarFallback78.kt`), `ui/screens/home/HomeComingUp.kt` |
| Extended calendar, Coming Soon filters (round 78) | rules `core/calendar/NuvioCCalendar78.kt`, Coming Soon client `core/calendar/NuvioCTmdbSoonCalendar.kt` (levels, Trakt anticipated), gate in `CalendarRefresher.kt`, settings `ui/screens/settings/NuvioCCalendarSettings78.kt` + `CalendarSettingsSection.kt` |
| Cast page / filmography | `ui/screens/cast/`, `core/tmdb/NuvioCFilmography.kt` |
| Collections (folder pages, title info order) | `ui/screens/collection/FolderDetailViewModel.kt` (`onItemFocused`), `NuvioCFolderMetaOrder.kt` (round 67) |
| Explore (round 85, Roulette's slot) | screens `ui/screens/explore/` (`NuvioCExploreScreen.kt` start / spin / result, `NuvioCExploreGrid.kt` See all, `NuvioCExploreDialogs.kt` rows / Saved / search / Recent spins, `NuvioCExplorePanels.kt` Genres panel, range popup, full-screen All filters (round 86), `NuvioCExploreControls.kt` row shell, chips, menu, `NuvioCExploreLabels.kt` lists and values; icon `ui/components/NuvioCExploreIcon.kt`), data `data/nuvioc/NuvioCExploreQuery.kt` (filters -> TMDB), `NuvioCExploreRepository.kt`, `NuvioCExplorePrefs.kt` (per profile, migration), `NuvioCExploreRules.kt`; settings `ui/screens/settings/NuvioCExploreSettings.kt` |
| Episode shuffle (random episode; round 87 kept pick) | official `domain/model/EpisodeShuffle.kt` + `RandomEpisodePicker`, store `data/local/EpisodeShuffleStore.kt` (per profile, `nuvioc_pick:` keys), kept pick `domain/model/NuvioCShufflePick.kt`, Home `ui/screens/home/HomeEpisodeShuffle.kt`, details `DetailEpisodeShuffle.kt`, selector `EpisodeShuffleDialog.kt` / `EpisodeShufflePreview.kt`, player next `core/player/EpisodeShufflePlayback.kt` |
| Held keys stopping at edges | `ui/components/NuvioCHoldStops.kt` (`nuvioCHoldStop`, `nuvioCHoldStops`) |
| Activity page (round 84) | `ui/screens/activity/` (screen reuses Calendar List pieces), `data/nuvioc/NuvioCActivityRepository.kt` (Trakt months cache, other sources, TMDB stills), `NuvioCActivityStore.kt` (sidebar / hidden prefs, play log), rules `core/nuvioc/NuvioCActivityRules.kt`, APIs `data/remote/api/NuvioCActivityApis.kt`, DI `core/di/NuvioCActivityModule.kt` |
| Taste page | `ui/screens/taste/`, `data/nuvioc/NuvioCTaste*.kt`; card pages `NuvioCTastePages65.kt` + `data/nuvioc/NuvioCTasteCards.kt` |
| Profile screen | `ui/screens/profile/` (`NuvioCProfile*.kt`; shade stops in `NuvioCProfileLayout.kt`, round 73 `nuvioCProfileShadeStops73`), `ui/components/NuvioCProfileBg.kt` |
| Details opening speed (traces) | `ui/screens/detail/NuvioCDetailOpen.kt`, `MetaDetailsViewModel.kt` (`nuvioCDeferGate`), `data/mdblist/MdbListUserRatings.kt` (official projection) |
| Details episodes row (round 74: official beta.5 row + fork guards) | `MetaDetailsScreen.kt` item `episodes` (`nuvioCRow`, `EPISODE_ROW_V74`; round 75 per-row requester maps `EPISODE_REQUESTERS_PER_ROW_75`), `EpisodesSection.kt` (`onSeasonEdgeReached`, `isInteractive`) |
| Modern Subtitles rows / sync footer (round 74) | `player/NuvioCSubRows74.kt`, `SubtitleSelectionOverlay.kt` (`nuvioCRows74`, `displayOptions`, `lazyOfRow`), sync source `NuvioCSyncBy` in `PlayerRuntimeControllerNuvioCAudioSync.kt` |
| Startup / splash / jank | `MainActivity.kt`, `core/nuvioc/NuvioCStartup*.kt`, `ui/components/StartupSplashScreen.kt`, `NuvioCOpening.kt`, `core/NuvioCPerf.kt` |
| Sidebar | `ui/components/SidebarNavigation.kt`, `NuvioCSidebarSettle.kt`, `src/ModernSidebarBlurPanel.kt`; round 69 Fade style `src/NuvioCFadeSidebar.kt` (drawn inside `MainActivity.ModernSidebarScaffold`, which keeps the keys and focus) + choice `ui/components/NuvioCSidebarStyle.kt`, sizes and fade `core/nuvioc/NuvioCRound83Rules.kt` (round 83); Modern is official's (`nuvioCOfficial` / `NuvioCModernTweaks73` in `MainActivity.kt`; the round 70 Compact rail was removed in round 83) |
| Settings UI for a fork option | `ui/screens/settings/NuvioC*Settings.kt`, then the matching `Layout*Settings.kt` / `Playback*Settings.kt` |
| Fork prefs storage | `core/nuvioc/NuvioCPrefs.kt`, `NuvioCCloudSettings.kt` (fork toggles: per-profile copy on the TV, synced per profile), `NuvioCActiveProfile.kt` |
| Trakt / Simkl / MDBList | `data/repository/Trakt*.kt`, `data/simkl/`, `data/mdblist/`, `core/tracking/` |
| API keys (TVDB, OMDb, TMDB) | `core/nuvioc/NuvioCApiKeys.kt`, `ui/screens/settings/NuvioCApiKeySettings.kt`, `app/build.gradle.kts` |
| Fonts | `ui/theme/Type.kt`, `res/font/nuvio_c_*`, `player/NuvioCSubtitleFont.kt` |
| In-app updater | `app/src/full/java/com/nuvio/tv/updater/`, `src/updater/`, `ui/screens/settings/` (update section) |
| Build robot / releases | `.github/workflows/nuvio-c.yml` |
| Merging a new official release | `docs/FORK_CHANGES.md` (hotspot files), then `git diff <old-tag> <new-tag> --stat` |

**Hotspots** (official files with the most fork lines; round 78's beta.6 merge conflicted in 20 files: MainActivity (Calendar menu), the official Calendar and premieres files, the Trakt progress service (removed upstream), `MetaDetailsScreen.kt`, `ModernHomeHero.kt`, `Synopsis.kt`, `SearchScreen.kt`; round 74's beta.5 merge conflicted in 32 files, the hardest `MetaDetailsScreen.kt` (episodes row) and the Calendar files, check these first after any upstream merge): `PlayerScreen.kt` (~1,750), `SubtitleSelectionOverlay.kt` (~580), `MainActivity.kt` (~440), `HeroSection.kt`, `ProfileSelectionScreen.kt`, `MetaDetailsScreen.kt` (~270 each), `AudioSelectionOverlay.kt` (~200).

## 10. Keeping this file true

Update it in the same commit as any change that adds, moves or removes a folder, screen, entry point, build step or convention. Bump "Last verified against" at the end of every build session, then run `python3 scripts/check-docs.py` (fails on dead paths, unknown switches, a wrong "Switched off" list or a doc over its line limit).
