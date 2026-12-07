# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-07 (round 76)

## Where things stand
- Branch `nuvio-c` = round 76 on official `1.2.0-beta.5` (upstream checked 2026-12-07: nothing newer).
- Round 76 (owner asks 2026-12-07, canvas "Nuvio C: Round 76"): nine switches in the `// ---- Round 76 ----` block: next episode ready early (`NEXT_EARLY_76`), details episode cards and backdrop lighter (`EPISODE_CARD_LEAN_76`, `BACKDROP_MODULATE_76`), Modern OSD accent tabs / chips / marks (`OSD_ACCENT_TABS_76`), crew out of the OSD Cast tab (`OSD_CAST_NO_CREW_76`), Fullscreen Hero Backdrop once (`HERO_BACKDROP_ONCE_76`), Reviews tab start and entry (`REVIEWS_TAB_START_76`, `REVIEWS_ENTRY_76`), parental guide colours (`PARENTAL_COLOURS_76`). Details in FORK_CHANGES.md.
- Decided, not built: carousel streamer / studio logo (owner wants to see real logos first; option A on the canvas is the lead), start-up left as is (fixed waits only ~2.3 s), MDBList cache and PR #5068 preloads set aside.
- Round 75 / 74: see FORK_CHANGES.md. Official's own Calendar (PR #4945) stays out; ours stays.
- CI builds only when started by hand: `gh workflow run nuvio-c.yml -R savantguarded/NuvioTV --ref nuvio-c -f force=true`.
- Local: compiled and tested this session (NuvioC*, Calendar*, Search*).

## Known gaps (owner accepted)
- Collection covers / backdrops reload on a cold start when their host is slow; owner chose not to add caching.
- Awards come from Wikidata only (patchy for shows and new titles); OMDb declined by the owner.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Search: the in-memory MDBList ratings shortcut from upstream dev is still missing (ratings load one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.
- With no hourly build there is no automatic issue when upstream edits OSD files: check upstream at the start of each session (step 2 below).

## Still to check on the TV
- Round 76: Next mid-episode (after ~1 min of play) starts the next episode in ~1–2 s with no searching card (adb: `NuvioCNextUp` lines "Kept N sources", "Unlocked the next pick ahead", "Next uses the kept list"); near the end of a long episode a refresh line; Modern OSD Details tabs: focus solid accent, selected white; Sources chips: selected white once focus leaves the row; Cast tab without directors / writers, Crew starts with the creators; Reviews: switching tab shows the first review, entering from above lands on the open tab; parental guide severities in yellow / orange / red; details series page scroll feels lighter (trace before / after if unsure).
- Round 75: Modern Search shows a strip of the next row after the results load (labels follow Modern Home's setting); Subtitles: same gap under BUILT IN and ADD-ONS, built-in rows "Track N"; Modern group pill / More focus circle flush with the pill edge; open a show from Continue Watching, go Up to the season tabs and Down again: one press lands on the episodes (if not, turn on `DETAIL_FOCUS_LOG` and trace).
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
