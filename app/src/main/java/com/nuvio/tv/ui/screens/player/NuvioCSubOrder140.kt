package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.domain.model.Addon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// [fork] Nuvio C round 140 SUB_ORDER_140: which add-ons are really asked for subtitles, in your order. The order used to hold
// every add-on, so the first one in it was often one with catalogues only and the first subtitle add-on waited 3 s for nothing.

/** The same question SubtitleRepositoryImpl asks before it calls an add-on. */
internal fun nuvioCAsksSubtitles140(addon: Addon, type: String, id: String): Boolean = addon.resources.any { r ->
    fun plain(t: String) = if (t.equals("tv", ignoreCase = true)) "series" else t.lowercase()
    val prefixes = r.idPrefixes?.takeIf { it.isNotEmpty() } ?: addon.idPrefixes
    (r.name.equals("subtitles", ignoreCase = true) || r.name.equals("subtitle", ignoreCase = true)) &&
        (r.types.isEmpty() || r.types.any { plain(it) == plain(type) }) && (prefixes.isEmpty() || prefixes.any { id.startsWith(it) })
}

/** One add-on has answered. Its subtitles, if any, are handed over a moment later, so it counts only after that. */
internal fun PlayerRuntimeController.nuvioCSubAnswered140(addon: String?) {
    if (addon == null) return
    val url = currentStreamUrl
    scope.launch {
        delay(120)
        if (currentStreamUrl != url) return@launch
        nuvioCSubAnswered140 = nuvioCSubAnswered140 + addon
        val s = _uiState.value
        if (s.isLoadingAddonSubtitles && s.selectedAddonSubtitle == null && s.addonSubtitles.isNotEmpty() && pendingRestoredAddonSubtitle == null &&
            persistedTrackPreference == null && com.nuvio.tv.core.nuvioc.NuvioCPrefs.addonSubsFirst(context)
        ) tryAutoSelectPreferredSubtitleFromAvailableTracks()
    }
}

/** CLOUD_NUMBERS_140: a cloud library file whose name has no season or episode: it has none, not the last file's. */
internal fun PlayerRuntimeController.nuvioCPlainFile140(target: com.nuvio.tv.domain.model.Video?): Boolean =
    com.nuvio.tv.NuvioCFeatures.CLOUD_NUMBERS_140 && target != null && contentType.equals("cloud", ignoreCase = true)
