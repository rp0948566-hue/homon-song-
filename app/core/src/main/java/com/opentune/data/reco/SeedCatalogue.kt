package com.opentune.data.reco

import android.content.Context
import com.opentune.data.ContentFilter
import com.opentune.data.DebugLog as Log
import com.opentune.data.ExploreFeed
import com.opentune.data.SavedFile
import com.opentune.data.innertube.Innertube
import com.opentune.data.innertube.InnertubeParser
import com.opentune.data.isYouTubeId
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.HomeShelf
import com.opentune.data.model.ShelfItem
import com.opentune.data.model.Song
import com.opentune.data.model.durationMillis
import com.opentune.data.podcasts.Podcasts
import com.opentune.data.settings.AppSettings
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A small curated set of songs Honmoon starts from, so Home and Recommended have picks before
 * the listener has played anything. Each seed is asked for its radio once ([Innertube.next], the
 * endpoint AutoPlay uses) and the answer is kept on the device. The more the listener plays, the
 * less these picks count (see [VibeBook.Snapshot.seedWeight]). Nothing is sent but those asks.
 */
object SeedCatalogue {
    const val TITLE = "Curated for you"
    const val SUBTITLE = "From the Honmoon starter set"
    const val RADIO_KEEP = 25
    const val MAX_LENGTH_MS = 600_000L
    const val RETRY_MS = 6 * 3_600_000L
    const val REFRESH_MS = 30 * 86_400_000L
    const val THROTTLE_MS = 120_000L
    const val READY = 8
    private const val PARALLEL = 4

    val IDS: List<String> = (
        "MfY9YO3u7GM Pd1yGW_g2T8 GG1_DsScm6U XsOPuQ9Z7Eo XO8wew38VM8 5oExKMYIE9U cL0KKSPjZf8 Fbv6-50S1lc " +
        "kWh6fgcreyw cl0a3i2wFcc n_FCrCQ6-bA DXCd7Moy3to xvT1jH8B9AM oafxkMv4xnc M5OCLifZK1w a-HEb1vJhQ0 " +
        "zaFGQEIcetM zqGW6x_5N0k 1a5nyrMtRsk uTDMVdzIhqQ xljY-LImr3E rs5gAjNytAo Gtxkc-c9D8Y -Al-S1uishM " +
        "rrhiFrEcaqQ q8Vfrq-aVmo iShylfnfMWM LlI1IkgP6BQ VdyBtGaspss ktXd_-DaXMg K-Ts-NFR62o Dp6lbdoprZ0"
        ).split(" ")

    @Serializable
    data class Entry(val id: String, val song: Song? = null, val radio: List<Song> = emptyList(), val at: Long = 0, val failedAt: Long = 0)

    @Serializable
    data class Saved(val v: Int = 1, val entries: List<Entry> = emptyList())

    /** One seed and its radio as a vibe: [ids] are its songs, [artists] their artist keys. */
    class SeedFamily(val id: String, val label: String, val ids: Set<String>, val artists: Set<String>)

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gate = Semaphore(PARALLEL)
    private var store: SavedFile? = null

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    @Volatile private var priors: Map<String, Double> = emptyMap()
    @Volatile private var fams: List<SeedFamily> = emptyList()
    @Volatile private var seedArtists: Set<String> = emptySet()
    @Volatile private var lastTry = 0L
    private var running: Deferred<Unit>? = null

    fun init(context: Context) {
        val saved = SavedFile(File(context.filesDir, "seed_catalogue.json"), "SeedCatalogue").also { store = it }
        val read = saved.read(Saved()) { json.decodeFromString(Saved.serializer(), it) }
        load(if (read.v != 1) emptyList() else read.entries.filter { it.id in IDS })
    }

    internal fun load(list: List<Entry>) {
        rebuild(list)
        _entries.value = list
    }

    internal fun reset() {
        _entries.value = emptyList()
        priors = emptyMap(); fams = emptyList(); seedArtists = emptySet(); lastTry = 0L; running = null
    }

    /** Resolves the seeds still missing, in the background. */
    fun prefetch() { scope.launch { ensure() } }

    /** Waits up to [maxWaitMs] for the seeds still missing to resolve (they go on resolving after). */
    suspend fun ensure(maxWaitMs: Long = Long.MAX_VALUE) {
        val job = synchronized(this) {
            running?.takeIf { it.isActive } ?: scope.async { resolveDue() }.also { running = it }
        }
        withTimeoutOrNull(maxWaitMs) { job.await() }
    }

    private suspend fun resolveDue() {
        val now = System.currentTimeMillis()
        if (now - lastTry < THROTTLE_MS) return
        lastTry = now
        val have = _entries.value.associateBy { it.id }
        val due = IDS.filter { id ->
            val e = have[id]
            e == null || (e.song == null && now - e.failedAt >= RETRY_MS) || (e.song != null && now - e.at >= REFRESH_MS)
        }
        if (due.isEmpty()) return
        kotlinx.coroutines.coroutineScope { due.map { id -> async { gate.withPermit { resolveOne(id) } } }.awaitAll() }
        save()
    }

    private suspend fun resolveOne(id: String) {
        val rows = try {
            InnertubeParser.parseWatchQueue(Innertube.next(id), songsOnly = AppSettings.playback.value.songsOnly)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or a failed ask: no failedAt, so the next load tries again.
            Log.w("SeedCatalogue", "Couldn't resolve $id: ${e.message}")
            return
        }
        val entry = entryFrom(id, rows, System.currentTimeMillis())
        load(_entries.value.filterNot { it.id == id } + entry)
    }

