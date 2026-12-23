# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-23. Published: round 107 (run 51222651174). Round 108 is approved (title in accent, all five settings moves) and on the branch, tested but NOT published: the owner wants one update together with the next session's work, so the next release build carries both. The full test suite has 12 failures in official's tests that no fork round 107 file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 108.
- Round 106 (canvas "Nuvio C: Round 106"): 16 switches ending in `_106` in `NuvioCFeatures.kt`, each with what it does and what Off gives. Rules and tests: `core/nuvioc/NuvioCRound106Rules.kt`.
- Round 107: 16 switches ending in `_107`, same rule. Rules and tests: `core/nuvioc/NuvioCRound107Rules.kt`.
- Not done from the round 106 list: splitting the Library and player screen state. The fast-moving part (position) is already separate, so the gain is small and the merge risk is not.
- Taste is called Insights on screen; the code keeps the name Taste.
- Prism is called Modern on screen; the code keeps the name Prism. Official's Modern sidebar code stays, unreachable.
- Round 96 fast start stays off at owner's request (`STARTUP_FAST_96`).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (round 108)
- Cold start after clearing the cache: ratings and badges slide in on the first slide. Off: `FEATURED_FIRST_108`.
- Loading: no jump of the logo between source search and player; words slide up; ratings line.
- Filmography: opening and closing the biography is smooth; Down / Up between photo, pills and posters; closing returns to the photo.
- Content warnings: controls or a panel, then back: they return without the entrance. Gliding on Cast, Reviews, Companies, Trailers.
- Episode row after the player: no slide after focus lands (Fixed and Gliding).
- Settings: Layout > Sidebar (page switches at the end), Poster Card (Focus movement first), Trailers; Playback > Audio (languages first, passthrough low). Off: `SETTINGS_ORDER_108`.

## Still to check on the TV (round 107), riskiest first
- Home: sidebar Home once, then open and leave titles from deep rows: focus stays on the poster (Fixed and Gliding, carousel on).
- HDR10 file on DV Auto: badge says HDR10, dim still works; DV file and DV7 remux still say DOLBY VISION.
- Trailer: idle full screen takes OK / Left / Right / Back like the trailer button; Sources and Back: it carries on after about a second; nothing after a film was played.
- Episode row right after the player: Left / Right at once stays in the row.
- Gliding in filmography, episodes, Collection, More like this, Library, Explore: no jumps, held keys keep up.
- Insights: ratings count with MDBList / Simkl only accounts and against the sites; New shows tile and page; 1, 2, 3 faces.
- Onn 4K Pro: carousel to Continue Watching. If still uneven, take a perfetto trace over adb.
- Buffering just after the start: read Diagnostics > Last playback > Last rebuffer right after it happens.

## Still to check on the TV (round 106)
- Add-on subtitles by default: the built-in one stays, then the add-on one takes over with no blank gap; a pick of your own, or Off, works at once during the wait. Off: `SUB_HOLD_106`.
- Sidebar icon: not cropped by the TV edge (TCL, Samsung, onn); Left grows it into the menu smoothly; the profile picker still opens and closes well; clear of titles and Settings (round 107: bigger, higher). Off: `PILL_HIGHER_107`.
- Focus movement > Gliding (Layout > Poster Card): ring and glow travel with no flicker, held Left / Right keeps up, posters that expand, Continue Watching in every card style, labels on; second profile keeps its own choice.
- Insights: nothing clipped in Overview (three rows per list), hours and days bars level.
- Filmography: guest parts show S1 E3; Sort, Movies / Shows; Back from a title lands on it; opening and closing the biography.
- Loading: logo breathes, text small and still, hand-over from the source search. HDR: the sync message never flashes bright.

## Still to check on the TV (round 105 + beta.9)
- Back from the player to a show's details: lands on the episode just watched, page scrolls normally (beta.9 and our code both touch this). Then film: focus on Play.
- Cast page and back: Information and Reviews are there, scrolling down works. Off: `DETAIL_SCROLL_RELEASE_105`.
- Player on the TCL, 4K HDR: opening the controls is as smooth as before; content warnings stay 10 s, fade at once when the controls open, logo follows.
- Subtitles: Default source Add-on: built-in shows first, then the add-on one takes over and syncs; your own pick is never replaced; second profile keeps its own setting.
- Modern (Prism) sidebar: old Modern users land on it; open / close smooth; profile switch fades with no spinner; wrong PIN or a failed switch returns.
- Search: typing a title shows top results quickly and focus lands on them. Featured carousel on a cold start: badges and taglines arrive, no empty line.
- Profile screen: background doesn't swap by itself. Explore > Reset hidden picks shows Done. Watch Party switches.

## Still to check on the TV (round 104)
- SDR file (e.g. a 1080p web release): OSD badge shows no DOLBY VISION / HDR, controls and subtitles at full brightness. A real DV file still shows DOLBY VISION and dims; a DV7 remux on Auto still plays.

## Still to check on the TV (earlier builds)
- DV converter: Playback > Dolby Vision Handling back on Auto; a DV Profile 7 remux (e.g. `DoVi 7.6 (MEL)`) should play instead of the NO_EXCEEDS_CAPABILITIES error; Diagnostics > Last playback should show DV Bridge Ready. If Auto still fails, try Convert to DV8.1; owner asked for official behaviour only, no rescue or diagnostics tweaks yet.
- Rounds 97 to 103: see this file at commit `5a4dc46`.
- Older checks (88 to 95): see this file at commit `fb76fcb`.

## Open ideas (not approved)
- Rebrand (new name and logo) on hold at owner's request. Soundbar wake-up during loading (Arc arc.8): owner said leave it out.
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, on-device seek thumbnails, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
