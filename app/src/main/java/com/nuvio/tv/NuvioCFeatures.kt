package com.nuvio.tv

// [fork] Nuvio C feature switches: one per tweak. `false` makes that part of the app behave
// exactly like official Nuvio (the fork's code stays in place but is never used).
//
// Switch one off without touching code: on GitHub, Settings > Secrets and variables > Actions >
// Variables, set NUVIO_C_OFF to a comma list of the names below (e.g. "osd_badges,subtitle_lift"),
// then run the Nuvio C build. The build robot flips those lines to false before compiling and the
// release notes list what was switched off. Editing a line here to `false` works too.
//
// To remove a tweak's code completely instead, revert its commits (see README / nuvio-c-setup).
object NuvioCFeatures {
    /** Player: title logo top-left of the controls. */
    const val OSD_LOGO = true
    /** Player: resolution / HDR / audio / size badges bottom-right of the controls. */
    const val OSD_BADGES = true
    /** Player: subtitles move up above the controls while they are open. */
    const val SUBTITLE_LIFT = true
    /** Player: after a panel (subtitles, audio, sources…) closes, focus returns to its button. */
    const val FOCUS_RETURN = true
    /** Player: thinner YouTube-style seek bar and taller bottom shadow. */
    const val SEEK_BAR_STYLE = true
    /** Player: no year under series titles (movies keep it). */
    const val SERIES_NO_YEAR = true
    /** Player: "via <source>" line hidden while paused. */
    const val HIDE_VIA = true
    /** Player: year filled in for titles opened from Continue Watching. */
    const val YEAR_BACKFILL = true
    /** Simkl: AUTH V2 device login with automatic token renewal (off = official PIN login). */
    const val SIMKL_V2 = true
    /** Details page: Nuvio C layer on official "Play in Background" trailers (off = official as shipped). */
    const val BACKGROUND_TRAILERS = true
    /** Details page: "Play Trailer Muted" setting for background trailers (off = always muted). */
    const val BG_TRAILER_SOUND_TOGGLE = true
    /** Details page: one Back stops the background trailer and leaves the page (off = two presses). */
    const val BG_TRAILER_BACK_EXITS = true
    /** Details page: no background-trailer countdown for titles you've started or watched. */
    const val BG_TRAILER_SKIP_WATCHED = true
    /** Trailer screen: player-style seek bar. */
    const val TRAILER_SCREEN_BAR = true
    /** Trailer screen: small title logo bottom-left while the trailer plays with sound. */
    const val TRAILER_SCREEN_LOGO = true
    /** Trailers: IMDb backup when YouTube rate-limits. */
    const val IMDB_TRAILER_BACKUP = true
    /** Player: subtitles and controls at 60% brightness while HDR / HLG / Dolby Vision plays. */
    const val HDR_DIM = true
    /** Player: add-on / provider line and the release filename at the bottom of the loading screen. */
    const val LOADING_FILENAME = true
    /** Player: a "stream" that is really a short error clip is paused and the Sources panel opens. */
    const val PLACEHOLDER_CHECK = true
    /** Player: the next episode starts without the 3-second countdown when you press Next (round 44: unattended auto-play keeps the countdown, see AUTOPLAY_COUNTDOWN). */
    const val NEXT_EP_NO_COUNTDOWN = true
    /** Player: controls stay up 8 s after opening (3 s after a seek). Off = 3 s always. */
    const val OSD_TIMEOUT = true
    /** Player: Start over button right after Play/Pause. */
    const val START_OVER = true
    /** Cast page: real filmography (no talk shows / "Self" credits) with the role or job under each title. */
    const val CAST_ACTING_ONLY = true
    /** Cast page: Back past the first filmography title jumps to the first one (like official home rows). */
    const val CAST_BACK_TO_FIRST = true
    /** Player: focus returns to the player when the focused Skip Intro button hides (official loses it). */
    const val SKIP_INTRO_FOCUS = true
    /** Details page: Shuffle / random episode is a round icon button next to Play, same size, colour and focus as Watched / Rate / Trailer (white with a stop icon while shuffle is on). */
    const val SHUFFLE_BUTTON_SIZE = true
    /** Player: HDR read from the video's own header (and mpv's gamma) too, so HDR titles whose file/name don't say so still get the badge and HDR dim. */
    const val HDR_DECODED = true
    /** Details page: the hero keeps the MDBList ratings line's space while it loads (no jump when it lands). */
    const val HERO_RATINGS_SPACE = true
    /** Player: Skip Intro and the next-episode card sit 16 dp above the seek bar while the controls are open (never overlap or clip). */
    const val SKIP_ABOVE_SEEK = true
    /** Player: the focused control's name (and current subtitle / audio track) shown small under it. */
    const val OSD_FOCUS_LABEL = true
    /** Appearance: 12 extra app fonts in the font picker (Google Sans Flex, Manrope, Figtree, Geist…). Off = official three. */
    const val EXTRA_FONTS = true
    /** Subtitles: "Prefer SDH subtitles" setting (embedded tracks only, off until you turn it on). */
    const val PREFER_SDH = true
    /** Details page: Creator and Cast / Ratings / More like this tabs drawn as season-tab pills. */
    const val DETAIL_TABS_PILLS = true
    /** Details page: Rate button (1-10) sent to Trakt and / or MDBList, one way, remembered on this TV. */
    const val DETAIL_RATING = true
    /** Library: read-only "Watched" tab for Trakt and MDBList (newest first, Movies / Series filter); Simkl's Completed tab is named Watched. */
    const val LIBRARY_WATCHED = true
    /** [fork] round 58 clean_icons_larger: right group glyphs 60% -> 72% of the 32 dp button; button, focus circle and pill unchanged. */
    const val CLEAN_ICONS_LARGER = true
    /** [fork] round 58 taste_v58: New releases without ring, wider Discover posters, Languages card in Stats, Wrapped re-laid, This month first and default, early-month hint. */
    const val TASTE_V58 = true
    /** [fork] round 59 taste_v59: long names get two lines (Top show, Biggest day, New releases, list rows), Wrapped chart headroom and "11 Nov" dates, Stats bottom strip as four aligned cards. */
    const val TASTE_V59 = true
    /** Subtitles: "Font" picker (player subtitle style panel and Settings) with the app's extra fonts. Off = official default font. */
    const val SUBTITLE_FONT = true
    /** Profile screen: official layout without "Who's watching?", the hold hint, star and Primary text; Add Profile as a button under the profiles. Manage profiles stays official. */
    const val PROFILE_CLEAN = true
    /** Home and collection folders: small clock top-right (like Plex). Not in the player (it has its own). */
    const val BROWSE_CLOCK = true
    /** App font everywhere: the player's Episodes and Sources panels (and other Material 3 text) follow Settings > Appearance > Font. Off = those stay on the system font. */
    const val FONT_EVERYWHERE = true
    /** Lists (subtitle style, Episodes / Sources panels, file picker, settings): room so a focused item's ring and zoom are never cut at the list edge. */
    const val FOCUS_ROOM = true
    /** Home / collection folders (Modern) and details page: one hero spec (260 × 90 dp logo, 13 sp synopsis to half the screen, home 5 lines, darker home fade). */
    const val HERO_SPEC = true
    /** Details page: the last rows (network / production) scroll the page to its end in one normal move (official stops short, then nudges). */
    const val DETAIL_SCROLL_END = true
    /** Details page: a movie collection always gets its own row (official puts it in the tabs when there are 3 tabs or fewer). */
    const val COLLECTION_OWN_ROW = true
    /** Details page: a director (or writer) who also acts is listed under crew and in the cast (official drops the acting credit). */
    const val DIRECTOR_IN_CAST = true
    /** Focus ring always matches the focused item's shape: round subtitle colour swatches, add-on / catalog order buttons (incl. the disabled first / last arrows). */
    const val FOCUS_RING_SHAPE = true
    /** Clearlogos (Home / collections, details, player OSD) sized to the same visual weight, Apple TV style: wide logos wide and short, tall ones compact. */
    const val LOGO_WEIGHT = true
    /** 40 dp side margin on Home / collections (official 52) and the details page (official 48). */
    const val PAGE_MARGIN_40 = true
    /** Clearlogos (Home / collections, details, player OSD, trailer screen): black parts lifted to white so they show on the dark background (My Spy); dark coloured logos get a thin light outline instead. Bright coloured letters with a dark stroke or bevel (Spider-Man: Brand New Day) are left as they are. */
    const val LOGO_DARK_LIFT = true
    /** Details page: a background trailer ending leaves focus where it is (official sends it to Play and scrolls to the top). Full-screen trailers still return to Play. */
    const val BG_TRAILER_KEEP_FOCUS = true
    /** Details page: focus and layout stay put while scrolling (no jump to Play when the hero comes back into view or after a cast / filmography page, no synopsis slide when the logo or ratings land), and the last rows ease to the page end. */
    const val DETAIL_FOCUS_STABLE = true
    /** Home / collections: synopsis up to 5 lines with even line lengths; of the three widths (official, ours, ours + 80 dp) the one needing the fewest lines wins, so the logo keeps its height (a synopsis of 2 lines or less stays narrow); the logo keeps at least 48 dp. */
    const val HOME_SYNOPSIS_FIT = true
    /** Clearlogos: transparent borders trimmed when the logo loads, so sizing uses the visible logo (padded TMDB logos looked small). */
    const val LOGO_TRIM = true
    /** Player: Next / auto-play shows the episode name the details page had (your meta add-on), never a blank or the previous episode's. Round 7: when no details page left names (Continue Watching, app restarted) the player looks them up itself: your meta add-on by IMDb id, then TMDB, names only. */
    const val NEXT_EP_TITLE = true
    /** Player OSD: badges in a row under the title block (movies: "Title (2008)" with the year in the title), file size on a solid light tile. Off = badges bottom-right as before. */
    const val OSD_BADGES_LEFT = true
    /** Player: Start over button uses a simpler restart icon (one unbroken arc with its arrow head, Shuffle's line style). */
    const val START_OVER_ICON = true
    /** Player: Netflix-style pause screen replaces official's (same trigger and keys): screen darkened a little, "You're watching" + logo + episode line on the left, clock, slim progress line with "Paused · ends at". */
    const val PAUSE_SCREEN_C = true
    /** Details page: the TMDB tagline between the logo and Play (one line, two if long; hidden while a trailer plays). Needs TMDB enrichment on; add-on meta is untouched. */
    const val DETAIL_TAGLINE = true
    /** Collections: with TMDB Basic info off, TMDB-built collections take the hero description from your meta add-on (like the details page); logo, backdrop and the rest stay TMDB-enriched. */
    const val FOLDER_ADDON_DESCRIPTION = true
    /** Details: coming back from the sources / player to a title opened from More like this, a cast page or a company page keeps that page as it was (official throws it away and loads it again). */
    const val NESTED_DETAIL_KEEP = true
    /** Profile screen (with profile_clean): the profiles in one column on the left, names beside the avatars, same cards; the rotating background stays clear. Off = clean row in the middle. */
    const val PROFILE_LEFT = true
    /** Home hero carousel (Classic, Grid, Featured): changes slide after 10 s without a key press, also while it has focus (official only moved when unfocused, so it sat still at app start); keeps the same title when the list refreshes; stops while the app is in the background. */
    const val HERO_AUTOADVANCE = true
    /** Home: fourth layout "Featured" in Settings > Layout: a full-screen carousel (Play / Details) from your hero catalogs on top of Modern home; Down shows the rows, Up on the first row returns. Stored as Modern + a flag, so official installs on the account just show Modern. */
    const val HOME_FEATURED = true
    /** Featured home: Down focuses the first card of the first row at once (the 260 ms slide runs underneath, keys work during it). Off = focus waits for the 380 ms slide to end. */
    const val FEATURED_FAST_FOCUS = true
    /** Clearlogos (with logo_weight): square and tall logos get up to 25% more area and a taller height cap (1:1 logo: Home 140, details 92, OSD 68 dp tall; was 110 / 64 / 52), so they no longer look small next to wide ones. Wide logos unchanged. */
    const val LOGO_TALL_BOOST = true
    /** Collections (Follow home layout = Modern): MDBList ratings for a row land in one screen update instead of one per title (official redrew the whole folder 20-40 times per row move). */
    const val FOLDER_RATINGS_BATCH = true
    /** Details page rows (cast, more like this, collection, trailers, companies) and cast page filmography: holding Left / Right steps one card per 80 ms, like official Home and collections, so a fast scroll no longer stalls. */
    const val DETAIL_ROW_THROTTLE = true
    /** Home hero carousel (Featured, Classic, Grid): 18 titles from your hero catalogs instead of official's 7, a new random pick and order on every app launch, mixed across catalogs (official took the same 7 by a fixed hash, so it showed the same few all day). Order stays put within a run. */
    const val HERO_POOL_SHUFFLE = true
    /** Featured home: the carousel only moves forward by hand. Left from Play opens the sidebar on every title (no stepping back); Right from the arrow still goes to the next title and loops from the last to the first. Off = Left on Play steps back a title (except on the first). */
    const val FEATURED_RIGHT_ONLY = true
    /** Details background trailer: no stutter while moving around as it starts. The black-bar check (official, a GPU read-back on the UI thread, dearer on HD trailers) waits while a key was pressed in the last 0.9 s and stops after 10 clean frames with no bars. Off = official sampling. (Hero dim, backdrop crossfade and scroll state now redraw at draw time in both cases.) */
    const val BG_TRAILER_SMOOTH = true
    /** Details page: moving between sections (hero, seasons / episodes, cast and the rows below) no longer rebuilds the whole page. Official rebuilt it on every episode focus, every change of D-pad direction and when the hero scrolled away; Up into the hero / back to the episodes now uses the page's normal scroll motion. Off = official. */
    const val DETAIL_SECTION_SMOOTH = true
    /** Pill buttons (details Play / Resume, Featured Play and Details): on focus they grow by the same 2.4 dp per side as the round buttons, so the gap to the next button stays even (~8 dp). Official 1.1x zoom made a wide pill swallow the gap. */
    const val PILL_FOCUS_GROWTH = true
    /** Continue Watching: the shuffle badge on a shuffled series uses the Nuvio C line shuffle icon (same as the details Shuffle button). Off = official Material icon. */
    const val CW_SHUFFLE_ICON = true
    /** App font on every text style: the ambient screen title, stream screen headings, collection folders and some dialogs used the system font (official left two text styles out of the font setting). Off = official. */
    const val FONT_ALL_STYLES = true
    /** Featured carousel: "#3 in Top 20" line above the logo (titles from a top / trending / popular hero catalog, ranks 1-20, top-10 tile for 1-10) and a NEW / NEW SEASON chip (aired in the last 60 days). From catalogs and TMDB data already loaded, no extra requests. */
    const val FEATURED_BADGES = true
    /** Featured carousel: a title opened with Details (or Play without Continue Watching) shows its own backdrop while the details page loads. Before, the page opened on the first Continue Watching card's picture (Modern's hidden hero) and then switched. */
    const val FEATURED_SEED = true
    /** Hero carousel timer (Featured, Classic, Grid): a key press restarts the 10 s wait without redrawing the carousel (it counted presses in screen state, so every press rebuilt the carousel). Off = previous counter. */
    const val IDLE_TIMER_LIGHT = true
    /** Featured home: while you browse the rows the hidden carousel is not kept built, so Home updates (ratings, Continue Watching, hero enrichment) no longer rebuild it each time. Up / sidebar Home builds it again before it slides down. Off = carousel always built. */
    const val FEATURED_ROWS_LIGHT = true
    /** Player: official's subtitle lift (Skip Intro, next-episode card, seek-only bar) no longer rebuilds the whole player screen each time it moves; only the Nuvio C lift reacts, and mpv is re-told only on 2 px steps. Off = previous wiring. */
    const val PLAYER_LIFT_LIGHT = true

    // ---- Round 14 (2026-10-21): stability and smoothness, measured over adb on the TCL C655 ----
    /** IMDb trailer backup without a hidden browser: one request to IMDb's own data service. The browser's renderer was killed for memory during 4K playback and took the app with it (the crash at ~80% of an episode). Also: no IMDb lookups at all while the player is open. Off = no-op (the browser code is gone). */
    const val IMDB_NO_BROWSER = true
    /** Player open: the in-memory picture cache is cut to a quarter (refills as you browse). Frees memory for 4K playback on the 2 GB TV. */
    const val PLAYER_MEMORY_TRIM = true
    /** The shared trailer player is not rebuilt behind the full-screen film (only post-play, which asks explicitly). */
    const val TRAILER_POOL_GUARD = true
    /** Subtitle lift: bottom subtitles move above the OSD in one step when it opens (and back when it closes) instead of a 200 ms slide that redrew the whole subtitle area twice every frame. */
    const val OSD_LIFT_SNAP = true
    /** OSD focus label (the button name under the focused button): only the focused button carries the text measurer, timer and draw step; the other buttons add nothing. */
    const val OSD_FOCUS_LABEL_SHARED = true
    /** Featured carousel only: synopsis up to six lines (was five), same width. The text block can't rise above a 40 dp top margin; when a tall logo, tagline, rank line and ratings leave less room, the synopsis drops lines (never under three) instead of anything being cut off. */
    const val FEATURED_SYNOPSIS_SIX = true
    /** Player OSD: the Watch Party button sits in the hidden More row like speed and aspect ratio; while a party is running it shows in the main row (highlight colour) so you can see it and leave quickly. */
    const val PARTY_IN_MORE = true
    /** Featured home: sidebar Home from deep in the rows brings the carousel back the same way Up from the first row does, so the Continue Watching row in the peek strip isn't left in its enlarged look with its title cut off. */
    const val FEATURED_HOME_CLEAN = true
    /** Source picker (source screen, player Sources and Episodes panels): with only one source the "All" tab is hidden; Refresh and the source's tab stay. A second source brings "All" back. */
    const val SINGLE_SOURCE_NO_ALL = true
    /** Trakt: a failed token refresh only removes the login when Trakt clearly says it's dead (invalid_grant and similar); a 403, server error or rate limit keeps it and retries later. The reason for the last disconnect shows under Trakt in Settings > Tracking (and in logcat, tag NuvioCTrakt). Official wiped the login on any 400 / 401 / 403. */
    const val TRAKT_KEEP_LOGIN = true
    /** Featured home: sidebar Home also makes Continue Watching (first row, first card) the remembered spot, so the carousel's peek shows Continue Watching instead of the catalog you came from. */
    const val FEATURED_HOME_TOP = true
    /** Featured carousel: at most three MDBList ratings (first three in your rating order), like Modern's hero. */
    const val FEATURED_TOP3_RATINGS = true
    /** Featured carousel: five-dot page indicator that slides along (edge dots smaller) instead of one dash per title. */
    const val FEATURED_DOTS_FIVE = true
    /** Calendar: follows the titles in your library, fetches episode and release dates (Trakt, TVmaze, TMDB) and fills the Upcoming row ("Calendar in Upcoming"). Off = none of the calendar runs. */
    const val LIBRARY_CALENDAR = true
    /** Calendar page in the sidebar (needs LIBRARY_CALENDAR). */
    const val CALENDAR_PAGE = true
    /** Calendar bells: per-title reminders shown as a card on Home and a corner message (needs LIBRARY_CALENDAR). */
    const val CALENDAR_BELLS = true
    /** Upcoming row cards from the Calendar read like official's: Today/Tonight with the time, Tomorrow, In 2 Days to In 7 Days, then the date. Off = the first version's weekday names. */
    const val CALENDAR_IN_DAYS = true
    /** Calendar "Start in" setting (Settings > Layout > Calendar): Last used (default), List, Week or Month. Off = always Week, as in the first version. */
    const val CALENDAR_START_VIEW = true
    /** Calendar: Back from any card jumps to the List / Week / Month buttons (Back again leaves), Up onto the buttons always lands on the current view's button, Down from them returns to the card you left. Off = the first version's focus. */
    const val CALENDAR_TAB_FOCUS = true
    /** Calendar Week view: no star rating in the info block above the days (genre, network, runtime stay). Since round 18 also covers the List view's info panel. */
    const val CALENDAR_WEEK_NO_RATING = true
    /** Details page plus button: click opens the library list picker, press-and-hold does the one-step add/remove to your default library (official: the other way round). */
    const val DETAIL_PLUS_PICKER = true
    /** English only: the APK leaves out the app's and its libraries' other languages (localeFilters "en" in app/build.gradle.kts, which reads this line). Smaller APK; no effect on speed or memory. */
    const val ENGLISH_ONLY = true
    /** In-app updater: Nuvio C opens itself again once an update you confirmed is installed (only after in-app updates, within 15 min). Since beta.8 the install itself is official's (APK + its embedded compile profile in one session); automatic idle installs never reopen the app. */
    const val UPDATE_REOPEN = true

    // ---- Round 18 (2026-10-21) ----
    /** Calendar reminder popup (one title): Watch now / Open show / Later take the width their text needs, in a full-width row under the poster and text, so no label is cut off. The several-titles popup's Show / Film button gets a minimum width too. Off = the first version's layout. */
    const val CALENDAR_REMINDER_BUTTONS = true

    // ---- Round 19 (2026-10-22) ----
    /** Featured carousel on a cold start: Home's rows already sit in their place under the carousel, the carousel fades in once (about 0.3 s) when its first picture is ready (never waits more than 1.2 s), and its ratings line keeps its height until MDBList answers. Off = the carousel snaps in over the rows and its pictures pop in. */
    const val FEATURED_COLD_START = true
    /** Modern sidebar closing: starts at once (no 95 ms wait), one fade on one curve over 220 ms, the blur fades with the panel instead of switching off on the first frame, and the small pill fades in on the same curve. Opening is unchanged. Off = official. */
    const val SIDEBAR_CLOSE_SMOOTH = true
    /** Rate dialog: five stars with half steps (one Right press = half a star = one point, 1 to 10 as before) in a single focus stop, with "8/10 · Great" under it. Off = the round-12 row of ten numbered circles. */
    const val RATING_STARS = true
    /** Rate dialog: "Sync to Simkl" for movies and shows (Simkl stores your 1-10 score; a title not yet on your Simkl list is added to it). The details page star also lights up for titles you rated on Simkl. */
    const val RATING_SIMKL = true
    /** Calendar: only dated releases. List view drops the "No date yet" group (returning / in production shows), and List, Week and Month drop cinema-only film rows (films show from their digital release). Off = the first version's lists. */
    const val CALENDAR_DATED_ONLY = true
    /** Search: the empty screen says "Enter at least 2 characters" without "Discover is disabled." in front. */
    const val SEARCH_NO_DISCOVER_COPY = true
    /** Nuvio C's own settings (the toggles and choices in its settings screens) travel with your Nuvio account's settings, so a new TV signed in to the same profile gets them. Stored as one extra entry inside official's settings sync; the TV's own copy always wins when the cloud has none. */
    const val NUVIO_C_CLOUD_SETTINGS = true

    // ---- Round 20 (2026-10-22, on official 1.1.0-beta.8) ----
    /** Rate dialog: tracker rows 48 dp (was the settings row's 62 dp, which left the label and switch sitting high) and tighter gaps, so three trackers, Remove rating and Save fit on a 1080p TV; the tracker list scrolls if it ever grows. Off = round-19 layout. */
    const val RATE_DIALOG_FIT = true
    /** Modern sidebar: a page picked from the sidebar (Search, Discover, Library, Calendar, Settings) is built once the sidebar has closed (about 0.24 s), then fades in over 0.15 s, instead of being built during the close and its blur. Home and Back are untouched. Off = official timing. */
    const val SIDEBAR_PAGE_SMOOTH = true
    /** Official's "HDR / Dolby Vision subtitle style" (beta.8) is hidden from Settings and never applied, so subtitles are only ever dimmed once, by Nuvio C's HDR dim. Off = official's setting is back. */
    const val NO_OFFICIAL_HDR_SUB_STYLE = true

    // ---- Round 21 (2026-10-23) ----
    /** Settings > Layout > Card width gets "Extra large" and "Huge" after Large. Home only, each layout its own size (see NuvioCCardSize); Modern / Featured rows tighten at those sizes so the next row still peeks. Library, Discover and folders stay at Large. Off = the two presets are gone and a saved 156 / 172 is drawn at its raw width like official. */
    const val CARD_SIZE_XL = true
    /** Modern / Featured Home: the hero text block (synopsis width) never grows past its width at the Large card size, so Extra large / Huge don't widen it. Smaller sizes are unchanged. */
    const val HERO_WIDTH_CAP = true
    /** Grid home layout hidden: gone from Settings > Layout and the first-run picker, and a profile saved as Grid opens as Classic (read only, never written back, so another TV on Grid keeps it). Grid's code stays in place untouched for clean official merges. Off = Grid is back. */
    const val NO_GRID_LAYOUT = true
    /** "Prefer IMDb Trailers" removed from Settings and never applied: trailers are YouTube first, IMDb only as the backup when YouTube rate-limits (imdb_trailer_backup). The stored choice and its cloud entry are left alone. Off = the toggle is back. */
    const val NO_PREFER_IMDB = true
    /** Profile screen opening (not Manage profiles): the background fades up from black while settling from 106% to 100%, and the profiles drop into place one after another, 60 ms apart (about 1 s in all, once per visit, after the background is known, max 0.6 s wait). Transform and fade only, nothing runs afterwards, keys work from the first frame. Off = official (no intro). */
    const val PROFILE_INTRO = true
    /** HDR dim fix: the full-screen player layers (audio and subtitle panels, media info, pause screen, buffering spinner) dim only their own pixels. Before, their dim pass also darkened whatever was under them, so the OSD fading out behind a just-opened panel changed brightness mid-fade (and subtitles were dimmed twice while one was open). Costs one layer while such a panel is on screen. Off = round-14 behaviour. */
    const val HDR_DIM_ISOLATED = true

    // ---- Round 23 (2026-10-23) ----
    /** Calendar: MDBList's own release calendar (Settings > Layout > Calendar > "Use my MDBList calendar", on by default) when signed in to MDBList. Its titles (from Preferences > Calendar on mdblist.com) are followed and its dates used; TVmaze still adds air times. Asked every 6 h and a few seconds after anything is added to or removed from a library. Off = the first version's sources only. */
    const val CALENDAR_MDBLIST = true
    // ---- Round 30 (2026-10-26) ----
    /** Calendar: a "coming soon" list from TMDB (Settings > Layout > Calendar > "Show coming soon titles", on by default), for films and shows, no MDBList needed. Window of 30 days from tomorrow; films with a cinema or digital release in your region and some buzz; English-language new shows and season premieres, without kids, news, reality, soap and talk shows. Calendar only, never the Upcoming row. A title MDBList's calendar also lists is shown once. Asked every 6 h. Off = no coming-soon titles. */
    const val CALENDAR_TMDB_SOON = true
    /** Calendar: a title saved in a library (or listed by MDBList's calendar) is never dropped for being removed from Continue Watching or for an old watch; over the 300-title cap, titles with something still ahead and saved ones go first. MDBList's saved data is loaded before it is read. Off = the first version's rules. */
    const val CALENDAR_LIBRARY_WINS = true
    /** Calendar: one log block (tag CalendarRefresher, "followed N") naming every followed title and where it came from, written only when that list changes. Off = no block. */
    const val CALENDAR_ORIGIN_LOG = true
    /** Upcoming row: only releases still to come; an episode or film that is out leaves the row (the Calendar's Just aired still lists it). Off = the first version's "New" cards for the last 7 days first. */
    const val UPCOMING_FUTURE_ONLY = true
    /** Calendar press-and-hold menu (List and Week views): the same buttons as Home's poster menu. Off = the first version's pill rows. */
    const val CALENDAR_OFFICIAL_DIALOG = true

    // ---- Round 24 (2026-10-23) ----
    /** Calendar: titles found done (films out, shows ended) are remembered 30 / 90 days even after they leave the 300 list, so they stop winning their slot back every refresh. Off = done is only known while stored (titles rotate over the cap). */
    const val CALENDAR_DONE_MEMORY = true
    /** Calendar: over the 300-title cap, titles with a known date (MDBList calendar, stored dates, Continue Watching's upcoming episode) come right after belled ones. Off = round 23 order. */
    const val CALENDAR_DATED_FIRST = true
    /** Calendar: saved films from two or more calendar years ago are left out unless dated or belled (no re-releases). Off = followed like any saved film. */
    const val CALENDAR_OLD_FILMS_OUT = true
    /** Calendar art: MDBList's event backdrop is kept; a title known only by TMDB id gets its IMDb id from TMDB before asking add-ons, so it gets a backdrop, logo and opens normally. Off = round 23 art. */
    const val CALENDAR_MDBLIST_ART = true
    /** Library: an item whose source gave no poster (MDBList) shows the add-on's cached poster, else the poster by IMDb id, else TMDB's by TMDB id. Off = empty card. */
    const val LIBRARY_POSTER_FALLBACK = true