    private fun save() {
        val s = store ?: return
        runCatching { s.write(json.encodeToString(Saved.serializer(), Saved(1, _entries.value))) }
            .onFailure { Log.w("SeedCatalogue", "Couldn't save: ${it.message}") }
    }

    internal fun entryFrom(id: String, rows: List<Song>, now: Long): Entry {
        val seed = rows.firstOrNull { it.videoId == id } ?: rows.firstOrNull() ?: return Entry(id, failedAt = now)
        val radio = rows.filter { it.videoId != seed.videoId && it.videoId != id && usable(it) }
            .let { com.opentune.data.reco.SongIdentity.distinct(it, listOf(seed)) }
            .take(RADIO_KEEP)
        return Entry(id, seed, radio, at = now)
    }

    internal fun usable(s: Song): Boolean = isYouTubeId(s.videoId) && !Podcasts.isEpisode(s.videoId) &&
        s.durationText.durationMillis().let { it == 0L || it <= MAX_LENGTH_MS } && !RegionFilter.blocked(s)

    // Rebuilt before the list is published, so whoever hears of the new list finds the priors ready.
    private fun rebuild(list: List<Entry>) {
        val map = HashMap<String, Double>()
        fun put(id: String, p: Double) { if (p > (map[id] ?: 0.0)) map[id] = p }
        val out = ArrayList<SeedFamily>()
        for (e in list) {
            val seed = e.song ?: continue
            put(e.id, 1.0); put(seed.videoId, 1.0)
            e.radio.forEachIndexed { r, s -> put(s.videoId, 0.8 - 0.4 * r / e.radio.size) }
            val ids = HashSet<String>().apply { add(e.id); add(seed.videoId); e.radio.forEach { add(it.videoId) } }
            val artists = (listOf(seed) + e.radio).map { ListeningSession.artistKey(it.artist) }.filter { it.isNotEmpty() }.toSet()
            out += SeedFamily("seed:" + e.id, seed.title, ids, artists)
        }
        priors = map
        fams = out
        seedArtists = out.flatMapTo(HashSet()) { it.artists }
    }

    /** 0..1: 1 for a seed, a little less down its radio, 0 for any other song. */
    fun prior(videoId: String): Double = priors[videoId] ?: 0.0

    fun families(): List<SeedFamily> = fams

    /** A song of the starter set, its radio, or an artist of either: the artists count as followed. */
    fun fits(videoId: String?, artist: String): Boolean =
        (videoId != null && prior(videoId) > 0) || ListeningSession.artistKey(artist) in seedArtists

    /** As [fits], for a Home card whose subtitle names the artist among other words. */
    fun fitsItem(videoId: String?, subtitle: String): Boolean {
        if (videoId != null && prior(videoId) > 0) return true
        val t = subtitle.lowercase()
        return seedArtists.any { it.length >= 3 && it in t }
    }

    fun ready(): Boolean = _entries.value.count { it.song != null } >= READY

    /** [n] songs: each seed first, then its radio's start, rotated by [turn]; those still in the seed state first. */
    fun pick(n: Int, turn: Int, exclude: Set<String>, snap: VibeBook.Snapshot = VibeBook.state.value): List<Song> {
        if (n <= 0) return emptyList()
        val fam = _entries.value.filter { e ->
            e.song != null && snap.vibes["seed:" + e.id]?.state.let { it == null || it == VibeBook.State.SEED }
        }.shuffled(Random(turn)).sortedByDescending { snap.vibes["seed:" + it.id]?.score ?: 0.0 }
        val woven = ExploreFeed.weave(fam.map { listOf(it.song!!) + it.radio.take(8) })
            .filter { it.videoId !in exclude && !LibraryStore.isDisliked(it.videoId) && !LibraryStore.hidden.value.hides(it) && it.videoId !in snap.unplayable }
            .distinctBy { it.videoId }
        return ContentFilter.songs(RegionFilter.songs(woven)).take(n)
    }

    fun shelf(turn: Int): HomeShelf? = pick(20, turn, emptySet()).takeIf { it.size >= 4 }?.let { songs ->
        HomeShelf(TITLE, songs.map { s -> ShelfItem(s.title, s.artist, s.thumbnailUrl, s.videoId, null, explicit = s.isExplicit == true) }, SUBTITLE)
    }

    /** [total] songs: [seed]'s spread evenly through [radio]'s, [radio] filling the rest. */
    fun blend(seed: List<Song>, radio: List<Song>, total: Int): List<Song> {
        val n = minOf(seed.size, total)
        if (n == 0) return radio.take(total)
        val slots = (0 until n).map { it * total / n }.toSet()
        val seedIds = seed.mapTo(HashSet()) { it.videoId }
        val r = radio.filter { it.videoId !in seedIds }.iterator()
        val s = seed.iterator()
        val out = ArrayList<Song>(total)
        for (k in 0 until total) {
            val fromSeed = (k in slots && s.hasNext()) || !r.hasNext()
            when {
                fromSeed && s.hasNext() -> out += s.next()
                r.hasNext() -> out += r.next()
                else -> break
            }
        }
        return out
    }
}
