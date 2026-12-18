# Nuvio C status

Rewrite this file at the end of every build session (do not append, keep it short). History lives in git log.

Updated: 2026-12-18. Rounds 93 to 96 built and published (`1.2.0-beta.8+nuvioc`, run 50355125095, tests passed). Docs trimmed, README rewritten, beta.7 merge log removed (kept picks summarised in FORK_CHANGES).

## Where things stand
- Branch `nuvio-c` = official `1.2.0-beta.8` (merged 2026-12-17) + every fork round through 96. No newer official release as of 2026-12-18.
- Last build: 93 Activity late clearlogo; 94 Explore alignment, All filters, See all markers, Pool kept; 95 add-to-lists panel and Library slim bar; 96 faster Home after a profile pick (`STARTUP_FAST_96`).
- Branch `round85-explore` may still be on GitHub (the proxy can't delete branches).
- CI: `gh workflow run nuvio-c.yml -R savantguarded/NuvioC --ref nuvio-c -f force=true` (pushing does not start it). Test-only: add `-f publish=false -f all_tests=true`.

## Approved, not built
- Series graph: OK on an episode opens the details episode menu; graph panel stays slim (plan `docs/SERIES_GRAPH_OK.md`).

## Known gaps (owner accepted)
- Explore: See all keeps loaded poster data in memory; seen memory 30 days per profile; age ratings are US; Play on a show starts S1E1 on the sources screen.
- Home Upcoming cards use the Continue Watching placeholder for missing art; collection covers reload on a slow cold start.
- Awards from Wikidata only; sync memory covers ExoPlayer add-on subtitles only.
- Search lacks upstream's in-memory MDBList ratings shortcut; Discover / Classic-gradient prefs unused in `LayoutPreferenceDataStore.kt`.

## Still to check on the TV (this build)
- 96: Home about 1 to 2 s after pressing a profile (was 5+ s), cold and warm, no early stutter (TCL first); adb `NuvioCStartup` "Home settled after N ms" under 1 s. Stutter: switch `STARTUP_FAST_96` off.
- 95 panel: tabs on top with the Library source first, focus on its first list, Up reaches tabs, past five lists the box scrolls ("N more lists below"), tabs and Save never move, no cut rings.
- 95 Library: title line with Saved / Cloud right, one bar, Up from the first row reaches the bar at the top, held keys stop at bar ends and grid edges, nothing clipped.
- 94: Explore start column spans the card; All filters solid with aligned columns; See all ticks on watched films, bookmarks on library titles; Pool kept after leaving and a restart.
- 93: Activity side card fades in a late clearlogo without scrolling away.
- Earlier builds (88 to 92: carousel order and last set, profile weather pill, Watch Party panel, OSD About): see this file at commit `3d9bd97` if one needs rechecking.

## Open ideas (not approved)
- Details parental guide (parked, canvas "Nuvio C: Carousel C2 and parental guide"), Service Health 429 / timeout counter, Play in Incognito, on-device seek thumbnails, per-show episode order.

## Session routine (no local SDK, Gradle or compile)
- Start: read `docs/ARCHITECTURE.md`, `docs/FORK_CHANGES.md`, this file; check upstream tags (`git ls-remote --tags https://github.com/NuvioMedia/NuvioTV`), merge a newer one first, every conflict to the owner.
- End: update docs in the same commit, `python3 scripts/check-docs.py`, pull and rebase on `nuvio-c` (never force-push), push, start the build, watch quietly, report once.

## Standing rules (owner)
- Mockups first; no dead space or clipping. Approved rounds ship whole in one build.
- Every tweak behind its own switch; never touch decoder selection. Works for Nuvio-Sync-only profiles; personal data strictly per profile.