    // ---- Round 25 (2026-10-23) ----
    /** Upcoming row: releases up to 14 days ahead only; later ones are in the Calendar. Off = no limit. */
    const val UPCOMING_14_DAYS = true
    /** Upcoming row: a show you are behind on in Continue Watching shows its newest episode on its release day only ("New" once out). Caught up = Continue Watching shows it and Upcoming does not. Off = shows with something in Continue Watching are left out. */
    const val UPCOMING_RELEASE_DAY_NEW = true
    /** MDBList calendar: titles listed only for a favourite cast/crew member or as popular releases are in the Calendar only, never the Upcoming row; watchlist, in-progress and completed shows win. Off = all in both. */
    const val CALENDAR_MDBLIST_EXTRA_CALENDAR_ONLY = true
    /** Featured carousel cold start: opens on a title whose backdrop is already saved on the TV and waits up to 4 s for its backdrop and logo before fading in (was 1.2 s, then the slide showed on black for a few seconds). Off = round 23 reveal. */
    const val FEATURED_COLD_START_WAIT = true

    // ---- Round 26 (2026-10-23) ----
    /** Calendar: a refresh button after Week / List / Month; asks every source again (Trakt and MDBList calendars at once, titles airing around now refetched). The icon turns while a refresh runs. Off = no button. */
    const val CALENDAR_REFRESH_BUTTON = true
    /** Calendar: held or fast Left stops on the first card of a Week row, the week strip and the view buttons; one more press opens the sidebar. Off = Left runs straight into the sidebar. */
    const val CALENDAR_EDGE_BRAKE = true
    /** Calendar Month: Up / Down stay in the month (Up from the top row goes to the month arrows, then the view buttons); Left / Right wrap rows, only Left on the 1st or Right on the last day turns the month (held keys stop there); Right on the last column still goes to the day's list. Off = the first version's moves. */
    const val CALENDAR_MONTH_NAV = true
    /** Library: changing the list (or genre, year, watched filter) goes to the top and focuses the first poster, as a sort change does. Off = focus goes back to a poster remembered from the previous list. */
    const val LIBRARY_LIST_FIRST = true

    // ---- Round 26b (2026-10-24): smooth start-up ----
    /** Start-up screen stays until Home has settled (its first rows built and the app answering every frame for a moment), capped at 10 s after Home is ready, then fades out once. Remote keys are held while it shows. Off = it leaves as soon as Home is ready (official). */
    const val STARTUP_SETTLE = true
    /** No Android TV launcher channels: Nuvio C no longer publishes Continue Watching to the launcher, and no longer wakes every 15 minutes or at boot to refresh them (Projectivy doesn't show them). Off = official channels. */
    const val NO_TV_CHANNELS = true
    /** With STARTUP_SETTLE: on a cold start the start-up screen also waits for the account's start-up sync (full watched history and progress) to finish, so Home appears with nothing left to freeze it and Continue Watching current; capped at 15 s after Home is ready. Warm starts only fetch changes, so they barely wait. Off = settle on Home alone (10 s cap). */
    const val STARTUP_SETTLE_SYNC = true
    /** No crash reporting to the Nuvio team (Nuvio C crashes aren't theirs to fix; we read them over adb). Saves a blocking read at launch. Off = official setting decides. */
    const val NO_CRASH_REPORTING = true
    // Also round 26b, not a switch: release builds drop debug-level logging (proguard-rules.pro, "[fork] round 26b").
    // About 1,500 debug lines were written in the first 25 s of each launch; info, warning and error logs stay.

    // ---- Round 27 (2026-10-25) ----
    /** OSD badges: the Dolby Vision tile reads DOLBY VISION and Atmos reads DOLBY ATMOS (the tags behind them stay short for the HDR dim and badge rules); an IMAX tile when the release name says IMAX. Off = DV / ATMOS, no IMAX tile. */
    const val OSD_BADGE_NAMES = true
    /** Details page: the focused round button (library, watched, rate, trailer, shuffle) shows its name just above it for 2.5 s, like the player's buttons; the logo / tagline sit 7 dp higher to make room, nothing below moves. Off = no names. */
    const val DETAIL_FOCUS_LABEL = true
    /** Source picker: with one source (the "All" tab hidden), Up from the first stream and Down from Close land on that source's tab, so the tabs and Refresh can be reached again. Off = round 14 behaviour (focus went nowhere). */
    const val SINGLE_SOURCE_CHIP_FOCUS = true
    /** Library: Down from the list pickers or the Manage lists / Sync row always lands on the first poster (official picked whichever poster sat below the control). */
    const val LIBRARY_DOWN_FIRST = true
    /** Library: a Random pick button after Sync; it picks a title from what the page shows (list, type and filters), avoiding the last few picks, with Pick again and Open. Off = no button. */
    const val LIBRARY_RANDOM = true
    /** Profile screen: avatars and their rings 10% smaller (86 dp, 92 focused); names, gaps and layout unchanged. Off = 96 / 102 dp. */
    const val PROFILE_AVATAR_SMALL = true
    /** Ten more app fonts (Manrope, Figtree, Noto Sans, Nunito Sans, Public Sans, Schibsted Grotesk, Montserrat, Archivo, Familjen Grotesk, Bricolage Grotesque); the first five also as subtitle fonts. mpv gets only the chosen subtitle font. Off = round 3 font list. */
    const val MORE_FONTS = true
    /** Start-up: the profile screen dissolves into the start-up screen (300 ms) and Home fades in while settling from 104% to 100% (500 ms). Off = hard cut and plain 400 ms fade (official). */
    const val STARTUP_SETTLE_TRANSITION = true
    /** Start-up screen: just the still Nuvio logo, nothing animated (no halo, sweep or loader), so nothing can stutter while the app loads. Off = round 26c breathing halo. */
    const val STARTUP_STATIC = true
    /** Start-up: when the last launch went to the profile screen, the app opens straight onto it (black while the saved profiles load, at most 2 s), with no start-up screen flashing first; the start-up screen comes after the pick. Off = official (start-up screen first). */
    const val STARTUP_TO_PROFILES = true
    /** Home: the first 8 catalogs load in the order the rows appear (official: the first 4 in addon order), then the rest load quietly in the background, one at a time, never ahead of a row you're looking at; Classic looks 3 rows ahead. Idea from the first version. Off = official lazy loading. */
    const val HOME_CATALOG_SWEEP = true
    /** Stream badges: once start-up has settled (and whenever the pack changes) every imported badge logo is fetched and decoded once, so the sources list shows them all at once and nothing downloads during playback; badges use the app's TV-tuned connection (16 at a time, IPv4 first) and a failed one is tried again instead of staying blank. Off = official on-demand loading. */
    const val BADGE_PREFETCH = true

    // ---- Round 28 (2026-10-25) ----
    /** Calendar List: Just aired runs oldest day first, so the whole list reads in date order; "See all in Calendar" from a reminder lands on the newest Just aired row. Off = Just aired newest first. */
    const val CALENDAR_JUST_AIRED_ASCENDING = true
    /** After a movie you actually watched to the end (past the IntroDB end-credits marker, or the post-play threshold), its details page asks for your rating once with your usual rate dialog ("You just finished…", Not now / Save). Not when it's already rated, when you jumped to the end, or for a title already asked about. No change to where the player goes. Off = no prompt. */
    const val POST_PLAY_RATING = true
    /** Player: a Cast button in the main row (after Audio / Chapters, before Sources) when the title has cast. It opens a side panel like Episodes: for an episode, its guest stars first, then the series regulars; OK on a person shows a short bio and four known-for posters. Built only when opened; playback carries on. Off = no button. */
    const val OSD_CAST = true

    // ---- Round 31 (2026-10-29) ----
    /** Held Up / Down on long vertical lists (Settings, the player's Cast / About panel, Calendar, Roulette) moves one step per 112 ms instead of queueing moves until focus sticks. Left / Right untouched. Off = official. */
    const val LIST_REPEAT_GATE = true
    /** Running times from add-ons ("2hr37min", "157 min", "2h37m") shown as "2h 37m" in Roulette and the Calendar. Unknown formats are shown as given. Off = the add-on's text. */
    const val RUNTIME_FORMAT = true
    /** Home with no internet: a focusable "You're offline" card with Retry (Continue Watching from saved data stays focusable), and Home reloads by itself when the connection returns. Off = official. */
    const val OFFLINE_HOME = true
    /** Player sources panel: the playing source is also found by its file name, then add-on + name + size, so the Playing tag shows when a remembered source came back with a fresh link. Off = official matching. */
    const val PLAYING_TAG_MATCH = true
    /** Rate dialog: the Sync to Trakt / MDBList / Simkl lines show only for services that are connected. Off = round 19 lines. */
    const val RATE_CONNECTED_ONLY = true
    /** Player stats HUD redrawn as the first version's panel: on the right, grouped into Playback, Source (with the server the file streams from), Video, Audio, Network and System. Same HUD button. Off = the small list top left. */
    const val STATS_PANEL_RIGHT = true
    /** Night mode: Off / Light / Medium / Strong in the player's Audio panel and Settings > Playback > Audio; lifts quiet moments, loud ones stay as mixed, limiter on peaks. With passthrough, choosing a level plays that title through the app's own audio decoding at the same spot (Off goes back to passthrough). His Dialogue boost is not included. Off = no night mode. */
    const val NIGHT_MODE = true
    /** Player Start over button: first press starts over and the button's label offers "Previous episode" for 8 s; a second press in that time opens the previous episode. Films and first episodes only start over. Off = start over only. */
    const val START_OVER_PREVIOUS = true
    /** OSD audio badge: Dolby Digital and Dolby Digital Plus spelled out (short names if the badge line would not fit). Off = DD / DD+. */
    const val DOLBY_FULL_NAMES = true
    /** Settings > Playback > Player buttons: reorder the OSD buttons and choose main row or More. Off = the fork's fixed order. */
    const val OSD_BUTTON_ORDER = true
    /** Player Cast panel gets an About tab (synopsis, date, runtime, ratings, genres) next to Cast, from what is already loaded; remembers tab, person and scroll per title. Off = Cast only. */
    const val OSD_ABOUT_TAB = true
    /** Player loading screen: ratings (three MDBList ratings for films, IMDb for an episode) and the synopsis, three lines, under official's centred logo, which keeps a fixed box. Off = logo and file name only. */
    const val LOADING_SYNOPSIS = true
    /** Player Episodes panel: the episode's IMDb rating on its date line. Off = date only. */
    const val PLAYER_EPISODE_RATINGS = true
    /** Calendar Month: only the month on show (no peek of the next), wider grid inside the header arrows, day list 15% narrower; OK on a day moves to the day list. Off = the first version's month layout. */
    const val CALENDAR_MONTH_WIDE = true
    /** Calendar: Back no longer jumps to the List / Month buttons; Up from the top reaches them, Back leaves. Off = round 17 behaviour. */
    const val CALENDAR_BACK_LEAVES = true
    /** Calendar coming soon uses the Top 20 add-on's rules: US dates, first digital release (no cinema), real releases (US cinema run, streamer original or on a US service; major networks for shows), new shows, new seasons and shows back from a break, up to 5 pages, each title remembered 24 h, up to 60. Off = round 30 rules. */
    const val TMDB_SOON_TOP20_RULES = true
    /** Featured carousel: the rank number in a ranked catalog's label ("#3 · TOP MOVIES TODAY") in the accent colour. Off = one colour. */
    const val FEATURED_RANK_ACCENT = true
    /** Modern sidebar: a 45% dark layer fades in behind it while it's open. Off = official. */
    const val SIDEBAR_DIM = true
    /** Profile screen: solid check badge on the profile in use; "Choose a profile" heading above "Select a profile to continue". Off = no badge, official heading text. */
    const val PROFILE_CHECK = true
    /** Profile background: the next picture is downloaded in the background each launch and kept in the fork's own file, so the next cold open shows it at once; it is used once and never repeats the last one shown (falls back to a live fetch). Off = official loading. */
    const val PROFILE_BG_PRELOAD = true
    /** Home: focusing a film in Continue Watching shows its top three MDBList ratings like other Home items (series keep the episode's IMDb rating). Off = official. */
    const val CW_MDBLIST_RATINGS = true
    /** Details: the background trailer picks up where it was after the sources screen, and after Back from the full trailer (if you left before the end). Off = official restart. */
    const val TRAILER_RESUME = true
    /** Details: an Information block under the last row (films: theatrical and digital dates, runtime, budget, box office; shows: first aired, airing time, status, seasons). Films then show only the year at the top. Off = official. */
    const val DETAIL_INFO_BLOCK = true
    /** Details: a show's status badge ("ONGOING") reads the next episode's countdown when it has a date ("S5 E4 IN 3 DAYS", "TONIGHT 9:00 PM"). Off = official badge. */
    const val DETAIL_NEXT_EP_BADGE = true

    // ---- Round 32 (2026-10-29) ----
    /** Stats panel crash fix: passthrough read from the audio sink's own state (no DefaultAudioSink call from the UI thread), every sample guarded, and the panel waits until the loading screen is gone. Off = round 31 panel. */
    const val STATS_PANEL_SAFE = true
    /** Profile screen: the "Choose a profile" heading sits 40 dp lower, clear of the top edge. Off = round 31 place. */
    const val PROFILE_HEADING_DROP = true
    /** Profile screen: the in-use check badge sits on the ring's lower-right edge (follows the ring's focus growth), solid and drawn over it. Off = round 31 corner badge. */
    const val PROFILE_CHECK_EDGE = true
    /** Player loading screen: filename one size smaller, synopsis one step smaller. Off = round 31 sizes. */
    const val LOADING_TEXT_SMALLER = true
    /** IMDb ratings on the loading screen, the player's About tab and Episodes panel use the details page's IMDb logo and number. Off = yellow "IMDb" text. */
    const val IMDB_LOGO_EVERYWHERE = true
    /** Calendar Month keys: Right on the last column and Left / Right at a row end stay in the row; Left on the first column opens the sidebar (one press, not held); Back in the day list returns to the grid; Up from the top row lands on the nearer month arrow. Off = round 31 keys. */
    const val CALENDAR_MONTH_KEYS = true
    /** Calendar Month: only the weeks the month needs (4 to 6 rows) fill the height, less bottom padding. Off = always 6 rows. */
    const val CALENDAR_MONTH_FILL = true
    /** Player: "About & cast" is called "Details" (OSD label and Player buttons settings). Off = "About & cast". */
    const val OSD_DETAILS_LABEL = true
    /** Player buttons settings also list Play / Pause (main row only), Watch Party and Report. Off = round 31 list. */
    const val OSD_ORDER_ALL = true
    /** Player Details panel Back order: expanded bio, then person (focus back on them in the list), then the panel. Off = round 31 (one Back closes). */
    const val OSD_CAST_BACK_STACK = true
    /** Night mode: player control under Downmix, follows "Persist between sessions" (off = every session starts Off); the Settings row is an on/off switch under "Remember audio delay", off = no night mode in the player and the audio path left alone. Off = round 31 night mode. */
    const val NIGHT_MODE_V2 = true
    /** Details: held Down lands on the lowest row it can focus (not back up on comments / episodes) when the page ends on the Information block. Off = official landing. */
    const val DETAIL_HOLD_DOWN_LAND = true
    /** Details Information block without Runtime and Original language (shown elsewhere on the page). Off = round 31 rows. */
    const val DETAIL_INFO_TRIM = true
    /** Calendar coming soon: a show's "no" is kept 6 h instead of 24 h (a new season can be dated later in the day) and the reason is logged. Off = round 31. */
    const val TMDB_SOON_RECHECK = true
    /** Ambient screen logos sized by area like Home (small source logos scale up). Off = drawn at the image's own size. */
    const val AMBIENT_LOGO_SIZE = true

    // ---- Round 33 (2026-10-30) ----
    /** Player episode ratings (loading screen, Episodes panel): titles whose id isn't IMDb / TMDB (tvdb:, add-on ids) are looked up through TMDB like the details page, the meta add-on's own episode ratings fill gaps, and an empty ratings answer is kept 2 min instead of 30. Off = round 31 lookup. */
    const val PLAYER_EPISODE_RATINGS_FIX = true
    /** Profile screen: "Choose a profile" without the "Select a profile to continue" line under it, and a smaller gap (22 -> 10 dp) down to the first profile. Off = round 32 heading. */
    const val PROFILE_HEADING_TIGHT = true
    /** Player loading screen: the filename stays on one line, a notch smaller (11 sp), cut in the middle when too long so its start and end stay readable. Off = round 32 wrapping filename. */
    const val LOADING_FILENAME_LINE = true
    /** Details Information block as a two-column ledger (label left, value right, hairline above each line), like Apple TV. Off = round 31 three-column label / value grid. */
    const val DETAIL_INFO_LEDGER = true
    /** Calendar Month day list: the focused row's title, then its episode / time / network line, scroll when cut off, taking turns like the cast filmography; the big top tile's lines too. Off = ellipsized lines. */
    const val CALENDAR_DAY_MARQUEE = true
    /** Calendar pictures for titles with no art at all: a per-show tinted title card (network and a two-line name in big tiles, one line in thumbnails, gradient only in month tiles) instead of the grey placeholder. Off = grey placeholder. */
    const val CALENDAR_NO_ART_CARD = true
    /** Featured hero: the text is measured first and a tall or square logo shrinks to leave at least four synopsis lines (never under 64 dp tall); the tagline keeps to one line there. Off = logo first (round 15). */
    const val FEATURED_LOGO_YIELD = true
    /** Featured hero polish: the current page dot is a pill that fills until the next title (restarts on a key press); NEW / NEW SEASON as an outline chip; on a title change the logo, badges and synopsis fade up one after another. The timer already pauses while you're in the rows. Off = round 31 dots, solid chip, one fade. */
    const val FEATURED_POLISH = true
    /** With STARTUP_SETTLE: the start-up screen also waits until no picture is loading (Home's first rows have their posters) and the app has answered every frame for 1.4 s (was 0.9 s); meanwhile the first five rows' posters are fetched to disk. Caps 14 s, 20 s with the sync wait (were 10 / 15). Continue Watching and sync untouched. Off = round 26 settle. */
    const val STARTUP_SETTLE_IMAGES = true

    // ---- Round 34 (2026-11-08, on official 1.1.0-beta.13) ----
    /** Featured and Modern hero synopsis: when official's "Auto-scroll Descriptions" (Settings > Layout) is on and the text still doesn't fit the fork's lines, it scrolls like official (3 s wait, 3 passes); the Featured timer waits for the first pass. Toggle off or text fits = unchanged. Off = fork text always ellipsized. */
    const val DESC_AUTO_SCROLL = true
    /** Continue Watching / Upcoming show name: the meta add-on's name is used when the saved name looks like a release name ("Sweetpea S01E03", resolution or codec tokens); an add-on placeholder "Episode N" title becomes "Season N premiere" for a first episode, else nothing. Off = official (saved name first). */
    const val UPCOMING_NAME_GUARD = true
    /** Upcoming row: a card whose exact episode is already watched (watched history / progress) is dropped. Off = cards leave only when the air date passes. */
    const val UPCOMING_DROP_WATCHED = true
    /** Player Cast panel: TMDB's full show cast (aggregate credits, id resolved like the episode ratings) is the base list, the add-on fills gaps by name, and a name search only counts when the person's credits include this title. Off = round 29 (add-on list, plain name search). */
    const val OSD_CAST_TMDB = true
    /** Player audio and subtitle lists: each track reads as its language ("English") with SDH / Forced / CC / PGS tags, the original track name as a dim second line. Off = raw track names. */
    const val TRACK_NAMES = true
    /** Stream info panel: more rows from the player's own data (position, rebuffers, container, HDR metadata, decoder, display mode, frame lead, underruns, load errors, back buffer, CPU clock) and the filename scrolls when cut off. Off = round 31 rows. */
    const val STATS_PANEL_FULL = true
    /** Player Sources panel: Up on the second result jumps straight to the first and scrolls to the top (fast scrolling no longer stops one short). Off = official focus search. */
    const val SOURCES_TOP_JUMP = true
    /** HDR dim reads HDR from official's decoder-input detection (beta.10, read only) before the fork's own colour reading. Off = fork detection only. */
    const val HDR_OFFICIAL_DETECT = true
    /** Automatic night mode: Settings > Playback > Audio gets a schedule (default 6:00 PM to 8:00 AM, Medium); titles started inside it begin with night mode on and a short "Night mode" pill. Off = manual only. */
    const val NIGHT_SCHEDULE = true
    /** Profile screen: heading and profiles centred together as one block (14 dp from heading to the first ring) instead of the list centring itself below a pinned heading. Off = round 33 layout. */
    const val PROFILE_BLOCK_CENTRED = true
    /** Calendar List view side panel: episode title and meta line scroll in turns when cut off, and the focused "Next from" row scrolls its title then its date. Off = ellipsized. */
    const val CALENDAR_PANEL_MARQUEE = true
    /** Calendar corner card: no "Press Menu to open" hint, and the Menu key listener is gone (the TCL remote never sends it). Off = round 17 card. */
    const val CALENDAR_CORNER_PLAIN = true
    /** Calendar refreshes in the background once Home has settled after a cold start; opening it before that shows cached titles with watched and past ones already removed. Off = refresh on open / button only. */
    const val CALENDAR_COLD_REFRESH = true
    /** Details page cast row: the focused card's name, then character, scroll in turns when cut off. Off = ellipsized. */
    const val CAST_ROW_MARQUEE = true

    // ---- Round 35 (2026-11-08, on official 1.1.0-beta.13) ----
    /** Home hero description (Modern / Classic, not Featured): about 20% narrower and at most 4 lines. With official's "Auto-scroll Descriptions" on, longer text scrolls like official (no ellipsis); off, it ends in an ellipsis. Off = round 34 widths and 5 lines. */
    const val HOME_DESC_NARROW = true
    /** Automatic night mode pill: small, near the top, reading just "Night mode audio". Off = round 34 pill. */
    const val NIGHT_TOAST_COMPACT = true
    /** Stream info panel: tighter rows and scaled to fit so it always ends with System on screen; hidden while the pause screen is up; HDR dim applied to its own pixels only. Off = round 34 panel. */
    const val HUD_FIT = true
    /** Stream info panel starts off on every title instead of staying on from the last one. Off = official (remembers). */
    const val HUD_RESET = true
    /** Subtitle list rows read just the language ("English") with the track's description underneath (no tags or codec beside it), and the CC button label shows only the language like Audio. Off = round 34 names. */
    const val TRACK_LABEL_LANGUAGE = true

    // ---- Round 36 (2026-11-08) ----
    /** Loading screen: the logo stays alone in official's centred column (never moves); episode line, rating and synopsis (left) and the filename (right) sit in a small-type band along the bottom that slides up as it fades in. No buffering text or bar; official's logo pulse / fill stays. Off = round 33 layout under the logo. */
    const val LOADING_BAND = true
    /** Choose a profile: a time-of-day greeting above "Choose a profile", a soft glow in the focused profile's colour, "Signed in" under the profile in use, and the clock top-right. Spacing unchanged. Off = round 34 heading. */
    const val PROFILE_GREETING = true

    // ---- Round 37 (2026-11-10) ----
    /** Player: one safety re-check about 4.5 s after a title starts: if no subtitle is on, you didn't pick one or switch them off, your saved choice for the title isn't "off" and you have a preferred language, the official automatic pick runs once more. Off = official. */
    const val SUBTITLE_RECHECK = true
    /** Calendar: a show name that looks like release text (e.g. "Sweetpea S01E03") loses to a clean name, and titles stored with one are looked up again, so List, Month, the day panel and reminders show the real name. Off = round 36. */
    const val CALENDAR_NAME_GUARD = true
    /** Profile screen: the focused profile's glow is drawn from one cached gradient, and the clock joins 0.7 s after the screen opens, fading in. Off = round 36 drawing. */
    const val PROFILE_GLOW_LIGHT = true
    /** Modern sidebar: a 200 dp panel (official 230), smaller items and gaps, Settings pinned at the bottom; opening and closing animations unchanged. Off = official sizes. */
    const val SIDEBAR_SLIM = true
    /** Cold start to the profile screen: the still Nuvio logo on black from the first frame, held over the profile screen until it's ready, then it fades as the profile intro begins. Off = black wait. */
    const val STARTUP_OPENING = true
    /** Settings > Integrations: a TheTVDB row with your own key (round 47: OMDb removed) (kept on this TV only, never in your Nuvio account). Off = rows hidden, the built-in TVDB key only. */
    const val API_KEYS = true

    // ---- Round 37b (2026-11-10) ----
    /** Start-up and opening logo 10% smaller (76 dp, was 84). Off = 84 dp. */
    const val STARTUP_LOGO_SMALLER = true

    // ---- Round 38 (2026-11-11) ----
    /** Details page: a Calendar bell next to Play. On = the title is followed by the Calendar even outside your library: it shows in the Calendar and the Upcoming row and gives the usual reminder once out. Same bell as the Calendar's. Off = no button. */
    const val DETAIL_BELL = true
    /** Ambient mode: OK on a slide opens that title's details page (other keys still just close it), with a faint "OK · Details" hint in the corner. Off = any key closes it. */
    const val AMBIENT_OPEN_DETAILS = true

    // ---- Round 39 (2026-11-12) ----
    /** Calendar and Details bells are one bell: ringing either writes every id the title is known by, turning either off clears them all, so the two never disagree. Off = one key per screen, as before. */
    const val BELL_SYNC = true
    /** Calendar: no TheTVDB credit line under the views (kept on the About screen). Off = credit line shown. */
    const val CALENDAR_NO_CREDIT = true
    /** Start-up: the opening logo fades out plainly with no shrink; with the system splash showing no icon, only one still logo ever appears. Off = 300 ms fade with a slight shrink. */
    const val STARTUP_STILL = true
    /** Home (Featured): only a key you press in the rows counts as moving into them, so a row taking focus by itself at start-up no longer makes Home open on Continue Watching. Off = as before. */
    const val HOME_OPEN_CAROUSEL = true
    /** Player Details panel (About tab): Up / Down glide to a moving target (held keys scroll at a steady speed), and the ratings line keeps its room while loading. Off = a new spring per press. */
    const val OSD_ABOUT_SCROLL = true
    /** Player: the Sources list is fetched quietly 15 s into smooth playback, so the panel opens on a finished list. Off = fetched when the panel opens. */
    const val SOURCES_WARM = true
    /** Player: Auto skip intro switch in the OSD (More row by default, movable in Player buttons). Same setting as Settings > Playback. Off = no button. */
    const val OSD_AUTO_SKIP = true
    /** Player: one read-only log line per playback start (decoder, Dolby Vision, transfer) in logcat (NuvioCPlaybackLog) and Android/data/com.nuvio.tv.c/files/nuvio-c-playback.log. Off = no log. */
    const val PLAYBACK_LOG = true
    /** Player subtitles panel: one-line rows, no add-on ids, numbered add-on subtitles with the file type on the source chip. Off = official rows. */
    const val SUBTITLE_PANEL_CLEAN = true
    /** Details Information block: fixed label column, same value alignment on every line, closing hairline, one order for films and shows; appears once, complete. Off = round 33 ledger. */
    const val DETAIL_INFO_POLISH = true
    /** Sidebar: Taste page under Roulette since round 40 (genres, ratings, habits, people, shelves for this profile). Off = no page. */
    const val TASTE_PAGE = true

