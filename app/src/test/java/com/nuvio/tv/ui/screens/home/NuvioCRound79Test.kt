package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import org.junit.Assert.assertEquals
import org.junit.Test

// [fork] round 79: Home keeps TMDB cast names across a catalog reload (HOME_CAST_KEEP_79).
class NuvioCRound79Test {

    private fun item(id: String, cast: List<String> = emptyList()) = MetaPreview(
        id = id,
        type = ContentType.MOVIE,
        name = "Film $id",
        poster = null,
        posterShape = PosterShape.POSTER,
        background = null,
        logo = null,
        description = null,
        releaseInfo = null,
        imdbRating = null,
        genres = emptyList(),
        nuvioCCast = cast
    )

    @Test fun reloadKeepsCastNames() {
        val kept = nuvioCKeepCast79(item("tt1", listOf("A", "B")), item("tt1"))
        assertEquals(listOf("A", "B"), kept.nuvioCCast)
    }

    @Test fun freshCastWinsAndNewTitlesStayRaw() {
        assertEquals(listOf("C"), nuvioCKeepCast79(item("tt1", listOf("A")), item("tt1", listOf("C"))).nuvioCCast)
        assertEquals(emptyList<String>(), nuvioCKeepCast79(null, item("tt2")).nuvioCCast)
    }
}
