# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-18. Rounds 93, 94 and 95 pushed, NOT built yet (owner asked to hold the build). 95: add-to-lists panel (B2 with C's tabs) and Library slim bar (L1), canvas "Nuvio C: Library panel". 93: Activity late clearlogo. 94: Explore alignment, All filters, See all ticks, Pool kept. Last build was round 92.

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.8` (real merge commit, 2026-12-17) + every fork round through 91. No newer official release as of 2026-12-18.
- Recent rounds: 87 lighter saved-subtitle restore, Home top keeps Continue Watching, kept shuffle episode (87b round buttons); 88 Featured carousel C2 order and two-colour context line; 89 Watch Party panel and pill in the panel look, OSD About fills the panel; 90 carousel bottom line, tagline gap fix, profile weather, Calendar zone Suggested row; 91 carousel last saved set, Explore Down from Movies / Shows; 92 profile weather as the W1 pill; 93 Activity late clearlogo (unbuilt); 94 Explore alignment, markers, Pool kept (unbuilt); 95 list panel tabs and Library slim bar (unbuilt).
- Branch `round85-explore` is still on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only branch build: add `-f publish=false -f all_tests=true`.

## Approved, not built
- Series graph: OK on an episode opens the details episode menu; graph panel stays slim; no mockups (approved 2026-12-18, plan `docs/SERIES_GRAPH_OK.md`).

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory is 30 days per profile; age ratings are US certifications; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art.
- Collection covers reload on a cold start when their host is slow (no caching, owner's call).
- Awards come from Wikidata only; OMDb declined.
- Sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs stay unused in `LayoutPreferenceDataStore.kt`.
- No hourly build, so check upstream at the start of each session.

## Still to check on the TV (this build)
- Round 95 panel (details +, Home and poster long-press): pill tabs on top with MDBList first (dot + tick count), focus opens on the first MDBList list (not a tab), Up reaches the tabs, moving across tabs swaps the lists, past five lists the box scrolls on its own with "N more lists below" and the tabs / Save never move; no ring cut at any edge; held keys stop at ends.
- Round 95 Library: title line "Library  MDBList · Watchlist" with Saved / Cloud right; one bar, posters start higher; dropdowns open as before; round buttons show their name on focus; Up from the first poster row reaches the bar and the page is back at the top; Down from the bar lands on the first poster; held Left / Right / Up / Down on posters stop at the grid edge (no sidebar, no wrap, no jump into the bar); held keys stop at the bar's ends; nothing clipped.
- Round 94 (next build, canvas "Nuvio C: Explore" R94): start "FILTERS" header on the card top, More filters on the card bottom, rows even, nothing clipped (also with Clear all / Undo); All filters: start screen no longer shows through, 48 dp rows, three columns end on one line, Show status under "Shows only", Now set box fills the rest.
- Round 94 See all / Pool: with All titles, watched films get the accent tick a moment after the page shows, library titles the bookmark, tick wins; started shows no tick. Pool kept after leaving Explore and a restart (other filters back to Any), Clear all sets Balanced, Pool follows the profile to another TV.
- Round 93 (next build): Activity side card on a title not opened before shows the clearlogo within a moment of landing on the row (fades in over the text title if the add-on is slow), without scrolling away and back; titles with no logo keep the name.
- Round 92: profile screen weather is a pill left of the clock, same font, size, height and dark backing as the clock, icon + temperature only ("29°"), fades in, readable on a bright backdrop; the clock does not move when the weather arrives; not in Manage profiles.
- Round 91: second start of the app opens the carousel at once on last time's titles (tagline, scores, badges in place); the next slide (timer or arrows) is from the fresh set, never a flash mid-slide; going into the rows first and back up shows the fresh set; each profile keeps its own set. Explore: Up from Shuffle / See all to Movies / Shows, then Down returns to the same button (See all when nothing matches).
- Round 90: carousel bottom line reads "[TV-MA] 2024 · 2 seasons · Comedy · Crime", no bar; a title without scores puts badges at the left edge and never shows a lone bar; no empty tagline line stays after ~1 s; title block bottom right ends on the clock pill's edge (also on the splash); Settings > Appearance > Profile Background has Weather / Fahrenheit / Weather city; Calendar time zone picker shows "Suggested: Lagos" and opens on it.
- Round 89: Watch Party panel shows every person as a tile, code in the heading, Invite / Leave / End work, no cut focus ring; top pill reads "All in sync" (green) or the lag news (amber); Details About reaches the panel bottom, genres on the date line, fade + arrow on long text.
- Round 88: carousel order context line, logo, tagline (none = no line), ratings | badges, 3-line synopsis, year • seasons | rating + genres; buttons, dots and rows unmoved; "NEW EPISODE TUESDAY" accent, "APPLE TV+ ORIGINAL" soft white.
- Round 87: no extra start buffer on a title with saved subtitle timing (adb `NuvioCSyncMemory` "restored saved timing (light)"); sidebar Home from deep rows keeps Continue Watching whole; shuffled show keeps the same episode on Home and details; selector: Play pill, round Shuffle again / Stop, nothing cut.
- Weather and zone suggestion call Open-Meteo, ipwho.is and ipapi.co from the TV (no keys); the weather city comes from the last-used profile's Calendar zone, else the box zone.
- Older unchecked items (rounds 75 to 86c) were trimmed on 2026-12-18; see this file at commit `a84c1f0` if one needs rechecking.

## Open ideas (not approved for building)
- Details parental guide (parked 2026-12-17, canvas "Nuvio C: Carousel C2 and parental guide"): leaning NF-D, own line led by the age chip, Netflix-style words for Moderate / Severe.
- Service Health counter for 429s / timeouts per server (offered 2026-12-18, not asked for yet); owner may drop the public AIOMetadata (Cinemeta for meta, Top 20 for the carousel).
- Play in Incognito (paused); seek thumbnails on the device; per-show episode ordering; quality-line focus prefetch; MDBList call growth during playback.

## Session routine (fast path: no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file. Check upstream (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`); a newer tag is scanned for new servers, then merged first, every conflict to the owner.
- End: update the docs in the same commit, run `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch it quietly (`gh run watch <id> -R savantguarded/NuvioC --exit-status`), report once. On failure read `gh run view <id> --log-failed`.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build, or say so before building.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
