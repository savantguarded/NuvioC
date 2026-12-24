package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 121 NEXT_FADE_121: a press on Next goes straight to the next episode's loading page, over its own
// picture, and the search runs behind it. The page is official's LoadingOverlay, so nothing changes hands when the episode
// opens. The film waits meanwhile; Back, or no source found, brings it back. Unattended auto-play keeps its card.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.ui.screens.detail.episodeOverlayBackdropUrl
import kotlinx.coroutines.delay

/** The episode whose loading page is up while its source is looked for. */
internal val PlayerUiState.nuvioCNext121: NextEpisodeInfo?
    get() = (postPlayMode as? PostPlayMode.AutoPlay)?.takeIf { it.nuvioCPage }?.nextEpisode

/** Official's card is what stands on the screen, not the page. */
internal val PlayerUiState.nuvioCNextCard121: Boolean
    get() = postPlayMode is PostPlayMode.AutoPlay && nuvioCNext121 == null

/** This press gets the page: a source will be picked by itself and loading pages are on. Holds the film. */
internal fun PlayerRuntimeController.nuvioCNextPage121(userInitiated: Boolean): Boolean {
    if (!NuvioCFeatures.NEXT_FADE_121 || !userInitiated || !hasObservedPlayerSettings || !_uiState.value.loadingOverlayEnabled) return false
    val s = currentPlayerSettingsForReport
    if (s.streamAutoPlayMode == StreamAutoPlayMode.MANUAL && !s.streamAutoPlayNextEpisodeEnabled && !s.streamAutoPlayPreferBingeGroupForNextEpisode) return false
    if (party.state.value.party == null && hasActivePlayIntent()) {
        nuvioCNextHeld121 = true
        setPlaybackPaused(true)
    }
    return true
}

/** The page went without an episode: the film goes on. */
internal fun PlayerRuntimeController.nuvioCNextOff121() {
    if (!nuvioCNextHeld121) return
    nuvioCNextHeld121 = false
    setPlaybackPaused(false)
}

/** Nothing behind the page answers the remote; Back takes the page away. */
internal fun PlayerRuntimeController.nuvioCNextBlocks121(event: PlayerEvent): Boolean =
    _uiState.value.nuvioCNext121 != null && event != PlayerEvent.OnDismissNextEpisodeCard && event != PlayerEvent.OnDismissPauseOverlay && event != PlayerEvent.OnParentalGuideHide

/** The page's picture: the episode's still from the press until the page has faded away; null = the show's own. */
@Composable
internal fun rememberNuvioCNextStill121(uiState: PlayerUiState, onUp: () -> Unit): String? {
    if (!NuvioCFeatures.NEXT_FADE_121) return null
    val context = LocalContext.current
    val held = remember { arrayOfNulls<String>(1) }
    val next = uiState.nuvioCNext121
    val up = next != null || uiState.showLoadingOverlay
    if (next != null) held[0] = if (uiState.blurUnwatchedEpisodes) null else episodeOverlayBackdropUrl(next.thumbnail)
    LaunchedEffect(up) { if (!up) { delay(600); held[0] = null } }
    LaunchedEffect(next != null) { if (next != null) { delay(60); onUp() } }
    // fetched to the disk while the controls stand open, so it is there at the press
    val coming = uiState.nextEpisode?.thumbnail?.takeIf { uiState.showControls && next == null && !uiState.blurUnwatchedEpisodes }
    LaunchedEffect(coming) {
        val still = episodeOverlayBackdropUrl(coming) ?: return@LaunchedEffect
        delay(700)
        SingletonImageLoader.get(context).enqueue(ImageRequest.Builder(context).data(still).size(64).memoryCachePolicy(CachePolicy.DISABLED).build())
    }
    return held[0]
}

/** What the loading page says: the next episode's words while its page is up. */
internal fun PlayerUiState.nuvioCLoadingWords121(): PlayerUiState {
    val next = nuvioCNext121 ?: return this
    return copy(currentSeason = next.season, currentEpisode = next.episode, currentEpisodeTitle = next.title, description = next.overview, loadingMessage = null)
}
