# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-14 (round 84: Activity)

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.6` merged + rounds 77 to 84. No newer upstream tag on 2026-12-14. Round 84 was written without a local compile (fast path): the GitHub Tests job compiles and runs `NuvioC*`, `Calendar*`, `Search*` and publishes only when they pass.
- Round 84 = Activity only (owner's call 2026-12-14): sidebar page after Library, Library's Watched list retired for every source, play log on this TV, Hide / Remove (a Trakt rewatch removes only that play). Lens (lens-build-plan.md Part A) is still to build, as round 85; the Fade sidebar now holds 8 pages (one more fits).
- Round 83: seek knob 11 dp; pause screen line in the accent (HDR dim kept); Awards with the award name bold white and categories grey ("Festivals · Palme d'Or"); no "Rent · Buy" tag in Where to watch; Fade sidebar smaller (14 sp names, 36 dp rows, 8 dp gaps) and darker. Clean-up: Compact sidebar rail removed (owner's call), the unused Service health 67b switch and unused fork helpers / strings removed (list in FORK_CHANGES.md). The planned "unused string" (`nuvio_c_update_installing`) is used by the updater (full flavor), so it stays. Dropped by the owner: › arrow and See all card on Home rows.
- Round 82: pause screen freeze fixed (PixelCopy of the video surface stopped frames on the TCL); always the stronger shade; Dune-style boxed-in black logo parts no longer lifted; parental guide waits 5 s on HDR / DV for the TV's badge; Subtitles panel makes room for the "Synced to …" line and wraps it.
- Round 81: no "Movie" / "Series" flash in the hero while a collection loads; Search hero language from TMDB and Home's 8 dp gap; stats panel Memory on its own row (throttling joins CPU), tidy values, only the file name scrolls, same box; parental bar in the worst severity's colour; hero logos may rise to 12 dp from the top (synopsis stays 4 lines); Featured carousel tagline (else first sentence, 2 lines). Dropped by the owner: parental guide on the details page, 3-line synopsis, one-line meta, carousel slide marker, moving subtitles away from the stats panel.
- Repo renamed to `savantguarded/NuvioC` with a fork About line (2026-12-10). GitHub redirects the old name, so installed builds still update; new builds read the repository name themselves.
- Round 80: Starring on Modern Home with the Featured carousel on (rows hero only, not the carousel) and in Collections; Roulette Starring for IMDb-only picks; names comma-separated, smaller, grey; 80b: names 65%, whole names only, hero text 8 dp nearer the rows (logo room), no NEW tag in Refine, Last played / Same release pill bottom-right on stream cards; 80c: Starring line on the app font again. Details in FORK_CHANGES.md.
- Round 79: Last played saved at player start, Episodes panel heading, Starring option E, Home keeps cast names on catalog reload, Search hero on the 40 dp margin, Roulette Tonight removed, premieres only for saved or belled shows. Details in FORK_CHANGES.md.
- Round 78 + beta.6 merge (owner's picks 2026-12-10): our Calendar kept, official's Calendar / premieres code left out; official's Trakt snapshot engine taken; official In Library badge on by default (official hides it on the Library screen itself, by design); season-switch slide and focus fix, Read more sizing, paused hero trailer hold, hero index clamp taken; our idle hero auto-advance kept; search cursor fix with our empty-query guard.
- README lists fork features only (owner picked items 2026-12-10).
- CI builds only when started by hand: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true`. Pushing does not start it.

## Known gaps (owner accepted)
- Home Upcoming cards keep the Continue Watching card's own placeholder for missing art, not the round 78 title card (titles that close to release nearly always have art).
- Collection covers / backdrops reload on a cold start when their host is slow; owner chose not to add caching.
- Awards come from Wikidata only (patchy for shows and new titles); OMDb declined by the owner.
- Sync memory covers ExoPlayer add-on (sidecar) subtitles only.
- Search: the in-memory MDBList ratings shortcut from upstream dev is still missing (ratings load one call later). Discover / Classic-gradient prefs stay in `LayoutPreferenceDataStore.kt`, unused.
- With no hourly build there is no automatic issue when upstream edits OSD files: check upstream at the start of each session (step 2 below).

