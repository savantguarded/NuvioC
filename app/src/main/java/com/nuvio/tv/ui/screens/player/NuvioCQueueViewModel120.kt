package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 QUEUE_120: where the queue's tabs draw from. Made the first time the panel opens and kept until the
// player closes, so each tab asks once per sitting.

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.nuvioc.NuvioCQueueItem
import com.nuvio.tv.core.nuvioc.NuvioCQueueRules
import com.nuvio.tv.core.tmdb.TmdbMetadataService
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import com.nuvio.tv.data.mediaserver.ServerCatalog
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.enabledAddons
import com.nuvio.tv.domain.model.supportsExtra
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.domain.repository.CatalogRepository
import com.nuvio.tv.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
internal class NuvioCQueueViewModel120 @Inject constructor(
    private val library: LibraryRepository,
    private val addons: AddonRepository,
    private val catalogs: CatalogRepository,
    private val servers: ServerCatalog,
    private val tmdb: TmdbService,
    private val tmdbMeta: TmdbMetadataService,
    private val tmdbSettings: TmdbSettingsDataStore
) : ViewModel() {
    /** A tab's posters; no entry = still asking. */
    val lists = mutableStateMapOf<NuvioCQueueTab120, List<NuvioCQueueItem>>()
    var query by mutableStateOf("")
        private set
    private val asked = HashSet<NuvioCQueueTab120>()
    private var searching: Job? = null

    /** [ids]: the title on screen, which is never offered. */
    fun open(tab: NuvioCQueueTab120, controller: PlayerRuntimeController, ids: Set<String>, related: suspend () -> List<MetaPreview>) {
        if (tab == NuvioCQueueTab120.NEXT || !asked.add(tab)) return
        if (tab == NuvioCQueueTab120.SEARCH) { lists[tab] = emptyList(); return }
        viewModelScope.launch {
            val found = try {
                when (tab) {
                    NuvioCQueueTab120.LIKE -> related().map(::item)
                    NuvioCQueueTab120.COLLECTION -> collection(controller, ids)
                    else -> library.libraryItems.first().sortedByDescending { it.listedAt }
                        .map { NuvioCQueueItem(it.id, it.type, it.name, NuvioCQueueRules.year(it.releaseInfo), it.poster) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                asked -= tab // asked again the next time it opens
                emptyList()
            }
            lists[tab] = found.filter { it.id.isNotBlank() && it.id !in ids }.distinctBy { it.id }
        }
    }

    private fun item(m: MetaPreview) = NuvioCQueueItem(m.id, m.apiType, m.name, NuvioCQueueRules.year(m.releaseInfo), m.poster)

    /** Films only: TMDB knows no collections of shows. */
    private suspend fun collection(controller: PlayerRuntimeController, ids: Set<String>): List<NuvioCQueueItem> {
        if (resolvePostPlayContentType(controller.contentType) != ContentType.MOVIE) return emptyList()
        val imdb = ids.firstOrNull { it.startsWith("tt") }
        val id = ids.firstNotNullOfOrNull { tmdb.ensureTmdbId(it, "movie", fallbackImdbId = imdb) } ?: return emptyList()
        val language = tmdbSettings.settings.first().language
        val collection = tmdbMeta.fetchEnrichment(id, ContentType.MOVIE, language)?.collectionId ?: return emptyList()
        return tmdbMeta.fetchMovieCollection(collection, language).items.filterNot { it.id == "tmdb:$id" }.map(::item)
    }

    fun search(text: String) {
        if (text == query) return
        query = text
        searching?.cancel()
        val q = text.trim()
        if (q.length < 2) { lists[NuvioCQueueTab120.SEARCH] = emptyList(); return }
        searching = viewModelScope.launch {
            delay(500)
            lists.remove(NuvioCQueueTab120.SEARCH)
            // the Search page's own add-ons: every catalog that needs nothing but the words
            val targets = (addons.getInstalledAddons().first().enabledAddons() + servers.searchAddons.first()).flatMap { a ->
                a.catalogs.filter { c -> c.supportsExtra("search") && c.extra.none { it.isRequired && !it.name.equals("search", true) } }.map { a to it }
            }
            val answers = arrayOfNulls<List<NuvioCQueueItem>>(targets.size)
            coroutineScope {
                targets.mapIndexed { i, (a, c) ->
                    async {
                        try {
                            withTimeoutOrNull(8_000L) {
                                catalogs.getCatalog(
                                    addonBaseUrl = a.baseUrl, addonId = a.id, addonName = a.displayName, catalogId = c.id, catalogName = c.name, type = c.apiType,
                                    extraArgs = mapOf("search" to q), supportsSkip = false, posterScreen = com.nuvio.tv.core.poster.CustomPosterScreen.SEARCH
                                ).collect { r -> if (r is NetworkResult.Success) { answers[i] = r.data.items.map(::item); show(q, answers) } }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                    }
                }.awaitAll()
            }
            show(q, answers, last = true)
        }
    }

    private fun show(q: String, answers: Array<List<NuvioCQueueItem>?>, last: Boolean = false) {
        val found = NuvioCQueueRules.found(q, answers.filterNotNull().map { l -> l.filter { it.id.isNotBlank() && !it.id.startsWith("__placeholder") && (it.series || it.type.equals("movie", true)) } })
        if (found.isNotEmpty() || last) lists[NuvioCQueueTab120.SEARCH] = found
    }
}
