# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-10 (round 78 + official 1.2.0-beta.6 merge)

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.6` merged + rounds 77 and 78 (both compiled and tested in this build; `NuvioC*`, `Calendar*`, `Search*` tests pass). GitHub build started by hand after the push.
- Merge (owner's picks 2026-12-10): our Calendar kept, official's Calendar / premieres code left out again; official's Trakt snapshot engine taken (our Calendar reads watched / dropped shows from it); official In Library badge on by default as official ships it; season-switch slide and focus fix taken with our round 67 / 75 guards; synopsis Read more sizing, paused hero trailer hold, hero index clamp taken; our idle hero auto-advance kept (official loop when off); search cursor fix combined with our empty-query guard. Official locale files' Calendar strings that clashed with ours were dropped (ours win).
- Round 78 (canvas "Nuvio C: Round 78"): Extended calendar, Coming Soon filters, Digital release wording, reminder pop-up rows, month motion, art fallbacks, Chapters official content, one panel heading size, premieres in Continue Watching. Details in FORK_CHANGES.md.
- README rewritten (fork features only, official credit), pushed 2026-12-10.
- CI builds only when started by hand: `gh workflow run nuvio-c.yml -R savantguarded/NuvioTV --ref nuvio-c -f force=true`. Pushing does not start it.

## Known gaps (owner accepted)
- Home Upcoming cards keep the Continue Watching card's own placeholder for missing art, not the round 78 title card (titles that close to release nearly always have art).
- Collection covers / backdrops reload on a cold start when their host is slow; owner chose not to add caching.
- Awards come from Wikidata only (patchy for shows and new titles); OMDb declined by the owner.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Search: the in-memory MDBList ratings shortcut from upstream dev is still missing (ratings load one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.
- With no hourly build there is no automatic issue when upstream edits OSD files: check upstream at the start of each session (step 2 below).

## Still to check on the TV
- Round 78: Calendar settings: Extended off leaves only show episodes, on shows Films / lists / MDBList / Coming Soon rows; How picky / Leave out genres / Show open official dialogs and the Coming Soon row shows a title count after the refresh; reminder pop-up: OK on a row opens details, no Film button, See all only with "and N more", dates no longer cut; month view: focused day grows, month slides, selected day outlined while in the day panel, nothing clipped; a far-off belled film with no art shows the accent title card (side card, cells, pop-up), poster-only titles show the poster whole; Chapters panel rows (play mark, accent title, time left); panel headings the same size in Subtitles, Sources, Episodes, Chapters, Watch Party; a new show's episode 1 in Continue Watching; In Library badges on posters; Trakt-based Calendar entries still appear (new Trakt engine).
- Round 77: Search row title reads "Movies · results for “dune”" only on the focused row; Starring under the 4-line synopsis, next row still peeks, nothing shifts with TMDB enrichment off; logos fill spare top space, never closer than 24 dp to the top; More like this from Trakt has 8+ titles ("Powered by Trakt · TMDB"); pause screen over a bright frame; profile glow subtler; stream list starts on "Last played"; Refine multi-picks, Origin headers, count by Done; Tonight, Spin similar, Recent spins.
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
2. Upstream check: `git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`. Newer than `1.2.0-beta.6`? Scan it for new servers / hosts / secrets, then merge it first. Every conflict goes to the owner before anything is kept or dropped.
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
