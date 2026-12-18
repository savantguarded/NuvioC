# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-18. Rounds 99 and 100 committed, not built (owner asked to wait). Last published build: Dolby Vision converter (libdovi DOVI keys in `nuvio-c.yml`), on top of round 98 (run 50371015019).

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.8` (merged 2026-12-17) + every fork round through 96. No newer official release as of 2026-12-18.
- Round 97: All filters in two bands, headings on one line (`EXPLORE_ALL_BANDS_97`); Library fixed header, all pills on one row, labelled buttons under them (`LIBRARY_STATIC_97`), 7 posters across (`LIBRARY_GRID7_97`, was 8 in the first round 97 build).
- Round 98: Library opens on the first poster (`LIBRARY_FOCUS_FIRST_97`); Series graph OK opens the episode menu (`GRAPH_OK_MENU`).
- Previous build: 93 Activity late clearlogo; 94 Explore alignment, All filters, See all markers, Pool kept; 95 add-to-lists panel and Library slim bar; 96 faster Home after a profile pick (`STARTUP_FAST_96`).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Approved, not built
- Round 99 (committed, build not started): Modern Play 46 dp, no focus zoom (`PLAY_COMPACT_99`); Watch Party pill shows up to two full names, others first, then you, "+N" for the rest, and the night mode / sync note sits under the pill only while it shows (`PARTY_NAMES_99`). Canvas "Nuvio C: Round 89", section Round 99, options B / B.

- Round 100 (committed, build not started): Explore rating trust (`EXPLORE_RATING_TRUST_100`): a Rating filter (or See all sorted by rating) raises the vote floor so few-vote titles with inflated TMDB scores drop out; no Rating filter = pools unchanged. See all sorted by rating can show a smaller total than the start screen.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (after the round 99 build)
- 99: focused Play's white fill clear of the seek bar (about 10 dp), nothing else moved; party pill names (long names end with …, +N past two); sync / night note under the pill while it shows, back at top centre when it hides or the party ends.

- 100: Explore, Everything + Rating 8+ (films): no titles with a handful of votes; count drops versus before; Popular + 8+ unchanged; Rating Any on Everything unchanged; See all sorted by Rated has no 1-vote 10s on top.

## Still to check on the TV (last build)
- DV converter: Playback > Dolby Vision Handling back on Auto; a DV Profile 7 remux (e.g. `DoVi 7.6 (MEL)`) should play instead of the NO_EXCEEDS_CAPABILITIES error; Diagnostics > Last playback should show DV Bridge Ready. If Auto still fails, try Convert to DV8.1; owner asked for official behaviour only, no rescue or diagnostics tweaks yet.
- 98 Library: 7 posters across; opening the page lands on the first poster, Back from a title returns to that title.
- 98 Series graph: OK on a cell opens the episode menu; Left / Right stays in the season; Back closes the menu and the graph sits on the last episode shown; Mark watched updates the dot; Play leaves the graph and Back from the player lands on that episode on details; unaired episode has Play greyed.
- 97 All filters: What / When and how good / Availability headings level, Where from / Who level below, Age rating under Runtime, Show status greyed for films, Now set box level with Language / Origin; focus starts on Pool.
- 97 Library: entering, focus on List (or the first poster) moves nothing; all six pills visible; Down from pills reaches the buttons, Down again the first poster, Up back; posters with names, nothing clipped at the top row; Cloud and Servers views still look right. Off: `LIBRARY_STATIC_97` / `LIBRARY_GRID7_97`.
- 96: Home about 1 to 2 s after pressing a profile (was 5+ s), cold and warm, no early stutter (TCL first); adb `NuvioCStartup` "Home settled after N ms" under 1 s. Stutter: switch `STARTUP_FAST_96` off.
- 95 panel: tabs on top with the Library source first, focus on its first list, Up reaches tabs, past five lists the box scrolls ("N more lists below"), tabs and Save never move, no cut rings.
- 95 Library: title line with Saved / Cloud right, one bar, Up from the first row reaches the bar at the top, held keys stop at bar ends and grid edges, nothing clipped.
- 94: Explore start column spans the card; All filters solid with aligned columns; See all ticks on watched films, bookmarks on library titles; Pool kept after leaving and a restart.
- 93: Activity side card fades in a late clearlogo without scrolling away.
- Earlier builds (88 to 92: carousel order and last set, profile weather pill, Watch Party panel, OSD About): see this file at commit `3d9bd97` if one needs rechecking.

## Open ideas (not approved)
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, on-device seek thumbnails, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
