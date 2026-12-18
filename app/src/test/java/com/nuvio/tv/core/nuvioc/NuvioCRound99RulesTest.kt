package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Test

class NuvioCRound99RulesTest {

    private val you = "me" to "Charles Eyonomue"
    private val ada = "a" to "Ada Okafor"
    private val tobi = "t" to "Tobi Adeyemi"

    @Test
    fun othersComeBeforeYou() {
        val r = NuvioCRound99Rules.pillNames(listOf(you, ada), "me")
        assertEquals(listOf("Ada Okafor", "Charles Eyonomue"), r.names)
        assertEquals(0, r.extra)
    }

    @Test
    fun capsAtTwoAndCountsTheRest() {
        val r = NuvioCRound99Rules.pillNames(listOf(you, ada, tobi), "me")
        assertEquals(listOf("Ada Okafor", "Tobi Adeyemi"), r.names)
        assertEquals(1, r.extra)
    }

    @Test
    fun blankNamesAreSkippedButCounted() {
        val r = NuvioCRound99Rules.pillNames(listOf(you, "x" to " ", ada), "me")
        assertEquals(listOf("Ada Okafor", "Charles Eyonomue"), r.names)
        assertEquals(1, r.extra)
    }

    @Test
    fun aloneShowsYourName() {
        val r = NuvioCRound99Rules.pillNames(listOf(you), "me")
        assertEquals(listOf("Charles Eyonomue"), r.names)
        assertEquals(0, r.extra)
    }

    @Test
    fun unknownSelfKeepsPartyOrder() {
        val r = NuvioCRound99Rules.pillNames(listOf(you, ada, tobi), null)
        assertEquals(listOf("Charles Eyonomue", "Ada Okafor"), r.names)
        assertEquals(1, r.extra)
    }
}
