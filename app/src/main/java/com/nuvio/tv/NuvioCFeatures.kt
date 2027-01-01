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
    /** Details page: one Back stops the background trailer and leaves the page (off = two presses). */
    const val BG_TRAILER_BACK_EXITS = true
    /** Details page: no background-trailer countdown for titles you've started or watched. */
    const val BG_TRAILER_SKIP_WATCHED = true
    /** Trailer screen: player-style seek bar. */
    const val TRAILER_SCREEN_BAR = true
    /** Trailers: IMDb backup when YouTube rate-limits. */
    const val IMDB_TRAILER_BACKUP = true
    /** Player: subtitles and controls at 60% brightness while HDR / HLG / Dolby Vision plays. */
    const val HDR_DIM = true
    /** Player: the next episode starts without the 3-second countdown when you press Next (round 44: unattended auto-play keeps the countdown, see AUTOPLAY_COUNTDOWN). */
    const val NEXT_EP_NO_COUNTDOWN = true
    /** Player: Start over button right after Play/Pause. */
    const val START_OVER = true
    /** Cast page: real filmography (no talk shows / "Self" credits) with the role or job under each title. */
    const val CAST_ACTING_ONLY = true
    /** Details page: Shuffle / random episode is a round icon button next to Play, same size, colour and focus as Watched / Rate / Trailer (white with a stop icon while shuffle is on). */
    const val SHUFFLE_BUTTON_SIZE = true
    /** Details page: the hero keeps the MDBList ratings line's space while it loads (no jump when it lands). */
    const val HERO_RATINGS_SPACE = true
    /** Appearance: 12 extra app fonts in the font picker (Google Sans Flex, Manrope, Figtree, Geist…). Off = official three. */
    const val EXTRA_FONTS = true
    /** Details page: Creator and Cast / Ratings / More like this tabs drawn as season-tab pills. */
    const val DETAIL_TABS_PILLS = true
    /** Library: read-only "Watched" tab for Trakt and MDBList (newest first, Movies / Series filter); Simkl's Completed tab is named Watched. */
    const val LIBRARY_WATCHED = true
    /** [fork] round 58 clean_icons_larger: right group glyphs 60% -> 72% of the 32 dp button; button, focus circle and pill unchanged. */
    const val CLEAN_ICONS_LARGER = true
    /** [fork] round 58 taste_v58: New releases without ring, wider Discover posters, Languages card in Stats, Wrapped re-laid, This month first and default, early-month hint. */
    const val TASTE_V58 = true
    /** Profile screen: official layout without "Who's watching?", the hold hint, star and Primary text; Add Profile as a button under the profiles. Manage profiles stays official. */
    const val PROFILE_CLEAN = true
    /** Home and collection folders: small clock top-right (like Plex). Not in the player (it has its own). */
    const val BROWSE_CLOCK = true
    /** App font everywhere: the player's Episodes and Sources panels (and other Material 3 text) follow Settings > Appearance > Font. Off = those stay on the system font. */
    const val FONT_EVERYWHERE = true
    /** Details page: the last rows (network / production) scroll the page to its end in one normal move (official stops short, then nudges). */
    const val DETAIL_SCROLL_END = true
    /** Details page: a movie collection always gets its own row (official puts it in the tabs when there are 3 tabs or fewer). */
    const val COLLECTION_OWN_ROW = true
    /** Details page: a director (or writer) who also acts is listed under crew and in the cast (official drops the acting credit). */
    const val DIRECTOR_IN_CAST = true
    /** Details page: a background trailer ending leaves focus where it is (official sends it to Play and scrolls to the top). Full-screen trailers still return to Play. */
    const val BG_TRAILER_KEEP_FOCUS = true
    /** Details page: focus and layout stay put while scrolling (no jump to Play when the hero comes back into view or after a cast / filmography page, no synopsis slide when the logo or ratings land), and the last rows ease to the page end. */
    const val DETAIL_FOCUS_STABLE = true
    /** Home / collections: synopsis up to 5 lines with even line lengths; of the three widths (official, ours, ours + 80 dp) the one needing the fewest lines wins, so the logo keeps its height (a synopsis of 2 lines or less stays narrow); the logo keeps at least 48 dp. */
    const val HOME_SYNOPSIS_FIT = true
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
    /** Home hero carousel (Classic, Grid, Featured): changes slide after 10 s without a key press, also while it has focus (official only moved when unfocused, so it sat still at app start); keeps the same title when the list refreshes; stops while the app is in the background. */
    const val HERO_AUTOADVANCE = true
    /** Home: fourth layout "Featured" in Settings > Layout: a full-screen carousel (Play / Details) from your hero catalogs on top of Modern home; Down shows the rows, Up on the first row returns. Stored as Modern + a flag, so official installs on the account just show Modern. */
    const val HOME_FEATURED = true
    /** Collections (Follow home layout = Modern): MDBList ratings for a row land in one screen update instead of one per title (official redrew the whole folder 20-40 times per row move). */
    const val FOLDER_RATINGS_BATCH = true
    /** Details background trailer: no stutter while moving around as it starts. The black-bar check (official, a GPU read-back on the UI thread, dearer on HD trailers) waits while a key was pressed in the last 0.9 s and stops after 10 clean frames with no bars. Off = official sampling. (Hero dim, backdrop crossfade and scroll state now redraw at draw time in both cases.) */
    const val BG_TRAILER_SMOOTH = true
    /** Continue Watching: the shuffle badge on a shuffled series uses the Nuvio C line shuffle icon (same as the details Shuffle button). Off = official Material icon. */
    const val CW_SHUFFLE_ICON = true
    /** App font on every text style: the ambient screen title, stream screen headings, collection folders and some dialogs used the system font (official left two text styles out of the font setting). Off = official. */
    const val FONT_ALL_STYLES = true
    /** Hero carousel timer (Featured, Classic, Grid): a key press restarts the 10 s wait without redrawing the carousel (it counted presses in screen state, so every press rebuilt the carousel). Off = previous counter. */
    const val IDLE_TIMER_LIGHT = true
    /** Player: official's subtitle lift (Skip Intro, next-episode card, seek-only bar) no longer rebuilds the whole player screen each time it moves; only the Nuvio C lift reacts, and mpv is re-told only on 2 px steps. Off = previous wiring. */
    const val PLAYER_LIFT_LIGHT = true

    // ---- Round 14 (2026-10-21): stability and smoothness, measured over adb on the TCL C655 ----
    /** The shared trailer player is not rebuilt behind the full-screen film (only post-play, which asks explicitly). */
    const val TRAILER_POOL_GUARD = true
    /** Player OSD: the Watch Party button sits in the hidden More row like speed and aspect ratio; while a party is running it shows in the main row (highlight colour) so you can see it and leave quickly. */
    const val PARTY_IN_MORE = true
    /** Source picker (source screen, player Sources and Episodes panels): with only one source the "All" tab is hidden; Refresh and the source's tab stay. A second source brings "All" back. */
    const val SINGLE_SOURCE_NO_ALL = true
    /** Trakt: a failed token refresh only removes the login when Trakt clearly says it's dead (invalid_grant and similar); a 403, server error or rate limit keeps it and retries later. The reason for the last disconnect shows under Trakt in Settings > Tracking (and in logcat, tag NuvioCTrakt). Official wiped the login on any 400 / 401 / 403. */
    const val TRAKT_KEEP_LOGIN = true
    /** Featured home: sidebar Home also makes Continue Watching (first row, first card) the remembered spot, so the carousel's peek shows Continue Watching instead of the catalog you came from. */
    const val FEATURED_HOME_TOP = true
    /** Calendar: follows the titles in your library, fetches episode and release dates (Trakt, TVmaze, TMDB) and fills the Upcoming row ("Calendar in Upcoming"). Off = none of the calendar runs. */
    const val LIBRARY_CALENDAR = true
    /** Calendar page in the sidebar (needs LIBRARY_CALENDAR). */
    const val CALENDAR_PAGE = true
    /** Calendar bells: per-title reminders shown as a card on Home and a corner message (needs LIBRARY_CALENDAR). */
    const val CALENDAR_BELLS = true
    /** Calendar "Start in" setting (Settings > Layout > Calendar): Last used (default), List, Week or Month. Off = always Week, as in the first version. */
    const val CALENDAR_START_VIEW = true
    /** Calendar Week view: no star rating in the info block above the days (genre, network, runtime stay). Since round 18 also covers the List view's info panel. */
    const val CALENDAR_WEEK_NO_RATING = true
    /** Details page plus button: click opens the library list picker, press-and-hold does the one-step add/remove to your default library (official: the other way round). */
    const val DETAIL_PLUS_PICKER = true
    /** English only: the APK leaves out the app's and its libraries' other languages (localeFilters "en" in app/build.gradle.kts, which reads this line). Smaller APK; no effect on speed or memory. */
    const val ENGLISH_ONLY = true
    /** In-app updater: Nuvio C opens itself again once an update you confirmed is installed (only after in-app updates, within 15 min). Since beta.8 the install itself is official's (APK + its embedded compile profile in one session); automatic idle installs never reopen the app. */
    const val UPDATE_REOPEN = true

    // ---- Round 18 (2026-10-21) ----

    // ---- Round 19 (2026-10-22) ----
    /** Modern sidebar closing: starts at once (no 95 ms wait), one fade on one curve over 220 ms, the blur fades with the panel instead of switching off on the first frame, and the small pill fades in on the same curve. Opening is unchanged. Off = official. */
    const val SIDEBAR_CLOSE_SMOOTH = true
    /** Search: the empty screen says "Enter at least 2 characters" without "Discover is disabled." in front. */
    const val SEARCH_NO_DISCOVER_COPY = true

    // ---- Round 20 (2026-10-22, on official 1.1.0-beta.8) ----
    /** Official's "HDR / Dolby Vision subtitle style" (beta.8) is hidden from Settings and never applied, so subtitles are only ever dimmed once, by Nuvio C's HDR dim. Off = official's setting is back. */
    const val NO_OFFICIAL_HDR_SUB_STYLE = true

    // ---- Round 21 (2026-10-23) ----
    /** Settings > Layout > Card width gets "Extra large" and "Huge" after Large. Home only, each layout its own size (see NuvioCCardSize); Modern / Featured rows tighten at those sizes so the next row still peeks. Library, Discover and folders stay at Large. Off = the two presets are gone and a saved 156 / 172 is drawn at its raw width like official. */
    const val CARD_SIZE_XL = true
    /** Grid home layout hidden: gone from Settings > Layout and the first-run picker, and a profile saved as Grid opens as Classic (read only, never written back, so another TV on Grid keeps it). Grid's code stays in place untouched for clean official merges. Off = Grid is back. */
    const val NO_GRID_LAYOUT = true

    // ---- Round 23 (2026-10-23) ----
    // ---- Round 30 (2026-10-26) ----
    /** Calendar press-and-hold menu (List and Week views): the same buttons as Home's poster menu. Off = the first version's pill rows. */
    const val CALENDAR_OFFICIAL_DIALOG = true

    // ---- Round 24 (2026-10-23) ----
    /** Library: an item whose source gave no poster (MDBList) shows the add-on's cached poster, else the poster by IMDb id, else TMDB's by TMDB id. Off = empty card. */
    const val LIBRARY_POSTER_FALLBACK = true

    // ---- Round 25 (2026-10-23) ----

    // ---- Round 26 (2026-10-23) ----
    /** Calendar: a refresh button after Week / List / Month; asks every source again (Trakt and MDBList calendars at once, titles airing around now refetched). The icon turns while a refresh runs. Off = no button. */
    const val CALENDAR_REFRESH_BUTTON = true
    /** Calendar Month: Up / Down stay in the month (Up from the top row goes to the month arrows, then the view buttons); Left / Right wrap rows, only Left on the 1st or Right on the last day turns the month (held keys stop there); Right on the last column still goes to the day's list. Off = the first version's moves. */
    const val CALENDAR_MONTH_NAV = true

    // ---- Round 26b (2026-10-24): smooth start-up ----
    /** Start-up screen stays until Home has settled (its first rows built and the app answering every frame for a moment), capped at 10 s after Home is ready, then fades out once. Remote keys are held while it shows. Off = it leaves as soon as Home is ready (official). */
    const val STARTUP_SETTLE = true
    /** No Android TV launcher channels: Nuvio C no longer publishes Continue Watching to the launcher, and no longer wakes every 15 minutes or at boot to refresh them (Projectivy doesn't show them). Off = official channels. */
    const val NO_TV_CHANNELS = true
    /** No crash reporting to the Nuvio team (Nuvio C crashes aren't theirs to fix; we read them over adb). Saves a blocking read at launch. Off = official setting decides. */
    const val NO_CRASH_REPORTING = true
    // Also round 26b, not a switch: release builds drop debug-level logging (proguard-rules.pro, "[fork] round 26b").
    // About 1,500 debug lines were written in the first 25 s of each launch; info, warning and error logs stay.

    // ---- Round 27 (2026-10-25) ----
    /** Details page: the focused round button (library, watched, rate, trailer, shuffle) shows its name just above it for 2.5 s, like the player's buttons; the logo / tagline sit 7 dp higher to make room, nothing below moves. Off = no names. */
    const val DETAIL_FOCUS_LABEL = true
    /** Source picker: with one source (the "All" tab hidden), Up from the first stream and Down from Close land on that source's tab, so the tabs and Refresh can be reached again. Off = round 14 behaviour (focus went nowhere). */
    const val SINGLE_SOURCE_CHIP_FOCUS = true
    /** Library: a Random pick button after Sync; it picks a title from what the page shows (list, type and filters), avoiding the last few picks, with Pick again and Open. Off = no button. */
    const val LIBRARY_RANDOM = true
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
    /** Player: a Cast button in the main row (after Audio / Chapters, before Sources) when the title has cast. It opens a side panel like Episodes: for an episode, its guest stars first, then the series regulars; OK on a person shows a short bio and four known-for posters. Built only when opened; playback carries on. Off = no button. */
    const val OSD_CAST = true

    // ---- Round 31 (2026-10-29) ----
    /** Player sources panel: the playing source is also found by its file name, then add-on + name + size, so the Playing tag shows when a remembered source came back with a fresh link. Off = official matching. */
    const val PLAYING_TAG_MATCH = true
    /** Player stats HUD redrawn as the first version's panel: on the right, grouped into Playback, Source (with the server the file streams from), Video, Audio, Network and System. Same HUD button. Off = the small list top left. */
    const val STATS_PANEL_RIGHT = true
    /** Night mode: Off / Light / Medium / Strong in the player's Audio panel and Settings > Playback > Audio; lifts quiet moments, loud ones stay as mixed, limiter on peaks. With passthrough, choosing a level plays that title through the app's own audio decoding at the same spot (Off goes back to passthrough). His Dialogue boost is not included. Off = no night mode. */
    const val NIGHT_MODE = true
    /** Player Start over button: first press starts over and the button's label offers "Previous episode" for 8 s; a second press in that time opens the previous episode. Films and first episodes only start over. Off = start over only. */
    const val START_OVER_PREVIOUS = true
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
    /** Modern sidebar: a 45% dark layer fades in behind it while it's open. Off = official. */
    const val SIDEBAR_DIM = true
    /** Profile screen: solid check badge on the profile in use; "Choose a profile" heading above "Select a profile to continue". Off = no badge, official heading text. */
    const val PROFILE_CHECK = true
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
    /** Profile screen: the in-use check badge sits on the ring's lower-right edge (follows the ring's focus growth), solid and drawn over it. Off = round 31 corner badge. */
    const val PROFILE_CHECK_EDGE = true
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
    /** Night mode: player control under Downmix, follows "Persist between sessions" (off = every session starts Off); the Settings row is an on/off switch under "Remember audio delay", off = no night mode in the player and the audio path left alone. Off = round 31 night mode. */
    const val NIGHT_MODE_V2 = true
    /** Details: held Down lands on the lowest row it can focus (not back up on comments / episodes) when the page ends on the Information block. Off = official landing. */
    const val DETAIL_HOLD_DOWN_LAND = true
    /** Ambient screen logos sized by area like Home (small source logos scale up). Off = drawn at the image's own size. */
    const val AMBIENT_LOGO_SIZE = true

    // ---- Round 33 (2026-10-30) ----
    /** Player episode ratings (loading screen, Episodes panel): titles whose id isn't IMDb / TMDB (tvdb:, add-on ids) are looked up through TMDB like the details page, the meta add-on's own episode ratings fill gaps, and an empty ratings answer is kept 2 min instead of 30. Off = round 31 lookup. */
    const val PLAYER_EPISODE_RATINGS_FIX = true
    /** Calendar Month day list: the focused row's title, then its episode / time / network line, scroll when cut off, taking turns like the cast filmography; the big top tile's lines too. Off = ellipsized lines. */
    const val CALENDAR_DAY_MARQUEE = true
    /** Calendar pictures for titles with no art at all: a per-show tinted title card (network and a two-line name in big tiles, one line in thumbnails, gradient only in month tiles) instead of the grey placeholder. Off = grey placeholder. */
    const val CALENDAR_NO_ART_CARD = true
    /** With STARTUP_SETTLE: the start-up screen also waits until no picture is loading (Home's first rows have their posters) and the app has answered every frame for 1.4 s (was 0.9 s); meanwhile the first five rows' posters are fetched to disk. Caps 14 s, 20 s with the sync wait (were 10 / 15). Continue Watching and sync untouched. Off = round 26 settle. */
    const val STARTUP_SETTLE_IMAGES = true

    // ---- Round 34 (2026-11-08, on official 1.1.0-beta.13) ----
    /** Featured and Modern hero synopsis: when official's "Auto-scroll Descriptions" (Settings > Layout) is on and the text still doesn't fit the fork's lines, it scrolls like official (3 s wait, 3 passes); the Featured timer waits for the first pass. Toggle off or text fits = unchanged. Off = fork text always ellipsized. */
    const val DESC_AUTO_SCROLL = true
    /** Stream info panel: more rows from the player's own data (position, rebuffers, container, HDR metadata, decoder, display mode, frame lead, underruns, load errors, back buffer, CPU clock) and the filename scrolls when cut off. Off = round 31 rows. */
    const val STATS_PANEL_FULL = true
    /** Player Sources panel: Up on the second result jumps straight to the first and scrolls to the top (fast scrolling no longer stops one short). Off = official focus search. */
    const val SOURCES_TOP_JUMP = true
    /** Automatic night mode: Settings > Playback > Audio gets a schedule (default 6:00 PM to 8:00 AM, Medium); titles started inside it begin with night mode on and a short "Night mode" pill. Off = manual only. */
    const val NIGHT_SCHEDULE = true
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
    /** Profile screen: the focused profile's glow is drawn from one cached gradient, and the clock joins 0.7 s after the screen opens, fading in. Off = round 36 drawing. */
    const val PROFILE_GLOW_LIGHT = true
    /** Modern sidebar: a 200 dp panel (official 230), smaller items and gaps, Settings pinned at the bottom; opening and closing animations unchanged. Off = official sizes. */
    const val SIDEBAR_SLIM = true
    /** Cold start to the profile screen: the still Nuvio logo on black from the first frame, held over the profile screen until it's ready, then it fades as the profile intro begins. Off = black wait. */
    const val STARTUP_OPENING = true
    /** Settings > Integrations: a TheTVDB row with your own key (round 47: OMDb removed) (kept on this TV only, never in your Nuvio account). Off = rows hidden, the built-in TVDB key only. */
    const val API_KEYS = true

    // ---- Round 37b (2026-11-10) ----

    // ---- Round 38 (2026-11-11) ----
    /** Ambient mode: OK on a slide opens that title's details page (other keys still just close it), with a faint "OK · Details" hint in the corner. Off = any key closes it. */
    const val AMBIENT_OPEN_DETAILS = true

    // ---- Round 39 (2026-11-12) ----
    /** Calendar: no TheTVDB credit line under the views (kept on the About screen). Off = credit line shown. */
    const val CALENDAR_NO_CREDIT = true
    /** Player: the Sources list is fetched quietly 15 s into smooth playback, so the panel opens on a finished list. Off = fetched when the panel opens. */
    const val SOURCES_WARM = true
    /** Player: one read-only log line per playback start (decoder, Dolby Vision, transfer) in logcat (NuvioCPlaybackLog) and Android/data/com.nuvio.tv.c/files/nuvio-c-playback.log. Off = no log. */
    const val PLAYBACK_LOG = true
    /** Player subtitles panel: one-line rows, no add-on ids, numbered add-on subtitles with the file type on the source chip. Off = official rows. */
    const val SUBTITLE_PANEL_CLEAN = true
    /** Sidebar: Taste page under Roulette since round 40 (genres, ratings, habits, people, shelves for this profile). Off = no page. */
    const val TASTE_PAGE = true

    // ---- Round 40 (2026-11-12) ----
    /** Cold start: the still logo waits for the saved profiles themselves (safety 6 s), not a fixed 2 s, and fades two frames after the profile screen is drawn, so the Home start-up logo never shows first. Off = 2 s wait. */
    const val STARTUP_PROFILE_GATE = true
    /** Profile screen: the in-use check fades and scales between profiles (140 ms, draw only) instead of jumping on a pick. Off = instant. */
    const val PROFILE_CHECK_SMOOTH = true
    /** Player subtitles panel: the line under each subtitle is one line with an ellipsis and scrolls only on the focused row. Off = ellipsis only. */
    const val SUBTITLE_META_MARQUEE = true
    /** Player OSD: the time beside the buttons steps aside while the More row is open. Off = always shown. */
    const val OSD_MORE_TIME = true
    // [fork] round 41
    // [fork] round 42
    // [fork] round 42b
    // [fork] round 43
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
    /** Details hero: facts line, its chips and the ratings row one size smaller (12 sp, one meta tier with the synopsis), tighter even spacing. Off = round 43 sizes. */
    const val HERO_META_SMALL = true
    // [fork] round 46
    /** Library: Back from a title lands on that title again. A list, filter or sort change still jumps to the first poster once. Off = round 26 (Back could jump to the first poster). */
    const val LIBRARY_BACK_FOCUS = true
    /** Subtitle appearance (Settings and the player's Style tab): Outline width row (1 to 5) under Outline. Off = no row (round 44). */
    const val SUBTITLE_OUTLINE_WIDTH_ROW = true
    /** Settings: the left menu, the options pane and pickers keep the focused row at a fixed height and scroll in even steps while a key is held. Off = default scrolling. */
    const val SETTINGS_SMOOTH = true
    /** Player: "Player controls style" setting (Nuvio C / Clean). Clean = the round 46 layout. Off = setting hidden, Nuvio C controls. */
    const val OSD_CLEAN = true
    // [fork] round 46b
    // [fork] round 47
    /** Details tagline (and the Featured carousel's): English only; a tagline in another script or language is hidden, never shown. Off = TMDB's tagline as given. */
    const val TAGLINE_ENGLISH = true
    /** Stream info page: the HUD button is always offered; on a box without the Info key setting it turns that per-device setting on first. Off = official (button only once the setting is on). */
    const val HUD_ANY_DEVICE = true
    // [fork] round 47b
    /** Clean More: a page opened from More brings More back on its line when it closes. Off = back to the main controls. */
    const val MORE_RETURN = true
    // [fork] round 48
    /** Clean controls: the time ("elapsed / total") sits above the seek bar on the right, on the chapter line (the chapter name keeps official behaviour); the line under the bar is gone and the buttons move up. Off = round 47 (time under the bar). */
    const val CLEAN_TIME_TOP = true
    /** Player Episodes panel (auto source select): the clicked episode's thumbnail shows "Finding streams" while the add-ons answer; OK on that episode again is ignored until it finishes. Off = official (no sign). */
    const val EPISODE_SEARCH_HINT = true
    /** Player Episodes panel: the focused episode's title scrolls when it doesn't fit. Off = ellipsis only. */
    const val EPISODE_TITLE_MARQUEE = true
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
    /** Watch progress sync: the per-key "merged key" lines are not logged and the merge is written once. Off = official logging. */
    const val PROGRESS_MERGE_BATCH = true
    /** Image memory cache: 12% of the heap on TVs with 2 GB or less (was 15%). Off = 15%. */
    const val IMAGE_CACHE_CAP = true
    // [fork] round 51

    /** Modern OSD: the chapter name sits above the elapsed time on the right (small, accent colour); the title block on the left is never lifted. Off = chapter name on the left of the time line. */
    const val CLEAN_CHAPTER_RIGHT = true

    /** Modern OSD: right-side icons share one large rounded pill (More stays separate). */
    const val CLEAN_RIGHT_PILL = true
    /** Modern OSD: Play / Pause shows no name label under it on focus. */
    const val CLEAN_PLAY_RING = true


    /** Settings > Playback > Audio: choose which formats (DD, DD+, TrueHD, DTS, DTS-HD) are sent to the soundbar; the rest decode to PCM. Audio path only. (Convert to Dolby Digital 5.1 is not in this build.) */
    const val PASSTHROUGH_FORMATS = true


    /** Calendar List: room around rows so the focus ring and zoom are never clipped. */
    const val CALENDAR_LIST_NO_CLIP = true
    /** Calendar rows: title and episode line each one line; the focused row scrolls what is cut. */
    const val CALENDAR_ROWS_TWO = true

    /** Cast page: All / Movies / Shows chips above the filmography row (only when the person has both). */
    const val FILMOGRAPHY_FILTER = true

    /** Details: loading comment placeholders take no focus; the comments section hides after 8 s or on an error. */
    const val DETAILS_COMMENTS_SCROLL = true



    // [fork] round 52
    /** Modern OSD right pill: painted, not clipped, 3 dp around 40 dp buttons and no zoom inside it, so the focused button, its glow and its name under the row are never cut. Off = round 51 clipped pill. */
    const val CLEAN_PILL_FOCUS_FIT = true
    /** Audio: a format switched off in "Formats sent to the soundbar" is decoded on this TV with its dialogue raised (Settings > Playback > Audio > Dialogue clarity, default Medium). Same dynamics as night mode but one level only: night mode's level wins while it is on (manual or scheduled), never both. ExoPlayer only. Off = plain decode. */
    const val DECODED_DIALOGUE_LIFT = true
    /** Audio: decoded formats open a 6 / 8 channel PCM output instead of the channel count the TV reports (often 2); Stream info shows what the TV reports. Off = TV's count. */
    const val DECODED_SURROUND = true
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

    // [fork] round 53
    /** Modern sidebar: Up from the first item goes straight to the profile, so a held Up never crosses the gap into a page's top row (Calendar, Roulette, Taste) and closes the sidebar. Off = plain focus move. */
    const val SIDEBAR_UP_PROFILE = true
    /** Sidebar: a held Left (key repeat) stops at a page's left edge on every page; a fresh Left press opens the sidebar. Off = Roulette only. */
    const val SIDEBAR_HOLD_LEFT_STOPS = true
    /** Modern OSD and More: the Info button opens the HUD panel only; the remote's INFO key still opens official stream info. Off = Info opens stream info. */
    const val MODERN_INFO_HUD = true
    /** Profile picker: with the built-in background on, official's background link is never loaded (no flash before ours); the saved picture shows at once, black if none; a custom link is used only when the pool is empty. Off = round 52. */
    const val PROFILE_BG_NO_URL_FLASH = true
    /** Profile picker: title block shows logo / title then year · genres (no rank), tight; a darker left side and bottom fade so the profiles always read. Off = round 52 block. */
    const val PROFILE_BG_TEXT_V2 = true
    /** Calendar List: tags (New show, Premiere...) sit on line two before the episode, so every row is two lines; line two scrolls on focus. Off = tag on its own line. */
    const val CALENDAR_TAG_LINE2 = true
    /** Audio, while some formats are switched off (decoded on the TV): a larger PCM output buffer (0.5 to 1 s instead of 0.25 to 0.75 s; passthrough untouched), the lift's state kept through a flush with the same format (no dip after a seek), a 25 ms fade-in after a flush, and an `NuvioCAudio` log line per AudioTrack underrun. "Surround channels" stays the user's choice (TV tests showed no link to the dropouts). Off = round 52. */
    const val DECODED_AUDIO_STEADY = true
    /** Poster glow on every poster in the app, including Roulette shuffle and Library shuffle; inside a Nuvio Collection the collection's own glow setting wins. Off = round 51 places. */
    const val POSTER_GLOW_EVERYWHERE = true
    /** Details: "Trakt" and "Comments" in the comments heading share one baseline. Off = centred. */
    const val TRAKT_COMMENTS_BASELINE = true
    // [fork] round 53b
    /** Modern OSD: the right-hand group pill is as tall as the left pills (32 dp): 28 dp buttons, 2 dp around them, the focused circle inside the pill. Off = 46 dp group pill. */
    const val CLEAN_PILL_HEIGHT_MATCH = true
    // [fork] round 53d
    /** Player HUD (stats on the right): while the controls show it ends above the seek bar, so the Info button that turns it off is never covered. Off = down to 20 dp from the bottom. */
    const val HUD_ABOVE_CONTROLS = true
    // [fork] round 53e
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
    /** HUD: one fixed box (under the clock to just above the seek bar) whether the controls show or not; 14 sp single-column text, tight rows, 520 dp wide. */
    const val HUD_FIXED = true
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

    // ---- round 57 (2026-11-21) ----
    /** Modern OSD More sheet: a Sound section (Night mode, Amplification, Dialogue, Audio delay, Keep for next titles). Left / Right step, OK resets. Off = only in the Audio panel's Sound tab. */
    const val MORE_SOUND = true
    /** Modern Audio panel: tracks only, no Tracks / Sound tabs (keep it with MORE_SOUND, else the Sound settings have no home). Off = round 52 tabs. */
    const val AUDIO_PANEL_NO_TABS = true
    /** Cold start to the profile screen with no Nuvio logo: the profile list (and last active profile) saved on the last run is used from the first frame, so the profile screen draws at once; a plain black cover holds while its background loads, then the intro fades up. The real list replaces the copy as soon as it is read. Off = the still logo while profiles load. */
    const val STARTUP_PROFILES_FIRST = true
    /** Continue Watching / Upcoming landscape cards: the title and the episode name both scroll on focus when cut, taking turns (title first). Off = title only, episode name cut. */
    const val CW_TURN_MARQUEE = true
    /** Details page: back from Sources (Play / Play manually) jumps straight to the saved spot (no animated scroll) and holds Play while it settles; Back on the play options dialog returns to Play. Off = official restore. */
    const val DETAIL_RETURN_FOCUS = true

    // ---- round 57b (2026-11-21) ----
    /** Details page: for 2.5 s after coming back from Sources (or until the first key press), Play / the episode card keeps focus even if a row rebuilds; the play options dialog closing holds Play the same way. Off = one restore attempt. */
    const val DETAIL_RETURN_GUARD = true

    // ---- round 57c (2026-11-21) ----
    /** Details: each episode card always uses the page's current focus requester, and requesters are never dropped. A card kept a stale one after the page rebuilt on a return from Sources, so focus was lost and the cards couldn't be reached. Off = official. */
    const val EPISODE_REQUESTER_LIVE = true
    /** Details: the episode restore lock never makes a card unfocusable once the restore id is cleared (the restored card lost focus to the season tabs in that frame). Off = official lock. */
    const val EPISODE_LOCK_RACE = true
    /** Details: back from Sources opened from the Play / Resume pill returns to that pill (and keeps the season you were on) instead of jumping to the played episode. Off = official episode return. */
    const val DETAIL_HERO_RETURN = true

    // ---- round 57d (2026-11-21) ----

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
    /** Details over a background trailer: logo, tagline, buttons, facts, ratings, synopsis and quality line all at one level (60% since round 62) (synopsis drops its own grey while the trailer plays); a focused button is back at 100%. Off = text dims to 85%, buttons stay full. */
    const val TRAILER_BLOCK_DIM = true // round 62: level 60%
    /** Details production / network chips without a logo: the name on two lines at 13 sp, and a name still cut scrolls on focus. Off = one line, ellipsis. */
    const val COMPANY_CHIP_TWO_LINES = true
    /** Details opening: a placeholder in the Nuvio C hero shape, the page fades in over it (180 ms), rows below the hero join one frame later. Fresh opens only (not returns). Off = official placeholder and hard swap. */
    const val DETAIL_OPEN_SMOOTH = true
    /** Details opening: More like this, comments, collection, episode ratings and the trailer link wait 1.2 s (or until the page scrolls). Off = all start at once. */
    const val DETAIL_DEFER_LOADS = true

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
    /** Details quality line: runtime as 1 hr 49 min / 24 min (was 1h 49m / 24m); more room around the dot between year and runtime and between badges (6 dp); Dolby Vision and Atmos in an outlined box the size of the other badges. Off = round 62 line. */
    const val QUALITY_LINE_V63 = true

    // ---- Round 64 (2026-11-23) ----
    /** Details rows: More like this and episode Ratings leave the tabs and become rows of their own (More like this under Creator and Cast), the Trailers tab is gone, and every row header has one look (22 sp title, 20 dp above). With only Creator and Cast left, there is no tab bar. Off = official tabs. */
    const val DETAIL_ROWS_V64 = true

    // ---- Round 64b (2026-11-23) ----
    /** Passthrough switches: with a format switched off, only that format is decoded on the TV (by FFmpeg); formats still switched on pass through as before. Round 51 put FFmpeg in front of every track, so DD+ Atmos was decoded too. Off = round 51. */
    const val PASSTHROUGH_KEEP_OTHERS = true

    // ---- Round 64c (2026-11-23) ----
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
    /** Every ratings line (Home hero, Featured, Roulette, OSD About, loading screen, post-play, IMDb-only lines) uses the details hero's round 62 look: 16 dp square marks, IMDb 26 x 13 dp, even-width digits, TMDB whole, 16 dp gaps. The 2.5 s empty-space hold stays on the details page only. Off = old sizes outside details. */
    const val RATINGS_LINE_EVERYWHERE = true
    /** Series details: the Ratings row is gone; a round "Ratings graph" hero button (after Rate) opens a full-screen season x episode grid with season averages, IMDb / Mine, watched and next-episode marks. Episode ratings load when it opens, not while details open. Off = round 64c Ratings row. */
    const val SERIES_GRAPH = true
    /** Profile screen background: the picture at ~85% width, full height, right-aligned (small side crop), blending into the page only on its left (long eased fade); no top / bottom fades or vignette (round 65b). Off = full-screen crop with the left-third wash. */
    const val PROFILE_BG_WHOLE = true
    /** Expanded synopsis: the title's logo (same request as the details page, details logo height) in place of the title text; the name when there is no logo. Off = title text. */
    const val SYNOPSIS_LOGO = true

    // ---- Round 66 ----
    /** Modern subtitle panel: official beta.4's format tag (SRT / ASS / VTT...) at the end of each row's second line, after the language and the SDH / Forced / CC tag. Off = no format tag. */
    const val SUB_FORMAT_TAG = true
    /** Details left darkening uses official's proportions (78% wide, official stops), drawn uncut; the "scrolled past the hero" check (left darkening fade-out and the trailer's Pause on scroll) looks at how much of the hero is still on screen (under 45% = past), not at row indices, so removed or added rows can't shift it. Off = round 65 (86% fade cut at 78%, index check). */
    const val DETAIL_SCRIM_V66 = true
    /** Profile screen background: a profile with no picture uses the page's own colour with a soft tint (no grey), inside the same right-aligned box, so switching profiles never changes the box; focusing Add Profile keeps the last picture; old and new pictures crossfade at one size; the startup splash draws the picture in that same box with the same left fade and shade, so the hand-over shows no change. Off = round 65b. */
    const val PROFILE_BG_V66 = true
    /** Background trailer layer: a new trailer (another details page opened from More like this, a filmography, etc.) gets a fresh player view keyed on its link; the old view lets go of the shared player before the new one takes it, so the new page always gets picture and its own first-frame signal (no black screen with sound). The Home-to-details hand-over (same link) is unchanged. Off = one view reused across links. */
    const val TRAILER_HANDOVER_V66 = true
    /** Modern subtitles panel: a "Sync to audio now" row under the tracks while an add-on subtitle is on, running official's audio-based sync for that subtitle on this episode only, with official's progress / result line under it, or the reason it can't run (setting off, mpv with audio sampling off). Official automatic sync unchanged. Off = no row. */
    const val SYNC_AUDIO_NOW = true
    /** Settings > Subtitles: official beta.4's "Customize ASS/SSA styling" switch beside the other subtitle options (the Modern subtitles panel has no style list, so it was only reachable from the Default style's panel). Off = panel only. */
    const val SUB_ASS_IN_SETTINGS = true

    // ---- Round 66b ----
    /** Background trailers load paused when the page has asked for paused (Pause on scroll with focus at Cast or lower, a covering page): they never start with sound low on the page; they play once you're back at the top. Off = loading always starts playback. */
    const val TRAILER_LOAD_PAUSED = true
    /** Calendar settings (bells, hidden titles, followed services, days shown) sync with the profile's other settings on the Nuvio account, so other devices get them; the time zone override stays on each device. Off = Calendar settings stay on the TV. */
    const val CALENDAR_SYNC = true

    // ---- Round 66c ----
    /** Modern player More panel: "Sync subtitles to audio now" entry while an add-on subtitle is on (same action as the subtitles panel row). Off = subtitles panel only. */
    const val SYNC_AUDIO_IN_MORE = true

    // ---- Round 66d ----

    // ---- Round 66e ----
    /** Carousel to Continue watching, same look: the Continue watching picture fades with its alpha applied per draw (no full-screen copy per frame), the carousel stays built (hidden) for 20 s after moving into the rows so Up has nothing to rebuild, and the move up starts on the first frame. Off = round 66c behaviour. */
    const val CW_TRANSITION_V66E = true

    // ---- Round 67 ----
    /** Details episode cards show their ratings from the start (since round 65 they only loaded when the Series graph opened): loaded behind the opening gate (1.2 s, or at once on scroll) in its own slot after the others, fetched and parsed off the main thread, delivered in a small leaf state that only the episodes row reads (no page state update, the hero doesn't recompose); the rating sits on the length line, so cards keep their height; the graph reuses the result. Off = ratings load when the graph opens. */
    const val EPISODE_RATINGS_EARLY = true
    /** Add-ons page Service health: a "Service health" card after Refresh add-ons (summary line, five dots) opening a summary page (Check again, Status sources, counters, three columns); each add-on card ends its second line with dot, state and detail (space held from the first frame). Checks only when the page opens and on Check again: the TV GETs each enabled add-on's own manifest (3 at a time, 6 s), up to 4 status sources you add (IbbyLabs, Gatus, Uptime Kuma, Better Stack, Statuspage, Instatus; same host only; per profile, synced) are read once per run and matched by hostname, and TorBox's account (plan, days left) and status page. Separate locked-down HTTP client, https only, 2 MB cap, no redirects off the host; the TorBox key only ever goes to api.torbox.app; addresses shown as hostnames only. Off = no card, no checks. */
    const val ADDON_HEALTH = true

    // ---- Round 67b ----

    // ---- Round 68 ----
    /** Service Health copy and look (needs ADDON_HEALTH): capitalised titles and buttons, Add-ons row with an outline shield icon and no dots, "Checked 2 minutes ago" texts, an "Uptime Tracker" header with no tracker or source names, each row's host (never a path) under its name in 12 sp with the dot on the name line, columns down to the bottom margin. Off = round 67b copy and look. */
    const val HEALTH_V68 = true
    /** Calendar List view: no bell / tick slot on rows (watched rows stay at 60%), Right from a row goes to the side card's buttons; side card with a 170 dp picture, no rating on the meta line, synopsis up to 6 / 9 lines, even 6 dp line gaps, scrolls for long content. Off = round 67 layout. */
    const val CALENDAR_V68 = true

    // ---- Round 69 ----
    /** Pause screen ("idle" screen) appears 8 s after a manual pause (was official's 5 s). Off = 5 s. */
    const val PAUSE_IDLE_8S = true
    /** No pause screen while the stream info HUD is on screen (it would cover the HUD); it appears once the HUD is turned off and the pause lasts. Off = pause screen over the HUD. */
    const val PAUSE_IDLE_NOT_OVER_HUD = true
    /** Profile screen: the round 67 shade is drawn over Catalog, Custom and no-picture backgrounds too (it was only drawn over the built-in TMDB picture, so the box's left edge showed as a hard line at 14.6% of the width). Splash already used the shade. Off = trending only. */
    const val PROFILE_SHADE_ALL = true
    /** Start-up profile screen has no Add Profile button (Settings › Profiles keeps it; shown anyway if there are no profiles). Off = shown at start-up. */
    const val PROFILE_NO_ADD_START = true
    /** Modern Home hero: no status word (Released / Ended / Continuing…) beside the age rating. Off = shown. */
    const val HERO_NO_STATUS = true
    /** Details: the facts line under the buttons (age rating • genres • seasons) and its top gap are skipped when there is nothing to show (brand-new titles), like the ratings row. Off = an empty 22 dp line. */
    const val DETAIL_EMPTY_FACTS = true
    /** Clearlogo top-left (the OSD's box and place, over the OSD top shade) while the seek overlay shows during fast-forward / rewind with the controls hidden; fades with it; reuses the cached logo. Off = no logo while seeking. */
    const val SEEK_LOGO = true
    /** Seek bar (needs SEEK_BAR_STYLE): 4 dp focused and unfocused with 4 dp reserved, same track colour; focus shows only as the knob. Off = 4 / 6 dp with 6 dp reserved. */
    const val SEEK_BAR_FLAT = true
    /** Focus returns (needs DETAIL_RETURN_GUARD for the hold): closing playback lands on the episode card (restore retried every frame for up to 3 s instead of 24 frames; the return guard armed once the card has focus, not at resume; the stopped player's late release waits until the restore lands or 1.5 s); Back from a filmography lands on that person (the cast row scrolled to them first, same retry and guard; gone from the list = first cast card). Off = round 68 restores. */
    const val FOCUS_RETURN_V69 = true
    /** Sidebar style "Fade" (board 14c, design A): Settings › Layout "Sidebar style" = Classic / Modern / Fade (official's Modern switch plus one fork value, synced per profile). Closed = nothing on screen; open = a dark dithered fade from the left (page colour 94% / 88% / 62% / 25% / clear at 0 / 18 / 30 / 40 / 48% of the width), no blur, no box; one centred cluster (profile, pages, Settings 18 dp lower), rows 40 dp, icon 22 dp, 14 sp SemiBold, 160 dp wide, 30 dp in; unfocused names 62% white with a soft shadow, the focused one dark on one shared white pill moved by translationY (spring; snaps on key repeat); open 200 ms with items staggered 15 ms, close 120 ms items then the layer 150 ms 40 ms later; graphicsLayer alpha / translation only, built once and kept while hidden; perfetto slices "NuvioC sidebar open" / "close". Keys and focus are Modern's. Off = two styles (Modern switch). */
    const val SIDEBAR_FADE = true
    /** Modern player panels (boards 10, P1-P10, Modern style only): one floating card for every panel, 20 dp from the edges, 18 dp corners, rgba(14,15,19,.78), 1 dp 10% white edge, no blur, no full-screen dark layer (More had 35%, the others 45%); 298 dp (Subtitles, Audio, More, Chapters, Watch Party) or 400 dp (Sources, Episodes, Details); long lists full height, More and Watch Party content height from the bottom; Subtitle delay in the same card, centred; each card its own layer. Only the outer card changes: lists, tabs, rows and every focus modifier inside keep their code. Details gets a Crew tab (0 About, 1 Cast, 2 Crew; crew leaves the Cast tab). Off = round 68 panels. */
    const val OSD_PANELS_V69 = true
    /** Details "Comments" row (boards 8a, 8b): Trakt comments, IMDb user reviews (IMDb's GraphQL, by helpfulness, 25 a page) and TMDB reviews (20 a page, films and shows); tabs All / Trakt / IMDb / TMDB with each source's full count only for sources that answered (one source = no tabs, its mark by the title; none = no row), then a Most liked / Newest pill; paging per source, no caps (next page within 5 cards of the end); All = turns between sources (Most liked) or one list by date (Newest); cards with source mark, bold likes, IMDb title, rating chip, blurred spoilers with an amber chip; Down from the row above lands on the selected tab, Down from tabs to that tab's last card, Up from a card to the selected tab. Works without Trakt (the official Trakt-only loader stays idle). Off = official Trakt comments. */
    const val COMMENTS_V69 = true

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
    /** "Sync subtitles to audio": acts on the subtitle actually on screen (AutoSync's re-timed copy included); an already synced subtitle shows "Subtitles already synced" first and a press while it shows forces the audio sync; results in the message spot; More row "Sync subtitles to audio" with "Unavailable" when it can't run. Off = round 66c button. */
    const val SYNC_AUDIO_V70 = true
    /** Remember the subtitle sync across resumes (ExoPlayer sidecar subtitles): the final cue timing saved per profile, title / episode, subtitle and file (name + size); same file and subtitle on resume = applied at once, no AutoSync run; a different file syncs fresh; a manual delay change or a Sync-to-audio press replaces the saved result. Never touches decoder selection. Off = AutoSync on every resume. */
    const val SYNC_REMEMBER = true
    /** Seek bar block: the chapter / time on the right sit on the bottom of the left block (text baseline on the block's bottom), 8 dp above the bar on both sides (was 12), badges 6 dp under the title (was 8); the subtitle lift uses the real top of the whole block (the right-hand time / chapter included); the 4K filled badge follows HDR dim. Off = round 69. */
    const val OSD_BLOCK_V70 = true
    /** Post-play recommendation: synopsis 15 sp, about 560 dp wide (was 52% of the screen), four lines before "more"; the expanded synopsis uses the details page's synopsis screen with the title's logo. Off = round 69. */
    const val POSTPLAY_V70 = true
    /** Production / network cards: all white; plain names bold near-black (were #B3B3B3); mostly white logos (luminance checked once loaded, cached per logo) drawn tinted near-black. Off = round 64 cards. */
    const val COMPANY_CARDS_V70 = true
    /** Back from a filmography: official behaviour again (the person part of FOCUS_RETURN_V69 off; the episode part stays). Off = round 69 person restore. */
    const val FILMO_FOCUS_OFFICIAL = true
    /** Modern hero on Home shows the original language whenever the hero's TMDB extra info has it (no new request), like Collections. Off = Collections only. */
    const val HERO_LANGUAGE_SAME = true
    /** Modern hero: no dot after the age rating. Off = dot. */
    const val HERO_NO_AGE_DOT = true
    /** Settings › Profiles › Manage profiles in the start-up look: left column, top-anchored, same picture and shade, clock, title "Manage profiles", pencil on the focused circle (OK opens today's edit screen), Add profile as the last circle. Off = old layout. */
    const val MANAGE_PROFILES_V70 = true
    /** Calendar Month view day cells (board 7): up to three small posters (26 x 39 dp) fanned from the bottom right, "+N" for the rest, never touching the date; shrinking to fit, then two, then one with "+N"; decoded at their size. Day number, arrows, day panel, focus and scroll unchanged. Off = backdrop mosaic. */
    const val CALENDAR_MONTH_POSTERS = true

    // ---- Round 71 ----
    /** Search from upstream PR #4981 (Search part only, our own code since round 72; Modern and Default since SEARCH_TWO_LAYOUTS): Modern / Classic / Grid results (hero scene, trailer, enrichment, row memory) and Settings > Layout "Search layout" (Follow Home layout by default). Discover keeps today's code. Off = the Search layout section is hidden and Search follows Home's layout. */
    const val SEARCH_PR4981 = true
    /** Skip Intro is hidden while any player panel is open (it comes back when the panel closes, if the intro still runs). Off = it can show over a panel. */
    const val SKIP_INTRO_PANEL_HIDE = true
    /** Sources panel cards use official's content again (badges on top, Playing pill, description, add-on logo); only the container follows the panels. Off = round 70 tiles. */
    const val SOURCES_OFFICIAL_CARD = true
    /** Watch Party panel 420 dp wide, 13 sp rows. Off = round 70. */
    const val PARTY_WIDE = true
    /** Reviews: official TMDB logo; Down lands on the open tab; Up from Information lands on the last card; empty episode reviews get a focusable card. Off = round 70. */
    const val REVIEWS_V71 = true
    /** Focus back on the episode card after playback: keeps asking until the card has focus, Play can't take it meanwhile. Off = round 70. */
    const val EPISODE_FOCUS_V71 = true
    /** Calendar Month view day cells like upstream PR #4945: up to 3 posters 16 x 24 dp at the bottom left, 11 dp apart, "+N" as text after them. Off = round 70 stack. */
    const val CALENDAR_MONTH_PR4945 = true

    // ---- Round 72 ----
    /** Modern panel widths: Episodes 460 dp, Chapters 400 dp, Watch Party 380 dp; Stream info box 400 dp. Off = round 71 widths. */
    const val PANEL_WIDTHS_72 = true
    /** Search layouts: Modern (PR #4981, now our own code) and Default (search as before round 70) only; a saved Classic / Grid reads as Default. Off = Modern / Classic / Grid. */
    const val SEARCH_TWO_LAYOUTS = true

    // ---- Round 73 ----
    /** Sidebar style Modern is official's Modern sidebar again: no Compact rail and none of the fork's Modern tweaks (slim, dim, smooth close / page timing, Up to profile, held Left stops). Fade and Classic unchanged. Off = Compact rail. */
    const val SIDEBAR_MODERN_OFFICIAL = true

    // ---- Round 74 ----
    /** Details episodes row: official beta.5's row (seasons slide in, Left / Right past the row's end changes season, season tabs and episodes scroll into view together, Up from an off-screen row brings the hero back) with the fork's focus-return guards. Off = round 73 row (one list item per season). */
    const val EPISODE_ROW_V74 = true
    /** Modern Episodes panel: official's panel (full height, 520 dp, flush right, official header, season pills and cards) on the fork's see-through card. Off = round 73 tile panel. */
    const val EPISODES_PANEL_OFFICIAL_74 = true
    /** Modern Subtitles panel: language-first rows under Built in / Add-ons headings (tag and format chips, source / release line), and the auto sync status as a footer inside the card. Off = round 73 rows, status at the screen corner. */
    const val SUB_ROWS_74 = true
    /** Modern Details panel: opening it hides the controls like the other panels (they come back with focus on the button when it closes); the person view keeps See more / See less and Known For inside the frame. Off = round 73. */
    const val OSD_DETAILS_74 = true
    /** Modern controls: More gets its own round backing after the right icon pill. Off = More inside the pill. */
    const val CLEAN_MORE_CIRCLE_74 = true

    // ---- Round 75 ----
    /** Modern OSD: the focused button's white circle fills the group pill's and More's full 36 dp height (no grey ring). Pill, buttons and icons unchanged. Off = 32 dp circle inside the pill. */
    const val PILL_FOCUS_FLUSH_75 = true
    /** Details episodes row: every row (also the one sliding out on a season change) works on its own season's focus requesters, so the outgoing row no longer wipes the incoming season's (Down from the season tabs got stuck). Off = round 74. */
    const val EPISODE_REQUESTERS_PER_ROW_75 = true
    /** Modern Subtitles panel: BUILT IN sits inside its first row like ADD-ONS (same small gap under both headings); built-in rows read "Track 2" without "from the file". Off = round 74. */
    const val SUB_HEADINGS_75 = true

    // ---- Round 76 ----
    /** Player: about 1 min into smooth playback the next episode's sources are searched once and kept for the whole episode; the stream Next would pick (same release group / next file first) is unlocked ahead (debrid resolver, re-warmed every 12 min; add-on links with a 1-byte request), a list older than 30 min is searched again in the last 3 min, and Next / auto-play / the episode list use the kept list instead of searching. Off = official (search when Next is pressed, or official's preload just before the card). */
    const val NEXT_EARLY_76 = true
    /** Modern OSD: Details panel tabs take official's tab look (focus = solid accent, selected = white); Sources / episode add-on chips show the selected chip white without the grey outline, so it no longer looks focused; Episodes panel playing / watched marks in the accent. Off = round 74 look. */
    const val OSD_ACCENT_TABS_76 = true
    /** Settings > Layout > Home: Fullscreen Hero Backdrop shows once (the per-layout block draws it; the extra copy is skipped). Off = shown twice. */
    const val HERO_BACKDROP_ONCE_76 = true
    /** Player parental guide (shown as playback starts): severity in colour, mild yellow, moderate orange, severe red. Off = official grey. */
    const val PARENTAL_COLOURS_76 = true

    // ---- Round 77 ----
    /** Modern Home, Modern Search and the Roulette result: a one-line "Starring" + three TMDB cast names under the synopsis (12 sp, cut neatly). Only with TMDB enrichment; without it nothing is drawn or reserved. The synopsis keeps its 4 lines; the room comes out of the logo. Off = no line. */
    const val STARRING_77 = true
    /** Modern Home / Search hero logo: when the text leaves free height above it, the logo grows into it (up to 120 dp tall, 320 dp wide, at most 1.4x), still 24 dp from the top; it is decoded larger so it stays sharp. Off = round 59 area box only. */
    const val LOGO_GROW_77 = true
    /** Details More like this from Trakt: under 8 titles from Trakt and the row is topped up from TMDB recommendations (Trakt's first, in order, no repeats by IMDb / TMDB id, up to 20); header source reads "Trakt · TMDB". Off = Trakt only. */
    const val RELATED_TOPUP_77 = true
    /** Stream list and player Sources: the release you last played for this title is marked "Last played" (same episode / film) or "Same release" (same release group on another episode) in the accent colour, and focus starts on it when you pick by hand. Per profile, on this TV. Off = no mark. */
    const val STREAM_LAST_USED_77 = true

    // ---- Round 78 ----
    /** Calendar month view: official beta.6 motion. The focused day grows 6% with the focus ring, the month slides and fades on a change (direction of travel), and the selected day keeps a soft accent outline while focus is in the day panel. Off = no motion. */
    const val MONTH_MOTION_78 = true
    /** Calendar art fallbacks: a title card in the accent colour (kind and year on top, the name big at the bottom) wherever a Calendar picture is missing (side card, day panel, month cells, list rows, Upcoming, pop-up rows); a poster that is the only picture shows whole over a blurred copy of itself instead of a zoomed crop; no-logo stays the name. Titles still missing art are re-read once a day. Off = round 33 hued card where it existed, blank elsewhere. */
    const val ART_FALLBACK_78 = true
    /** Modern OSD Chapters panel: our card, frame, rows and accent focus, with official's row content (number slot with a play mark on the current chapter, its title in the accent colour, start time, bar plus "N left"). Off = round 70 rows. */
    const val CHAPTERS_OFFICIAL_78 = true
    /** Premieres in Continue Watching (official beta.6 setting "Show Premieres in Continue Watching", on by default): episode 1 of a new show you follow, once out, joins Continue Watching, read from our Calendar data. Off = the setting is hidden and nothing is added. */
    const val PREMIERES_CW_78 = true

    // ---- Round 79 ----
    /** Last played / Same release: the stream that starts playing is remembered at player start, whatever started it (auto-play, Play, Continue Watching, Next, a hand pick), and the player's Sources panel knows its title from the first frame. Round 77 saved only hand picks and in-player switches. Off = round 77. */
    const val LAST_PLAYED_START_79 = true
    /** Modern OSD Episodes panel (official size, round 74): the shared small capitals EPISODES heading and no Close button (Back closes), like the other panels. Off = official's big "Episodes" title and Close button. */
    const val EPISODES_HEADING_79 = true
    /** Modern Home: a catalog reload (add-on refresh) keeps each title's TMDB cast names, so the hero's Starring line stays. Before, the reload dropped them and TMDB was never asked again for that title. Off = round 77. */
    const val HOME_CAST_KEEP_79 = true

    // ---- Round 80 ----
    /** Modern Home with the Featured carousel on: the rows' hero shows the Starring line too (round 77 left it out of the whole Featured layout, so Home never showed it). The carousel itself stays without Starring (round 66b). Off = round 77. */
    const val STARRING_FEATURED_ROWS_80 = true
    /** Collections (Modern folder page): titles keep their TMDB cast names, so the hero shows the Starring line like Modern Home. Off = no Starring in Collections. */
    const val STARRING_COLLECTIONS_80 = true
    /** Modern Home / Collections hero: 8 dp under the hero text instead of 16 dp, so the logo (which grows into free height, 24 dp top clearance kept) gets 8 dp more. Off = 16 dp. */
    const val HERO_GAP_TIGHT_80 = true
    /** Stream list and player Sources: "Last played" / "Same release" as a filled accent pill (history icon, dark text) in the card's bottom-right corner (option B, moved to the bottom by the owner); the card text keeps 132 dp clear on the right so nothing runs under it. Off = round 77 accent text after the name. */
    const val STREAM_MARK_TAB_80 = true

    // ---- Round 81 ----
    /** Modern Home / Collections: a loading row's blank placeholder card no longer puts "Movie" / "Series" in the hero (it flashed above the row title while a collection loaded). Off = the type word shows. */
    const val PLACEHOLDER_HERO_BLANK_81 = true
    /** Player parental guide: the bar takes the worst severity's colour (red / orange / yellow) instead of the accent. Needs PARENTAL_COLOURS_76. Off = accent bar. */
    const val PARENTAL_BAR_WORST_81 = true

    // ---- Round 82 ----
    /** Player parental guide: on HDR / Dolby Vision videos it waits 5 s after playback starts, so the TV's own HDR / Dolby Vision badge (top-left on TCL, top-right on Samsung) has gone; the top-left OSD logo also waits while the guide is pending. SDR unchanged. Off = guide at once. */
    const val PARENTAL_HDR_WAIT_82 = true
    /** Modern Subtitles panel: the card also makes room for the sync status line (within its 280 dp maximum), and a status that still doesn't fit wraps to a second line instead of being cut. Off = width from subtitle names only, one line. */
    const val SYNC_FOOTER_FIT_82 = true

    // ---- Round 83 ----
    /** Player seek bar knob 11 dp (5.5 dp radius) instead of 14 dp; bar, reserved height, colours and HDR dim unchanged, so nothing above it moves. Modern and Default. Off = 14 dp knob. */
    const val SEEK_KNOB_83 = true

    // ---- Round 84 ----
    /** Sidebar "Activity" page after Library: what was watched and when, newest first, grouped by day, Calendar's List look (62 / 38 list and side card), episode stills, per profile. Off = no page. */
    const val ACTIVITY = true
    /** Library: the Watched list leaves the list picker for every source (Trakt, MDBList, Simkl's Completed, Nuvio Sync); watch history itself is untouched. Off = Watched lists back. */
    const val LIBRARY_NO_WATCHED = true

    // ---- Round 84b (owner feedback on Activity, 2026-12-14) ----

    // ---- Round 84c (owner feedback on Activity smoothness, 2026-12-14) ----

    // ---- Laurels (details hero, 2026-12-16, plan claude/laurels-build-plan.md) ----
    /** Details action row: watched shows a navy button with the eye in the theme accent (accent fill only on focus); rated keeps its accent star. Off = white-filled watched button. */
    const val STATE_ACCENT_ICON = true
    /** Details action row: no bell on films released more than 120 days ago (kept for shows, upcoming and recent films, unknown dates, or when it's on); the row closes up. Off = bell on every film. */
    const val BELL_HIDE_RELEASED = true
    /** Collections: posters from TMDB sources (ids like "tmdb:603") get their watched tick by looking up the title's IMDb id (the watch history is kept by IMDb id); series test ignores case like Home. Off = TMDB-sourced posters never show the tick. */
    const val COLLECTION_WATCHED_TMDB = true

    // ---- Laurels b (owner feedback 2026-12-16) ----

    // ---- Beta.7 merge (official 1.2.0-beta.7, owner's picks 2026-12-16, summary in docs/FORK_CHANGES.md) ----
    /** Modern Home: rows fade out as they scroll up under the hero (official beta.7, which has no setting). Off = rows stay solid, as in beta.6. */
    const val MODERN_ROWS_FADE_B7 = true
    /** Details hero with "Hide logo during trailer" on: official's slide-away (logo and buttons slide down and fade while the trailer plays, snap back after). The setting off keeps our dimmed, still-usable hero. Off = our logo fade with the setting on too. */
    const val HERO_SLIDE_B7 = true
    /** Player: official's subtitle Sync panel (CC button / OK on the ticked subtitle) drawn in our Modern panel look; our "Sync to audio now" row retires. Off = official's panel look. */
    const val SYNC_PANEL_B7 = true
    /** Player: holding OK on the CC pill turns subtitles off / back on (official beta.7), on Default and Modern controls. Off = hold does nothing. */
    const val CC_HOLD_B7 = true

    // ---- Round 85: Explore (replaces Roulette; plan claude/explore-build-plan.md, canvas "Nuvio C: Explore") ----
    /** Explore page in Roulette's sidebar slot: filters on the start screen, Shuffle (random within the filters) or See all. Off = no Explore (Roulette doesn't come back). */
    const val EXPLORE = true

    // ---- Round 86: Explore polish on official beta.8 (canvas "Nuvio C: Explore", P1 to P9; owner approved 2026-12-17) ----
    /** Explore replaces official Discover: Discover is off everywhere (no Search Discover mode, no sidebar item) and its Settings row is hidden. Off = official Discover as before. */
    const val EXPLORE_REPLACES_DISCOVER = true
    /** Explore's own icon (filter with a sparkle) in the sidebar and Settings, not Discover's compass. Off = compass. */
    const val EXPLORE_ICON = true

    // ---- Round 86b: owner feedback on round 86 (2026-12-17, no mockup asked) ----
    /** Explore from the sidebar starts fresh: start screen and every filter back to Any (owner's pick); Back from details still keeps the result / grid. Off = filters kept between visits. */
    const val EXPLORE_FRESH_VISIT = true

    // ---- Round 87: owner asks 2026-12-17 (no mockup asked; pushed without a build) ----
    /** Sidebar Home from deep in the rows (Featured): the rows settle on the first card before the carousel returns (waits for real focus, up to 0.9 s, not a fixed 120 ms), a late focus grab by the rows goes back to the carousel, and the rows list is held at the top while the carousel is up, so Continue Watching is never clipped in the peek. Off = round 14 / 15 behaviour. */
    const val HOME_TOP_SETTLE = true
    /** Episode shuffle: one random episode per show, kept until it is played or changed (no new pick on every Home visit); Home's card and the details Play button show the same episode. The details Shuffle button, while shuffle is on, opens the selector on that episode with Shuffle again (changes it everywhere) and Stop shuffle. Off = official (new pick per visit, button stops shuffle). */
    const val SHUFFLE_KEEP_PICK = true

    // ---- Round 87b: owner's pick on canvas "Nuvio C: Shuffle selector" (option B, 2026-12-17) ----
    /** Shuffle selector: Play pill, then round Shuffle again / Stop shuffle buttons whose name shows above them on focus (nothing squeezed); show name glides instead of "…"; episode title (3 lines) and synopsis (4 lines on the TV) scroll slowly when longer, never "…". Off = round 87 text buttons in one row. */
    const val SHUFFLE_PREVIEW_ROUND = true

    // ---- Round 88: owner's pick C2 on canvas "Nuvio C: Carousel C2 and parental guide" (2026-12-17; pushed without a build) ----

    // ---- Round 89: owner's picks (A for all) on canvas "Nuvio C: Round 89" (2026-12-17; pushed without a build) ----
    /** Watch party pill at the top: panel fill and border, 24 dp avatars, "Watch party", a dot (green: all in sync, amber: news) and one status line that swaps in place. Off = official pill. */
    const val PARTY_PILL_89 = true

    // ---- Round 90: owner's picks L1 and W2 on canvas "Nuvio C: Carousel C2 and parental guide" (2026-12-18) ----
    /** Profile screen weather (W2): temperature and condition on the "Choose a profile" row, right edge on the clock's text, fading in with the clock; Open-Meteo, no key; city from the Calendar time zone or Settings > Appearance > Profile Background > Weather city; cached 30 min. Who's watching only. Off = no weather. */
    const val PROFILE_WEATHER_90 = true
    /** Profile screen background title block ends on the clock pill's edge (28 dp from the right) instead of 40 dp. Off = 40 dp. */
    const val PROFILE_TITLE_EDGE_90 = true

    // ---- Round 91: owner's asks (2026-12-18) ----

    // ---- Round 93: owner's ask (2026-12-18) ----

    // ---- Round 94: owner's asks (2026-12-18, canvas "Nuvio C: Explore", R94) ----

    // ---- Round 95: owner's asks (2026-12-18, canvas "Nuvio C: Library panel", B2 with C's tabs, L1) ----
    /** Add-to-lists panel (details +, Home and poster long-press): source tabs as pills on top, your Library source first with an accent dot and its tick count; the chosen source's lists in one column with round ticks, scrolling in their own box past five lists ("N more lists below") so tabs and Save stay put; "In N lists" under the title; focus opens on the first list, Up reaches the tabs; ring focus, nothing grows or clips. Off = official two-column panel. */
    const val LIST_PICKER_95 = true
    /** Library page: one title line ("Library  MDBList · Watchlist", Saved / Cloud pills on the right) and one slim bar (List pill, Type / Sort / Genre / Year / Watched pills, round Random / Sync / Manage lists buttons that show their name on focus) in place of the six dropdowns and the buttons row, so posters start higher. Focus on the bar scrolls back to the top; Down from the bar lands on the first poster; held keys stop at the bar's ends and the grid's edges (no jump to the sidebar or a wrap to the next row). Off = official header, dropdowns and buttons. */
    const val LIBRARY_SLIM_95 = true

    // ---- Round 97: owner's asks (2026-12-18, canvases "Nuvio C: Explore" F1 and "Nuvio C: Library panel" Q2) ----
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

    // ---- Round 100: owner's ask (2026-12-18): obscure titles with few votes and inflated TMDB scores in Explore ----

    // ---- Round 101: owner's ask (2026-12-18, canvas "Nuvio C: Prism sidebar"): a 4th sidebar style ----
    /** Prism sidebar (Settings > Layout > Sidebar style): the proposed official Modern sidebar rework (issue #5304) ported whole: one glass surface morphs between the page pill and the menu, the focused item fills with the accent, the profile header opens an in-sidebar picker (PIN prompt, Add Profile), see-through grey or optional GPU blur (:sidebar-renderer), no header clock, sidebar pages switch without a transition. Classic, Modern and Fade unchanged. Off = Prism hidden from the style list. */
    const val SIDEBAR_PRISM = true

    // ---- Round 102: owner's asks (2026-12-19, canvas "Nuvio C: Prism sidebar", Round 102 option C) ----

    // ---- Round 103: owner's report (2026-12-19): Activity froze (ANR) on a Nuvio-Sync-only profile ----

    // ---- Round 105: owner's asks (2026-12-22, canvas "Nuvio C: Round 105"), built with the official 1.2.0-beta.9 merge ----
    /** Switching profile from the sidebar: the cover fades in, the switch happens behind it, Home fades out of it; no spinner. Off = round 101 spinner. */
    const val PRISM_SWITCH_SMOOTH_105 = true
    /** Sidebar styles: official's Modern is no longer offered and Prism takes its name; anyone on the old Modern gets the new one. Off = Classic, Modern, Fade and Prism. */
    const val SIDEBAR_MODERN_IS_PRISM_105 = true
    /** Details: after a cast page (or any page over it) the Information and Reviews sections load again and scrolling is always handed back. Off = official + round 72 behaviour. */
    const val DETAIL_SCROLL_RELEASE_105 = true
    /** Library: 6 larger posters across, the focused title with its year on one line, the count on the title's baseline. Off = round 97 grid. */
    const val LIBRARY_TITLE_105 = true
    /** One side margin for Library, Collections, cast pages, Explore and Search. Off = each page's own. */
    const val PAGE_MARGIN_105 = true
    /** Search: the top results show as soon as they arrive, and focus goes to them without waiting for every add-on. Off = beta.9 / round 72 order. */
    const val SEARCH_FAST_105 = true
    /** Details buttons: bell, library and shuffle, when on, look like Watched does (dark button, accent icon). Off = white / accent fills. */
    const val STATE_LOOK_105 = true
    /** A background trailer opens full screen after the chosen time with focus on Play and no button pressed (Off / 10 / 20 / 30 s, 20 by default, per profile); any button brings the page back. Same sound setting as the background trailer. Off = never, and no setting. */
    const val TRAILER_IDLE_FULL_105 = true
    /** Default subtitle source, Built-in or Add-on (per profile, synced): with Add-on, the built-in subtitle shows until the add-on one is ready. Never replaces your own choice. Off = built-in first, no setting. */
    const val SUB_SOURCE_105 = true
    /** Subtitle settings in four groups (Choosing, Sync, Look, Advanced) with one Sound descriptions choice for the two SDH switches. Off = official's order. */
    const val SUB_SETTINGS_105 = true
    /** Content warnings: 10 s, larger, on a soft corner shade; drawn from one clock with nothing redrawn while they hold; opening the controls fades them at once. Off = official 5 s, no shade. */
    const val PARENTAL_GUIDE_105 = true

    // ---- Round 106: owner's asks (2026-12-23, canvas "Nuvio C: Round 106") ----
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
    /** Loading screen: one left column (logo, facts, synopsis, file name) in small quiet text; only the logo moves, a slow fade. Off = centred logo with the band below. */
    const val LOADING_LEFT_106 = true
    /** Default add-on subtitle: starts on the first match in your first language, and the built-in subtitle stays on screen until the add-on one is loaded and synced. Off = waits for every add-on, with a gap at the swap. */
    const val SUB_HOLD_106 = true
    /** Home rows: a "Focus movement" setting, Fixed (the row slides under the focus, default) or Gliding (the focus moves to the next poster, the row only at the edge); per profile, synced. Off = Fixed, no setting. */
    const val FOCUS_GLIDE_106 = true
    /** Home: watched marks are worked out off the main thread, and only rows that changed are replaced. Off = on the main thread. */
    const val WATCHED_OFF_MAIN_106 = true
    /** Home: rows that arrive while the page is still filling are shown in batches. Off = a redraw per catalogue. */
    const val HOME_BATCH_106 = true
    /** Home: an add-on change during playback reloads the rows after you leave the player. Off = at once, behind the film. */
    const val HOME_HOLD_PLAYER_106 = true

    // ---- Round 107: owner's asks (2026-12-23, feedback on round 106) ----
    /** Details, back from the player: Left / Right moves along the episodes at once; while the row was settling the other cards couldn't take focus, so the key jumped to the buttons on top. Off = round 106. */
    const val EPISODE_KEYS_107 = true
    /** A background trailer that went full screen by itself answers the remote like the trailer button's: OK pauses, Left / Right seeks, Up / Down shows the bar, Back returns. Off = any button brings the page back. */
    const val TRAILER_IDLE_KEYS_107 = true
    /** The background trailer carries on after Sources (or the TV's home screen) when nothing was played. Off = it stays off until the page is opened again. */
    const val TRAILER_BACK_107 = true
    /** Settings: the full height of the screen in every view, with or without the sidebar icon, no page title pushing it down. Off = round 106. */
    const val SETTINGS_FULL_107 = true
    /** Filmography: a Role pill (Acting, Directing, Writing, Created, Everything) for people with more than one kind of work. Off = one list, as round 106. */
    const val FILMOGRAPHY_ROLES_107 = true

    // ---- Round 108 (2026-12-23) ----
    /** Gliding focus also on Cast, Reviews, Companies, Trailers, the studio / network page and collection folders. Off = round 107 rows only. */
    const val GLIDE_REST_108 = true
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
    /** Gliding focus on Cast, Reviews, Companies and Trailers moves by drawn frames, so a slow moment can't swallow it. Off = round 108: by the clock. */
    const val GLIDE_STEADY_110 = true

    // ---- Round 111 (2026-12-23) ----
    /** Live TV: a sidebar page for your own TV provider with Channels, Guide, Sports and Multiview, its player, reminders and settings. Off = none of it, and nothing is fetched or stored. */
    const val LIVE_TV_111 = true

    // ---- Round 112 (2026-12-23) ----
    /** Details: rows that load late hold their place from the start with plain cards, their loads start one after another, and what arrives is drawn only when the page stands still, the row on screen first. Off = drawn the moment it arrives. */
    const val DETAIL_STILL_112 = true
    /** The accent glow also around episode cards and season posters. Off = ring only. */
    const val GLOW_MORE_112 = true
    /** Production and network logos: the focus ring stands clear of the white card, with a thin dark gap. Off = on the card's edge. */
    const val LOGO_RING_112 = true
    /** Profile screen: the film's logo and genres stand still while the picture settles, and the genre line keeps its place before it is known. Off = they move with the picture. */
    const val PROFILE_TEXT_STILL_112 = true
    /** Delete profile asks with two buttons and opens on "Keep it". Off = one button, on Delete. */
    const val PROFILE_DELETE_112 = true
    /** Choosing a profile: smaller circles down the left and one glass pill that glides between them and takes each name's width. Off = the large circles. */
    const val PROFILE_PILL_112 = true

    // ---- Round 113 (2026-12-23) ----
    /** Source badges with nearly square corners (2 dp), like the details page and the player. */
    const val SQUARE_BADGES_113 = true
    /** The player's Auto skip intro button counts for this sitting only and never writes the setting. */
    const val AUTO_SKIP_SESSION_113 = true

    // ---- Round 114 (2026-12-23) ----
    /** Choosing a profile: larger pills, the greeting right above them with the day and the weather under it, the whole block in the middle of the left side. */
    const val PROFILE_BIG_114 = true

    // ---- Round 115 (2026-12-23) ----

    // ---- Round 116 (2026-12-24) ----
    /** Auto play with "fall back to the next source": a source that fails before its first picture is opened once more before the next one is tried, its start-up time counts from when it is opened, the skip and its reason are shown (and kept in Diagnostics), and a source reached this way is not remembered as the release for later episodes. */
    const val SOURCE_RETRY_116 = true
    /** Subtitle matching (which reads parts of the same video file) waits until about 15 s of the video are loaded, so it never competes with the start. */
    const val START_CALM_116 = true
    /** Source badges are as wide as their picture (was at least 34 dp). */
    const val BADGE_FIT_116 = true
    /** Sources: the playing one is marked in the card's bottom right corner, where Last played sits. */
    const val PLAYING_CORNER_116 = true

    // ---- Round 117 (2026-12-24) ----

    // ---- Round 118 (2026-12-24) ----
    /** Home: a press held a moment too long is one step, and letting go lands on the nearest row, so Upcoming is not skipped. */
    const val HOME_LANDING_118 = true

    // ---- Round 119 (2026-12-24) ----
    /** Concierge: the next day's five are chosen and stored ahead, so the first opening of a day shows new ones at once. */
    const val CONCIERGE_READY_119 = true
    /** Details: what arrives late redraws its own part of the page, not all of it. */
    const val DETAILS_PARTS_119 = true
    /** The travelling highlight in Search, and up and down in episode search and Concierge's four cards. */
    const val GLIDE_MORE_119 = true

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
    /** The pop-up of a held Play: says where it resumes in place of the button's own word, full width, a long title on two lines. */
    const val HOLD_PLAY_120 = true

    // ---- Round 121 (2026-12-25) ----
    /** Picking a profile: font, colours and "Signed in" stay as they are until Home shows, and the title never jumps into the start-up screen. */
    const val PROFILE_STILL_121 = true
    /** Home: back from Concierge the page changes at once with every sidebar, and only the remembered row may take the focus. */
    const val HOME_RETURN_121 = true
    /** Continue Watching: counts what came out in the last 60 days, also on a show you are behind on. */
    const val NEW_COUNT_121 = true
    /** Modern player: one Stream info, every number, in the other panels' frame. */
    const val STREAM_INFO_121 = true

    // ---- Round 122 (2026-12-25) ----
    /** Home to Concierge and back changes at once with the Fade and Classic sidebars too: standing side by side, a row above the bar took the focus. */
    const val CONCIERGE_WAY_122 = true
    /** Modern player's panels: a tab opens as the highlight reaches it, Left and Right in a list go to the next tab, one look, lists fade out below the tabs. */
    const val PANEL_TABS_122 = true
    /** Skip Intro / Credits: the ring is part of the button, with the same corners, so nothing shows between them. */
    const val SKIP_BUTTON_122 = true
    /** Modern player: the Default row's icons aren't loaded and More's lines aren't made until they are needed. */
    const val CONTROLS_LIGHT_122 = true

    // ---- Round 123 (2026-12-26) ----
    /** Details: logo, tagline, facts and badges on one line, genre pills, a wider synopsis, then smaller buttons with the ratings on their right. */
    const val DETAILS_HERO_123 = true
    /** Details, rows: smaller row titles, season tabs and episode titles; every height stays. */
    const val DETAILS_ROWS_TEXT_123 = true

    // ---- Round 124 (2026-12-26) ----
    /** Continue Watching: "+3" on the left of the card (beside the shuffle icon), saved, so it is there at once; the tags on the right are official's again. */
    const val NEW_COUNT_124 = true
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
    /** Skip times: IntroHater's own community times join the sources (episodes only). */
    const val SKIP_INTROHATER_125 = true
    /** Skip times and Integrations: Anime Skip is gone; AniSkip stays. */
    const val NO_ANIMESKIP_125 = true
    /** Closing the sidebar returns to the very item that was left, on every page. */
    const val SIDEBAR_RETURN_125 = true

    // ---- Round 126 (2026-12-27) ----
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
    /** Player, Episodes panel: date, length and rating in one size with dots and even room between them. */
    const val EPISODE_LINE_126 = true

    // ---- Round 127 (2026-12-27) ----

    // ---- Round 128 (2026-12-27) ----

    // ---- Round 129 (2026-12-27) ----
    /** Skip Intro and its like: the button fills up as the countdown, instead of a line that ran over its round corners. */
    const val SKIP_FILL_129 = true

    // ---- Round 130 (2026-12-28) ----
    /** Details, first opening: the round buttons come in together once they are known, a later one slides in, and the Play and Trailer icons are there in the first frame. */
    const val BUTTONS_CALM_130 = true

    // ---- Round 131 (2026-12-29) ----
    /** Details: the library button is marked when the title is in any of your connected libraries, not only the one in use. */
    const val LIBRARY_ANY_131 = true
    /** Default source Add-on: the first subtitle of the first add-on in your order, others only when it doesn't fit or can't load. */
    const val SUB_FIRST_131 = true
    /** HDR dim: colours written inside a subtitle file are dimmed too, and official's own HDR style never adds to it. */
    const val HDR_FILE_COLORS_131 = true

    // ---- round 132 (canvas "Nuvio C: Round 132") ----
    /** Home with Featured follows Background mode (Cinematic, Dominant Color): the colours run under the rows and fade into the picture. */
    const val FEATURED_GROUND_132 = true
    /** Collections on the Classic Home, episode ratings, Insights' posters and See all follow Focus movement too. */
    const val GLIDE_REST_132 = true
    /** Player: the seek bar and the time are read while drawing, not built again twice a second. */
    const val SEEK_DRAW_132 = true

    // ---- round 133 (canvas "Nuvio C: Round 133") ----
    /** Featured with a background colour: the carousel stands on its own colours and fades as one finished picture, so nothing tears on the way to Continue Watching. */
    const val FEATURED_SMOOTH_133 = true

    // ---- round 134: Settings and pop-ups as before round 131 ----
    /** The highlighted poster: ring 3 wide instead of 2 (rows, grids, Continue Watching, episodes); nothing grows. */
    const val POSTER_RING_134 = true

    // ---- round 135 ----
    /** Featured to Continue Watching and back: the logo and text of one are gone before those of the other come, on every background. */
    const val FEATURED_TURNS_135 = true

    // ---- round 136 (canvas "Nuvio C: Seek thumbnails", Seekr 1 to 3) ----
    /** Seek thumbnails from Seekr with your own key (Integrations): kept on the TV, else Seekr's, else made on the TV; also for torrents, Usenet and playlists. */
    const val SEEKR_136 = true

    // ---- round 137 ----

    // ---- round 138: subtitle sync ----
    /** The file's subtitle index can't be read: one more try, then straight to audio sync. Off = 12 s of waiting for lines that can't come in time. */
    const val SYNC_RETRY_138 = true

    // ---- round 138: the rest (project doc round138-plan) ----
    /** Opening the app: plain black, then the profile screen fades in; no Android icon, no launch animation. The logo comes after a profile is picked. */
    const val STARTUP_PLAIN_138 = true
    /** Auto skip: decided from the very value the player's button shows, tried again when the jump didn't take, ended just past the part. A choice stays with the show (100 shows) until it is changed. */
    const val AUTO_SKIP_SURE_138 = true
    /** Skip times also for a show opened under a TMDB or TVDB id: its IMDb id is taken from its details or looked up. */
    const val SKIP_ANY_ID_138 = true
    /** Next: one loading page from the press to the picture; the new episode's page is up in the same frame and no Source label shows. */
    const val NEXT_ONE_PAGE_138 = true
    /** HDR dim reaches emoji in subtitles (ExoPlayer and styled subtitles). */
    const val EMOJI_DIM_138 = true
    /** Frame rate matching, MKV: the first megabyte is read first, the usual four only when the rate doesn't stand there. */
    const val RATE_SMALL_HEAD_138 = true
    /** Open episode reviews: the highlight goes to the reviews, and onto the first one once they are in. */
    const val REVIEWS_FOCUS_138 = true
    /** Integrations: Back from a page returns to its row, also one further down the list. */
    const val INTEGRATIONS_BACK_138 = true

    // ---- round 139 (project doc round139-plan) ----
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
    /** Concierge's bar on Home: Left and Right move between the picks, the lit logo a little larger. */
    const val CONCIERGE_BAR_140 = true
    /** Concierge's picture tiles: their text takes two lines, and a longer one glides while the tile is lit. */
    const val CONCIERGE_TILE_TEXT_141 = true
    /** Details: the arrow at the foot waits while a button's name shows, as the two share the same place. */
    const val ARROW_WAITS_141 = true
}
