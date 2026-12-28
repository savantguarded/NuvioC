# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-28. Round 130 is the newest build. The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 130 (no canvas; project doc `seek-pictures-ahead-plan`): 5 switches ending in `_130`, tests `NuvioCRound130Test.kt`. Owner's limit for seek pictures: nothing made while a film plays, playback never slowed. Details buttons: causes found by reading (late buttons pushing each other, icons read after the first frame), not seen on a TV.
- Round 129 (canvas "Nuvio C: Round 129"): 13 switches ending in `_129`, tests `NuvioCRound129Test.kt`. Handpicked with three titles: two faults found by reading (watched picks not replaced; facts of one profile's picks thrown out by another's build), which one hit the owner not known. Live TV's last picture: the decoder is kept over a stall (`setForegroundMode`); after an error it goes, so the TCL may still turn black. NEVER copy the video picture (PixelCopy): it froze this TV in round 82.
- Audio dropouts in films: left out for now (owner). What is known: project doc `round129-plan`, item 8.
- Round 128 (canvas "Nuvio C: Round 128"): 6 switches ending in `_128`, tests `NuvioCRound128Test.kt`. Owner's rule for the queue, new: playing something else never clears it; every title keeps its own (ten at most), synced under `queues_128` / `auto_intros_128` (the old single copies are still read). A title is found under any of its ids, IMDb and TMDB looked up once in the player: that a changed id lost queues after a restart is reasoned, not seen. Carousel: only the synopsis comes from the add-on; logo, pictures, facts and context line as before.
- Round 126 (feedback on 123 and 125, no canvas): 10 switches ending in `_126`, tests `NuvioCRound126Test.kt`. Details opening: `HERO_LIGHT_126` drops the theme and fonts round 123 loaded in the first frame, one whole-page redraw less, no placeholder flash. Found by reading, not measured. Also `ROW_RETURN_126`: reasoned, not reproduced.
- Round 125 (canvas "Nuvio C: Round 125"): 15 switches ending in `_125`, tests `NuvioCRound125Test.kt`. The thicker " · " has no switch: it is drawn in the font files (`res/font`), so a font added or updated later needs it again. IntroHater passes on other sources' times too: only `community` rows count, or a source would agree with itself. Finding channels for games: faster by reasoning, not measured on a TV.
- More, Info and Queue are windows of their own (Dialog). Whether to move them into the player: decide on Diagnostics, "Last player opening", from the TCL.
- Queue: a film's card waits for the credits or the last 15 s; a show uses the Next episode card's own moment.
- Round 118 (canvas "Nuvio C: Round 118"): ten switches ending in `_118`. Without a switch: the details page, player and player events cut into parts (see Performance in FORK_CHANGES), On top gone from Multiview, credits moved from README and comments to `NOTICE.md` (the licences need them: keep that file).
- Proven for 118: the details page, the player and its event handler are all under Android's 10,000 limit in the released APK (largest screen function 9,493 since round 119, in the details package: little room left, so new code there goes in its own part). Not proven: smoothness on a TV, and why Upcoming was skipped (two causes reasoned, both fixed).
- Round 116, causes NOT PROVEN: the skipped first source, the pause after a few seconds. Ask for Diagnostics first (Last skipped source, Last rebuffer).
- Branch `nuvio-c` = official `1.2.0-beta.10` (merged 2026-12-24) + every fork round through 130.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 130)
- Seek pictures: seek, leave, come back (there at once); same film from another link; pause 20 s, then Up for the next chapter; Play during a pause starts as fast as before; a finished film's are gone.
- Details: first opening of films and shows after a start: buttons in one go, Right pressed at once. Concierge: left and opened again; Back from a title keeps the order.

## Still to check on the TV (round 129)
- Skip Intro: smooth fill, focused and not. Stream info: Back with its button on the side and in More.
- Handpicked shows five on every profile. Concierge on a profile whose page is not made yet.
- Live TV: Sports as the opening page; cable out for 20 s; Guide's day button; a reminder's OK on Home, in Live TV and over a film.

## Still to check on the TV (round 128)
- Queue: made on one title, another played for a while, the TV app closed or updated, then the first one resumed; the same on the second TV; two titles with a queue each. Diagnostics, "Queues".
- Explore from the sidebar: first visit after a start (blank cards, one fade), then again (posters there at once). The result's pills on a bright picture.
- Carousel: synopsis equals the details page's, first slide after the update too, quick paging. Filmography: focus ring at the top and foot of the posters.

## Still to check on the TV (earlier builds: see this file at the commit)
- Rounds 125 and 126: `86f6715`. Round 124: `012b795`. Round 123: `28645b1`. Round 122: `65cd0e0`. Round 121: `34fde22`. Round 120: `1eea0e7`. Round 119, beta.10: `7ad0cbb`. Rounds 112 to 118: `4c851cd`.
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
