package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound135Test {
    private val r = NuvioCRound135Rules

    @Test
    fun `the two texts take turns`() {
        for (i in 0..100) { val p = i / 100f; assertTrue(r.leaving(p) == 0f || r.coming(p) == 0f) }
        assertEquals(1f, r.leaving(0f), 0f); assertEquals(0f, r.coming(0f), 0f)
        assertEquals(0f, r.leaving(1f), 0f); assertEquals(1f, r.coming(1f), 0f)
    }
}
