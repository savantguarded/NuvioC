# Nuvio C fork changes

What Nuvio C does differently from official NuvioTV, by area, as it stands now. One short bullet per feature: what you see, switch family, main files.
Per-switch detail lives in the one-line comments in `app/src/main/java/com/nuvio/tv/NuvioCFeatures.kt` (grouped by round). History: git log. Paths are relative to `app/src/main/java/com/nuvio/tv/` unless they start with `app/`, `.github/` or `scripts/`.

Base: official `1.2.0-beta.10` (merged 2026-12-24). Ours kept: episode row, Calendar, Library layout, player look. Our Calendar and details hero stay (`*_B7` switches). 909 switches, 0 off. Check: `git diff --stat 1.2.0-beta.10 HEAD`.

## Build and distribution
- App "Nuvio C", package `com.nuvio.tv.c`, `armeabi-v7a` only, beside official. Branding: CI (`.github/workflows/nuvio-c.yml`).
- CI turns on the official Dolby Vision converter (libdovi, DOVI keys). The OSD badge counts it only on a DV or PQ track.
- CI runs by hand only, replays the fork onto the highest official release; optional patches (trailer, IMDb backup, filmography) drop alone on conflict. Tests job must pass before publishing.
- In-app updater points at this repo (`app/src/full/java/com/nuvio/tv/updater/NuvioCUpdate*.kt`, `UPDATE_REOPEN`). English-only APK, no crash reports or launcher channels, fork baseline profile `app/src/main/baselineProfiles/nuvio-c.txt`.

## Player controls (OSD)
- Two styles (`OSD_CLEAN`): Default (official row plus tweaks) and Modern (code says "Clean"): text pills left, centred playback, icon pill right, More sheet with a Sound section (`MORE_SOUND`). Files `ui/screens/player/NuvioCOsd*.kt`, `NuvioCCleanLayout.kt`.
- Clearlogo top-left, quality badges (details order, Dolby / DTS logos), focused-button labels, Start over / Previous episode, 8 s timeout, flat seek bar, Skip Intro above the bar (`PLAY_COMPACT_99`). Button order editor for both styles (`ui/screens/settings/NuvioCButtonsEditor69.kt`).
- Modern panels (Subtitles, Audio, Sources, Episodes, Chapters, More, Details, Watch Party, Delay): one card look, 12 dp tiles, one 320 dp frame on the seek bar line, accent ring (`PANEL_*`, `OSD_PANELS_*`, `player/NuvioCPanels70.kt`).
- Queue (`QUEUE_120`): made in the player, kept with that title per profile, synced; plays at its end, before recommendations or the next episode. Rows: Up next, Episodes or Collection, Like this, Library, Search; episodes too, also a held one (`QUEUE_EPISODE_121`, `player/NuvioCQueue*120.kt`); waiting rows, a count on its button (`QUEUE_WAIT_122`, `QUEUE_COUNT_122`).
- Panel tabs: open as the highlight reaches them, Left / Right in a list go to the next one, Back closes; lists fade out below them (`PANEL_TABS_122`).
- Modern controls 16 dp from the screen's foot, names 9 sp (`CONTROLS_LOWER_120`).
- Info panel: About / Cast / Crew (`OSD_ABOUT*`, `KNOWN_FIVE_116`, `NuvioCOsdCast.kt`, `NuvioCOsdAbout.kt`). Skip button with its own ring (`SKIP_BUTTON_122`).
- Start: a failing first source is opened twice, a skip is one line on the loading page (`SOURCE_RETRY_116`, `SOURCE_SKIPPED_120`); subtitle matching waits for 15 s loaded (`START_CALM_116`, `player/NuvioCStart116.kt`).
- Holding Left / Right shows pictures: OK plays, Back returns (`SEEK_THUMBS_115`, `SEEK_OK_117`, `SEEK_FAST_118`, `player/NuvioCSeekThumbs115.kt`, `native/seekthumbs/`).
- Up and Down change chapter meanwhile (`SEEK_CHAPTERS_119`); three pictures ahead (`SEEK_STOCK_119`).
- Watch Party: panel in the card look and a top pill with up to two full names (+N) (`PARTY_*`, `ui/screens/party/NuvioCParty89.kt`).
- Stream info: one panel, every number, no settings (`STREAM_INFO_121`, `player/NuvioCStreamInfo121.kt`, `NuvioCStatsPanel.kt`). Messages top-centre (`player/NuvioCMessageSpot.kt`).

