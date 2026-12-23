# Round 113: approved 2026-12-23, not built

Five items, one build, each behind its own switch (`_113`). Mockups: canvas "Nuvio C: Round 113" (https://claude.ai/artifact/JbT5MMtKZAY6PJQbfKeHXV). Delete this file once built.
Not in this round (parked by the owner): Home rows editor, renaming, row shapes, ranked rows, moving the fixed rows. Their boards are on the same canvas, notes in project doc `round113-plan`.
Paths are under `app/src/main/java/com/nuvio/tv/`.

## 1. New episode count in Continue Watching (board "Continue Watching A")
- Badge "New Episode" becomes "3 new"; "New Season" becomes "New season · 4". One new episode keeps today's words. Same badge place and colours. Hero line gets " · 3 new episodes".
- New = aired, not watched, no specials, aired after the last watch. Never count future or undated episodes.
- Data: aired episodes are already kept for the watched ticks (`cwBadgeEpisodeCache`), so no new requests. Nothing cached yet = today's words, the number joins when it is known.
- Labels are made in two places: `ui/components/ContinueWatchingSection.kt` (`nextUpBadgeText`) and `ui/screens/home/ModernHomeModels.kt` (`buildContinueWatchingItem`). Carry the count in `NextUpInfo`; check the saved copy in `data/local` reads old entries without it.
- Must work for Nuvio-Sync-only profiles, per profile. Watching or marking an episode lowers the number.

## 2. Episode search in the ratings graph (boards 1 to 4 under "Episode search")
- No new button. The graph button keeps its place and icon; its label becomes "Ratings and search" (`nuvio_c_graph_button`). Owner turned down "Episodes" and a tenth button.
- `ui/screens/detail/NuvioCSeriesGraph.kt` stays exactly as it is (episode card, best / lowest, SEASON AVERAGES, AVG row, colour key, IMDb / Mine). No thumbnail. Only a search field is added, top right: x 526 dp, y 24 dp, 394 x 42 dp.
- Opening: focus on the graph as today; Up from its top row goes to the field (keep the way to IMDb / Mine). The keyboard opens on OK, not on focus.
- Typing swaps the graph for results: three per row, still, "S4 E9", name, Watched. No match = one line saying so. Empty field = the graph again.
- Matching: a number = that episode in every season, then the one with that running number; s4e9 / 4x09 = that one; words = all in the name, accents ignored; 80 at most. The old rules and tests: `git fetch --shallow-since=2026-11-10 origin nuvio-c`, then `git show c53d24e0^:app/src/main/java/com/nuvio/tv/ui/screens/detail/NuvioCEpisodeFind.kt` (`nuvioCFindEpisodes`) and `NuvioCRound43Test`.
- OK on a result plays it by the graph's own way out (`leaveGraph(); episodeClick(ep)` in `MetaDetailsScreen.kt`); hold OK = the episode menu the graph already opens. Back from the player or Sources = that episode on the page. Back in results = the graph, Back again = the button.
- The button shows only when ratings are on today (`nuvioCGraphAvailable`). With ratings off or missing, still show it: search field and results only.
- Second way in: "Find an episode" in the hold-OK menu of a season (`seasonOptionsDialogSeason`).
- Why round 43's Find broke: it replaced the season and episode rows in place, changed season while focus was still being restored, and season tabs refuse focus during that restore; as the last item of the row it also pushed the selected tab out of the list. So: never touch the season row, never change season before leaving the layer.
- Test as pure rules: where focus goes on open, Up, OK, Back and after return, for season tabs and for season posters, one season, specials, 30+ seasons. Real focus only shows on the TV.

## 3. Square source badges (board "Source badges")
- `BadgeChipShape` in `ui/components/StreamBadgeChips.kt`: 6 dp to 2 dp, as in `NuvioCBadge69.kt`. Covers image, label and size badges in Sources and the player's panel. Badge packs unchanged.

## 4. More skip sources (board "Skip sources in your order")
- Add to `data/repository/SkipIntroRepository.kt` beside IntroDB, AniSkip and Anime Skip:
  - SkipDB: GET `https://api.skipdb.tv/api/segments?imdb_id=&season=&episode=&duration=` (leave season and episode out for a film; duration in seconds, optional). No key, 120 a minute. Answer: `segments` with intro, recap, outro, preview, each null or `start_ms`, `end_ms`, `match`, `confidence`. Ignore `match` "out-of-range".
  - TheIntroDB: GET `https://api.theintrodb.org/v4/media?imdb_id=&season=&episode=` (also `tmdb_id`, `tvdb_id`, `duration_ms`). No key to read, daily limit: on 429 wait as `Retry-After` says. Answer: lists `intro`, `recap`, `credits`, `preview`; a missing start = 0, a missing end on credits = end of the file.
- Choosing, for each part on its own (intro, recap, ending): chapters inside the file first, as today; then times two sources agree on (start and end within 8 s); then the highest source in the list. Default order: SkipDB, TheIntroDB, IntroDB, AniSkip, Anime Skip. Ignore `preview`.
- Ask all at once, 4 s each, a slow or failing one never holds back the others. Memory only: no saved copy of merged times (SkipDB's data licence, ODbL plus its own terms). Credit both in `ui/screens/settings/LicensesAttributionsScreen.kt`.
- Films: keep the rule that skipping credits stops at a post-credits scene; only IntroDB knows those.
- Settings > Playback > skip section (`PlaybackSkipSegmentsSection`): "Skip sources" page with "Go with the majority" (on), each source with a switch, and move with the app's own `ui/components/TvReorderList.kt`. Per profile, synced with the fork settings.
- Measured 2026-12-23, intros on 48 episodes of 16 popular shows: IntroDB 38, TheIntroDB 39, SkipDB 46, any 46. At least two agreed on 37. Each was outvoted twice.

## 5. Auto skip intro for this session only
- The player's button and More switch change this sitting only: it carries on to the next episodes and ends when the player closes. Settings > Playback stays the default and is never written from the player.
- Today `nuvioCToggleAutoSkipIntro` in `PlayerViewModel.kt` saves the setting and also turns Skip Intro on for good. Keep both in the player instead; the settings observer in `PlayerRuntimeControllerObservers.kt` must not overwrite the choice when another setting changes.

## Check on the TV
- Search: from tabs and from posters, play a result in another season, Back from Sources and from the player; long show; one-season show.
- Count: a show with several new episodes, one new, a new season; the number drops after watching.
- Skip: a show IntroDB lacks (The Bear S1 E2 has only SkipDB); auto skip off again after leaving the player.
