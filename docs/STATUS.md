# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-29. Round 132 (Settings look and wording, Live TV without tabs, Featured colours, player windows) is the newest build. The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 132 (canvas "Nuvio C: Round 132", project doc `round132-plan`): 13 switches ending in `_132`, tests `NuvioCRound132Test.kt`. Settings wording: official's rows in `scripts/nuvio-c-settings-words.txt` (run `scripts/nuvio-c-wording.py`), ours in `strings_nuvio_c*.xml`; no full stop after a line. Rail flash: cause read, not traced. More, Info and Queue are no longer Android windows: whether it is faster, ask for Diagnostics, "Last player opening", from the TCL.
- Round 131 (canvas "Nuvio C: Round 131", project doc `round131-plan`): beta.11 merged, 12 switches ending in `_131`, tests `NuvioCRound131Test.kt`. Official's Background Mode and sidebar glass (None / Dark / Light, on our Modern sidebar) are in, defaults keep our look. The library mark looks at every connected list on the details page only, not on Home posters. Library order: owner says fine again, nothing changed. Causes of the slow start and the second subtitle found by reading, not measured.
- New Settings (canvas "Nuvio C: Settings", project doc `settings-revamp-plan`): only where rows are shown changed; stored keys and sync did not. Player buttons editor keeps its own look.
- Round 130 (no canvas; project doc `seek-pictures-ahead-plan`): 5 switches ending in `_130`, tests `NuvioCRound130Test.kt`. Owner's limit for seek pictures: nothing made while a film plays, playback never slowed. Details buttons: causes found by reading (late buttons pushing each other, icons read after the first frame), not seen on a TV.
- Round 129 (canvas "Nuvio C: Round 129"): 13 switches ending in `_129`, tests `NuvioCRound129Test.kt`. Handpicked with three titles: two faults found by reading (watched picks not replaced; facts of one profile's picks thrown out by another's build), which one hit the owner not known. Live TV's last picture: the decoder is kept over a stall (`setForegroundMode`); after an error it goes, so the TCL may still turn black. NEVER copy the video picture (PixelCopy): it froze this TV in round 82.
- Audio dropouts in films: left out for now (owner), see project doc `round129-plan`.
- Round 128 (canvas "Nuvio C: Round 128"): 6 switches ending in `_128`, tests `NuvioCRound128Test.kt`. Owner's rule for the queue, new: playing something else never clears it; every title keeps its own (ten at most), synced under `queues_128` / `auto_intros_128` (the old single copies are still read). A title is found under any of its ids, IMDb and TMDB looked up once in the player: that a changed id lost queues after a restart is reasoned, not seen. Carousel: only the synopsis comes from the add-on; logo, pictures, facts and context line as before.
- Round 125 (canvas "Nuvio C: Round 125"): 15 switches ending in `_125`, tests `NuvioCRound125Test.kt`. The thicker " · " has no switch: it is drawn in the font files (`res/font`), so a font added or updated later needs it again. IntroHater passes on other sources' times too: only `community` rows count, or a source would agree with itself.
- Keep `NOTICE.md` (credits the licences need).
- Largest screen function 9,493 of Android's 10,000 (details package): new code there goes in its own part.
- Round 116, causes NOT PROVEN: the skipped first source, the pause after a few seconds. Ask for Diagnostics first (Last skipped source, Last rebuffer).
- Branch `nuvio-c` = official `1.2.0-beta.11` (merged 2026-12-29) + every fork round through 132.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Prism is called Modern on screen; official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut.

## Still to check on the TV (round 132)
- Home on Featured with Cinematic and Dominant Color: no edge above Continue Watching, slides, rows further down, trailer, sidebar open.
- Settings: panels and lines on every page, no flash of the left list, moved rows, Usenet closed. Sidebar: Sports on / off and order.
- Live TV: Show as guide / list, Back, Left to the sidebar; Sports: OK, hold OK, the player's Guide button. Fixed and Gliding.
- Player: More, Info, Queue: open, Back, focus returns; Queue's Search with the keyboard; HDR dim. Seek bar with chapters and without.
- Details, bright pictures with a colour: ratings readable, also over a trailer. Insights title line.

## Still to check on the TV (round 131)
- Sports: every game type (F1, UFC, hidden scores), Up to the tabs, Right past Filter, OK and hold OK; fast scrolling keeps the ring in its list. Left while watching: smooth on the first and later presses.
- A film's start: Diagnostics, "Last film start"; the first add-on's subtitle is the one taken; a coloured subtitle on HDR.
- beta.11: details page with a background colour, Library, sidebar glass Light on Home and over a bright picture.
- Settings: every group and page with the remote, Back to the same row, Find a setting, New tags, lists you reorder; pop-ups: rings not cut, long names, the player's lists.

## Still to check on the TV (earlier builds: see this file at the commit)
- Round 130: `b6e4f7c`. Rounds 128 and 129: `d5a427b`. Rounds 125 and 126: `86f6715`. Round 124: `012b795`. Round 123: `28645b1`. Round 122: `65cd0e0`. Round 121: `34fde22`. Round 120: `1eea0e7`. Round 119, beta.10: `7ad0cbb`. Rounds 112 to 118: `4c851cd`.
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
