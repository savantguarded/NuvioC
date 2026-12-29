package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 131 SETTINGS_MAP_131: every settings row by the section it is drawn in. "Find a setting" searches this list
// and a test checks that each row has exactly one place in the new Settings. scripts/nuvio-c-settings.py names rows missing here.

import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.settings.LayoutSection as L
import com.nuvio.tv.ui.screens.settings.PlaybackSection as P

/** Panes and cards that are not a Layout or Playback section. */
internal enum class Src131 {
    ACCOUNT, PROFILES, PROFILE_SCREEN, PARTY, THEME, SCREENSAVER, HOME_ROWS, MENU_PAGES, ADDONS, CLOUD, SERVERS, USENET, LIVE,
    TRACKING, MDB_KEY, TVDB_KEY, RATINGS_ROW, RATINGS, TMDB, UPDATES, ADVANCED, ABOUT
}

/** A row's name (a string of the app, or the text itself) and the card it stands in. */
internal class Row131(val title: Any, val card: Any? = null)

internal object NuvioCSettingsTitles131 {
    private fun rows(vararg titles: Any) = titles.map { Row131(it) }
    private fun card(card: Any, vararg titles: Any) = titles.map { Row131(it, card) }

    val of: Map<Any, List<Row131>> = mapOf(
        L.HOME_LAYOUT to rows(R.string.layout_fullscreen_hero_backdrop, R.string.layout_background_mode, R.string.layout_classic_focus_gradient, R.string.layout_show_hero),
        L.SEARCH_LAYOUT to rows(R.string.layout_follow_home),
        L.HOME_CONTENT to rows(
            R.string.layout_poster_labels, R.string.layout_addon_name, R.string.layout_catalog_type, R.string.layout_hide_unreleased,
            R.string.calendar_setting_coming_up, R.string.calendar_coming_up_hidden, R.string.layout_overall_ratings, R.string.layout_hero_description_auto_scroll
        ),
        L.SIDEBAR to rows(R.string.nuvio_c_sidebar124_hide, R.string.layout_modern_sidebar_blur, NUVIO_C_MENU_PAGES_131),
        L.CALENDAR to rows(
            R.string.nuvio_c_calendar_start_in, R.string.calendar_setting_days, R.string.calendar_setting_zone, R.string.calendar_setting_corner,
            R.string.nuvio_c_calendar_extended, R.string.nuvio_c_calendar_films, R.string.calendar_setting_lists, R.string.calendar_setting_other_services,
            R.string.nuvio_c_calendar_mdblist, R.string.nuvio_c_calendar_soon_78, R.string.nuvio_c_soon_picky, R.string.nuvio_c_soon_genres, R.string.nuvio_c_soon_show,
            R.string.calendar_setting_hidden
        ),
        L.CONCIERGE to rows(R.string.nuvio_c_concierge_set_home, R.string.nuvio_c_concierge_set_menu, R.string.nuvio_c_concierge_set_adv, R.string.nuvio_c_concierge_set_out, R.string.nuvio_c_concierge_set_test, R.string.nuvio_c_concierge_set_reset),
        L.EXPLORE to rows(R.string.nuvio_c_explore_setting_region, R.string.nuvio_c_explore_reset),
        L.CONTINUE_WATCHING to rows(
            R.string.layout_cw_enabled, R.string.layout_use_episode_thumbnails_cw, R.string.layout_use_episode_thumbnails_calendar, R.string.layout_blur_cw_next_up, R.string.layout_blur_calendar,
            R.string.layout_next_up_furthest_episode, R.string.layout_show_unaired_next_up, R.string.layout_show_premieres_in_cw, R.string.layout_cw_click_action, R.string.layout_cw_sort_mode
        ),
        L.FOCUSED_POSTER to rows(R.string.layout_expand_poster, R.string.layout_expand_delay),
        L.POSTER_CARD to rows(
            R.string.nuvio_c_focus_move, R.string.layout_card_width, R.string.layout_card_radius, R.string.layout_landscape_posters,
            R.string.layout_always_show_landscape_clearlogo, R.string.layout_show_library_badge, R.string.layout_reset_default
        ),
        L.CARD_DEPTH to rows(R.string.settings_card_depth_enabled, R.string.settings_card_depth_edge, R.string.settings_card_depth_sheen, R.string.settings_card_depth_edge_coverage, R.string.settings_card_depth_fine_tune),
        L.CUSTOM_POSTERS to rows(R.string.layout_custom_poster_qr, R.string.layout_custom_poster_clear),
        L.DETAIL_PAGE to rows(
            R.string.layout_background_mode, R.string.layout_episode_options_overlay, R.string.random_episode_title, R.string.layout_season_posters, R.string.layout_blur_unwatched,
            R.string.layout_episode_ratings, R.string.layout_prefer_external_meta, R.string.layout_show_full_release_date
        ),
        L.TRAILERS to rows(
            R.string.audio_autoplay_trailers, R.string.layout_trailer_play_in_background, R.string.layout_trailer_pause_on_scroll, R.string.layout_trailer_muted, R.string.nuvio_c_trailer_idle,
            R.string.audio_trailer_delay, R.string.layout_trailer_button, R.string.layout_autoplay_trailer, R.string.layout_autoplay_trailer_expanded, R.string.layout_trailer_continue_in_details,
            R.string.layout_trailer_4k, R.string.layout_trailer_subtitles, R.string.nuvio_c_prefer_imdb_trailers
        ),
        L.STREAMS to rows(
            R.string.settings_stream_size_badges_title, R.string.settings_stream_badge_position_title, R.string.settings_stream_badge_urls_title,
            R.string.settings_stream_badges_in_player_title, R.string.settings_stream_player_badges_title, R.string.settings_stream_addon_logo_title
        ),

        P.PLAYER to rows(
            R.string.playback_default_player, R.string.playback_internal_player_engine, R.string.playback_auto_switch_internal_player_on_error, R.string.playback_release_decoder_on_background,
            R.string.playback_external_forward_subtitles, R.string.playback_external_send_skip_segments
        ),
        P.STREAM_SELECTION to rows(
            R.string.autoplay_stream_selection, R.string.autoplay_regex_title, R.string.autoplay_fallback_next_source, R.string.autoplay_fallback_max_sources, R.string.autoplay_fallback_startup_timeout,
            R.string.autoplay_scope, R.string.autoplay_allowed_addons, R.string.autoplay_allowed_plugins, R.string.autoplay_timeout_title, R.string.autoplay_preload_next_episode,
            R.string.autoplay_reuse_last_link, R.string.autoplay_last_link_cache
        ),
        P.UP_NEXT to rows(
            R.string.autoplay_next_episode, R.string.autoplay_next_episode_fallback, R.string.autoplay_threshold_mode, R.string.autoplay_threshold_pct_title, R.string.autoplay_threshold_min_title,
            R.string.still_watching_setting_title, R.string.still_watching_threshold_title, R.string.autoplay_prefer_binge_group, R.string.autoplay_reuse_binge_group,
            R.string.autoplay_post_play_recommendations, R.string.autoplay_post_play_movie_threshold
        ),
        P.SKIP_SEGMENTS to rows(R.string.playback_skip_intro, R.string.nuvio_c_skip113_title, R.string.auto_skip_intro, R.string.auto_skip_recap, R.string.auto_skip_outro, R.string.auto_skip_movie_credits),
        P.PLAYER_INTERFACE to rows(
            R.string.nuvio_c_osd_style, R.string.nuvio_c_osd_buttons, R.string.playback_loading_overlay, R.string.playback_show_loading_status, R.string.playback_pause_overlay, R.string.playback_osd_clock,
            R.string.playback_parental_guide, R.string.playback_exo_chapters_title, R.string.playback_chapter_title_title, R.string.nuvio_c_seek115_title
        ),
        P.AUDIO to rows(
            R.string.audio_preferred_lang, R.string.sub_secondary_lang, R.string.audio_skip_silence, R.string.audio_remember_delay_per_device, R.string.nuvio_c_night_mode, R.string.nuvio_c_night_auto,
            R.string.nuvio_c_night_from, R.string.nuvio_c_night_until, R.string.nuvio_c_night_auto_level, R.string.nuvio_c_pt_title, R.string.nuvio_c_pt_lift_title, R.string.nuvio_c_pt_surround_title,
            R.string.audio_decoder_priority, R.string.audio_enable_downmix_title, R.string.audio_number_of_channels, R.string.audio_maintain_original_audio_on_downmix_title,
            R.string.audio_downmix_lfe_level, R.string.audio_tunneled, R.string.audio_force_optical_passthrough
        ),
        P.SUBTITLES to rows(
            R.string.nuvio_c_sub_source, R.string.sub_preferred_lang, R.string.sub_secondary_lang, R.string.nuvio_c_sub_sdh, R.string.sub_use_forced_subtitles, R.string.sub_show_only_preferred_languages,
            R.string.autosync_setting_title, R.string.autosync_tolerance_title, R.string.audio_sync_setting_title, R.string.audio_sync_model_title, R.string.audio_sync_sampling_title,
            R.string.nuvio_c_sub_sync_pill, R.string.sub_appearance, R.string.nuvio_c_sub_look_styled, R.string.sub_libass, R.string.sub_libass_render_mode, R.string.sub_libass_render_scale
        ),
        P.VIDEO to rows(
            R.string.playback_afr_mode, R.string.playback_resolution_matching, R.string.dv7_handling_title, R.string.audio_dv7_preserve_mapping_title, R.string.audio_dv5_to_dv81_title,
            R.string.audio_zero_dovi_l5_title, R.string.audio_strip_hdr10plus_title, R.string.playback_true_black_letterbox, R.string.audio_mpv_hwdec_title, R.string.audio_mpv_hi10p_gnext_sw_title
        ),
        P.BUFFER_NETWORK to rows(
            R.string.playback_net_nuvio_performance_mode, R.string.playback_buffer_custom, R.string.playback_buffer_min, R.string.playback_buffer_max, R.string.playback_buffer_initial,
            R.string.playback_buffer_after_rebuffer, R.string.playback_buffer_back, R.string.playback_buffer_managed, R.string.playback_buffer_target, R.string.playback_buffer_allow_large,
            R.string.playback_cache_vod, R.string.playback_cache_auto_size, R.string.playback_cache_vod_size, R.string.playback_net_custom, R.string.playback_net_parallel,
            R.string.playback_net_connection_count, R.string.playback_net_chunk_size
        ),
        P.P2P to rows(R.string.p2p_consent_enable, R.string.settings_p2p_hide_stats_title, R.string.settings_p2p_profile_title, R.string.settings_p2p_cache_size_title, R.string.settings_p2p_clear_cache_title),

        Src131.ACCOUNT to rows(R.string.settings_account),
        Src131.PROFILES to rows(R.string.profile_manage_button),
        Src131.PROFILE_SCREEN to card("Profile background", "Use catalogs", "Catalogs") + card("Weather", "Show weather", "Fahrenheit", "City"),
        Src131.PARTY to rows(R.string.party_join_title),
        Src131.THEME to card(R.string.appearance_color_theme, R.string.appearance_color_theme, R.string.appearance_amoled_mode, R.string.appearance_amoled_surfaces_mode) +
            card(R.string.appearance_settings_style, R.string.appearance_settings_style) + card(R.string.appearance_launcher_artwork, R.string.appearance_app_icon_and_banner) +
            card(R.string.appearance_font_and_language, R.string.appearance_font, R.string.appearance_language),
        Src131.SCREENSAVER to rows(R.string.ambient_mode_title, R.string.ambient_mode_timeout, R.string.ambient_mode_catalogs),
        Src131.HOME_ROWS to rows(R.string.addon_reorder_title, R.string.collections_card_title),
        Src131.MENU_PAGES to emptyList(),
        Src131.ADDONS to rows(R.string.addon_title, R.string.plugin_title),
        Src131.CLOUD to rows(R.string.debrid_title),
        Src131.SERVERS to rows(R.string.settings_media_servers),
        Src131.USENET to rows(R.string.usenet_title),
        Src131.LIVE to card("Provider", "Providers", "Channel groups", "Extra guide link", "Hidden channels", "Copy setup to another TV") +
            card("Watching", "Open on", "Start with the last channel", "Preferred quality", "Buffer", "Reverse Up and Down", "Match frame rate", "DNS") +
            card("Sports", "Leagues", "Teams", "Hide scores", "Remind me", "Remind me of my teams", "Forget channel fixes") + card("Multiview", "Pictures at once"),
        Src131.TRACKING to card(R.string.tracking_accounts_title, R.string.trakt_name, R.string.simkl_name, R.string.mdblist_name) +
            card(R.string.tracking_sources_title, R.string.trakt_library_source_title, R.string.trakt_watch_progress_title, R.string.trakt_more_like_this_source_title, "Review Sources") +
            card(R.string.tracking_trakt_features_title, R.string.trakt_continue_watching_window) +
            card(R.string.tracking_simkl_features_title, R.string.tracking_simkl_anime_id_title, R.string.settings_tracking_completion_title, R.string.settings_tracking_rewatch_title) +
            card(R.string.tracking_mdblist_features_title, R.string.mdblist_library_lists),
        Src131.MDB_KEY to rows(R.string.mdblist_dialog_title),
        Src131.TVDB_KEY to rows(NUVIO_C_TVDB_KEY_131),
        Src131.RATINGS_ROW to rows(NUVIO_C_RATINGS_131),
        Src131.RATINGS to emptyList(),
        Src131.TMDB to rows(
            R.string.tmdb_enable_title, R.string.tmdb_modern_home_title, R.string.tmdb_enrich_continue_watching_title, R.string.tmdb_language_title, R.string.tmdb_artwork_title, R.string.tmdb_basic_info_title,
            R.string.tmdb_details_title, R.string.tmdb_credits_title, R.string.tmdb_productions_title, R.string.tmdb_networks_title, R.string.tmdb_episodes_title, R.string.tmdb_season_posters_title,
            R.string.tmdb_trailers_title, R.string.tmdb_more_like_this_title, R.string.tmdb_collections_title
        ),
        Src131.UPDATES to rows(
            R.string.about_update_channel_title, R.string.about_update_banner_title, R.string.about_update_optimize_install_title, R.string.about_update_auto_install_title,
            R.string.about_update_auto_install_notice_title, R.string.about_check_updates
        ),
        Src131.ADVANCED to card(R.string.experience_mode_group_title, R.string.experience_mode_switch_to_essential) +
            card(R.string.advanced_section_performance, R.string.advanced_fast_horizontal_navigation, R.string.advanced_nuvio_focus_scroll, R.string.advanced_rgb565, R.string.advanced_hardware_bitmaps) +
            card(R.string.advanced_section_startup, R.string.appearance_startup_splash, R.string.advanced_remember_last_profile, R.string.advanced_confirm_exit) +
            card(R.string.advanced_section_diagnostics, R.string.advanced_sentry_reports, R.string.advanced_playback_issue_reports) +
            card(R.string.advanced_section_network_tests, R.string.network_speed_test_run, R.string.stream_test_card_title) +
            card(R.string.advanced_section_cache, R.string.advanced_clear_cw_cache) + card(R.string.advanced_section_dv_diagnostics, R.string.dv7_libdovi_mode_row_title),
        Src131.ABOUT to rows(R.string.about_privacy_policy, R.string.support_nuvio_name, R.string.about_licenses_attributions)
    )
}
