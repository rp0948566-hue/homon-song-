package com.opentune.ui.mood

import kotlinx.coroutines.async
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** The mood the user last set, kept across launches; Home and the mood page share it. */
internal object MoodState {
    var value by mutableFloatStateOf(.5f); private set
    var gym by androidx.compose.runtime.mutableStateOf(false)
    private var loaded = false
    fun load(ctx: android.content.Context) {
        if (!loaded) { value = ctx.getSharedPreferences("mood", 0).getFloat("v", .5f); loaded = true }
    }
    fun set(ctx: android.content.Context, v: Float) { value = v.coerceIn(0f, 1f); ctx.getSharedPreferences("mood", 0).edit().putFloat("v", value).apply() }
}

/** Mood 0 = not great (red, angry), 1 = amazing (green, wide-eyed). */
internal fun moodColor(v: Float): Color {
    val red = Color(0xFFE53935); val amber = Color(0xFFF2A93B); val green = Color(0xFF7CB342)
    return if (v < .5f) lerp(red, amber, v * 2f) else lerp(amber, green, (v - .5f) * 2f)
}

internal fun moodLabel(v: Float): String = when {
    v < .2f -> "Fired up"
    v < .4f -> "Moody"
    v < .6f -> "Chill"
    v < .8f -> "Feeling good"
    else -> "Amazing"
}

internal fun moodQuery(v: Float): String = when {
    v < .2f -> "angry rock workout"
    v < .4f -> "dark moody"
    v < .6f -> "chill mix"
    v < .8f -> "feel good pop"
    else -> "happy upbeat hits"
}

/** Drag-to-express mood picker; [onPick] gets a search query for the chosen mood. */
@Composable
fun MoodScreen(onBack: () -> Unit, onPick: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    MoodState.load(ctx)
    val mood = MoodState.value
    val setMood = { v: Float -> MoodState.set(ctx, v) }
    val tint = moodColor(mood)
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(lerp(Color(0xFFF1E4DD), tint, .22f), lerp(Color(0xFFE9DDD6), tint, .55f)))
        ).statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("‹ Back", Modifier.align(Alignment.Start).clickable(onClick = onBack).padding(4.dp), color = Color(0xFF222222), fontSize = 16.sp)
            Spacer(Modifier.height(24.dp))
            Text("What's your vibe today?", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = Color(0xFF222222))
            Text("Drag to express how you feel", fontSize = 14.sp, color = Color(0xFF777777))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Creature(mood, Modifier.size(300.dp)) }
            MoodSlider(mood, tint) { setMood(it) }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Not great", fontSize = 12.sp, color = Color(0xFF777777)); Text("Amazing", fontSize = 12.sp, color = Color(0xFF777777))
            }
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(Color.Black).clickable { onPick(moodQuery(mood)) },
                contentAlignment = Alignment.Center,
            ) { Text("Play my mood", color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun MoodSlider(v: Float, tint: Color, onChange: (Float) -> Unit) {
    val apple = com.opentune.ui.theme.appleLook()
    BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp)) {
        val w = constraints.maxWidth.toFloat()
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { onChange((it.x / w).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> onChange((c.position.x / w).coerceIn(0f, 1f)) } }
        ) {
            val h = size.height; val r = h / 2f
            if (apple) {
                val cr = androidx.compose.ui.geometry.CornerRadius(r)
                // Glass trough: dark inset with a thin lit lip.
                drawRoundRect(Color(0x33000000), size = size, cornerRadius = cr)
                drawRoundRect(Brush.verticalGradient(listOf(Color(0x40000000), Color.Transparent), endY = h * .5f), size = size, cornerRadius = cr)
                drawRoundRect(Color.White.copy(alpha = .22f), size = size, cornerRadius = cr, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
                val kx = r + (size.width - 2 * r) * v
                // Tinted glass fill with a top highlight.
                drawRoundRect(
                    Brush.horizontalGradient(listOf(moodColor(0f), moodColor(.5f), moodColor(1f)).map { it.copy(alpha = .8f) }, endX = size.width),
                    size = androidx.compose.ui.geometry.Size(kx + r, h), cornerRadius = cr,
                )
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = .4f), Color.Transparent), endY = h * .6f),
                    size = androidx.compose.ui.geometry.Size(kx + r, h), cornerRadius = cr,
                )
                // Glass knob: soft shadow, milky white body, specular rim.
                drawCircle(Color(0x44000000), r - 2f, Offset(kx, r + 3f))
                drawCircle(Brush.verticalGradient(listOf(Color.White, Color(0xFFE6E6EA)), startY = 0f, endY = h), r - 3f, Offset(kx, r))
                drawCircle(Color.White.copy(alpha = .9f), r - 3f, Offset(kx, r), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                return@Canvas
            }
            drawRoundRect(Color(0x22000000), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(r))
            val kx = (r + (size.width - 2 * r) * v)
            drawRoundRect(
                Brush.horizontalGradient(listOf(moodColor(0f), moodColor(.5f), moodColor(1f)), endX = size.width),
                size = androidx.compose.ui.geometry.Size(kx + r, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
            )
            drawCircle(Color.White, r - 4f, Offset(kx, r))
        }
    }
}

