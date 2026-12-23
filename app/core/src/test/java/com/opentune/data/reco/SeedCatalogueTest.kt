package com.opentune.data.reco

import com.opentune.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SeedCatalogueTest {
    @Before fun fresh() = SeedCatalogue.reset()

    private fun song(id: String, title: String = "Song $id", artist: String = "Artist $id", dur: String = "3:00") =
        Song(id, title, artist, null, durationText = dur)

    @Test fun entryKeepsRadioWithoutDuplicatesOrLongTracks() {
        val rows = listOf(song("A"), song("B", "Same", "X"), song("B2", "Same", "X"), song("P", dur = "12:00"))
        val e = SeedCatalogue.entryFrom("A", rows, 5)
        assertEquals("A", e.song?.videoId)
        assertEquals(listOf("B"), e.radio.map { it.videoId })
    }

    @Test fun emptyAnswerIsAFailure() {
        val e = SeedCatalogue.entryFrom("A", emptyList(), 7)
        assertNull(e.song)
        assertEquals(7L, e.failedAt)
    }

    @Test fun seedMayResolveToAnotherId() {
        val e = SeedCatalogue.entryFrom("A", listOf(song("A2"), song("C")), 1)
        assertEquals("A2", e.song?.videoId)
        assertEquals(listOf("C"), e.radio.map { it.videoId })
    }

    @Test fun priorFallsDownTheRadio() {
        SeedCatalogue.load(listOf(SeedCatalogue.Entry("A", song("A"), List(4) { song("r$it") })))
        assertEquals(1.0, SeedCatalogue.prior("A"), 1e-9)
        assertEquals(0.8, SeedCatalogue.prior("r0"), 1e-9)
        assertEquals(0.6, SeedCatalogue.prior("r2"), 1e-9)
        assertEquals(0.0, SeedCatalogue.prior("zzz"), 1e-9)
    }

    @Test fun blendSpreadsSeedsThroughRadio() {
        val s = listOf(song("s1"), song("s2"))
        val r = (1..10).map { song("r$it") }
        assertEquals(listOf("s1", "r1", "r2", "r3", "r4", "s2", "r5", "r6", "r7", "r8"), SeedCatalogue.blend(s, r, 10).map { it.videoId })
        assertEquals(r.take(20), SeedCatalogue.blend(emptyList(), r, 20))
        assertTrue(SeedCatalogue.blend(s, emptyList(), 10).size == 2)
    }
}
