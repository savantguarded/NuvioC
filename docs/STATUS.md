# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-23. Published: rounds 112 and 113 together (run 51437677793), after round 111 (run 51353891354). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 115 (canvas "Nuvio C: Seek thumbnails", project doc `seek-thumbnails-plan`): `SEEK_THUMBS_115`, in code, NOT RELEASED because round 114 is on hold. Tests: `NuvioCRound115Test.kt`. Engine tried on a computer, never on a TV.
- Round 114 (canvas "Nuvio C: Round 114"), all in code, NOT RELEASED: the owner has more asks coming. Ten switches ending in `_114`: Concierge Back, title and backdrop; Insights comparisons and sliding text; Stats for nerds height; larger profile pills with greeting, day and weather above them; Information with fixed places; Stream info tiles; Live TV band, rows, game cards and 14 days of Sports (`LIVE_LOOK_114`, `NuvioCLiveLook114.kt`). Tests: `NuvioCRound114*Test.kt`. Not proven: how far ahead ESPN lists games, and the look on a TV.
- Code clean-up and new README (2026-12-23, after round 113): only code nothing used was removed, no feature. About 2,200 lines: the old Insights page behind the current one (its cards were still worked out on every build and never shown), the focus log, the round 58 Nuvio Sync Library lists, 14 dead switches, unused texts, icons and imports. Upstream's own files were left alone.
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 113.
- Round 112 (canvas "Nuvio C: Round 112"): switches ending in `_112`. Live TV changes, corners (6 / 10 / 16 dp in fork files) and " · " in place of the round dot have no switch. Tests: `NuvioCRound112Test.kt`, `NuvioCLiveTvTest.kt`.
- Round 113 (canvas "Nuvio C: Round 113"): five switches ending in `_113`. Tests: `NuvioCRound113Test.kt`. SkipDB's answer was read from its documentation in the plan, not tried again while building.
- Not proven, only reasoned: smoothness of the details page and Live TV, the Cast focus fix, the profile text jump. The details page still reads one big state; splitting it is the next step if it is not smooth enough.
- Left as official has it: accent-filled focused buttons on the Add-ons, Collections and account pages; stream descriptions keep the round dot.
- Round 111 (canvas and walkthrough "Nuvio C: Live TV", plan in project doc `live-tv-plan`): Live TV, one switch `LIVE_TV_111`. Tests: `NuvioCLiveTvTest.kt`. Written without a provider to try it on: nothing in it has played a real stream yet.
- Round 110 (canvas "Nuvio C: Concierge round 110", decisions in project doc `concierge-build-status`): 8 switches ending in `_110`. The Concierge page itself was rewritten without a switch (`CONCIERGE_109` off = no page). Tests: `NuvioCRound110Test.kt`.
- Round 109: Concierge, switches `CONCIERGE_109`, `CONCIERGE_HOME_109`, `SIDEBAR_ORDER_109`. Design, tests and numbers: project doc `concierge-v3-proposal`. Tests: `NuvioCRound109Test.kt`. Age limits do not exist in the app, so Concierge has none.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Not done from the round 106 list: splitting the Library and player screen state. The fast-moving part (position) is already separate, so the gain is small and the merge risk is not.
- Taste is called Insights on screen; the code keeps the name Taste.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Round 96 fast start is gone (owner, 2026-12-23): Home keeps the settled start.
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Fixing the first is waiting on the owner; until then rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 115)
- Hold Left / Right on 1080p, 4K HDR and 4K Dolby Vision, controls open and hidden: picture and landing agree, film never stutters, no crash or black screen after 10 minutes of it on the 2 GB TCL (`adb logcat -s NuvioCSeekThumbs`). Subtitles stay put. Setting off on one profile, on for another. ExoPlayer and mpv.

## Still to check on the TV (clean-up)
- Insights opens and fills on a profile with history and on a new one; Back from a card. Library on Nuvio Sync: lists, sorts. Details: Back from the player lands on the episode.

## Still to check on the TV (rounds 112 and 113), riskiest first
- Open a title never opened before and hold Down at once: no jumps, focus stays on its row, late rows fill in after you stop.
- Ratings and search: from tabs and from posters; type 9, s4e9, a word; OK plays, hold OK = menu, Back steps out one at a time; Back from the player = that episode; a show without ratings; "Find an episode" on a season.
- Live TV: login page, held Down in channels and guide, tabs slide away, Multiview layouts and closing, groups in the player, profile switch shows nothing of the other profile.
- Concierge: doors lead to their row and Back returns; the greeting; long names slide; Home bar's larger logo.
- Profiles: pill glides, long name, many profiles, hold OK, PIN, Manage profiles.
- Stream info: Simple first, Stats for nerds, the setting; messages show over dialogs.
- Continue Watching: several new, one new, a new season; the number drops after watching.
- Skip: The Bear S1 E2 (only SkipDB knows it), order and switches, auto skip off again after leaving the player.

## Still to check on the TV (earlier builds)
- Rounds 109 to 111: see this file at commit `59d0f77`. Rounds 107 and 108: at `8b0605d`.
- Rounds 104 to 106 and beta.9: see this file at commit `d5b60db`. DV Profile 7 remuxes on Auto are the riskiest.
- Rounds 97 to 103: see this file at commit `5a4dc46`.
- Older checks (88 to 95): see this file at commit `fb76fcb`.

## Open ideas (not approved)
- Home rows editor (rename, shape, ranked rows, moving fixed rows): parked 2026-12-23, project doc `round113-plan`.
- Rebrand (new name and logo) on hold at owner's request. Soundbar wake-up during loading (Arc arc.8): owner said leave it out.
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