## Still to check on the TV
- Round 84 Activity: Settings > Layout > Sidebar "Show Activity in the sidebar" on; Activity sits right after Library; opens on today's newest play, rows look and move like Calendar's List (ring, no clipping at top / bottom, Right = side card buttons, Back = chips); stills on episodes (backdrop when TMDB has none); day headings with count and time; week line; filter and month jump; play an episode now, then its row shows "from <start>"; stop a film midway: progress bar, %, Resume; hold OK: Hide (Undo pill for 6 s, focus to the next row after), Remove asks first (rewatch text when watched twice on Trakt); Library picker has no Watched (Trakt, Simkl, Nuvio Sync profiles); a Nuvio-Sync-only profile shows its own plays; switching profile reloads the page.
- Round 83: seek bar knob visibly smaller, nothing above the bar moves on focus, still dimmed on HDR; pause screen played line in the accent, dimmed on HDR / DV, no freeze after a long pause; details Information on Dune: "Academy Awards" bold white, categories grey, one body per line, a festival winner reads "Festivals · Palme d'Or"; Where to watch has no "Rent · Buy" words, rent / buy services still after the streaming ones; Fade sidebar: smaller names, darker fade, hold Up / Down: fills never touch, glide as smooth, nothing clipped top or bottom.
- Round 82: pause and leave the pause screen up, then resume: picture keeps moving (TCL); shade always the darker one; Dune logo shows a black eclipse (My Spy still lifted); an HDR / DV title: parental guide appears ~5 s in, after the TV's badge, OSD logo after it; SDR: guide at once; Subtitles panel with short names and an add-on subtitle synced to embedded: "Synced to the embedded subtitles" on one line.
- Round 81: open a collection: no "Movie" / "Series" above the first row while it loads; Search hero shows the language (EN) and sits 8 dp nearer the rows; stats panel: CPU "9% (avg 16%) · 1.91 GHz", Memory row, nothing scrolls but the file name, box the same size; parental guide bar red / orange / yellow by the worst row; Home, Collections, Search logos bigger (up to 12 dp from the top, never under the clock) with 4 synopsis lines; Featured carousel: tagline in italics with quotes, or the synopsis's first sentence in up to 2 lines.
- Round 80: Starring line under the synopsis on Home rows (Featured carousel still without it) and in Collections; names grey, smaller, with commas; Roulette picks from the library show it too. 80b: names easier to read than the label, a long line drops a name instead of "…"; logos (square ones too) a little bigger, never nearer than 24 dp to the top; Refine has no NEW tags; stream list and player Sources show the accent pill bottom-right on the marked stream, nothing under it.
- Round 79: auto-played title shows "Last played" next time in the stream list and in the player's Sources; Episodes panel heading matches Sources / Chapters, no Close button; Starring line style E on Home, Search, Roulette and it stays on Home after returning from a title; Search hero logo / synopsis line up with the posters; no Tonight chip in Roulette; Continue Watching premieres only for library or belled shows.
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

## Start of every build session (fast path since round 83: no local SDK, Gradle or compile)
1. Read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md` and this file.
2. Upstream check: `git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`. Newer than `1.2.0-beta.6`? Scan it for new servers / hosts / secrets, then merge it first. Every conflict goes to the owner before anything is kept or dropped.
3. Shallow clone of `nuvio-c` only. Do NOT install the Android SDK or run Gradle in the session (about 40 min on its 2 cores); GitHub compiles and tests.

## End of every build session
1. Update `docs/FORK_CHANGES.md` / `docs/ARCHITECTURE.md` if anything changed, rewrite this file, run `python3 scripts/check-docs.py` (seconds), commit docs with the code, push.
2. Start the build: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true`. Its Tests job (`NuvioC*`, `Calendar*`, `Search*` + docs check) runs beside the APK build; the release is published only if the tests pass.
3. Watch it quietly (`gh run watch <id> -R savantguarded/NuvioC --exit-status`), report once. On a failure read `gh run view <id> --log-failed`, fix, push, run again. A local compile (ARCHITECTURE.md section 7) only if the CI log can't explain a failure.

## Standing rules (owner)
- Mockups before building anything new; no dead space or clipping in designs.
- An approved round is built in full in one build; if something can't be done, say so before building.
- Every tweak behind its own switch; never touch decoder selection.
- Works for Nuvio-Sync-only profiles; personal data strictly per profile.
- Always build on the newest fork code. During builds, wait quietly and report once.
