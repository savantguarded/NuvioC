# Nuvio C fork changes

What Nuvio C does differently from official NuvioTV, by area, as it stands now. One short bullet per feature: what you see, switch family, main files.
Per-switch detail: the comments in `app/src/main/java/com/nuvio/tv/NuvioCFeatures.kt` (grouped by round). History: git log. Paths are relative to `app/src/main/java/com/nuvio/tv/` unless they start with `app/`, `.github/` or `scripts/`.

Base: official `1.2.0-beta.11` (merged 2026-12-29). Ours kept: episode row, Calendar, Library layout, player look. Our Calendar and details hero stay (`*_B7` switches). 1005 switches, 0 off. Check: `git diff --stat 1.2.0-beta.11 HEAD`.

## Build and distribution
- App "Nuvio C", package `com.nuvio.tv.c`, `armeabi-v7a` only, beside official. Branding: CI (`.github/workflows/nuvio-c.yml`).
- CI turns on the official Dolby Vision converter (libdovi, DOVI keys). The OSD badge counts it only on a DV or PQ track.
- CI runs by hand only, replays the fork onto the highest official release; optional patches (trailer, IMDb backup, filmography) drop alone on conflict. Tests job must pass before publishing.
- In-app updater points at this repo (`app/src/full/java/com/nuvio/tv/updater/NuvioCUpdate*.kt`, `UPDATE_REOPEN`). English-only APK, no crash reports or launcher channels, fork baseline profile `app/src/main/baselineProfiles/nuvio-c.txt`.

## Player controls (OSD)
- Two styles (`OSD_CLEAN`): Default (official row plus tweaks) and Modern (code says "Clean"): text pills left, centred playback, icon pill right, More sheet with a Sound section (`MORE_SOUND`).
- Clearlogo, quality badges, focused-button labels, Start over / Previous episode, 8 s timeout, flat seek bar, Skip Intro above the bar (`PLAY_COMPACT_99`). Button order editor for both styles (`ui/screens/settings/NuvioCButtonsEditor69.kt`).
- Modern panels (Subtitles, Audio, Sources, Episodes, Chapters, More, Details, Watch Party, Delay): one card look, 12 dp tiles, one 320 dp frame on the seek bar line, accent ring; Episodes taller (`PANEL_*`, `OSD_PANELS_*`, `player/NuvioCPanels70.kt`). All inside the player, no windows (`PLAYER_WINDOWS_132`, `player/NuvioCPlayerWindow132.kt`).
- Queue (`QUEUE_120`): made in the player; each title keeps its own (ten at most), per profile, synced (`QUEUE_KEPT_128`); plays at its end, before recommendations or the next episode. Single episodes too (`QUEUE_EPISODE_121`, `player/NuvioCQueue*120.kt`).
- Panel tabs: open as the highlight reaches them, Left / Right in a list go to the next one, Back closes; lists fade out below them (`PANEL_TABS_122`).
- Info panel: About / Cast / Crew (`OSD_ABOUT*`). Skip button with its own ring that fills up as the countdown (`SKIP_FILL_129`, `player/NuvioCSkipFill129.kt`).
- Start: a failing first source is opened twice, a skip is one line on the loading page (`SOURCE_RETRY_116`, `SOURCE_SKIPPED_120`); subtitle matching waits for the picture and 4 s loaded, the seek index for the matching (`SYNC_SOON_138`, `START_ORDER_131`).
- Holding Left / Right shows pictures: OK plays, Back returns, Up / Down change chapter (`SEEK_THUMBS_115`, `SEEK_OK_117`, `SEEK_FAST_118`, `player/NuvioCSeekThumbs115.kt`, `native/seekthumbs/`).
- Seek pictures: kept on the TV (250 MB), else from Seekr with your own key (Integrations, per profile; also torrents, Usenet), else made on the TV (`SEEK_*_130`, `SEEKR_136`).
- Watch Party: panel in the card look and a top pill with up to two full names (+N) (`PARTY_*`, slim panel `ui/screens/party/NuvioCParty125.kt`).
- Stream info: one panel, every number, no settings; Back returns to the controls (`STREAM_INFO_121`, `INFO_BACK_129`, `player/NuvioCStreamInfo121.kt`). Messages top-centre (`player/NuvioCMessageSpot.kt`).

