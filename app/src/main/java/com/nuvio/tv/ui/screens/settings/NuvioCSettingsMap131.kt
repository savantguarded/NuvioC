package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 131 SETTINGS_MAP_131 (canvas "Nuvio C: Settings"): the groups and pages of the new Settings. A section has one
// home page, which takes all its rows [Part131.not] named elsewhere, so a row official adds shows up there by itself.

import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.settings.LayoutSection as L
import com.nuvio.tv.ui.screens.settings.PlaybackSection as P

/** Rows of one section: only these, or all but those. With [cards] the names are whole cards. */
internal class Part131(val from: Any, val only: Set<Any>? = null, val not: Set<Any> = emptySet(), val cards: Boolean = false, val label: String? = null) {
    fun takes(row: Row131): Boolean = when {
        only == null -> row.title !in not && (row.card == null || row.card !in not)
        cards -> row.card in only && row.title !in not
        else -> row.title in only
    }
}

/** [parts] in order, [more] behind "Advanced". [pane]: one whole pane with its own scrolling. [parent]: opened from that page. */
internal class Page131(val id: String, val name: String, val about: String, val parts: List<Part131>, val more: List<Part131> = emptyList(), val pane: Boolean = false, val parent: String? = null)

internal const val NUVIO_C_RATINGS_131 = "Rating services and their order"

internal object NuvioCSettingsMap131 {
    private fun page(id: String, name: String, about: String, vararg parts: Part131, more: List<Part131> = emptyList(), pane: Boolean = false, parent: String? = null) =
        Page131(id, name, about, parts.toList(), more, pane, parent)
    private fun all(from: Any, vararg not: Any, label: String? = null) = Part131(from, not = not.toSet(), label = label)
    private fun some(from: Any, vararg only: Any) = Part131(from, only = only.toSet())
    private fun cards(from: Any, vararg only: Any, not: Set<Any> = emptySet()) = Part131(from, only = only.toSet(), not = not, cards = true)

    // what stands behind Advanced, named once so that a page's two halves always add up
    private val SOON = arrayOf<Any>(R.string.nuvio_c_soon_picky, R.string.nuvio_c_soon_genres, R.string.nuvio_c_soon_show)
    private val PICKING = arrayOf<Any>(R.string.autoplay_regex_title, R.string.autoplay_scope, R.string.autoplay_allowed_addons, R.string.autoplay_allowed_plugins, R.string.autoplay_timeout_title)
    private val BINGE = arrayOf<Any>(R.string.autoplay_prefer_binge_group, R.string.autoplay_reuse_binge_group, R.string.autoplay_next_episode_fallback)
    private val SOUND = arrayOf<Any>(
        R.string.audio_advanced_warning, R.string.nuvio_c_pt_surround_title, R.string.audio_decoder_priority, R.string.audio_enable_downmix_title, R.string.audio_number_of_channels,
        R.string.audio_maintain_original_audio_on_downmix_title, R.string.audio_downmix_lfe_level, R.string.audio_tunneled, R.string.audio_force_optical_passthrough
    )
    private val SUBS = arrayOf<Any>(R.string.autosync_tolerance_title, R.string.audio_sync_sampling_title, R.string.sub_libass, R.string.sub_libass_render_mode, R.string.sub_libass_render_scale)
    private val VIDEO = arrayOf<Any>(
        R.string.audio_dv7_preserve_mapping_title, R.string.audio_dv5_to_dv81_title, R.string.audio_zero_dovi_l5_title, R.string.audio_strip_hdr10plus_title,
        R.string.audio_mpv_hwdec_title, R.string.audio_mpv_hi10p_gnext_sw_title
    )
    private val TMDB = arrayOf<Any>(
        R.string.tmdb_artwork_title, R.string.tmdb_basic_info_title, R.string.tmdb_details_title, R.string.tmdb_credits_title, R.string.tmdb_productions_title, R.string.tmdb_networks_title,
        R.string.tmdb_episodes_title, R.string.tmdb_season_posters_title, R.string.tmdb_trailers_title, R.string.tmdb_more_like_this_title, R.string.tmdb_collections_title
    )
    private val START = arrayOf<Any>(R.string.appearance_startup_splash, R.string.advanced_remember_last_profile, R.string.advanced_confirm_exit)
    private val LIVE_MORE = arrayOf<Any>("Buffer", "DNS")
    private val SPEED = arrayOf<Any>(R.string.advanced_rgb565, R.string.advanced_hardware_bitmaps)
    private val MOVING = arrayOf<Any>(R.string.advanced_fast_horizontal_navigation, R.string.advanced_nuvio_focus_scroll)
    private val REPORTS = arrayOf<Any>(R.string.advanced_sentry_reports, R.string.advanced_playback_issue_reports)

