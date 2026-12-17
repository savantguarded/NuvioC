package com.nuvio.tv.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCShuffleKeepTest {
    private fun ep(id: String, s: Int, e: Int, available: Boolean? = null) =
        Video(id = id, title = id, released = null, thumbnail = null, season = s, episode = e, overview = null, available = available)

    private val videos = listOf(ep("a", 1, 1), ep("b", 1, 2), ep("c", 2, 1, available = false))

    @Test fun keptWhileNothingPlayedSince() {
        val pick = NuvioCShufflePick("b", at = 1_000)
        assertEquals("b", NuvioCShuffleKeep.keptVideo(pick, videos, false, emptySet(), lastPlayedAt = 900)?.id)
        assertEquals("b", NuvioCShuffleKeep.keptVideo(pick, videos, false, emptySet(), lastPlayedAt = null)?.id)
    }

    @Test fun droppedOncePlayedAfterPick() {
        assertNull(NuvioCShuffleKeep.keptVideo(NuvioCShufflePick("b", 1_000), videos, true, emptySet(), lastPlayedAt = 1_001))
    }

    @Test fun watchedOnlyWhenAllowed() {
        val pick = NuvioCShufflePick("b", 1_000)
        assertNull(NuvioCShuffleKeep.keptVideo(pick, videos, false, setOf(1 to 2), null))
        assertEquals("b", NuvioCShuffleKeep.keptVideo(pick, videos, true, setOf(1 to 2), null)?.id)
    }

    @Test fun goneOrUnavailableEpisodeDropped() {
        assertNull(NuvioCShuffleKeep.keptVideo(NuvioCShufflePick("zzz", 1), videos, true, emptySet(), null))
        assertNull(NuvioCShuffleKeep.keptVideo(NuvioCShufflePick("c", 1), videos, true, emptySet(), null))
        assertNull(NuvioCShuffleKeep.keptVideo(null, videos, true, emptySet(), null))
    }

    @Test fun newestPickWins() {
        val stored = NuvioCShufflePick("a", 100)
        val mem = NuvioCShuffleKeep.remember(42, "show-x", "b", at = 200)
        assertEquals(mem, NuvioCShuffleKeep.current(42, "show-x", stored))
        assertEquals(NuvioCShufflePick("a", 300), NuvioCShuffleKeep.current(42, "show-x", NuvioCShufflePick("a", 300)))
        assertEquals(stored, NuvioCShuffleKeep.current(42, "other", stored))
    }
}
