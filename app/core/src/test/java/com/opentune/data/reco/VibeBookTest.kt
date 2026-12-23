package com.opentune.data.reco

import com.opentune.data.history.PlayRecord
import com.opentune.data.library.SongRef
import com.opentune.data.model.QueueTier
import com.opentune.data.model.Song
import com.opentune.data.reco.VibeBook.SkipMark
import com.opentune.data.reco.VibeBook.State
import java.time.ZoneOffset
import kotlin.math.tanh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VibeBookTest {
    private val day = 86_400_000L
    private val t0 = 100 * day

    @Before fun fresh() { SeedCatalogue.reset(); VibeBook.reset(); TasteModel.reset(); ListeningSession.clear() }

    private fun play(id: String, artist: String, t: Long) = PlayRecord(id, id, artist, durationText = "3:00", playedAt = t, listenedMs = 175_000)
    private fun song(id: String, artist: String, tier: QueueTier = QueueTier.AUTOPLAY) =
        Song(id, id, artist, null, durationText = "3:00", queueTier = tier)

    private fun rep(
        records: List<PlayRecord> = emptyList(), skips: List<SkipMark> = emptyList(), liked: List<SongRef> = emptyList(),
        disliked: Set<String> = emptySet(), seeds: List<SeedCatalogue.SeedFamily> = emptyList(), now: Long,
        families: List<VibeBook.Family> = emptyList(),
    ) = VibeBook.replay(records, skips, liked, disliked, seeds, families, emptyMap(), now, ZoneOffset.UTC)

    @Test fun seedWeightFadesWithPlays() {
        fun w(n: Int) = rep(records = List(n) { play("s$it", "a", t0 + it) }, now = t0 + day).seedWeight
        assertEquals(1.0, w(0), 1e-9)
        assertEquals(0.5, w(100), 1e-9)
        assertEquals(0.25, w(300), 1e-9)
        assertEquals(0.05, w(10_000), 1e-9)
    }

    @Test fun adjustAddsSeedPriorAndVibe() {
        SeedCatalogue.load(listOf(SeedCatalogue.Entry("A", song("A", "seedy"))))
        val seed = VibeBook.Vibe("seed:A", "A", State.SEED)
        val snap = VibeBook.Snapshot(0.5, mapOf("seed:A" to seed, "a:x" to VibeBook.Vibe("a:x", "x", State.NEW, 0.5)),
            VibeBook.Classifier(mapOf("A" to "seed:A")))
        assertEquals(0.85, VibeBook.adjust(song("A", "seedy"), 0.6, snap), 1e-9)
        assertEquals(0.975, VibeBook.adjust(song("n", "x"), 0.9, snap), 1e-9)
        assertEquals(0.7, VibeBook.adjust(song("n", "x"), 0.7, VibeBook.Snapshot.EMPTY), 1e-9)
    }

    @Test fun oneOffBingeStaysTasting() {
        val s = rep(records = List(10) { play("b$it", "Y", t0) }, now = t0)
        val v = s.vibes["a:y"]!!
        assertEquals(State.TASTING, v.state)
        assertEquals(1, v.days14)
        assertEquals(tanh(2.5), v.score, 1e-6)
    }

    @Test fun sustainedListeningIsTrusted() {
        val r = listOf(0, 2, 5).flatMap { d -> List(2) { play("d$d$it", "Y", t0 + d * day) } }
        assertEquals(State.TRUSTED, rep(records = r, now = t0 + 5 * day).vibes["a:y"]!!.state)
    }

    @Test fun retiresAfterSkipsAndWakesAfterCooldown() {
        val sk = listOf(true, true, false, true).mapIndexed { i, e -> SkipMark(t0, "k$i", "y", e, false) }
        val at20 = rep(skips = sk, now = t0 + 20 * day).vibes["a:y"]!!
        assertEquals(State.RETIRED, at20.state)
        assertEquals(t0 + 21 * day, at20.retiredUntil)
        val at21 = rep(skips = sk, now = t0 + 21 * day).vibes["a:y"]!!
        assertEquals(State.TASTING, at21.state)
        assertEquals(tanh(-0.9 / 4), at21.score, 1e-6)
    }

    @Test fun threeEarlySkipsRetire() {
        val sk = List(3) { SkipMark(t0, "k$it", "y", true, false) }
        assertEquals(State.RETIRED, rep(skips = sk, now = t0).vibes["a:y"]!!.state)
    }

    @Test fun twoDislikesRetire() {
        val r = listOf(play("z1", "Z", t0), play("z2", "Z", t0 + 1))
        assertEquals(State.RETIRED, rep(records = r, disliked = setOf("z1", "z2"), now = t0 + day).vibes["a:z"]!!.state)
    }

    @Test fun seedDemotedBySkips() {
        val fam = SeedCatalogue.SeedFamily("seed:A", "A", setOf("A"), setOf("seedy"))
        val sk = List(6) { SkipMark(t0, "A", "seedy", false, false) }
        val s = rep(skips = sk, seeds = listOf(fam), now = t0)
        assertEquals(State.TASTING, s.vibes["seed:A"]!!.state)
        SeedCatalogue.load(listOf(SeedCatalogue.Entry("A", song("A", "seedy"))))
        // No seed prior any more: only the vibe's own (negative) score moves it.
        assertEquals(0.4 + 0.15 * s.vibes["seed:A"]!!.score, VibeBook.adjust(song("A", "seedy"), 0.4, s), 1e-9)
    }

    @Test fun twoLikesOnTwoDaysTrust() {
        val liked = listOf(SongRef("l1", "l1", "W", likedAt = t0 + day), SongRef("l2", "l2", "W", likedAt = t0 + day))
        val r = listOf(play("w1", "W", t0), play("w2", "W", t0 + day))
        assertEquals(State.TRUSTED, rep(records = r, liked = liked, now = t0 + day).vibes["a:w"]!!.state)
    }

    @Test fun songSkipsWithinSixtyDaysFeedTheTasteModel() {
        val now = t0 + 100 * day
        val sk = listOf(SkipMark(now - day, "s", "y", false, false), SkipMark(now - 2 * day, "s", "y", false, false), SkipMark(now - 61 * day, "s", "y", false, false))
        val s = rep(skips = sk, now = now)
        assertEquals(2, s.songSkips["s"])
        val taste = TasteModel.Taste(emptyList(), emptySet(), skips = mapOf("s" to 2))
        assertEquals(1.0, TasteModel.features(song("s", "y"), 0.5, taste)[4], 1e-9)
    }

    private fun trustedSnap(trusted: List<Song>, other: Map<String, State>): VibeBook.Snapshot {
        val vibes = HashMap<String, VibeBook.Vibe>()
        trusted.forEach { vibes["a:" + it.artist] = VibeBook.Vibe("a:" + it.artist, it.artist, State.TRUSTED) }
        other.forEach { (a, st) -> vibes["a:$a"] = VibeBook.Vibe("a:$a", a, st) }
        return VibeBook.Snapshot(0.5, vibes)
    }

    @Test fun shapeBatchGivesTastingSlotsOnlyAmongTrusted() {
        val t = (1..8).map { song("t$it", "ta$it") }
        val n = listOf(song("n1", "na1"), song("n2", "na2"))
        val snap = trustedSnap(t, mapOf("na1" to State.NEW, "na2" to State.NEW))
        val session = ListeningSession.Snapshot(emptyList())
        val out = VibeBook.shapeBatch(t + n, null, session, snap).map { it.videoId }
        assertEquals(listOf("t1", "t2", "n1", "t3", "t4", "t5", "t6", "t7", "t8"), out)
        val few = VibeBook.shapeBatch(t.take(3) + n, null, session, snap).map { it.videoId }
        assertEquals((t.take(3) + n).map { it.videoId }, few)
        val snap2 = trustedSnap(t, mapOf("na1" to State.RETIRED, "na2" to State.NEW))
        assertTrue("n1" !in VibeBook.shapeBatch(t + n, null, session, snap2).map { it.videoId })
    }

    @Test fun learnRadioCreatesFamiliesButSeedsAndNewOnesDoNotGrow() {
        val radio = (1..20).map { song("r$it", "ra$it") }
        val snap = VibeBook.Snapshot.EMPTY
        VibeBook.learnRadio(song("x1", "X"), radio, snap, t0)
        val fam = VibeBook.bookFamilies().single()
        assertEquals("a:x", fam.id)
        assertEquals(16, fam.artists.size)
        VibeBook.learnRadio(song("x2", "X"), (21..30).map { song("q$it", "qa$it") }, snap, t0)
        assertEquals(16, VibeBook.bookFamilies().single().artists.size)
        val trusted = VibeBook.Snapshot(0.5, mapOf("a:x" to VibeBook.Vibe("a:x", "X", State.TRUSTED)),
            VibeBook.Classifier(artistIndex = mapOf("x" to listOf("a:x"))))
        VibeBook.learnRadio(song("x3", "X"), (21..30).map { song("q$it", "qa$it") }, trusted, t0)
        assertEquals(26, VibeBook.bookFamilies().single().artists.size)
        val seedSnap = VibeBook.Snapshot(0.5, emptyMap(), VibeBook.Classifier(mapOf("S" to "seed:S")))
        VibeBook.learnRadio(song("S", "Sa"), radio, seedSnap, t0)
        assertEquals(1, VibeBook.bookFamilies().size)
    }
}