    // ---- Round 40 (2026-11-12) ----
    /** Cold start: the still logo waits for the saved profiles themselves (safety 6 s), not a fixed 2 s, and fades two frames after the profile screen is drawn, so the Home start-up logo never shows first. Off = 2 s wait. */
    const val STARTUP_PROFILE_GATE = true
    /** Profile screen: the in-use check fades and scales between profiles (140 ms, draw only) instead of jumping on a pick. Off = instant. */
    const val PROFILE_CHECK_SMOOTH = true
    /** Player subtitles panel: add-on subtitles show the plain language (no "English 1, 2, 3"); the line under each tells them apart. Off = numbered. */
    const val SUBTITLE_NO_NUMBERS = true
    /** Player subtitles panel: the line under each subtitle is one line with an ellipsis and scrolls only on the focused row. Off = ellipsis only. */
    const val SUBTITLE_META_MARQUEE = true
    /** Player OSD: the time beside the buttons steps aside while the More row is open. Off = always shown. */
    const val OSD_MORE_TIME = true
    /** Taste: the first build shows posters drifting into genre bars from real lookup progress. Off = a plain line. */
    const val TASTE_BUILD_ANIM = true
    /** Taste: the date you rated each title is kept from Trakt and this TV. Off = no dates. */
    const val TASTE_LIVE = true
    /** Taste: titles cached before studios, languages and collections were kept are read again in quiet batches. Off = left as they are. */
    const val TASTE_INSIGHTS = true
    /** Taste: the months that have history, for the year and month pickers. Off = none offered. */
    const val TASTE_MONTH = true
    /** Taste: rotating poster rows (Because you loved, More from, decade and genre gaps, Unfinished, Rewatch), at most two TMDB calls a visit. Off = no rows. */
    const val TASTE_ROWS = true
    // [fork] round 41
    // [fork] round 42
    /** Calendar Coming soon: every TMDB candidate is checked (not the 70 most popular), checks kept on disk for a day, air-date search in the TV's time zone. Off = round 32 behaviour. */
    const val TMDB_SOON_ALL = true
    /** Taste rows leave out anything you have rated (Trakt ratings and ratings made on this TV), not only your watch history; films and shows kept apart. Off = history only. */
    const val TASTE_SEEN_RATED = true
    /** Taste: rows, the titles panel, month views and live tiles read only the active profile's data; a build is dropped if the profile changes while it runs. Off = round 41. */
    const val TASTE_PROFILE_STRICT = true
    // [fork] round 42b
    // [fork] round 43
    /** Playback log (read-only): adds whether the filename says Dolby Vision, Custom Network on/off, time to ready, and MISS when a DV-named file came out without Dolby Vision. Off = round 42 line. */
    const val DV_LOG_MORE = true
    /** Details hero: rating chip, year, genres, runtime (shows: seasons and the next-episode countdown) on one line under the buttons; Director line and the two lines under the synopsis gone, so the block sits lower. Off = official lines. */
    const val HERO_FACTS_ABOVE = true
    /** Details hero: synopsis as wide as the six-button row (fixed on every title), left fade a little wider. Off = round 39 width. */
    const val HERO_SYNOPSIS_WIDE = true
    /** Details Information as fixed slots (films 8, shows 10, a dim dash when missing), nothing that the top of the page already shows; adds Country, Based on, Last aired, Episodes, Episode length. Off = round 39 block. */
    const val DETAIL_INFO_SLOTS = true
    // [fork] round 43b
    /** Details: the Information block is one focus stop after the logo rows; the logo rows then scroll like any other row (no scroll-to-end, no blocked scroll). Needs DETAIL_INFO_SLOTS. Off = round 9 scroll-to-end on the logo rows. */
    const val DETAIL_INFO_STOP = true
    // [fork] round 44
    /** Player: unattended auto-play gets official's 3-second countdown card again (Back cancels it for that episode), with a small "Back to stay" line. A Next press still starts at once. Off = no countdown for auto-play either (round 43). */
    const val AUTOPLAY_COUNTDOWN = true
    // [fork] round 44b
    /** Subtitles: official 1.2's drawn renderer (fonts, background box, rounded corners, shadow) gets the Nuvio C lift above the OSD, the top jump, the pause-screen lift and HDR dim. Off = it only moves with official's own lift. */
    const val SUBTITLE_STYLED_LIFT = true
    /** Details hero: facts line, its chips and the ratings row one size smaller (12 sp, one meta tier with the synopsis), tighter even spacing. Off = round 43 sizes. */
    const val HERO_META_SMALL = true
    /** Details Information: Based on gets its own full-width line (wraps to two lines) and labels / values are 13 sp. Needs DETAIL_INFO_SLOTS. Off = round 43b slots. */
    const val INFO_FULL_ROWS = true
    // [fork] round 46
    /** Library: Back from a title lands on that title again. A list, filter or sort change still jumps to the first poster once. Off = round 26 (Back could jump to the first poster). */
    const val LIBRARY_BACK_FOCUS = true
    /** Subtitle appearance (Settings and the player's Style tab): Outline width row (1 to 5) under Outline. Off = no row (round 44). */
    const val SUBTITLE_OUTLINE_WIDTH_ROW = true
    /** Player Details panel: "Directed by" / "This episode" (director and writer) above the cast, from the credits already fetched. Off = cast only. */
    const val OSD_CREW = true
    /** Taste: larger Spotlight cards (two across), This week tiles, Spotlight picks that change each visit, rotating rows with specific headers, new copy, no Taste DNA label. Off = round 42 page. */
    const val TASTE_V3 = true
    /** Settings: the left menu, the options pane and pickers keep the focused row at a fixed height and scroll in even steps while a key is held. Off = default scrolling. */
    const val SETTINGS_SMOOTH = true
    /** Player: "Player controls style" setting (Nuvio C / Clean). Clean = the round 46 layout. Off = setting hidden, Nuvio C controls. */
    const val OSD_CLEAN = true
    // [fork] round 46b
    /** Settings: log one line per held Up / Down (frames, slow frames, worst frame) under NuvioCJank. Off = no log. */
    const val SETTINGS_HOLD_LOG = true
    /** Details rows: a held Left stops on the row's first item instead of moving up to the row above. Single presses unchanged. */
    const val DETAIL_ROW_HOLD_STOP = true
    // [fork] round 47
    /** Details tagline (and the Featured carousel's): English only; a tagline in another script or language is hidden, never shown. Off = TMDB's tagline as given. */
    const val TAGLINE_ENGLISH = true
    /** Details Information: an Awards line (full width, wraps) with the major wins only (Oscars, Emmys, Golden Globes, BAFTA, main festival prizes) from Wikidata. No nominations, no OMDb. Needs DETAIL_INFO_SLOTS. Off = no Awards line. */
    const val DETAIL_AWARDS_WINS = true
    /** Featured carousel: the tagline is a notch smaller (13 sp) and may take two lines; the synopsis gives up a line when it does, so the carousel never grows. Off = one line at 14 sp. */
    const val FEATURED_TAGLINE_TWO = true
    /** Rating after a film: the "just finished" note survives the app closing, lasts 30 min from the last moment on the film (credits included), matches any of its ids, waits 3 s at most for the tracker look-ups, and logs each decision (adb logcat -s NuvioCRate). Read-only on playback: progress, Up next and scrobbling are official's. Off = round 34. */
    const val RATING_RELIABLE = true
    /** Add-on catalog names refresh without a force close: every enabled add-on's manifest is read again when the app returns after 30 min away (or 6 h since the last time) and on a profile switch, through official's own fetch. Off = official (cold start only). */
    const val CATALOG_REFRESH = true
    /** Playback loading screen: official's "Show loading status" text shows again, small, under the filename in the bottom band. Off = round 36 (no status text). */
    const val LOADING_STATUS_BAND = true
    /** Stream info page: the HUD button is always offered; on a box without the Info key setting it turns that per-device setting on first. Off = official (button only once the setting is on). */
    const val HUD_ANY_DEVICE = true
    // [fork] round 47b
    /** Details Information: once its stop has focus the page glides on to the very end . Off = the block's top only. */
    const val INFO_END_SCROLL = true
    /** Clean More: a page opened from More brings More back on its line when it closes. Off = back to the main controls. */
    const val MORE_RETURN = true
    // [fork] round 48
    /** Clean controls: the time ("elapsed / total") sits above the seek bar on the right, on the chapter line (the chapter name keeps official behaviour); the line under the bar is gone and the buttons move up. Off = round 47 (time under the bar). */
    const val CLEAN_TIME_TOP = true
    /** Player Episodes panel (auto source select): the clicked episode's thumbnail shows "Finding streams" while the add-ons answer; OK on that episode again is ignored until it finishes. Off = official (no sign). */
    const val EPISODE_SEARCH_HINT = true
    /** Player Episodes panel: the focused episode's title scrolls when it doesn't fit. Off = ellipsis only. */
    const val EPISODE_TITLE_MARQUEE = true
    /** Next button (both styles): focused label "Next · S1 E5 · Title". Off = "Next Episode". */
    const val OSD_NEXT_LABEL = true
    /** Seek bar focused (both styles): a quick second Left / Right jumps to the previous / next chapter. Needs chapters on in Settings. Off = every press seeks. */
    const val CHAPTER_JUMP = true
    /** OSD (both styles): eased, slightly taller top and bottom shades and a faint text shadow on title, episode line, chapter and time. Off = official two-stop shades. */
    const val OSD_SHADE = true
    // [fork] round 49
    /** Clean controls: Material Symbols Rounded icons for the whole row (nuvio_c_ic_clean_*), Details (article) and Stream info (monitoring) no longer share the "i"; icon buttons 36 -> 40 dp (24 dp glyph), Play 48 -> 52 dp (30 dp glyph), pill glyph 15 -> 17 dp. Nuvio C style untouched. Off = round 48 icons and sizes. */
    const val CLEAN_ICONS = true
    /** Clean controls: everything on the right side is a round icon (name under it on focus); Subtitles and Audio stay pills on the left. Off = Sources / Details / Episodes as pills until the side gets crowded. */
    const val CLEAN_RIGHT_ICONS = true
    /** Clean More sheet: no Night mode line (it stays in the Audio panel and Settings). Off = round 46b line. */
    const val CLEAN_MORE_NO_NIGHT = true
    // [fork] round 50 (start-up and CPU)
    /** Start-up: background jobs (Taste refresh, Shuffle pool, Continue Watching episode ratings) wait for Home to settle and then run one at a time, never during playback. Off = each runs on its own timer as before. */
    const val STARTUP_JOB_QUEUE = true
    /** Episode ratings: the primary host is skipped for a day once it fails to answer, only season / episode / rating / date are parsed, and each show's ratings are kept on disk for 24 h. Off = official behaviour. */
    const val IMDB_RATINGS_LEAN = true
    /** Calendar refresh: the per-title lines of a refresh are not logged, only the summary. Off = every decision logged. */
    const val CALENDAR_REFRESH_LEAN = true
    /** Watch progress sync: the per-key "merged key" lines are not logged and the merge is written once. Off = official logging. */
    const val PROGRESS_MERGE_BATCH = true
    /** Taste: the quiet daily refresh builds one range at a time on a single background thread. Off = as round 49. */
    const val TASTE_COMPUTE_LEAN = true
    /** Image memory cache: 12% of the heap on TVs with 2 GB or less (was 15%). Off = 15%. */
    const val IMAGE_CACHE_CAP = true
    /** Home: nothing animates or ticks while the app is in the background or the screen is off. Off = as round 49. */
    const val IDLE_QUIET = true
    // [fork] round 51
    /** Every focused poster / card (Home rows, Continue Watching, grids, collections, See all) gets a light halo in the accent colour, outside the card; no size, spacing or neighbour change. Off = official focus ring only (collections keep their artwork glow). */
    const val POSTER_GLOW = true
    /** Featured carousel: no rank numbers (TOP 10 tile, "#3 IN ...") anywhere. One contextual tag above the logo instead (airs today with its time, finale / premiere / return dates, whole season out, new film, in your library); no match = no tag. Needs FEATURED_BADGES. Off = round 49 rank line. */
    const val FEATURED_CONTEXT_TAGS = true
    /** Featured carousel buttons: Play pill, Details as a round icon, then Previous and Next arrows in one pill; every focus ring and zoom has reserved room (no clipping). Off = round 49 (Details pill, one Next arrow). */
    const val FEATURED_BUTTONS = true

    /** Modern OSD: the chapter name sits above the elapsed time on the right (small, accent colour); the title block on the left is never lifted. Off = chapter name on the left of the time line. */
    const val CLEAN_CHAPTER_RIGHT = true

    /** Modern OSD: right-side icons share one large rounded pill (More stays separate). */
    const val CLEAN_RIGHT_PILL = true
    /** Modern OSD: Play / Pause shows no name label under it on focus. */
    const val CLEAN_PLAY_RING = true

    /** Pause screen shows titles only: no year under a film (episodes keep their S/E line). */
    const val PAUSE_TITLES_ONLY = true

    /** Settings > Playback > Audio: choose which formats (DD, DD+, TrueHD, DTS, DTS-HD) are sent to the soundbar; the rest decode to PCM. Audio path only. (Convert to Dolby Digital 5.1 is not in this build.) */
    const val PASSTHROUGH_FORMATS = true

    /** Calendar settings: the MDBList switch is gone; the MDBList calendar counts whenever MDBList is connected. Off = switch back. */
    const val CALENDAR_NO_MDBLIST_SWITCH = true

    /** Calendar: a whole season released on one day is one row ("S5 E1-6"). */
    const val CALENDAR_SEASON_DROP = true
    /** Calendar List: room around rows so the focus ring and zoom are never clipped. */
    const val CALENDAR_LIST_NO_CLIP = true
    /** Calendar rows: title and episode line each one line; the focused row scrolls what is cut. */
    const val CALENDAR_ROWS_TWO = true

    /** Cast page: All / Movies / Shows chips above the filmography row (only when the person has both). */
    const val FILMOGRAPHY_FILTER = true

    /** Details: loading comment placeholders take no focus; the comments section hides after 8 s or on an error. */
    const val DETAILS_COMMENTS_SCROLL = true

    /** More Nuvio C settings travel with the Nuvio profile: controls style and button orders, night mode switches, TheTVDB key. Passthrough switches stay on this TV. */
    const val CLOUD_SETTINGS_ALL = true

    /** Offline notice on Home reads "No internet · Showing what's saved on this TV" and shows "Back online" for 2 s. */
    const val OFFLINE_NOTICE_V2 = true

    // [fork] round 52
    /** Featured carousel: Previous and Next are two separate 38 dp round buttons, ring drawn inside, no zoom; focus stays on the arrow you pressed. Off = round 51 arrow pill. */
    const val FEATURED_ARROWS_SPLIT = true
    /** Modern OSD right pill: painted, not clipped, 3 dp around 40 dp buttons and no zoom inside it, so the focused button, its glow and its name under the row are never cut. Off = round 51 clipped pill. */
    const val CLEAN_PILL_FOCUS_FIT = true
    /** Details Information: empty slots (budget, box office, awards...) are left out instead of showing a dash. Off = fixed slots with dashes. */
    const val DETAIL_INFO_HIDE_EMPTY = true
    /** Calendar: a film shows for its own first release only; dates more than a year after the earliest known one (4K, Blu-ray, anniversary or new digital dates of old films, e.g. from MDBList) are dropped unless belled. Off = every dated release shows. */
    const val CALENDAR_NO_REREALEASES = true
    /** Audio: a format switched off in "Formats sent to the soundbar" is decoded on this TV with its dialogue raised (Settings > Playback > Audio > Dialogue clarity, default Medium). Same dynamics as night mode but one level only: night mode's level wins while it is on (manual or scheduled), never both. ExoPlayer only. Off = plain decode. */
    const val DECODED_DIALOGUE_LIFT = true
    /** Audio: decoded formats open a 6 / 8 channel PCM output instead of the channel count the TV reports (often 2); Stream info shows what the TV reports. Off = TV's count. */
    const val DECODED_SURROUND = true
    /** Featured carousel tags v2: films get Up next (minutes left), New on digital / On digital soon, In cinemas, Your rating, collection progress, a director you watch, In your library, round anniversaries; shows add 3 new episodes since you stopped, Up next S/E, Your rating, Complete. A film with nothing special has no tag. Per profile, no new requests except a film's collection (cached). Off = round 51 tags. */
    const val FEATURED_TAGS_V2 = true
    /** Home: Down from the Featured carousel into Continue Watching is one 300 ms crossfade (the carousel lifts a little and fades while the rows rise and the CW hero fades in); Up reverses it. Off = round 51 slide. */
    const val CAROUSEL_CW_FADE = true
    /** Modern OSD Play: focus zoom 1.04 (was 1.1) and a 6 dp halo (was 10), so its focus sits tight and clear of the seek bar; still the largest button. Off = round 51. */
    const val CLEAN_PLAY_RING_TUNE = true
    /** Player: new Subtitles card (Tracks / Style / Language tabs; Style keeps delay first and every option) and Audio card (Tracks / Sound tabs), both on the left under their pills, two-line rows with scrolling on focus and a check on the active one. Off = the official side-by-side panels. */
    const val TRACK_PANELS_V2 = true
    /** Offline outside Home: a small "No internet" chip in the player's top corner ("Back online" for 2 s after), and on a cold start with no internet and nothing saved a full-screen message with Network settings and Try again that carries on by itself. Off = Home notice only. */
    const val OFFLINE_EVERYWHERE = true
    /** Profile screen background made in the app from TMDB's trending films and shows (textless picture, logo, tag and meta line), pool refreshed at most daily, a different picture per profile with a crossfade as focus moves, saved for an instant cold start, never the same twice running. A profile's own background is the backup. Off = the profile's own background only. */
    const val PROFILE_BG_BUILTIN = true
    /** Details: an episode focus restore that can't land (after Find, or after the Ratings / More like this tabs) no longer leaves every episode card unfocusable; it falls back to the nearest valid episode (same season and number, else closest, else first). Off = round 51. */
    const val DETAILS_FOCUS_FIX = true
    /** Details: the trailer's letterbox check also waits while the page is still gliding after a key press (it already waited during key presses). Images there were already decoded at their drawn size. Off = round 51. */
    const val DETAILS_SMOOTH = true
    /** Calendar : Trakt's real times for every coming episode that only has a date (season lists, two seasons at most), not just the next one. Off = next episode only. */
    const val CALENDAR_TRAKT_TIMES = true
    /** Calendar : a dated Hulu / Peacock / Paramount+ episode with no time shows the service's usual hour, marked "~". Off = no time. */
    const val CALENDAR_STREAMING_ESTIMATES = true
    /** Calendar sources: TheTVDB's air time first when the key is set, then Trakt's; plain dates from TMDB before TVmaze. Off = newest timed source wins. */
    const val CALENDAR_SOURCES = true
    /** Calendar rules: shows left for six months (not saved in a library) stop being followed (was a year); no specials (season 0); talk / news shows left out unless belled. Ended shows with nothing new, cinema-only films, re-releases and duplicates were already handled. Off = round 51 rules. */
    const val CALENDAR_RULES = true
    /** More settings travel with the Nuvio profile: the night mode schedule (on, from, until, level) and the profile's Roulette choices (mood, kind, watched filter, Refine). A profile whose entry lacks a key keeps this TV's value, which is then saved into that profile (the one-time copy). Off = round 51 list. */
    const val CLOUD_SETTINGS_MORE = true

    // [fork] round 53
    /** Modern sidebar: Up from the first item goes straight to the profile, so a held Up never crosses the gap into a page's top row (Calendar, Roulette, Taste) and closes the sidebar. Off = plain focus move. */
    const val SIDEBAR_UP_PROFILE = true
    /** Sidebar: a held Left (key repeat) stops at a page's left edge on every page; a fresh Left press opens the sidebar. Off = Roulette only. */
    const val SIDEBAR_HOLD_LEFT_STOPS = true
    /** Modern OSD and More: the Info button opens the HUD panel only; the remote's INFO key still opens official stream info. Off = Info opens stream info. */
    const val MODERN_INFO_HUD = true
    /** Profile picker: with the built-in background on, official's background link is never loaded (no flash before ours); the saved picture shows at once, black if none; a custom link is used only when the pool is empty. Off = round 52. */
    const val PROFILE_BG_NO_URL_FLASH = true
    /** Profile picker pool: TMDB trending (day + week) plus popular US films and shows, about 60 to 80 titles, a shuffled deck per profile (no repeat until the deck is used up). Off = trending day top 16. */
    const val PROFILE_BG_POOL_WIDE = true
    /** Profile picker: title block shows logo / title then year · genres (no rank), tight; a darker left side and bottom fade so the profiles always read. Off = round 52 block. */
    const val PROFILE_BG_TEXT_V2 = true
    /** Calendar List: tags (New show, Premiere...) sit on line two before the episode, so every row is two lines; line two scrolls on focus. Off = tag on its own line. */
    const val CALENDAR_TAG_LINE2 = true
    /** Audio, while some formats are switched off (decoded on the TV): a larger PCM output buffer (0.5 to 1 s instead of 0.25 to 0.75 s; passthrough untouched), the lift's state kept through a flush with the same format (no dip after a seek), a 25 ms fade-in after a flush, and an `NuvioCAudio` log line per AudioTrack underrun. "Surround channels" stays the user's choice (TV tests showed no link to the dropouts). Off = round 52. */
    const val DECODED_AUDIO_STEADY = true
    /** Audio: "Formats sent to the soundbar" switches are kept per profile on this TV (never synced); today's values are copied once into each profile; the player reads the active profile's at playback start. Off = one set for the TV. */
    const val PASSTHROUGH_PER_PROFILE = true
    /** Poster glow on every poster in the app, including Roulette shuffle and Library shuffle; inside a Nuvio Collection the collection's own glow setting wins. Off = round 51 places. */
    const val POSTER_GLOW_EVERYWHERE = true
    /** Details: "Trakt" and "Comments" in the comments heading share one baseline. Off = centred. */
    const val TRAKT_COMMENTS_BASELINE = true
    /** Featured carousel: your rating tag reads "YOUR RATING 8/10" with no star. Off = star + number. */
    const val FEATURED_RATING_PLAIN = true
    /** Details Information: every slot always in the same place, a dash when empty. Off = round 52 (empty slots hidden). */
    const val DETAIL_INFO_DASHES = true
    // [fork] round 53b
    /** Modern OSD: the right-hand group pill is as tall as the left pills (32 dp): 28 dp buttons, 2 dp around them, the focused circle inside the pill. Off = 46 dp group pill. */
    const val CLEAN_PILL_HEIGHT_MATCH = true
    // [fork] round 53d
    /** Settings > Appearance > Profile background: "Use catalogs" (toggle) and up to three catalogs from the app, as in Ambient mode; the profile picker then shows their backdrops with logo and genres bottom right over the dark overlay. Off = TMDB trending pool. */
    const val PROFILE_BG_CATALOGS = true
    /** Player HUD (stats on the right): while the controls show it ends above the seek bar, so the Info button that turns it off is never covered. Off = down to 20 dp from the bottom. */
    const val HUD_ABOVE_CONTROLS = true
    // [fork] round 53e
    /** Taste: text drawn with the app font's weight axis set (the variable fonts drew every weight as Regular), so titles and numbers are really bold. Off = theme font. */
    const val TASTE_BOLD = true
    /** HUD (stats on the right): bigger text (12.5 sp, was 10.5) and a wider panel; still ends above the seek bar while the controls show. Off = round 53d size. */
    const val HUD_TEXT_LARGER = true
    /** Details page: smoother scrolling and no stuck focus (see round 53e notes: Info stop, seasons / episodes after Find). Off = round 52. */
    const val DETAILS_FLUID = true
    // round 53e: player asks for the display mode already active so SurfaceFlinger stops retrying 60 Hz
    const val AFR_LOOP_GUARD = true

    // ---- round 54 ----
    // subtitles panel: scroll to the active track before focusing it; fall back to the top row
    const val SUB_PANEL_ENTRY_FIX = true
    /** New subtitle/audio panels only with the Modern player style; the default style is back to the round 51 panels. */
    const val PANELS_MODERN_ONLY = true
    /** Modern panels: the focus bar and the active tab use the theme accent, as the official panels do. */
    const val PANEL_ACCENT_BAR = true
    /** Modern panels about 20% narrower (298 dp, was 372). */
    const val PANEL_NARROWER = true
    /** Modern panels: tabs change on Select only; Down from any tab enters the active tab's list. */
    const val PANEL_TABS_ON_SELECT = true
    /** Modern subtitles: smaller third (description) line. */
    const val PANEL_DETAIL_SMALLER = true
    /** Modern OSD: More's focus circle the same 32 dp no-zoom circle as the right pill's buttons. */
    const val MORE_RING_MATCH = true
    /** Skip Intro (left) sits just above the seek bar, not above the right-hand time / chapter block. */
    const val SKIP_AT_BAR = true
    /** HUD: one fixed box (under the clock to just above the seek bar) whether the controls show or not; 14 sp single-column text, tight rows, 520 dp wide. */
    const val HUD_FIXED = true
    /** Taste: bold for headings only; numbers Medium (size and colour carry them), names and notes Regular. */
    const val TASTE_TYPE_CALM = true
    /** Taste Watchtime: months as Jan, Feb, Mar... Sep, never four letters. */
    const val TASTE_MONTHS_3 = true
    /** Taste: Spin my taste card with accent rings and a dice that turn when focused. */
    const val TASTE_SPIN_FLOURISH = true
    /** Taste: a dimmed, blurred-looking backdrop of the profile's top title behind the cards. */
    const val TASTE_BACKDROP = true
    // ---- beta.3 merge (2026-11-20) ----
    /**
     * Ratings: official's pill (your score inside) and panel look, driving Nuvio C's multi-tracker sync. The pill shows
     * MDBList, then Trakt, then Simkl, then the score sent from this TV. "Sync to" toggles per rating (all connected on
     * at open, not remembered); episodes on Trakt and MDBList only. Post-play prompt in the same look with Not now.
     * Official's single-service Ratings setting is hidden; MDBList ratings always sync for the score.
     */
    const val RATINGS_MULTI = true

    // ---- round 56 ----
    /** Modern Subtitles panel: no Tracks / Style tabs, one list; every row is two lines (source pill; language, plus SDH / Forced / CC for built-in tracks). Off = round 54 tabs. */
    const val SUB_PANEL_NO_TABS = true
    /** Modern OSD More: a "Subtitle delay" line (shows the current delay) that opens official's delay bar, since the Style tab is gone. Off = no line. */
    const val SUB_DELAY_IN_MORE = true
    /** Fork settings are kept per Nuvio profile on this TV (filled once from that profile's cloud copy, else from this TV's values); a profile switch never uploads the previous profile's settings, and the player's remembered choices reload. Off = one set for the TV. */
    const val CLOUD_SETTINGS_PER_PROFILE = true
    /** Roulette's "seen recently" list and the post-play rating marker are kept per Nuvio profile. Off = one for the TV. */
    const val PROFILE_LOCAL_HISTORY = true

    // ---- round 57 (2026-11-21) ----
    /** Modern OSD: the left pills (Subtitles / Audio / Sources) show text only, centred, 15 sp Medium, at least 88 dp wide. Off = icon + text. */
    const val CLEAN_PILL_TEXT_ONLY = true
    /** Modern OSD More sheet: a Sound section (Night mode, Amplification, Dialogue, Audio delay, Keep for next titles). Left / Right step, OK resets. Off = only in the Audio panel's Sound tab. */
    const val MORE_SOUND = true
    /** Modern Audio panel: tracks only, no Tracks / Sound tabs (keep it with MORE_SOUND, else the Sound settings have no home). Off = round 52 tabs. */
    const val AUDIO_PANEL_NO_TABS = true
    /** Loading band: lower (22 dp) and dimmer; synopsis 11 sp, 3 lines, 520 dp; filename 9.5 sp on one line (300 dp, cut in the middle) under a small FILENAME label. Off = round 36 band. */
    const val LOADING_QUIET = true
    /** Cold start to the profile screen with no Nuvio logo: the profile list (and last active profile) saved on the last run is used from the first frame, so the profile screen draws at once; a plain black cover holds while its background loads, then the intro fades up. The real list replaces the copy as soon as it is read. Off = the still logo while profiles load. */
    const val STARTUP_PROFILES_FIRST = true
    /** Continue Watching / Upcoming landscape cards: the title and the episode name both scroll on focus when cut, taking turns (title first). Off = title only, episode name cut. */
    const val CW_TURN_MARQUEE = true
    /** Details page: back from Sources (Play / Play manually) jumps straight to the saved spot (no animated scroll) and holds Play while it settles; Back on the play options dialog returns to Play. Off = official restore. */
    const val DETAIL_RETURN_FOCUS = true
    /**
     * Taste redesign: one loading screen (placeholders + progress) until the tab list and the opening tab are ready, then a
     * single fade (no Overview flash); flat cards with caps labels, big tabular numbers, poster thumbnails; Overview /
     * Wrapped rows open their title; larger Discover posters and faces; every focus ring in the app theme's accent.
     * Off = round 53 look with the profile colour.
     */
    const val TASTE_V57 = true

    // ---- round 57b (2026-11-21) ----
    /** Details page: for 2.5 s after coming back from Sources (or until the first key press), Play / the episode card keeps focus even if a row rebuilds; the play options dialog closing holds Play the same way. Off = one restore attempt. */
    const val DETAIL_RETURN_GUARD = true
    /** Taste and Roulette backdrops: decoded larger, smoothly scaled and softly blurred (Android 12+) instead of a tiny picture stretched into blocks. Off = round 54 / 30 backdrops. */
    const val BACKDROP_SMOOTH = true

    // ---- round 57c (2026-11-21) ----
    /** Details: each episode card always uses the page's current focus requester, and requesters are never dropped. A card kept a stale one after the page rebuilt on a return from Sources, so focus was lost and the cards couldn't be reached. Off = official. */
    const val EPISODE_REQUESTER_LIVE = true
    /** Details: the episode restore lock never makes a card unfocusable once the restore id is cleared (the restored card lost focus to the season tabs in that frame). Off = official lock. */
    const val EPISODE_LOCK_RACE = true
    /** Details: back from Sources opened from the Play / Resume pill returns to that pill (and keeps the season you were on) instead of jumping to the played episode. Off = official episode return. */
    const val DETAIL_HERO_RETURN = true

