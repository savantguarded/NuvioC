package com.nuvio.tv

import com.nuvio.tv.ui.screens.detail.nuvioCIsLogoLabel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 66d: logos stay logos (the badge height test went with its test-only accessor in round 83). */
class NuvioCRound66dTest {

    @Test fun dolbyAndDtsStayLogosWordsDoNot() {
        assertTrue(nuvioCIsLogoLabel("DOLBY VISION"))
        assertTrue(nuvioCIsLogoLabel("ATMOS"))
        assertTrue(nuvioCIsLogoLabel("DTS:X"))
        assertFalse(nuvioCIsLogoLabel("4K"))
        assertFalse(nuvioCIsLogoLabel("WEB-DL"))
    }
}
