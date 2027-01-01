# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2027-01-01. Round 140 is the newest build. The full suite has 12 failures in official's own tests; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 140 (project doc `round140-plan`; `_140`, `NuvioCRound140Test.kt`). First subtitle add-on taken when it answers (the order counted add-ons without subtitles); cloud files numbered from their names; specials can be hidden; episode search above the seasons, off the ratings page; Concierge picks, page and bar. 545 switches only the fork's own files used are gone (script-made, no behaviour change meant): a new fault in something old may come from there, compare with the commit before.
- Settings texts: `scripts/nuvio-c-wording.py --check` runs in CI and fails on a full stop. Run the script after every upstream merge.
- Round 139 (project doc `round139-plan`; `_139`, `NuvioCRound139Test.kt`). Owner uses threshold 100% and wants no ending marker to skip or start anything (can be wrong, or a scene follows); the Skip Ending button stays.
- Round 138 (project docs `round138-plan`, `subtitle-sync-speed-plan`): 15 switches ending in `_138`, tests `NuvioCRound138Test.kt`, `NuvioCSync138Test.kt`, `NuvioCSyncRetry138Test.kt`. Owner: auto skip failed while the Skip Intro button showed; which fault he met is not proven. The player's switch is per show on purpose, Settings is for all shows. Loading the film WHILE the frame rate is read was left for later: needs timings from the TV.
- Round 136 (`SEEKR_136`, project doc `seek-pictures-ahead-plan`): seek pictures from Seekr, own key under Integrations, per profile. Used within 2 s of the film's length; where the TV can make none, up to 10 s.
- Round 134: the owner did not like the Settings and pop-up overhaul of rounds 131 to 133. Settings files, wording and reorder lists are those of commit `5b50bf4`, the code of the overhaul is gone (in git before this round). Don't bring it back unasked.
- Round 133 (canvas "Nuvio C: Round 133", project doc `round133-plan`): switches ending in `_133`, tests `NuvioCRound133Test.kt`. Owner's rule: Diagnostics shows official's lines only, add none.
- Round 131: beta.11 merged. The library mark looks at every connected list on the details page only.
- Rounds 129 to 132: `_129`, `_131`, `_132`. Live TV's decoder is kept over a stall (`setForegroundMode`). NEVER copy the video picture (PixelCopy): it froze this TV in round 82.
- Round 128 (canvas "Nuvio C: Round 128"): 6 switches ending in `_128`, tests `NuvioCRound128Test.kt`. Owner's rule for the queue, new: playing something else never clears it; every title keeps its own (ten at most), synced under `queues_128` / `auto_intros_128`. A title is found under any of its ids, IMDb and TMDB looked up once in the player: that a changed id lost queues after a restart is reasoned, not seen.
- Round 125 (canvas "Nuvio C: Round 125"): 15 switches ending in `_125`, tests `NuvioCRound125Test.kt`. The thicker " · " is drawn in the font files (`res/font`): a new font needs it again. IntroHater passes on other sources' times too: only `community` rows count, or a source would agree with itself.
- Keep `NOTICE.md` (credits the licences need).
- Poster ring 3 wide (`POSTER_RING_134`); a dark line inside it was tried and disliked.
- Largest screen function 9,493 of Android's 10,000 (details package): new code there goes in its own part.
- Round 116, causes NOT PROVEN: the skipped first source, the pause after a few seconds.
- Releases are made on official `1.2.0` (= beta.11, new number only). `sort -V` puts it BEFORE its betas: look for it by name. Branch `nuvio-c` = `1.2.0-beta.11` + every fork round through 140.
- Older rounds: switches end in the round's number (`NuvioCFeatures.kt`); rules and tests `NuvioCRound<number>*`.
- Prism is called Modern on screen; official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut.

## Still to check on the TV (round 140)
- Episode search: Down from Play lands on the seasons, Up from them on Search; keyboard's Search = first result; Back from the player = that result, Back again = the list as it was. With season posters, a one-season show, 500+ episodes.
- Concierge: first opening chooses everything again (RULES 140) and takes longer; tiles, top row, last row without a gap; bar: Left on the first pick = sidebar.
- Cloud library film: no S1E1, resumes. Default source Add-on with the first add-on slow.

## Still to check on the TV (round 139)
- Episode with an ending marker, 100%: plays to its last second, then the next; "Still watching" still asks. Recap skips with the intro. Warnings 6 s, 2 s after the controls.

## Still to check on the TV (round 138)
- Opening: black, profiles fade in, nothing flashes; logo after the pick. One profile without a PIN: logo while Home loads.
- Auto skip On for a show, close, resume, next episode: skips each time, note for 2.5 s, no button; Off stays Off. Also recap, a party, mpv.
- Next: one page to the picture, no flash, Back while it searches. Second play of a file with frame rate matching: quicker.
- Open episode reviews (menu, and from the ratings graph): highlight on Episode, then the first review. Seekr, TVDB: Back lands on their row.
- Emoji in HDR dimmed, with and without styled subtitles.
- Default source Add-on, 4K file: built-in lines (text, picture) show until the add-on one takes over, never both. No early pause. Next episode: synced soon after the picture.

## Still to check on the TV (earlier builds: see this file at the commit)
- Rounds 133, 134, 137: `e24463f`. Rounds 131, 136: `47742cd`. Round 132: `0e057d7`. Round 130: `b6e4f7c`. Rounds 128 and 129: `d5a427b`. Rounds 125 and 126: `86f6715`. Round 124: `012b795`. Round 123: `28645b1`. Round 122: `65cd0e0`. Round 121: `34fde22`. Round 120: `1eea0e7`. Round 119, beta.10: `7ad0cbb`. Rounds 112 to 118: `4c851cd`.
- Rounds 104 to 106 and beta.9: see this file at commit `d5b60db`. DV Profile 7 remuxes on Auto are the riskiest.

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