## Subtitles
- Lift above the controls, fork fonts, SDH preference, outline width, plain language names, HDR dim; built on official's mpv styling (`SUB_*`, `SUBTITLE_*`, `player/NuvioCSubtitle*.kt`).
- Modern Subtitles panel: one list with headings, two-line rows, sync footer naming what it synced to (`player/NuvioCSubRows74.kt`). Official Sync panel drawn in our look, opened with OK on the ticked subtitle (`ui/screens/player/NuvioCSyncPanelB7.kt`); hold OK on CC toggles subtitles.
- Sync results remembered per profile, title and file (add-on subtitles on ExoPlayer), restored lightly once the player is ready; Sync to audio replaces the saved one (`SYNC_*`, `player/NuvioCSyncMemory.kt`).
- Settings page in four groups (Choosing, Sync, Look, Advanced); Default source Built-in / Add-on per profile: the built-in one shows until the add-on is ready (`SUB_SETTINGS_105`, `SUB_SOURCE_105`, `ui/screens/settings/NuvioCSubtitleSettings105.kt`).
- Add-on subtitle by default: the built-in one stays on screen until it is loaded and synced, for good if it doesn't fit (`SUB_HOLD_106`, `player/NuvioCSubHold106.kt`; ExoPlayer only).

## Audio and HDR
- Per-format passthrough switches per profile (off = decoded to PCM), night mode with schedule (`PASSTHROUGH_*`, `NIGHT_*`, `player/NuvioCPassthrough.kt`, `NuvioCNightMode.kt`).
- 60% dim of subtitles and controls during HDR / HLG / DV, detected read-only (`HDR_*`, `player/NuvioCHdrDim.kt`).

## Loading, pause, playback flow
- Loading screen: breathing logo, and the file name fading in along the bottom (`LOADING_FILE_122`, `player/NuvioCLoadingLeft106.kt`, `NuvioCOsd122.kt`). Pause screen after 8 s, dark shade, accent progress line (`PAUSE_*`, `player/NuvioCPauseScreen.kt`).
- Next goes straight to the next episode's loading page (`NEXT_FADE_121`, `player/NuvioCNext121.kt`), no countdown, last-played stream marked and jumped to (`ui/components/NuvioCStreamMarkTab80.kt`), next episode's sources searched and unlocked ~1 min into playback (`NEXT_*`, `player/NuvioCNextUp76.kt`).
- Parental guide: 10 s in severity colours on a soft corner shade, hidden while the controls are open, waits 5 s on HDR for the TV's badge (`PARENTAL_*`, `player/NuvioCParentalGuide105.kt`).
- Skip times from five sources in your order, two that agree win; asked again once the length is known, landing on the part's end (`SKIP_SOURCES_113`, `SKIP_SURE_120`, `data/nuvioc/NuvioCSkipSources113.kt`). Auto skip intro in the player stays with the title (`AUTO_SKIP_KEPT_120`).

