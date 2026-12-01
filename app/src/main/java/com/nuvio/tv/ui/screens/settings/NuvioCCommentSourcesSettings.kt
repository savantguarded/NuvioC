package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 69b COMMENTS_V69B: Settings › Tracking › Sources › "Comments sources" (Trakt, IMDb, TMDB),
// a pick-several dialog like Nuvio's other multi-choice settings. Kept in nuvio_c_prefs ("comment_sources"),
// which travels per profile with the fork's synced settings. Trakt still needs Trakt signed in and its comments on.

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import androidx.compose.ui.unit.dp

object NuvioCCommentSourcesPref {
    const val PREFS = "nuvio_c_prefs"
    const val KEY = "comment_sources"
    val ALL = listOf("trakt", "imdb", "tmdb")

    /** Sources picked (all three by default). Pure decode, for tests. */
    fun decode(raw: String?): Set<String> = if (raw == null) ALL.toSet() else raw.split(',').filter { it in ALL }.toSet()
    fun encode(set: Set<String>): String = ALL.filter { it in set }.joinToString(",")

    fun load(context: Context): Set<String> =
        decode(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, set: Set<String>) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY, encode(set)) }

    fun label(s: String) = when (s) { "trakt" -> "Trakt"; "imdb" -> "IMDb"; else -> "TMDB" }
}

@Composable
internal fun NuvioCCommentSourcesRow() {
    if (!(NuvioCFeatures.COMMENTS_V69 && NuvioCFeatures.COMMENTS_V69B)) return
    val context = LocalContext.current
    var picked by remember { mutableStateOf(NuvioCCommentSourcesPref.load(context)) }
    var open by remember { mutableStateOf(false) }
    SettingsActionRow(
        title = "Comments sources",
        subtitle = "Where the details page Comments row reads from",
        value = if (picked.isEmpty()) "Off" else NuvioCCommentSourcesPref.ALL.filter { it in picked }.joinToString(", ") { NuvioCCommentSourcesPref.label(it) },
        onClick = { open = true }
    )
    if (open) {
        SettingsMultiChoiceDialog(
            title = "Comments sources",
            subtitle = "Trakt needs Trakt signed in. With none picked the row is hidden.",
            options = NuvioCCommentSourcesPref.ALL.map { SettingsPickerOption(value = it, title = NuvioCCommentSourcesPref.label(it)) },
            selectedValues = NuvioCCommentSourcesPref.ALL.filter { it in picked },
            onValuesSelected = { values ->
                picked = values.toSet()
                NuvioCCommentSourcesPref.save(context, picked)
                open = false
            },
            onDismiss = { open = false },
            width = 420.dp
        )
    }
}
