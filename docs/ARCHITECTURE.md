# Nuvio C architecture map

Read this first every session: it says where things are, so you open only the files a task needs.
Fork-specific behaviour (what each tweak does, its switch, its screen) lives in `docs/FORK_CHANGES.md`.
Current state, last build and open issues live in `docs/STATUS.md`.

Last verified against: branch `nuvio-c` (rounds 114 to 131, on official `1.2.0-beta.11`), 2026-12-29.

## 1. What this is

- Nuvio C = savantguarded's fork of official NuvioTV (Android TV app, `NuvioMedia/NuvioTV`). Repo `savantguarded/NuvioC` (renamed from NuvioTV 2026-12-10; GitHub redirects the old name).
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
| Native | `app/src/main/cpp/` (Dolby Vision bridge), `DV7/libdovi/` prebuilt libs, `ffmpeg-decoder-downmix/` module, `native/seekthumbs/` (Rust, seek thumbnails; built library in `app/src/main/jniLibs/`, rebuild with the script there) |
| Build | AGP 8.13, Gradle Kotlin DSL, versions in `gradle/libs.versions.toml`, SDK compile/target 36, min 24 |

Gradle modules (`settings.gradle.kts`): `:app`, `:baselineprofile`, `:ffmpeg-decoder-downmix`, `:sidebar-renderer` (fork: Prism sidebar GPU blur).
Flavors: `full` (sideload, what Nuvio C ships) and `playstore` (unused by the fork). Code under `app/src/full/` and `app/src/playstore/` is flavor-only.

## 3. Folder map

Root (skip anything marked "ignore"):

| Path | What |
|---|---|
| `app/` | The whole app. Almost every task lives here. |
| `app/src/main/java/com/nuvio/tv/` | Source root (about 1,500 Kotlin files). Called `src/` below. |
| `app/src/test/java/` | JVM unit tests (about 720 files, 107 are `NuvioC*Test`). |
| `app/src/full/java/com/nuvio/tv/updater/` | In-app updater (fork: `NuvioCUpdateBuild.kt`, `NuvioCUpdatedReceiver.kt`). |
| `app/src/main/res/`, `app/src/main/assets/` | Resources. Fork files are prefixed `nuvio_c_` (icons, fonts, `assets/nuvio_c_subfonts/`). |
| `app/libs/` | Prebuilt AARs (Media3, libass, QuickJS, Nuvio engine). Ignore unless changing a decoder. |
| `.github/workflows/nuvio-c.yml` | The Nuvio C build robot. See section 7. |
| `docs/` | These docs, approved plans not yet built, plus upstream's `essential-mode.md`, `USENET_SORTING.md`, `architecture/`. Root `*.md` other than README are upstream's; leave them for clean merges. |
| `DV7/`, `org/`, `baselineprofile/`, `.idea/`, `.kotlin/` | Ignore: native/vendored/tooling. |

Inside `src/`:

| Path | What |
|---|---|
| `MainActivity.kt` | App start, splash, profile gate, keys, hosts `NuvioNavHost`. 2,900 lines, heavily forked. |
| `NuvioApplication.kt` | Application class, Hilt entry. |
| `NuvioCFeatures.kt` | **All fork switches** (`const val X = true/false`), grouped by round. |
| `ui/navigation/Screen.kt` | Every route (Home, Detail, Stream, Player, Calendar, Explore, Activity, Taste, Settings, ServiceHealth…). |
| `ui/navigation/NuvioNavHost.kt` | Route to screen wiring. |
| `ui/screens/<feature>/` | One folder per screen: `home`, `detail`, `stream`, `player`, `calendar`, `cast`, `library`, `profile`, `search`, `settings`, `collection`, `explore`, `taste`, `activity`, `ambient`, `party`, `account`, `addon`, `plugin`, `tmdb`. |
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
Details then `ui/screens/stream/StreamScreen.kt` (`StreamRepositoryImpl` asks add-ons, debrid in `core/debrid/`) then `Screen.Player` then `PlayerViewModel`/`PlayerRuntimeController` picks ExoPlayer or mpv (`NuvioMpvSurfaceView.kt`). OSD drawn in `PlayerScreen.kt` plus fork `NuvioCOsd*.kt`. Watch Party panel and top pill: `ui/screens/party/PartyPanel.kt` (Modern look in `NuvioCParty89.kt`). Progress and scrobbles go to `core/tracking/` providers.

