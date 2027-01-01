package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCSync138Test {
    @Test
    fun `matching starts with the picture up and a few seconds loaded`() {
        assertFalse(NuvioCSync138Rules.mayStart(picture = false, ready = true, aheadMs = 20_000, loading = true, waitedMs = 2_000))
        assertFalse(NuvioCSync138Rules.mayStart(picture = true, ready = true, aheadMs = 3_000, loading = true, waitedMs = 2_000))
        assertFalse(NuvioCSync138Rules.mayStart(picture = true, ready = false, aheadMs = 9_000, loading = true, waitedMs = 2_000)) // it is catching up
        assertTrue(NuvioCSync138Rules.mayStart(picture = true, ready = true, aheadMs = 4_000, loading = true, waitedMs = 2_000))
        assertTrue(NuvioCSync138Rules.mayStart(picture = true, ready = true, aheadMs = 2_000, loading = false, waitedMs = 2_000)) // it has all it wants
        assertTrue(NuvioCSync138Rules.mayStart(picture = false, ready = false, aheadMs = 0, loading = true, waitedMs = 25_000)) // never for ever
    }

    @Test
    fun `the next episode is read only with plenty of this one loaded`() {
        assertFalse(NuvioCSync138Rules.mayReadNext(ready = true, aheadMs = 8_000, loading = true))
        assertFalse(NuvioCSync138Rules.mayReadNext(ready = false, aheadMs = 30_000, loading = false))
        assertTrue(NuvioCSync138Rules.mayReadNext(ready = true, aheadMs = 20_000, loading = true))
        assertTrue(NuvioCSync138Rules.mayReadNext(ready = true, aheadMs = 8_000, loading = false))
    }

    @Test
    fun `built-in lines pass while the built-in subtitle is held and never beside the add-on one`() {
        assertFalse(NuvioCSync138Rules.addonOnScreen(attached = true, held = true))
        assertTrue(NuvioCSync138Rules.addonOnScreen(attached = true, held = false))
        assertFalse(NuvioCSync138Rules.addonOnScreen(attached = false, held = false))
    }
}
