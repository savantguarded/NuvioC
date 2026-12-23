# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-23. Round 110 built after rounds 108 and 109 (run 51238632781); see the latest release for what is published. The full test suite has 12 failures in official's tests that no fork file touches; the publishing tests (NuvioC, Calendar, Search) are the gate.

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.9` (merged 2026-12-22) + every fork round through 110.
- Round 110 (canvas "Nuvio C: Concierge round 110", decisions in project doc `concierge-build-status`): 8 switches ending in `_110`. The Concierge page itself was rewritten without a switch (`CONCIERGE_109` off = no page). Tests: `NuvioCRound110Test.kt`.
- Round 109: Concierge, switches `CONCIERGE_109`, `CONCIERGE_HOME_109`, `SIDEBAR_ORDER_109`. Design, tests and numbers: project doc `concierge-v3-proposal`. Tests: `NuvioCRound109Test.kt`. Age limits do not exist in the app, so Concierge has none.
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

## Still to check on the TV (rounds 109 and 110), riskiest first
- Concierge page: opens on the first card from Home and from the sidebar; Up / Down keeps your place in each row; back from a title lands on it; held keys keep up; the last rows are not cut.
- After "Not today" / a rating the next card takes focus. "You watched these" opens the rating box on OK.
- First open after the update chooses again (about a minute, no old picks shown); tomorrow's set differs; hidden gems are ones IMDb agrees with.
- Home bar: 190 dp, name "Handpicked for ...", hero centred at the size of the others; Upcoming and the row under it unaffected.
- Cast circles: the ring travels (`GLIDE_STEADY_110`: per drawn frame; the cause was suspected, not proven). Also Reviews, Companies, Trailers.
- Sidebar Modern: compact rows in the 8 to 10 page case; round icon's edge smooth over a light picture, and no flash when it starts to open.
- Information: film with many awards, show, title with none (stacked), more than three lines of services ("+N more").
- Carousel: no badges, no lone bar, block still sits right. Details badges unchanged. Filmography tabs with numbers.
- Home stays smooth 3 to 4 minutes after start (the daily set is made then). A profile with no history: Pick five you love.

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

## Still to check on the TV (earlier builds)
- Rounds 104 to 106 and beta.9: see this file at commit `d5b60db`. DV Profile 7 remuxes on Auto are the riskiest.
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
