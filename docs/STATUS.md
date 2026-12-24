# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-24. Published: round 118 (run 51498107286), after 117 (run 51480631618). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 118 (canvas "Nuvio C: Round 118"): ten switches ending in `_118`. Without a switch: the details page, player and player events cut into parts (see Performance in FORK_CHANGES), On top gone from Multiview, credits moved from README and comments to `NOTICE.md` (the licences need them: keep that file). Tests: `NuvioCRound118Test.kt`.
- Proven for 118: the details page, the player and its event handler are all under Android's 10,000 limit in the released APK (largest screen function 9,816, in the details package: little room left, so new code there goes in its own part). Not proven: smoothness on a TV, and why Upcoming was skipped (two causes reasoned, both fixed).
- Rounds 114 to 117: switches ending in the round's number. Sports asks ESPN one New York day at a time (ranges answer 400).
- Round 116, two causes NOT PROVEN: the skipped first source and the pause after a few seconds. Settings, Diagnostics shows Last skipped source, Last rebuffer and Last seek picture: ask for those first.
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 118.
- Round 112 (canvas "Nuvio C: Round 112"): switches ending in `_112`. Live TV changes, corners (6 / 10 / 16 dp in fork files) and " · " in place of the round dot have no switch. Tests: `NuvioCRound112Test.kt`, `NuvioCLiveTvTest.kt`.
- Round 113 (canvas "Nuvio C: Round 113"): five switches ending in `_113`. Tests: `NuvioCRound113Test.kt`.
- Not proven, only reasoned: smoothness of the details page and Live TV, the Cast focus fix, the profile text jump. The details page still reads one big state; splitting it is the next step if it is not smooth enough.
- Round 111 (canvas and walkthrough "Nuvio C: Live TV", plan in project doc `live-tv-plan`): Live TV, one switch `LIVE_TV_111`. Tests: `NuvioCLiveTvTest.kt`. Written without a provider to try it on: nothing in it has played a real stream yet.
- Round 110 (canvas "Nuvio C: Concierge round 110", decisions in project doc `concierge-build-status`): 8 switches ending in `_110`. The Concierge page itself was rewritten without a switch (`CONCIERGE_109` off = no page). Tests: `NuvioCRound110Test.kt`.
- Round 109: Concierge, switches `CONCIERGE_109`, `CONCIERGE_HOME_109`, `SIDEBAR_ORDER_109`. Design, tests and numbers: project doc `concierge-v3-proposal`. Tests: `NuvioCRound109Test.kt`. Age limits do not exist in the app, so Concierge has none.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Not done from the round 106 list: splitting the Library and player screen state. The fast-moving part (position) is already separate, so the gain is small and the merge risk is not.
- Taste is called Insights on screen; the code keeps the name Taste.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Fixing the first is waiting on the owner; until then rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 118), riskiest first
- Details of a title never opened before, holding Down: smooth, focus returns after Sources, player, cast. The player: every panel opens, Back closes one at a time, skip intro, next episode, errors.
- Hold Left / Right right after the start, on 1080p, 4K and in a Watch Party: the box has the film's shape, OK lands there, Back returns. mpv and the software decoder too.
- Sports: Day and Filter, the short last line, a game that starts while highlighted. Multiview: words fade, any key brings them back.
- Loading: slow and quick starts, an episode, a title without a logo. Stream info with subtitles off. Concierge "How was it?" with and without a tracker.
- Home: Down from Continue Watching stops on Upcoming.

## Still to check on the TV (rounds 115 to 117)
- Auto play with fallback on; the start no longer stops after a few seconds with add-on subtitles.
- Live TV: playlist button, two providers, a dead channel's page; Guide names. Sources: badge width, Playing in the corner.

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
- Rounds 88 to 95: at `fb76fcb`. Rounds 115 to 117 in full: at `7050d6a`.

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
