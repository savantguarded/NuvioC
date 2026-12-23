# Nuvio C

A personal fork of [Nuvio TV](https://github.com/NuvioMedia/NuvioTV) for Android TV. It tracks every official release, betas included, and adds features and refinements on top. Accounts, Nuvio Sync, add-ons and integrations work as in the official app, and Nuvio C installs beside it (`com.nuvio.tv.c`).

**Download:** [latest release](https://github.com/savantguarded/NuvioC/releases/latest) (Android TV, armeabi-v7a). The app updates itself from this repository.

**Current base:** official 1.2.0-beta.9.

## Features

### Player
- **Two control layouts.** Default (the official row, refined) and Modern (text pills, centred transport, More sheet). Button order is editable in both.
- **Modern side panels.** Subtitles, Audio, Sources, Episodes, Chapters, Details, Watch Party and Delay share one card look and slide-in.
- **On-screen information.** Title logo, quality badges of the playing release, button names on focus, and a Details panel with About, Cast and Crew.
- **Next episode ready early.** Sources for the next episode are found and unlocked during playback, so Next starts in a second or two.
- **Last played stream.** The stream list and Sources panel mark and start on the release you last used.
- **Loading and pause screens.** Provider, file, ratings and synopsis while loading; title details on an idle pause.
- **Watch Party.** People, code and controls in one panel, with a top pill showing whether everyone is in sync.

### Subtitles and audio
- **Subtitle refinements.** Lifted above the controls, font picker, outline width, SDH preference and two-line track rows.
- **Subtitle sync.** Official auto sync in the Modern panel look; results remembered per profile, title and file.
- **HDR dimming.** Subtitles and controls dim during HDR, HLG and Dolby Vision, detected from the stream.
- **Per-format passthrough.** Choose which formats (DTS, TrueHD, DD+ and others) go to the receiver; the rest decode as multichannel PCM.
- **Night mode.** Dynamic range compression with an optional schedule.

### Details page
- **Hero.** Title logo, facts, ratings (MDBList, IMDb, TMDB), tagline, award laurels and a quality line from real releases, editions included.
- **Series ratings graph.** Every episode rating by season, from IMDb or your own ratings.
- **Reviews.** Trakt, IMDb and TMDB reviews in one row with a full-screen reader.
- **Where to watch and More like this.** Streaming services in your region; Trakt recommendations topped up from TMDB.
- **Ratings to every tracker.** One rating goes to Trakt, Simkl and MDBList, with a prompt after a finished film.
- **Trailers.** Sound toggle, one Back to exit, resume after Sources, IMDb fallback when YouTube rate-limits.
- **Episode shuffle.** A kept random episode per show, shared by Home and the details Play button.

### Home and browsing
- **Featured carousel.** Full-screen titles with context tags, ratings, quality badges and a Play button that names the episode; opens instantly on the last set.
- **Modern Home.** Longer synopsis, a Starring line, logos sized to the space, rows that fade under the hero, Extra large cards.
- **Search.** Modern and Default result layouts with the query shown on the focused row.
- **Library.** Slim one-bar layout with official status tabs and Random pick; a redesigned add-to-lists panel with source tabs.
- **Sidebar.** Extra Fade and Modern styles (Modern: a glass menu that morphs from the page pill, with profile switching inside it); held keys stop at page edges instead of wrapping.

### Discovery
- **Explore.** Filter-driven picks from TMDB (genre, theme, year, rating, language, origin, runtime and more), with Shuffle, See all and saved filters.
- **Concierge.** Films and shows picked for each profile every day, with the reason for each, and a bar on Home.
- **Activity.** Play history by day with a detail card, filters and month jump.
- **Insights.** Per-profile viewing statistics: Overview, Discover, Stats and Wrapped.

### Live TV
- **Your own provider.** Xtream, M3U or Stalker, with Channels, Guide, Sports and Multiview on a page of their own. Nuvio C comes with no channels.

### Calendar
- **Extended calendar.** Episodes of followed shows plus films, MDBList and your own lists, in List or Month view with a time zone choice.
- **Coming Soon and reminders.** Notable new releases with filters, reminder bells, a release pop-up and an Upcoming row on Home.

### Profiles, settings and services
- **Profile screen.** Profiles in a left column over a per-profile backdrop, with a weather pill beside the clock.
- **Per-profile settings.** Fork settings sync per profile through the Nuvio account; personal data never crosses profiles.
- **Service Health.** Checks add-ons, debrid, trackers and websites, on the TV or through your own status pages.
- **Integrations.** Simkl device login, steadier Trakt sign-in, your own TVDB key.

### Performance
- Tuned for 2 GB devices: baseline profile, start-up job queue, quick Home after picking a profile, lighter details rendering and fast player exit.

## Credits and licence

Built on [Nuvio TV](https://github.com/NuvioMedia/NuvioTV) by the Nuvio team. Live TV includes the Stalker portal client from [Nuvio + IPTV](https://github.com/homelessbrian/NuvioPlusIPTV) by ghbarker, homelessbrian and contributors, whose fork also guided how odd playlists and guides are read. Licensed under the [GNU GPL v3.0](./LICENSE).
