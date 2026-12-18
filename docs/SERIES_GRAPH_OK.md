# Series graph: OK on an episode opens the episode menu (planned, not built)

Asked 2026-12-18. Status: approved 2026-12-18, not built. No mockups needed (owner's call).

## What changes
- Today OK on an episode cell in the ratings graph does nothing (`NuvioCSeriesGraph.kt`, key handler: "OK on an episode does nothing"). OK on the IMDb / Mine toggle keeps flipping it.
- New: OK on a cell opens the same episode menu that holding OK on an episode opens on the details page (official `EpisodeOptionsOverlay.kt`). Nothing new to learn and no accidental playback while browsing the grid.
- That menu already has: episode backdrop (blurred for unwatched episodes when "blur unwatched" is on), the episode synopsis, IMDb rating, Play / Resume, Start from beginning, Play manually, Mark watched / unwatched, rewatch marks, comments, Left / Right to the previous / next episode.
- The graph's right panel stays slim as it is (S · E · aired, title, rating chip, compare line, best / lowest). No synopsis added there (owner's pick); the synopsis is one press away in the menu, which also keeps spoilers out of the grid.

## How (for the builder)
- The menu lives inside `EpisodesSection.kt` (`optionsEpisode` state, callbacks from `MetaDetailsScreen.kt`). Lift the callbacks so `MetaDetailsScreen.kt` can open the same overlay from the graph (call site near `NuvioCSeriesGraphOverlay(`), passing the episode from `meta.videos` for the focused cell. No copy of the menu.
- Graph gets an `onEpisodeOk(season, episode)` parameter; the layer stays one focus target (no per-cell focus nodes).
- Menu stacks over the graph (both are Dialogs). Back closes the menu and lands on the same cell.
- Mark watched from the menu: the graph's watched dot updates at once (it already reads `episodeProgressMap` / `watchedEpisodes`).
- Rating in the menu stays IMDb even when the graph shows Mine.
- One switch, `GRAPH_OK_MENU` (on), off = today's behaviour. Works on Nuvio-Sync-only profiles; nothing new stored.
- Test: `NuvioCSeriesGraphTest` (or the existing graph test) for cell to episode mapping, including shows with missing episodes and specials.

## Owner's answers (2026-12-18)
1. Play from the graph, then Back from the player: land on the details page at that episode, like today's focus-return rules. The graph does not reopen.
2. Left / Right inside the menu: as official (stays within the season). When the menu closes, the graph's focus moves to the episode the menu ended on.
3. Unaired episodes: OK opens the menu with Play greyed, as on details.