    val groups: Map<SettingsCategory, List<Page131>> = linkedMapOf(
        SettingsCategory.C_YOU to listOf(
            page("account", "Account", "Sign in and sync", all(Src131.ACCOUNT), pane = true),
            page("profiles", "Profiles", "Manage profiles, their background and the weather", all(Src131.PROFILES), all(Src131.PROFILE_SCREEN)),
            page("party", "Watch Party", "Watch together with someone else", all(Src131.PARTY))
        ),
        SettingsCategory.C_LOOK to listOf(
            page("colours", "Theme", "Accent colour, black background, app icon", all(Src131.THEME, R.string.appearance_settings_style, R.string.appearance_font_and_language, R.string.ambient_mode_title, "Profile background", "Weather")),
            page("text", "Text and language", "App and title language, font", cards(Src131.THEME, R.string.appearance_font_and_language), some(Src131.TMDB, R.string.tmdb_language_title)),
            page(
                "posters", "Posters", "Size, corners, labels, depth, custom posters",
                all(L.POSTER_CARD, R.string.nuvio_c_focus_move),
                some(L.HOME_CONTENT, R.string.layout_poster_labels),
                more = listOf(all(L.CARD_DEPTH, label = "Depth"), all(L.CUSTOM_POSTERS, label = "Custom posters"))
            ),
            page("focused", "Focus and movement", "Expanding posters, Fixed or Gliding", all(L.FOCUSED_POSTER), some(L.POSTER_CARD, R.string.nuvio_c_focus_move), more = listOf(some(Src131.ADVANCED, *MOVING))),
            page("screensaver", "Screensaver", "Ambient Mode", all(Src131.SCREENSAVER))
        ),
        SettingsCategory.C_HOME to listOf(
            page("home_layout", "Home layout", "Layout, carousel, background", all(L.HOME_LAYOUT), some(L.HOME_CONTENT, R.string.layout_hero_description_auto_scroll)),
            page("home_rows", "Home rows", "Order, hide, collections", all(Src131.HOME_ROWS), some(L.CONCIERGE, R.string.nuvio_c_concierge_set_home),
                all(L.HOME_CONTENT, R.string.layout_poster_labels, R.string.layout_overall_ratings, R.string.layout_hero_description_auto_scroll)),
            page(
                "continue", "Continue Watching", "Cards, order, what OK does", all(L.CONTINUE_WATCHING, R.string.layout_next_up_furthest_episode, R.string.layout_use_episode_thumbnails_calendar, R.string.layout_blur_cw_next_up, R.string.layout_blur_calendar),
                more = listOf(some(L.CONTINUE_WATCHING, R.string.layout_next_up_furthest_episode), some(Src131.TRACKING, R.string.trakt_continue_watching_window), some(Src131.ADVANCED, R.string.advanced_clear_cw_cache))
            ),
            page("spoilers", "Spoilers", "Blur pictures of episodes you have not seen", some(L.CONTINUE_WATCHING, R.string.layout_blur_cw_next_up, R.string.layout_blur_calendar), some(L.DETAIL_PAGE, R.string.layout_blur_unwatched)),
            page("menu", "Sidebar", "Style, glass, pages", all(L.SIDEBAR)),
            page("menu_order", NUVIO_C_MENU_PAGES_131, "", all(Src131.MENU_PAGES), parent = "menu")
        ),
        SettingsCategory.C_PAGES to listOf(
            page("details", "Details page", "Background, episodes, release date", all(L.DETAIL_PAGE, R.string.layout_blur_unwatched, R.string.layout_episode_ratings, R.string.layout_prefer_external_meta)),
            page("trailers", "Trailers", "When and where they play, 4K, subtitles", all(L.TRAILERS)),
            page("search", "Search and Explore", "Layout, region, hidden picks", all(L.SEARCH_LAYOUT, label = "Search"), all(L.EXPLORE, label = "Explore")),
            page("calendar", "Calendar", "Start view, days, what it follows", all(L.CALENDAR, *SOON), some(L.CONTINUE_WATCHING, R.string.layout_use_episode_thumbnails_calendar), more = listOf(some(L.CALENDAR, *SOON))),
            page("concierge", "Concierge", "How it picks for you", all(L.CONCIERGE, R.string.nuvio_c_concierge_set_home, R.string.nuvio_c_concierge_set_menu))
        ),
        SettingsCategory.C_SOURCES to listOf(
            page("addons", "Add-ons", "Add-ons and plugins", all(Src131.ADDONS)),
            page("cloud", "Cloud services", "Accounts, links, filters, formatting", all(Src131.CLOUD), pane = true),
            page("servers", "Media servers", "Plex, Jellyfin, Emby and others", all(Src131.SERVERS), pane = true),
            page("usenet", "Usenet", "Providers and sources", all(Src131.USENET), pane = true),
            page("torrents", "Torrents", "P2P and its cache", all(P.P2P)),
            page("picking", "Source selection", "Choosing, trying another one, last source", all(P.STREAM_SELECTION, R.string.autoplay_preload_next_episode, *PICKING), more = listOf(some(P.STREAM_SELECTION, *PICKING))),
            page("source_list", "Source list", "Badges and add-on logo", all(L.STREAMS, R.string.settings_stream_badges_in_player_title, R.string.settings_stream_player_badges_title))
        ),
        SettingsCategory.C_PLAYER to listOf(
            page("controls", "Controls", "Style, buttons, pause and loading pages", all(P.PLAYER_INTERFACE), some(L.STREAMS, R.string.settings_stream_badges_in_player_title, R.string.settings_stream_player_badges_title)),
            page("next", "Next episode", "Playing on, still watching, suggestions", all(P.UP_NEXT, *BINGE), some(P.STREAM_SELECTION, R.string.autoplay_preload_next_episode), more = listOf(some(P.UP_NEXT, *BINGE))),
            page("skip", "Skip intro", "The button, skipping by itself, sources", all(P.SKIP_SEGMENTS)),
            page("audio", "Audio", "Language, night mode, soundbar", all(P.AUDIO, R.string.audio_advanced_section, *SOUND), more = listOf(some(P.AUDIO, *SOUND))),
            page("subtitles", "Subtitles", "Language, sync, look", all(P.SUBTITLES, R.string.sub_advanced_section, *SUBS), more = listOf(some(P.SUBTITLES, *SUBS))),
            page(
                "picture", "Picture", "Frame rate, Dolby Vision, HDR", all(P.VIDEO, R.string.playback_mpv_decoding_label, *VIDEO),
                more = listOf(some(P.VIDEO, *VIDEO), some(Src131.ADVANCED, R.string.dv7_libdovi_mode_row_title))
            ),
            page(
                "engine", "Engine and loading", "Player engine, external player, buffers", all(P.PLAYER, R.string.playback_release_decoder_on_background),
                more = listOf(some(P.PLAYER, R.string.playback_release_decoder_on_background), all(P.BUFFER_NETWORK))
            )
        ),
        SettingsCategory.C_LIVE to listOf(
            page("live_providers", "Providers", "Your subscriptions, groups, guide", all(Src131.LIVE, "Watching", "Sports", "Multiview"), more = listOf(some(Src131.LIVE, *LIVE_MORE))),
            page("live_watching", "Watching", "Where it opens, quality, keys", cards(Src131.LIVE, "Watching", not = LIVE_MORE.toSet())),
            page("live_sports", "Sports", "Leagues, teams, reminders", cards(Src131.LIVE, "Sports")),
            page("live_multi", "Multiview", "Pictures at once", cards(Src131.LIVE, "Multiview"))
        ),
        SettingsCategory.C_TRACKING to listOf(
            page("accounts", "Accounts", "Trakt, Simkl, MDBList, TheTVDB", cards(Src131.TRACKING, R.string.tracking_accounts_title), all(Src131.MDB_KEY), more = listOf(all(Src131.TVDB_KEY))),
            page("roles", "Library and progress", "Which service each one comes from", all(Src131.TRACKING, R.string.tracking_accounts_title, R.string.tracking_trakt_features_title)),
            page("ratings", "Ratings", "Where they show and where they come from", some(L.HOME_CONTENT, R.string.layout_overall_ratings), some(L.DETAIL_PAGE, R.string.layout_episode_ratings), all(Src131.RATINGS_ROW)),
            page("ratings_order", NUVIO_C_RATINGS_131, "", all(Src131.RATINGS, R.string.mdblist_api_key_title), pane = true, parent = "ratings"),
            page(
                "info", "Title information", "TMDB and add-ons", all(Src131.TMDB, R.string.tmdb_language_title, *TMDB), some(L.DETAIL_PAGE, R.string.layout_prefer_external_meta),
                more = listOf(some(Src131.TMDB, *TMDB))
            )
        ),
        SettingsCategory.C_SYSTEM to listOf(
            page(
                "updates", "Updates", "Check, install, channel", all(Src131.UPDATES, R.string.about_update_channel_title, R.string.about_update_optimize_install_title),
                more = listOf(some(Src131.UPDATES, R.string.about_update_channel_title, R.string.about_update_optimize_install_title))
            ),
            page("start", "Start and exit", "Start screen, last profile, closing the app", some(Src131.ADVANCED, *START)),
            page(
                "wrong", "Help and diagnostics", "Speed test, last playback, reports",
                all(
                    Src131.ADVANCED, R.string.experience_mode_group_title, R.string.advanced_section_performance, R.string.advanced_section_startup, R.string.advanced_section_cache,
                    R.string.advanced_section_dv_diagnostics, R.string.advanced_section_diagnostics
                ),
                more = listOf(some(Src131.ADVANCED, *SPEED), some(Src131.ADVANCED, *REPORTS))
            ),
            page("mode", "This Settings screen", "Its style, simple or full", cards(Src131.THEME, R.string.appearance_settings_style), some(Src131.ADVANCED, R.string.experience_mode_switch_to_essential)),
            page("about", "About", "Version, licences, thanks", all(Src131.ABOUT))
        )
    )