## Details page
- Hero (`DETAILS_HERO_123`, `ui/screens/detail/NuvioCHero123.kt`, buttons in `HeroSection.kt`): logo, tagline, facts and badges on one line, genre pills, 4-line synopsis, then 36 dp buttons with the ratings on their right. On = solid icon on an accent tint; the name says the state. A small arrow while Play is focused, a soft fade at the foot (`DETAILS_ARROW_123`, `DETAILS_FOOT_FADE_123`).
- Smaller row, season and episode titles (`DETAILS_ROWS_TEXT_123`). Hold Play says where it resumes (`HOLD_PLAY_120`).
- Quality badges: from one real release (Torrentio, QualiCache fallback), editions, NOT YET ON DIGITAL gate, cached on the TV (`QUALITY_*`, `EDITIONS_*`, `data/quality/`, `ui/screens/detail/NuvioCQualityLine.kt`).
- Late data redraws only its own row (`DETAILS_PARTS_119`, `ui/screens/detail/NuvioCLate119.kt`); Information and late rows hold their height with a moving light (`INFO_WAIT_119`, `LATE_ROWS_119`, `WAIT_SHIMMER_119`), then fade in once (`DETAILS_FADE_122`). Diagnostics: Last details page (`DETAILS_TRACE_119`).
- Award laurels top right (up to 3 wins, from Wikidata), Information as three tiles: facts, service logos, every award (`INFO_TILES_110`, `DETAIL_LAURELS`, `ui/screens/detail/NuvioCLaurels.kt`, `NuvioCDetailInfo.kt`, `NuvioCDetailExtras.kt`).
- Rows: Cast, Collection, Ratings, More like this (Trakt topped up from TMDB), Reviews (Trakt + IMDb + TMDB, `REVIEWS_*`, `ui/screens/detail/NuvioCReviews70.kt`); ratings graph page with episode search (`GRAPH_OK_MENU`, `EPISODE_SEARCH_113`, `ui/screens/detail/NuvioCSeriesGraph.kt`, `NuvioCEpisodeSearch113.kt`).
- Late rows start one by one, only while the page stands still, in room kept for them (`DETAIL_STILL_112`, `core/nuvioc/NuvioCStill112.kt`, `ui/screens/detail/NuvioCLateRow112.kt`). Information: even grid, each service once (`INFO_GRID_112`); fixed (`INFO_STEADY_114`, `WATCH_FIT_117`).
- Opening and focus: placeholder + fade-in, deferred loads, focus returns to the right episode / button after Sources or playback (`DETAIL_OPEN_*`, `EPISODE_*`, `FOCUS_RETURN_*`, `NuvioCDetailOpen.kt`, `MetaDetailsScreen.kt`).
- Idle page: after 10 / 20 / 30 s (20 by default, per profile) with focus on Play, a background trailer opens full screen once per visit, with the trailer button's controls (`TRAILER_IDLE_*`, `ui/screens/detail/NuvioCTrailerIdle.kt`).
- Background trailer layer: sound toggle, one Back exits, resume after Sources, hero dims to 60% over it, IMDb backup when YouTube limits (`TRAILER_*`, `ui/components/BackgroundTrailerLayer.kt`, `data/trailer/NuvioCImdbTrailerResolver.kt`).

## Episode shuffle
- One kept random episode per show and profile (this TV) until played or changed, shared by Home and details; the Shuffle button opens a selector (`SHUFFLE_*`, `domain/model/NuvioCShufflePick.kt`, `EpisodeShuffleDialog.kt`, `EpisodeShufflePreview.kt`).

## Ratings and trackers
- Rating pill syncs to Trakt, MDBList, Simkl; post-play prompt (`RATINGS_*`, `RATING_*`, `data/nuvioc/NuvioCRatingService.kt`).
- Simkl device login (`SIMKL_V2`), Trakt keeps login on soft refresh failures (`TRAKT_KEEP_LOGIN`). Fork settings sync with the Nuvio profile, a copy per profile on the TV (`CLOUD_SETTINGS_*`, `core/nuvioc/NuvioCCloudSettings.kt`).

