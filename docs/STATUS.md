# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-25. Published: round 121 (run 51686403287), after round 120 (run 51673072138). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 121 (canvas "Nuvio C: Round 121", plan in project doc `round121-plan`): 8 switches ending in `_121`. Tests: `NuvioCRound121Test.kt`, `NuvioCStreamInfo121Test.kt`. Causes read from code, none proven on a TV. Reviews tab, episode count, held Play are certain; the profile jump and Concierge to Home are likely.
- Without a switch in 121: the queue's panel is rows now, the plain Stream info pages and settings are gone. Owner said no to an earlier source search and more seek pictures.
- Next's page holds the film (paused) while it looks; Back or no source lets it go on. A source that still has to be resolved (Usenet, torrent) shows the film for a moment, as before.
- Queue: a film's card waits for the credits or the last 15 s; a show uses the Next episode card's own moment. A queue made in another title goes after a minute of play. Lines with an episode have nine parts, an older version on another TV skips them.
- Merge of `1.2.0-beta.10` (2026-12-24): nothing dropped; details at commit `7ad0cbb`.
- Round 119 (canvas "Nuvio C: Round 119", plan in project doc `round119-plan`): 19 switches ending in `_119`. Tests: `NuvioCRound119Test.kt`. `MetaDetailsContent` lost 14 parameters without a switch; `DETAILS_PARTS_119` off reads them at the top again.
- Concierge's `rows()` is still over the 10,000 limit (10,858). It runs in the background once a day, so it slows nothing on screen; split it when next touched.
- Not proven for 119: that the details page is smoother (the cause was reasoned; Diagnostics, "Last details page" now names the slowest frame and what came in), and that Live TV's background is light enough on the TCL.
- Round 118 (canvas "Nuvio C: Round 118"): ten switches ending in `_118`. Without a switch: the details page, player and player events cut into parts (see Performance in FORK_CHANGES), On top gone from Multiview, credits moved from README and comments to `NOTICE.md` (the licences need them: keep that file). Tests: `NuvioCRound118Test.kt`.
- Proven for 118: the details page, the player and its event handler are all under Android's 10,000 limit in the released APK (largest screen function 9,493 since round 119, in the details package: little room left, so new code there goes in its own part). Not proven: smoothness on a TV, and why Upcoming was skipped (two causes reasoned, both fixed).
- Rounds 114 to 117: switches ending in the round's number. Sports asks ESPN one New York day at a time (ranges answer 400).
- Round 116, two causes NOT PROVEN: the skipped first source and the pause after a few seconds. Settings, Diagnostics shows Last skipped source, Last rebuffer and Last seek picture: ask for those first.
- Branch `nuvio-c` = official `1.2.0-beta.10` (merged 2026-12-24) + every fork round through 121.
- Round 112 (canvas "Nuvio C: Round 112"): switches ending in `_112`. Live TV changes, corners (6 / 10 / 16 dp in fork files) and " · " in place of the round dot have no switch. Tests: `NuvioCRound112Test.kt`, `NuvioCLiveTvTest.kt`.
- Round 113 (canvas "Nuvio C: Round 113"): five switches ending in `_113`. Tests: `NuvioCRound113Test.kt`.
- Round 111 (canvas and walkthrough "Nuvio C: Live TV", plan in project doc `live-tv-plan`): Live TV, one switch `LIVE_TV_111`. Tests: `NuvioCLiveTvTest.kt`. Written without a provider to try it on: nothing in it has played a real stream yet.
- Round 110 (canvas "Nuvio C: Concierge round 110", decisions in project doc `concierge-build-status`): 8 switches ending in `_110`. The Concierge page itself was rewritten without a switch (`CONCIERGE_109` off = no page). Tests: `NuvioCRound110Test.kt`.
- Round 109: Concierge, switches `CONCIERGE_109`, `CONCIERGE_HOME_109`, `SIDEBAR_ORDER_109`. Design, tests and numbers: project doc `concierge-v3-proposal`. Tests: `NuvioCRound109Test.kt`. Age limits do not exist in the app, so Concierge has none.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Not done from the round 106 list: splitting the Library and player screen state. The fast-moving part (position) is already separate, so the gain is small and the merge risk is not.
- Taste is called Insights on screen; the code keeps the name Taste.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 121), riskiest first
- Next from the controls, from the card, from Still watching; Back on its page; the last episode; no source found.
- Queue: rows, moving, the cross, holding OK, a show's episodes, an episode at the end of a film and of the same show, another TV.
- Switching profiles: the exact moment of the press, both ways. Back from Concierge on the Fade profile.
- Stream info: all lines inside the frame, also with mpv; Back; opening the controls.
- Continue Watching counts on shows you are behind on. Reviews without Trakt. Held Play.

## Still to check on the TV (round 120)
- See this file at commit `1eea0e7`.

## Still to check on the TV (round 119, beta.10)
- See this file at commit `7ad0cbb`.

## Still to check on the TV (rounds 112 to 118)
- See this file at commit `4c851cd`.

## Still to check on the TV (earlier builds)
- Rounds 109 to 111: see this file at commit `59d0f77`. Rounds 107 and 108: at `8b0605d`.
- Rounds 104 to 106 and beta.9: see this file at commit `d5b60db`. DV Profile 7 remuxes on Auto are the riskiest.
- Rounds 97 to 103: at `5a4dc46`. Rounds 88 to 95: at `fb76fcb`. Rounds 115 to 117 in full: at `7050d6a`.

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
