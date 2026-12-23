# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-23. Published: round 111 (Live TV, run 51353891354, third attempt), after round 110 (run 51324574753). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 111.
- Round 111 (canvas and walkthrough "Nuvio C: Live TV", plan in project doc `live-tv-plan`): Live TV, one switch `LIVE_TV_111`. Tests: `NuvioCLiveTvTest.kt`. Written without a provider to try it on: nothing in it has played a real stream yet.
- Live TV choices: own game finder instead of homelessbrian's (his is 2,256 lines); guide for kept groups only, three days; `com/nuvio/stalker/` copied unchanged, its film and series parts unused.
- Round 110 (canvas "Nuvio C: Concierge round 110", decisions in project doc `concierge-build-status`): 8 switches ending in `_110`. The Concierge page itself was rewritten without a switch (`CONCIERGE_109` off = no page). Tests: `NuvioCRound110Test.kt`.
- Round 109: Concierge, switches `CONCIERGE_109`, `CONCIERGE_HOME_109`, `SIDEBAR_ORDER_109`. Design, tests and numbers: project doc `concierge-v3-proposal`. Tests: `NuvioCRound109Test.kt`. Age limits do not exist in the app, so Concierge has none.
- Round 106 (canvas "Nuvio C: Round 106"): 16 switches ending in `_106` in `NuvioCFeatures.kt`, each with what it does and what Off gives. Rules and tests: `core/nuvioc/NuvioCRound106Rules.kt`.
- Round 107: 16 switches ending in `_107`, same rule. Rules and tests: `core/nuvioc/NuvioCRound107Rules.kt`.
- Not done from the round 106 list: splitting the Library and player screen state. The fast-moving part (position) is already separate, so the gain is small and the merge risk is not.
- Taste is called Insights on screen; the code keeps the name Taste.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Round 96 fast start stays off at owner's request (`STARTUP_FAST_96`).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Fixing the first is waiting on the owner; until then rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Approved, not built
- Round 113: full plan in `docs/ROUND_113.md` (new episode count, episode search in the ratings graph, square source badges, more skip sources, auto skip per session). Mockups are done and approved.
- Round 112 (Concierge front page, Live TV fixes, Stats, profiles) is being planned separately: project doc `round112-plan`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 111), riskiest first
- Add a provider on the TV and from a phone; a wrong login says so; a very long list imports without the app closing.
- Channel starts and changes: time to picture, sound on the soundbar after each change, HLS and TS, a drop moves to the next version.
- One-stream provider: changing channel is not refused; Multiview shows the refusal in that picture only.
- Multiview with two pictures on the TCL (four on the onn); sound follows the highlight, Dolby channels go quiet when left.
- Highlight: held keys stop at edges, Up lands on the open tab, Back from the player returns to the channel, dialogs give it back.
- Guide: long names, now line, the last cell's ring; Sports: right channel for each game; reminders over another page.
- Memory after an hour, Match frame rate, sleep timer, Home button and back.

## Still to check on the TV (rounds 109 and 110), riskiest first
- Concierge page: opens on the first card from Home and from the sidebar; Up / Down keeps your place in each row; back from a title lands on it; held keys keep up; the last rows are not cut.
- After "Not today" / a rating the next card takes focus. "You watched these" opens the rating box on OK.
- First open after the update chooses again (about a minute, no old picks shown); tomorrow's set differs; hidden gems are ones IMDb agrees with.
- Home bar: 190 dp, name "Handpicked for ...", hero centred at the size of the others; Upcoming and the row under it unaffected.
- Cast circles: the ring travels (`GLIDE_STEADY_110`: per drawn frame; the cause was suspected, not proven). Also Reviews, Companies, Trailers.
- Sidebar Modern: compact rows in the 8 to 10 page case; round icon's edge smooth over a light picture, and no flash when it starts to open.
- Information: film with many awards, show, title with none (stacked), more than three lines of services ("+N more").
- Carousel: no badges, no lone bar, block still sits right. Details badges unchanged. Filmography tabs with numbers.
- Home stays smooth 3 to 4 minutes after start (the daily set is made then). A profile with no history: Pick five you love.

## Still to check on the TV (earlier builds)
- Rounds 107 and 108: see this file at commit `8b0605d`.
- Rounds 104 to 106 and beta.9: see this file at commit `d5b60db`. DV Profile 7 remuxes on Auto are the riskiest.
- Rounds 97 to 103: see this file at commit `5a4dc46`.
- Older checks (88 to 95): see this file at commit `fb76fcb`.

## Open ideas (not approved)
- Home rows editor (rename, shape, ranked rows, moving fixed rows): parked 2026-12-23, project doc `round113-plan`.
- Rebrand (new name and logo) on hold at owner's request. Soundbar wake-up during loading (Arc arc.8): owner said leave it out.
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, on-device seek thumbnails, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
