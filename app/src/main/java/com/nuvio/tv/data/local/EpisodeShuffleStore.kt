package com.nuvio.tv.data.local

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.domain.model.EpisodeShuffleSettings
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

data class EpisodeShuffleProfile(
    val profileId: Int,
    val available: Boolean = false,
    val shows: Map<String, EpisodeShuffleSettings> = emptyMap(),
    val picks: Map<String, com.nuvio.tv.domain.model.NuvioCShufflePick> = emptyMap() // [fork] round 87 SHUFFLE_KEEP_PICK
) {
    fun settings(contentId: String, contentType: String): EpisodeShuffleSettings {
        val saved = shows[contentId] ?: EpisodeShuffleSettings()
        return saved.copy(enabled = saved.enabled && available &&
            (contentType.equals("series", true) || contentType.equals("tv", true)))
    }
}

@Singleton
class EpisodeShuffleStore @Inject constructor(
    private val factory: ProfileDataStoreFactory,
    private val profileManager: ProfileManager,
    private val layoutPreferences: LayoutPreferenceDataStore
) {
    val profiles = profileManager.activeProfileId.flatMapLatest(::observeProfile)

    fun observeProfile(profileId: Int) = combine(
        factory.get(profileId, "episode_shuffle").data,
        layoutPreferences.randomEpisodeEnabledForProfile(profileId)
    ) { preferences, available ->
        EpisodeShuffleProfile(profileId, available, readShuffleSettings(preferences),
            if (com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK) readShufflePicks(preferences) else emptyMap())
    }

    /** [fork] round 87 SHUFFLE_KEEP_PICK: the kept random episode of a show (this TV, per profile). */
    suspend fun savePick(contentId: String, videoId: String, profileId: Int) {
        if (contentId.isBlank() || videoId.isBlank()) return
        factory.get(profileId, "episode_shuffle").edit {
            it[stringPreferencesKey("nuvioc_pick:$contentId")] = videoId
            it[longPreferencesKey("nuvioc_pick_at:$contentId")] = System.currentTimeMillis()
        }
    }

    suspend fun save(contentId: String, settings: EpisodeShuffleSettings, profileId: Int) {
        if (contentId.isBlank()) return
        factory.get(profileId, "episode_shuffle").edit {
            it[booleanPreferencesKey("enabled:$contentId")] = settings.enabled
            it[booleanPreferencesKey("watched:$contentId")] = settings.includeWatched
        }
    }
}

internal fun readShuffleSettings(preferences: Preferences): Map<String, EpisodeShuffleSettings> =
    preferences.asMap().keys.mapNotNull { key ->
        key.name.takeIf { it.startsWith("enabled:") || it.startsWith("watched:") }
            ?.substringAfter(':')?.takeIf(String::isNotBlank)
    }.distinct().associateWith { id ->
        EpisodeShuffleSettings(
            enabled = preferences[booleanPreferencesKey("enabled:$id")] ?: false,
            includeWatched = preferences[booleanPreferencesKey("watched:$id")] ?: false
        )
    }

/** [fork] round 87 SHUFFLE_KEEP_PICK: kept picks; keys never start with "enabled:" / "watched:", so the synced settings skip them. */
internal fun readShufflePicks(preferences: Preferences): Map<String, com.nuvio.tv.domain.model.NuvioCShufflePick> =
    preferences.asMap().keys.mapNotNull { key ->
        key.name.takeIf { it.startsWith("nuvioc_pick:") }?.substringAfter(':')?.takeIf(String::isNotBlank)
    }.distinct().mapNotNull { id ->
        val video = preferences[stringPreferencesKey("nuvioc_pick:$id")]?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        id to com.nuvio.tv.domain.model.NuvioCShufflePick(video, preferences[longPreferencesKey("nuvioc_pick_at:$id")] ?: 0L)
    }.toMap()
