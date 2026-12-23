# Nuvio C fork changes

What Nuvio C does differently from official NuvioTV, by area, as it stands now. One short bullet per feature: what you see, switch family, main files.
Per-switch detail lives in the one-line comments in `app/src/main/java/com/nuvio/tv/NuvioCFeatures.kt` (grouped by round). History lives in git log. Paths are relative to `app/src/main/java/com/nuvio/tv/` unless they start with `app/`, `.github/` or `scripts/`.

Base: official `1.2.0-beta.9` (merged 2026-12-22). Kept ours at that merge: episode row, Calendar, Library layout, player look; taken: official's episode start position on return, its 300 ms wait before the details placeholder, Library sort and episode card work. Our Calendar and details hero stay (`*_B7` switches). 795 switches, 5 off. Check: `git diff --stat 1.2.0-beta.9 HEAD`.

## Build and distribution
- App "Nuvio C", package `com.nuvio.tv.c`, `armeabi-v7a` only, installs beside official. Branding is applied by CI (`.github/workflows/nuvio-c.yml`), not in source.
- CI turns on the official Dolby Vision converter (libdovi, DOVI keys, 2026-12-18); before that Nuvio C built without it, so Convert to DV8.1 and Auto passed DV7 through untouched. Round 104: the OSD badge (and with it the HDR dim) counts "converter armed" as DV only on a DV or PQ track (`NuvioCOsdBadges.visualLabel`), so SDR files no longer show DOLBY VISION.
- CI runs by hand only, replays the fork onto the highest official release; optional patches (trailer, IMDb backup, filmography) drop alone on conflict. Tests job must pass before publishing.
- In-app updater points at this repo (`app/src/full/java/com/nuvio/tv/updater/NuvioCUpdate*.kt`, `UPDATE_REOPEN`). English-only APK, no crash reports, no launcher channels, release logs stripped, fork baseline profile `app/src/main/baselineProfiles/nuvio-c.txt`.

## Player controls (OSD)
- Two styles (`OSD_CLEAN`): Default (official row plus tweaks) and Modern (code says "Clean"): text pills left, centred playback, icon pill right, More sheet with a Sound section (`MORE_SOUND`). Files `ui/screens/player/NuvioCOsd*.kt`, `NuvioCCleanLayout.kt`, hooks in `PlayerScreen.kt`.
- Clearlogo top-left, quality badges (details order, Dolby / DTS logos), focused-button labels, Start over / Previous episode, Next label, 8 s timeout, flat seek bar with 11 dp knob, logo while seeking, Skip Intro above the bar, Modern Play 46 dp with no focus zoom (`PLAY_COMPACT_99`). Button order editor for both styles (`ui/screens/settings/NuvioCButtonsEditor69.kt`).
- Modern panels (Subtitles, Audio, Sources, Episodes, Chapters, More, Details, Watch Party, Delay): one card look, 12 dp tiles, one 320 dp frame on the seek bar line, accent focus ring, slide-in like Sources, shared heading size (`PANEL_*`, `OSD_PANELS_*`, `player/NuvioCPanels70.kt`).
- Details panel: Cast / Crew / About tabs, About tile fills the frame with a fade + arrow when more text is below (`OSD_ABOUT*`, `NuvioCOsdCast.kt`, `NuvioCOsdAbout.kt`).
- Watch Party: panel in the card look (code in the heading, people / Invite / Leave tiles) and a top pill with up to two full names (+N), "All in sync" or the latest news; the message spot drops under the pill while it shows; real switches and the accent colour (`PARTY_*`, `ui/screens/party/NuvioCParty89.kt`).
- Stream info HUD on the right, one fixed column, steady rows (`HUD_*`, `STATS_*`, `player/NuvioCStatsPanel.kt`). One message spot top-centre for night mode and sync notes (`player/NuvioCMessageSpot.kt`).

