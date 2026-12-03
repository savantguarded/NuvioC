# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-03 (round 71)

## Where things stand
- Branch `nuvio-c` = round 71 on official `1.2.0-beta.4`. No newer official release (checked 2026-12-03).
- Round 71 (plan: project doc claude/round71-build-plan.md, canvas "Nuvio C: Round 71"): fixes after installing round 70, all in one build, each behind its own switch in the `// ---- Round 71 ----` block; details in FORK_CHANGES.md.
- Search is now upstream PR #4981 (draft, Search part only). Discover keeps its pre-PR code. Adapted to beta.4 (no MDBList cached-ratings shortcut, one poster-labels setting). The PR's Search tests run with ours. If upstream merges the PR (or a changed version), take theirs and drop ours.
- Local: `compileFullDebugKotlin` clean; `NuvioC*`, `Calendar*`, `Search*`, settings / layout tests pass (789; `CalendarRefresherTest.aShowGoneFromASourceReadInFullLeavesTheCalendar` failed once in the big run and passed alone: flaky, watch it).
- Built: forced GitHub build of 2026-12-03 (run 47111242764) released `1.2.0-beta.4+nuvioc`.
- Session notes: Maven Central answered 429; local builds used a session-only Google mirror (not in the repo).

## Known gaps (owner accepted)
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Upstream PR #4945 (Calendar) reuses our Calendar file names; if it lands, stop and ask before merging.
- Search: the in-memory MDBList ratings shortcut from upstream dev is missing on beta.4 (ratings still load, one call later).

## Still to check on the TV
- Panels: every panel except Stream info and More the same height and at the same level; Subtitles / Audio / Sources left, the rest right; accent ring on focus, nothing clipped (first, last, longest row); focus order as before; Skip Intro gone while a panel is open and back after; Sources cards look like official (badges on top, Playing pill); Watch Party readable; Stream info lines fit.
- Badges back to 12 dp with the bigger logos; Home carousel line in the synopsis colour.
- Fade sidebar: no lines when closed; focus tint + grow, current page in accent. Compact: same colours; the rail hides once you scroll down on Library, Search, Calendar, Roulette, Settings (420 / 1080 of the screen is the cut-off: tune if it feels early or late).
- Reviews: TMDB wordmark; Down lands on the open tab; Up from networks / production lands on the last card; empty episode reviews never trap focus; "Review Sources".
- Where to watch without the credit; Roulette start cards without halo; profile shade smooth on dark posters.
- Episode focus after playback (now waits until the card really holds focus; if it still slips, one adb session with `DETAIL_FOCUS_LOG`).
- Search (PR #4981): typing speed, results in Modern layout (hero, trailer if Home trailers are on), Back from a title to the same card, Settings › Layout › Search layout. Discover unchanged.
- Calendar month: posters bottom-left like PR #4945, "+N" after them.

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