    // ---- round 57d (2026-11-21) ----
    /** Details: focus arriving at the episodes row (Up from the rows below, Down from the season tabs) goes to the card last focused in that season, or the nearest card that is actually on screen, instead of a scrolled-away card (which left focus on an invisible spot, so the next Up jumped to the season tabs). Off = round 57c. */
    const val EPISODE_ENTRY_FALLBACK = true

    // ---- round 60 (2026-11-22) ----
    /** Cut text on focusable items scrolls on focus like Continue Watching: Taste list rows (title and details take turns), the Spin card's genre line and the faces' role line, Modern Home card titles, collection folder titles, Calendar reminder rows. Off = cut with "…". */
    const val MARQUEE_MORE = true
    /** Details page: one line of outlined badges under the facts line from ONE real release (e.g. 4K | DOLBY VISION | ATMOS | WEB-DL), from public Torrentio, QualiCache as fallback when a key is built in; dim NOT YET RELEASED / NOT YET ON DIGITAL / QUALITY UNAVAILABLE; dashed ghosts while checking; no line without an IMDb ID. Holds its height from the first frame, so nothing moves. Off = no line. */
    const val DETAIL_QUALITY_LINE = true
    /** Details: the age rating leaves the facts line and leads the quality line under the synopsis (rating, hairline, badges). Off = rating stays on the facts line. */
    const val QUALITY_LINE_RATING = true

    // ---- Round 61 (2026-11-23) ----
    /** Details hero lines: under the buttons [age rating] • genres • N seasons; under the synopsis year • duration • quality badges. Without MDBList, IMDb / TMDB (and the next-episode badge) take the ratings row. Off = round 60d lines. */
    const val HERO_LINES_V61 = true
    /** Details quality line: Dolby Vision, Dolby Atmos and DTS as logos instead of text pills; the whole line (pills and logos) is 17 dp. Off = text pills at 15 dp. */
    const val QUALITY_LOGOS = true
    /** Details over a background trailer: logo, tagline, buttons, facts, ratings, synopsis and quality line all at one level (60% since round 62) (synopsis drops its own grey while the trailer plays); a focused button is back at 100%. Off = text dims to 85%, buttons stay full. */
    const val TRAILER_BLOCK_DIM = true // round 62: level 60%
    /** Details production / network chips without a logo: the name on two lines at 13 sp, and a name still cut scrolls on focus. Off = one line, ellipsis. */
    const val COMPANY_CHIP_TWO_LINES = true
    /** Details opening: a placeholder in the Nuvio C hero shape, the page fades in over it (180 ms), rows below the hero join one frame later. Fresh opens only (not returns). Off = official placeholder and hard swap. */
    const val DETAIL_OPEN_SMOOTH = true
    /** Details opening: More like this, comments, collection, episode ratings and the trailer link wait 1.2 s (or until the page scrolls). Off = all start at once. */
    const val DETAIL_DEFER_LOADS = true
    /** Taste: list cards (Recently finished, Binges, Top shows, Top films) stack fixed-height rows from the top; Faces start at the first position when the row isn't full. Off = rows spread to fill. */
    const val TASTE_TOP_STACK = true

    // ---- Round 62 (2026-11-23) ----
    /** Details quality line: back to 15 dp with 10 sp pills; Dolby logos 12 dp inside; order resolution, source (REMUX reads BLURAY), TrueHD, visual, Atmos; other sound (DTS, DD, DD+) not shown; a hairline between year • duration and the badges; ongoing show years read 2023, ended 2019–2023. Off = round 61 line. */
    const val QUALITY_LINE_V62 = true
    /** Details hero: no dot between the age rating chip and the genres; one 12 dp gap between facts, ratings, synopsis and the quality line. Off = round 61 spacing. */
    const val HERO_RHYTHM_V62 = true
    /** Details ratings row: icons at one visual size (IMDb 13 dp tall, others 16 dp), even-width digits, TMDB as a whole number, 16 dp between sources; the empty-space hold while MDBList answers gives up after 2.5 s; no empty fallback row. Off = round 61 row. */
    const val RATINGS_ROW_V62 = true
    /** Details opening: the MDBList user-rating lookup reuses one media index per sync (it rebuilt one over the whole watch history per lookup, on the main thread); the unused official rating pill lookup is skipped; the backdrop stays under the placeholder while the page fades in. Off = round 61 opening. */
    const val DETAIL_OPEN_FAST = true

    // ---- Round 63 (2026-11-23) ----
    /** Details opened from a Home row or Continue Watching keep the card's picture behind the placeholder (the hero and Featured already did), instead of opening on black. Off = only the hero / Featured hand over a picture. */
    const val DETAIL_OPEN_PICTURE = true
    /** Details opening, less work in the first seconds: the held-back loads start one after another (trailer link, More like this, comments, collection, episode ratings, 200 ms apart) instead of together; the facts line no longer listens to the release-info store (its countdown moved to the ratings row in round 61). Off = round 62. */
    const val DETAIL_TRIM_63 = true
    /** Taste: Back from a title opened from a list card (Recently finished, Binges, Top shows, Top films) lands on that row again. Off = focus goes to the tab. */
    const val TASTE_RETURN_FOCUS = true
    /** Details Information: Awards lists one award body per line (Oscars, Emmys, Golden Globes, BAFTA, festivals). Off = one line joined with dots. */
    const val AWARDS_BY_LINE = true
    /** Details quality line: runtime as 1 hr 49 min / 24 min (was 1h 49m / 24m); more room around the dot between year and runtime and between badges (6 dp); Dolby Vision and Atmos in an outlined box the size of the other badges. Off = round 62 line. */
    const val QUALITY_LINE_V63 = true

    // ---- Round 64 (2026-11-23) ----
    /** Details quality line: resolution, source, one visual tag, one sound tag, Dolby Vision and Atmos last; DD, DD+ (official logos), DTS / DTS-HD / DTS:X (DTS logo), TrueHD and FLAC shown again; one line, extra tags drop before resolution or source. Off = round 63 line. */
    const val QUALITY_LINE_V64 = true
    /** Details quality line: after a hairline, up to two editions seen in ANY release of a film (Extended, Director's Cut, Special Edition, IMAX, Final Cut, Ultimate Cut, Redux, Criterion, Open Matte, B&W), read from the rest of the Torrentio list after the badge pick; the film's own title is ignored. Off = no editions. */
    const val QUALITY_EDITIONS = true
    /** Details rows: More like this and episode Ratings leave the tabs and become rows of their own (More like this under Creator and Cast), the Trailers tab is gone, and every row header has one look (22 sp title, 20 dp above). With only Creator and Cast left, there is no tab bar. Off = official tabs. */
    const val DETAIL_ROWS_V64 = true
    /** Player OSD badges: the details page's order (resolution, source, visual, sound, Dolby Vision, Atmos), then IMAX and the file size; resolution in capitals (1080P); Dolby Vision, Atmos, DD, DD+ and DTS as the details page's logos; no channel count. Off = round 31 badges. */
    const val OSD_BADGES_V64 = true
    /** Player: 1.5 s after the player opens, the OSD's icons and badge logos are read one per frame in the background, so the first OSD open no longer reads ~20 icons from the APK in one frame (~75 ms measured). Off = read on first open. */
    const val OSD_WARMUP = true

    // ---- Round 64b (2026-11-23) ----
    /** Named slices in a perfetto trace of the release build: each key ("NuvioC key KEYCODE_BACK down"), details open stages, OSD open / close. Costs nothing unless a trace is recording. Off = no labels. */
    const val TRACE_LABELS = true
    /** Passthrough switches: with a format switched off, only that format is decoded on the TV (by FFmpeg); formats still switched on pass through as before. Round 51 put FFmpeg in front of every track, so DD+ Atmos was decoded too. Off = round 51. */
    const val PASSTHROUGH_KEEP_OTHERS = true

    // ---- Round 64c (2026-11-23) ----
    /** OSD sound badge: a DD+ track in a release named Atmos shows the Atmos logo (MKV can't flag DD+ Atmos, so the track reads plain E-AC-3), like TrueHD already did. Off = DD+ logo. */
    const val OSD_DDP_ATMOS_NAME = true
    /** Details Ratings row: while ratings load it already shows season tabs and dimmed "—" chips, so rows below don't move when the numbers arrive; no extra "loading" pass through the page state. Off = "Loading" text, then the row. */
    const val RATINGS_STEADY = true
    /** Leaving the player: the stopped player's decoders are released 0.9 s later instead of inside the Back press (ExoPlayer.release() held it ~190 ms). Off = released in the key press. */
    const val PLAYER_EXIT_FAST = true
    /** Details page: rows stay built about one screen above and half a screen below the view, so scrolling back up doesn't rebuild each row as it returns. Off = official prefetch (rows rebuilt). */
    const val DETAIL_CACHE_WINDOW = true
    /** Search and Home rows: Up / Down are no longer blocked while the focused row swaps its loading placeholders for real cards (official blocked them for up to 15 frames, felt stuck while Search rows loaded); if the user stays, the ring still re-lands on the first card. Off = official block. */
    const val ROW_LOADING_NAV = true
    /** Passthrough switches: with a format switched off, the starting audio track is picked by the usual rules (language, default flag, channels, bitrate), not by which decoder plays it; after PASSTHROUGH_KEEP_OTHERS a DTS + DD+ release started on DD+. Off = Media3 prefers the TV's own decoder. */
    const val PASSTHROUGH_TRACK_PICK = true

    // ---- Round 65 (2026-11-25) ----
    /** Calendar: no "Times in <zone>" line under the title. Off = official line. */
    const val CALENDAR_NO_ZONE_LINE = true
    /** Calendar side panel: picture and logo are chosen once per focused row (waits up to 300 ms for its details), never swapped when details arrive; the previous row's picture stays until the next has decoded. Off = picture / name switch as details arrive. */
    const val CALENDAR_PANEL_STEADY = true
    /** Cast page filmography: no counts inside the Movies / Series tabs (the header count stays). Off = "Movies 42". */
    const val FILMOGRAPHY_TABS_NO_COUNT = true
    /** Featured carousel tag: "YOU RATED THIS 5/10" (was "YOUR RATING 5/10"). Off = old wording. */
    const val FEATURED_YOU_RATED = true
    /** Every ratings line (Home hero, Featured, Roulette, OSD About, loading screen, post-play, IMDb-only lines) uses the details hero's round 62 look: 16 dp square marks, IMDb 26 x 13 dp, even-width digits, TMDB whole, 16 dp gaps. The 2.5 s empty-space hold stays on the details page only. Off = old sizes outside details. */
    const val RATINGS_LINE_EVERYWHERE = true
    /** Roulette and Library Random pick reel: starts moving at once at a constant speed over posters already in memory, then eases out onto the pick (no still poster); spinning posters blurred (tiny decode drawn large) and dimmed, a pulsing "?" in the frame; on landing the pick sharpens with "YOUR PICK". Off = round 28 reel. */
    const val ROULETTE_SPIN_V65 = true
    /** Details editions: shown only when named by 2+ different releases with 10+ seeders between them, ordered by those seeders (tie: Extended, Director's Cut); fan edits / recuts / despecialized ignored; no Criterion (media properties only). Quality cache re-read once. Off = round 64 (any release, priority order). */
    const val EDITIONS_BY_SEEDERS = true
    /** Play / Open pills and the round buttons beside them, app-wide (details hero, Featured carousel, Roulette result, Library Random pick, episode shuffle preview): pill 44 dp tall with 16 dp sides, round buttons 44 dp with 20 dp glyphs, 8 dp gaps; makes room for the series graph button. Off = 48 dp / 24 dp sides / 12 dp gaps. */
    const val HERO_ROW_V65 = true
    /** Series details: the Ratings row is gone; a round "Ratings graph" hero button (after Rate) opens a full-screen season x episode grid with season averages, IMDb / Mine, watched and next-episode marks. Episode ratings load when it opens, not while details open. Off = round 64c Ratings row. */
    const val SERIES_GRAPH = true
    /** Taste: every Overview / Stats / Wrapped card with data takes focus (8% lighter fill, 2 dp accent edge, "Open ›", no zoom) and opens its page: breakdown + titles, timeline, or ranked list, built from data on the TV, following the page's Month / Year / All time (Wrapped: its year); Firsts / Highlights lines open their target; Back lands on the card. Strictly per profile. Off = cards not focusable. */
    const val TASTE_CARDS_OPEN = true
    /** Featured carousel: the whole 16:9 backdrop (no crop), ~78% of the screen width at the top right, fading into the page on its left and bottom; text over the solid left; decoded at that size. Off = full-screen cropped backdrop. */
    const val FEATURED_BACKDROP_WHOLE = true
    /** Profile screen background: the picture at ~85% width, full height, right-aligned (small side crop), blending into the page only on its left (long eased fade); no top / bottom fades or vignette (round 65b). Off = full-screen crop with the left-third wash. */
    const val PROFILE_BG_WHOLE = true
    /** Profile background "from catalogs" and the chosen catalogs are per profile (each profile's own picture pool); the TV-wide values are copied to every profile once. Off = one setting for the TV. */
    const val PROFILE_BG_PER_PROFILE = true
    /** Cloud settings also carry the profile background settings and Roulette's sidebar entry, catalogs / Automatic and source weights. Passthrough switches and the saved night level stay on the TV. Off = round 52 set. */
    const val CLOUD_SETTINGS_65 = true
    /** Stream info panel: every row that can apply to this engine is there from the start ("—" until known, "OK" for Paging / Thermal), its scale is worked out once when it opens, tabular digits; size and row positions never change while open. Off = rows come and go, re-scaled each time. */
    const val STATS_STEADY = true
    /** Expanded synopsis: the title's logo (same request as the details page, details logo height) in place of the title text; the name when there is no logo. Off = title text. */
    const val SYNOPSIS_LOGO = true

    // ---- Round 66 ----
    /** Modern subtitle panel: official beta.4's format tag (SRT / ASS / VTT...) at the end of each row's second line, after the language and the SDH / Forced / CC tag. Off = no format tag. */
    const val SUB_FORMAT_TAG = true
    /** Series ratings graph polish: the side panel starts 24 dp after the grid's real right edge (no overlap at any season count), season year on its own two-line header, long-show season bars labelled from an overlay row, only the focused season's bar bright, no hint lines, empty state as one centred line; OK on an episode does nothing. Off = round 65 graph. */
    const val GRAPH_V66 = true
    /** Roulette / Library reel: a landing whose pending spin was never drawn (fast pick, second and later shuffles) still spins in full over fillers and eases onto the pick (1.8 s), and Roulette keeps the pending spin on screen at least 600 ms; spinning posters blurred harder (1/16 decode), dimmed to ~33% and slightly desaturated. Off = round 65 reel. */
    const val REEL_V66 = true
    /** Details left darkening uses official's proportions (78% wide, official stops), drawn uncut; the "scrolled past the hero" check (left darkening fade-out and the trailer's Pause on scroll) looks at how much of the hero is still on screen (under 45% = past), not at row indices, so removed or added rows can't shift it. Off = round 65 (86% fade cut at 78%, index check). */
    const val DETAIL_SCRIM_V66 = true
    /** Details quality line on new releases: titles released in the last 120 days, or under a year old with no 4K found yet, are checked again after 12 h; an expired result (up to 30 days old) still shows at once while a fresh lookup runs in the background, then the line updates. Older titles keep 7 days. Off = round 65 (1 day near release, 7 days else, expired = blank until looked up). */
    const val QUALITY_REFRESH_V66 = true
    /** Details editions also need a fair share of the title's releases: the edition's releases hold 15%+ of all seeders seen for the film and 25+ seeders, from 2+ different release groups; a built-in list of films with no official Extended / Director's Cut (MCU first, `NuvioCEditionBlocklist`) never shows those two. Cache mark e66. Off = round 65 rules. */
    const val EDITIONS_V66 = true
    /** Taste polish: 3 dp focus room at the top and bottom of every card-page list (whole-rows rule counts it), no "Open ›" drawn on focused cards (the accent edge already says it opens; it covered posters), page header on one baseline, no key-hint copy, held Up / Down scroll a list one row at a time and stay in it (only a single Up from the first row leaves), hours in 12-hour time (ticks every 3 h), and everything opened from Wrapped uses that Wrapped year, never All time. Off = round 65 Taste. */
    const val TASTE_V66 = true
    /** Cast page filmography: titles with no release date yet (announced, in production) count as the newest and come first; dated titles follow, newest first as before. Off = undated last (official). */
    const val FILMO_UNDATED_FIRST = true
    /** Modern player controls: the left pills are 3 dp narrower per side (text-only pills 13 dp sides, at least 74 dp wide); text size, height, alignment and focus rings unchanged. Off = round 57 pills. */
    const val CLEAN_PILLS_NARROW = true
    /** Profile screen background: a profile with no picture uses the page's own colour with a soft tint (no grey), inside the same right-aligned box, so switching profiles never changes the box; focusing Add Profile keeps the last picture; old and new pictures crossfade at one size; the startup splash draws the picture in that same box with the same left fade and shade, so the hand-over shows no change. Off = round 65b. */
    const val PROFILE_BG_V66 = true
    /** Background trailer layer: a new trailer (another details page opened from More like this, a filmography, etc.) gets a fresh player view keyed on its link; the old view lets go of the shared player before the new one takes it, so the new page always gets picture and its own first-frame signal (no black screen with sound). The Home-to-details hand-over (same link) is unchanged. Off = one view reused across links. */
    const val TRAILER_HANDOVER_V66 = true
    /** Modern subtitles panel: a "Sync to audio now" row under the tracks while an add-on subtitle is on, running official's audio-based sync for that subtitle on this episode only, with official's progress / result line under it, or the reason it can't run (setting off, mpv with audio sampling off). Official automatic sync unchanged. Off = no row. */
    const val SYNC_AUDIO_NOW = true
    /** Featured carousel round 66 (option A): picture full height, ~91% wide, right-aligned, soft left darkening close to round 64; tag chips (context, rank, new / new season, you rated) above a logo in one fixed box (same size for every title); one line of certificate, genres, year, length and the cached quality badges; two-line synopsis; "Starring" with up to 3 names; buttons Play / Resume (no progress bar), Details, Watchlist, Trailer; Right from the last button = next title, Left from Play = previous title, a second Left opens the sidebar; dots, no arrows. Slides follow the title, not its position, so a list reload never flashes another title, and page changes are single (a manual change holds the timer). Off = round 65 carousel. */
    const val FEATURED_V66 = true
    /** Settings > Subtitles: official beta.4's "Customize ASS/SSA styling" switch beside the other subtitle options (the Modern subtitles panel has no style list, so it was only reachable from the Default style's panel). Off = panel only. */
    const val SUB_ASS_IN_SETTINGS = true

    // ---- Round 66b ----
    /** Featured carousel 66b: one context line in the round 65 style (no chips, no rank line) sitting 10 dp above the logo's real top edge; picture's left edge fades in (no bar); genres line, then year • length (hr / min) and the details page's own quality badges (max 4) on their own line; badges looked up quietly in the background once per title; no Starring, no Watchlist; Play names the episode (Play S1 E1 for an unstarted show), Details is a pill with icon and text, Trailer is the details page's trailer button; 380 ms move into Continue watching with the picture crossfading straight into it. Off = round 66 carousel. */
    const val FEATURED_V66B = true
    /** Featured context line: more kinds of true facts when nothing time-bound applies (tonight / this week wording, new season out, final season, returning series, season and episode count, new release, part of a collection, anniversaries for shows). Off = round 52 tags. */
    const val TAGS_V66B = true
    /** Background trailers load paused when the page has asked for paused (Pause on scroll with focus at Cast or lower, a covering page): they never start with sound low on the page; they play once you're back at the top. Off = loading always starts playback. */
    const val TRAILER_LOAD_PAUSED = true
    /** Profile background shade about 10% darker, drawn as a dithered gradient with more stops (no banding). Off = round 53 shade. */
    const val PROFILE_SHADE_V66B = true
    /** Calendar settings (bells, hidden titles, followed services, days shown) sync with the profile's other settings on the Nuvio account, so other devices get them; the time zone override stays on each device. Off = Calendar settings stay on the TV. */
    const val CALENDAR_SYNC = true
    /** Taste hours read "9pm" / ticks "12am 3am … 9pm" (lowercase, no space). Off = "9 PM" / "9p". */
    const val TASTE_HOURS_PM = true

    // ---- Round 66c ----
    /** Featured carousel 66c: Play and Details only (14 dp apart; Trailer and Watchlist removed), Play names the episode for shows (Play S1 E1 when unstarted), Right on Details changes the title and keeps focus there; age rating chip (the details facts-line chip) starts the genres line; word quality badges are solid light tiles (Modern player size badge look), Dolby / DTS stay logos; synopsis three lines; picture edge fade drawn as an overlay; move into Continue watching back to round 52 (300 ms, lift 18%, gone at 70%) with alpha applied per draw. Off = round 66b carousel. */
    const val FEATURED_V66C = true
    /** Series graph: the season averages card's header says only "SEASON AVERAGES". Off = "… · ALL 38 · BRIGHT = ON SCREEN" on long shows. */
    const val GRAPH_AVG_PLAIN = true
    /** Profile background left darkening in the page's own colour, ending at 30% of the width (smooth S-curve, dithered); the picture right of it untouched; bottom fade as before. Off = round 66b shade. */
    const val PROFILE_SHADE_V66C = true
    /** Modern player More panel: "Sync subtitles to audio now" entry while an add-on subtitle is on (same action as the subtitles panel row). Off = subtitles panel only. */
    const val SYNC_AUDIO_IN_MORE = true

    // ---- Round 66d ----
    /** Featured carousel 66d: smaller, quieter badge line (11 dp outlined badges, text at 80%, Dolby / DTS logos in the same 11 dp box, 4 dp apart); shows put "5 seasons" on the year line in place of the episode length, so the genres line is genres only; synopsis a touch smaller and dimmer (11.5 sp at 64%, still three lines); 8 dp between the genres line and the logo. Off = round 66c carousel (filled tiles). */
    const val FEATURED_BADGES_V66D = true

    // ---- Round 66e ----
    /** Featured carousel 66e, the details page's order: genres line (age rating chip, genres, one line with "…"), ratings line (top 3, MDBList order, space held while loading), synopsis four lines, then year • seasons | badges; resolution badges (4K, 1080P, 720P, 480P) filled, others outlined; seasons from TMDB (then the catalog, then the length). Off = round 66d carousel. */
    const val FEATURED_V66E = true
    /** Context line: "IN CINEMAS NOW" / "IN CINEMAS <day>" retired (they showed on films that went straight to streaming). "NEW ON DIGITAL" stays. Off = cinema lines back. */
    const val TAGS_NO_CINEMA = true
    /** Context line gets a second part after a dot saying what the title is: LIMITED SERIES, FINAL SEASON, <STREAMER> ORIGINAL (shows), A24 / NEON / STUDIO GHIBLI / PIXAR / BLUMHOUSE, <EDITION> AVAILABLE (films), CRITICALLY ACCLAIMED (Metacritic 81+ or Certified Fresh 95%+). Only data already fetched; never history. One line: the second part goes when it doesn't fit. Off = one part. */
    const val TAGS_SECOND_PART = true
    /** Carousel to Continue watching, same look: the Continue watching picture fades with its alpha applied per draw (no full-screen copy per frame), the carousel stays built (hidden) for 20 s after moving into the rows so Up has nothing to rebuild, and the move up starts on the first frame. Off = round 66c behaviour. */
    const val CW_TRANSITION_V66E = true

    // ---- Round 67 ----
    /** Profile screen shade, Netflix style, in the page colour (#0B0B0D), three dithered layers built once per size: the whole picture dimmed 38%; a left ramp 100% / 97% / 90% / 70% / 42% / 16% / clear at 0 / 14 / 24 / 34 / 44 / 54 / 62% of the screen width; a top fade 40% to clear by 18% of the height and a bottom fade clear at 55%, 50% at 80%, 85% at the bottom. Same 85.4% box; the splash draws the same shade. Off = round 66c shade. */
    const val PROFILE_SHADE_V67 = true
    /** Roulette and Library Random pick reel: posters decoded at 1/4 (was 1/16) and stack-blurred once by Coil (radius 6 px on the small bitmap), kept in the memory cache as nuvioc_reel_blur_…; no live RenderEffect, no per-frame work; 33% dim and desaturation kept. Off = round 66 1/16 decode. */
    const val REEL_BLUR_V67 = true
    /** Two or more pills side by side get 14 dp between them (Roulette result: Play episode / Open show / Shuffle; Library Random pick: Open / Shuffle), like the carousel since 66c; round buttons next to a pill keep 8 dp. Off = 8 dp. */
    const val PILL_GAP_V67 = true
    /** Featured carousel Play pill text from data already held (Continue watching entry, progress, watched list): Play first episode / Resume S2 E4 · 18 min left / Play next · S2 E5 / Start season 3 / Play new episode / Play / Resume · 42 min left / Watch again. A next episode that isn't out yet keeps Play. One line: the part after " · " drops first when it doesn't fit. Off = round 66c text. */
    const val FEATURED_PLAY_TEXT_V67 = true
    /** Quality badges wait for digital: a film whose cinema date is in the last 365 days and that has no digital (TMDB type 4) or disc (type 5) date on or before today in ANY country shows the dim NOT YET ON DIGITAL label and makes no Torrentio or QualiCache call; cached badges for it are ignored until the digital date passes. Checked before the lookup (details: waits within the settle and the Information fetch; carousel: one TMDB release-dates call per recent film, kept 12 h). Series unchanged. Off = the check only runs after Torrentio finds nothing (US dates). */
    const val QUALITY_DIGITAL_GATE = true
    /** Details episode cards show their ratings from the start (since round 65 they only loaded when the Series graph opened): loaded behind the opening gate (1.2 s, or at once on scroll) in its own slot after the others, fetched and parsed off the main thread, delivered in a small leaf state that only the episodes row reads (no page state update, the hero doesn't recompose); the rating sits on the length line, so cards keep their height; the graph reuses the result. Off = ratings load when the graph opens. */
    const val EPISODE_RATINGS_EARLY = true
    /** Collections (follow Home's layout) get their title info in Home's order: the meta add-on (the collection's own background prefetch, no extra call) and TMDB fetched at the same time, the add-on meta applied first, then TMDB only for the fields the TMDB settings allow (basic info, artwork, details). No switch to other info when the details page opens. Off = TMDB first, the add-on only when TMDB fails. */
    const val COLLECTION_META_ORDER = true
    /** Add-ons page Service health: a "Service health" card after Refresh add-ons (summary line, five dots) opening a summary page (Check again, Status sources, counters, three columns); each add-on card ends its second line with dot, state and detail (space held from the first frame). Checks only when the page opens and on Check again: the TV GETs each enabled add-on's own manifest (3 at a time, 6 s), up to 4 status sources you add (IbbyLabs, Gatus, Uptime Kuma, Better Stack, Statuspage, Instatus; same host only; per profile, synced) are read once per run and matched by hostname, and TorBox's account (plan, days left) and status page. Separate locked-down HTTP client, https only, 2 MB cap, no redirects off the host; the TorBox key only ever goes to api.torbox.app; addresses shown as hostnames only. Off = no card, no checks. */
    const val ADDON_HEALTH = true

    // ---- Round 67b ----

    // ---- Round 68 ----
    /** Service Health copy and look (needs ADDON_HEALTH): capitalised titles and buttons, Add-ons row with an outline shield icon and no dots, "Checked 2 minutes ago" texts, an "Uptime Tracker" header with no tracker or source names, each row's host (never a path) under its name in 12 sp with the dot on the name line, columns down to the bottom margin. Off = round 67b copy and look. */
    const val HEALTH_V68 = true
    /** Service Health keeps a finished check for 5 minutes per profile (memory only): opening the Add-ons page or the summary doesn't re-check, Check Again is greyed with "Available in N min". Off = a check on every open. */
    const val HEALTH_HOLD_5MIN = true
    /** Service Health check order: any number of status sources on, read once each per run; for every item the first source in order with a clear state decides, an unknown or missing item goes to the next, an unreachable / unreadable / stale / 429 source is skipped for the run, and This TV checks whatever is left. Move Up / Move Down on the Status Sources page; This TV is always last. Off = round 67b one source at a time. */
    const val HEALTH_CHAIN_V68 = true
    /** Modern OSD About panel: the ratings line's space is held only while loading and dropped once loaded with no ratings; ratings looked up once per title per playback (player-scoped cache); synopsis layout remembered across scroll steps; a "NuvioC osd about" trace slice. Off = round 67 panel. */
    const val OSD_ABOUT_V68 = true
    /** Roulette / Library Random reel frame: border in the theme accent at focus ring width plus a soft ~14 dp accent halo outside it (drawn once per size), for the whole spin and on YOUR PICK; Roulette Movies / Shows cards get the same halo (fill stays off). Off = 2 dp white border, round 67 cards. */
    const val REEL_GLOW_V68 = true
    /** Taste: Viewing hours axis in 12-hour form (12am · 6am · 12pm · 6pm · 11pm), no "Titles together" label on Faces you watch most, OK on a face opens a Taste list of the titles they were in for the page's scope (from this profile's saved cast / directors, no new lookup). Off = round 67 behaviour (face opens the cast page). */
    const val TASTE_V68 = true
    /** Calendar List view: no bell / tick slot on rows (watched rows stay at 60%), Right from a row goes to the side card's buttons; side card with a 170 dp picture, no rating on the meta line, synopsis up to 6 / 9 lines, even 6 dp line gaps, scrolls for long content. Off = round 67 layout. */
    const val CALENDAR_V68 = true