## Subtitles
- Lift above the controls, fork fonts, SDH preference, outline width, plain language names, HDR dim; built on official's mpv styling (`SUB_*`, `SUBTITLE_*`, `player/NuvioCSubtitle*.kt`, `NuvioCSdh.kt`, `SubtitleSelectionOverlay.kt`).
- Modern Subtitles panel: one list with headings, two-line rows, sync footer naming what it synced to (`player/NuvioCSubRows74.kt`). Official Sync panel drawn in our look, opened with OK on the ticked subtitle (`ui/screens/player/NuvioCSyncPanelB7.kt`); hold OK on CC toggles subtitles.
- Sync results remembered per profile, title and file (add-on subtitles on ExoPlayer), restored lightly once the player is ready (`SYNC_*`, `player/NuvioCSyncMemory.kt`).

- Settings page in four groups (Choosing, Sync, Look, Advanced); one Sound descriptions choice for the two SDH switches; Default source Built-in / Add-on per profile: with Add-on the built-in one shows until the add-on is ready, your own choice is never replaced (`SUB_SETTINGS_105`, `SUB_SOURCE_105`, `ui/screens/settings/NuvioCSubtitleSettings105.kt`, `core/nuvioc/NuvioCRound105Rules.kt`).
- Add-on subtitle by default: taken as soon as one in your first language arrives; the built-in one stays on screen until it is loaded and synced, and stays for good if it doesn't fit (`SUB_HOLD_106`, `player/NuvioCSubHold106.kt`; ExoPlayer only). Sync message fainter and HDR-dimmed from the start (`SYNC_NOTE_SOFT_106`).

## Audio and HDR
- Per-format passthrough switches per profile (off formats decode to multichannel PCM, others keep passing through), track pick ignores the switch, night mode with schedule (`PASSTHROUGH_*`, `NIGHT_*`, `player/NuvioCPassthrough.kt`, `NuvioCNightMode.kt`). Never touch decoder selection.
- 60% dim of subtitles and controls during HDR / HLG / DV, detected read-only from filename, official detection and the video header (`HDR_*`, `player/NuvioCHdrDim.kt`, `NuvioCSpsColor.kt`).

## Loading, pause, playback flow
- Loading screen: one left column, slow logo fade, small quiet facts, synopsis (3 lines), file name (`LOADING_LEFT_106`, `player/NuvioCLoadingLeft106.kt`). Pause screen after 8 s with a fixed dark shade and an accent progress line; it never copies the video frame (froze the TCL) (`PAUSE_*`, `player/NuvioCPauseScreen.kt`).
- Loading logo 320 x 142 dp with a stronger breath, text there at once (`LOADING_BOLD_107`). The DOLBY VISION badge needs the file to be DV or the converter to have converted something, so HDR10 says HDR10 on Auto (`DV_REAL_107`). Diagnostics > Last playback says when and why it last buffered again (`player/NuvioCPlaybackStats.kt`).
- Next without countdown, episode titles from the meta add-on, last-played stream marked and jumped to (`ui/components/NuvioCStreamMarkTab80.kt`), next episode's sources searched and unlocked ~1 min into playback (`NEXT_*`, `player/NuvioCNextUp76.kt`).
- Parental guide: 10 s in severity colours on a soft corner shade, drawn from one clock (no redraw while it holds), fades at once when the controls open, waits 5 s on HDR for the TV's badge (`PARENTAL_*`, `player/NuvioCParentalGuide105.kt`, `ParentalGuideOverlay.kt`).