## Subtitles
- Add-on subtitles in the order of your add-ons, the first one matched alone (`SUB_FIRST_131`); HDR dim covers colours written in a file (`HDR_FILE_COLORS_131`) and emoji (`EMOJI_DIM_138`).
- Lift above the controls, fork fonts, SDH preference, outline width, plain language names, HDR dim (`SUB_*`, `SUBTITLE_*`, `player/NuvioCSubtitle*.kt`).
- Modern Subtitles panel: one list with headings, two-line rows, sync footer naming what it synced to (`player/NuvioCSubRows74.kt`). Official Sync panel in our look, OK on the ticked subtitle (`player/NuvioCSyncPanelB7.kt`); hold OK on CC toggles subtitles.
- Sync results remembered per profile, title and file (add-on subtitles on ExoPlayer), restored lightly once the player is ready; Sync to audio replaces the saved one (`SYNC_*`, `player/NuvioCSyncMemory.kt`).
- Settings page in four groups (Choosing, Sync, Look, Advanced); Default source Built-in / Add-on per profile (`SUB_SETTINGS_105`, `SUB_SOURCE_105`, `ui/screens/settings/NuvioCSubtitleSettings105.kt`).
- Add-on by default: the built-in one stays on screen until it is synced, for good if it doesn't fit (`SUB_HOLD_106`, `SUB_HOLD_SHOWN_138`; ExoPlayer only).
- File index: read twice at most, then audio sync; the next episode's is read ahead (`SYNC_RETRY_138`, `SYNC_NEXT_138`).

## Audio and HDR
- Per-format passthrough switches per profile (off = decoded to PCM), night mode with schedule (`PASSTHROUGH_*`, `NIGHT_*`).
- 60% dim of subtitles and controls during HDR / HLG / DV, detected read-only (`HDR_*`, `player/NuvioCHdrDim.kt`).

## Loading, pause, playback flow
- Loading screen: breathing logo, and the file name fading in along the bottom (`LOADING_FILE_122`, `player/NuvioCLoadingLeft106.kt`, `NuvioCOsd122.kt`). Pause screen after 8 s, dark shade, accent progress line (`PAUSE_*`, `player/NuvioCPauseScreen.kt`).
- Next: one loading page from the press to the picture (`NEXT_FADE_121`, `NEXT_ONE_PAGE_138`, `player/NuvioCNext121.kt`), no countdown, last-played stream marked and jumped to (`ui/components/NuvioCStreamMarkTab80.kt`), next episode's sources searched and unlocked ~1 min into playback (`NEXT_*`, `player/NuvioCNextUp76.kt`).
- Parental guide: 10 s in severity colours on a soft corner shade, hidden while the controls are open, waits 5 s on HDR for the TV's badge (`PARENTAL_*`, `player/NuvioCParentalGuide105.kt`).
- Skip times from SkipDB, TheIntroDB, IntroDB, IntroHater (its own only) and AniSkip in your order, two that agree win; asked again once the length is known, landing on the part's end (`SKIP_SOURCES_113`, `SKIP_SURE_120`, `data/nuvioc/NuvioCSkipSources113.kt`). Auto skip follows the player's button, kept per show; "Intro skipped" in its place (`AUTO_SKIP_SURE_138`, `SKIPPED_NOTE_138`, `player/NuvioCAutoSkip138.kt`).
- Frame rate matching: known rates kept, the next episode's read ahead, 1 MB of an MKV first (`RATE_*_138`, `player/NuvioCRate138.kt`).

