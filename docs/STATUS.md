# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-04 (round 74)

## Where things stand
- Branch `nuvio-c` = round 74 on official `1.2.0-beta.5` (merged this round; 32 conflicts, every keep / drop decided by the owner, list in the merge commit).
- Round 74 (plan: project doc claude/round74-build-plan.md, canvas "Nuvio C: Round 74"): beta.5 merge plus 15 items, each behind its own switch in the `// ---- Round 74 ----` block; details in FORK_CHANGES.md.
- Official's own Calendar (PR #4945, in beta.5) is left out; ours stays. Its data models and the add-on meta schedule call came in with the merge and are unused.
- Details episodes row = official beta.5's (season slide, Left / Right past the end changes season) with the fork's focus-return guards (`EPISODE_ROW_V74`, off = round 73 row).
- CI builds only when started by hand (hourly schedule retired): `gh workflow run nuvio-c.yml -R savantguarded/NuvioTV --ref nuvio-c -f force=true`.
- Local: compiled and tested this session (NuvioC*, Calendar*, Search*, plus Home / details / episodes / MDBList / IMDb tests): all pass.

## Known gaps (owner accepted)
- Collection covers / backdrops reload on a cold start when their host is slow; owner chose not to add caching.
- Awards come from Wikidata only (patchy for shows and new titles); OMDb declined by the owner.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Search: the in-memory MDBList ratings shortcut from upstream dev is still missing (ratings load one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.
- With no hourly build there is no automatic issue when upstream edits OSD files: check upstream at the start of each session (step 2 below).

## Still to check on the TV
- Details: focus back on the right episode after playback, after Sources, after a season change; season slide and Left / Right past the row's end.
- Panels: all slide and fade like Sources; card / rows darker (option B); Episodes panel official size on our card; Subtitles rows, headings, chips, sync footer wording; Details panel hides the controls, person view never clips (See more / See less, Known For); More on its own circle.
- Badges read 1080p / 720p; Search Modern hero synopsis like Home; Fade sidebar names bigger; HUD text smaller.
- Details Information shows after leaving a page early (More like this) and coming back.
- Sync subtitles to audio after an auto sync to embedded subtitles: first press says so, second press syncs to the audio.
- Classic poster cards (official light card) still show the focus ring and glow.

## Open ideas (not approved for building)
- Play in Incognito (round 69 item 19, paused).
- Optional focus prefetch for the quality line; seek thumbnails on the device; per-show episode ordering; MDBList call growth during playback.
- Watchly C lives in its own repo, not here.

## Start of every build session
1. Read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md` and this file.
2. Upstream check: `git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`. Newer than `1.2.0-beta.5`? Scan it for new servers / hosts / secrets, then merge it first. Every conflict goes to the owner before anything is kept or dropped.
3. Environment and commands: `docs/ARCHITECTURE.md` section 7. Attach the repo with push access, clone `nuvio-c`. Maven Central (repo.maven.apache.org) answers 429 in Claude sessions: put a Gradle init script in the home Gradle folder (init.d) that points it at Google's official mirror `https://maven-central.storage-download.googleapis.com/maven2/` (worked 2026-12-04, session only, nothing in the repo). Compile and tests need `--max-workers=1` and at most `-Xmx4g` (the shell is killed above ~6 GB).

## End of every build session
1. Compile, run `NuvioC*` and `Calendar*` tests, then a manual GitHub build (no hourly build any more).
2. Update `docs/FORK_CHANGES.md` and `docs/ARCHITECTURE.md` if anything changed, rewrite this file, run `scripts/check-docs.py`, commit with the code.

## Standing rules (owner)
- Mockups before building anything new; no dead space or clipping in designs.
- An approved round is built in full in one build; if something can't be done, say so before building.
- Every tweak behind its own switch; never touch decoder selection.
- Works for Nuvio-Sync-only profiles; personal data strictly per profile.
- Always build on the newest fork code. During builds, wait quietly and report once.
