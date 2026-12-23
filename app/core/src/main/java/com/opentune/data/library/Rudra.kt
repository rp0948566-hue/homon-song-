package com.opentune.data.library

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.opentune.data.reco.SeedCatalogue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Rudra: a copy of the likes and playlists kept in Downloads/Honmoon-Rudra.json, which outlives
 * "Clean everything". It is rewritten as the library grows. On a new install that finds a copy,
 * saving pauses ([waiting]) so the copy isn't overwritten before [restore] or [skip].
 * shortcut: before Android 10 the copy sits in app storage and a clean takes it too, upgrade with SAF if that matters.
 */
object Rudra {
    private const val NAME = "Honmoon-Rudra.json"
    private lateinit var app: Context

    private val _waiting = MutableStateFlow(false)
    /** A copy exists and this install hasn't taken or skipped it yet. */
    val waiting: StateFlow<Boolean> = _waiting.asStateFlow()

    @OptIn(FlowPreview::class)
    fun attach(context: Context, scope: CoroutineScope) {
        app = context.applicationContext
        scope.launch(Dispatchers.IO) {
            val empty = LibraryStore.liked.value.isEmpty() && LibraryStore.playlists.value.isEmpty()
            _waiting.value = empty && read() != null
            launch { seedLiked() }
            merge(LibraryStore.liked, LibraryStore.playlists).debounce(10_000).collect {
                if (!_waiting.value && (LibraryStore.liked.value.isNotEmpty() || LibraryStore.playlists.value.isNotEmpty())) save()
            }
        }
    }

    /** The starter songs go into Liked once, so the vibe is there from the first launch. */
    private suspend fun seedLiked() {
        SeedCatalogue.entries.first { e -> e.count { it.song != null } >= SeedCatalogue.READY }
        val prefs = app.getSharedPreferences("rudra", Context.MODE_PRIVATE)
        if (prefs.getBoolean("seeded", false) || _waiting.value) return
        LibraryStore.addLiked(SeedCatalogue.entries.value.mapNotNull { it.song })
        // The rest resolve over the next minutes; add them too so all of the starter set is liked.
        kotlinx.coroutines.withTimeoutOrNull(600_000) { SeedCatalogue.entries.first { e -> e.all { it.song != null } } }
        if (_waiting.value) return
        LibraryStore.addLiked(SeedCatalogue.entries.value.mapNotNull { it.song })
        prefs.edit().putBoolean("seeded", true).apply()
    }

    fun save() = runCatching { write(LibraryStore.exportJson().toString()) }.isSuccess

    suspend fun restore(): Boolean = withContext(Dispatchers.IO) {
        val text = read() ?: return@withContext false
        runCatching { LibraryStore.importJson(Json.parseToJsonElement(text)) }.isSuccess.also {
            if (it) { app.getSharedPreferences("rudra", Context.MODE_PRIVATE).edit().putBoolean("seeded", true).apply(); _waiting.value = false }
        }
    }

    /** Restore from a file the person picked (after a clean the old copy is no longer visible to the app). */
    suspend fun restoreFrom(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val text = app.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            LibraryStore.importJson(Json.parseToJsonElement(text))
        }.isSuccess.also {
            if (it) { app.getSharedPreferences("rudra", Context.MODE_PRIVATE).edit().putBoolean("seeded", true).apply(); _waiting.value = false }
        }
    }

    /** Start with the new library and let the copy be replaced. */
    fun skip() { _waiting.value = false }

    fun hasCopy(): Boolean = runCatching { read() != null }.getOrDefault(false)

    private fun find(): Uri? {
        if (Build.VERSION.SDK_INT < 29) return null
        val coll = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        app.contentResolver.query(coll, arrayOf(MediaStore.Downloads._ID), "${MediaStore.Downloads.DISPLAY_NAME}=?", arrayOf(NAME), null)
            ?.use { if (it.moveToFirst()) return ContentUris.withAppendedId(coll, it.getLong(0)) }
        return null
    }

    private fun read(): String? =
        if (Build.VERSION.SDK_INT < 29) java.io.File(app.filesDir, NAME).takeIf { it.exists() }?.readText()
        else find()?.let { u -> app.contentResolver.openInputStream(u)?.use { it.readBytes().decodeToString() } }

    private fun write(text: String) {
        if (Build.VERSION.SDK_INT < 29) { java.io.File(app.filesDir, NAME).writeText(text); return }
        val res = app.contentResolver
        val uri = find() ?: res.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, NAME)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/")
        }) ?: return
        res.openOutputStream(uri, "wt")?.use { it.write(text.encodeToByteArray()) }
    }
}
