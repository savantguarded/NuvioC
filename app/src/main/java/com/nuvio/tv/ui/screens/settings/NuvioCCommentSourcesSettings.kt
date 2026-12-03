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
internal fun NuvioCCommentSourcesRow(
    traktConnected: Boolean = false,
    traktReviews: Boolean = false,
    onTraktReviews: (Boolean) -> Unit = {}
) {
    if (!(NuvioCFeatures.COMMENTS_V69 && NuvioCFeatures.COMMENTS_V69B)) return
    val context = LocalContext.current
    var picked by remember { mutableStateOf(NuvioCCommentSourcesPref.load(context)) }
    var open by remember { mutableStateOf(false) }
    // [fork] round 70 REVIEWS_V70: "Review sources"; the Trakt tick is official's showMetaComments key (official sync
    // payloads unchanged), greyed and reading "Connect Trakt" while Trakt isn't connected.
    val v70 = NuvioCFeatures.REVIEWS_V70
    val shown: Set<String> = if (v70) (picked - "trakt") + (if (traktConnected && traktReviews) setOf("trakt") else emptySet()) else picked
    SettingsActionRow(
        title = if (v70) (if (com.nuvio.tv.NuvioCFeatures.REVIEWS_V71) "Review Sources" else "Review sources") else "Comments sources", // round 71: "Review Sources"
        subtitle = if (v70) "Choose where the reviews come from" else "Where the details page Comments row reads from",
        value = if (shown.isEmpty()) "Off" else NuvioCCommentSourcesPref.ALL.filter { it in shown }.joinToString(", ") { NuvioCCommentSourcesPref.label(it) },
        onClick = { open = true }
    )
    if (open) {
        SettingsMultiChoiceDialog(
            title = if (v70) (if (com.nuvio.tv.NuvioCFeatures.REVIEWS_V71) "Review Sources" else "Review sources") else "Comments sources", // round 71: "Review Sources"
            subtitle = if (v70) "With none picked the Reviews row is hidden." else "Trakt needs Trakt signed in. With none picked the row is hidden.",
            options = NuvioCCommentSourcesPref.ALL.map {
                SettingsPickerOption(value = it, title = NuvioCCommentSourcesPref.label(it), description = if (v70 && it == "trakt" && !traktConnected) "Connect Trakt" else null)
            },
            selectedValues = NuvioCCommentSourcesPref.ALL.filter { it in shown },
            onValuesSelected = { values ->
                if (v70) {
                    if (traktConnected && ("trakt" in values) != traktReviews) onTraktReviews("trakt" in values)
                    // keep the old Trakt entry in the fork list as it was; only IMDb / TMDB live there now
                    picked = (values.toSet() - "trakt") + (if ("trakt" in picked) setOf("trakt") else emptySet())
                } else picked = values.toSet()
                NuvioCCommentSourcesPref.save(context, picked)
                open = false
            },
            onDismiss = { open = false },
            width = 420.dp,
            disabledValues = if (v70 && !traktConnected) setOf("trakt") else emptySet()
        )
    }
}