    // ---- Round 69 ----
    /** Pause screen ("idle" screen) appears 8 s after a manual pause (was official's 5 s). Off = 5 s. */
    const val PAUSE_IDLE_8S = true
    /** No pause screen while the stream info HUD is on screen (it would cover the HUD); it appears once the HUD is turned off and the pause lasts. Off = pause screen over the HUD. */
    const val PAUSE_IDLE_NOT_OVER_HUD = true
    /** Calendar List side card (board 1): synopsis 13 sp (was 14), 3 lines with a Next from list / 5 without (was 6 / 9), so Open Film / Open Show shows without scrolling. Off = round 68 sizes. */
    const val CALENDAR_V69 = true
    /** Profile screen: the round 67 shade is drawn over Catalog, Custom and no-picture backgrounds too (it was only drawn over the built-in TMDB picture, so the box's left edge showed as a hard line at 14.6% of the width). Splash already used the shade. Off = trending only. */
    const val PROFILE_SHADE_ALL = true
    /** Start-up profile screen has no Add Profile button (Settings › Profiles keeps it; shown anyway if there are no profiles). Off = shown at start-up. */
    const val PROFILE_NO_ADD_START = true
    /** Modern Home hero: no status word (Released / Ended / Continuing…) beside the age rating. Off = shown. */
    const val HERO_NO_STATUS = true
    /** Featured carousel films: no "UP NEXT · N MIN LEFT" context line (the Play pill already says it); the next true line shows instead. Off = shown. */
    const val TAG_NO_TIME_LEFT = true
    /** Details: the facts line under the buttons (age rating • genres • seasons) and its top gap are skipped when there is nothing to show (brand-new titles), like the ratings row. Off = an empty 22 dp line. */
    const val DETAIL_EMPTY_FACTS = true
    /** Clearlogo top-left (the OSD's box and place, over the OSD top shade) while the seek overlay shows during fast-forward / rewind with the controls hidden; fades with it; reuses the cached logo. Off = no logo while seeking. */
    const val SEEK_LOGO = true
    /** Seek bar (needs SEEK_BAR_STYLE): 4 dp focused and unfocused with 4 dp reserved, same track colour; focus shows only as the knob. Off = 4 / 6 dp with 6 dp reserved. */
    const val SEEK_BAR_FLAT = true
    /** Per-show episode shuffle (on / off and include watched) travels with the profile in the fork's synced settings entry (needs CLOUD_SETTINGS_65); official sync payloads untouched. Off = this TV only. */
    const val SHUFFLE_SYNC = true
    /** Bar chart labels (Taste bar pages and charts, Series graph season ticks): 8 sp, in their own row, each centred exactly on its bar's centre, may be wider than the bar, thinned to every Nth bar so neighbours never touch, the ends never pushed inwards. Off = labels inside each bar's column. */
    const val BAR_TICKS_V69 = true
    /** Stream info HUD (board 3): one 440 dp column, 13 sp at real size with no scale-to-fit, related values merged on one line (Position · rebuffers, Container · Size · File bitrate, Display · lead, Bitrate · dropped, Route · underruns, Buffer · Speed, Loaded · last request · errors, CPU · clock · memory…), section names as thin accent divider lines, labels 68% white, values #F5F5F5, box 86% black, Paging / Thermal only when warning, filename marquee kept. Off = round 65 HUD. */
    const val HUD_V69 = true
    /** Service Health (board 4, needs HEALTH_CHAIN_V68): only Working (green) or Down (red); rate-limited counts as Working, trouble / maintenance / can't reach / blocked as Down; counters "N Down · N Working"; host line 11 sp; TorBox row shows just its address (no plan / days, no account call) and its state comes from TorBox's own status page (status.torbox.app, Better Stack: API / Torrent / Usenet / WebDAV, else the page's overall state), falling back to This TV's check of api.torbox.app; TVmaze probed at /shows/1 (its root redirects off the host). Off = round 68. */
    const val HEALTH_V69 = true
    /** Focus returns (needs DETAIL_RETURN_GUARD for the hold): closing playback lands on the episode card (restore retried every frame for up to 3 s instead of 24 frames; the return guard armed once the card has focus, not at resume; the stopped player's late release waits until the restore lands or 1.5 s); Back from a filmography lands on that person (the cast row scrolled to them first, same retry and guard; gone from the list = first cast card). Off = round 68 restores. */
    const val FOCUS_RETURN_V69 = true
    /** Roulette (board 5): Refine pill off-state like the dropdown pills (16% white fill, white text); the reel stays full of posters to the screen edge after the pick (Roulette and Library Random pick); landing ~2.8 s (was 1.8), full spin 20 steps (was 12), same easing; nearer posters brighter; 4% bump with one frame / halo pulse on landing. Off = round 68. */
    const val ROULETTE_V69 = true
    /** Subtitle sync status pill (board 9): small text pill bottom-left, 40 dp in, 22 dp tall, 11 sp, 85% white on 45% black, 12 dp icon. "Syncing subtitles…" only if still running after 1.5 s, "Subtitles synced" 2.5 s (also when not needed), "Couldn't sync subtitles" 3 s; once per subtitle (re-checks quiet unless over 5 s); hidden while the controls or a panel cover the corner (a waiting result keeps its time); lifts above Skip Intro. Settings › Subtitles "Show sync status", on by default. Off = no pill. */
    const val SUB_SYNC_PILL = true
    /** Taste Overview: a third bottom card "On this day": what this profile watched on this date a year ago (else that week a year ago, then this date two years ago, else "Nothing watched a year ago"), from the profile's own history (Nuvio Sync alone is enough); rows open the title, Back returns to the row. Off = two bottom cards. */
    const val TASTE_ON_THIS_DAY = true
    /** Quality badges (board 7): one look in details, the Featured carousel and the OSD: 12 dp tall, outlined 1 dp at 55% for everything, only 4K filled (white 90%, dark text); the OSD file size keeps a soft see-through fill (never like 4K); 9 sp bold caps; Dolby / DTS logos 8 dp in their box; SDR in the visual slot when the release names no HDR / DV / HLG; series badges from the episode before the latest, then the latest (cache entries marked e69, older ones read again once). Off = round 66e / 64 badges. */
    const val BADGES_V69 = true
    /** Sidebar style "Fade" (board 14c, design A): Settings › Layout "Sidebar style" = Classic / Modern / Fade (official's Modern switch plus one fork value, synced per profile). Closed = nothing on screen; open = a dark dithered fade from the left (page colour 94% / 88% / 62% / 25% / clear at 0 / 18 / 30 / 40 / 48% of the width), no blur, no box; one centred cluster (profile, pages, Settings 18 dp lower), rows 40 dp, icon 22 dp, 14 sp SemiBold, 160 dp wide, 30 dp in; unfocused names 62% white with a soft shadow, the focused one dark on one shared white pill moved by translationY (spring; snaps on key repeat); open 200 ms with items staggered 15 ms, close 120 ms items then the layer 150 ms 40 ms later; graphicsLayer alpha / translation only, built once and kept while hidden; perfetto slices "NuvioC sidebar open" / "close". Keys and focus are Modern's. Off = two styles (Modern switch). */
    const val SIDEBAR_FADE = true
    /** Modern player panels (boards 10, P1-P10, Modern style only): one floating card for every panel, 20 dp from the edges, 18 dp corners, rgba(14,15,19,.78), 1 dp 10% white edge, no blur, no full-screen dark layer (More had 35%, the others 45%); 298 dp (Subtitles, Audio, More, Chapters, Watch Party) or 400 dp (Sources, Episodes, Details); long lists full height, More and Watch Party content height from the bottom; Subtitle delay in the same card, centred; each card its own layer. Only the outer card changes: lists, tabs, rows and every focus modifier inside keep their code. Details gets a Crew tab (0 About, 1 Cast, 2 Crew; crew leaves the Cast tab). Off = round 68 panels. */
    const val OSD_PANELS_V69 = true
    /** Details "Comments" row (boards 8a, 8b): Trakt comments, IMDb user reviews (IMDb's GraphQL, by helpfulness, 25 a page) and TMDB reviews (20 a page, films and shows); tabs All / Trakt / IMDb / TMDB with each source's full count only for sources that answered (one source = no tabs, its mark by the title; none = no row), then a Most liked / Newest pill; paging per source, no caps (next page within 5 cards of the end); All = turns between sources (Most liked) or one list by date (Newest); cards with source mark, bold likes, IMDb title, rating chip, blurred spoilers with an amber chip; Down from the row above lands on the selected tab, Down from tabs to that tab's last card, Up from a card to the selected tab. Works without Trakt (the official Trakt-only loader stays idle). Off = official Trakt comments. */
    const val COMMENTS_V69 = true
    /** Player buttons setting (boards 13a, 13b): the picked style's real bottom row at 1:1 (Modern: Left 358 dp, fixed centre, Right 358 dp, More tray; Default: its row and the More tray), "room for N" per group, OK lifts (dashed outline), Left / Right inside the group, Up / Down to the other allowed groups, OK drops and saves, Back cancels; a full group pushes its last button into More; nothing scrolls or clips. Off = round 47 list dialogs. */
    const val OSD_BUTTONS_V69 = true

    // ---- Round 69b ----
    /** Modern panels: More, Details, Episodes, Chapters and Sources draw their content at one shared 85% scale (smaller type and rows, more text fits; card sizes on screen unchanged), Chapters in the 400 dp card, More capped to the screen; Details: Left or Right from About / Cast / Crew goes to the tabs, one Back closes See more and the next returns to the list (focus kept), the person view scrolls so Known For is never cut. Off = round 69 panels. */
    const val PANELS_V69B = true
    /** Subtitle sync pill also shows while the controls are up, centred just above the seek bar (title block left, time right). Off = hidden while the controls show. */
    const val SUB_PILL_OVER_BAR = true
    /** Comments row fixes (needs COMMENTS_V69): each source joins as soon as it answers; the reader and the cards use the ratings row's real Trakt / IMDb / TMDB logos (the reader showed Trakt for every source); the Episode pill opens the episode picker in Episode mode; Most liked / Newest is a dropdown; Up from the row below lands on the last focused card; Settings › Tracking › Sources › "Comments sources" (Trakt, IMDb, TMDB; synced per profile). Off = round 69 row. */
    const val COMMENTS_V69B = true
    /** Profile screen (left column): heading and profile circles anchored to the top (64 dp in), 14 dp between circles, 14 dp under the heading. Off = centred block. */
    const val PROFILE_TOP_V69B = true

    // ---- Round 70 ----
    /** Details "Reviews" row (was Comments; board 1): cards with the author left, the source wordmark top right (Trakt mark + word, IMDb block, TMDB wide logo, all 19 dp), IMDb review title, text, footer with the rating chip coloured by score (8-10 green, 6-7 amber, 4-5 orange, 1-3 red, white text) and "214 likes" on the right (TMDB: the date); no star or thumb icons; Most liked sorts by the likes shown (IMDb asked in vote order), Newest asks IMDb for SUBMISSION_DATE DESC (Trakt / TMDB by date on the TV); a sort change goes back to the start and focuses the first review; "Review sources" in Settings › Tracking (Trakt tick = official's showMetaComments, greyed "Connect Trakt" without Trakt; the Trakt features toggle is gone). Off = round 69b Comments row. */
    const val REVIEWS_V70 = true
    /** Reviews row never pushes the page (needs REVIEWS_V70): reserved from the start with 230 dp placeholder cards, Trakt fetched at once like official, IMDb / TMDB tabs fade in when they answer, one fixed tab-line height, no All tab, no counts, one source = no tabs and no logo; Down from above lands on the first tab. Off = the row appears when the first source answers. */
    const val REVIEWS_STEADY = true
    /** Reviews reader (board 2): one style for every length (body 18 sp / 28 sp, title 20 sp bold, text under the chips, Up / Down scroll with a bottom fade and thin bar), 40 dp sides, 720 dp column, chips rating / date / likes / "3 of 25", IMDb title, wide logo top right for every source, no "click back to close" hint; spoilers as before. Off = official reader. */
    const val REVIEW_READER_V70 = true
    /** Modern player panels (boards P1-P11, needs OSD_PANELS_V69): inside the round 69 card every row is a tile (6% white, 12 dp corners, 4 dp apart; focus white with dark text at 1.03), accent tick on the chosen item, small caps headings; More keeps plain rows with accent focus and the same grow, its choices (Speed, Aspect ratio, Player engine, Night mode) use tiles; card padding larger than the grow and 8 dp list padding (no clipping); widths from the content (Subtitles / Audio / Chapters / Party / choices 220-280, More 250-300, Episodes / Details 320-400, Sources 400 dp); long lists three rows and a half-faded fourth, scrolling keeps a row in view above and below; Subtitles, Audio, Sources bottom left above their pills, the rest bottom right, 20 dp from the edges; no Close buttons (Back closes); Episodes stills 120 x 68 decoded at that size; Details About in one tile. Focus code unchanged. Off = round 69b panels. */
    const val OSD_PANELS_V70 = true
    /** One message spot (player board): the subtitle sync note and the night mode note share one place at top centre, one pill (60% black, 13 sp, small icon), queued (night first, then the sync note), HDR-dimmed. Off = round 69b pill over the seek bar and the separate night toast. */
    const val OSD_MESSAGE_SPOT = true
    /** "Sync subtitles to audio": acts on the subtitle actually on screen (AutoSync's re-timed copy included); an already synced subtitle shows "Subtitles already synced" first and a press while it shows forces the audio sync; results in the message spot; More row "Sync subtitles to audio" with "Unavailable" when it can't run. Off = round 66c button. */
    const val SYNC_AUDIO_V70 = true
    /** Remember the subtitle sync across resumes (ExoPlayer sidecar subtitles): the final cue timing saved per profile, title / episode, subtitle and file (name + size); same file and subtitle on resume = applied at once, no AutoSync run; a different file syncs fresh; a manual delay change or a Sync-to-audio press replaces the saved result. Never touches decoder selection. Off = AutoSync on every resume. */
    const val SYNC_REMEMBER = true
    /** Stream info HUD 300 dp wide (was 440), 11 sp; long file and track names scroll sideways on their own. Off = round 69 HUD. */
    const val HUD_V70 = true
    /** Seek bar block: the chapter / time on the right sit on the bottom of the left block (text baseline on the block's bottom), 8 dp above the bar on both sides (was 12), badges 6 dp under the title (was 8); the subtitle lift uses the real top of the whole block (the right-hand time / chapter included); the 4K filled badge follows HDR dim. Off = round 69. */
    const val OSD_BLOCK_V70 = true
    /** Player buttons editor (and the button's name): "Audio" instead of "Audio tracks". Off = official name. */
    const val EDITOR_AUDIO_LABEL = true
    /** Post-play recommendation: synopsis 15 sp, about 560 dp wide (was 52% of the screen), four lines before "more"; the expanded synopsis uses the details page's synopsis screen with the title's logo. Off = round 69. */
    const val POSTPLAY_V70 = true
    /** Quality badges (board Badges): 14 dp tall with 10 sp semibold text on the details quality line and Home hero / Featured; the player OSD stays 12 dp; Dolby / DTS in a box exactly the height of the badges beside it, the logo scaled to fit inside; on Home the outline and text take the colour of their line (4K stays filled). Off = round 69 badges (12 dp everywhere). */
    const val BADGES_V70 = true
    /** Fade sidebar polish (board 3): no Profile → Home jump (first opening tracked by its own flag), no grey flash (the dark name drawn only inside the highlight's shape, no colour animation), names in the app font, medium weight; Profile 38 dp avatar, 16 sp name, taller row, accent highlight; 1 dp 14% hairlines above the pages and Settings; darker fade (97 / 93 / 72 / 32% at 0 / 20 / 32 / 43%, clear by 52%). Off = round 69 Fade. */
    const val SIDEBAR_FADE_V70 = true
    /** Details Information: a "Where to watch" line after Awards (ledger style, 136 dp label column, 13 sp): TMDB watch/providers (US) from the Info call already made (append_to_response), streaming first then rent / buy tagged "Rent · Buy", 22 dp icons with names, a dash when empty, "US · JustWatch" credit, not focusable. Off = no line. */
    const val WHERE_TO_WATCH = true
    /** Production / network cards: all white; plain names bold near-black (were #B3B3B3); mostly white logos (luminance checked once loaded, cached per logo) drawn tinted near-black. Off = round 64 cards. */
    const val COMPANY_CARDS_V70 = true
    /** Details tagline 13 sp (was 14) so it fits two lines. Off = 14 sp. */
    const val TAGLINE_13 = true
    /** Closing playback: focus asked for on the saved episode card every frame for the first frames after return, and Play may not take focus meanwhile. Off = round 69 restore. */
    const val EPISODE_FOCUS_V70 = true
    /** Back from a filmography: official behaviour again (the person part of FOCUS_RETURN_V69 off; the episode part stays). Off = round 69 person restore. */
    const val FILMO_FOCUS_OFFICIAL = true
    /** Modern hero on Home shows the original language whenever the hero's TMDB extra info has it (no new request), like Collections. Off = Collections only. */
    const val HERO_LANGUAGE_SAME = true
    /** Modern hero: no dot after the age rating. Off = dot. */
    const val HERO_NO_AGE_DOT = true
    /** Profile background: the picture's own left edge fades out with an alpha mask (no hard line at the box edge on any picture); one picture per background link per launch, kept in memory, so profiles sharing the rotating link don't fetch a new one on focus. Off = round 69 shade. */
    const val PROFILE_BG_V70 = true
    /** Profile screen: the top of the text on the left lines up with the top of the clock. Off = round 69b. */
    const val PROFILE_ALIGN_V70 = true
    /** Splash after choosing a profile: the background title's logo and genres bottom right, as on the profile screen. Off = picture only. */
    const val SPLASH_LOGO_GENRES = true
    /** Settings › Profiles › Manage profiles in the start-up look: left column, top-anchored, same picture and shade, clock, title "Manage profiles", pencil on the focused circle (OK opens today's edit screen), Add profile as the last circle. Off = old layout. */
    const val MANAGE_PROFILES_V70 = true
    /** Calendar Month view day cells (board 7): up to three small posters (26 x 39 dp) fanned from the bottom right, "+N" for the rest, never touching the date; shrinking to fit, then two, then one with "+N"; decoded at their size. Day number, arrows, day panel, focus and scroll unchanged. Off = backdrop mosaic. */
    const val CALENDAR_MONTH_POSTERS = true
    /** Calendar List side card synopsis 12 sp (was 13). Off = 13 sp. */
    const val CALENDAR_SYNOPSIS_12 = true
    /** Calendar drops re-releases: every film date compared with the film's real first release from TMDB (one cached lookup per film), dates more than a year later dropped; belled films keep every date. Off = round 68 rule. */
    const val CALENDAR_NO_RERELEASES = true

    // ---- Round 71 ----
    /** Search from upstream PR #4981 (Search part only, our own code since round 72; Modern and Default since SEARCH_TWO_LAYOUTS): Modern / Classic / Grid results (hero scene, trailer, enrichment, row memory) and Settings > Layout "Search layout" (Follow Home layout by default). Discover keeps today's code. Off = the Search layout section is hidden and Search follows Home's layout. */
    const val SEARCH_PR4981 = true
    /** Modern panels in one frame: every panel except Stream info and More is the same height with the same top and bottom lines; Subtitles, Audio, Sources left, the rest right. Off = round 70 sizes. */
    const val PANEL_FRAME_71 = true
    /** Panel rows focus with the theme accent: 2 dp accent ring on a lighter tile, accent tick; list keeps room so the grow and ring are never clipped. Off = white focus. */
    const val PANEL_ACCENT_FOCUS = true
    /** Skip Intro is hidden while any player panel is open (it comes back when the panel closes, if the intro still runs). Off = it can show over a panel. */
    const val SKIP_INTRO_PANEL_HIDE = true
    /** Sources panel cards use official's content again (badges on top, Playing pill, description, add-on logo); only the container follows the panels. Off = round 70 tiles. */
    const val SOURCES_OFFICIAL_CARD = true
    /** Watch Party panel 420 dp wide, 13 sp rows. Off = round 70. */
    const val PARTY_WIDE = true
    /** Stream info box 360 dp wide (was 300). Off = 300 dp. */
    const val HUD_WIDE_71 = true
    /** Badge size back to round 69 (12 dp, 8 sp) everywhere; round 70's larger logos inside the box stay. Off = round 70's 14 dp badges. */
    const val BADGES_SIZE_69 = true
    /** Home carousel line (year, runtime / seasons, dots, outlined badges) in the synopsis colour. Off = brighter line. */
    const val CAROUSEL_LINE_COLOUR = true
    /** Fade sidebar: no separator lines, closed = icons only; focus behaviour of the Classic sidebar (focus tint, white text, grow; current page in accent). Off = round 70 look. */
    const val SIDEBAR_FADE_V71 = true
    /** Reviews: official TMDB logo; Down lands on the open tab; Up from Information lands on the last card; empty episode reviews get a focusable card. Off = round 70. */
    const val REVIEWS_V71 = true
    /** Where to watch without the "US · JustWatch" credit. Off = credit shown. */
    const val WATCH_NO_CREDIT = true
    /** Profile background shade drawn as one dithered fade (no banding). Off = round 70 shade and mask. */
    const val PROFILE_SHADE_DITHER = true
    /** Focus back on the episode card after playback: keeps asking until the card has focus, Play can't take it meanwhile. Off = round 70. */
    const val EPISODE_FOCUS_V71 = true
    /** Calendar Month view day cells like upstream PR #4945: up to 3 posters 16 x 24 dp at the bottom left, 11 dp apart, "+N" as text after them. Off = round 70 stack. */
    const val CALENDAR_MONTH_PR4945 = true

    // ---- Round 72 ----
    /** Modern panels in one real slot: the frame height, outer edge and bottom line are measured in real dp, so panels drawn at the round 69b content scale (Sources, Episodes, Chapters, Details, More) match Subtitles / Audio / Watch Party exactly. Off = round 71 (scaled panels came out shorter). */
    const val PANEL_SLOT_72 = true
    /** 8 dp between rows in every Modern panel (official Sources spacing) and 10 dp of room on each side of every panel list, so a focused row's grow and ring never clip. Off = 4 dp / 6 dp. */
    const val PANEL_ROWS_72 = true
    /** Modern panel widths: Episodes 460 dp, Chapters 400 dp, Watch Party 380 dp; Stream info box 400 dp. Off = round 71 widths. */
    const val PANEL_WIDTHS_72 = true
    /** The OSD 4K filled badge follows the HDR dim again (round 71's badge revert lost the dim). Off = round 71. */
    const val OSD_4K_DIM_72 = true
    /** Reviews: TMDB logo scaled to the others' height (cards and reader); Down into Reviews lands on the open tab (first by default). Off = round 71. */
    const val REVIEWS_V72 = true
    /** Fade sidebar: 14 dp between page items (Settings keeps its gap), smoother focus glide. Off = round 71 spacing. */
    const val SIDEBAR_FADE_V72 = true
    /** Search layouts: Modern (PR #4981, now our own code) and Default (search as before round 70) only; a saved Classic / Grid reads as Default. Off = Modern / Classic / Grid. */
    const val SEARCH_TWO_LAYOUTS = true
    /** Profile / splash shade: less of the fade spent in near-black, and a coarser dither that survives TV noise reduction (the TV was bringing the bands back). Off = round 71 shade. */
    const val PROFILE_SHADE_V72 = true

    // ---- Round 73 ----
    /** Sidebar style Modern is official's Modern sidebar again: no Compact rail and none of the fork's Modern tweaks (slim, dim, smooth close / page timing, Up to profile, held Left stops). Fade and Classic unchanged. Off = Compact rail. */
    const val SIDEBAR_MODERN_OFFICIAL = true
    /** Fade sidebar: each row draws its own highlight with the Classic sidebar's colour and grow animations (no shared gliding highlight that a fast scroll outran). Off = round 72 glide. */
    const val SIDEBAR_FADE_FOCUS_73 = true
    /** Reviews: Left on the first review card does nothing (held or single press), so focus never jumps to the tabs. Off = round 72. */
    const val REVIEWS_LEFT_STOP_73 = true
    /** Search Default layout: the cards search had before round 70 (official size), not the PR's 1.35x Classic posters. Off = round 72. */
    const val SEARCH_DEFAULT_POSTERS_73 = true
    /** Library Watched tabs (and the Nuvio Sync lists): a title that came without a name gets it from TMDB once (by IMDb ID), kept on the TV, instead of showing the ID. Off = the ID shows. */
    const val LIBRARY_NAMES_73 = true
    /** Modern player panels: bottom on the seek bar line (80 dp from the bottom, was 112), same size. Off = round 72. */
    const val PANEL_LOWER_73 = true
    /** Modern player panels: rows a dark tint (black 34%) instead of white 6%, so they read over bright scenes; the card is unchanged. Off = round 72 rows. */
    const val PANEL_ROWS_DARK_73 = true
    /** Details Information: a TMDB or Wikidata (awards) lookup that failed is shown but not kept for 6 h, so the next visit asks again. Off = round 72. */
    const val INFO_NO_FAILED_CACHE = true
    /** Profile / splash shade: back to round 69's shade (no round 70 picture mask, no round 71 / 72 noise or curve: the stacked fades banded); the box edge is hidden by the shade staying solid for the box's first 2%. Off = round 72 shade. */
    const val PROFILE_SHADE_V73 = true

    // ---- Round 74 ----
    /** Details episodes row: official beta.5's row (seasons slide in, Left / Right past the row's end changes season, season tabs and episodes scroll into view together, Up from an off-screen row brings the hero back) with the fork's focus-return guards. Off = round 73 row (one list item per season). */
    const val EPISODE_ROW_V74 = true
    /** Modern player panels open and close with Sources' motion (fade + a sixth of the width slide, 220 ms): left panels from the left, right panels from the right. Off = round 73 (Subtitles / Audio fade, right panels full-width slide). */
    const val PANEL_MOTION_74 = true
    /** Modern Episodes panel: official's panel (full height, 520 dp, flush right, official header, season pills and cards) on the fork's see-through card. Off = round 73 tile panel. */
    const val EPISODES_PANEL_OFFICIAL_74 = true
    /** Modern Subtitles panel: language-first rows under Built in / Add-ons headings (tag and format chips, source / release line), and the auto sync status as a footer inside the card. Off = round 73 rows, status at the screen corner. */
    const val SUB_ROWS_74 = true
    /** Modern Details panel: opening it hides the controls like the other panels (they come back with focus on the button when it closes); the person view keeps See more / See less and Known For inside the frame. Off = round 73. */
    const val OSD_DETAILS_74 = true
    /** Modern controls: More gets its own round backing after the right icon pill. Off = More inside the pill. */
    const val CLEAN_MORE_CIRCLE_74 = true
    /** Modern player panels: card 90% and rows black 46% (option B) so they read over bright scenes. Off = round 73 (78% / 34%). */
    const val PANEL_READABLE_74 = true
    /** Badges: resolutions read 1080p / 720p / 480p (small p); display only. Off = 1080P. */
    const val BADGE_LOWER_P_74 = true
    /** Search Modern hero: Home's synopsis fit (up to 6 lines, narrowest width that shows it all). Off = official line count. */
    const val SEARCH_HERO_FIT_74 = true
    /** Fade sidebar: page names 16 sp (was 14), profile name 18 sp (was 16). Off = round 73. */
    const val FADE_NAMES_74 = true
    /** Stream info HUD: 10 sp text on 13 sp lines (was 11 / 14). Off = round 70 size. */
    const val HUD_TEXT_74 = true
    /** Details Information: a page left before its info finished shows it on return (the view model keeps the last result and republishes it). Off = round 73. */
    const val INFO_RETURN_74 = true
    /** Settings > Subtitles "Show sync status" travels with the profile's fork settings. Off = this TV only. */
    const val SYNC_PILL_CLOUD_74 = true
    /** Sync subtitles to audio: when auto sync matched the embedded subtitles, the first press says so and offers the audio sync. Off = "Already synced". */
    const val SYNC_NOTE_EMBEDDED_74 = true