## Details page
- Hero: logo box, facts / ratings / synopsis / quality line rhythm, round Shuffle / Rate / Ratings graph / Bell buttons with focus labels; watched, library, bell and shuffle share one "on" look, navy with an accent icon (`STATE_LOOK_105`); no bell on films released over 120 days ago (`HERO_*`, `DETAIL_*`, `HeroSection.kt`, `ui/screens/detail/NuvioCDetail*.kt`).
- Quality line: age rating, then badges from one real release (Torrentio, QualiCache fallback), editions, NOT YET ON DIGITAL gate, cached on the TV (`QUALITY_*`, `EDITIONS_*`, `data/quality/`, `ui/screens/detail/NuvioCQualityLine.kt`).
- Award laurels top right (up to 3 wins, from Wikidata Awards), Information ledger, Where to watch from TMDB (`DETAIL_LAURELS`, `ui/screens/detail/NuvioCLaurels.kt`, `NuvioCDetailInfo.kt`, `NuvioCDetailExtras.kt`).
- Rows: Cast, Collection, Ratings, More like this (Trakt topped up from TMDB), Reviews (Trakt + IMDb + TMDB, `REVIEWS_*`, `ui/screens/detail/NuvioCReviews70.kt`); series ratings graph; OK on an episode opens the details episode menu over it, Play leaves the graph (`GRAPH_OK_MENU`, `ui/screens/detail/NuvioCSeriesGraph.kt`).
- Opening and focus: placeholder + fade-in, deferred loads, focus returns to the right episode / button after Sources or playback (`DETAIL_OPEN_*`, `EPISODE_*`, `FOCUS_RETURN_*`, `NuvioCDetailOpen.kt`, `MetaDetailsScreen.kt`).
- Idle page: after 10 / 20 / 30 s (20 by default, Off possible, per profile) with focus on Play, a background trailer opens full screen once per visit; any button brings the page back (`TRAILER_IDLE_FULL_105`, `ui/screens/detail/NuvioCTrailerIdle.kt`).
- Details: the idle full-screen trailer has the trailer button's controls (`TRAILER_IDLE_KEYS_107`); the background trailer carries on after Sources (`TRAILER_BACK_107`). Left / Right right after the player stays in the episode row (`EPISODE_KEYS_107`). Where to watch logos retry (`WATCH_LOGO_107`).
- Coming back from a cast page reloads Information and Reviews and always hands scrolling back (`DETAIL_SCROLL_RELEASE_105`).
- Background trailer layer: sound toggle, one Back exits, resume after Sources, hero dims to 60% over it, IMDb backup when YouTube limits (`TRAILER_*`, `ui/components/BackgroundTrailerLayer.kt`, `data/trailer/NuvioCImdbTrailerResolver.kt`).

## Episode shuffle
- One kept random episode per show and profile (this TV, not synced) until played or changed, shared by Home and details Play; details Shuffle button opens the selector with round Shuffle again / Stop shuffle buttons, no "…" (`SHUFFLE_*`, `domain/model/NuvioCShufflePick.kt`, `EpisodeShuffleDialog.kt`, `EpisodeShufflePreview.kt`).

## Ratings and trackers
- Rating pill syncs to Trakt, MDBList, Simkl; post-play prompt (`RATINGS_*`, `RATING_*`, `data/nuvioc/NuvioCRatingService.kt`).
- Simkl device login (`SIMKL_V2`), Trakt keeps login on soft refresh failures (`TRAKT_KEEP_LOGIN`). Fork settings sync with the Nuvio profile, with a per-profile copy on the TV loaded before any sync (`CLOUD_SETTINGS_*`, `core/nuvioc/NuvioCCloudSettings.kt`); passthrough stays on the TV.