**Tracking / sync**
`core/tracking/Tracking*Provider.kt` abstract Trakt (`data/repository/Trakt*`), Simkl (`data/simkl/`), MDBList (`data/mdblist/`). Nuvio account sync (library, progress, fork settings, profiles) in `core/sync/*SyncService.kt` over Supabase (`data/remote/supabase/`). Profiles: `core/profile/ProfileManager.kt`; per-profile stores are profile-scoped.

**Calendar / Upcoming**
Ours, not official's: official's Calendar screens, repository and sync were left out at every merge (only `domain/model/CalendarModels.kt` stays, unused). `core/calendar/` (refresh, merge, reminders, TVDB / TVMaze / MDBList / TMDB sources) feeds `ui/screens/calendar/` and Home's Upcoming row (`ui/screens/home/HomeComingUp.kt`); official's premieres in Continue Watching read our Calendar (`NuvioCPremieres78.kt`). Trakt watched / dropped shows come from official's snapshot engine (`TraktSnapshotProjection.kt`).

**Fork-only screens**
Explore `ui/screens/explore/` + `data/nuvioc/NuvioCExplore*.kt`; Taste `ui/screens/taste/` + `data/nuvioc/NuvioCTaste*.kt`; Activity `ui/screens/activity/`; Concierge `ui/screens/concierge/` (Home's `ModernHomeContent` with its own rows). Sidebar pages keep their view model between visits; to reset one on a fresh sidebar entry, set a one-shot mark the screen reads when shown (Explore's `NuvioCExploreVisit`).

## 7. Build, run, test

**Releases (CI, `nuvio-c.yml`, manual runs only)**
1. Picks the official release with the highest version (betas included), replays the `nuvio-c` diff onto it as a core patch plus optional trailer / IMDb / filmography patches (`TRAILER_PATHS`, `IMDB_PATHS`, `FILMOGRAPHY_PATHS`); a conflicting optional patch is dropped, not the build.
2. Applies branding (`com.nuvio.tv.c`, updater, `armeabi-v7a`) and the `NUVIO_C_OFF` list, appends the official Dolby Vision converter keys (DOVI keys, prebuilt `DV7/libdovi`) to `local.properties` unless the secret sets them, builds `:app:assembleFullRelease`, publishes `<official>+nuvioc`.
3. A **Tests** job (`NuvioC*`, `Calendar*`, `Search*`, `scripts/check-docs.py`) must pass before publishing. An issue opens if upstream edited `OSD_FILES`.

Start: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (optional `-f release=<tag>` pins the base). Sessions do not compile locally: push, run, `gh run watch`, `gh run view --log-failed` on failure.

**Local compile (fallback only, ~40 min on the session's 2 cores; only when a CI log can't explain a failure)**: SDK `platforms;android-36` + `build-tools;36.0.0` in `/home/claude/android-sdk`, dummy `TRAKT_CLIENT_ID` / `TRAKT_CLIENT_SECRET`, then `./gradlew :app:compileFullDebugKotlin --no-daemon -q --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process "-Dorg.gradle.jvmargs=-Xmx4g -XX:+UseSerialGC"`. Maven Central 429s: point repo.maven.apache.org at Google's mirror with a Gradle init script.

**TV checks**: adb from the owner's PC folder `nuvio-debug`, TV `<TV LAN address>:5555`, `adb connect` on every call. Run perfetto on the TV with `--background` (a killed client loses the trace); map obfuscated res names with `aapt2 dump resources` on the APK.
**Installing over adb**: always `adb install-multiple -r <apk> <same-name>.dm` with the release's `-api31.dm` (renamed to match the APK), then `cmd package compile -m speed-profile -f com.nuvio.tv.c`. A bare `adb install` drops the baseline profile (details opened in ~1.4 s vs ~0.3 s, 2026-11-22). The in-app updater already sends the .dm.

## 8. Conventions

