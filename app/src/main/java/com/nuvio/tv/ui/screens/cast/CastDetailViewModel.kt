package com.nuvio.tv.ui.screens.cast

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.R
import com.nuvio.tv.core.poster.withCustomPosterUrls
import com.nuvio.tv.core.tmdb.TmdbMetadataService
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CastDetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tmdbMetadataService: TmdbMetadataService,
    private val tmdbSettingsDataStore: TmdbSettingsDataStore,
    private val watchProgressRepository: com.nuvio.tv.domain.repository.WatchProgressRepository,
    private val watchedSeriesStateHolder: com.nuvio.tv.data.local.WatchedSeriesStateHolder,
    private val layoutPreferenceDataStore: com.nuvio.tv.data.local.LayoutPreferenceDataStore,
    val posterOptions: com.nuvio.tv.ui.components.posteroptions.PosterOptionsController,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val personId: Int = savedStateHandle.get<String>("personId")?.toIntOrNull() ?: 0
    val personName: String = (savedStateHandle.get<String>("personName") ?: "").let { raw ->
        runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }
    private val preferCrew: Boolean = savedStateHandle.get<Boolean>("preferCrew") ?: false

    private val _uiState = MutableStateFlow<CastDetailUiState>(CastDetailUiState.Loading)
    val uiState: StateFlow<CastDetailUiState> = _uiState.asStateFlow()

    private val _watchedMovieIds = MutableStateFlow<Set<String>>(emptySet())
    val watchedMovieIds: StateFlow<Set<String>> = _watchedMovieIds.asStateFlow()
    val watchedSeriesIds: StateFlow<Set<String>> = watchedSeriesStateHolder.fullyWatchedSeriesIds

    private val _posterCardCornerRadiusDp = MutableStateFlow(12)
    val posterCardCornerRadiusDp: StateFlow<Int> = _posterCardCornerRadiusDp.asStateFlow()

    init {
        posterOptions.bind(viewModelScope)
        loadPersonDetail()
        observeWatchedStatus()
        viewModelScope.launch {
            layoutPreferenceDataStore.posterCardCornerRadiusDp
                .collect { _posterCardCornerRadiusDp.value = it }
        }
    }

    private fun observeWatchedStatus() {
        viewModelScope.launch {
            watchProgressRepository.observeWatchedMovieIds()
                .collect { ids -> _watchedMovieIds.value = ids }
        }
    }

    // [fork] round 106 FILMOGRAPHY_106: "S1 E3" for guest parts, asked for once focus has rested on the title, kept for the page
    private val _nuvioCEpisodes = MutableStateFlow<Map<String, String>>(emptyMap())
    val nuvioCEpisodes: StateFlow<Map<String, String>> = _nuvioCEpisodes.asStateFlow()
    private val nuvioCEpisodesAsked = mutableSetOf<String>()
    private var nuvioCEpisodeJob: kotlinx.coroutines.Job? = null

    /** [fork] round 107: the role on screen; its episode labels belong to it alone. */
    private var nuvioCRoleShown: String? = null
    fun nuvioCShowRole(role: String?) {
        if (role == nuvioCRoleShown) return
        nuvioCRoleShown = role
        nuvioCEpisodeJob?.cancel()
        nuvioCEpisodesAsked.clear()
        _nuvioCEpisodes.value = emptyMap()
    }

    fun nuvioCOnFilmFocused(key: String?) {
        nuvioCEpisodeJob?.cancel()
        val person = (_uiState.value as? CastDetailUiState.Success)?.personDetail?.nuvioCAs(nuvioCRoleShown) ?: return
        val count = person.nuvioCEpisodeCounts[key] ?: return
        val ids = person.nuvioCCreditIds[key].orEmpty()
        if (key == null || count > 3 || ids.isEmpty() || ids.size > 2 || key in nuvioCEpisodesAsked) return
        nuvioCEpisodeJob = viewModelScope.launch {
            kotlinx.coroutines.delay(250)
            val found = ids.map { tmdbMetadataService.nuvioCCreditEpisodes(it) ?: return@launch }
            nuvioCEpisodesAsked += key
            if (found.any { it.isEmpty() }) return@launch
            com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.episodeLabel(found.flatten(), count.takeIf { ids.size == 1 })
                ?.let { label -> _nuvioCEpisodes.value = _nuvioCEpisodes.value + (key to label) }
        }
    }

    fun retry() {
        _uiState.value = CastDetailUiState.Loading
        loadPersonDetail()
    }

    private fun loadPersonDetail() {
        viewModelScope.launch {
            try {
                val detail = tmdbMetadataService.fetchPersonDetail(
                    personId = personId,
                    preferCrewCredits = preferCrew,
                    language = tmdbSettingsDataStore.settings.first().language
                )
                if (detail != null) {
                    val pattern = layoutPreferenceDataStore.customPosterUrlPattern.first()
                    val enabledScreens = layoutPreferenceDataStore.customPosterEnabledScreens.first()
                    val effectivePattern = com.nuvio.tv.core.poster.patternForScreen(pattern, com.nuvio.tv.core.poster.CustomPosterScreen.DETAILS, enabledScreens)
                    val overlaidDetail = if (effectivePattern.isNotBlank()) {
                        detail.copy(
                            movieCredits = detail.movieCredits.withCustomPosterUrls(effectivePattern),
                            tvCredits = detail.tvCredits.withCustomPosterUrls(effectivePattern)
                        )
                    } else detail
                    _uiState.value = CastDetailUiState.Success(overlaidDetail)
                } else {
                    _uiState.value = CastDetailUiState.Error(
                        context.getString(R.string.cast_error_load_details_for, personName)
                    )
                }
            } catch (e: Exception) {
                _uiState.value = CastDetailUiState.Error(
                    e.message ?: context.getString(R.string.error_unknown)
                )
            }
        }
    }
}
