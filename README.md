# Nuvio C

A personal Android TV fork of [Nuvio TV](https://github.com/NuvioMedia/NuvioTV): everything in the official app, plus daily picks, Live TV, a deeper calendar, viewing stats and a reworked player.

**[Download the latest release](https://github.com/savantguarded/NuvioC/releases/latest)** · Based on official 1.2.0-beta.9

- Installs beside the official app and updates itself from this repository.
- Your Nuvio account, add-ons and integrations work as before.
- Built and tuned for real TVs with as little as 2 GB of memory.

## Headline features

| | |
|---|---|
| **Concierge** | Films and shows picked for each profile every day, each with the reason why. Has its own page and a bar on Home. |
| **Explore** | Build a pick from genre, theme, year, rating, language, runtime and more, then shuffle one or see them all. Filters can be saved. |
| **Live TV** *(new)* | Bring your own Xtream, M3U or Stalker provider: channels, guide, sports and Multiview. No channels are included. |
| **Next episode, ready early** | The next episode's sources are found and unlocked while you watch, so pressing Next doesn't start a new search. |
| **Calendar** | Upcoming episodes and films from your library and lists, with reminders, Coming Soon and an Upcoming row on Home. |
| **Insights** | Your viewing by month, year or all time: habits, genres, people, and a Wrapped for every year. |
| **Series ratings graph** | Every episode's rating at a glance, with search by number or name. |
| **Modern player** | Title logo, clean controls you can reorder, and one matching side panel for subtitles, audio, sources, episodes and cast. |

## Everyday refinements

### Player
- **Remembers your stream.** The source list opens on the release you last played.
- **Smarter skipping.** Intro and credit times from five sources, in your order; when two agree, that answer wins.
- **Useful waiting screens.** Synopsis and file name while loading; title details when paused.
- **Stream info, two ways.** A plain-language page first, full stats for nerds one press away.
- **Watch Party.** People, code and controls in one panel, with a small pill showing whether everyone is in sync.

### Sound, subtitles and HDR
- **Passthrough by format.** Choose which of Dolby Digital, DD+, TrueHD, DTS and DTS-HD go to your soundbar or receiver; the TV decodes the rest.
- **Night mode.** Evens out loud and quiet scenes, on a schedule if you like.
- **HDR dimming.** Subtitles and controls soften during HDR and Dolby Vision, so white text doesn't glare.
- **Subtitles that behave.** They lift above the controls, remember their sync for each file, and can default to your add-on.

### Details page
- **Quality before you press Play.** Resolution, HDR, audio and edition badges read from real releases.
- **Worth knowing.** Award wins, where to watch in your region, and reviews from Trakt, IMDb and TMDB.
- **Rate once.** One rating goes to Trakt, Simkl and MDBList.
- **Episode shuffle.** Keeps one random episode per show until you watch it or change it.
- **Better trailers.** Sound toggle, one Back to exit, and an IMDb fallback when YouTube refuses.

### Home and browsing
- **Featured carousel.** Full-screen titles that open instantly, with a Play button that names the episode.
- **New episode count.** Continue Watching says how many new episodes are waiting.
- **Sidebar styles.** Classic, Fade, or Modern: a glass pill that opens into the menu, with profile switching inside.
- **Focus that stays put.** Back returns to the poster you left, held keys stop at the edge, and movement can be fixed or gliding.
- **Activity.** Your play history by day, with filters and a jump to any month.
- **Library.** Bigger posters, a fixed header, Random pick and a redesigned add-to-lists panel.
- **Filmographies.** Real roles only, sortable, down to the exact episode of a guest part.

### Profiles and upkeep
- **Truly separate profiles.** Taste, history and ratings never cross over, and most settings follow your Nuvio account.
- **Service Health.** Shows whether your add-ons, debrid service and trackers are up, before you blame the TV.
- **Your look.** Extra app and subtitle fonts, larger cards, and a backdrop, clock and weather on the profile screen.

## Before you install

- Android TV or Google TV on a device that runs 32-bit ARM (`armeabi-v7a`) apps, which covers most TVs and boxes.
- English only.
- This is an unofficial personal project. Please report Nuvio C problems [here](https://github.com/savantguarded/NuvioC/issues), not to the Nuvio team.

## Credits and licence

Built on [Nuvio TV](https://github.com/NuvioMedia/NuvioTV) by the Nuvio team. Live TV includes the Stalker portal client from [Nuvio + IPTV](https://github.com/homelessbrian/NuvioPlusIPTV) by ghbarker, homelessbrian and contributors, whose fork also guided how odd playlists and guides are read. The calendar started from ysosrs123's Nuvio fork, which also inspired the gliding focus. Some skip times come from [SkipDB](https://skipdb.tv) (ODbL) and [TheIntroDB](https://theintrodb.org).

Licensed under the [GNU GPL v3.0](./LICENSE). How the fork is put together: [architecture](./docs/ARCHITECTURE.md) and [fork changes](./docs/FORK_CHANGES.md).
