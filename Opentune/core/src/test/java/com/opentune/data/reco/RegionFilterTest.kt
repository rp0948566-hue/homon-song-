package com.opentune.data.reco

import com.opentune.data.history.PlayRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionFilterTest {
    private val now = 1_000_000_000_000L

    @Test fun findsBuckets() {
        assertEquals("bhojpuri", RegionFilter.bucketOf("Lollipop Lagelu", "Pawan Singh"))
        assertEquals("bhojpuri", RegionFilter.bucketOf("DJ Remix Bhojpuri 2024", "x"))
        assertEquals("haryanvi", RegionFilter.bucketOf("Song", "Sapna Choudhary"))
        assertNull(RegionFilter.bucketOf("Blinding Lights", "The Weeknd"))
    }

    @Test fun blockedUntilFifteenThroughPlaysInThirtyDays() {
        fun rec(i: Int, ago: Long) = PlayRecord("b$i", "Bhojpuri hit $i", "Khesari", durationText = "3:00", playedAt = now - ago, listenedMs = 175_000)
        val few = List(14) { rec(it, 1000) }
        assertTrue(RegionFilter.blocked("Bhojpuri x", "a", few))
        val enough = List(15) { rec(it, 1000) }
        assertEquals(setOf("bhojpuri"), RegionFilter.unlocked(enough, now))
        assertFalse(RegionFilter.blocked("Bhojpuri x", "a", enough.map { it.copy(playedAt = System.currentTimeMillis()) }))
        val old = List(15) { rec(it, 31 * 86_400_000L) }
        assertTrue(RegionFilter.unlocked(old, now).isEmpty())
    }
}
