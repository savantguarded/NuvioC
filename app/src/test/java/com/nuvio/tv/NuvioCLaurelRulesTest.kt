package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCLaurelRules as R
import com.nuvio.tv.core.nuvioc.NuvioCLaurelRules.Laurel
import com.nuvio.tv.ui.screens.detail.NuvioCAwardBodies
import com.nuvio.tv.ui.screens.detail.NuvioCAwardBody
import com.nuvio.tv.ui.screens.detail.NuvioCAwardLine
import com.nuvio.tv.ui.screens.detail.NuvioCAwards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** [fork] Nuvio C laurels build: laurel choice, scroll fade, bell rule, watched / rated button looks. */
class NuvioCLaurelRulesTest {

    private fun awards(vararg pairs: Pair<NuvioCAwardBody, List<String>>) =
        NuvioCAwards(pairs.associate { (b, c) -> b to NuvioCAwardLine(c.size, 0, c) })

    @Test fun parasiteGivesOscarsCannesBafta() {
        val rows = listOf(
            "Academy Award for Best Picture", "Academy Award for Best Director",
            "Academy Award for Best International Feature Film", "Academy Award for Best Writing, Original Screenplay",
            "Palme d'Or",
            "BAFTA Award for Best Film Not in the English Language", "BAFTA Award for Best Original Screenplay",
            "Golden Globe Award for Best Foreign Language Film"
        ).map { Triple("win", it, "") }
        val got = R.laurels(NuvioCAwardBodies.group(rows), isShow = false)
        assertEquals(listOf(Laurel("OSCARS", "Best Picture"), Laurel("CANNES", "Palme d'Or"), Laurel("BAFTA", "2 Wins")), got)
    }

    @Test fun orderAndCapOfThree() {
        val got = R.laurels(awards(
            NuvioCAwardBody.GLOBES to listOf("Best Director"),
            NuvioCAwardBody.BAFTA to listOf("Best Editing"),
            NuvioCAwardBody.FESTIVALS to listOf("Golden Lion"),
            NuvioCAwardBody.OSCARS to listOf("Best Sound")
        ), isShow = false)
        assertEquals(listOf("OSCARS", "VENICE", "BAFTA"), got.map { it.label })
        assertEquals(3, got.size)
    }

    @Test fun skipsBodiesWithoutWinsAndOneWinIsSingular() {
        val a = NuvioCAwards(mapOf(
            NuvioCAwardBody.OSCARS to NuvioCAwardLine(0, 4, emptyList()),
            NuvioCAwardBody.GLOBES to NuvioCAwardLine(1, 0, listOf("Best Actor – Drama"))
        ))
        assertEquals(listOf(Laurel("GLOBES", "1 Win")), R.laurels(a, isShow = false))
    }

    @Test fun noWinsGivesNothing() {
        assertTrue(R.laurels(null, false).isEmpty())
        assertTrue(R.laurels(NuvioCAwards(emptyMap()), false).isEmpty())
    }

    @Test fun topPrizesAreNamedCaseInsensitive() {
        val got = R.laurels(awards(
            NuvioCAwardBody.BAFTA to listOf("best film", "Best Director"),
            NuvioCAwardBody.GLOBES to listOf("Best Motion Picture – Drama"),
            NuvioCAwardBody.FESTIVALS to listOf("Golden Bear")
        ), isShow = false)
        assertEquals(listOf(Laurel("BERLIN", "Golden Bear"), Laurel("BAFTA", "Best Film"), Laurel("GLOBES", "Best Picture")), got)
    }

    @Test fun showsLeadWithEmmys() {
        val a = awards(
            NuvioCAwardBody.EMMYS to listOf("Outstanding Drama Series", "Outstanding Lead Actor in a Drama Series"),
            NuvioCAwardBody.OSCARS to listOf("Best Picture")
        )
        assertEquals(listOf(Laurel("EMMYS", "Outstanding Series")), R.laurels(a, isShow = true))
        assertEquals(listOf(Laurel("OSCARS", "Best Picture")), R.laurels(a, isShow = false))
    }

    @Test fun festivalWithTopPrizeWinsOverMoreWins() {
        val got = R.laurels(awards(NuvioCAwardBody.FESTIVALS to listOf("Silver Bear for Best Actor", "Silver Bear Grand Jury Prize", "Golden Lion")), false)
        assertEquals(listOf(Laurel("VENICE", "Golden Lion")), got)
        val counted = R.laurels(awards(NuvioCAwardBody.FESTIVALS to listOf("Silver Lion", "Silver Bear for Best Actor", "Silver Bear Grand Jury Prize")), false)
        assertEquals(listOf(Laurel("BERLIN", "2 Wins")), counted)
    }

    @Test fun scrollFadeClamped() {
        val d = 2f
        assertEquals(1f, R.scrollAlpha(R.scrollProgress(0, 0, d)), 0f)
        assertEquals(0.5f, R.scrollAlpha(R.scrollProgress(0, 96, d)), 0.001f)
        assertEquals(0f, R.scrollAlpha(R.scrollProgress(0, 192, d)), 0f)
        assertEquals(0f, R.scrollAlpha(R.scrollProgress(0, 5000, d)), 0f)
        assertEquals(0f, R.scrollAlpha(R.scrollProgress(2, 0, d)), 0f)
    }

    private val today = LocalDate.of(2026, 12, 16)

    @Test fun bellRule() {
        assertFalse(R.bellShown(false, "2019-05-30T00:00:00.000Z", "2019", false, today)) // released long ago
        assertTrue(R.bellShown(false, "2026-12-16", null, false, today)) // today: recent, may be in cinemas
        assertTrue(R.bellShown(false, "2026-10-01", null, false, today)) // within 120 days
        assertFalse(R.bellShown(false, "2026-08-01", null, false, today)) // past the window
        assertTrue(R.bellShown(false, "2027-03-01", null, false, today)) // upcoming
        assertTrue(R.bellShown(false, null, null, false, today)) // unknown
        assertFalse(R.bellShown(false, null, "1994", false, today)) // year only, long past
        assertTrue(R.bellShown(false, null, "2026", false, today)) // this year, date unknown
        assertTrue(R.bellShown(false, "2019-05-30", null, true, today)) // still on: can be switched off
        assertTrue(R.bellShown(true, "2008-01-20", "2008–2013", false, today)) // shows keep it
    }

    @Test fun buttonLooks() {
        assertEquals(R.Look(R.Fill.CARD, R.Ink.WHITE), R.stateLook(done = false, focused = false))
        assertEquals(R.Look(R.Fill.CARD, R.Ink.ACCENT), R.stateLook(done = true, focused = false))
        assertEquals(R.Look(R.Fill.ACCENT, R.Ink.ON_ACCENT), R.stateLook(done = true, focused = true))
        assertEquals(R.Look(R.Fill.ACCENT, R.Ink.ON_ACCENT), R.stateLook(done = false, focused = true))
    }
}
