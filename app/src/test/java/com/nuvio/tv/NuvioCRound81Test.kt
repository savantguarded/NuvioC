package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound81Rules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [fork] Nuvio C round 81: the pure rules behind the round's tweaks. */
class NuvioCRound81Test {

    @Test
    fun firstSentence_stopsAtTheFirstRealSentenceEnd() {
        assertEquals(
            "Twenty years after modern civilization has been destroyed, Joel is hired to smuggle Ellie out of a quarantine zone.",
            NuvioCRound81Rules.firstSentence(
                "Twenty years after modern civilization has been destroyed, Joel is hired to smuggle Ellie out of a quarantine zone. " +
                    "What starts as a small job soon becomes a brutal journey."
            )
        )
    }

    @Test
    fun firstSentence_ignoresShortAbbreviationEnds() {
        assertEquals(
            "Dr. Strange and Mr. Wong team up to stop a threat to the multiverse!",
            NuvioCRound81Rules.firstSentence("Dr. Strange and Mr. Wong team up to stop a threat to the multiverse! Then more happens.")
        )
    }

    @Test
    fun firstSentence_wholeTextWhenNoEnd_andNullWhenBlank() {
        assertEquals("A man, a plan, a canal", NuvioCRound81Rules.firstSentence("  A man,  a plan, a canal "))
        assertNull(NuvioCRound81Rules.firstSentence("   "))
        assertNull(NuvioCRound81Rules.firstSentence(null))
    }

    @Test
    fun worstSeverity_picksTheHighest() {
        assertEquals(3, NuvioCRound81Rules.worstSeverity(listOf("Mild", "Severe", "Moderate")))
        assertEquals(2, NuvioCRound81Rules.worstSeverity(listOf("Mild", "Moderate")))
        assertEquals(1, NuvioCRound81Rules.worstSeverity(listOf("Mild", "None")))
        assertEquals(0, NuvioCRound81Rules.worstSeverity(listOf("None")))
        assertEquals(0, NuvioCRound81Rules.worstSeverity(emptyList()))
    }

    @Test
    fun tidyHudValue_bracketsAveragesAndDotsTheRest() {
        assertEquals("9% (avg 16%)", NuvioCRound81Rules.tidyHudValue("9%   avg 16%"))
        assertEquals("103.3s (avg 86.2s)", NuvioCRound81Rules.tidyHudValue("103.3s   avg 86.2s"))
        assertEquals("0.0 Mbps (avg 10.2)", NuvioCRound81Rules.tidyHudValue("0.0 Mbps   avg 10.2"))
        assertEquals("85 / 384 MB · native 73 / 232 MB", NuvioCRound81Rules.tidyHudValue("85 / 384 MB   native 73 / 232 MB"))
        assertEquals("4.8 Mbps file · 2.1 GB", NuvioCRound81Rules.tidyHudValue("4.8 Mbps file   2.1 GB"))
        assertEquals("1.91 GHz", NuvioCRound81Rules.tidyHudValue("1.91 GHz"))
    }
}
