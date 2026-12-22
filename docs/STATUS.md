# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-22. Round 105 + official 1.2.0-beta.9 merge published in one build (run 51183935181). Its first Tests run failed on one Search test (an error leaked from an earlier test, most likely timing); the same code passed on a rerun.

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 105.
- Round 105 (canvas "Nuvio C: Round 105"): 21 switches ending in `_105` in `NuvioCFeatures.kt`, each with what it does and what Off gives.
- Round 76's lean episode card switch was removed: official does the same since beta.9.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Round 96 fast start stays off at owner's request (`STARTUP_FAST_96`).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 105 + beta.9), riskiest first
- Back from the player to a show's details: lands on the episode just watched, page scrolls normally (beta.9 and our code both touch this). Then film: focus on Play.
- Cast page and back: Information and Reviews are there, scrolling down works. Off: `DETAIL_SCROLL_RELEASE_105`.
- Player on the TCL, 4K HDR: opening the controls is as smooth as before; content warnings stay 10 s, fade at once when the controls open, logo follows.
- Subtitles: Default source Add-on: built-in shows first, then the add-on one takes over and syncs; your own pick is never replaced; second profile keeps its own setting.
- Idle trailer: 20 s on Play opens it full screen, any button only brings the page back (no click through), Back too; not while a panel is open; once per visit.
- Modern (Prism) sidebar: old Modern users land on it; open / close smooth; profile switch fades with no spinner; wrong PIN or a failed switch returns.
- Library: 6 posters, title with year not cut, Down from the pills = first poster, Back from a title = that title.
- Search: typing a title shows top results quickly and focus lands on them. Featured carousel on a cold start: badges and taglines arrive, no empty line.
- Profile screen: background doesn't swap by itself. Explore > Reset hidden picks shows Done. Watch Party switches.

## Still to check on the TV (round 104)
- SDR file (e.g. a 1080p web release): OSD badge shows no DOLBY VISION / HDR, controls and subtitles at full brightness. A real DV file still shows DOLBY VISION and dims; a DV7 remux on Auto still plays.

## Still to check on the TV (rounds 99 to 103)
- 103: Activity opens on the Nuvio-only profile with no freeze, same rows and totals. Off: `ACTIVITY_FAST_103`.
- 102: picker ring never touches a neighbour (5 profiles + Add); closed pill grey while scrolling Home. Off: `PRISM_LIGHT_FRAMES_102`.
- 101: a profile pick reloads Home, Taste, Explore, Shuffle for that profile only; PIN profile asks first.
- 99: focused Play clear of the seek bar; party pill names. 100: Rating 8+ films have real vote counts.

## Still to check on the TV (earlier builds)
- DV converter: Playback > Dolby Vision Handling back on Auto; a DV Profile 7 remux (e.g. `DoVi 7.6 (MEL)`) should play instead of the NO_EXCEEDS_CAPABILITIES error; Diagnostics > Last playback should show DV Bridge Ready. If Auto still fails, try Convert to DV8.1; owner asked for official behaviour only, no rescue or diagnostics tweaks yet.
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
