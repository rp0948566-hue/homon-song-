package com.opentune.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.model.ShelfItem
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.appleGlassFace

private val FLAGS = listOf("🇮🇳", "🇺🇸", "🇬🇧", "🇯🇵", "🇧🇷", "🇫🇷", "🇩🇪", "🇰🇷", "🇨🇿", "🇵🇹")

@Composable
private fun Heading(text: String) = Text(
    text, style = RefTitle, color = Color(0xFFFFFFFF),
    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
)

/** Click with a springy press-in; the scale is read at draw time so no recomposition while animating. */
internal fun Modifier.springClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.94f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 380f), label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }.clickable(interactionSource = source, indication = null, onClick = onClick)
}

internal val RefTitle = androidx.compose.ui.text.TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)

/** Cool light grey page with a soft fade to white at the bottom; left alone in dark themes. */
@Composable
internal fun Modifier.refPageBackground(): Modifier =
    if (com.opentune.ui.theme.appleLook()) this else background(Color(0xFF121212))

/** Top bar: record icon (opens settings) left, white "Shazam & Learn" pill (recognise) right. */
@Composable
internal fun RefTopBar(onRecognize: (() -> Unit)?, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Canvas(Modifier.size(30.dp).clickable(onClick = onSettings)) {
            drawCircle(Color(0xFF2A2A2A))
            drawCircle(Color.White, size.minDimension * 0.30f, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * 0.07f))
            drawCircle(Color.White, size.minDimension * 0.07f)
        }
        Spacer(Modifier.weight(1f))
    }
}

/** "What the world is listening": a row of country flags. */
@Composable
internal fun FlagsRow(onClick: () -> Unit) {
    Column {
        Heading("What the world is listening")
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(FLAGS) { f ->
                Box(
                    Modifier.shadow(6.dp, CircleShape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000)).size(54.dp).clip(CircleShape).background(Color.White).clickable(onClick = onClick),
                    contentAlignment = Alignment.Center,
                ) { Text(f, fontSize = 24.sp) }
            }
        }
    }
}

/** "Popular Today": square covers from the picks. */
@Composable
internal fun PopularToday(items: List<ShelfItem>, onClick: (ShelfItem) -> Unit) {
    if (items.isEmpty()) return
    Column {
        Heading("Popular Today")
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.take(10), key = { it.videoId ?: it.browseId ?: it.title }) { s ->
                Artwork(s.thumbnailUrl, Modifier.shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x30000000), spotColor = Color(0x30000000)).size(104.dp).springClick { onClick(s) }, RoundedCornerShape(14.dp))
            }
        }
    }
}

