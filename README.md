# Nuvio C

Nuvio C is a personal fork of [Nuvio TV](https://github.com/NuvioMedia/NuvioTV) for Android TV. It follows every official release, betas included, and adds a layer of features and refinements on top. Accounts, Nuvio Sync, add-ons and integrations work exactly as in the official app, and Nuvio C installs side by side with it (`com.nuvio.tv.c`).

**Download:** [latest release](https://github.com/savantguarded/NuvioTV/releases/latest) (Android TV, armeabi-v7a). The app updates itself from this repository.

## Features

### Player
- **Two control layouts.** Default (the official row, refined) and Modern: text pills on the left, centred transport, an icon group on the right and a More sheet. The button order in either layout can be rearranged in a real-size editor.
- **Modern side panels.** Subtitles, Audio, Sources, Episodes, Chapters, Details, Watch Party and Delay share one card, one frame, one heading style and one slide-in, readable over bright scenes.
- **Rich on-screen information.** Title logo, the playing release's quality badges (resolution, source, HDR / Dolby Vision, Atmos, DTS and Dolby logos, file size), the focused button's name, the next episode's name on the Next button, and a Details panel with About, Cast, Crew and person pages with their best-known titles.
- **Next episode ready in advance.** About a minute into an episode, its successor's sources are found and the chosen link is unlocked ahead of time, so Next starts in a second or two with no search screen.
- **Last played stream.** The stream list and the player's Sources panel mark the release you last used for a title ("Last played" / "Same release") and start on it.
- **Loading and pause screens.** Loading shows the provider, file name, ratings and synopsis; an idle pause screen shows the title's details and stays readable on bright frames.

### Subtitles and audio
- **Subtitle refinements.** Subtitles lift above the controls, a subtitle font picker, outline width, SDH preference, plain language names and two-line track rows with source and format.
- **Subtitle sync memory.** A sync status pill, a one-press re-sync from the More sheet, and sync results remembered per profile, title and file.
- **HDR and Dolby Vision dimming.** Subtitles and controls dim during HDR, HLG and Dolby Vision playback, detected from the stream itself.
- **Per-format audio passthrough.** Choose which formats (DTS, TrueHD, DD+ and others) pass through to the receiver; the rest are decoded on the TV as multichannel PCM. Set per profile.
- **Night mode.** A dynamic range compressor with an optional daily schedule.

### Details page
- **Redesigned hero.** Title logo, facts line, ratings from MDBList, IMDb and TMDB, tagline, and a quality line built from real releases: resolution, source, HDR, audio, and editions such as Extended, Director's Cut or IMAX. Unreleased films are marked "Not yet on digital".
- **Series ratings graph.** Every episode rating in a season-by-episode grid with season averages, from IMDb or your own ratings.
- **Reviews.** Trakt, IMDb and TMDB reviews in one row with tabs, sorting, rating chips and a full-screen reader.
- **Where to watch.** Streaming services for the title in your region.
- **More like this.** Trakt recommendations, topped up from TMDB when Trakt has few.
- **Multi-tracker ratings.** Rating a title sends it to Trakt, Simkl and MDBList at once (films, shows and episodes), with a prompt after a finished film.
- **Information ledger.** Fixed sections for release, studio, awards (Wikidata) and more.
- **Trailer refinements.** Sound toggle, single Back to exit, resume after Sources, and an IMDb fallback when YouTube rate-limits.
- **Cast pages.** Acting credits with character names, director and writer credits, and Movies / Shows filters.

### Home and browsing
- **Featured layout.** A full-screen carousel with contextual tags (Final season, Limited series, streamer originals, critically acclaimed), ratings and quality badges, and a smart Play button ("Resume S2 E4 · 18 min left", "Play next · S2 E5").
- **Modern Home additions.** The whole synopsis fitted in (up to six lines), a "Starring" line under it, title logos that size to the space available, and an Extra large card size.
- **Browsing touches.** A clock on browse screens and a soft glow on the focused poster.
- **Search.** Modern and Default result layouts, with the current query shown on the focused row.
- **Library.** List picker, Watched tab and Random pick for every source, Nuvio Sync included.
- **Fade sidebar.** An extra sidebar style that fades in from the left over the page.

### Calendar
- **Extended calendar.** Films, Coming Soon, the MDBList calendar and your own lists alongside the episodes of shows you follow, with a detail card per release and a choice of time zone.
- **Coming Soon.** Notable new films and shows you do not follow yet, filtered by how picky you want it (Big releases, Notable, Everything), by genre and by kind.
- **More sources.** TVmaze, TVDB, Trakt, MDBList and TMDB release dates, merged into one entry per title.
- **Reminders.** Bells on titles from the Calendar or the details page, a release pop-up and an Upcoming row on Home.

### Discovery
- **Roulette.** Picks a film or show for you from a large TMDB pool: moods, a Refine dialog (decade, origin, language, genres to leave out, length, acclaim, themes) with a live match count, a "Tonight" time filter, Spin similar and recent spins.
- **Taste.** Per-profile viewing statistics with Overview, Discover, Stats and Wrapped tabs; every card opens a detailed breakdown.

### Profiles and settings
- **Profile screen.** A per-profile background from trending titles or chosen catalogs.
- **Per-profile settings.** Fork settings are kept per profile on the TV and synced through the Nuvio account, including Calendar, Roulette, review sources and sidebar style. Personal data such as Taste, Roulette history and stream memory never crosses profiles.
- **Service Health.** A page on the Add-ons screen that checks your add-ons, debrid service, trackers and websites, on the TV or through status pages you add (Gatus, Uptime Kuma, Better Stack, Statuspage, Instatus).
- **Integrations.** Simkl device login (Auth V2), steadier Trakt sign-in, and your own TVDB key.

### Performance
- Tuned for 2 GB Android TV devices: a shipped baseline profile, a start-up job queue, image cache limits, lighter details-page rendering and faster player exit.

## Credits and licence

Built on [Nuvio TV](https://github.com/NuvioMedia/NuvioTV) by the Nuvio team. Licensed under the [GNU GPL v3.0](./LICENSE).
