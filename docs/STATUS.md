# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-03 (round 73)

## Where things stand
- Branch `nuvio-c` = round 73 on official `1.2.0-beta.4`. No newer official release (checked 2026-12-03).
- Round 73 (plan: project doc claude/round73-build-plan.md, mockup in chat: panels option A): fixes after installing round 72, all in one build, each behind its own switch in the `// ---- Round 73 ----` block; details in FORK_CHANGES.md.
- Sidebar style Modern = official's Modern sidebar again (no Compact rail, no fork tweaks). The Compact rail code stays, unused.
- Profile shade = round 69's shade again (the last one without banding), with the box edge hidden by the shade. Round 70's picture mask and round 71 / 72 noise are bypassed by `PROFILE_SHADE_V73`.
- Search is our own code (from upstream PR #4981, Search part only): Modern and Default layouts. Do not track the PR.
- Local: NOT compiled or tested this session (Maven Central answered 429 / could not resolve for 40+ min on a cold cache); the owner chose to let the GitHub build compile it. Next session: run `NuvioC*` (new `NuvioCRound73Test`), `Calendar*`, `Search*` first, and look into the Maven Central blocking (see open ideas).

## Known gaps (owner accepted)
- Rounds 72 and 73 not tested locally.
- Collection covers / backdrops reload on a cold start when their host is slow (the host's no-store header keeps them out of the image cache); owner chose not to add caching.
- Awards come from Wikidata only (patchy for shows and new titles); OMDb declined by the owner.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Upstream PR #4945 (Calendar) reuses our Calendar file names; if it lands, stop and ask before merging.
- Search: the in-memory MDBList ratings shortcut from upstream dev is missing on beta.4 (ratings still load, one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.

## Still to check on the TV
- Modern sidebar looks and moves exactly like official's; Fade: highlight and grow arrive together on a fast held Down.
- Reviews: held or single Left on the first card stays on it.
- Search Default: normal-size posters.
- Library MDBList Watched: names instead of IDs (they fill in once TMDB answers, then stay).
- Modern panels: bottom on the seek bar line, same size; dark rows readable over white scenes; HDR dim kept.
- Details Information / Awards: a title that came up thin fills in on the next visit.
- Profile screen / splash: no vertical banding; no line at the picture's left edge (Percy Jackson).

## Open ideas (not approved for building)
- Play in Incognito (round 69 item 19, paused; board 12 keeps the thinking).
- Optional focus prefetch for the quality line; seek thumbnails on the device; per-show episode ordering; MDBList call growth during playback.
- Watchly C lives in its own repo, not here.
- Owner wants the local Maven Central blocking looked into (cold cache in each fresh session; a cached Gradle dependency archive or a permitted mirror are candidates).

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
