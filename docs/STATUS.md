# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-24. Published: merge of official beta.10 (run 51579836701), after round 119 (run 51550786513). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Merge of `1.2.0-beta.10` (2026-12-24), nothing of either side dropped. Ours on top of theirs, no switch: their dark side over the loading picture also stands under our 180 ms fade (`NuvioCLoadingShade`); their player rebuild waits while a second try or the next source is under way (`PlayerRuntimeControllerObservers.kt`); our list panel opens at once and says "Saving" only when saving.
- Live TV's background does its fading once at load, same look (`LIVE_BACKDROP_LIGHT_119`, `NuvioCLiveMelt119.kt`).
- Round 119 (canvas "Nuvio C: Round 119", plan in project doc `round119-plan`): 19 switches ending in `_119`. Tests: `NuvioCRound119Test.kt`, `NuvioCStreamInfo119Test.kt`. `MetaDetailsContent` lost 14 parameters without a switch; `DETAILS_PARTS_119` off reads them at the top again.
- Concierge's `rows()` is still over the 10,000 limit (10,858). It runs in the background once a day, so it slows nothing on screen; split it when next touched.
- Not proven for 119: that the details page is smoother (the cause was reasoned; Diagnostics, "Last details page" now names the slowest frame and what came in), and that Live TV's background is light enough on the TCL.
- Round 118 (canvas "Nuvio C: Round 118"): ten switches ending in `_118`. Without a switch: the details page, player and player events cut into parts (see Performance in FORK_CHANGES), On top gone from Multiview, credits moved from README and comments to `NOTICE.md` (the licences need them: keep that file). Tests: `NuvioCRound118Test.kt`.
- Proven for 118: the details page, the player and its event handler are all under Android's 10,000 limit in the released APK (largest screen function 9,493 since round 119, in the details package: little room left, so new code there goes in its own part). Not proven: smoothness on a TV, and why Upcoming was skipped (two causes reasoned, both fixed).
- Rounds 114 to 117: switches ending in the round's number. Sports asks ESPN one New York day at a time (ranges answer 400).
- Round 116, two causes NOT PROVEN: the skipped first source and the pause after a few seconds. Settings, Diagnostics shows Last skipped source, Last rebuffer and Last seek picture: ask for those first.
- Branch `nuvio-c` = official `1.2.0-beta.10` (merged 2026-12-24) + every fork round through 119.
- Round 112 (canvas "Nuvio C: Round 112"): switches ending in `_112`. Live TV changes, corners (6 / 10 / 16 dp in fork files) and " · " in place of the round dot have no switch. Tests: `NuvioCRound112Test.kt`, `NuvioCLiveTvTest.kt`.
- Round 113 (canvas "Nuvio C: Round 113"): five switches ending in `_113`. Tests: `NuvioCRound113Test.kt`.
- Not proven, only reasoned: smoothness of the details page and Live TV, the Cast focus fix, the profile text jump.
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

## Still to check on the TV (beta.10 merge)
- Opening and leaving details and folders: no flicker, no jump in light. Up from an episode lands on the season you are in. A Trakt list added from details.

## Still to check on the TV (round 119), riskiest first
- Details of a title never opened before, holding Down: smooth; ratings, reviews and more like this still fill in; then Settings, Diagnostics, Last details page.
- Search with Focus movement on Gliding and on Fixed: the row moves only past its edge, focus comes back from a title. Episode search and Concierge's four cards: the ring travels down.
- Live TV: held Down in Channels, Guide left and right, Sports cards, the list of days (Back closes it), the message, the background's weight.
- Seek: Up and Down between chapters; the next pictures come sooner. mpv and a Watch Party too.
- Concierge on two mornings in a row: other five at once, other subjects. A first visit: placeholders, then the page.
- Loading with and without ratings; Stream info with a long name, subtitles off, passthrough.

## Still to check on the TV (rounds 112 to 118)
- See this file at commit `4c851cd`.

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