## Details page
- Hero (`DETAILS_HERO_123`, `ui/screens/detail/NuvioCHero123.kt`, buttons in `HeroSection.kt`): logo, tagline, facts and badges on one line, genre pills, 4-line synopsis, then 36 dp buttons with the ratings on their right. On = solid icon on an accent tint; the name says the state. Small arrow, soft foot (`DETAILS_ARROW_123`, `DETAILS_FOOT_FADE_123`); with a background colour, a shade behind the ratings (`RATINGS_SHADE_132`).
- Quality badges: from one real release (Torrentio, QualiCache fallback), editions, NOT YET ON DIGITAL gate, cached on the TV (`QUALITY_*`, `EDITIONS_*`, `data/quality/`, `ui/screens/detail/NuvioCQualityLine.kt`).
- First opening: the round buttons fade in together, a later one slides in (`BUTTONS_CALM_130`, `ui/screens/detail/NuvioCButtons130.kt`).
- Late data redraws only its own row (`DETAILS_PARTS_119`); Information and late rows hold their height with a moving light (`INFO_WAIT_119`, `LATE_ROWS_119`, `WAIT_SHIMMER_119`), then fade in once (`DETAILS_FADE_122`).
- Award laurels top right (up to 3 wins, from Wikidata), Information as three tiles: facts, service logos, every award (`INFO_TILES_110`, `DETAIL_LAURELS`, `ui/screens/detail/NuvioCLaurels.kt`).
- Rows: Cast, Collection, Ratings, More like this (Trakt topped up from TMDB), Reviews (Trakt + IMDb + TMDB, `REVIEWS_*`); ratings graph page with episode search (`GRAPH_OK_MENU`, `EPISODE_SEARCH_113`, `ui/screens/detail/NuvioCSeriesGraph.kt`, `NuvioCEpisodeSearch113.kt`).
- Late rows start one by one, only while the page stands still, in room kept for them (`DETAIL_STILL_112`, `core/nuvioc/NuvioCStill112.kt`). Information: even, fixed grid, each service once.
- Opening and focus: placeholder + fade-in, deferred loads, focus returns to the right episode / button after Sources or playback (`DETAIL_OPEN_*`, `EPISODE_*`, `FOCUS_RETURN_*`, `NuvioCDetailOpen.kt`, `MetaDetailsScreen.kt`).
- The top leaves whole, a row keeps the focus after a page over it closes (`ROW_RETURN_126`).
- Idle page: after 10 / 20 / 30 s (20 by default, per profile) with focus on Play, a background trailer opens full screen once per visit, with the trailer button's controls (`TRAILER_IDLE_*`, `ui/screens/detail/NuvioCTrailerIdle.kt`).
- Background trailer layer: sound toggle, one Back exits, resume after Sources, hero dims to 60% over it, IMDb backup when YouTube limits (`TRAILER_*`, `ui/components/BackgroundTrailerLayer.kt`, `data/trailer/NuvioCImdbTrailerResolver.kt`).

## Episode shuffle
- One kept random episode per show and profile (this TV) until played or changed, shared by Home and details; the Shuffle button opens a selector (`SHUFFLE_*`, `domain/model/NuvioCShufflePick.kt`).

## Ratings and trackers
- Rating pill syncs to Trakt, MDBList, Simkl; post-play prompt (`RATINGS_*`, `RATING_*`, `data/nuvioc/NuvioCRatingService.kt`).
- Simkl device login (`SIMKL_V2`), Trakt keeps login on soft refresh failures (`TRAKT_KEEP_LOGIN`). Fork settings sync with the Nuvio profile, a copy per profile on the TV (`CLOUD_SETTINGS_*`, `core/nuvioc/NuvioCCloudSettings.kt`).