## Home
- Featured layout: full-screen carousel. Order: context line (live status in accent, network part soft white), logo, TMDB tagline (no gap when there is none; badges and taglines of the title on screen first, with retries, `FEATURED_READY_105`), ratings | quality badges (no scores = badges at the left edge), 3-line synopsis, age chip then year · seasons / length · genres; Play pill names the episode.
- Featured start: opens on the last set saved on the TV per profile; the fresh set takes over at the next slide change (`FEATURED_*`, `TAGS_*`, `ui/screens/home/NuvioCHomeFeatured.kt`, `NuvioCFeaturedLastSet.kt`).
- Modern rows: Starring line, logos that grow into free height, rows fade under the hero, sidebar Home returns to the top without clipping Continue Watching (`STARRING_*`, `LOGO_*`, `HOME_*`, `ModernHomeContent.kt`, `ModernHomeHero.kt`).
- Focus movement, Fixed or Gliding (Settings > Layout, per profile, synced): the focused card draws its ring and glow travelling from the last card (`FOCUS_GLIDE_106`, `ui/components/NuvioCFocusGlide106.kt`, hook in `ui/components/LightweightCard.kt`).
- Gliding also covers the filmography, the details rows, Library and Explore grids (`FOCUS_GLIDE_MORE_107`). Back on Home lands on the poster you left from, also after sidebar Home was used (`HOME_RETURN_107`, `home/NuvioCHomeReturn107.kt`). Carousel to rows no longer redraws both layers each frame (`CAROUSEL_LIGHT_107`).
- Continue Watching / Upcoming cards scroll cut text, premieres only for followed shows; Extra large cards, clock, offline card, poster glow, Grid hidden (`CW_*`, `CARD_SIZE_XL`, `NO_GRID_LAYOUT`, `ui/components/NuvioCCardSize.kt`).

## Search
- From upstream PR #4981, now our code: Modern and Default layouts, Modern rows use Home's card rules and peek, focused row names the query, top results and focus don't wait for every add-on (`SEARCH_*`, `ui/screens/search/SearchScreen.kt`, `SearchModernSupport.kt`). Official Discover is off everywhere (Explore replaces it).