/** "Shortcuts": tiles into the app's own features, the second one in the accent. */
@Composable
internal fun Shortcuts(onRecognize: (() -> Unit)?, onMood: () -> Unit, onSpeedDial: () -> Unit) {
    val tiles = listOfNotNull(
        onRecognize?.let { Triple("🎙", "Recognise", it) },
        Triple("🙂", "Mood", onMood),
        Triple("⚡", "Speed dial", onSpeedDial),
    )
    Column {
        Heading("Shortcuts")
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tiles.size) { i ->
                val (icon, label, go) = tiles[i]
                val red = i == 1
                Column(
                    Modifier.size(width = 130.dp, height = 95.dp).springClick(go).clip(RoundedCornerShape(18.dp))
                        .background(if (red) Color(0xFFEF4B52) else Color(0xFF262626))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(if (red) Color.White.copy(alpha = 0.3f) else Color(0xFF3A3A3A)), contentAlignment = Alignment.Center) {
                        Text(icon, fontSize = 15.sp)
                    }
                    Text(label, color = if (red) Color.White else Color(0xFFFFFFFF), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

/** Recommended songs as the tilted-cover scene (replaces the old Radio tile): the first one forward, tap or swipe to step, a button swaps the look. */
@Composable
internal fun RecommendedStage(songs: List<com.opentune.data.model.Song>, onPlay: (com.opentune.data.model.Song) -> Unit) {
    if (songs.size < 3) return
    var at by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Drifts to the next recommendation every few seconds until touched.
    androidx.compose.runtime.LaunchedEffect(at, songs.size) {
        kotlinx.coroutines.delay(3500)
        at = (at + 1) % songs.size
    }
    Column {
        Row(Modifier.fillMaxWidth().padding(end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Heading("Recommended") }
            com.opentune.ui.player.StageViewButton()
        }
        Box(Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFF111111)).padding(vertical = 8.dp).then(Modifier.padding(horizontal = 0.dp))) {
            com.opentune.ui.player.CoverStage(
                songs, at, playing = true,
                onPlay = { i -> if (i == at) onPlay(songs[i]) else at = i },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Gym tracks flavoured by the current mood, so gym + a different mood still shuffles a matching playlist. */
private fun gymQuery(mood: Float): String = "gym workout " + when {
    mood < .2f -> "angry metal"
    mood < .4f -> "dark trap"
    mood < .6f -> "chill lofi"
    mood < .8f -> "pop"
    else -> "upbeat hype"
}

/** Home's mood card: the creature, a slider to set the mood any time, and a button that plays a shuffled mix for it. */
@Composable
internal fun MoodCard(onPlay: (String) -> Unit, onOpen: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    com.opentune.ui.mood.MoodState.load(ctx)
    val mood = com.opentune.ui.mood.MoodState.value
    val tint = com.opentune.ui.mood.moodColor(mood)
    val gym = com.opentune.ui.mood.MoodState.gym
    val apple = com.opentune.ui.theme.appleLook()
    val cardShape = RoundedCornerShape(26.dp)
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().clip(cardShape)
            .background(androidx.compose.ui.graphics.lerp(Color(0xFF262626), tint, if (apple) .4f else .25f).copy(alpha = if (apple) .62f else 1f))
            .then(if (apple) Modifier.appleGlassFace(cardShape) else Modifier).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.opentune.ui.mood.Creature(mood, Modifier.size(96.dp).springClick(onOpen))
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text("Your mood", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFFFFF))
                Text(if (gym) "Gym mode" else com.opentune.ui.mood.moodLabel(mood), fontSize = 13.sp, color = if (gym) Color(0xFFFF8A3D) else Color(0xFFB3B3B3))
            }
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(com.opentune.R.drawable.gym_dumbbell), null,
                Modifier.height(92.dp).graphicsLayer { alpha = if (gym) 1f else 0.9f; rotationZ = if (gym) 6f else 0f },
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
        }
        com.opentune.ui.mood.MoodSlider(mood, tint) { com.opentune.ui.mood.MoodState.set(ctx, it) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).then(if (apple) Modifier.background(Color.White.copy(alpha = .22f)).appleGlassFace(RoundedCornerShape(23.dp)) else Modifier.background(Color.White)).springClick { onPlay(if (gym) gymQuery(mood) else com.opentune.ui.mood.moodQuery(mood)) },
                contentAlignment = Alignment.Center,
            ) { Text(if (gym) "Shuffle gym" else "Shuffle for my mood", color = if (apple) Color.White else Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
            val glow by androidx.compose.animation.core.animateFloatAsState(if (gym) 1f else 0f, androidx.compose.animation.core.tween(350), label = "gym")
            Row(
                Modifier.height(46.dp)
                    .shadow((14 * glow).dp, RoundedCornerShape(23.dp), ambientColor = Color(0xFFFF6A00), spotColor = Color(0xFFFF6A00))
                    .clip(RoundedCornerShape(23.dp))
                    .background(androidx.compose.ui.graphics.lerp(if (apple) Color(0x33FFFFFF) else Color(0xFF3A3A3A), Color(0xFFFF6A00), glow))
                    .then(if (apple) Modifier.appleGlassFace(RoundedCornerShape(23.dp)) else Modifier)
                    .springClick { com.opentune.ui.mood.MoodState.gym = !gym; if (!gym) onPlay(gymQuery(mood)) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.opentune.R.drawable.gym_dumbbell), null, Modifier.size(26.dp))
                Text("Gym", Modifier.padding(start = 6.dp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

/** Songs per mood/gym query, kept so a mood change shows its songs at once; every mood is fetched in the background at start. */
private val moodCache = androidx.compose.runtime.mutableStateMapOf<String, List<com.opentune.data.model.Song>>()
private val moodBusy = HashSet<String>()

private suspend fun loadMood(q: String) {
    if (moodCache.containsKey(q) || !moodBusy.add(q)) return
    try { val s = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.opentune.ui.mood.moodSongs(q) }; if (s.isNotEmpty()) moodCache[q] = s } finally { moodBusy.remove(q) }
}

/** Replaces the mood tiles: songs for the mood on the slider (or Gym), swapped instantly from cache when it changes. */
@Composable
internal fun MoodSongsShelf(onPlay: (com.opentune.data.model.Song) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    com.opentune.ui.mood.MoodState.load(ctx)
    val mood = com.opentune.ui.mood.MoodState.value
    val gym = com.opentune.ui.mood.MoodState.gym
    val q = if (gym) gymQuery(mood) else com.opentune.ui.mood.moodQuery(mood)
    androidx.compose.runtime.LaunchedEffect(q) {
        loadMood(q)
        // Warm every other mood (then gym) so the next change is already there.
        kotlinx.coroutines.coroutineScope {
            listOf(.1f, .3f, .5f, .7f, .9f).map { com.opentune.ui.mood.moodQuery(it) }.forEach { launch { loadMood(it) } }
            listOf(.1f, .3f, .5f, .7f, .9f).map { gymQuery(it) }.forEach { launch { loadMood(it) } }
        }
    }
    // Keep the last songs on screen until the new mood's arrive: no empty flash.
    var shown by remember { androidx.compose.runtime.mutableStateOf(emptyList<com.opentune.data.model.Song>()) }
    val fresh = moodCache[q]
    if (fresh != null && fresh !== shown) shown = fresh
    if (shown.isEmpty()) return
    Column {
        Heading(if (gym) "Set your mood · Gym" else "Set your mood · " + com.opentune.ui.mood.moodLabel(mood))
        // Crossfade so a mood or Gym change melts into its songs instead of jumping.
        androidx.compose.animation.Crossfade(shown, animationSpec = androidx.compose.animation.core.tween(220), label = "moodSongs") { list ->
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list.take(20), key = { it.videoId }) { s ->
                    Column(Modifier.width(120.dp).springClick { onPlay(s) }) {
                        Artwork(s.thumbnailUrl, Modifier.shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x30000000), spotColor = Color(0x30000000)).size(120.dp), RoundedCornerShape(14.dp))
                        Text(s.title, Modifier.padding(top = 6.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(s.artist, color = Color(0xFFB3B3B3), fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Home shelf of shuffled songs for the current mood; reloads when the mood bucket changes. */
@Composable
internal fun MoodPicks(onPlay: (com.opentune.data.model.Song) -> Unit) {
    val mood = com.opentune.ui.mood.MoodState.value
    val q = com.opentune.ui.mood.moodQuery(mood)
    var songs by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(emptyList<com.opentune.data.model.Song>()) }
    androidx.compose.runtime.LaunchedEffect(q) { songs = com.opentune.ui.mood.moodSongs(q) }
    if (songs.isEmpty()) return
    Column {
        Heading("Picked for your mood · " + com.opentune.ui.mood.moodLabel(mood))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(songs.take(20), key = { it.videoId }) { s ->
                Artwork(s.thumbnailUrl, Modifier.shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x30000000), spotColor = Color(0x30000000)).size(104.dp).springClick { onPlay(s) }, RoundedCornerShape(14.dp))
            }
        }
    }
}

/** Home grid of everything synced from Spotify: Liked Songs first, then each copied playlist, two to a row. */
@Composable
internal fun SpotifyGrid(onOpenPlaylist: (String) -> Unit, onOpenLiked: () -> Unit) {
    val all by com.opentune.data.library.LibraryStore.playlists.collectAsState()
    val synced = remember(all) { all.filter { it.spotifyId != null && it.spotifyId != com.opentune.data.spotify.SpotifyLibrary.LIKED_ID } }
    if (synced.isEmpty()) return
    val tiles = listOf<Triple<String, String?, () -> Unit>>(Triple("Liked Songs", null, onOpenLiked)) +
        synced.take(7).map { p -> Triple(p.name, p.coverUrl ?: p.songs.firstOrNull()?.thumbnailUrl, { onOpenPlaylist(p.id) }) }
    Column {
        Heading("Your Spotify")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (name, cover, go) ->
                        Row(
                            Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF262626)).springClick(go),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (cover == null) Box(Modifier.size(56.dp).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF4B2BFF), Color(0xFF9BE8C8)))), contentAlignment = Alignment.Center) {
                                Text("♥", color = Color.White, fontSize = 22.sp)
                            } else Artwork(cover, Modifier.size(56.dp), RoundedCornerShape(0.dp))
                            Text(name, Modifier.padding(horizontal = 10.dp), color = Color(0xFFFFFFFF), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
