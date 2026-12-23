package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 109 CONCIERGE_109: Home's look (card size, corners, hero settings) as it was last drawn, so the
// Concierge page looks the same without reading every setting again. No rows and no Continue Watching are kept.
object NuvioCHomeLook109 {
    @Volatile var look: HomeUiState = HomeUiState(isLoading = false, heroEnrichmentEnabled = true)
        private set

    fun keep(s: HomeUiState) {
        look = s.copy(
            continueWatchingItems = emptyList(), catalogRows = emptyList(), homeRows = emptyList(), heroItems = emptyList(), isLoading = false,
            heroEnrichmentEnabled = true, // the page fills the focused title in itself and says when it can't
            // rows of posters under wide cards, and nothing that grows or plays by itself
            focusedPosterBackdropExpandEnabled = false, focusedPosterBackdropTrailerEnabled = false
        )
    }
}
