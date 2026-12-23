package com.opentune.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import com.opentune.data.MusicRepository
import com.opentune.ui.browse.SongActions
import com.opentune.ui.toSong

private val Cream = Color(0xFFF4EAD5)
private val Ink = Color(0xFF2A2118)
/** Songs kept behind the cursor: past this, the oldest [DROP] are released. */
private const val WINDOW = 40
private const val DROP = 20

/** The Recommended tab: tilted-cover scene over a cream page, built from the picks (not from the playing song). */
@Composable
fun RecommendedScreen(contentPadding: PaddingValues, actions: SongActions) {
    val scope = rememberCoroutineScope()
    val fresh = remember(scope) { FreshPicks(scope) }
    LaunchedEffect(Unit) { fresh.refresh(MusicRepository.refreshPicks()) }
    // Endless and live: the song played from here becomes the seed; the whole list is rebuilt from its radio,
    // and near the end the last song seeds the next batch. Only a sliding window stays in memory.
    val songs = remember { androidx.compose.runtime.mutableStateListOf<com.opentune.data.model.Song>() }
    var seed by remember { androidx.compose.runtime.mutableStateOf<com.opentune.data.model.Song?>(null) }
    var at by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var loading by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(fresh.shelf) {
        if (seed != null) return@LaunchedEffect
        val have = songs.mapTo(HashSet()) { it.videoId }
        fresh.shelf?.items.orEmpty().mapNotNull { it.toSong() }.filter { have.add(it.videoId) }.let { songs.addAll(it) }
    }
    LaunchedEffect(seed) {
        val s = seed ?: return@LaunchedEffect
        songs.clear(); at = 0; songs.add(s)
        loading = true
        val next = runCatching { MusicRepository.watchQueue(s.videoId) }.getOrDefault(emptyList())
        loading = false
        songs.addAll(next.filter { it.videoId != s.videoId })
    }
    LaunchedEffect(at, songs.size) {
        if (at > WINDOW) { repeat(DROP) { songs.removeAt(0) }; at -= DROP; return@LaunchedEffect }
        if (songs.isEmpty() || at < songs.size - 3 || loading) return@LaunchedEffect
        if (seed == null) { if (!fresh.pending) fresh.refresh(MusicRepository.refreshPicks()); return@LaunchedEffect }
        loading = true
        val have = songs.mapTo(HashSet()) { it.videoId }
        val next = runCatching { MusicRepository.watchQueue(songs.last().videoId) }.getOrDefault(emptyList())
        loading = false
        songs.addAll(next.filter { have.add(it.videoId) })
    }
    LaunchedEffect(at, songs.size) {
        if (songs.size >= 3) { kotlinx.coroutines.delay(3500); at = (at + 1) % songs.size }
    }
    Box(Modifier.fillMaxSize().then(if (com.opentune.ui.theme.appleLook()) Modifier else Modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.background))) {
        if (songs.size >= 3) {
            com.opentune.ui.player.CoverStage(
                songs, at, playing = true,
                onPlay = { i -> if (i == at) { val s = songs[i]; actions.playSong(s, "Recommended"); seed = s } else at = i },
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                onStep = { at = it },
            )
            com.opentune.ui.player.StageViewButton(Modifier.align(Alignment.BottomEnd).padding(contentPadding).padding(16.dp))
        } else Text("Finding picks for you…", color = Color.White.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.Center))
        Text("Recommended", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(contentPadding).padding(start = 20.dp, top = 22.dp))
    }
}
