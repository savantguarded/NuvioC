# Nuvio C status

Rewrite this file at the end of every build session (do not append). History lives in git log.

Updated: 2026-12-01 (round 69b)

## Where things stand
- Branch `nuvio-c` = round 69 on official `1.2.0-beta.4`. No newer official release (checked 2026-11-30).
- Round 69b (2026-12-01, owner feedback after installing 69; built without mockups this once, by request): Fade sidebar crash, Fit (Top) on ExoPlayer, panel scale / Details keys / Known For, sync pill over the seek bar, player buttons editor rework, Comments fixes + Comments sources setting, profile column at the top. Details in FORK_CHANGES.md. Tests: 688 + `NuvioCRound69bTest` all pass.
- Round 69 (plan: project doc claude/round69-build-plan.md, canvas "Nuvio C: Round 69"): every approved item built in one build (17 no change, 19 Incognito paused), plus two owner asks: pause screen after 8 s (`PAUSE_IDLE_8S`) and never over the HUD (`PAUSE_IDLE_NOT_OVER_HUD`). Details in FORK_CHANGES.md.
- Local: `compileFullDebugKotlin` clean; `NuvioC*` + `Calendar*` tests all pass (688, new `NuvioCRound69Test` 18). Seven older tests updated for intended round 69 changes (SDR badge, TorBox row without plan, sidebar_fade synced key, series episode order, calendar lines read via `synopsisLines68`, featured tag test).
- Built: forced GitHub build of 2026-11-30 (run 46530151728) compiled and released `1.2.0-beta.4+nuvioc` with all three optional patches.
- Maven Central answered 429 for the first ~40 minutes of the session; retries got through.

## Not verified here (check on the TV / next session)
- IMDb review call (caching.graphql.imdb.com) could not be reached from the build session (proxy 403); schema written from IMDb's web client. A failure only drops the IMDb tab. TMDB reviews untested live too (key is a build secret).
- Sidebar Fade frame times on the TCL C655 and onn 4K Pro: not measured (no adb here). Perfetto slices "NuvioC sidebar open" / "close" are in place.
- Focus fixes (item 5) changed from code reading only; `DETAIL_FOCUS_LOG` (off) stays the fallback for one adb session.
- "OSD idle" read as the pause screen (the controls already hide after 8 s). If the owner meant the after-seek hide (3 s), that is `NuvioCOsdTimeout`.

## Still to check on the TV
- Round 69b: Fade sidebar opens without crashing; Fit (Top) / Fill (Top) on ExoPlayer (log tag NuvioCAspect if not); panel text smaller and the same in all five; Right from About to the tabs; See More then one Back to the list; Known For whole; sync pill above the seek bar; editor row matches the player; Comments: sources appear one by one, logos, episode picker, sort dropdown, Up from Info onto the cards, Comments sources setting; profile circles from the top.
- Calendar Open Film / Open Show visible without scrolling; profile screen no hard left edge, no Add Profile at start-up; HUD one column above the seek bar; pause screen 8 s and not while the HUD shows.
- Service Health Working / Down only, TorBox address only (status page decides), TVmaze Working.
- Focus: closing playback lands on the episode (also after auto Next, far-right episode); back from a filmography lands on the person (far right too).
- Roulette Refine pill, full reel both sides, 2.8 s spin, halo not cut; hero without status word; Featured without UP NEXT tag.
- Details: no empty gap on new titles; badges 12 dp outlined, 4K filled, OSD size soft-filled, SDR, series from the episode before the latest.
- Player: logo while seeking, thin seek bar on focus, sync pill quiet; all Modern panels in the new card with focus exactly as before (checklist per panel), Crew tab; Fit (Top) / Fill (Top) on ExoPlayer and mpv.
- Taste On this day and fallbacks; bar labels under their bars; Comments tabs / sort / paging / spoilers / focus; player buttons editor both styles; Sidebar Fade smooth and readable over bright posters; shuffle setting on the other TV.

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
