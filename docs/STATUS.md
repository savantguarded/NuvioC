# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-03 (round 70)

## Where things stand
- Branch `nuvio-c` = round 70 on official `1.2.0-beta.4`. No newer official release (checked 2026-12-03).
- Round 70 (plan: project doc claude/round70-build-plan.md, canvas "Nuvio C: Round 70"): every item built in one build, each behind its own switch in the `// ---- Round 70 ----` block; details in FORK_CHANGES.md. Fit (Top) / Fill (Top) removed (switch gone; `PlayerAspectScaleUtils.kt` matches official again).
- Local: `compileFullDebugKotlin` clean; `NuvioC*` + `Calendar*` tests all pass (711, new `NuvioCRound70Test` 21; the round 69 aspect test was removed with the feature).
- Built: forced GitHub build of 2026-12-03 (run 47064764853) released `1.2.0-beta.4+nuvioc`.
- Session notes: Maven Central answered 429 all session; builds went through a session-only Google mirror (not in the repo).

## Shipped "switched on" with gaps (owner chose: ship and flag)
- Search: Modern hero, focus-follow, cached meta call and row memory are in. Not done: trailer in the Search hero, and Home's catalog settings (hidden / order / names) applied to Search rows. Search rows keep their official order.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only; mpv and built-in tracks are not remembered.
- Compact rail: shows on pages other than Home too (it only knows "top of Home"; elsewhere it counts as top).
- Watch Party rows use tiles only where the panel uses its shared button.
- Saved Fill (Top) falls back to Slight zoom (my choice; Fit (Top) falls back to Original).

## Still to check on the TV
- Reviews: tab line never jumps, placeholders then cards, Trakt first; rating chip colours; Most liked / Newest (IMDb newest really newest); dates "12 Mar 2025"; focus to the first card after a sort; reader text size; Review sources setting with Trakt greyed when not connected.
- Player panels: all nine as tiles, 3.5 rows then scroll, focus grow not clipped, no Close buttons, Sources bottom-left, Episodes / Chapters bottom-right; focus order exactly as before (checklist per panel).
- Message spot top-centre (night mode and sync notes, one at a time, dimmed in HDR); "Already synced" then sync on second press; sync remembered when replaying the same file and subtitle (and not for another profile).
- HUD 300 dp readable; seek block gap and subtitle lift; badges 14 dp; post-play synopsis 4 lines with the logo.
- Sidebars: Fade pill readable over bright posters, accent profile pill; Compact rail only at the top of Home.
- Details: Where to watch line (check a title on Netflix and a rent-only one); white company logos visible; tagline 13 sp; focus back on the episode after playback; back from a filmography lands where official puts it.
- Home hero language and no dot after the age rating; profile picture per link, left edge fade, column alignment (14 dp is a guess), Manage Profiles edit badge and clock; splash logo plus genres (only checkable on the TV); Roulette has no shorts.
- Search hero (backdrop, title block, follows focus after a pause, no slower typing).
- Calendar month: posters never over the date, "+N", readable in short cells; list synopsis 12 sp; an old film with a new 4K / digital date no longer listed.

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
