package com.nuvio.tv

import com.nuvio.tv.ui.components.nuvioCStarringFitCount
import org.junit.Assert.assertEquals
import org.junit.Test

class NuvioCRound80Test {
    @Test fun starringKeepsAsManyWholeNamesAsFit() {
        assertEquals(3, nuvioCStarringFitCount(listOf(100, 200, 300), 300))
        assertEquals(2, nuvioCStarringFitCount(listOf(100, 200, 300), 299))
        assertEquals(1, nuvioCStarringFitCount(listOf(100, 200, 300), 150))
        assertEquals(1, nuvioCStarringFitCount(listOf(100, 200, 300), 50))
        assertEquals(1, nuvioCStarringFitCount(listOf(100), 50))
    }
}
