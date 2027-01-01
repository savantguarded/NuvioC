# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2027-01-01. Round 138 is the newest build. The full suite has 12 failures in official's own tests; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Round 138 (project docs `round138-plan`, `subtitle-sync-speed-plan`): 14 switches ending in `_138`, tests `NuvioCRound138Test.kt`, `NuvioCSync138Test.kt`, `NuvioCSyncRetry138Test.kt`. Owner: auto skip failed while the Skip Intro button showed; which fault he met is not proven. The player's switch is per show on purpose, Settings is for all shows. Loading the film WHILE the frame rate is read was left for later: needs timings from the TV.
- Round 137 (switches ending in `_137`, tests `NuvioCRound137Test.kt`). Continue Watching left scrolled after playback: cause not found by reading, `CW_FIRST_137` corrects the row whatever the cause.
- Round 136 (`SEEKR_136`, project doc `seek-pictures-ahead-plan`): seek pictures from Seekr, own key under Integrations, per profile. Used within 2 s of the film's length; where the TV can make none, up to 10 s. Not yet tried with a real key. Limit: nothing made while a film plays, playback never slowed.
- Round 134: the owner did not like the Settings and pop-up overhaul of rounds 131 to 133. Settings files, wording and reorder lists are those of commit `5b50bf4`, the code of the overhaul is gone (in git before this round). Don't bring it back unasked.
- Round 133 (canvas "Nuvio C: Round 133", project doc `round133-plan`): switches ending in `_133`, tests `NuvioCRound133Test.kt`. Owner disliked the Sports page of its own: off behind `LIVE_TABS_133`. Owner's rule: Diagnostics shows official's lines only, add none.
- Round 131: beta.11 merged. The library mark looks at every connected list on the details page only.
- Rounds 129 to 132: `_129`, `_131`, `_132`. Live TV's decoder is kept over a stall (`setForegroundMode`). NEVER copy the video picture (PixelCopy): it froze this TV in round 82.
- Round 128 (canvas "Nuvio C: Round 128"): 6 switches ending in `_128`, tests `NuvioCRound128Test.kt`. Owner's rule for the queue, new: playing something else never clears it; every title keeps its own (ten at most), synced under `queues_128` / `auto_intros_128` (the old single copies are still read). A title is found under any of its ids, IMDb and TMDB looked up once in the player: that a changed id lost queues after a restart is reasoned, not seen.
- Round 125 (canvas "Nuvio C: Round 125"): 15 switches ending in `_125`, tests `NuvioCRound125Test.kt`. The thicker " · " has no switch: it is drawn in the font files (`res/font`), so a font added or updated later needs it again. IntroHater passes on other sources' times too: only `community` rows count, or a source would agree with itself.
- Keep `NOTICE.md` (credits the licences need).
- Poster ring 3 wide (`POSTER_RING_134`); a dark line inside it was tried and disliked.
- Largest screen function 9,493 of Android's 10,000 (details package): new code there goes in its own part.
- Round 116, causes NOT PROVEN: the skipped first source, the pause after a few seconds.
- Branch `nuvio-c` = official `1.2.0-beta.11` (merged 2026-12-29) + every fork round through 138.
- Older rounds: switches end in the round's number, each with what it does in `NuvioCFeatures.kt`; rules and tests `NuvioCRound<number>*`.
- Prism is called Modern on screen; official's Modern sidebar code stays, unreachable.
- Tests that fail by chance on a slow runner, not from a fork change: `CalendarRefresherTest.aShowGone...` (reads the saved file before it is written) and two in `SearchDiscoverModernTest`. Rerun.
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut.

## Still to check on the TV (round 138)
- Opening: black, profiles fade in, nothing flashes; logo after the pick. One profile without a PIN: logo while Home loads.
- Auto skip On for a show, close, resume, next episode: skips each time, note for 2.5 s, no button; Off stays Off. Also recap, a party, mpv.
- Next: one page to the picture, no flash, Back while it searches. Second play of a file with frame rate matching: quicker.
- Open episode reviews (menu, and from the ratings graph): highlight on Episode, then the first review. Seekr, TVDB: Back lands on their row.
- Emoji in HDR dimmed, with and without styled subtitles.
- Default source Add-on, 4K file: built-in lines (text, picture) show until the add-on one takes over, never both. No early pause, else `SYNC_SOON_138` off. Next episode: synced soon after the picture.

## Still to check on the TV (round 137)
- Featured, Down and Up again, on Normal, Cinematic and Dominant Color: no line across the screen, no dip to black, smooth.
- Continue Watching: play the last card, come back, on Fixed and Gliding: first card in full view.
- Seek picture: 240 x 135 always, with and without a Seekr key. Round 136 (Seekr): list at `e8673f6`.

## Still to check on the TV (rounds 133 and 134)
- Poster ring and its 2% growth (`POSTER_GROW_135`), also with a held key, on Home, See all, Library, Search, Continue Watching, episodes, Fixed and Gliding: clear, not cut at the first card or top row.
- Sports on Fixed: the highlighted row stands still down to the last one, also with a held key, nothing cut above it; on Gliding the ring travels.
- Live TV: tabs only on OK, Today / Filter between them and Multiview, Left to the sidebar, Back; Open on; the player's Guide button.
- Held keys in Channels, Guide, Sports, the player's lists, Fixed and Gliding. Sports: nothing jumps; each new sport; Filter.
- Rounds 131 and 132, still open: beta.11 details colours and glass, first add-on subtitle, HDR dim, player's More / Info / Queue and focus after, seek bar, ratings on bright pictures.

## Still to check on the TV (earlier builds: see this file at the commit)
- Round 132: `0e057d7`. Round 130: `b6e4f7c`. Rounds 128 and 129: `d5a427b`. Rounds 125 and 126: `86f6715`. Round 124: `012b795`. Round 123: `28645b1`. Round 122: `65cd0e0`. Round 121: `34fde22`. Round 120: `1eea0e7`. Round 119, beta.10: `7ad0cbb`. Rounds 112 to 118: `4c851cd`.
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