    // ---- Round 75 ----
    /** Modern Search rows use Home's Nuvio C card-size rules (rows area height, row gap, focus line, landscape width), so the next row peeks in like on Home. Off = official Search spacing. */
    const val SEARCH_PEEK_75 = true
    /** Modern OSD: the focused button's white circle fills the group pill's and More's full 36 dp height (no grey ring). Pill, buttons and icons unchanged. Off = 32 dp circle inside the pill. */
    const val PILL_FOCUS_FLUSH_75 = true
    /** Details episodes row: every row (also the one sliding out on a season change) works on its own season's focus requesters, so the outgoing row no longer wipes the incoming season's (Down from the season tabs got stuck). Off = round 74. */
    const val EPISODE_REQUESTERS_PER_ROW_75 = true
    /** Modern Search reads Modern Home's own poster-labels setting (official `modern_poster_labels_enabled`), not Classic's, so labels match Home and don't eat the next row's peek. Off = Classic's setting (round 71). */
    const val SEARCH_MODERN_LABELS_75 = true
    /** Modern Subtitles panel: BUILT IN sits inside its first row like ADD-ONS (same small gap under both headings); built-in rows read "Track 2" without "from the file". Off = round 74. */
    const val SUB_HEADINGS_75 = true

    // ---- Round 76 ----
    /** Player: about 1 min into smooth playback the next episode's sources are searched once and kept for the whole episode; the stream Next would pick (same release group / next file first) is unlocked ahead (debrid resolver, re-warmed every 12 min; add-on links with a 1-byte request), a list older than 30 min is searched again in the last 3 min, and Next / auto-play / the episode list use the kept list instead of searching. Off = official (search when Next is pressed, or official's preload just before the card). */
    const val NEXT_EARLY_76 = true
    /** Details backdrop and hand-over picture fade with ModulateAlpha (no full-screen off-screen copy while faded, e.g. scrolled past the hero at 15%). Off = default layer. */
    const val BACKDROP_MODULATE_76 = true
    /** Modern OSD: Details panel tabs take official's tab look (focus = solid accent, selected = white); Sources / episode add-on chips show the selected chip white without the grey outline, so it no longer looks focused; Episodes panel playing / watched marks in the accent. Off = round 74 look. */
    const val OSD_ACCENT_TABS_76 = true
    /** Modern OSD Details panel: people the add-on lists as Director / Writer / Creator stay out of the Cast tab (Crew has its own tab); a show's creators lead the Crew tab. Off = round 69. */
    const val OSD_CAST_NO_CREW_76 = true
    /** Settings > Layout > Home: Fullscreen Hero Backdrop shows once (the per-layout block draws it; the extra copy is skipped). Off = shown twice. */
    const val HERO_BACKDROP_ONCE_76 = true
    /** Details Reviews: switching tab scrolls the row back to its first review, and Down from the tabs lands on it. Off = the row keeps the previous tab's scroll. */
    const val REVIEWS_TAB_START_76 = true
    /** Details Reviews: entering the tab line from above always lands on the open tab (entry target set on the group, no request inside onEnter that could be dropped and fall back to the tab under the old focus). Off = round 72. */
    const val REVIEWS_ENTRY_76 = true
    /** Player parental guide (shown as playback starts): severity in colour, mild yellow, moderate orange, severe red. Off = official grey. */
    const val PARENTAL_COLOURS_76 = true

    // ---- Round 77 ----
    /** Modern Search: the row holding focus says what you searched for after its title ("Movies · results for “dune”", smaller and dimmer); the hero is untouched. Off = plain row titles. */
    const val SEARCH_ROW_QUERY_77 = true
    /** Modern Home, Modern Search and the Roulette result: a one-line "Starring" + three TMDB cast names under the synopsis (12 sp, cut neatly). Only with TMDB enrichment; without it nothing is drawn or reserved. The synopsis keeps its 4 lines; the room comes out of the logo. Off = no line. */
    const val STARRING_77 = true
    /** Modern Home / Search hero logo: when the text leaves free height above it, the logo grows into it (up to 120 dp tall, 320 dp wide, at most 1.4x), still 24 dp from the top; it is decoded larger so it stays sharp. Off = round 59 area box only. */
    const val LOGO_GROW_77 = true
    /** Details More like this from Trakt: under 8 titles from Trakt and the row is topped up from TMDB recommendations (Trakt's first, in order, no repeats by IMDb / TMDB id, up to 20); header source reads "Trakt · TMDB". Off = Trakt only. */
    const val RELATED_TOPUP_77 = true
    /** Player pause screen: stronger left and bottom shade, a corner shade under the clock and a soft text shadow; on bright frames (sampled once as the screen opens) the shade gets stronger again. Off = round 69 look. */
    const val PAUSE_BRIGHT_77 = true
    /** Profile screen: the focused profile's glow is subtler (peak 30% instead of 55%, reaching 7 dp past the ring instead of 10). Off = round 68 glow. */
    const val PROFILE_GLOW_SUBTLE_77 = true
    /** Stream list and player Sources: the release you last played for this title is marked "Last played" (same episode / film) or "Same release" (same release group on another episode) in the accent colour, and focus starts on it when you pick by hand. Per profile, on this TV. Off = no mark. */
    const val STREAM_LAST_USED_77 = true

    // ---- Round 78 ----
    /** Calendar settings: one Extended calendar switch (on by default, per profile, synced). Off = only episodes of shows you follow (films, Coming Soon, the MDBList calendar list and your own lists are left out); bells, reminders, Upcoming and the time zone keep their own switches. On = everything, each part with its own row under "What Extended adds" (Films is new). Off = no switch, all parts as before. */
    const val CALENDAR_EXTENDED_78 = true
    /** Coming Soon filters in Calendar settings (official rows and choice dialogs): How picky (Big releases / Notable / Everything, default Notable), Leave out genres (several, TV Movie ticked on a fresh profile) and Show (Films and shows / Films / Shows), plus the title count. Notable closes the niche-service leak (a film's US subscription service must be a major one); Big also needs TMDB popularity 30+ or a place in Trakt's 100 most anticipated. Off = round 31 rules, no filters. */
    const val SOON_FILTERS_78 = true
    /** Calendar reminder pop-up with several titles: one target per row (OK opens the title's details page), no Film / Show button so the date line gets the full width, See all in Calendar only when some titles did not fit. Off = row plays, Film / Show button, See all always. */
    const val REMINDER_ROWS_78 = true
    /** Calendar month view: official beta.6 motion. The focused day grows 6% with the focus ring, the month slides and fades on a change (direction of travel), and the selected day keeps a soft accent outline while focus is in the day panel. Off = no motion. */
    const val MONTH_MOTION_78 = true
    /** Calendar art fallbacks: a title card in the accent colour (kind and year on top, the name big at the bottom) wherever a Calendar picture is missing (side card, day panel, month cells, list rows, Upcoming, pop-up rows); a poster that is the only picture shows whole over a blurred copy of itself instead of a zoomed crop; no-logo stays the name. Titles still missing art are re-read once a day. Off = round 33 hued card where it existed, blank elsewhere. */
    const val ART_FALLBACK_78 = true
    /** Modern OSD Chapters panel: our card, frame, rows and accent focus, with official's row content (number slot with a play mark on the current chapter, its title in the accent colour, start time, bar plus "N left"). Off = round 70 rows. */
    const val CHAPTERS_OFFICIAL_78 = true
    /** Modern OSD panels: every panel heading uses one style (NuvioCPanels70.headingStyle: 10 sp bold, 1.2 sp letter spacing, 55% white, capitals). Off = each panel's own heading. */
    const val PANEL_HEADINGS_78 = true
    /** Premieres in Continue Watching (official beta.6 setting "Show Premieres in Continue Watching", on by default): episode 1 of a new show you follow, once out, joins Continue Watching, read from our Calendar data. Off = the setting is hidden and nothing is added. */
    const val PREMIERES_CW_78 = true

    // ---- Round 79 ----
    /** Last played / Same release: the stream that starts playing is remembered at player start, whatever started it (auto-play, Play, Continue Watching, Next, a hand pick), and the player's Sources panel knows its title from the first frame. Round 77 saved only hand picks and in-player switches. Off = round 77. */
    const val LAST_PLAYED_START_79 = true
    /** Modern OSD Episodes panel (official size, round 74): the shared small capitals EPISODES heading and no Close button (Back closes), like the other panels. Off = official's big "Episodes" title and Close button. */
    const val EPISODES_HEADING_79 = true
    /** Starring line (option E): "STARRING" in 10 sp spaced capitals at 45%, then the names at 11.5 sp, 88% white, split by faint dots. Modern Home, Modern Search, Roulette. Off = round 77 "Starring A, B, C". */
    const val STARRING_E_79 = true
    /** Modern Home: a catalog reload (add-on refresh) keeps each title's TMDB cast names, so the hero's Starring line stays. Before, the reload dropped them and TMDB was never asked again for that title. Off = round 77. */
    const val HOME_CAST_KEEP_79 = true
    /** Modern Search: the hero (logo, facts, synopsis) starts at the page margin (40 dp), on the same edge as the rows and as Modern Home. Off = 52 dp. */
    const val SEARCH_HERO_MARGIN_79 = true
    /** Premieres in Continue Watching: only shows you saved (library, watchlist, your own lists) or belled; titles in the Calendar only through Extended (Coming Soon, MDBList / Trakt calendars) and dropped shows are left out. Off = every Calendar show (round 78). */
    const val PREMIERES_FOLLOWED_79 = true

    // ---- Round 80 ----
    /** Modern Home with the Featured carousel on: the rows' hero shows the Starring line too (round 77 left it out of the whole Featured layout, so Home never showed it). The carousel itself stays without Starring (round 66b). Off = round 77. */
    const val STARRING_FEATURED_ROWS_80 = true
    /** Starring line: names split by commas, 10.5 sp, grey (55% white) instead of 11.5 sp, 88% white split by dots. Label unchanged. Off = round 79 option E. */
    const val STARRING_GREY_80 = true
    /** Collections (Modern folder page): titles keep their TMDB cast names, so the hero shows the Starring line like Modern Home. Off = no Starring in Collections. */
    const val STARRING_COLLECTIONS_80 = true
    /** Starring names at 65% white (were 55%), so they stand apart from the 45% STARRING label. Off = 55%. */
    const val STARRING_NAMES_LIFT_80 = true
    /** Starring line: when the names don't fit, the last name is dropped whole (down to one) instead of being cut with an ellipsis. Off = cut with "…". */
    const val STARRING_WHOLE_NAMES_80 = true
    /** Modern Home / Collections hero: 8 dp under the hero text instead of 16 dp, so the logo (which grows into free height, 24 dp top clearance kept) gets 8 dp more. Off = 16 dp. */
    const val HERO_GAP_TIGHT_80 = true
    /** Stream list and player Sources: "Last played" / "Same release" as a filled accent pill (history icon, dark text) in the card's bottom-right corner (option B, moved to the bottom by the owner); the card text keeps 132 dp clear on the right so nothing runs under it. Off = round 77 accent text after the name. */
    const val STREAM_MARK_TAB_80 = true

    // ---- Round 81 ----
    /** Modern Home / Collections: a loading row's blank placeholder card no longer puts "Movie" / "Series" in the hero (it flashed above the row title while a collection loaded). Off = the type word shows. */
    const val PLACEHOLDER_HERO_BLANK_81 = true
    /** Modern Search: the hero language comes from TMDB when the add-on gave none, as on Home (round 70 HERO_LANGUAGE_SAME). Off = add-on language only. */
    const val SEARCH_LANGUAGE_81 = true
    /** Modern Search: 8 dp under the hero text instead of 16 dp, as Home / Collections since round 80. Off = 16 dp. */
    const val SEARCH_HERO_GAP_81 = true
    /** Stats panel (round 69 one-column HUD): System shows CPU (load, average, clock) and Memory on their own rows, Throttle joins CPU only when it says something; Network shows Buffer and Speed on their own rows, Loaded / errors join Speed. Same row count and box size; only the file name scrolls, other values are cut with "…" in the rare case they don't fit. Values use " · " (no triple spaces). Off = round 69 rows. */
    const val HUD_FIT_81 = true
    /** Player parental guide: the bar takes the worst severity's colour (red / orange / yellow) instead of the accent. Needs PARENTAL_COLOURS_76. Off = accent bar. */
    const val PARENTAL_BAR_WORST_81 = true
    /** Modern Home / Collections / Search hero: the logo may rise to 12 dp from the top (was 24 dp); the clock is top right, so nothing sits there. The synopsis keeps 4 lines. Off = 24 dp. */
    const val LOGO_HIGHER_81 = true
    /** Featured carousel: the TMDB tagline in place of the 4-line synopsis (details tagline style); no tagline = the synopsis's first sentence, at most 2 lines. Off = 4-line synopsis. */
    const val FEATURED_TAGLINE_81 = true

    // ---- Round 82 ----
    /** Player pause screen: never copies the paused video frame (PixelCopy of the video surface stopped new frames reaching the screen on the TCL / Amlogic TV: picture frozen, sound on); the round 77 bright-scene shade is used every time. Off = round 77 frame sample. */
    const val PAUSE_FIXED_SHADE_82 = true
    /** Clearlogos: a black part boxed in by visible parts of the logo (85%+ of its edge, e.g. Dune's eclipse inside its glowing ring) is left as is instead of being lifted; parts that touch empty space (My Spy) are still lifted. Needs LOGO_DARK_LIFT. Off = round 7 rule. */
    const val LOGO_FRAMED_KEEP_82 = true
    /** Player parental guide: on HDR / Dolby Vision videos it waits 5 s after playback starts, so the TV's own HDR / Dolby Vision badge (top-left on TCL, top-right on Samsung) has gone; the top-left OSD logo also waits while the guide is pending. SDR unchanged. Off = guide at once. */
    const val PARENTAL_HDR_WAIT_82 = true
    /** Modern Subtitles panel: the card also makes room for the sync status line (within its 280 dp maximum), and a status that still doesn't fit wraps to a second line instead of being cut. Off = width from subtitle names only, one line. */
    const val SYNC_FOOTER_FIT_82 = true

    // ---- Round 83 ----
    /** Player seek bar knob 11 dp (5.5 dp radius) instead of 14 dp; bar, reserved height, colours and HDR dim unchanged, so nothing above it moves. Modern and Default. Off = 14 dp knob. */
    const val SEEK_KNOB_83 = true
    /** Pause screen progress line: the played part in the theme accent (the seek bar's brush), with the same HDR / DV dim drawn on top. Track, height and text unchanged. Off = white 90%. */
    const val PAUSE_LINE_ACCENT_83 = true
    /** Details Information Awards: one line per award body, award name white SemiBold, " · " faint, categories 60% white; festivals read "Festivals · Palme d'Or". Off = round 63 plain text. */
    const val AWARDS_NAME_BOLD_83 = true
    /** Details Where to watch: no grey "Rent · Buy" tag after rent / buy services (they stay listed, in the same order). Off = tag shown. */
    const val WATCH_NO_RENT_TAG_83 = true
    /** Fade sidebar compact: names 14 / 16 sp, icons 20 dp, rows 36 dp, 8 dp between pages, profile row 48 dp with a 34 dp avatar, darker fade (NuvioCRound83Rules). Motion unchanged. Off = round 74 sizes, round 70 fade. */
    const val FADE_COMPACT_83 = true

    // ---- Round 84 ----
    /** Sidebar "Activity" page after Library: what was watched and when, newest first, grouped by day, Calendar's List look (62 / 38 list and side card), episode stills, per profile. Off = no page. */
    const val ACTIVITY = true
    /** Activity: this TV logs when each play starts and stops (per profile, on the TV), so rows show "from <start>". Off = finish times only. */
    const val ACTIVITY_PLAY_LOG = true
    /** Activity: hold OK on a row for Open, Play again, Hide from Activity (this profile only, Undo) and Remove from watch history (asks first; a rewatch removes only that Trakt play). Off = OK opens only. */
    const val ACTIVITY_REMOVE = true
    /** Library: the Watched list leaves the list picker for every source (Trakt, MDBList, Simkl's Completed, Nuvio Sync); watch history itself is untouched. Off = Watched lists back. */
    const val LIBRARY_NO_WATCHED = true

    // ---- Round 84b (owner feedback on Activity, 2026-12-14) ----
    /** Activity side card: the title's clearlogo from your meta add-on (as Calendar does, chosen once per row), the when line with a short date ("WATCHED SAT 28 NOV · 10:34 PM"), no repeated film name, Play / Open pinned to the card's bottom and the synopsis filling the space above. Off = round 84 card. */
    const val ACTIVITY_CARD_84B = true
    /** Activity list: day totals in words ("1 film, 2 episodes · 3h 23m") and a time column wide enough for "from 10:24 PM". Off = "3 · 3h 23m", 76 dp column. */
    const val ACTIVITY_LIST_84B = true
    /** Activity: the next older month loads while you are still well above the list's end (and one month ahead after opening), and the art of the next rows is fetched before they scroll in. Off = load at the last 6 rows. */
    const val ACTIVITY_PREFETCH_84B = true
    /** Activity and Calendar: page side margins on Home's 40 dp line (the list's focus room sits inside it), so rows start nearer the edge. Off = 48 dp margins. */
    const val PAGE_MARGIN_84B = true

    // ---- Round 84c (owner feedback on Activity smoothness, 2026-12-14) ----
    /** Activity list: focus is placed once like Calendar (a rebuild no longer pulls focus back to the row or scrolls), list rebuilds after art arrives run off the main thread, and the side card follows focus after a 120 ms rest like Calendar's details. Off = round 84b behaviour. */
    const val ACTIVITY_SMOOTH_84C = true
    /** Activity side card: "From 5:35 PM on this TV" on its own line under "2026 · 2h 6m" instead of one long cut-off line. Off = "Played 5:35 PM–6:06 PM on this TV" at the end of the meta line. */
    const val ACTIVITY_INFO_SPLIT_84C = true

    // ---- Laurels (details hero, 2026-12-16, plan claude/laurels-build-plan.md) ----
    /** Details page: up to three award laurels top right (Oscars / Emmys, one festival, BAFTA, Globes; wins only) from the Information Awards list, over a soft corner shade; fade in when the awards arrive, fade and rise away over the first 96 dp of scroll, hidden during a full-screen trailer. Off = no laurels. */
    const val DETAIL_LAURELS = true
    /** Details action row: watched shows a navy button with the eye in the theme accent (accent fill only on focus); rated keeps its accent star. Off = white-filled watched button. */
    const val STATE_ACCENT_ICON = true
    /** Details action row: no bell on films released more than 120 days ago (kept for shows, upcoming and recent films, unknown dates, or when it's on); the row closes up. Off = bell on every film. */
    const val BELL_HIDE_RELEASED = true
    /** Collections: posters from TMDB sources (ids like "tmdb:603") get their watched tick by looking up the title's IMDb id (the watch history is kept by IMDb id); series test ignores case like Home. Off = TMDB-sourced posters never show the tick. */
    const val COLLECTION_WATCHED_TMDB = true

    // ---- Laurels b (owner feedback 2026-12-16) ----
    /** Details laurels: soft dark shadow under the text and branches, corner shade 72% (was 62%), so they hold over white or bright backdrops. Off = laurels build look. */
    const val LAURELS_LEGIBLE = true

    // ---- Beta.7 merge (official 1.2.0-beta.7, owner's picks 2026-12-16, summary in docs/FORK_CHANGES.md) ----
    /** Modern Home: rows fade out as they scroll up under the hero (official beta.7, which has no setting). Off = rows stay solid, as in beta.6. */
    const val MODERN_ROWS_FADE_B7 = true
    /** Details hero with "Hide logo during trailer" on: official's slide-away (logo and buttons slide down and fade while the trailer plays, snap back after). The setting off keeps our dimmed, still-usable hero. Off = our logo fade with the setting on too. */
    const val HERO_SLIDE_B7 = true
    /** Startup: our splash over the profile backdrop after picking a profile is held for a shorter minimum, since official's launch animation now plays before profiles. Off = round 39 timing. */
    const val SPLASH_SHORT_B7 = true
    /** Player: official's subtitle Sync panel (CC button / OK on the ticked subtitle) drawn in our Modern panel look; our "Sync to audio now" row retires. Off = official's panel look. */
    const val SYNC_PANEL_B7 = true
    /** Player: holding OK on the CC pill turns subtitles off / back on (official beta.7), on Default and Modern controls. Off = hold does nothing. */
    const val CC_HOLD_B7 = true

    // ---- Round 85: Explore (replaces Roulette; plan claude/explore-build-plan.md, canvas "Nuvio C: Explore") ----
    /** Explore page in Roulette's sidebar slot: filters on the start screen, Shuffle (random within the filters) or See all. Off = no Explore (Roulette doesn't come back). */
    const val EXPLORE = true
    /** Explore start screen: the filter list on the right (Pool, Genres, Theme, Year, Rating, Language, Origin, Runtime, More filters). Off = no list. */
    const val EXPLORE_FILTERS_PAGE = true
    /** Explore: All filters dialog (every filter, sliders, live count, Clear all). Off = start-screen filters only. */
    const val EXPLORE_ALL_FILTERS = true
    /** Explore: See all (results grid, sort, pages of 20, past 10,000 "first 10,000 shown"). Off = no See all. */
    const val EXPLORE_RESULTS_GRID = true
    /** Explore settings: Your region (per profile, synced; the US where TMDB has little data). Off = no row (Nigeria). */
    const val EXPLORE_REGION = true
    /** Explore: Unwatched / Watched / All, Hide titles in my library and Trakt hidden items run on the results by id. Off = only the seen memory. */
    const val EXPLORE_PERSONAL_FILTERS = true
    /** Explore: held keys stop at every edge (chip rows, buttons, filter list, pills, lists, sliders, grid). Off = held keys move on. */
    const val EXPLORE_HOLD_STOPS = true
    /** Explore: Roulette's choices (type, Unwatched, Refine, last mood, sidebar) move over once per profile; old keys removed after. Off = no move. */
    const val EXPLORE_MIGRATE_ROULETTE = true
    /** Explore: Saved filters (named filter sets behind the Saved chip, per profile, synced). Off = no Saved chip. */
    const val EXPLORE_SAVED = true
    /** Explore: the start card's three posters are real current matches and change with the filters. Off = no posters. */
    const val EXPLORE_LIVE_FAN = true
    /** Explore: at 0 matches, the filter cutting the most is named and offered as Loosen (also after every match was shown). Off = no hint. */
    const val EXPLORE_NO_MATCH_HINT = true
    /** Explore result: MATCHED line of the set filters the title meets. Off = no line. */
    const val EXPLORE_MATCHED_LINE = true
    /** Explore See all: set filters as removable pills (Undo 6 s). Off = no pills. */
    const val EXPLORE_GRID_PILLS = true
    /** Explore: Shuffle again from a result uses the short re-spin (about 1.4 s). Off = full spin every time. */
    const val EXPLORE_QUICK_RESPIN = true

    // ---- Round 86: Explore polish on official beta.8 (canvas "Nuvio C: Explore", P1 to P9; owner approved 2026-12-17) ----
    /** Our Calendar leaves out shows marked Dropped or On hold in the Nuvio library (official beta.8's rule, ported; a bell still wins). Off = they stay. */
    const val CALENDAR_LOCAL_DROPPED = true
    /** Explore replaces official Discover: Discover is off everywhere (no Search Discover mode, no sidebar item) and its Settings row is hidden. Off = official Discover as before. */
    const val EXPLORE_REPLACES_DISCOVER = true
    /** Explore's own icon (filter with a sparkle) in the sidebar and Settings, not Discover's compass. Off = compass. */
    const val EXPLORE_ICON = true
    /** Explore Pool list: plain words (Popular, Balanced, Hidden gems, Everything), one font, no hint lines. Off = old hints. */
    const val EXPLORE_POOL_PLAIN = true
    /** Explore Genres opens its own panel (any of these / all of these, quick picks, genre chips, live count). Off = the long dropdown. */
    const val EXPLORE_GENRES_PANEL = true
    /** Explore: hold OK on a set filter row clears just that filter. Off = hold does nothing. */
    const val EXPLORE_HOLD_CLEAR = true
    /** Explore start, spin, result and See all: no header icon and no sub line, everything moved up; See all without the number. Off = as round 85. */
    const val EXPLORE_START_TIGHT = true
    /** Explore start: Up from Shuffle / See all goes to Movies / Shows. Off = default focus search. */
    const val EXPLORE_UP_TO_TYPE = true
    /** Explore Undo inline (where Clear all was, first pill in See all, in Saved filters and All filters) with focus on it, instead of the bottom toast. Off = toast. */
    const val EXPLORE_INLINE_UNDO = true
    /** Explore: the last match count stays (dimmed) while a new count loads, no "Counting…" flash. Off = flash. */
    const val EXPLORE_COUNT_HOLD = true
    /** Explore: the poster fan shows three random current matches, new each visit and on each filter change. Off = the top three. */
    const val EXPLORE_FAN_RANDOM = true
    /** Explore: Back from a Shuffle these spin or result returns to See all on the same poster. Off = start screen. */
    const val EXPLORE_BACK_TO_GRID = true
    /** Explore See all: 6 posters a row at 126 x 189, the focused name large on the info line, room at the edges and below the last row. Off = 7 at 112 x 168. */
    const val EXPLORE_GRID_BIG = true

    // ---- Round 86b: owner feedback on round 86 (2026-12-17, no mockup asked) ----
    /** Explore from the sidebar starts fresh: start screen and every filter back to Any (owner's pick); Back from details still keeps the result / grid. Off = filters kept between visits. */
    const val EXPLORE_FRESH_VISIT = true
    /** Explore fan: with one or two matches only those posters show (one centred, two side by side), no blank cards. Off = always three cards. */
    const val EXPLORE_FAN_FIT = true
    /** Explore See all: Back from below the first row goes to the top (Shuffle these); a second Back leaves. Off = Back leaves at once. */
    const val EXPLORE_GRID_BACK_TOP = true
    /** Explore See all: no rating on the focused poster's info line. Off = "★ 7.8" shown. */
    const val EXPLORE_GRID_NO_RATING = true

    // ---- Round 87: owner asks 2026-12-17 (no mockup asked; pushed without a build) ----
    /** Saved subtitle timing on resume: the file is read off the main thread, the text track is only switched off when it isn't already, and the saved cues go on once the player is ready (not during the start buffer). Off = round 70 restore at once. */
    const val SYNC_RESTORE_LIGHT = true
    /** Sidebar Home from deep in the rows (Featured): the rows settle on the first card before the carousel returns (waits for real focus, up to 0.9 s, not a fixed 120 ms), a late focus grab by the rows goes back to the carousel, and the rows list is held at the top while the carousel is up, so Continue Watching is never clipped in the peek. Off = round 14 / 15 behaviour. */
    const val HOME_TOP_SETTLE = true
    /** Episode shuffle: one random episode per show, kept until it is played or changed (no new pick on every Home visit); Home's card and the details Play button show the same episode. The details Shuffle button, while shuffle is on, opens the selector on that episode with Shuffle again (changes it everywhere) and Stop shuffle. Off = official (new pick per visit, button stops shuffle). */
    const val SHUFFLE_KEEP_PICK = true

    // ---- Round 87b: owner's pick on canvas "Nuvio C: Shuffle selector" (option B, 2026-12-17) ----
    /** Shuffle selector: Play pill, then round Shuffle again / Stop shuffle buttons whose name shows above them on focus (nothing squeezed); show name glides instead of "…"; episode title (3 lines) and synopsis (4 lines on the TV) scroll slowly when longer, never "…". Off = round 87 text buttons in one row. */
    const val SHUFFLE_PREVIEW_ROUND = true

    // ---- Round 88: owner's pick C2 on canvas "Nuvio C: Carousel C2 and parental guide" (2026-12-17; pushed without a build) ----
    /** Featured carousel C2 order: context line, logo, tagline (none = no line), ratings | quality badges on one line, synopsis 3 lines, year • seasons | age rating + genres; buttons, dots and rows unmoved, the block grows up. Off = round 66e / 81 order. */
    const val FEATURED_C2_88 = true
    /** Featured context line: only the live status (NEW EPISODE TUESDAY) keeps the accent; the network / identity part (APPLE TV+ ORIGINAL) is soft white. Off = the whole line in the accent. */
    const val FEATURED_EYEBROW_SPLIT_88 = true

    // ---- Round 89: owner's picks (A for all) on canvas "Nuvio C: Round 89" (2026-12-17; pushed without a build) ----
    /** Modern Watch Party panel in the panel look: code in the heading line, seats line, people / Invite / Leave as 44 dp tiles with the accent ring, host switches as tiles; a full party fits the frame. Off = round 70-72 party content. */
    const val PARTY_PANEL_89 = true
    /** Watch party pill at the top: panel fill and border, 24 dp avatars, "Watch party", a dot (green: all in sync, amber: news) and one status line that swaps in place. Off = official pill. */
    const val PARTY_PILL_89 = true
    /** OSD Details About tile fills the panel frame (no 270 dp cap), genres join the date / length line, a soft fade and arrow while more text is below. Off = capped tile, genres last. */
    const val OSD_ABOUT_FILL_89 = true

