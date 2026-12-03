# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-03 (round 72)

## Where things stand
- Branch `nuvio-c` = round 72 on official `1.2.0-beta.4`. No newer official release (checked 2026-12-03).
- Round 72 (plan: project doc claude/round72-build-plan.md, canvas "Nuvio C: Round 72"): fixes after installing round 71, all in one build, each behind its own switch in the `// ---- Round 72 ----` block; details in FORK_CHANGES.md.
- Search is our own code from now on (from upstream PR #4981, Search part only): Modern and Default layouts only. Do not track the PR any more.
- Local: NOT compiled or tested this session. Maven Central answered 429 for over an hour on a cold cache and the session-only mirror was not allowed, so the owner chose to let the GitHub build compile it. Next session: run `NuvioC*`, `Calendar*`, `Search*` and settings tests first (new `NuvioCRound72Test`; `SearchDiscoverModernTest` now expects Grid to read as Default).
- Built: forced GitHub build of 2026-12-03 (run 47137491210) released `1.2.0-beta.4+nuvioc` with all optional patches; it compiled cleanly on GitHub.

## Known gaps (owner accepted)
- Round 72 tests not run locally (see above).
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Upstream PR #4945 (Calendar) reuses our Calendar file names; if it lands, stop and ask before merging.
- Search: the in-memory MDBList ratings shortcut from upstream dev is missing on beta.4 (ratings still load, one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.
- Profile shade banding comes from the TV's own processing (the app's screenshot is smooth); round 72 is a cosmetic fix.

## Still to check on the TV
- Panels (Modern OSD): Sources, Episodes, Chapters, Details / Crew, Watch Party the same height and bottom line as Subtitles / Audio; 8 dp between rows; nothing clips (first, last, longest row); widths Episodes 460, Chapters 400, Watch Party 380, Sources 400; Stream info 400.
- HDR dim on every panel, badges (4K fill dims again), Stream info and the top messages.
- Reviews: TMDB logo the same size as the others (cards and reader); Down lands on the open tab.
- Compact sidebar hidden whenever a page has focus (Library, Search, Calendar, Roulette, Taste, Settings), no flash on scroll, highlight follows the rail's curve. Fade: 14 dp between pages, smooth glide.
- Search: Modern and Default only; Up from the first row in Default reaches the bar; "Home Content" name back; a saved Grid shows as Default.
- Profile screen / splash: banding lighter (smooth curve, coarser dither).

## Open ideas (not approved for building)
- Play in Incognito (round 69 item 19, paused; board 12 keeps the thinking).
- Optional focus prefetch for the quality line; seek thumbnails on the device; per-show episode ordering; MDBList call growth during playback.
- Watchly C lives in its own repo, not here.

## Start of every build session
1. Read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md` and this file.
2. Upstream check: `git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`. Newer than `1.2.0-beta.4`? Scan it for new servers / hosts / secrets, then merge it first. Every conflict goes to the owner before anything is kept or dropped.
3. Environment and commands: `docs/ARCHITECTURE.md` section 7. Attach the repo with push access, clone `nuvio-c`. Tests and compile need `--max-workers=1`. Maven Central often answers 429 on a cold cache: wait and retry.

## End of every build session
1. Compile, run `NuvioC*` and `Calendar*` tests, forced GitHub build.
2. Update `docs/FORK_CHANGES.md` and `docs/ARCHITECTURE.md` if anything changed, rewrite this file, run `scripts/check-docs.py`, commit with the code.

## Standing rules (owner)
- Mockups before building anything new; no dead space or clipping in designs.
- An approved round is built in full in one build; if something can't be done, say so before building.
- Every tweak behind its own switch; never touch decoder selection.
- Works for Nuvio-Sync-only profiles; personal data strictly per profile.
- Always build on the newest fork code. During builds, wait quietly and report once.
