package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.tasteBecauseTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [fork] Nuvio C round 46: the "Because you…" row's title. */
class NuvioCRound46Test {
    @Test fun becauseTitleNamesTheStars() {
        assertEquals("Because you gave Heat 5 stars", tasteBecauseTitle("Heat", 10))
        assertEquals("Because you gave Heat 4.5 stars", tasteBecauseTitle("Heat", 9))
        assertNull(tasteBecauseTitle("Heat", 8))
        assertNull(tasteBecauseTitle("Heat", null))
    }
}