    // ---- Round 90: owner's picks L1 and W2 on canvas "Nuvio C: Carousel C2 and parental guide" (2026-12-18) ----
    /** Featured carousel bottom line: age rating chip, then year, seasons (films: length) and genres joined by dots, no bar; each missing part is skipped with its dot. Off = round 88 year • seasons | chip + genres. */
    const val FEATURED_LINE_90 = true
    /** Featured scores | badges line: the thin bar shows only once scores are on screen (no lone bar while MDBList answers); no scores = badges start at the left edge. Off = bar during the hold too. */
    const val FEATURED_BAR_90 = true
    /** Featured tagline: the empty line held for a late TMDB answer is kept for at most 1.2 s, then closes (the tagline still appears if it lands later); a failed TMDB answer is asked once more after 4 s. Off = line held until TMDB answers, no retry. */
    const val FEATURED_TAGLINE_HOLD_90 = true
    /** Profile screen weather (W2): temperature and condition on the "Choose a profile" row, right edge on the clock's text, fading in with the clock; Open-Meteo, no key; city from the Calendar time zone or Settings > Appearance > Profile Background > Weather city; cached 30 min. Who's watching only. Off = no weather. */
    const val PROFILE_WEATHER_90 = true
    /** Profile screen background title block ends on the clock pill's edge (28 dp from the right) instead of 40 dp. Off = 40 dp. */
    const val PROFILE_TITLE_EDGE_90 = true
    /** Calendar time zone picker: a "Suggested" row from the internet connection (ipwho.is, ipapi.co backup) under Follow this box, and the list opens on that row, or on the box's GMT offset when there is no suggestion. Off = opens on Follow this box. */
    const val CALENDAR_ZONE_SUGGEST_90 = true

    // ---- Round 91: owner's asks (2026-12-18) ----
    /** Explore start: Down from Movies / Shows goes back to the button you came up from (Shuffle or See all; See all when Shuffle can't take focus). Off = default focus search (Down could go nowhere). */
    const val EXPLORE_DOWN_FROM_TYPE = true
    /** Featured carousel on a fresh start: opens at once on the last set saved on this TV for the profile (titles, tagline, scores; badges from the quality cache) instead of waiting for the add-ons; the fresh set takes over at the next slide change, at once when the carousel is off screen. File nuvio_c_featured_last_<profile>.json. Off = waits for the fresh set. */
    const val FEATURED_LAST_SET_91 = true

    // ---- Round 93: owner's ask (2026-12-18) ----
    /** Activity side card: when the clearlogo lands after the 300 ms wait (meta add-on slower than that), it fades in over the text title instead of waiting for focus to leave and come back. Off = the first choice stays (title until you scroll away and back). */
    const val ACTIVITY_LATE_LOGO_93 = true

    // ---- Round 94: owner's asks (2026-12-18, canvas "Nuvio C: Explore", R94) ----
    /** Explore start (S-A): the filter column spans the shuffle card exactly, header level with the card top and More filters ending on the card bottom (rows spread evenly). Off = rows stacked from the top, 4 dp apart. */
    const val EXPLORE_START_ALIGN_94 = true
    /** Explore All filters: solid background (the start screen no longer shows through), 48 dp rows, the three columns share top and bottom, Show status under its own "Shows only" heading, the Now set box fills the rest of the third column. Off = round 86 layout. */
    const val EXPLORE_ALL_ALIGN_94 = true
    /** Explore See all: the official poster markers (accent circle top-right: watched tick first, else library bookmark), watched from the profile's watched list. Off = our dark bookmark only. */
    const val EXPLORE_GRID_MARKERS_94 = true
    /** Explore: a fresh sidebar visit resets filters but keeps the last Pool pick (it is stored and synced with the filters, so it also survives restarts); Clear all still sets Balanced. Off = Pool resets too. */
    const val EXPLORE_KEEP_POOL_94 = true

    // ---- Round 95: owner's asks (2026-12-18, canvas "Nuvio C: Library panel", B2 with C's tabs, L1) ----
    /** Add-to-lists panel (details +, Home and poster long-press): source tabs as pills on top, your Library source first with an accent dot and its tick count; the chosen source's lists in one column with round ticks, scrolling in their own box past five lists ("N more lists below") so tabs and Save stay put; "In N lists" under the title; focus opens on the first list, Up reaches the tabs; ring focus, nothing grows or clips. Off = official two-column panel. */
    const val LIST_PICKER_95 = true
    /** Library page: one title line ("Library  MDBList · Watchlist", Saved / Cloud pills on the right) and one slim bar (List pill, Type / Sort / Genre / Year / Watched pills, round Random / Sync / Manage lists buttons that show their name on focus) in place of the six dropdowns and the buttons row, so posters start higher. Focus on the bar scrolls back to the top; Down from the bar lands on the first poster; held keys stop at the bar's ends and the grid's edges (no jump to the sidebar or a wrap to the next row). Off = official header, dropdowns and buttons. */
    const val LIBRARY_SLIM_95 = true

    // ---- Round 97: owner's asks (2026-12-18, canvases "Nuvio C: Explore" F1 and "Nuvio C: Library panel" Q2) ----
    /** Explore All filters (F1): two bands so every heading sits on one line. Top band, four rows each: What (Pool, Genres, Theme, Leave out) | When and how good (Year, Rating, Runtime, Age rating) | Availability (Where to watch, At home, Hide library, Show status). Bottom band, two rows each: Where from (Language, Origin) | Who (People, Studio / Network) | the Now set box. Off = round 94 columns. */
    const val EXPLORE_ALL_BANDS_97 = true
    /** Library page (Q2): the title line, filter pills and buttons are a fixed header above the poster grid, so focus on them (or on the first poster) never moves the page; all filter pills on one row, Random pick / Sync / Manage lists as labelled buttons under them. Needs LIBRARY_SLIM_95. Off = round 95 header inside the scrolling grid. */
    const val LIBRARY_STATIC_97 = true
    /** Library Saved grid (Q1): 7 posters across (4 in landscape poster mode), each filling its column, 12 dp apart, instead of the Home poster size stretched over wide gaps. Off = official adaptive grid. */
    const val LIBRARY_GRID7_97 = true
    /** Library: opening the page (not coming back from a title) puts focus on the first poster of the Saved grid; coming back still returns to the poster you opened. Off = focus on the Saved / Cloud pills. */
    const val LIBRARY_FOCUS_FIRST_97 = true
    /** Series graph: OK on an episode cell opens the details episode menu (official EpisodeOptionsOverlay) over the graph; Play leaves the graph (Back from the player lands on the details page at that episode); closing the menu moves the graph to the episode it ended on; IMDb rating in the menu; unaired episodes get Play greyed. Off = OK on a cell does nothing. */
    const val GRAPH_OK_MENU = true

    // ---- Round 99: owner's asks (2026-12-18, canvas "Nuvio C: Round 89", section Round 99, options B and B) ----
    /** Modern OSD Play: 46 dp (was 52) with no zoom on focus, so its white focus fill sits about 10 dp under the seek bar; nothing else moves. Off = 52 dp with the 1.04 zoom. */
    const val PLAY_COMPACT_99 = true
    /** Watch Party pill: "Watch party" gives way to up to two full names (others first, then you) and "+N" for the rest; the night mode / subtitle sync spot drops under the pill only while the pill is on screen. Needs PARTY_PILL_89. Off = round 89 pill, spot always top centre. */
    const val PARTY_NAMES_99 = true

    // ---- Round 100: owner's ask (2026-12-18): obscure titles with few votes and inflated TMDB scores in Explore ----
    /** Explore rating trust: with a minimum Rating set (or See all sorted by rating), a title needs enough TMDB votes that its score still clears the bar after a weighted (IMDb Top 250 style) correction, so a 9.0 from 15 votes no longer passes a 7+ filter. Films need about 100 x (bar - 6.3) votes, shows 60 x (bar - 7.0), half that before 1980; the Pool's own floor still applies when higher. With no Rating filter, Everything and Hidden gems are unchanged. Off = TMDB's raw score with the Pool floor only. */
    const val EXPLORE_RATING_TRUST_100 = true

    // ---- Round 101: owner's ask (2026-12-18, canvas "Nuvio C: Prism sidebar"): a 4th sidebar style ----
    /** Prism sidebar (Settings > Layout > Sidebar style): the proposed official Modern sidebar rework (issue #5304) ported whole: one glass surface morphs between the page pill and the menu, the focused item fills with the accent, the profile header opens an in-sidebar picker (PIN prompt, Add Profile), see-through grey or optional GPU blur (:sidebar-renderer), no header clock, sidebar pages switch without a transition. Classic, Modern and Fade unchanged. Off = Prism hidden from the style list. */
    const val SIDEBAR_PRISM = true

    // ---- Round 102: owner's asks (2026-12-19, canvas "Nuvio C: Prism sidebar", Round 102 option C) ----
    /** Prism: no member badge (Supporter+) under the profile name in the sidebar header. Off = badge shown. */
    const val PRISM_NO_BADGE_102 = true
    /** Prism profile picker focus (C): accent ring around the focused avatar (clear gap, drawn outside the picture), other avatars and names fade to 40%, focused name in the accent; picker spacing widened so a zoomed ring never touches a neighbour, a name or the panel edge. Off = round 101 zoom and white name only. */
    const val PRISM_PICKER_RING_102 = true
    /** Prism blur only while the menu or picker is open or opening: the closed page pill uses the see-through grey, so scrolling a page with blur on no longer re-blurs the screen every frame. Off = blur behind the closed pill too. */
    const val PRISM_BLUR_OPEN_ONLY_102 = true
    /** Prism open / close frames: menu rows are moved and faded in the draw and layout passes instead of being rebuilt every frame, and the glass drop shadow is left out while the glass is changing shape. Off = round 101 behaviour. */
    const val PRISM_LIGHT_FRAMES_102 = true
    /** Prism blur cost: the first downscale step goes straight to a quarter of the screen instead of half (same look at this blur size, about half the GPU work). Off = round 101 pyramid. */
    const val PRISM_BLUR_LITE_102 = true

    // ---- Round 103: owner's report (2026-12-19): Activity froze (ANR) on a Nuvio-Sync-only profile ----
    /** Activity: merging the history with Continue Watching and pairing this TV's play log use an id index instead of comparing every row with every other row (and re-running the id regexes each time), and the history / unfinished lists are prepared off the main thread. Same rows as before; a profile with thousands of watched items opens without freezing. Off = round 84 merge on the main thread. */
    const val ACTIVITY_FAST_103 = true

    // ---- Round 105: owner's asks (2026-12-22, canvas "Nuvio C: Round 105"), built with the official 1.2.0-beta.9 merge ----
    /** Profile screen background: the picture shown for a profile stays the one picked for this app start (coming back or switching doesn't swap it halfway). Off = round 90 behaviour. */
    const val PROFILE_BG_LOCK_105 = true
    /** Switching profile from the sidebar: the cover fades in, the switch happens behind it, Home fades out of it; no spinner. Off = round 101 spinner. */
    const val PRISM_SWITCH_SMOOTH_105 = true
    /** Sidebar profile picker: faces that aren't focused sit at 85% and names stay white. Off = 40% (round 102). */
    const val PRISM_PICKER_BRIGHT_105 = true
    /** Modern (Prism) sidebar glass: the moving glass is drawn from values read while drawing, so opening and closing no longer rebuilds the menu each frame. Off = round 102 drawing. */
    const val PRISM_GLASS_DRAW_105 = true
    /** Sidebar styles: official's Modern is no longer offered and Prism takes its name; anyone on the old Modern gets the new one. Off = Classic, Modern, Fade and Prism. */
    const val SIDEBAR_MODERN_IS_PRISM_105 = true
    /** Details: after a cast page (or any page over it) the Information and Reviews sections load again and scrolling is always handed back. Off = official + round 72 behaviour. */
    const val DETAIL_SCROLL_RELEASE_105 = true
    /** Library: 6 larger posters across, the focused title with its year on one line, the count on the title's baseline. Off = round 97 grid. */
    const val LIBRARY_TITLE_105 = true
    /** Library: Down from the filter row always lands on the first poster of a fresh list. Off = the last focused poster. */
    const val LIBRARY_DOWN_FIRST_105 = true
    /** One side margin for Library, Collections, cast pages, Explore and Search. Off = each page's own. */
    const val PAGE_MARGIN_105 = true
    /** Search: the top results show as soon as they arrive, and focus goes to them without waiting for every add-on. Off = beta.9 / round 72 order. */
    const val SEARCH_FAST_105 = true
    /** Featured carousel: badges and taglines for the title on screen are fetched first and retried; a title without a tagline leaves no gap, and a late one waits for its next turn. Off = held space and one try. */
    const val FEATURED_READY_105 = true
    /** Details buttons: bell, library and shuffle, when on, look like Watched does (dark button, accent icon). Off = white / accent fills. */
    const val STATE_LOOK_105 = true
    /** Watch Party panel: real switches for "Only the host controls" and sharing, and the accent in place of the fixed blue. Off = On / Off text. */
    const val PARTY_TOGGLES_105 = true
    /** Explore settings: "Reset hidden picks" (this profile's 30-day hidden titles) in place of Refresh. Off = Refresh. */
    const val EXPLORE_RESET_105 = true
    /** A background trailer opens full screen after the chosen time with focus on Play and no button pressed (Off / 10 / 20 / 30 s, 20 by default, per profile); any button brings the page back. Same sound setting as the background trailer. Off = never, and no setting. */
    const val TRAILER_IDLE_FULL_105 = true
    /** Default subtitle source, Built-in or Add-on (per profile, synced): with Add-on, the built-in subtitle shows until the add-on one is ready. Never replaces your own choice. Off = built-in first, no setting. */
    const val SUB_SOURCE_105 = true
    /** Subtitle settings in four groups (Choosing, Sync, Look, Advanced) with one Sound descriptions choice for the two SDH switches. Off = official's order. */
    const val SUB_SETTINGS_105 = true
    /** Content warnings: 10 s, larger, on a soft corner shade; drawn from one clock with nothing redrawn while they hold; opening the controls fades them at once. Off = official 5 s, no shade. */
    const val PARENTAL_GUIDE_105 = true
    /** Loading screen: the file name, status, info line and synopsis are brighter; sizes unchanged. Off = round 57 levels. */
    const val LOADING_CLEAR_105 = true
    /** Player panels: the smallest tags (8 and 9 sp) at 10 sp. Off = as before. */
    const val PANEL_TAGS_105 = true
    /** Appearance settings: Weather in its own card. Off = inside Profile background. */
    const val WEATHER_CARD_105 = true

    // ---- Round 106: owner's asks (2026-12-23, canvas "Nuvio C: Round 106") ----
    /** Modern sidebar at rest: a small icon in the side margin, level with the page title, with no label and no arrow; Left turns that same glass into the menu. Needs PRISM_GLASS_DRAW_105. Off = the pill with a label. */
    const val PILL_MARGIN_106 = true
    /** Page titles show with the Modern sidebar (they were hidden under the pill), and Settings gets one. Off = hidden while the pill is on. */
    const val PAGE_TITLES_106 = true
    /** Library and Explore See all: pills on top, then the focused title with year and genre on the left and the buttons on the right. Off = round 105 Library, round 86 Explore. */
    const val GRID_HEADER_106 = true
    /** Library: Back from a poster goes to the List pill at the top; Back again leaves. Off = Back leaves at once. */
    const val LIBRARY_BACK_106 = true
    /** Library, Cloud view: Refresh looks like the pills beside it. Off = official's button. */
    const val CLOUD_REFRESH_PILL_106 = true
    /** Filmography page: smaller photo and biography, bigger posters without captions, one info line with the role and the episode, type pills and a Sort pill. Off = official page + rounds 60-77. */
    const val FILMOGRAPHY_106 = true
    /** Taste is called Insights, with three tabs (Overview, Stats, Wrapped); Discover opens from a Picks for you card. Off = Taste with four tabs. */
    const val INSIGHTS_106 = true
    /** Insights: the picture behind the page is blurred once and reused, not on every frame. Off = live blur. */
    const val INSIGHTS_BACKDROP_106 = true
    /** Loading screen: one left column (logo, facts, synopsis, file name) in small quiet text; only the logo moves, a slow fade. Off = centred logo with the band below. */
    const val LOADING_LEFT_106 = true
    /** Default add-on subtitle: starts on the first match in your first language, and the built-in subtitle stays on screen until the add-on one is loaded and synced. Off = waits for every add-on, with a gap at the swap. */
    const val SUB_HOLD_106 = true
    /** Player corner messages (sync): fainter, and dimmed for HDR from their first frame. Off = round 74 look. */
    const val SYNC_NOTE_SOFT_106 = true
    /** Settings: every description ends with a full stop. Off = as written. */
    const val SETTINGS_STOPS_106 = true
    /** Home rows: a "Focus movement" setting, Fixed (the row slides under the focus, default) or Gliding (the focus moves to the next poster, the row only at the edge); per profile, synced. Off = Fixed, no setting. */
    const val FOCUS_GLIDE_106 = true
    /** Home: watched marks are worked out off the main thread, and only rows that changed are replaced. Off = on the main thread. */
    const val WATCHED_OFF_MAIN_106 = true
    /** Home: rows that arrive while the page is still filling are shown in batches. Off = a redraw per catalogue. */
    const val HOME_BATCH_106 = true
    /** Home: an add-on change during playback reloads the rows after you leave the player. Off = at once, behind the film. */
    const val HOME_HOLD_PLAYER_106 = true

    // ---- Round 107: owner's asks (2026-12-23, feedback on round 106) ----
    /** Home, coming back from a title: the sidebar's "Home = back to the top" runs once per press. It used to run again every time Home was opened later in the session, which threw focus to Continue Watching. Focus is also asked for again if the first try didn't land. Off = round 106. */
    const val HOME_RETURN_107 = true
    /** Details, back from the player: Left / Right moves along the episodes at once; while the row was settling the other cards couldn't take focus, so the key jumped to the buttons on top. Off = round 106. */
    const val EPISODE_KEYS_107 = true
    /** Details, Where to watch: a service logo that fails to load is tried again (twice), then shows the service's first letter. Off = an empty gap. */
    const val WATCH_LOGO_107 = true
    /** A background trailer that went full screen by itself answers the remote like the trailer button's: OK pauses, Left / Right seeks, Up / Down shows the bar, Back returns. Off = any button brings the page back. */
    const val TRAILER_IDLE_KEYS_107 = true
    /** The background trailer carries on after Sources (or the TV's home screen) when nothing was played. Off = it stays off until the page is opened again. */
    const val TRAILER_BACK_107 = true
    /** Carousel to Continue Watching: the two layers are no longer recorded again on every frame of the move. Off = round 52 drawing. */
    const val CAROUSEL_LIGHT_107 = true
    /** Settings: the full height of the screen in every view, with or without the sidebar icon, no page title pushing it down. Off = round 106. */
    const val SETTINGS_FULL_107 = true
    /** Sidebar icon at rest: 27 dp, 12 dp higher, 55% solid; it sits on its own and no page makes room for it. Off = 22 dp level with the titles, 95%. */
    const val PILL_HIGHER_107 = true
    /** Loading screen: a larger logo with a clearer breath, and the text is simply there instead of fading in. Off = round 106. */
    const val LOADING_BOLD_107 = true
    /** Player badge and HDR dim: DOLBY VISION only when the file is Dolby Vision or the converter really converted something; HDR10 files say HDR10 with the converter on Auto. Off = round 104. */
    const val DV_REAL_107 = true
    /** Filmography: slightly smaller posters; the biography opens and closes with the filmography sliding out of its way, the text at one size throughout. Off = round 106. */
    const val FILMOGRAPHY_107 = true
    /** Filmography: a Role pill (Acting, Directing, Writing, Created, Everything) for people with more than one kind of work. Off = one list, as round 106. */
    const val FILMOGRAPHY_ROLES_107 = true
    /** Gliding focus also on the filmography, the details rows (episodes, Collection, More like this) and the Library / Explore grids. Off = Home rows only. */
    const val FOCUS_GLIDE_MORE_107 = true
    /** Insights: New shows in place of Picks for you, the range named under every title, Up goes to the open tab, neat Top show corners, faces laid out by how many there are. Off = round 106. */
    const val INSIGHTS_107 = true
    /** Insights ratings: Trakt, Simkl and MDBList together with the ones sent from this TV, newest wins, each title counted once. Off = Trakt and this TV. */
    const val RATINGS_ALL_107 = true
    /** Page titles share one look (size, weight, letter spacing). Off = each page's own. */
    const val PAGE_TITLE_LOOK_107 = true

    // ---- Round 108 (2026-12-23) ----
    /** Featured carousel: ratings are asked for once the "show ratings" setting is known (and again when the answer fails), and a line that arrives late slides in on the slide you are looking at. Off = round 105: it waits for the slide's next turn. */
    const val FEATURED_FIRST_108 = true
    /** Filmography: bigger photo, six lines of biography, posters at the foot of the page, the focused title in colour; the biography opens by drawing only, with no layout work per frame. Off = round 107. */
    const val FILMOGRAPHY_108 = true
    /** Insights page titles in the weight every other page title has. Off = its own bold. */
    const val INSIGHTS_TITLE_108 = true
    /** Gliding focus also on Cast, Reviews, Companies, Trailers, the studio / network page and collection folders. Off = round 107 rows only. */
    const val GLIDE_REST_108 = true
    /** Loading: the logo's breathing carries on from the source search into the player and never jumps; the words slide up from the bottom left, above the file name. Off = round 107. */
    const val LOADING_SLIDE_108 = true
    /** Content warnings: opening the controls hides them, closing brings them back (no second entrance) for the time they had left. Off = gone for good. */
    const val PARENTAL_RETURN_108 = true
    /** Back from the player: the episode row is already where the focused card rests, so it no longer slides after landing. Off = round 107. */
    const val EPISODE_STILL_108 = true
    /** Settings order: Audio starts with the languages; Sidebar starts with its look and holds every page switch; Focus movement under Poster Card; Continue Watching after Home Content; every trailer setting in one Trailers section. Off = round 107 places. */
    const val SETTINGS_ORDER_108 = true

    // ---- Round 109 (2026-12-23) ----
    /** Concierge: a page that picks five films and five shows a day for the profile, with the reason for each, plus rows of its own finds. Off = no page, no picks worked out. */
    const val CONCIERGE_109 = true
    /** Concierge's bar on Home, under Upcoming ("Handpicked for <Profile>"): today's five in one wide card. Off = the page only. */
    const val CONCIERGE_HOME_109 = true
    /** Sidebar order in every style: Home, Search, Concierge, Explore, Discover, Library, Calendar, Activity, Insights, Settings; Classic fits up to nine pages above Settings. Off = round 108 order. */
    const val SIDEBAR_ORDER_109 = true

    // ---- Round 110 (2026-12-23) ----
    /** Concierge's choices: no films made for television, a quality floor for every pick, and little-known titles only when a second rating agrees. Off = round 109 rules. */
    const val CONCIERGE_PICKS_110 = true
    /** Concierge's bar on Home is 190 dp tall (155 before) and grows downwards. Off = as tall as a wide card. */
    const val CONCIERGE_BAR_110 = true
    /** Featured carousel without the quality badges beside the ratings. The details page keeps its own. Off = badges back. */
    const val FEATURED_NO_BADGES_110 = true
    /** Details: Information as tiles, Facts on the left, Where to watch and Awards on the right. Off = the lines of round 70. */
    const val INFO_TILES_110 = true
    /** Modern sidebar: rows closer together, less room between the profile and Home. Off = round 109 spacing. */
    const val SIDEBAR_COMPACT_110 = true
    /** Modern sidebar's round icon: its edge is drawn smooth. Off = cut by the glass's own clip. */
    const val PILL_SMOOTH_110 = true
    /** Filmography: how many films and shows, in their tabs. Off = names only. */
    const val FILMOGRAPHY_COUNTS_110 = true
    /** Gliding focus on Cast, Reviews, Companies and Trailers moves by drawn frames, so a slow moment can't swallow it. Off = round 108: by the clock. */
    const val GLIDE_STEADY_110 = true

    // ---- Round 111 (2026-12-23) ----
    /** Live TV: a sidebar page for your own TV provider with Channels, Guide, Sports and Multiview, its player, reminders and settings. Off = none of it, and nothing is fetched or stored. */
    const val LIVE_TV_111 = true

    // ---- Round 112 (2026-12-23) ----
    /** Details: rows that load late hold their place from the start with plain cards, their loads start one after another, and what arrives is drawn only when the page stands still, the row on screen first. Off = drawn the moment it arrives. */
    const val DETAIL_STILL_112 = true
    /** Reviews with spoilers: soft bars instead of the text blurred live. Off = blur. */
    const val SPOILER_BARS_112 = true
    /** Featured carousel: every rating that fits the line, in your order. Off = the first three. */
    const val FEATURED_RATINGS_112 = true
    /** The accent glow also around episode cards and season posters. Off = ring only. */
    const val GLOW_MORE_112 = true
    /** The Cast row always moves the Fixed way, whatever Focus movement says. Off = it follows the setting, as round 108. */
    const val CAST_FIXED_112 = true
    /** Production and network logos: the focus ring stands clear of the white card, with a thin dark gap. Off = on the card's edge. */
    const val LOGO_RING_112 = true
    /** Information: always two columns with one grid for the facts, unknown facts left out, each service named once. Off = round 110. */
    const val INFO_GRID_112 = true
    /** Profile screen: the film's logo and genres stand still while the picture settles, and the genre line keeps its place before it is known. Off = they move with the picture. */
    const val PROFILE_TEXT_STILL_112 = true
    /** Stats for nerds: the same lines, bigger, with the section names down the side and the card of the other panels. Off = round 81 look. */
    const val HUD_LOOK_112 = true
    /** Concierge's front page: one pick and four ways in; the rows below are landscape cards with names underneath, films and shows mixed, and their wording changes from day to day. Off = round 110's page. */
    const val CONCIERGE_FRONT_112 = true
    /** Concierge's bar on Home: larger clearlogo, a line of facts, fresher sentences. Off = round 110. */
    const val CONCIERGE_HERO_112 = true
    /** Short messages: one dark pill in the app's font everywhere. Off = Android's own toasts. */
    const val MESSAGES_112 = true
    /** Delete profile asks with two buttons and opens on "Keep it". Off = one button, on Delete. */
    const val PROFILE_DELETE_112 = true
    /** Choosing a profile: smaller circles down the left and one glass pill that glides between them and takes each name's width. Off = the large circles. */
    const val PROFILE_PILL_112 = true

    // ---- Round 113 (2026-12-23) ----
    /** Continue Watching says how many episodes are new: "3 new", "New season \u00B7 4". One keeps "New Episode". */
    const val NEW_COUNT_113 = true
    /** The ratings graph page also finds episodes; its button shows without ratings too, and a season's hold-OK menu opens it. */
    const val EPISODE_SEARCH_113 = true
    /** Source badges with nearly square corners (2 dp), like the details page and the player. */
    const val SQUARE_BADGES_113 = true
    /** Skip times also from SkipDB and TheIntroDB, in your order. Off = IntroDB, AniSkip, Anime Skip as official. */
    const val SKIP_SOURCES_113 = true
    /** The player's Auto skip intro button counts for this sitting only and never writes the setting. */
    const val AUTO_SKIP_SESSION_113 = true

    // ---- Round 114 (2026-12-23) ----
    /** Concierge: Back in a row goes to its first card before it leaves the row or the page. */
    const val CONCIERGE_BACK_114 = true
    /** Insights: a past year is compared with the year before (not December), January with December, and a running month with the same days of the last one. */
    const val INSIGHTS_COMPARE_114 = true
    /** Insights: every cut line on a focusable card or row slides while focused (tiles, Top show, Firsts, Highlights, Stats strip). */
    const val INSIGHTS_SCROLL_114 = true
    /** Stats for nerds: heat and paging warnings join the CPU and Memory lines, so no line is ever added and the panel keeps its height. */
    const val HUD_STILL_114 = true
    /** Choosing a profile: larger pills, the greeting right above them with the day and the weather under it, the whole block in the middle of the left side. */
    const val PROFILE_BIG_114 = true
    /** Concierge: the page's name at the top, the greeting on the line under it. */
    const val CONCIERGE_TITLE_114 = true
    /** Concierge: today's pick, heavily blurred once and darkened, behind the whole page. */
    const val CONCIERGE_BACKDROP_114 = true
    /** Information: every fact always in the same place (a dash when unknown), Based on across the whole tile, the three most popular services only. */
    const val INFO_STEADY_114 = true
    /** Live TV: one picture band over Channels and Guide, roomier rows, larger game cards, and Sports up to 14 days ahead. */
    const val LIVE_LOOK_114 = true

