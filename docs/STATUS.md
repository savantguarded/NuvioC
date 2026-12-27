# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-27. Round 126 is the build after rounds 123 to 125 (run 52023995556). The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 127 (fixes, no switches): round 126 broke every Continue Watching synopsis: the premiere lookup held the start-up queue's turn and asked for one again inside it, so everything behind it waited forever. The queue now lets a job in twice; test in `NuvioCRound126Test.kt`.
- Round 126 (feedback on 123 and 125, no canvas): 10 switches ending in `_126`, tests `NuvioCRound126Test.kt`. Details opening: `HERO_LIGHT_126` drops the theme and fonts round 123 loaded in the first frame, one whole-page redraw less, no placeholder flash. Found by reading, not measured. Also `ROW_RETURN_126`: reasoned, not reproduced.
- Round 125 (canvas "Nuvio C: Round 125"): 15 switches ending in `_125`, tests `NuvioCRound125Test.kt`. The thicker " · " has no switch: it is drawn in the font files (`res/font`), so a font added or updated later needs it again. IntroHater passes on other sources' times too: only `community` rows count, or a source would agree with itself. Finding channels for games: faster by reasoning, not measured on a TV.
- Round 124 (canvas "Nuvio C: Round 124", project doc `round124-plan`): 7 switches ending in `_124`, tests `NuvioCRound124Test.kt`. "+3" top left on Continue Watching, official's own tags untouched; with shuffle it stands by the shuffle icon. Concierge chooses again once after the update. Causes read from the code, not measured on a TV.
- Round 123 (canvas "Nuvio C: Details redesign"): 6 switches ending in `_123`, tests `NuvioCRound123Test.kt`. Details hero and Featured carousel in one look. Chosen without asking: the next-episode countdown sits with the genre pills; the shade keeps the theme's colour (the mock tinted it per title); real font weights only in the hero, carousel and row titles.
- Round 122 (canvas "Nuvio C: Round 122", plan in project doc `round122-plan`): 10 switches ending in `_122`, tests `NuvioCRound122Test.kt`. Strong, not proven: Concierge to Home on Fade (both pages stood for 300 ms and shared one focus requester).
- More, Info and Queue are windows of their own (Dialog). Whether to move them into the player: decide on Diagnostics, "Last player opening", from the TCL.
- Queue: a film's card waits for the credits or the last 15 s; a show uses the Next episode card's own moment. A queue made in another title goes after a minute of play.
- Concierge's `rows()` was cut up in round 124 (`Shelf`, `moods`, `because`): check it is under 10,000 in the next APK.
- Round 118 (canvas "Nuvio C: Round 118"): ten switches ending in `_118`. Without a switch: the details page, player and player events cut into parts (see Performance in FORK_CHANGES), On top gone from Multiview, credits moved from README and comments to `NOTICE.md` (the licences need them: keep that file).
- Proven for 118: the details page, the player and its event handler are all under Android's 10,000 limit in the released APK (largest screen function 9,493 since round 119, in the details package: little room left, so new code there goes in its own part). Not proven: smoothness on a TV, and why Upcoming was skipped (two causes reasoned, both fixed).
- Round 116, causes NOT PROVEN: the skipped first source, the pause after a few seconds. Ask for Diagnostics first (Last skipped source, Last rebuffer).
- Branch `nuvio-c` = official `1.2.0-beta.10` (merged 2026-12-24) + every fork round through 125.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 124)
- Home opens as fast as before; "+3" on landscape, poster and wide cards, with and without shuffle, right after a start and after watching one.
- Concierge first thing in the morning: whole page at once. A day when none was made ahead: rows come one after the other, nothing jumps. Two profiles side by side. Rate one, look the next day.
- On this day (films only), Watch it again, From the people behind. No short films.
- Sidebar settings: move a page (OK, Up / Down, OK), Back cancels, the menu follows at once; Insights off and on; the three style cards on pure black.
- The fade under headers: Library, Explore, See all, a folder, Activity, Calendar list. No focused poster under it.

## Still to check on the TV (round 126)
- Details: opening a few films and shows, first one after a start too; Down from the top on a film and a show; cast page and Back, several times.
- Seven-line synopsis with a tall logo and a two-line tagline; its highlight. A belled premiere on Home.

## Still to check on the TV (round 125)
- Sidebar opened and closed on every page, all three styles: back on the same item.
- Live TV: Sports with a provider (channels appear one by one, at once on a second visit), Down from each tab, long names, moving a favourite, a followed team's bell.
- Queue count, the Watch Party panel with 1 and 4 people, Episodes next to the other panels, the trailer logo.

## Still to check on the TV (earlier builds: see this file at the commit)
- Round 124: above. Round 123: `28645b1`. Round 122: `65cd0e0`. Round 121: `34fde22`. Round 120: `1eea0e7`. Round 119, beta.10: `7ad0cbb`. Rounds 112 to 118: `4c851cd`.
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