## Explore (replaces Roulette)
- Sidebar page: shuffle card left (Movies / Shows, fanned real matches, live count, Shuffle / See all), filter rows right (Pool, Genres, Theme, Year, Rating, Language, Origin, Runtime, More filters); full-screen All filters; Genres panel, range popups; Saved filters per profile; Up / Down move between Movies / Shows and Shuffle / See all; See all grid with pills and Sort; No matches with Loosen; own icon (`EXPLORE_*`, `ui/screens/explore/`, `data/nuvioc/NuvioCExplore*.kt`).
- Start filter column spans the card top to bottom; All filters is solid, in two bands so every heading sits on one line (What / When and how good / Availability, then Where from / Who / Now set) (`EXPLORE_ALL_BANDS_97`); See all uses the official markers (watched tick on films first, else library bookmark) (`EXPLORE_*_94`).
- Rating trust: a minimum Rating (or See all sorted by rating) also needs enough TMDB votes for the score to hold up after a weighted correction (films about 100 x (bar - 6.3), shows 60 x (bar - 7.0), half before 1980), so few-vote titles with inflated scores drop out (`EXPLORE_RATING_TRUST_100`, `data/nuvioc/NuvioCExploreQuery.kt`).
- A sidebar visit starts fresh but keeps the last Pool pick (one-shot `NuvioCExploreVisit` mark); region and Reset hidden picks (this profile's 30-day list, `EXPLORE_RESET_105`) in Settings > Layout > Explore; kept from Roulette: `NuvioCRouletteRefine.kt`, `NuvioCSpinHistory77.kt`, the poster reel (`REEL_*`, `ui/components/NuvioCPosterReelV65.kt`).

## Calendar and Activity
- Calendar (List / Month) is fully Nuvio C's: TVDB, Trakt, MDBList and TMDB Coming Soon sources, Extended switch, Coming Soon filters, bells shared with details, reminder pop-up, art fallbacks, Dropped / On hold shows leave it; time zone picker with a Suggested row from the connection (`core/nuvioc/NuvioCZoneSuggest90.kt`); Home Upcoming row (`CALENDAR_*`, `UPCOMING_*`, `core/calendar/`, `ui/screens/calendar/`).
- Activity page after Library: play history by day in Calendar's List look, side card with clearlogo (a late logo fades in over the name, `ACTIVITY_LATE_LOGO_93`), filter and month jump, Hide / Remove, play log on this TV; Library's Watched list retired; whole-history profiles (Nuvio Sync only) merge by id index off the main thread (`ACTIVITY_FAST_103`) (`ACTIVITY_*`, `LIBRARY_NO_WATCHED`, `ui/screens/activity/`, `data/nuvioc/NuvioCActivityRepository.kt`).

## Taste
- Called Insights on screen (`INSIGHTS_106`; code and data keep the name Taste). Per profile: Overview / Stats / Wrapped, range pills, every card opens a page, faces open a list; the old Discover opens from "Picks for you"; list titles share one size on one line (`TASTE_*`, `ui/screens/taste/`, `data/nuvioc/NuvioCTaste*.kt`). Background blurred once (`INSIGHTS_BACKDROP_106`).
- Round 107 (`INSIGHTS_107`): New shows tile in place of Picks for you, range named under every title, Up lands on the open tab, faces sized by count, recounted behind the page when older than 5 minutes. Ratings come from Trakt, Simkl, MDBList and this TV, newest wins, one per title (`RATINGS_ALL_107`, `NuvioCRatingService.allRated`, `core/nuvioc/NuvioCRound107Rules.kt`).

## Library, Collections, Cast
- Official status tabs since beta.7, plus Random pick, poster fallback, TMDB names for nameless history titles (`LIBRARY_*`, `data/nuvioc/NuvioCTitleNames.kt`).
- Library page (`ui/screens/library/NuvioCLibraryBar95.kt`): fixed header above the poster grid (title line "Library  <source> · <list>" with Saved / Cloud right; List, Type, Sort, Genre, Year, Watched pills on one row; labelled Random pick / Sync / Manage lists under them), so focus never moves the page;
- Library grid: 6 posters across, each filling its column, focused title with its year on one line (`LIBRARY_TITLE_105`); Down from the bar lands on the first poster (`LIBRARY_DOWN_FIRST_105`); opening the page focuses the first poster; held keys stop at bar ends and grid edges (`LIBRARY_SLIM_95`, `LIBRARY_STATIC_97`, `LIBRARY_GRID7_97`, `LIBRARY_FOCUS_FIRST_97`).
- Library and Explore See all share one header: title, pills, then the focused name with year and genre left and buttons right (`GRID_HEADER_106`, `NuvioCFocusedTitle106`). Library: Back from a poster goes to the List pill, Back again leaves (`LIBRARY_BACK_106`); Cloud Refresh is a pill (`CLOUD_REFRESH_PILL_106`).
- Add-to-lists panel: source pill tabs on top (Library source first, accent dot, tick count), one list column that scrolls in its own box past five, "In N lists", focus opens on the first list (`LIST_PICKER_95`, `ui/components/posteroptions/NuvioCListPicker95.kt`). Collections: add-on meta first, watched ticks on TMDB-sourced posters (`ui/screens/collection/FolderDetailViewModel.kt`).
- Cast page: acting credits with characters, undated first; small photo and biography, type pills, Sort pill, one info line (year, role, "S1 E3" for guest parts), bigger posters (`FILMOGRAPHY_106`, `ui/screens/cast/NuvioCCast106.kt`, `core/tmdb/NuvioCFilmography.kt`). Landscape-poster mode keeps the older page.
- Round 107: posters 136 x 204 dp, the biography opens with the filmography sliding away, one text size (`FILMOGRAPHY_107`).

## Service health (Add-ons page)
- Card opening a summary page: your add-ons, debrid, trackers, websites as Working / Down; sources in order (status pages you add, This TV last), held 5 min per profile; own locked-down HTTP client (`HEALTH_*`, `ADDON_HEALTH`, `core/nuvioc/health/`, `ui/screens/addon/NuvioCHealth*.kt`).

## Sidebar, profiles, start-up, look
- Sidebar styles Classic / Modern / Fade (compact, darker) (`SIDEBAR_*`, `src/NuvioCFadeSidebar.kt`). Modern is Prism in the code; official's own Modern is no longer offered (`SIDEBAR_MODERN_IS_PRISM_105`). Prism: the proposed official Modern rework (issue #5304) ported whole: one glass surface morphs page pill <-> menu, accent focused item, profile header opens an in-sidebar picker (PIN prompt, Add Profile), see-through grey or optional GPU blur (`:sidebar-renderer` module), no header clock, sidebar pages switch with no transition (`SIDEBAR_PRISM`, `src/NuvioCPrism*.kt`).
- Prism round 102: no Supporter+ badge (`PRISM_NO_BADGE_102`); picker focus ring outside the avatar, others dimmed, name in accent, spacing so rings never touch (`PRISM_PICKER_RING_102`); blur only while open, closed pill grey (`PRISM_BLUR_OPEN_ONLY_102`); rows move in layout / draw, no shadow mid-morph (`PRISM_LIGHT_FRAMES_102`); quarter-size first blur step (`PRISM_BLUR_LITE_102`).
- Prism round 105: glass drawn from values read while drawing (`PRISM_GLASS_DRAW_105`, `src/NuvioCPrismGlass105.kt`), profile switch behind a fading cover with no spinner (`PRISM_SWITCH_SMOOTH_105`), brighter picker (`PRISM_PICKER_BRIGHT_105`).
- Prism at rest is a 22 dp icon in the side margin, level with the page titles, no label; Left grows it into the menu (`PILL_MARGIN_106`). Page titles show again and Settings has one (`PAGE_TITLES_106`).
- With the pill hidden, Settings takes the full height (`SETTINGS_FULL_107`). One title look on every page (`PAGE_TITLE_LOOK_107`, `ui/components/NuvioCPageMargin.kt`).
- Settings descriptions get a closing full stop when drawn (`SETTINGS_STOPS_106`). "Add-on" and "show" wording for official's English texts: `app/src/full/res/values/nuvio_c_wording.xml`, written by `scripts/nuvio-c-wording.py` (rerun after a merge).
- Profile screen: one background picture per profile per app start (`PROFILE_BG_LOCK_105`); profiles in a left column, TMDB background per profile with Netflix-style dithered shade, weather pill left of the clock in its look (Open-Meteo; city from the Calendar zone or Settings > Appearance), title block on the clock's edge (`PROFILE_*`, `ui/screens/profile/NuvioCProfile*.kt`, `core/nuvioc/NuvioCWeather90.kt`).
- Start-up: official launch animation, then our short splash; profiles drawn from the first frame (`STARTUP_*`, `core/nuvioc/NuvioCStartup*.kt`). Home waits for sync and pictures before showing (round 33 settle; the round 96 fast start is switched off).
- App fonts, logo sizing and contrast lift, focus rings matching shapes, 40 dp page margin (one rule in `ui/components/NuvioCPageMargin.kt`, `PAGE_MARGIN_105`), held keys stop at edges (`ui/theme/Type.kt`, `ui/components/NuvioCLogoSize.kt`, `ui/components/NuvioCHoldStops.kt`).

## Performance
- Player memory trim, fast player exit, start-up job queue, details rows cache window, OSD icon warm-up, named trace slices for perfetto (`core/NuvioCPerf.kt`, `core/NuvioCPlayerMemory.kt`, `core/nuvioc/NuvioCStartupQueue.kt`).
- Home: watched marks merged off the main thread (`WATCHED_OFF_MAIN_106`), background rows shown in batches (`HOME_BATCH_106`), no catalogue reload during a film (`HOME_HOLD_PLAYER_106`) (`ui/screens/home/NuvioCHomeLight106.kt`).

## Switched off (reverted, code still present: cleanup candidates)
- `DETAIL_FOCUS_LOG`: diagnostics only; turn on to trace a details focus bug over adb.
- `LIBRARY_WATCHED_LOCAL`, `HOME_RATINGS_BATCH`: official covers both since beta.7.
- `EXPLORE_TYPE_COUNTS`: owner dropped counts on Movies / Shows.
- `STARTUP_FAST_96`: owner reverted to the settled start (Home felt unsettled); round 33 sync and picture waits are back.

## Keeping this file true
Change the matching bullet in the same commit as the feature; describe what it does now, not its history. One line per bullet, about 400 characters at most. Update the Base line after each upstream merge.