- **Switches**: every tweak reads a `NuvioCFeatures` constant. `false` = official behaviour. New work goes in a new `// ---- Round N ----` block. Switches set to `false` are reverted tweaks whose code is still present.
- **Markers**: fork edits inside official files carry a `// [fork]` comment (about 2,400 of them). New fork files are named `NuvioC*.kt`; fork resources `nuvio_c_*`; fork UI text in `app/src/main/res/values/strings_nuvio_c.xml`.
- **Keep official files lean**: put fork logic in a `NuvioC*` file and call it from the official file with a small hook. Fewer edited lines = easier upstream merges.
- **Commits**: `Nuvio C: <what>` or `Nuvio C round N: <what>`; upstream merges as `Merge official <tag> into Nuvio C`. One commit per item where possible.
- **Git**: upstream's `.gitignore` ignores `docs/` and `scripts/*`, so new files there need `git add -f`.
- **Function size**: Android never compiles a function over 10,000 instructions (it then runs in slow mode on every device). Wrap parts of a large screen in `NuvioCPart118 { }` and large `remember` bodies in `nuvioCMade118 { }` (`ui/util/NuvioCPart118.kt`); the build's "Function sizes" step (`scripts/nuvio-c-dex-sizes.py`) lists them.
- **Tests**: fork tests are `NuvioC*Test.kt` mirroring the source package.
- **Per profile**: anything personal (Taste, ratings, Explore filters and spins) must be keyed by profile and work for Nuvio-Sync-only profiles.
- **Never**: touch decoder selection for fork features; change official sync payloads; ship partial builds of an approved round.

## 9. Where to look first

Paths are under `src/` unless they start with `app/` or `.github/`.

