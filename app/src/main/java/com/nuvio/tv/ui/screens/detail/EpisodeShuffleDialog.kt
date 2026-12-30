package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.EpisodeShuffleSettings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.RandomEpisodePicker
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun EpisodeShuffleDialog(
    meta: Meta,
    shuffleSettings: EpisodeShuffleSettings,
    onSaveSettings: suspend (EpisodeShuffleSettings) -> Boolean,
    watchedEpisodes: Set<Pair<Int, Int>>,
    episodeProgress: Map<Pair<Int, Int>, WatchProgress>,
    onDismiss: () -> Unit,
    onPlay: (Video) -> Unit,
    blurUnwatchedEpisodes: Boolean = false,
    showManualPlayOption: Boolean = false,
    onPlayManually: (Video) -> Unit = onPlay,
    onStartFromBeginning: (Video) -> Unit = onPlay,
    // [fork] round 87 SHUFFLE_KEEP_PICK: open on the kept episode (shuffle on), keep each new pick, Stop shuffle in the preview
    currentPick: Video? = null,
    onKeep: ((Video) -> Unit)? = null,
    onStopShuffle: (() -> Unit)? = null
) {
    val picker by produceState<RandomEpisodePicker?>(null, meta.videos, watchedEpisodes, episodeProgress) {
        val updated = withContext(Dispatchers.Default) { RandomEpisodePicker(meta, watchedEpisodes, episodeProgress) }
        updated.inheritHistoryFrom(value)
        value = updated
    }
    var starting by remember { mutableStateOf(false) }
    var selectedEpisode by remember { mutableStateOf(currentPick) }
    val openedOnPick = currentPick != null // [fork] round 87: Back closes instead of going to the chooser
    var includeWatched by remember { mutableStateOf(shuffleSettings.includeWatched) }
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val readyPicker = picker
    val unwatchedCount = readyPicker?.count(false) ?: 0
    val allCount = readyPicker?.count(true) ?: 0
    val focusAll = includeWatched || unwatchedCount == 0
    val previewEpisode = if (starting) selectedEpisode else selectedEpisode?.let {
        readyPicker?.find(it.id, includeWatched) ?: it.takeIf { openedOnPick && readyPicker == null } // [fork] round 87: no chooser flash while loading
    }

    fun playEpisode(play: (Video) -> Unit) {
        if (starting) return
        val episode = previewEpisode ?: return
        selectedEpisode = episode
        starting = true
        scope.launch {
            try {
                if (onSaveSettings(EpisodeShuffleSettings(enabled = true, includeWatched = includeWatched))) {
                    onKeep?.invoke(episode) // [fork] round 87 SHUFFLE_KEEP_PICK
                    play(episode)
                }
            } finally {
                starting = false
            }
        }
    }

    if (previewEpisode != null) {
        EpisodeShufflePreview(
            meta = meta,
            episode = previewEpisode,
            includeWatched = includeWatched,
            isWatched = readyPicker?.isWatched(previewEpisode) == true,
            isResume = episodeProgress[previewEpisode.season to previewEpisode.episode]?.isInProgress() == true,
            showManualPlayOption = showManualPlayOption,
            blurUnwatchedEpisodes = blurUnwatchedEpisodes,
            canShuffleAgain = (readyPicker?.count(includeWatched) ?: 0) > 1,
            starting = starting,
            onBack = { if (!starting) { if (openedOnPick) onDismiss() else selectedEpisode = null } },
            onPlay = { playEpisode(onPlay) },
            onPlayManually = { playEpisode(onPlayManually) },
            onStartFromBeginning = { playEpisode(onStartFromBeginning) },
            onShuffleAgain = {
                if (!starting) {
                    selectedEpisode = readyPicker?.pick(includeWatched)
                    // [fork] round 87 SHUFFLE_KEEP_PICK: with shuffle on, the new pick replaces the kept one at once
                    if (openedOnPick) selectedEpisode?.let { onKeep?.invoke(it) }
                }
            },
            onStopShuffle = onStopShuffle
        )
        return
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.random_episode_title),
        subtitle = stringResource(R.string.shuffle_choose_episodes),
        width = 420.dp
    ) {
        LaunchedEffect(readyPicker != null, focusAll) {
            if (readyPicker != null) focusRequester.requestFocusAfterFrames()
        }
        when {
            readyPicker == null -> Text(stringResource(R.string.random_episode_loading))
            allCount == 0 -> {
                Text(stringResource(R.string.random_episode_empty_subtitle))
                Button(onClick = onDismiss, modifier = Modifier.focusRequester(focusRequester)) {
                    Text(stringResource(R.string.action_close))
                }
            }
            else -> {
                for (include in listOf(false, true)) {
                    Button(
                        onClick = {
                            includeWatched = include
                            selectedEpisode = readyPicker.pick(include)
                        },
                        enabled = include || unwatchedCount > 0,
                        modifier = Modifier.fillMaxWidth()
                            .then(if (include == focusAll) Modifier.focusRequester(focusRequester) else Modifier),
                        colors = ButtonDefaults.colors(
                            containerColor = NuvioTheme.colors.BackgroundCard,
                            contentColor = NuvioTheme.colors.TextPrimary
                        )
                    ) {
                        Text(stringResource(if (include) R.string.random_episode_include_watched else R.string.random_episode_unwatched))
                    }
                }
                if (unwatchedCount == 0) Text(stringResource(R.string.random_episode_caught_up))
            }
        }
    }
}