## Home
- Featured layout: full-screen carousel in the details page's order, no badges, 3-line synopsis from the meta add-on (`FEATURED_LOOK_123`, `FEATURED_ADDON_TEXT_128`, `ui/screens/home/NuvioCFeatured123.kt`); late lines slide in (`FEATURED_FIRST_108`); Play pill names the episode.
- Featured start: opens on the last set saved on the TV per profile; the fresh set takes over at the next slide change (`FEATURED_*`, `TAGS_*`, `ui/screens/home/NuvioCHomeFeatured.kt`, `NuvioCFeaturedLastSet.kt`). Coloured with the rows (`FEATURED_GROUND_132`).
- Featured to the rows: the pictures cross-fade in place, only text and rows rise (`FEATURED_WHOLE_134`, `FEATURED_TURNS_135`, `FEATURED_STILL_137`).
- Modern rows: Starring line, logos that grow into free height, rows fade under the hero, sidebar Home returns to the top without clipping Continue Watching (`STARRING_*`, `LOGO_*`, `HOME_*`, `ModernHomeContent.kt`, `ModernHomeHero.kt`).
- Highlighted poster: ring 3 wide, grows 2% (`POSTER_RING_134`, `POSTER_GROW_135`, `ui/components/NuvioCPosterRing134.kt`).
- Focus movement, Fixed or Gliding (per profile, synced): the focused card draws its ring and glow travelling from the last card (`FOCUS_GLIDE_106`, `ui/components/NuvioCFocusGlide106.kt`, hook in `LightweightCard.kt`).
- Also Search, Concierge, filmography, details rows, grids, Insights (`GLIDE_MORE_119`, `FOCUS_GLIDE_MORE_107`, `GLIDE_REST_132`). Back on Home lands where you left (`HOME_RETURN_*`, `CONCIERGE_WAY_122`, `home/NuvioCHomeReturn107.kt`).
- Continue Watching (first card focused = row at its start, `CW_FIRST_137`) / Upcoming cards scroll cut text, a "+3" top left for unwatched new episodes (`NEW_COUNT_124`, `home/NuvioCNewCount113.kt`, `ui/components/NuvioCCorner124.kt`), premieres only for followed shows, with a synopsis (`PREMIERE_SYNOPSIS_126`); Extra large cards, clock, offline card (`CW_*`, `CARD_SIZE_XL`).

## Search
- Modern and Default layouts, Modern rows use Home's card rules and peek, focused row names the query, top results and focus don't wait for every add-on (`SEARCH_*`, `ui/screens/search/SearchScreen.kt`, `SearchModernSupport.kt`). Official Discover is off (Explore instead).