    /** Rows official or we added lately, with the round they came in. Take a round's out when the next official release is in. */
    val NEW: Map<Any, Int> = mapOf(R.string.layout_background_mode to 131, R.string.nuvio_c_glass131 to 131)

    /** Rows that never leave this TV: `localOnlyPlayerProfileSettingsKeys` in ProfileSettingsSyncService.kt. */
    val LOCAL: Set<Any> = setOf(
        R.string.playback_default_player, R.string.playback_internal_player_engine, R.string.playback_auto_switch_internal_player_on_error, R.string.playback_external_forward_subtitles,
        R.string.playback_external_send_skip_segments, R.string.sub_libass, R.string.audio_decoder_priority, R.string.audio_enable_downmix_title, R.string.audio_number_of_channels,
        R.string.audio_maintain_original_audio_on_downmix_title, R.string.audio_downmix_lfe_level, R.string.audio_tunneled, R.string.audio_force_optical_passthrough, R.string.audio_remember_delay_per_device,
        R.string.audio_dv5_to_dv81_title, R.string.audio_dv7_preserve_mapping_title, R.string.dv7_handling_title, R.string.dv7_libdovi_mode_row_title, R.string.audio_strip_hdr10plus_title,
        R.string.playback_chapter_title_title, R.string.audio_mpv_hwdec_title, R.string.playback_afr_mode, R.string.playback_resolution_matching, R.string.playback_cache_vod, R.string.playback_cache_vod_size,
        R.string.playback_net_parallel, R.string.playback_net_custom, R.string.playback_buffer_custom
    )

    fun page(id: String?): Page131? = if (id == null) null else groups.values.firstNotNullOfOrNull { list -> list.firstOrNull { it.id == id } }
    fun groupOf(id: String): SettingsCategory? = groups.entries.firstOrNull { (_, list) -> list.any { it.id == id } }?.key

    /** Every row with where it is; [Found.more] = behind Advanced. */
    class Found(val title: Any, val group: SettingsCategory, val page: Page131, val more: Boolean)

    val rows: List<Found> by lazy {
        groups.flatMap { (group, pages) ->
            pages.flatMap { page ->
                listOf(page.parts to false, page.more to true).flatMap { (parts, more) ->
                    parts.flatMap { part -> NuvioCSettingsTitles131.of[part.from].orEmpty().filter(part::takes).map { Found(it.title, group, page, more) } }
                }
            }
        }
    }
}