    // ---- Round 115 (2026-12-23) ----
    /** Player: holding Left or Right shows a picture of where you will land, made on the TV from the film's own file (setting "Seek thumbnails", per profile). Off = no setting, no pictures. */
    const val SEEK_THUMBS_115 = true

    // ---- Round 116 (2026-12-24) ----
    /** Auto play with "fall back to the next source": a source that fails before its first picture is opened once more before the next one is tried, its start-up time counts from when it is opened, the skip and its reason are shown (and kept in Diagnostics), and a source reached this way is not remembered as the release for later episodes. */
    const val SOURCE_RETRY_116 = true
    /** Subtitle matching (which reads parts of the same video file) waits until about 15 s of the video are loaded, so it never competes with the start. */
    const val START_CALM_116 = true
    /** Source badges are as wide as their picture (was at least 34 dp). */
    const val BADGE_FIT_116 = true
    /** Sources: the playing one is marked in the card's bottom right corner, where Last played sits. */
    const val PLAYING_CORNER_116 = true
    /** Player, a cast member: five Known for posters that share the panel's full width. */
    const val KNOWN_FIVE_116 = true
    /** Live TV: a button over the groups chooses which playlist Channels and Guide show (per profile) and opens Choose groups. */
    const val LIVE_PLAYLISTS_116 = true

    // ---- Round 117 (2026-12-24) ----
    /** Player: holding Left or Right, where seek pictures can be made, pauses and lets you look: letting go keeps the picture, OK plays from there, Back returns. A tap skips at once as before. */
    const val SEEK_OK_117 = true
    /** Live TV: wider channel names in the Guide; a channel without a guide shows its name, not a message. */
    const val LIVE_NAMES_117 = true
    /** Details, Where to watch: the same gap between the services, as many as fit whole. */
    const val WATCH_FIT_117 = true

    // ---- Round 118 (2026-12-24) ----
    /** Live TV, Sports: one Day button and one Filter button instead of a strip of pills, and every game of the day as the same card, four across. */
    const val SPORTS_GRID_118 = true
    /** Live TV: cards take the theme's own colours. */
    const val LIVE_COLOURS_118 = true
    /** Multiview: no title; names, hint and focus ring fade after 4 s and come back on any key. */
    const val MULTI_CLEAN_118 = true
    /** Seek pictures: the index is read as the film starts, a hold before that waits in the box, the download starts before the box shows, a held key asks for one picture a minute, the next one is fetched while you look, and the box has the film's shape from the start. */
    const val SEEK_FAST_118 = true
    /** Details, Information: the theme's card colour, no headings, service logos alone and larger, every award. */
    const val INFO_PLAIN_118 = true
    /** Loading: the logo breathes in the middle, year or episode and ratings under it; the synopsis only when it takes longer than 4 s. */
    const val LOADING_CENTRE_118 = true
    /** Concierge: "How was it?" opens the app's own rating panel. */
    const val CONCIERGE_RATE_118 = true
    /** Home, the Concierge bar: a pick stays lit for 7 s (was 3.4). */
    const val CONCIERGE_CALM_118 = true
    /** Home: a press held a moment too long is one step, and letting go lands on the nearest row, so Upcoming is not skipped. */
    const val HOME_LANDING_118 = true

    // ---- Round 119 (2026-12-24) ----
    /** Concierge: the next day's five are chosen and stored ahead, so the first opening of a day shows new ones at once. */
    const val CONCIERGE_READY_119 = true
    /** Concierge: rows with a subject (season, weather, mood, Nigerian and African film) change every day and rest a week; the list comes from Watchly. */
    const val CONCIERGE_ROWS_119 = true
    /** The boxes that hold a place while something loads carry the same moving light as Home's cards; it stands still off screen. */
    const val WAIT_SHIMMER_119 = true
    /** Loading: one compact block, ratings at the end of the line of facts, a lighter picture. */
    const val LOADING_COMPACT_119 = true
    /** Seek pictures: Up and Down go to the next and the previous chapter. */
    const val SEEK_CHAPTERS_119 = true
    /** Seek pictures: three are downloaded ahead; still only the next one is made. */
    const val SEEK_STOCK_119 = true
    /** Details, Information: its tiles stand there at full height from the start. */
    const val INFO_WAIT_119 = true
    /** Details: a late row's boxes only move while they are on screen. */
    const val LATE_ROWS_119 = true
    /** Details: what arrives late redraws its own part of the page, not all of it. */
    const val DETAILS_PARTS_119 = true
    /** Live TV, Sports: larger cards, three across, in both teams' colours. */
    const val SPORTS_CARDS_119 = true
    /** Live TV, Sports: the Day button opens a list under itself. */
    const val SPORTS_DAYS_119 = true
    /** Live TV: one message at the bottom while channels are looked for or the guide loads; blocks hold the Guide's places. */
    const val LIVE_NOTICE_119 = true
    /** Live TV: a background on every page, from the programme's picture or the game's two colours. */
    const val LIVE_BACKDROP_119 = true
    /** Live TV: the same background for less work: the top picture is faded once as it loads, and a game's two lights only paint where they shine. */
    const val LIVE_BACKDROP_LIGHT_119 = true
    /** Live TV: the highlight glows, and travels when Focus movement is Gliding. */
    const val LIVE_GLIDE_119 = true
    /** The travelling highlight in Search, and up and down in episode search and Concierge's four cards. */
    const val GLIDE_MORE_119 = true
    /** The accent glow on Activity, Calendar, Insights, Reviews and episode search. */
    const val GLOW_MORE_119 = true

    // ---- Round 120 (2026-12-24) ----
    /** Subtitles: "Sync to audio" starts over in place of the saved timing, its result is kept for the next time, and the file's name alone tells files apart. */
    const val SYNC_AUDIO_KEPT_120 = true
    /** Skip times: an empty answer isn't kept, the film's length goes to SkipDB once known (which also asks again), and the jump lands on the part's end. */
    const val SKIP_SURE_120 = true
    /** Auto skip intro as chosen in the player stays with the title, like the queue (off = until the player closes). */
    const val AUTO_SKIP_KEPT_120 = true
    /** Home: coming back, no other row takes the focus while the remembered one is still being placed. */
    const val HOME_RETURN_HOLD_120 = true
    /** Profile screen: the title's logo and line change on their own, never two at once, the new one when its logo is there. */
    const val PROFILE_TITLE_120 = true
    /** Concierge: the tag stands on its logo in a readable tint, titles in bold, the year in a poster's title, the line under the focused poster slides. */
    const val CONCIERGE_TEXT_120 = true
    /** The pop-up of a held Play: says where it resumes in place of the button's own word, full width, a long title on two lines. */
    const val HOLD_PLAY_120 = true
    /** Loading: smaller facts, ratings and synopsis (three lines), the runtime. */
    const val LOADING_SMALL_120 = true
    /** Loading: a skipped source is one plain line above the file name, not a message. */
    const val SOURCE_SKIPPED_120 = true
    /** Modern player: the controls stand 8 dp lower, the focused button's name is smaller and closer, so it stays whole. */
    const val CONTROLS_LOWER_120 = true
    /** Modern player: the queue, its button and its card at the end of a film. */
    const val QUEUE_120 = true

    // ---- Round 121 (2026-12-25) ----
    /** Picking a profile: font, colours and "Signed in" stay as they are until Home shows, and the title never jumps into the start-up screen. */
    const val PROFILE_STILL_121 = true
    /** Home: back from Concierge the page changes at once with every sidebar, and only the remembered row may take the focus. */
    const val HOME_RETURN_121 = true
    /** Details, Reviews: the first source's tab is the open one until you pick another. */
    const val REVIEWS_FIRST_TAB_121 = true
    /** Continue Watching: counts what came out in the last 60 days, also on a show you are behind on. */
    const val NEW_COUNT_121 = true
    /** Player, Episodes panel: a held episode can join the queue. */
    const val QUEUE_EPISODE_121 = true
    /** Modern player: the Info panel (once About) has the other panels' heading. */
    const val INFO_HEADING_121 = true
    /** Modern player: one Stream info, every number, in the other panels' frame. */
    const val STREAM_INFO_121 = true
    /** A press on Next: straight to the next episode's loading page, over its own picture; the film waits behind it. */
    const val NEXT_FADE_121 = true

    // ---- Round 122 (2026-12-25) ----
    /** Settings, Layout, Sidebar: your own order of the pages, per profile, synced (off = the usual order). */
    const val PAGE_ORDER_122 = true
    /** Home to Concierge and back changes at once with the Fade and Classic sidebars too: standing side by side, a row above the bar took the focus. */
    const val CONCIERGE_WAY_122 = true
    /** Details: late reviews, their tabs, late rows and Information fade in once, in places kept for them. */
    const val DETAILS_FADE_122 = true
    /** Modern player's panels: a tab opens as the highlight reaches it, Left and Right in a list go to the next tab, one look, lists fade out below the tabs. */
    const val PANEL_TABS_122 = true
    /** Queue: rows with a moving light while a tab loads. */
    const val QUEUE_WAIT_122 = true
    /** Queue: how many titles wait, on its button. */
    const val QUEUE_COUNT_122 = true
    /** Loading: only the logo and the file name, which fades in. */
    const val LOADING_FILE_122 = true
    /** Skip Intro / Credits: the ring is part of the button, with the same corners, so nothing shows between them. */
    const val SKIP_BUTTON_122 = true
    /** Modern player: the Default row's icons aren't loaded and More's lines aren't made until they are needed. */
    const val CONTROLS_LIGHT_122 = true

    // ---- Round 123 (2026-12-26) ----
    /** Details: logo, tagline, facts and badges on one line, genre pills, a wider synopsis, then smaller buttons with the ratings on their right. */
    const val DETAILS_HERO_123 = true
    /** Details: while Play is focused, a small arrow says there is more below. */
    const val DETAILS_ARROW_123 = true
    /** Details: a soft fade along the bottom of the picture, light over a background trailer. */
    const val DETAILS_FOOT_FADE_123 = true
    /** Details, awards: the laurels stand close to their text. */
    const val LAURELS_CLOSE_123 = true
    /** Details, rows: smaller row titles, season tabs and episode titles; every height stays. */
    const val DETAILS_ROWS_TEXT_123 = true
    /** Home, Featured carousel: the details page's new order and buttons. */
    const val FEATURED_LOOK_123 = true

    // ---- Round 124 (2026-12-26) ----
    /** Library, Explore See all, folders, catalog See all, Activity, Calendar list: what scrolls up melts into the page under the fixed header. */
    const val HEAD_FADE_124 = true
    /** Continue Watching: "+3" on the left of the card (beside the shuffle icon), saved, so it is there at once; the tags on the right are official's again. */
    const val NEW_COUNT_124 = true
    /** Concierge: tomorrow's whole page is made ahead, a page being made shows each part as it is ready, and opening it speeds the making up. */
    const val CONCIERGE_AHEAD_124 = true
    /** Concierge: each profile has its own daily chance, so two profiles lean to different titles. */
    const val CONCIERGE_OWN_DICE_124 = true
    /** Concierge: no films under 40 minutes or of unknown length. */
    const val CONCIERGE_NO_SHORTS_124 = true
    /** Concierge rows: On this day, Watch it again, From the people behind; quiet titles in every third place, famous ones at most one in four, two of a film series at most, closer "because" rows. */
    const val CONCIERGE_ROWS_124 = true
    /** Settings, Layout, Sidebar: three style cards and one list of pages to switch and move; Insights can be hidden. */
    const val SIDEBAR_SETTINGS_124 = true

    // ---- Round 125 (2026-12-27) ----
    /** Queue button: how many wait stands inside the button, beside the icon, so the highlight never covers it. */
    const val QUEUE_COUNT_125 = true
    /** Modern player: a narrower Watch Party panel, one line a person, Invite and Leave side by side, as tall as its content. */
    const val PARTY_SLIM_125 = true
    /** Modern player: Episodes is a card like the other panels again, tall enough for four episodes (off = round 74's full height). */
    const val EPISODES_CARD_125 = true
    /** Episodes panel: how long each episode is, on its date line. */
    const val EPISODE_LENGTH_125 = true
    /** Full screen trailer: the logo fades after five seconds and comes back with the seek bar or a pause. */
    const val TRAILER_LOGO_125 = true
    /** Skip times: IntroHater's own community times join the sources (episodes only). */
    const val SKIP_INTROHATER_125 = true
    /** Skip times and Integrations: Anime Skip is gone; AniSkip stays. */
    const val NO_ANIMESKIP_125 = true
    /** Closing the sidebar returns to the very item that was left, on every page. */
    const val SIDEBAR_RETURN_125 = true
    /** Live TV: Down from Channels goes to the group shown, from Guide to the guide, from Sports to the first game. */
    const val LIVE_TABS_125 = true
    /** Live TV, Sports: Live, Later and Finished each under a heading. */
    const val SPORTS_PARTS_125 = true
    /** Live TV, Sports: channels are looked up as each league answers, live games first, and kept until the guide changes. */
    const val SPORTS_FAST_125 = true
    /** Live TV, the player's channel list: a small mark at the end of the row shows the channel playing. */
    const val LIVE_WATCHING_125 = true
    /** Live TV: a wider channel column in the Guide and group column in Channels, smaller rows, more on screen. */
    const val LIVE_WIDE_125 = true
    /** Live TV: games of the teams you follow get a reminder by themselves (a switch in Settings, Live TV). */
    const val LIVE_TEAM_BELLS_125 = true
    /** Live TV: hold OK on a favourite to move it. */
    const val LIVE_FAV_ORDER_125 = true

    // ---- Round 126 (2026-12-27) ----
    /** Details and Featured carousel: text in your font's normal thickness again; Play / Details, row titles and the line above the logo a touch stronger. Off = round 123's thickness. */
    const val HERO_LIGHT_126 = true
    /** Details: seven lines of synopsis before Read more, its highlight in line with the page's left edge; the carousel shows three lines. */
    const val SYNOPSIS_LINES_126 = true
    /** Details: moving down from the top always takes the whole top off the screen, buttons included; less room under the season tabs. */
    const val HERO_CLEAR_126 = true
    /** Details: the small arrow shows with any button or the synopsis focused, not only Play. */
    const val ARROW_ALWAYS_126 = true
    /** Details, opening: the placeholder is only under the page's fade when it was on screen before, not flashed for a page that was ready. */
    const val OPEN_NO_FLASH_126 = true
    /** Details: after a cast page (or another page over it) Play cannot take the focus and scroll the page up while the row takes it back. */
    const val ROW_RETURN_126 = true
    /** Details: a show's episode length is back, after its seasons. */
    const val SHOW_LENGTH_126 = true
    /** Continue Watching: a premiere card gets its episode's synopsis (else the show's), rating and genres. */
    const val PREMIERE_SYNOPSIS_126 = true
    /** Live TV: Sports is the first tab, and can be what Live TV opens on. */
    const val LIVE_SPORTS_FIRST_126 = true
    /** Player, Episodes panel: date, length and rating in one size with dots and even room between them. */
    const val EPISODE_LINE_126 = true

    // ---- Round 127 (2026-12-27) ----
    /** Player, Info: date and length on one line, genres on their own below, with more room between the parts; a long line wraps instead of being cut. */
    const val ABOUT_LINES_127 = true
    /** Continue Watching: its rating lookups have a line of their own, so a long background job (Concierge, Insights) never holds back a card's synopsis. */
    const val CW_OWN_LANE_127 = true

    // ---- Round 128 (2026-12-27) ----
    /** Explore, result page: the pills on top stand on a dark ground, so they can be read on a white picture. */
    const val EXPLORE_SOLID_PILLS_128 = true
    /** Explore, opening: the three posters are chosen and loaded before the visit and change once at most, not twice. */
    const val EXPLORE_FAN_STEADY_128 = true
    /** Featured carousel: the synopsis comes from the meta add-on; the catalogue's or TMDB's only when it has none. */
    const val FEATURED_ADDON_TEXT_128 = true
    /** Queue and Auto skip intro: every title keeps its own whatever is played in between, under all its ids, and they sync. */
    const val QUEUE_KEPT_128 = true
    /** Filmography: lower tabs closer together, less room above the posters, larger posters. */
    const val FILMOGRAPHY_SLIM_128 = true
    /** Details, Information: "No major award wins" stands in the middle of its tile, like the line above it. */
    const val INFO_EMPTY_MIDDLE_128 = true

    // ---- Round 129 (2026-12-27) ----
    /** Filmography, opening: the placeholder has the page's own lines since round 128, with its tabs and pills. */
    const val FILMOGRAPHY_WAIT_129 = true
    /** Skip Intro and its like: the button fills up as the countdown, instead of a line that ran over its round corners. */
    const val SKIP_FILL_129 = true
    /** Player: Stream info opened from the controls closes back to them, on its button (or More). */
    const val INFO_BACK_129 = true
    /** Concierge, while a page is being made: one panel says so and how far it is, instead of empty cards. */
    const val CONCIERGE_BUILDING_129 = true
    /** Concierge: the bar on Home always has five picks, and one profile's page never loses titles to another's. */
    const val CONCIERGE_FIVE_129 = true
    /** Live TV, Sports: opening it lands on the first game as soon as there is one. */
    const val LIVE_FIRST_GAME_129 = true
    /** Live TV: a stream that stops or drops leaves its last picture up, with one small line. */
    const val LIVE_HOLD_129 = true
    /** Live TV: the time at the top right while the banner or the controls show, with the sleep timer's end. */
    const val LIVE_CLOCK_129 = true
    /** Live TV: OK on a reminder opens its channel (never over a film, where OK is Pause). */
    const val LIVE_BELL_OPEN_129 = true
    /** Live TV: Stream info in the controls. */
    const val LIVE_INFO_129 = true
    /** Live TV, Guide: a button over the names jumps to this evening, tomorrow or the day after. */
    const val LIVE_GUIDE_DAY_129 = true
    /** Live TV: channels and guide are kept up to date without opening Live TV, while nothing plays and no key is pressed. */
    const val LIVE_FRESH_129 = true
    /** Live TV: says once a day that a subscription ends within a week. */
    const val LIVE_ENDING_129 = true

    // ---- Round 130 (2026-12-28) ----
    /** Seek pictures are kept on the TV, by title and length and not by link: 250 MB for all films, longest unused out first, a finished film's go. */
    const val SEEK_KEEP_130 = true
    /** Seek pictures: the nearest one kept (a minute away at most) shows at once, without a spinner, until the exact one is there. */
    const val SEEK_NEAR_130 = true
    /** Seek pictures: after 2 s of pause up to six are made, the next chapter's first; Play stops it. Nothing is made while a film plays. */
    const val SEEK_PAUSED_130 = true
    /** Concierge: every visit mixes the titles inside its rows; today's picks, the bar on Home and the rows themselves stay. */
    const val CONCIERGE_MIX_130 = true
    /** Details, first opening: the round buttons come in together once they are known, a later one slides in, and the Play and Trailer icons are there in the first frame. */
    const val BUTTONS_CALM_130 = true

    // ---- Round 131 (2026-12-29) ----
    /** Small words beside a title stand on its line of writing (Explore's See all, Concierge, Insights, Service health). */
    const val SUBHEADS_131 = true
    /** Details: the library button is marked when the title is in any of your connected libraries, not only the one in use. */
    const val LIBRARY_ANY_131 = true
    /** Live TV: the highlight never leaves its list, however fast a held key runs. */
    const val LIVE_RING_131 = true
    /** Live TV, Sports: the highlighted game fills the top, small score cards four across below; Day and Filter stand beside the tabs. */
    const val SPORTS_MATCH_131 = true
    /** Live TV, while watching: the channel list is made ready beforehand and slides in; nothing is built or read during the slide. */
    const val LIVE_QUICK_131 = true
    /** Start of a film: one thing after the other: the film, the subtitle's matching, then the index for the seek pictures. */
    const val START_ORDER_131 = true
    /** Default source Add-on: the first subtitle of the first add-on in your order, others only when it doesn't fit or can't load. */
    const val SUB_FIRST_131 = true
    /** HDR dim: colours written inside a subtitle file are dimmed too, and official's own HDR style never adds to it. */
    const val HDR_FILE_COLORS_131 = true
    /** Player badge: releases that only say "WEB" are WEB-DL, as on the details page. */
    const val WEB_DL_131 = true

    // ---- round 132 (canvas "Nuvio C: Round 132") ----
    /** Home with Featured follows Background mode (Cinematic, Dominant Color): the colours run under the rows and fade into the picture. */
    const val FEATURED_GROUND_132 = true
    /** Details with a background colour: a soft shade behind the ratings, as dark as the picture there needs. */
    const val RATINGS_SHADE_132 = true
    /** Insights: title, month and the range buttons on one line of text; the arrows are drawn. */
    const val INSIGHTS_LINE_132 = true
    /** Live TV without tabs: Sports is a page of its own in the sidebar, Channels and Guide are one page with one button between them. */
    const val LIVE_SPLIT_132 = true
    /** Sports: OK opens a game's channels; hold OK plays the first one, or sets the reminder. */
    const val SPORTS_OK_132 = true
    /** Live TV: groups, the Guide from line to line, the player's lists and the top line follow Focus movement (Fixed, Gliding). */
    const val LIVE_GLIDE_132 = true
    /** Collections on the Classic Home, episode ratings, Insights' posters and See all follow Focus movement too. */
    const val GLIDE_REST_132 = true
    /** More, Info and Queue are drawn inside the player instead of in Android windows of their own. */
    const val PLAYER_WINDOWS_132 = true
    /** Player: the seek bar and the time are read while drawing, not built again twice a second. */
    const val SEEK_DRAW_132 = true

    // ---- round 133 (canvas "Nuvio C: Round 133") ----
    /** Featured with a background colour: the carousel stands on its own colours and fades as one finished picture, so nothing tears on the way to Continue Watching. */
    const val FEATURED_SMOOTH_133 = true
    /** Live TV: list and highlight on one clock. Fixed = the ring stands and the list moves; Gliding = the ring travels. Also with a held key. */
    const val LIVE_MOTION_133 = true
    /** Live TV is one page again with the tabs Sports, Channels, Guide; passing over them changes nothing, OK does. Off = Sports in the sidebar (LIVE_SPLIT_132). */
    const val LIVE_TABS_133 = true
    /** Sports opens with the games as last seen; new ones come in one go, never while the highlight moves. */
    const val SPORTS_BOARD_133 = true
    /** Sports: women's football, cricket, rugby, tennis, golf and darts; Filter also chooses the leagues. */
    const val SPORTS_MORE_133 = true

    // ---- round 134: Settings and pop-ups as before round 131 ----
    /** Pop-ups: the highlighted button or row keeps the width of the others, in every window; it no longer grows past the margins. */
    const val POPUP_WIDTH_134 = true
    /** Sports, Focus movement Fixed: the highlighted row always stands at the same height, down to the last one, also with a held key. */
    const val SPORTS_FIXED_134 = true
    /** Featured to Continue Watching with a background colour: the carousel fades as one finished picture and its foot melts away, so no hard edge shows on the way. */
    const val FEATURED_WHOLE_134 = true
    /** The highlighted poster: ring 3 wide instead of 2 (rows, grids, Continue Watching, episodes); nothing grows. */
    const val POSTER_RING_134 = true

    // ---- round 135 ----
    /** Featured to Continue Watching and back: the logo and text of one are gone before those of the other come, on every background. */
    const val FEATURED_TURNS_135 = true
    /** The highlighted poster grows by 2 percent on Home, Continue Watching, Concierge and episodes too, as in More like this. */
    const val POSTER_GROW_135 = true

    // ---- round 136 (canvas "Nuvio C: Seek thumbnails", Seekr 1 to 3) ----
    /** Seek thumbnails from Seekr with your own key (Integrations): kept on the TV, else Seekr's, else made on the TV; also for torrents, Usenet and playlists. */
    const val SEEKR_136 = true

    // ---- round 137 ----
    /** Featured to Continue Watching and back, on every background: the rows' picture and colours stand still and fade in, no line crosses the screen; Normal fades as one picture too. */
    const val FEATURED_STILL_137 = true
    /** The seek picture is 240 x 135 instead of 320 x 180, wherever it comes from (Seekr's are softer). One size always: owner's rule. */
    const val SEEK_SIZE_137 = true
    /** Continue Watching: while the first card has the focus the row stands at its beginning, also when playback just moved the card there. */
    const val CW_FIRST_137 = true

    // ---- round 138: subtitle sync ----
    /** Default source Add-on: the built-in subtitle really shows until the add-on one is synced; its lines were thrown away from the moment the add-on one was picked. */
    const val SUB_HOLD_SHOWN_138 = true
    /** Subtitle matching starts once the picture is up and about 4 s of the film are loaded, instead of 15 s. Off = START_CALM_116 as before. */
    const val SYNC_SOON_138 = true
    /** The file's subtitle index can't be read: one more try, then straight to audio sync. Off = 12 s of waiting for lines that can't come in time. */
    const val SYNC_RETRY_138 = true
    /** The next episode's subtitle index is read ahead, with the link that is already readied (NEXT_EARLY_76), while this episode has plenty loaded. */
    const val SYNC_NEXT_138 = true

    // ---- round 138: the rest (project doc round138-plan) ----
    /** Opening the app: plain black, then the profile screen fades in; no Android icon, no launch animation. The logo comes after a profile is picked. */
    const val STARTUP_PLAIN_138 = true
    /** Auto skip: decided from the very value the player's button shows, tried again when the jump didn't take, ended just past the part. A choice stays with the show (100 shows) until it is changed. */
    const val AUTO_SKIP_SURE_138 = true
    /** Skip times also for a show opened under a TMDB or TVDB id: its IMDb id is taken from its details or looked up. */
    const val SKIP_ANY_ID_138 = true
    /** "Intro skipped" for 2.5 s where the Skip Intro button sits, only after an automatic skip. Nothing is composed otherwise. */
    const val SKIPPED_NOTE_138 = true
    /** Next: one loading page from the press to the picture; the new episode's page is up in the same frame and no Source label shows. */
    const val NEXT_ONE_PAGE_138 = true
    /** HDR dim reaches emoji in subtitles (ExoPlayer and styled subtitles). */
    const val EMOJI_DIM_138 = true
    /** Frame rate matching: known rates are kept on the TV, and the next episode's is read ahead. */
    const val RATE_KEPT_138 = true
    /** Frame rate matching, MKV: the first megabyte is read first, the usual four only when the rate doesn't stand there. */
    const val RATE_SMALL_HEAD_138 = true
    /** Open episode reviews: the highlight goes to the reviews, and onto the first one once they are in. */
    const val REVIEWS_FOCUS_138 = true
    /** Integrations: Back from a page returns to its row, also one further down the list. */
    const val INTEGRATIONS_BACK_138 = true
    /** Explore result: Shuffle again stands first and has the highlight. */
    const val EXPLORE_AGAIN_FIRST_138 = true

    // ---- round 139 (project doc round139-plan) ----
    /** Content warnings: gone after 6 s in all; once the controls have been over them, 2 s more at most. Off = 10 s, and back for the time left. */
    const val PARENTAL_SHORT_139 = true
    /** The player's Auto skip covers recaps as well as intros, for that show. */
    const val AUTO_SKIP_RECAP_139 = true
    /** Ending markers decide nothing: never skipped by themselves, and the next episode, the queue and the recommendations go by the thresholds in Settings. A known scene after the credits can only hold them back. */
    const val ENDING_MARKS_139 = true

    // ---- round 140 (project doc round140-plan) ----
    /** Default source Add-on: your first subtitle add-on is taken the moment it answers (the order counted add-ons without subtitles too), and one that fails or has none no longer holds the next one up. */
    const val SUB_ORDER_140 = true
    /** Subtitle sync: an unsure result keeps the chosen subtitle; the others are searched only when it can't be loaded or is proven not to fit. */
    const val SYNC_UNSURE_140 = true
    /** Cloud library: season and episode come from the file's name; a film shows none. Off = every file is S1 and its place in the folder. */
    const val CLOUD_NUMBERS_140 = true
    /** Settings > Layout > Details page: "Show specials". Off hides season 0 on details, in its search and in the player's Episodes and Queue. */
    const val SPECIALS_140 = true
    /** Details: a search field on its own line above the seasons; what it finds stands where the episodes were. Search leaves the ratings page. */
    const val EPISODE_SEARCH_140 = true
    /** Concierge, what is picked: a little more weight for recent taste, anime only for who watches it, one wildcard a day a side, one memory for everything shown, wider pool, more "Because" rows, patterns and blind spots. */
    const val CONCIERGE_PICKS_140 = true
    /** Concierge, the page: today's top picks in a row of their own, ways in as picture tiles, titles to rate last, no gap under the last row. */
    const val CONCIERGE_PAGE_140 = true
    /** Concierge's bar on Home: each pick's kind over its logo, a line under the lit one, Left and Right move between them. */
    const val CONCIERGE_BAR_140 = true
}
