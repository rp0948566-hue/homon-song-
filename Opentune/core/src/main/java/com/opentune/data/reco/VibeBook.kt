package com.opentune.data.reco

import android.content.Context
import com.opentune.data.DebugLog as Log
import com.opentune.data.SavedFile
import com.opentune.data.history.History
import com.opentune.data.history.PlayRecord
import com.opentune.data.library.HiddenList
import com.opentune.data.library.LibraryStore
import com.opentune.data.library.SongRef
import com.opentune.data.model.QueueTier
import com.opentune.data.model.Song
import com.opentune.data.model.durationMillis
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.TreeSet
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the listener is into, as vibes: the starter set's seeds (each with its radio) and the
 * artists they play. Every vibe is SEED, NEW, TASTING, TRUSTED or RETIRED, worked out by replaying
 * the history, the skips under 30 s, the likes and the dislikes (see [replay]); nothing is kept
 * but the skip log, the families that grew from the listener's own plays and the unplayable list.
 */
object VibeBook {
    internal const val DAY = 86_400_000L
    const val HALF_LIFE_MS = 21 * DAY
    const val EARLY_MS = 8_000L
    const val REPLAY_WINDOW = 7 * DAY
    const val DAYS_WINDOW = 14 * DAY
    const val SEED_HALF = 100.0
    const val SEED_FLOOR = 0.05
    const val SEED_BONUS = 0.5
    const val VIBE_W = 0.15
    const val TRUSTED_BONUS = 0.05
    const val RETIRED_PENALTY = 0.5
    const val ARTIST_PRIOR = 0.5
    const val SKIPS_FOR_TASTE_MS = 60 * DAY
    const val UNPLAYABLE_MS = 30 * DAY
    private const val MAX_SKIPS = 2000
    private const val MAX_FAMILIES = 150
    private const val MAX_FAMILY_ARTISTS = 60

    enum class State { SEED, NEW, TASTING, TRUSTED, RETIRED }

    @Serializable
    data class SkipMark(val at: Long, val id: String, val artist: String, val early: Boolean, val chosen: Boolean)

    @Serializable
    data class Family(val id: String, val label: String, val artists: List<String>, val createdAt: Long)

    @Serializable
    data class Book(
        val v: Int = 1,
        val skips: List<SkipMark> = emptyList(),
        val families: List<Family> = emptyList(),
        val unplayable: Map<String, Long> = emptyMap(),
    )

    /** [score] is the vibe's V, -1..1. */
    data class Vibe(
        val id: String,
        val label: String,
        val state: State,
        val score: Double = 0.0,
        val days14: Int = 0,
        val throughs: Double = 0.0,
        val skipRate: Double = 0.0,
        val retiredUntil: Long = 0,
    )

    /** Which vibe a song belongs to: its seed, else the best vibe of its artist, else the artist's own. */
    class Classifier(val seedIndex: Map<String, String> = emptyMap(), val artistIndex: Map<String, List<String>> = emptyMap()) {
        fun idOf(videoId: String, artist: String, rank: (String) -> Double): String {
            seedIndex[videoId]?.let { return it }
            val a = ListeningSession.artistKey(artist)
            val cands = artistIndex[a]
            if (!cands.isNullOrEmpty()) return cands.maxBy { rank(it) }
            return if (a.isEmpty()) "a:#$videoId" else "a:$a"
        }
        companion object { val EMPTY = Classifier() }
    }

    private fun rankOf(state: State) = when (state) { State.SEED, State.TRUSTED -> 3; State.TASTING -> 2; State.NEW -> 1; State.RETIRED -> 0 }