| Task | Open first |
|---|---|
| Player controls (OSD), badges, buttons | `ui/screens/player/NuvioCOsd*.kt`, `PlayerScreen.kt` (`PlayerControlsOverlay`) |
| Modern player panels | `player/NuvioCPanels70.kt`, `SubtitleSelectionOverlay.kt`, `NuvioCOsdCast.kt`, `NuvioCOsdAbout.kt`, `ui/screens/party/NuvioCParty89.kt` |
| Subtitles | `player/NuvioCSubtitle*.kt`, `NuvioCSdh.kt`, `NuvioCSubRows74.kt`, `PlayerRuntimeControllerTracks.kt`, mpv styling `NuvioMpvSurfaceView.kt` |
| Subtitle sync | `player/autosync/`, `player/audiosync/`, `NuvioCSyncPanelB7.kt`, `NuvioCSyncMemory.kt`, `PlayerRuntimeControllerAutomaticSubtitleSync.kt` |
| Audio, passthrough, night mode | `player/NuvioCPassthrough.kt`, `NuvioCNightMode.kt`, `AudioSelectionOverlay.kt` |
| HDR / Dolby Vision dim | `player/NuvioCHdrDim.kt`, `NuvioCDecodedColor.kt`, `NuvioCSpsColor.kt` |
| Next episode ready early, its loading page | `player/NuvioCNextUp76.kt`, `player/NuvioCNext121.kt`, hooks in `PlayerRuntimeControllerStreams.kt` |
| First seconds: retry, skipped source, calm start | `ui/screens/player/NuvioCStart116.kt`, rules `core/nuvioc/NuvioCRound116Rules.kt` |
| Queue in the player | panel `ui/screens/player/NuvioCQueuePanel120.kt`, tabs' sources `NuvioCQueueViewModel120.kt`, end of the film and the card `NuvioCQueueEnd120.kt`, kept per title and synced `data/nuvioc/NuvioCQueue.kt`, rules `core/nuvioc/NuvioCQueueRules.kt` (`NuvioCShelf`: one per title, found under any of its ids) |
| Skip times, auto skip | `data/repository/SkipIntroRepository.kt`, `data/nuvioc/NuvioCSkipSources113.kt`, `ui/screens/player/NuvioCSkip120.kt` |
| Seek thumbnails | drawing `ui/screens/player/NuvioCSeekThumbs115.kt`, keys while looking `NuvioCSeekLook117.kt`, worker `core/nuvioc/NuvioCSeekThumbs.kt`, kept on the TV `core/nuvioc/NuvioCSeekStore130.kt`, rules `core/nuvioc/NuvioCSeekThumbRules.kt`, `NuvioCRound130Rules.kt`, engine `native/seekthumbs/` |
| Playback start, sources | `PlayerRuntimeControllerStreams.kt`, `…Initialization.kt`, `StreamSourcesSidePanel.kt`, `ui/screens/stream/` |
| Stream info, HUD, message spot | `player/NuvioCStreamInfo121.kt` (panel), `NuvioCStatsPanel.kt` (numbers), `NuvioCPlayerInfo.kt`, `NuvioCMessageSpot.kt` |
| Home rows, hero | `ui/screens/home/` (`ModernHome*`, `ClassicHomeContent.kt`, `NuvioCHome*`), `ui/components/HeroCarousel.kt` |
| Featured carousel | `ui/screens/home/NuvioCHomeFeatured.kt`, `NuvioCFeaturedLastSet.kt`, rules `core/nuvioc/NuvioCRound88Rules.kt`, `NuvioCRound90Rules.kt`, `NuvioCRound91Rules.kt` |
| Card sizes, posters | `ui/components/NuvioCCardSize.kt`, `ContentCard.kt`, `PosterCardDefaults.kt` |
| Details hero look, shared with the carousel | `ui/screens/detail/NuvioCHero123.kt`, `HeroSection.kt`, `NuvioCQualityLine.kt`, `ui/screens/home/NuvioCFeatured123.kt`, rules `core/nuvioc/NuvioCRound123Rules.kt` |
| Details page, opening speed | `ui/screens/detail/MetaDetailsScreen.kt`, `HeroSection.kt`, `NuvioCDetail*.kt`, `NuvioCDetailOpen.kt`, `MetaDetailsViewModel.kt` |
| Details episodes row | `MetaDetailsScreen.kt` (`EPISODE_ROW_V74`), `EpisodesSection.kt` |
| Quality badges, editions | `data/quality/`, `ui/screens/detail/NuvioCQualityLine.kt`, logos `res/drawable/nuvio_c_logo_*.xml` |
| Award laurels, Where to watch | `ui/screens/detail/NuvioCLaurels.kt`, `core/nuvioc/NuvioCLaurelRules.kt`, `NuvioCDetailInfo.kt`, `NuvioCDetailExtras.kt` |
| Reviews | `ui/screens/detail/NuvioCReviews70.kt`, `NuvioCComments69.kt`, `data/nuvioc/NuvioCCommentSources.kt` |
| Series ratings graph, episode search | `ui/screens/detail/NuvioCSeriesGraph.kt`, `NuvioCEpisodeSearch113.kt`, rules `core/nuvioc/NuvioCRound113Rules.kt`, `data/repository/ImdbEpisodeRatingsRepository.kt` |
| Background trailers | `ui/components/BackgroundTrailerLayer.kt`, `NuvioCTrailer*.kt`, `core/player/BackgroundTrailerController.kt`, `data/trailer/` |
| Episode shuffle | `domain/model/NuvioCShufflePick.kt`, `data/local/EpisodeShuffleStore.kt`, `EpisodeShuffleDialog.kt`, `core/player/EpisodeShufflePlayback.kt` |
| Ratings to trackers | `data/nuvioc/NuvioCRatingService.kt`, `core/tracking/TrackingRatings.kt` |
| Search | `ui/screens/search/SearchScreen.kt`, `SearchResultsContent.kt`, `SearchViewModel.kt`, `SearchModernSupport.kt` |
| Explore | `ui/screens/explore/`, `data/nuvioc/NuvioCExplore*.kt`, settings `NuvioCExploreSettings.kt` |
| Calendar, Upcoming row | `core/calendar/`, `ui/screens/calendar/`, `ui/screens/home/HomeComingUp.kt`, settings `CalendarSettingsSection.kt`, `NuvioCCalendarSettings78.kt` |
| Activity | `ui/screens/activity/`, `data/nuvioc/NuvioCActivityRepository.kt`, `NuvioCActivityStore.kt` |
| Live TV, watching | player and Multiview `ui/screens/livetv/NuvioCLivePlayerScreen.kt` + `NuvioCLiveEngine.kt`, Stream info / clock `NuvioCLiveInfo129.kt`, reminders `NuvioCLiveReminders.kt`, OK on one `NuvioCLiveBell129.kt` |
| Live TV, page and data | page `ui/screens/livetv/NuvioCLiveScreen.kt`, looks `NuvioCLiveLook119.kt`, top line `NuvioCLiveHead132.kt`, Sports (own route) `NuvioCLiveMatch131.kt`, highlight rules `core/nuvioc/live/NuvioCLiveNav.kt` (one focus holder per page), names / retries `NuvioCLiveRules.kt`, readers `NuvioCLiveParsers.kt`, storage `data/nuvioc/live/NuvioCLiveDb.kt`, updates `NuvioCLiveRepo.kt`, games `NuvioCLiveSports.kt`, setup page `core/server/NuvioCLiveSetupServer.kt`; text in the Kotlin files |
| Concierge | page `ui/screens/concierge/NuvioCConciergePage112.kt`, its rows and doors `data/nuvioc/NuvioCConciergeLines.kt`, all its wording `core/nuvioc/NuvioCConciergeWords112.kt`, Home bar `ui/screens/home/NuvioCConciergeHome109.kt`, choosing `core/nuvioc/NuvioCConciergeEngine.kt` (pure) and `NuvioCConciergeThemes.kt`, daily subjects `NuvioCConciergeRows119.kt`, how a row is mixed `NuvioCConciergeRows124.kt`, data `data/nuvioc/NuvioCConcierge.kt` (`Shelf` = one side's rows being made, `ahead` / `adopt` = tomorrow's page), settings `NuvioCConciergeSettings.kt` |
| Where focus goes when the sidebar closes | `ui/components/NuvioCReturn125.kt` (the focused node at opening), hooks in `NuvioCPrismScaffold.kt` and `MainActivity.kt` |
| Settings page (round 131) | which row is on which page `ui/screens/settings/NuvioCSettingsMap131.kt`, row titles `NuvioCSettingsTitles131.kt`, the page itself `NuvioCSettingsGroup131.kt`, how a section shows only some rows `NuvioCSettingsPick131.kt`, panels `NuvioCSettingsPanels132.kt`. Wording: `scripts/nuvio-c-settings-words.txt`, then `scripts/nuvio-c-wording.py`. After an official merge run `scripts/nuvio-c-settings.py` (rows with no page); new rows go in `NEW` |
| Pop-ups, reorder lists | `ui/components/NuvioCWindow131.kt` (`WindowButton131`, `ReorderRow131`), frame `ui/components/NuvioDialog.kt` |
| Sidebar settings | `ui/screens/settings/NuvioCSidebarSettings124.kt`, page names and rules `NuvioCPageOrder122.kt`, `ui/components/NuvioCInsightsMenu124.kt` |
| Insights (Taste in the code) | `ui/screens/taste/`, `data/nuvioc/NuvioCTaste*.kt` |
| Focus ring on Home rows (Fixed / Gliding) | `ui/components/LightweightCard.kt`, `ui/components/NuvioCFocusGlide106.kt`, row scroll in `ui/screens/home/ModernHomeRows.kt`; other rows and grids: `NuvioCGlideRow107` / `NuvioCGlideGrid107` in the same file |
| Your ratings, all services together | `data/nuvioc/NuvioCRatingService.kt` (`allRated`), merge rules in `core/nuvioc/NuvioCRound107Rules.kt` |
| Loading screen | `ui/screens/player/NuvioCLoadingLeft106.kt` (picture, logo), `ui/screens/player/NuvioCOsd122.kt` (file name), hook in `NuvioCLoadingInfo.kt` |
| Tabs of the player's panels | `ui/screens/player/NuvioCOsdAbout.kt` (Info), `NuvioCQueuePanel120.kt`, `EpisodesSidePanel.kt` (seasons), `StreamComponents.kt` (sources), list fades `NuvioCPanels70.kt`, rules `core/nuvioc/NuvioCRound122Rules.kt` |
| Sidebar's page order | `ui/components/NuvioCSidebarOrder122.kt`, `ui/screens/settings/NuvioCPageOrder122.kt` |
| Late fade-ins on Details | `ui/components/NuvioCFade122.kt` |
| Library bar, add-to-lists panel | `ui/screens/library/NuvioCLibraryBar95.kt`, `ui/components/posteroptions/NuvioCListPicker95.kt` |
| Collections, Cast | `ui/screens/collection/FolderDetailViewModel.kt`, `ui/screens/cast/`, `core/tmdb/NuvioCFilmography.kt` |
| Service health | `core/nuvioc/health/`, `ui/screens/addon/NuvioCHealth*.kt`, `AddonManagerScreen.kt` |
| Details data that arrives late | add it to `ui/screens/detail/NuvioCLate119.kt` and read it inside the row, never as a parameter of `MetaDetailsContent` |
| Boxes that hold a place | `ui/components/NuvioCWaitBox119.kt` (one light per `NuvioCWaitGroup119`) |
| Details rows that arrive late | `core/nuvioc/NuvioCStill112.kt` (when they may load and draw), `ui/screens/detail/NuvioCLateRow112.kt` |
| Skip times | `data/repository/SkipIntroRepository.kt`, `data/nuvioc/NuvioCSkipSources113.kt`, settings `NuvioCSkipSourcesSettings113.kt` |
| Short messages | `ui/components/NuvioCMessage112.kt` (use it, not `Toast.makeText`) |
| Profile screen, weather | `ui/screens/profile/NuvioCProfile*.kt`, `ui/components/NuvioCProfileBg.kt`, `core/nuvioc/NuvioCWeather90.kt`, `NuvioCZoneSuggest90.kt` |
| Start-up, splash | `MainActivity.kt`, `core/nuvioc/NuvioCStartup*.kt`, `ui/components/StartupSplashScreen.kt`, `NuvioCOpening.kt`, `core/NuvioCPerf.kt` |
| Sidebar | `ui/components/SidebarNavigation.kt`, `src/NuvioCFadeSidebar.kt`, `ui/components/NuvioCSidebarStyle.kt`, `src/ModernSidebarBlurPanel.kt`; Prism: `src/NuvioCPrismScaffold.kt` (morph, keys), `src/NuvioCPrismPanel.kt` (look, picker), `src/NuvioCPrismProfiles.kt` (switch, PIN, Add Profile), `sidebar-renderer/` |
| Held keys stopping at edges | `ui/components/NuvioCHoldStops.kt` |
| Fork settings, prefs | `ui/screens/settings/NuvioC*Settings.kt`, `core/nuvioc/NuvioCPrefs.kt`, `NuvioCCloudSettings.kt`, `NuvioCActiveProfile.kt` |
| Trakt / Simkl / MDBList, API keys | `data/repository/Trakt*.kt`, `data/simkl/`, `data/mdblist/`, `core/nuvioc/NuvioCApiKeys.kt` |
| Fonts | `ui/theme/Type.kt`, `res/font/nuvio_c_*`, `player/NuvioCSubtitleFont.kt` |
| Updater, build robot | `app/src/full/java/com/nuvio/tv/updater/`, `.github/workflows/nuvio-c.yml` |
| Pure rules with tests | `core/nuvioc/NuvioCRound*Rules.kt`, tests `NuvioCRound*Test` |
| Merging an official release | `docs/FORK_CHANGES.md`, hotspots below, `git diff <old-tag> <new-tag> --stat` |

**Hotspots** (official files with the most fork lines; check these first after an upstream merge): `PlayerScreen.kt` (~1,750), `SubtitleSelectionOverlay.kt` (~580), `MainActivity.kt` (~440), `HeroSection.kt`, `ProfileSelectionScreen.kt`, `MetaDetailsScreen.kt` (~270 each), `AudioSelectionOverlay.kt` (~200). Past merges also conflicted in the official Calendar files, `ModernHomeHero.kt`, `Synopsis.kt`, `SearchScreen.kt`.

## 10. Keeping this file true

Update it in the same commit as any change that adds, moves or removes a folder, screen, entry point, build step or convention. Bump "Last verified against" at the end of every build session, then run `python3 scripts/check-docs.py` (fails on dead paths, unknown switches, a wrong "Switched off" list, or a doc over its line, line-length or size limit). Describe the code as it is; no round-by-round history.