## Explore (replaces Roulette)
- Sidebar page: shuffle card left (Movies / Shows, fanned real matches, live count, Shuffle / See all), filter rows right; full-screen All filters; Genres panel, range popups; See all grid with pills and Sort (`EXPLORE_*`, `ui/screens/explore/`, `data/nuvioc/NuvioCExplore*.kt`).
- A minimum rating also needs enough TMDB votes (`EXPLORE_RATING_TRUST_100`, `data/nuvioc/NuvioCExploreQuery.kt`).
- A sidebar visit starts fresh but keeps the last Pool pick; region and Reset hidden picks (this profile's 30-day list, `EXPLORE_RESET_105`) in Settings > Layout > Explore.

## Calendar and Activity
- Calendar (List / Month) is fully Nuvio C's: TVDB, Trakt, MDBList and TMDB sources, Coming Soon filters, shared bells, reminder pop-up, Dropped / On hold shows leave it; time zone picker with a suggestion; Home Upcoming row (`CALENDAR_*`, `UPCOMING_*`, `core/calendar/`, `ui/screens/calendar/`).
- Activity page after Library: play history by day in Calendar's List look, side card with clearlogo, filter and month jump, Hide / Remove, play log on this TV; Library's Watched list retired (`ACTIVITY_*`, `LIBRARY_NO_WATCHED`, `ui/screens/activity/`, `data/nuvioc/NuvioCActivityRepository.kt`).

## Live TV
- One page, tabs Sports, Channels, Guide that only OK switches (`LIVE_TABS_133`, `ui/screens/livetv/NuvioCLiveHead132.kt`); Multiview; Xtream, M3U, Stalker. Providers per TV, encrypted, never synced or logged. Playlist button (`LIVE_PLAYLISTS_116`), favourites in your order (`LIVE_FAV_ORDER_125`).
- Sports: the highlighted game on top in team colours, score cards four across; OK lists its channels, hold OK plays the first or sets the reminder (`SPORTS_MATCH_131`, `SPORTS_OK_132`, `ui/screens/livetv/NuvioCLiveMatch131.kt`).
- One message while things load (`LIVE_NOTICE_119`), Fixed or Gliding also with a held key (`LIVE_MOTION_133`, `ui/screens/livetv/NuvioCLiveMotion133.kt`); on Fixed every row of Sports stands at one height (`SPORTS_FIXED_134`).
- Sports opens with the games last seen (`SPORTS_BOARD_133`), on the first (`LIVE_FIRST_GAME_129`); cricket, rugby, tennis, golf, darts, women's football (`SPORTS_MORE_133`); the Guide has a day button (`LIVE_GUIDE_DAY_129`); a dropped stream keeps its last picture (`LIVE_HOLD_129`); clock and Stream info while watching.
- OK on a reminder opens its channel, not over a film (`LIVE_BELL_OPEN_129`, `ui/screens/livetv/NuvioCLiveBell129.kt`); quiet updates (`LIVE_FRESH_129`).

## Concierge
- Page: one pick and four ways in, then landscape rows, films and shows mixed, names underneath (`CONCIERGE_FRONT_112`, `ui/screens/concierge/NuvioCConciergePage112.kt`); Hold OK = why; Back goes to the row's start first (`CONCIERGE_BACK_114`); titles in bold, a focused line slides (`CONCIERGE_TEXT_120`).
- Bar on Home, 7 s a pick, always five (`CONCIERGE_BAR_110`, `CONCIERGE_FIVE_129`).
- New every day: tomorrow's whole page is made today, and one still being made shows its rows as they come (`CONCIERGE_READY_119`, `CONCIERGE_AHEAD_124`); four rows with a subject (`CONCIERGE_ROWS_119`, `core/nuvioc/NuvioCConciergeRows119.kt`).
- On this day, Watch it again, From the people behind; quiet and famous titles mixed, two of a film series at most (`CONCIERGE_ROWS_124`, `core/nuvioc/NuvioCConciergeRows124.kt`).
- Quality floor, no TV movies or films under 40 minutes, a second rating for little-known titles (`CONCIERGE_PICKS_110`, `CONCIERGE_NO_SHORTS_124`). Every profile draws its own (`CONCIERGE_OWN_DICE_124`).
- Learns from Insights and ratings, history alone, or five picks on a first visit. Settings > Layout > Concierge, synced per profile.

## Taste
- Called Insights on screen (`INSIGHTS_106`; code and data keep the name Taste). Per profile: Overview / Stats / Wrapped, range pills, every card opens a page (`INSIGHTS_*_114`) (`TASTE_*`, `ui/screens/taste/`, `data/nuvioc/NuvioCTaste*.kt`).
- Ratings come from Trakt, Simkl, MDBList and this TV, newest wins, one per title (`RATINGS_ALL_107`, `NuvioCRatingService.allRated`).

## Library, Collections, Cast
- Official status tabs since beta.7, plus Random pick, poster fallback, TMDB names for nameless history titles (`LIBRARY_*`, `data/nuvioc/NuvioCTitleNames.kt`).
- Library grid (`ui/screens/library/NuvioCLibraryBar95.kt`): 6 posters across, focused title with its year on one line (`LIBRARY_TITLE_105`); Down from the bar lands on the first poster (`LIBRARY_SLIM_95`, `LIBRARY_STATIC_97`, `LIBRARY_GRID7_97`, `LIBRARY_FOCUS_FIRST_97`).
- Library and Explore See all share one header: title, pills, then the focused name with year and genre left and buttons right (`GRID_HEADER_106`, `NuvioCFocusedTitle106`). Back from a poster goes to the List pill, Back again leaves (`LIBRARY_BACK_106`).
- Add-to-lists panel: source pill tabs on top, one list column (`LIST_PICKER_95`, `ui/components/posteroptions/NuvioCListPicker95.kt`). Collections: add-on meta first, watched ticks on TMDB-sourced posters (`ui/screens/collection/FolderDetailViewModel.kt`).
- Cast page: acting credits with characters, undated first; small photo and biography, slim type pills with counts, Sort pill, bigger posters (`FILMOGRAPHY_106`, `FILMOGRAPHY_WAIT_129`, `ui/screens/cast/NuvioCCast106.kt`).
- Grids and lists fade out under a fixed header once scrolled: Library, Explore, See all, folders, Activity, Calendar (`HEAD_FADE_124`, `ui/components/NuvioCHeadFade124.kt`).

## Service health (Add-ons page)
- Card opening a summary page: your add-ons, debrid, trackers, websites as Working / Down; sources in order (status pages you add, This TV last), held 5 min per profile; own locked-down HTTP client (`HEALTH_*`, `ADDON_HEALTH`, `core/nuvioc/health/`, `ui/screens/addon/NuvioCHealth*.kt`).

## Sidebar, profiles, start-up, look
- Sidebar styles Classic / Modern / Fade (`SIDEBAR_*`, `src/NuvioCFadeSidebar.kt`); one settings page for style, pages and their order (`SIDEBAR_SETTINGS_124`, `settings/NuvioCSidebarSettings124.kt`). Modern is Prism in the code; official's Modern is hidden (`SIDEBAR_MODERN_IS_PRISM_105`). Prism: glass pill morphs into the menu, in-sidebar profile picker, grey or GPU blur (`:sidebar-renderer` module), no header clock (`SIDEBAR_PRISM`, `src/NuvioCPrism*.kt`).
- Closing the sidebar returns to the item left (`SIDEBAR_RETURN_125`, `ui/components/NuvioCReturn125.kt`). Prism at rest is a 27 dp see-through icon in the side margin, no label; Left grows it into the menu (`PILL_MARGIN_106`, `PILL_HIGHER_107`).
- Diagnostics: official's lines only.
- Pop-ups: the highlighted button keeps the width of the others (`POPUP_WIDTH_134`, `ui/components/NuvioCPopup134.kt`).
- "Add-on" / "show" wording: `app/src/full/res/values/nuvio_c_wording.xml`, written by `scripts/nuvio-c-wording.py`. No full stop on one-sentence settings texts.
- Profile screen: one background per profile per start (`PROFILE_BG_LOCK_105`); a gliding pill (`PROFILE_PILL_112`, `ui/screens/profile/NuvioCProfileColumn112.kt`), greeting, day and weather (Open-Meteo) above large pills (`PROFILE_BIG_114`) (`PROFILE_*`, `ui/screens/profile/NuvioCProfile*.kt`).
- Start-up: black, profile screen, logo after the pick (`STARTUP_PLAIN_138`, `STARTUP_*`, `core/nuvioc/NuvioCStartup*.kt`).
- App fonts, logo sizing, focus rings, messages as one dark pill (`MESSAGES_112`, `ui/components/NuvioCMessage112.kt`), 40 dp page margin (`NuvioCPageMargin.kt`, `PAGE_MARGIN_105`), held keys stop at edges (`ui/components/NuvioCHoldStops.kt`).

## Performance
- The details page, the player and its event handler are cut into parts (`ui/util/NuvioCPart118.kt`).
- Home: a held key lands on the nearest row (`HOME_LANDING_118`). The seek bar only redraws (`SEEK_DRAW_132`).
- Player memory trim, fast exit, start-up job queue, trace slices (`core/NuvioCPerf.kt`).
- Home: watched marks merged off the main thread (`WATCHED_OFF_MAIN_106`), background rows shown in batches (`HOME_BATCH_106`), no catalogue reload during a film (`HOME_HOLD_PLAYER_106`) (`ui/screens/home/NuvioCHomeLight106.kt`).

## Switched off
None.

## Keeping this file true
Change the matching bullet with the feature. One line each, 400 characters max.