## Home
- Featured layout: full-screen carousel in the details page's order, no badges, 2-line synopsis (`FEATURED_LOOK_123`, `ui/screens/home/NuvioCFeatured123.kt`); late lines slide in (`FEATURED_FIRST_108`); Play pill names the episode.
- Featured start: opens on the last set saved on the TV per profile; the fresh set takes over at the next slide change (`FEATURED_*`, `TAGS_*`, `ui/screens/home/NuvioCHomeFeatured.kt`, `NuvioCFeaturedLastSet.kt`).
- Modern rows: Starring line, logos that grow into free height, rows fade under the hero, sidebar Home returns to the top without clipping Continue Watching (`STARRING_*`, `LOGO_*`, `HOME_*`, `ModernHomeContent.kt`, `ModernHomeHero.kt`).
- Focus movement, Fixed or Gliding (per profile, synced): the focused card draws its ring and glow travelling from the last card (`FOCUS_GLIDE_106`, `ui/components/NuvioCFocusGlide106.kt`, hook in `ui/components/LightweightCard.kt`).
- Also in Search, episode search and Concierge's four cards (`GLIDE_MORE_119`); glow on Activity, Calendar, Insights, Reviews, episode search (`GLOW_MORE_119`, `ui/components/NuvioCGlow119.kt`).
- Gliding also covers the filmography, every details row, Library, Explore and folder grids, studio pages (`FOCUS_GLIDE_MORE_107`, `GLIDE_REST_108`, `GLIDE_STEADY_110`). Back on Home lands where you left (`HOME_RETURN_*`, `CONCIERGE_WAY_122`, `home/NuvioCHomeReturn107.kt`).
- Continue Watching / Upcoming cards scroll cut text, a "+3" top left for unwatched episodes of the last 60 days, saved per profile (`NEW_COUNT_124`, `home/NuvioCNewCount113.kt`, `ui/components/NuvioCCorner124.kt`), premieres only for followed shows; Extra large cards, clock, offline card (`CW_*`, `CARD_SIZE_XL`, `NO_GRID_LAYOUT`, `ui/components/NuvioCCardSize.kt`).

## Search
- Modern and Default layouts, Modern rows use Home's card rules and peek, focused row names the query, top results and focus don't wait for every add-on (`SEARCH_*`, `ui/screens/search/SearchScreen.kt`, `SearchModernSupport.kt`). Official Discover is off (Explore replaces it).

