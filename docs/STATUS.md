# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-19. Round 104 (bug fix) pushed and building: SDR files were badged DOLBY VISION and set off the HDR dim since the libdovi converter build (Auto armed the converter for every file and the badge read that as DV). Last published before it: rounds 102 and 103 (run 50421748481).

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.8` (merged 2026-12-17) + every fork round through 104. No newer official release as of 2026-12-19.
- Round 99: Modern Play 46 dp, no focus zoom (`PLAY_COMPACT_99`); Watch Party pill names (`PARTY_NAMES_99`).
- Round 100: Explore rating trust, vote floor for high Rating bars and Rated sort (`EXPLORE_RATING_TRUST_100`).
- Round 101: Prism sidebar style (`SIDEBAR_PRISM`), canvas "Nuvio C: Prism sidebar". Ported whole from official issue #5304 (ii-g's `modern-tv-sidebar`), hooked in place of ModernSidebarScaffold when chosen; adds the `:sidebar-renderer` module and instant sidebar page switches (Prism only).
- Round 102 (canvas "Nuvio C: Prism sidebar", Round 102 option C): Prism Supporter+ badge removed (`PRISM_NO_BADGE_102`), picker focus ring C (`PRISM_PICKER_RING_102`), stutter fixes (`PRISM_BLUR_OPEN_ONLY_102`, `PRISM_LIGHT_FRAMES_102`, `PRISM_BLUR_LITE_102`).
- Round 103: Activity ANR on a Nuvio-Sync-only profile fixed (whole watched history was merged with an n x n id regex on the main thread; now an id index, lists prepared off main, `ACTIVITY_FAST_103`, tests prove identical rows); round 96 fast start switched off at owner's request (`STARTUP_FAST_96` = false, round 33 settle back).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 104)
- SDR file (e.g. a 1080p web release): OSD badge shows no DOLBY VISION / HDR, controls and subtitles at full brightness. A real DV file still shows DOLBY VISION and dims; a DV7 remux on Auto still plays.

## Still to check on the TV (rounds 102 and 103 build)
- 103: Activity opens on the Nuvio-only profile with no freeze; rows, totals and the week line look as before; Trakt profiles unchanged. If anything is missing, switch `ACTIVITY_FAST_103` off.
- 103: Home after a profile pick back to the old settled start (about 5 s, splash until rows and pictures are ready).
- 102 picker: OK on your avatar, focus on you shows an accent ring under the tick; move to another profile: ring follows, others fade, name in accent; ring never touches a neighbour, a name or the panel edge (try 5 profiles + Add). No Supporter+ under your name.
- 102 stutter (TCL, blur on): scrolling Home with the closed pill is smooth (pill is see-through grey); opening / closing the menu smoother; blur still behind the open menu and picker. If the shadow blinking mid-animation shows, switch `PRISM_LIGHT_FRAMES_102` off.

## Still to check on the TV (round 99-101 build)
- 101 Prism (Settings > Layout > Sidebar style): closed pill names the page (none on Search), circle on Down; Left grows it into the menu, Right / Back shrinks it; accent focused item, no clock. Up from Home to the avatar, OK opens the picker on the current profile; Left / Up / Back return. Off: `SIDEBAR_PRISM`.
- 101 Prism profiles: a pick reloads Home for that profile only (background, rows, Taste, Explore, Shuffle); PIN profile asks first; Add Profile creates one; Sync-only and single-profile work. Blur toggle on = GPU blur, off = see-through grey; smooth on the TCL; Fade / Modern / Classic unchanged.
- 99: focused Play's white fill clear of the seek bar; party pill names (long names end with ..., +N past two); sync / night note under the pill while it shows.
- 100: Explore, Everything + Rating 8+ (films): no titles with a handful of votes; Rating Any unchanged; See all sorted by Rated has no 1-vote 10s on top.

## Still to check on the TV (earlier builds)
- DV converter: Playback > Dolby Vision Handling back on Auto; a DV Profile 7 remux (e.g. `DoVi 7.6 (MEL)`) should play instead of the NO_EXCEEDS_CAPABILITIES error; Diagnostics > Last playback should show DV Bridge Ready. If Auto still fails, try Convert to DV8.1; owner asked for official behaviour only, no rescue or diagnostics tweaks yet.
- 98 Library: 7 posters across; opening the page lands on the first poster, Back from a title returns to that title.
- 98 Series graph: OK on a cell opens the episode menu; Left / Right stays in the season; Back closes the menu and the graph sits on the last episode shown; Mark watched updates the dot; Play leaves the graph and Back from the player lands on that episode on details; unaired episode has Play greyed.
- 97 All filters: What / When and how good / Availability headings level, Where from / Who level below, Age rating under Runtime, Show status greyed for films, Now set box level with Language / Origin; focus starts on Pool.
- 97 Library: entering, focus on List (or the first poster) moves nothing; all six pills visible; Down from pills reaches the buttons, Down again the first poster, Up back; posters with names, nothing clipped at the top row; Cloud and Servers views still look right. Off: `LIBRARY_STATIC_97` / `LIBRARY_GRID7_97`.
- Older checks (88 to 95): see this file at commit `fb76fcb`.

## Open ideas (not approved)
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, on-device seek thumbnails, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
