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
import com.nuvio.tv.core.util.parseEpisodeReleaseInstant
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import com.nuvio.tv.data.mediaserver.ServerCatalog
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.enabledAddons
import com.nuvio.tv.domain.model.supportsExtra
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.domain.repository.CatalogRepository
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.ui.util.nuvioCRuntimeText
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

/** Round 121: one episode as a row; [still] null = none, or it would give something away. */
internal data class NuvioCQueueEpisode121(val item: NuvioCQueueItem, val still: String?, val detail: String)
/** A show's episodes that are out, by season (specials last); [start] = the season to open on. */
internal class NuvioCQueueShow121(val item: NuvioCQueueItem, val seasons: List<Int>, val episodes: Map<Int, List<NuvioCQueueEpisode121>>, val start: Int)

/** The show on screen as a title in line; null for a film. */
internal fun PlayerRuntimeController.nuvioCOwnShow121(): NuvioCQueueItem? {
    val id = contentId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (resolvePostPlayContentType(contentType) != ContentType.SERIES) return null
    val ui = uiState.value
    return NuvioCQueueItem(id, contentType.orEmpty(), ui.contentName ?: ui.title, ui.releaseYear?.let(NuvioCQueueRules::year), navigationArgs.poster)
}

internal fun nuvioCEpisodeItem121(show: NuvioCQueueItem, v: Video): NuvioCQueueItem? {
    val season = v.season ?: return null
    val episode = v.episode ?: return null
    return show.copy(season = season, episode = episode, episodeName = NuvioCEpisodeTitles.known(v) ?: v.title.takeIf { it.isNotBlank() }, video = v.id)
}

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
    /** Shows whose episodes were opened, by id; no entry = still asking. */
    val shows = mutableStateMapOf<String, NuvioCQueueShow121>()
    private val asking = HashSet<String>()
    private val asked = HashSet<NuvioCQueueTab120>()
    private var searching: Job? = null

    fun openShow(show: NuvioCQueueItem, controller: PlayerRuntimeController) {
        if (show.id in shows || !asking.add(show.id)) return
        viewModelScope.launch {
            try {
                val own = show.id == controller.contentId
                val videos = controller.metaVideos.takeIf { own && it.isNotEmpty() }
                    ?: controller.metaRepository.getCachedMeta(show.type, show.id)?.videos?.takeIf { it.isNotEmpty() }
                    ?: (controller.metaRepository.getMetaFromAllAddons(type = show.type, id = show.id).first { it !is NetworkResult.Loading } as? NetworkResult.Success)?.data?.videos.orEmpty()
                val seen = controller.watchProgressRepository.getAllEpisodeProgress(show.id).first()
                val now = System.currentTimeMillis()
                val hide = controller.uiState.value.blurUnwatchedEpisodes
                val out = videos.filter { it.season != null && it.episode != null && it.available != false && (parseEpisodeReleaseInstant(it.released)?.toEpochMilli() ?: 0L) <= now }
                    .sortedWith(compareBy({ it.season }, { it.episode })).distinctBy { it.season to it.episode }
                val rows = out.groupBy { it.season ?: 0 }.mapValues { (_, l) ->
                    l.mapNotNull { v ->
                        val item = nuvioCEpisodeItem121(show, v) ?: return@mapNotNull null
                        val watched = seen[(v.season ?: 0) to (v.episode ?: 0)]?.isCompleted() == true
                        val length = v.runtime?.takeIf { it > 0 }?.let(::nuvioCRuntimeText)
                        NuvioCQueueEpisode121(item, v.thumbnail?.takeIf { watched || !hide }, listOfNotNull("S${v.season} E${v.episode}", length).joinToString(" \u00B7 "))
                    }
                }
                val seasons = com.nuvio.tv.core.nuvioc.NuvioCRound140Rules.seasons( // round 140: specials when they are shown
                    rows.keys.filter { it > 0 }.sorted() + rows.keys.filter { it <= 0 }, com.nuvio.tv.core.nuvioc.NuvioCPrefs.showSpecials(controller.context), if (own) controller.currentSeason else null
                )
                val last = out.lastOrNull { seen[(it.season ?: 0) to (it.episode ?: 0)] != null }?.season
                val start = listOf(if (own) controller.currentSeason else last).firstOrNull { it in seasons } ?: seasons.firstOrNull() ?: 1
                shows[show.id] = NuvioCQueueShow121(show, seasons, rows, start)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                asking -= show.id // asked again the next time it opens
                shows[show.id] = NuvioCQueueShow121(show, emptyList(), emptyMap(), 1)
            }
        }
    }

    /** [ids]: the title on screen, which is never offered. */
    fun open(tab: NuvioCQueueTab120, controller: PlayerRuntimeController, ids: Set<String>, related: suspend () -> List<MetaPreview>) {
        if (tab == NuvioCQueueTab120.NEXT || tab == NuvioCQueueTab120.EPISODES || !asked.add(tab)) return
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