## Explore (replaces Roulette)
- Sidebar page: shuffle card left (Movies / Shows, fanned real matches, live count, Shuffle / See all), filter rows right; full-screen All filters; Genres panel, range popups; See all grid with pills and Sort (`EXPLORE_*`, `ui/screens/explore/`, `data/nuvioc/NuvioCExplore*.kt`).
- A minimum rating also needs enough TMDB votes (`EXPLORE_RATING_TRUST_100`, `data/nuvioc/NuvioCExploreQuery.kt`).
- A sidebar visit starts fresh but keeps the last Pool pick; region and Reset hidden picks (this profile's 30-day list, `EXPLORE_RESET_105`) in Settings > Layout > Explore; kept from Roulette: `NuvioCRouletteRefine.kt`, `NuvioCSpinHistory77.kt`, the poster reel (`REEL_*`).

## Calendar and Activity
- Calendar (List / Month) is fully Nuvio C's: TVDB, Trakt, MDBList and TMDB sources, Coming Soon filters, shared bells, reminder pop-up, Dropped / On hold shows leave it; time zone picker with a suggestion; Home Upcoming row (`CALENDAR_*`, `UPCOMING_*`, `core/calendar/`, `ui/screens/calendar/`).
- Activity page after Library: play history by day in Calendar's List look, side card with clearlogo, filter and month jump, Hide / Remove, play log on this TV; Library's Watched list retired (`ACTIVITY_*`, `LIBRARY_NO_WATCHED`, `ui/screens/activity/`, `data/nuvioc/NuvioCActivityRepository.kt`).

## Live TV
- Own sidebar page (`LIVE_TV_111`): Channels, Guide, Sports, Multiview; Xtream, M3U, Stalker. Providers per TV, encrypted, never synced or logged. Playlist button (`LIVE_PLAYLISTS_116`).
- Sports: a Day button, a Filter button and one grid of equal cards, live first (`SPORTS_GRID_118`); three across in team colours (`SPORTS_CARDS_119`), days drop down (`SPORTS_DAYS_119`). Multiview: same size, one big, or two below.
- One message at the bottom while things load (`LIVE_NOTICE_119`), a background from the programme or the game (`LIVE_BACKDROP_119`, `LIVE_BACKDROP_LIGHT_119`), a glowing, travelling highlight (`LIVE_GLIDE_119`): in `ui/screens/livetv/NuvioCLiveLook119.kt`.

## Concierge
- Page: one pick and four ways in, then landscape rows, films and shows mixed, names underneath (`CONCIERGE_FRONT_112`, `ui/screens/concierge/NuvioCConciergePage112.kt`); Hold OK = why; Back goes to the row's start first (`CONCIERGE_BACK_114`); titles in bold, a focused line slides (`CONCIERGE_TEXT_120`).
- Bar on Home, 7 s a pick (`CONCIERGE_BAR_110`, `CONCIERGE_CALM_118`); "How was it?" opens the rating panel (`CONCIERGE_RATE_118`).
- New every day: tomorrow's whole page is made today, and one still being made shows its rows as they come (`CONCIERGE_READY_119`, `CONCIERGE_AHEAD_124`); four rows with a subject (`CONCIERGE_ROWS_119`, `core/nuvioc/NuvioCConciergeRows119.kt`, list from Watchly).
- On this day, Watch it again, From the people behind; quiet and famous titles mixed, two of a film series at most (`CONCIERGE_ROWS_124`, `core/nuvioc/NuvioCConciergeRows124.kt`).
- Quality floor, no TV movies or films under 40 minutes, a second rating for little-known titles (`CONCIERGE_PICKS_110`, `CONCIERGE_NO_SHORTS_124`). Every profile draws its own (`CONCIERGE_OWN_DICE_124`).
- Learns from Insights and ratings, history alone, or five picks on a first visit. Settings > Layout > Concierge, synced per profile.

## Taste
- Called Insights on screen (`INSIGHTS_106`; code and data keep the name Taste). Per profile: Overview / Stats / Wrapped, range pills, every card opens a page (`INSIGHTS_*_114`) (`TASTE_*`, `ui/screens/taste/`, `data/nuvioc/NuvioCTaste*.kt`). Background blurred once (`INSIGHTS_BACKDROP_106`).
- Ratings come from Trakt, Simkl, MDBList and this TV, newest wins, one per title (`RATINGS_ALL_107`, `NuvioCRatingService.allRated`, `core/nuvioc/NuvioCRound107Rules.kt`).

## Library, Collections, Cast
- Official status tabs since beta.7, plus Random pick, poster fallback, TMDB names for nameless history titles (`LIBRARY_*`, `data/nuvioc/NuvioCTitleNames.kt`).
- Library page (`ui/screens/library/NuvioCLibraryBar95.kt`): fixed header above the poster grid (source and list, filter pills, Random pick / Sync / Manage lists).
- Library grid: 6 posters across, focused title with its year on one line (`LIBRARY_TITLE_105`); Down from the bar lands on the first poster (`LIBRARY_SLIM_95`, `LIBRARY_STATIC_97`, `LIBRARY_GRID7_97`, `LIBRARY_FOCUS_FIRST_97`).
- Library and Explore See all share one header: title, pills, then the focused name with year and genre left and buttons right (`GRID_HEADER_106`, `NuvioCFocusedTitle106`). Back from a poster goes to the List pill, Back again leaves (`LIBRARY_BACK_106`).
- Add-to-lists panel: source pill tabs on top, one list column (`LIST_PICKER_95`, `ui/components/posteroptions/NuvioCListPicker95.kt`). Collections: add-on meta first, watched ticks on TMDB-sourced posters (`ui/screens/collection/FolderDetailViewModel.kt`).
- Cast page: acting credits with characters, undated first; small photo and biography, type pills with counts, Sort pill, bigger posters (`FILMOGRAPHY_106`, `ui/screens/cast/NuvioCCast106.kt`, `core/tmdb/NuvioCFilmography.kt`). A role pill (`FILMOGRAPHY_ROLES_107`). Landscape mode keeps the older page.
- Grids and lists fade out under a fixed header once scrolled: Library, Explore, See all, folders, Activity, Calendar (`HEAD_FADE_124`, `ui/components/NuvioCHeadFade124.kt`).

## Service health (Add-ons page)
- Card opening a summary page: your add-ons, debrid, trackers, websites as Working / Down; sources in order (status pages you add, This TV last), held 5 min per profile; own locked-down HTTP client (`HEALTH_*`, `ADDON_HEALTH`, `core/nuvioc/health/`, `ui/screens/addon/NuvioCHealth*.kt`).

## Sidebar, profiles, start-up, look
- Sidebar styles Classic / Modern / Fade (`SIDEBAR_*`, `src/NuvioCFadeSidebar.kt`); one settings page for style, pages and their order (`SIDEBAR_SETTINGS_124`, `settings/NuvioCSidebarSettings124.kt`). Modern is Prism in the code; official's Modern is hidden (`SIDEBAR_MODERN_IS_PRISM_105`). Prism: glass pill morphs into the menu, in-sidebar profile picker, grey or GPU blur (`:sidebar-renderer` module), no header clock (`SIDEBAR_PRISM`, `src/NuvioCPrism*.kt`).
- Prism at rest is a 27 dp see-through icon in the side margin, no label; Left grows it into the menu (`PILL_MARGIN_106`, `PILL_HIGHER_107`).
- Settings: full height (`SETTINGS_FULL_107`), our own order (`SETTINGS_ORDER_108`, `settings/NuvioCSettingsOrder108.kt`). One title look on every page (`PAGE_TITLE_LOOK_107`).
- "Add-on" and "show" wording for official's English texts: `app/src/full/res/values/nuvio_c_wording.xml`, written by `scripts/nuvio-c-wording.py`.
- Profile screen: one background per profile per start (`PROFILE_BG_LOCK_105`); a gliding pill (`PROFILE_PILL_112`, `ui/screens/profile/NuvioCProfileColumn112.kt`), greeting, day and weather (Open-Meteo) above large pills (`PROFILE_BIG_114`), the title in its own layer (`PROFILE_TITLE_120`), nothing jumps at a pick (`PROFILE_STILL_121`) (`PROFILE_*`, `ui/screens/profile/NuvioCProfile*.kt`, `core/nuvioc/NuvioCWeather90.kt`).
- Start-up: official launch animation, then our short splash; profiles drawn from the first frame (`STARTUP_*`, `core/nuvioc/NuvioCStartup*.kt`).
- App fonts, logo sizing, focus rings, short messages as one dark pill (`MESSAGES_112`, `ui/components/NuvioCMessage112.kt`), 40 dp page margin (`NuvioCPageMargin.kt`, `PAGE_MARGIN_105`), held keys stop at edges (`ui/theme/Type.kt`, `ui/components/NuvioCLogoSize.kt`, `ui/components/NuvioCHoldStops.kt`).

## Performance
- Round 118: the details page, the player and its event handler are cut into parts (`ui/util/NuvioCPart118.kt`), because Android never compiles a function over 10,000 instructions. New code there goes inside a part.
- Home: a held key lands on the nearest row (`HOME_LANDING_118`). Modern controls prepare less (`CONTROLS_LIGHT_122`); Diagnostics: Last player opening (`OSD_TRACE_122`).
- Player memory trim, fast exit, start-up job queue, trace slices (`core/NuvioCPerf.kt`, `core/NuvioCPlayerMemory.kt`, `core/nuvioc/NuvioCStartupQueue.kt`).
- Home: watched marks merged off the main thread (`WATCHED_OFF_MAIN_106`), background rows shown in batches (`HOME_BATCH_106`), no catalogue reload during a film (`HOME_HOLD_PLAYER_106`) (`ui/screens/home/NuvioCHomeLight106.kt`).

## Switched off
None.

## Keeping this file true
Change the matching bullet with the feature. One line each, 400 characters max. Update Base after a merge.