    class Snapshot(
        val seedWeight: Double = 1.0,
        val vibes: Map<String, Vibe> = emptyMap(),
        val classifier: Classifier = Classifier.EMPTY,
        val songSkips: Map<String, Int> = emptyMap(),
        val unplayable: Set<String> = emptySet(),
    ) {
        fun vibeOf(videoId: String, artist: String): Vibe {
            val id = classifier.idOf(videoId, artist) { vibes[it]?.let { v -> rankOf(v.state) * 10 + v.score } ?: 10.0 }
            return vibes[id] ?: Vibe(id, HiddenList.mainArtist(artist).ifEmpty { id }, State.NEW)
        }
        fun vibeOf(song: Song): Vibe = vibeOf(song.videoId, song.artist)
        fun isTasting(song: Song): Boolean = vibeOf(song).state.let { it == State.NEW || it == State.TASTING }

        companion object { val EMPTY = Snapshot() }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saved: SavedFile? = null

    private val _book = MutableStateFlow(Book())
    private val _state = MutableStateFlow(Snapshot.EMPTY)
    val state: StateFlow<Snapshot> = _state.asStateFlow()

    @OptIn(FlowPreview::class)
    fun init(context: Context) {
        val store = SavedFile(File(context.filesDir, "vibe_book.json"), "VibeBook").also { saved = it }
        _book.value = store.read(Book()) { json.decodeFromString(Book.serializer(), it) }.let { if (it.v != 1) Book() else it }
        scope.launch {
            _book.drop(1).onEach { store.dirty = true }.debounce(1_500).collect { b ->
                runCatching { store.write(json.encodeToString(Book.serializer(), b)) }
                    .onFailure { Log.w("VibeBook", "Couldn't save: ${it.message}") }
            }
        }
        scope.launch {
            combine(History.records, LibraryStore.liked, LibraryStore.disliked, _book, SeedCatalogue.entries) { _, _, _, _, _ -> Unit }
                .debounce(500).collect {
                    runCatching {
                        val snap = withContext(Dispatchers.Default) { recompute() }
                        _state.value = snap
                    }.onFailure { Log.w("VibeBook", "Couldn't replay: ${it.message}") }
                }
        }
    }

    fun flush() { saved?.flushIfDirty { json.encodeToString(Book.serializer(), _book.value) } }

    private fun recompute(now: Long = System.currentTimeMillis()): Snapshot {
        val book = _book.value
        val catalogue = HashMap<String, String>()
        SeedCatalogue.entries.value.forEach { e -> (listOfNotNull(e.song) + e.radio).forEach { catalogue[it.videoId] = it.artist } }
        return replay(
            History.records.value, book.skips, LibraryStore.liked.value, LibraryStore.disliked.value,
            SeedCatalogue.families(), book.families, book.unplayable, now, catalogue = catalogue,
        )
    }

    internal fun bookFamilies(): List<Family> = _book.value.families

    internal fun reset() {
        _book.value = Book(); _state.value = Snapshot.EMPTY
    }

    // ---- events ----

    /** A song let play under 30 s. [early]: under [EARLY_MS]. [chosen]: the listener asked for it rather than AutoPlay. */
    fun skipped(song: Song, early: Boolean, chosen: Boolean, now: Long = System.currentTimeMillis()) {
        val mark = SkipMark(now, song.videoId, ListeningSession.artistKey(song.artist), early, chosen)
        _book.update { it.copy(skips = (it.skips + mark).takeLast(MAX_SKIPS)) }
    }

    fun markUnplayable(id: String, now: Long = System.currentTimeMillis()) {
        _book.update { b -> b.copy(unplayable = b.unplayable.filterValues { now - it < UNPLAYABLE_MS } + (id to now)) }
    }

    /** An artist's vibe learns the artists its radio names, once trusted (a new one starts with its own). */
    fun learnRadio(anchor: Song, radio: List<Song>, snap: Snapshot = state.value, now: Long = System.currentTimeMillis()) {
        val v = snap.vibeOf(anchor)
        if (v.id.startsWith("seed:") || v.id.startsWith("a:#")) return
        _book.update { b ->
            val existing = b.families.firstOrNull { it.id == v.id }
            val created = existing == null
            if (!created && v.state != State.TRUSTED) return@update b
            val base = existing ?: Family(v.id, HiddenList.mainArtist(anchor.artist), listOf(ListeningSession.artistKey(anchor.artist)), now)
            val grown = (base.artists + radio.map { ListeningSession.artistKey(it.artist) }.filter { it.isNotEmpty() }.take(15))
                .distinct().take(MAX_FAMILY_ARTISTS)
            var list = b.families.filterNot { it.id == v.id } + base.copy(artists = grown)
            while (list.size > MAX_FAMILIES) {
                val victim = list.filter { snap.vibes[it.id]?.state.let { s -> s == null || s == State.NEW } }.minByOrNull { it.createdAt }
                    ?: list.minBy { it.createdAt }
                list = list - victim
            }
            b.copy(families = list)
        }
    }

    // ---- scoring ----

    fun adjust(song: Song, p: Double, snap: Snapshot = state.value): Double {
        val v = snap.vibeOf(song)
        // The starter set's artists count as followed: a song by one gets at least ARTIST_PRIOR.
        val prior = if (v.state == State.SEED) max(SeedCatalogue.prior(song.videoId), ARTIST_PRIOR) else 0.0
        val bonus = when (v.state) { State.TRUSTED -> TRUSTED_BONUS; State.RETIRED -> -RETIRED_PENALTY; else -> 0.0 }
        return p + SEED_BONUS * snap.seedWeight * prior + VIBE_W * v.score + bonus
    }

    /** The song belongs to the starter set's vibe or one the listener trusts. */
    fun fits(song: Song, snap: Snapshot = state.value): Boolean =
        snap.vibeOf(song).state.let { it == State.SEED || it == State.TRUSTED } || SeedCatalogue.fits(song.videoId, song.artist)

    fun blocked(song: Song, snap: Snapshot = state.value): Boolean =
        song.videoId in snap.unplayable || RegionFilter.blocked(song) || snap.vibeOf(song).state == State.RETIRED

    fun shapeBatch(batch: List<Song>, anchor: Song?, session: ListeningSession.Snapshot, snap: Snapshot = state.value): List<Song> {
        if (batch.size < 2) return batch
        val anchorVibe = anchor?.let { snap.vibeOf(it).id }
        val anchorArtists: Set<String> = anchorVibe?.let { id ->
            _book.value.families.firstOrNull { it.id == id }?.artists?.toSet()
                ?: SeedCatalogue.families().firstOrNull { it.id == id }?.artists
        } ?: emptySet()
        val clean = batch.filter { s ->
            s.videoId !in snap.unplayable && !RegionFilter.blocked(s) &&
                snap.vibeOf(s).let { it.state != State.RETIRED || it.id == anchorVibe }
        }
        // Until there is real taste (about 25 plays) AutoPlay stays with the starter set's vibe and trusted ones.
        val fitting = if (snap.seedWeight >= 0.8) clean.filter { fits(it, snap) } else clean
        val kept = if (fitting.size >= 5) fitting else clean
        fun untrusted(s: Song): Boolean {
            val v = snap.vibeOf(s)
            return v.id != anchorVibe && ListeningSession.artistKey(s.artist) !in anchorArtists && (v.state == State.NEW || v.state == State.TASTING)
        }
        val (taste, trusted) = kept.partition(::untrusted)
        var eps = (0.5 * session.discoveryShare()).coerceIn(0.05, 0.20)
        if (snap.seedWeight >= 0.8) eps = min(eps, 0.10)
        if (session.autoplaySkipStreak >= 2) eps = 0.0
        val maxT = if (eps == 0.0 || kept.size < 5) 0 else min(3, max(1, (kept.size * eps).toInt()))
        if (trusted.size < 5) return kept
        val gap = if (eps == 0.0) 4 else max(4, (1 / eps).roundToInt())
        val out = trusted.toMutableList()
        taste.take(maxT).forEachIndexed { i, s -> out.add(min(out.size, 2 + i * gap), s) }
        return out
    }

    fun reason(song: Song, snap: Snapshot = state.value): String? {
        val v = snap.vibeOf(song)
        val isSeed = SeedCatalogue.entries.value.any { it.id == song.videoId || it.song?.videoId == song.videoId }
        val base = when {
            isSeed -> SeedCatalogue.SUBTITLE
            v.state == State.SEED -> "In the radio of “${v.label}” from the starter set"
            v.state == State.TRUSTED -> "You keep coming back to ${v.label}"
            v.state == State.NEW || v.state == State.TASTING -> "Trying something new: ${v.label}. Like or skip to teach Honmoon"
            else -> "Picked from what you play"
        }
        val week = System.currentTimeMillis() - REPLAY_WINDOW
        val n = History.records.value.count { it.videoId == song.videoId && it.playedAt >= week }
        return if (n >= 3) "$base · played $n× this week" else base
    }

    // ---- replay ----

    private enum class Kind { T, A, P, S, E, L }
    private class Ev(val at: Long, val id: String, val artist: String, val kind: Kind, val chosen: Boolean = false)

    private class Acc(val id: String, val label: String, var state: State) {
        var s = 0.0; var thr = 0.0; var skp = 0.0
        val days = TreeSet<Long>()
        var likes = 0; var dislikes = 0; var n = 0; var streak = 0; var retires = 0
        var retiredUntil = 0L; var lastAt = 0L; var hadOutcome = false
        val v get() = tanh((s - 2.5 * min(dislikes, 3)) / 4)
        val skipRate get() = if (thr + skp <= 0.0) 0.0 else skp / (thr + skp)
        fun days14(t: Long, zone: ZoneId) = days.subSet(day(t - DAYS_WINDOW, zone), true, day(t, zone), true).size
    }

    private fun day(at: Long, zone: ZoneId) = Instant.ofEpochMilli(at).atZone(zone).toLocalDate().toEpochDay()

    private fun decayTo(a: Acc, at: Long) {
        if (a.lastAt == 0L) { a.lastAt = at; return }
        if (at <= a.lastAt) return
        val f = 0.5.pow((at - a.lastAt).toDouble() / HALF_LIFE_MS)
        a.s *= f; a.thr *= f; a.skp *= f
        a.lastAt = at
    }

    private fun wake(a: Acc, at: Long) {
        if (a.state != State.RETIRED || at < a.retiredUntil) return
        a.state = if (a.hadOutcome) State.TASTING else State.NEW
        a.s *= 0.5; a.n = 0; a.streak = 0
    }

    private fun check(a: Acc, t: Long, zone: ZoneId) {
        when (a.state) {
            State.NEW, State.TASTING -> {
                val d14 = a.days14(t, zone)
                val trusted = (d14 >= 3 && a.thr >= 5.0 && a.v >= 0.35 && a.skipRate <= 0.4) || (a.likes >= 2 && d14 >= 2)
                if (trusted) { a.state = State.TRUSTED; a.n = 0 }
                else if ((a.n >= 4 && a.v <= -0.3) || a.dislikes >= 2 || a.streak >= 3) {
                    a.state = State.RETIRED
                    a.retires += 1
                    a.retiredUntil = t + min(84 * DAY.toDouble(), 21 * DAY * 2.0.pow(a.retires - 1)).toLong()
                    a.n = 0
                }
            }
            State.TRUSTED -> if (a.n >= 6 && a.v <= -0.2) { a.state = State.TASTING; a.n = 0 }
            State.SEED -> if (a.n >= 6 && a.v <= -0.3) { a.state = State.TASTING; a.n = 0 }
            State.RETIRED -> Unit
        }
    }

    /** Pure: the vibes as the listener's whole record leaves them at [now]. */
    internal fun replay(
        records: List<PlayRecord>,
        skips: List<SkipMark>,
        liked: List<SongRef>,
        disliked: Set<String>,
        seedFams: List<SeedCatalogue.SeedFamily>,
        userFams: List<Family>,
        unplayable: Map<String, Long>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        catalogue: Map<String, String> = emptyMap(),
    ): Snapshot {
        val seedIndex = HashMap<String, String>()
        val artistIndex = HashMap<String, MutableList<String>>()
        val accs = LinkedHashMap<String, Acc>()
        for (f in seedFams) {
            accs[f.id] = Acc(f.id, f.label, State.SEED)
            f.ids.forEach { seedIndex.putIfAbsent(it, f.id) }
            f.artists.forEach { artistIndex.getOrPut(it) { mutableListOf() } += f.id }
        }
        for (f in userFams) {
            if (f.id in accs) continue
            accs[f.id] = Acc(f.id, f.label, State.NEW)
            f.artists.forEach { artistIndex.getOrPut(it) { mutableListOf() } += f.id }
        }
        val classifier = Classifier(seedIndex, artistIndex)
        fun accOf(id: String, artist: String): Acc {
            val vid = classifier.idOf(id, artist) { accs[it]?.let { a -> rankOf(a.state) * 10 + a.v } ?: 10.0 }
            return accs.getOrPut(vid) { Acc(vid, HiddenList.mainArtist(artist).ifEmpty { vid }, State.NEW) }
        }

        val events = ArrayList<Ev>(records.size + skips.size + liked.size)
        val artistOf = HashMap<String, String>(catalogue)
        for (r in records) {
            artistOf[r.videoId] = r.artist
            val len = r.durationText.durationMillis()
            val kind = when {
                r.fromAccount || r.listenedMs <= 0 -> Kind.A
                ListeningSession.outcome(r.listenedMs, len.takeIf { it > 0 }) == ListeningSession.Outcome.THROUGH -> Kind.T
                else -> Kind.P
            }
            events += Ev(r.playedAt, r.videoId, r.artist, kind)
        }
        for (k in skips) {
            artistOf[k.id] = k.artist
            events += Ev(k.at, k.id, k.artist, if (k.early) Kind.E else Kind.S, k.chosen)
        }
        for (l in liked) {
            artistOf[l.videoId] = l.artist
            events += Ev(if (l.likedAt > 0) l.likedAt else now - HALF_LIFE_MS, l.videoId, l.artist, Kind.L)
        }
        events.sortBy { it.at }

        val lastGood = HashMap<String, Long>()
        for (e in events) {
            val a = accOf(e.id, e.artist)
            decayTo(a, e.at)
            wake(a, e.at)
            val half = if (e.chosen) 0.5 else 1.0
            when (e.kind) {
                Kind.T -> {
                    val bonus = if (lastGood[e.id]?.let { e.at - it in 0..REPLAY_WINDOW } == true) 0.5 else 0.0
                    a.s += 1.0 + bonus; a.thr += 1; a.days += day(e.at, zone); a.streak = 0; lastGood[e.id] = e.at
                }
                Kind.A -> { a.s += 0.6; a.thr += 1; a.days += day(e.at, zone); a.streak = 0; lastGood[e.id] = e.at }
                Kind.P -> { a.s += 0.2; a.streak = 0 }
                Kind.S -> { a.s -= 0.6 * half; a.skp += 1 }
                Kind.E -> { a.s -= 1.0 * half; a.skp += 1; a.streak += 1 }
                Kind.L -> { a.likes += 1; if (a.likes <= 3) a.s += 2.0 }
            }
            if (e.kind != Kind.L) {
                a.n += 1; a.hadOutcome = true
                if (a.state == State.NEW) a.state = State.TASTING
            }
            check(a, e.at, zone)
        }
        for (id in disliked) {
            val artist = artistOf[id] ?: continue
            accOf(id, artist).dislikes += 1
        }
        for (a in accs.values) {
            decayTo(a, now)
            wake(a, now)
            repeat(3) { check(a, now, zone) }
        }

        val vibes = accs.mapValues { (_, a) -> Vibe(a.id, a.label, a.state, a.v, a.days14(now, zone), a.thr, a.skipRate, a.retiredUntil) }
        val songSkips = skips.filter { now - it.at <= SKIPS_FOR_TASTE_MS }.groupingBy { it.id }.eachCount()
        val bad = unplayable.filterValues { now - it < UNPLAYABLE_MS }.keys
        val seedWeight = max(SEED_FLOOR, 1.0 / (1.0 + records.size / SEED_HALF))
        return Snapshot(seedWeight, vibes, classifier, songSkips, bad)
    }
}
