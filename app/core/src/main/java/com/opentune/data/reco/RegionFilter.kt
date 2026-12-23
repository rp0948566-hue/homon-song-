package com.opentune.data.reco

import com.opentune.data.history.History
import com.opentune.data.history.PlayRecord
import com.opentune.data.model.Song
import com.opentune.data.model.durationMillis

/**
 * Keeps wild regional genres (Bhojpuri, Haryanvi) and old songs out of every pick, shelf, AutoPlay batch and mood
 * queue, by keyword in the title and artist. A bucket unlocks for a listener whose own history
 * shows they play it: [UNLOCK_THROUGHS] songs of it played through in the last 30 days.
 */
object RegionFilter {
    const val UNLOCK_THROUGHS = 15
    private const val WINDOW_MS = 30 * 86_400_000L

    private val BUCKETS: Map<String, List<String>> = mapOf(
        "bhojpuri" to listOf("bhojpuri", "khesari", "pawan singh", "neelkamal singh", "arvind akela", "kallu", "samar singh", "ritesh pandey", "shilpi raj", "dinesh lal", "bhojpuriya"),
        "haryanvi" to listOf("haryanvi", "sapna choudhary", "renuka panwar", "masoom sharma", "ajay hooda", "vijay varma"),
        "old" to listOf("old is gold", "old song", "old hindi", "evergreen", "purane", "purani", "60s", "70s", "80s", "90s", "kishore kumar", "mohammed rafi", "lata mangeshkar", "asha bhosle", "kumar sanu", "udit narayan", "alka yagnik", "r d burman"),
    )

    /** The bucket [text] belongs to, or null. */
    fun bucketOf(text: String): String? {
        val t = text.lowercase()
        return BUCKETS.entries.firstOrNull { (_, words) -> words.any { it in t } }?.key
    }

    fun bucketOf(title: String, artist: String): String? = bucketOf("$title $artist")

    /** Buckets the listener plays enough to be shown them. */
    fun unlocked(records: List<PlayRecord>, now: Long = System.currentTimeMillis()): Set<String> =
        records.filter { r ->
            val len = r.durationText.durationMillis()
            now - r.playedAt <= WINDOW_MS &&
                ListeningSession.outcome(r.listenedMs, len.takeIf { it > 0 }) == ListeningSession.Outcome.THROUGH
        }.mapNotNull { bucketOf(it.title, it.artist) }
            .groupingBy { it }.eachCount().filterValues { it >= UNLOCK_THROUGHS }.keys

    private var cachedFor: List<PlayRecord>? = null
    private var cachedAt = 0L
    private var cached: Set<String> = emptySet()

    /** [unlocked] for the history as it is, kept a minute (a whole history is read to work it out). */
    private fun open(): Set<String> = synchronized(this) {
        val records = History.records.value
        val now = System.currentTimeMillis()
        if (cachedFor !== records || now - cachedAt > 60_000) { cached = unlocked(records, now); cachedFor = records; cachedAt = now }
        cached
    }

    /** Whether [title]/[artist] is of a wild bucket the listener hasn't unlocked. */
    fun blocked(title: String, artist: String): Boolean {
        val b = bucketOf(title, artist) ?: return false
        return b !in open()
    }

    fun blocked(title: String, artist: String, records: List<PlayRecord>): Boolean {
        val b = bucketOf(title, artist) ?: return false
        return b !in unlocked(records)
    }

    fun blocked(song: Song): Boolean = blocked(song.title, song.artist)

    fun songs(list: List<Song>): List<Song> = list.filterNot(::blocked)
}