private val CREATURE = intArrayOf(
    com.opentune.R.drawable.mood_creature_0, com.opentune.R.drawable.mood_creature_1, com.opentune.R.drawable.mood_creature_2,
    com.opentune.R.drawable.mood_creature_3, com.opentune.R.drawable.mood_creature_4, com.opentune.R.drawable.mood_creature_5,
    com.opentune.R.drawable.mood_creature_6, com.opentune.R.drawable.mood_creature_7, com.opentune.R.drawable.mood_creature_8,
    com.opentune.R.drawable.mood_creature_9, com.opentune.R.drawable.mood_creature_10, com.opentune.R.drawable.mood_creature_11,
)

/** The rendered fur creature: 12 frames red to green, the two nearest the mood cross-faded, with a soft spring and idle breathing. */
@Composable
internal fun Creature(v: Float, modifier: Modifier, level: () -> Float = { 0f }) {
    // Voice-reactive: loudness pushes the face toward the wide-eyed end (brows/eyes open), its body bounces.
    val lv = level().coerceIn(0f, 1f)
    val pos by androidx.compose.animation.core.animateFloatAsState(
        (v + .3f * lv).coerceIn(0f, 1f) * (CREATURE.size - 1),
        androidx.compose.animation.core.spring(dampingRatio = .7f, stiffness = 120f), label = "mood",
    )
    val breath by androidx.compose.animation.core.rememberInfiniteTransition(label = "breath").animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "b",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawOval(Color(0x30000000), Offset(size.width * .12f, size.height * .86f), androidx.compose.ui.geometry.Size(size.width * .76f, size.height * .1f))
        }
        val i0 = pos.toInt().coerceIn(0, CREATURE.size - 1); val i1 = (i0 + 1).coerceAtMost(CREATURE.size - 1); val f = pos - i0
        val lift = Modifier.fillMaxSize().graphicsLayer {
            val s = 1f + .018f * breath - .04f * lv; scaleX = s; scaleY = 1f + .03f * breath + .08f * lv
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
        }
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(CREATURE[i0]), null, lift)
        if (i1 != i0 && f > .001f) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(CREATURE[i1]), null, lift.graphicsLayer { alpha = f })
    }
}

private val GYM_CATEGORIES = listOf("adrenaline rush", "beast mode", "heavy lifting", "cardio hype", "pump up")

/** Songs for a mood query: search hits plus some liked songs, shuffled. shortcut: liked picks are random, not mood-matched; upgrade needs per-song mood tags. */
internal suspend fun moodSongs(q: String): List<com.opentune.data.model.Song> {
    // Three searches for one mood so the queue is a whole playlist, not a handful.
    val found = kotlinx.coroutines.coroutineScope {
        // Gym has its own categories (Adrenaline Rush and the like); other moods stay on their own query.
        val queries = if (q.startsWith("gym")) listOf(q) + GYM_CATEGORIES.shuffled().take(3).map { "gym $it" } else listOf(q, "$q mix", "$q playlist")
        queries.map { query -> async {
            runCatching { com.opentune.data.MusicRepository.search(query, com.opentune.data.model.SearchFilter.SONGS) }.getOrDefault(emptyList())
                .mapNotNull { r -> (r as? com.opentune.data.model.SearchResult.Track)?.song ?: (r as? com.opentune.data.model.SearchResult.TopTrack)?.song }
        } }.let { ds -> ds.flatMap { it.await() } }
    }
    // Only songs that match the vibe: no random liked songs mixed in.
    // Artists played 3+ times float up the shuffle; fewer plays say nothing yet. shortcut: weights by artist, not by mood/category; upgrade = per-category play counts.
    val plays = com.opentune.data.history.History.records.value.groupingBy { it.artist }.eachCount()
    // The starter set and its radio come first (gym: its picks are added), then what the search found; never a disliked,
    // retired or wild-regional song. shortcut: "aggressive" is whatever the seeds are, no energy tag; upgrade = SongTraits energy.
    val curated = if (q.startsWith("gym")) com.opentune.data.reco.SeedCatalogue.pick(12, (Math.random() * 1000).toInt(), emptySet()) else emptyList()
    return (curated + found).distinctBy { it.videoId }
        .filterNot { com.opentune.data.library.LibraryStore.isDisliked(it.videoId) || com.opentune.data.reco.VibeBook.blocked(it) }
        // One random key per song, computed once: a selector that re-rolls each compare breaks the sort contract and crashes.
        .map { it to Math.random() - .15 * (plays[it.artist] ?: 0).let { n -> if (n >= 3) minOf(n, 8) else 0 } -
            (if (com.opentune.data.reco.VibeBook.fits(it)) 2.0 else 0.0) }
        .sortedBy { it.second }
        .map { it.first }
}
