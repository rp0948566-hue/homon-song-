package com.opentune.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.opentune.data.model.Song
import com.opentune.data.model.artworkAt
import com.opentune.ui.components.Artwork
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sin

/** The two looks of the cover scene (the reference's portrait stack and its sideways row); shared by Home and the player. */
internal object StageView {
    var flow by mutableStateOf(false)
}

/** The button that swaps the scene's look. */
@Composable
internal fun StageViewButton(modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x66000000)).clickable { StageView.flow = !StageView.flow }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (StageView.flow) "Stack view" else "Row view", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Tilted covers in 3D around the one playing: the middle one forward, the recommended songs
 * leaning away on both sides (a column, or a row when [StageView.flow]). Tap one to play it,
 * swipe to step through; while [playing] the covers drift gently.
 */
@Composable
internal fun CoverStage(
    songs: List<Song>,
    index: Int,
    playing: Boolean,
    onPlay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** A swipe only steps the scene; callers that must not play on a swipe pass this. */
    onStep: (Int) -> Unit = onPlay,
) {
    if (songs.isEmpty()) return
    if (com.opentune.ui.theme.appleLook()) return AppleCoverStage(songs, index, playing, onPlay, modifier, onStep)
    val flow = StageView.flow
    val play by rememberUpdatedState(onPlay)
    val step by rememberUpdatedState(onStep)
    val at by rememberUpdatedState(index.coerceIn(0, songs.lastIndex))
    val drift = rememberInfiniteTransition(label = "stage-drift")
    val phase by drift.animateFloat(
        0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier.pointerInput(Unit) {
            var sum = 0f
            detectDragGestures(
                onDragStart = { sum = 0f },
                onDragEnd = {
                    val last = songs.lastIndex
                    if (abs(sum) > 60.dp.toPx()) step((at + if (sum < 0) 1 else -1).coerceIn(0, last))
                },
            ) { c, d ->
                c.consume()
                sum += if (StageView.flow) d.x else d.y
            }
        },
    ) {
        val s = if (flow) minOf(maxWidth * 0.52f, maxHeight * 0.8f) else minOf(maxWidth * 0.62f, maxHeight * 0.42f)
        val sPx = with(density) { s.toPx() }
        val lo = (at - 2).coerceAtLeast(0)
        val hi = (at + 2).coerceAtMost(songs.lastIndex)
        for (i in lo..hi) key(songs[i].videoId) {
            val o = i - at
            val k = o.toFloat()
            val a = abs(o)
            val tx = if (flow) k * 0.72f * sPx else 0.24f * sPx * sin(k * 1.35f)
            val ty = if (flow) 0f else k * 0.64f * sPx
            val rz = if (flow) k * 7f else -k * 9f
            val ry = if (flow) (-k * 30f).coerceIn(-55f, 55f) else 0f
            val rx = if (flow) 0f else (k * 14f).coerceIn(-28f, 28f)
            val sc = 1f - 0.17f * a
            val spec = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
            val ax by animateFloatAsState(tx, spec, label = "x")
            val ay by animateFloatAsState(ty, spec, label = "y")
            val az by animateFloatAsState(rz, spec, label = "rz")
            val ayr by animateFloatAsState(ry, spec, label = "ry")
            val axr by animateFloatAsState(rx, spec, label = "rx")
            val asc by animateFloatAsState(sc, spec, label = "s")
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            val fade by animateFloatAsState(if (shown) 1f - 0.22f * a else 0f, tween(450, easing = FastOutSlowInEasing), label = "a")
            Artwork(
                songs[i].thumbnailUrl.artworkAt(544),
                Modifier
                    .align(Alignment.Center)
                    .zIndex(10f - a)
                    .size(s)
                    .graphicsLayer {
                        // Idle drift: each cover sways a little out of step with its neighbours.
                        val w = if (playing) sin((phase + o * 0.17f) * 6.2832f) else 0f
                        translationX = ax + w * 0.012f * sPx
                        translationY = ay + w * 0.02f * sPx
                        rotationZ = az + w * 1.6f
                        rotationY = ayr
                        rotationX = axr
                        scaleX = asc
                        scaleY = asc
                        cameraDistance = 14f * density.density
                        alpha = fade
                    }
                    .shadow(if (o == 0) 22.dp else 8.dp, RoundedCornerShape(20.dp), clip = false)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { play(i) },
                RoundedCornerShape(20.dp),
            )
        }
    }
}

/**
 * The same stage with the Apple look's physics (the /appledesign skill): the covers ride the
 * finger 1:1 (one cover per step distance), resist past either end (rubber band), and on
 * release the flick's momentum is projected (UIKit's 0.998 deceleration) to pick the cover,
 * which springs in carrying the finger's velocity. A grab mid-flight catches it where it is.
 * A swipe only steps the scene; a tap plays.
 */
@Composable
private fun AppleCoverStage(
    songs: List<Song>,
    index: Int,
    playing: Boolean,
    onPlay: (Int) -> Unit,
    modifier: Modifier,
    onStep: (Int) -> Unit,
) {
    val flow = StageView.flow
    val play by rememberUpdatedState(onPlay)
    val step by rememberUpdatedState(onStep)
    val at = index.coerceIn(0, songs.lastIndex)
    val last by rememberUpdatedState(songs.lastIndex)
    val pos = remember { androidx.compose.animation.core.Animatable(at.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val stepPx = remember { floatArrayOf(1f) }
    // Response 0.4s; a little bounce only because a flick preceded it.
    val thrown = spring<Float>(dampingRatio = 0.8f, stiffness = 247f)
    androidx.compose.runtime.LaunchedEffect(at) {
        if (!dragging && pos.targetValue != at.toFloat()) pos.animateTo(at.toFloat(), spring(1f, 247f))
    }
    val drift = rememberInfiniteTransition(label = "stage-drift")
    val phase by drift.animateFloat(
        0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier.pointerInput(Unit) {
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            var start = 0f
            var drag = 0f
            detectDragGestures(
                onDragStart = {
                    tracker.resetTracking(); drag = 0f; dragging = true
                    start = pos.value
                    scope.launch { pos.stop() }
                },
                onDragCancel = { dragging = false; scope.launch { pos.animateTo(pos.value.roundToInt().coerceIn(0, last).toFloat(), spring(1f, 247f)) } },
                onDragEnd = {
                    dragging = false
                    val v = tracker.calculateVelocity().let { if (StageView.flow) it.x else it.y } / stepPx[0]
                    // Momentum projection: where the flick would come to rest, in covers.
                    val projected = pos.value - v / 1000f * 0.998f / 0.002f
                    val from = start.roundToInt()
                    val target = projected.roundToInt().coerceIn(from - 3, from + 3).coerceIn(0, last)
                    scope.launch { pos.animateTo(target.toFloat(), thrown, initialVelocity = -v) }
                    if (target != at) step(target)
                },
            ) { c, d ->
                c.consume()
                tracker.addPosition(c.uptimeMillis, c.position)
                drag += if (StageView.flow) d.x else d.y
                val raw = start - drag / stepPx[0]
                // Rubber band past the ends: the further out, the less it follows.
                fun band(o: Float) = o * 0.55f / (1f + 0.55f * o)
                val v = when {
                    raw < 0f -> -band(-raw)
                    raw > last -> last + band(raw - last)
                    else -> raw
                }
                scope.launch { pos.snapTo(v) }
            }
        },
    ) {
        val s = if (flow) minOf(maxWidth * 0.52f, maxHeight * 0.8f) else minOf(maxWidth * 0.62f, maxHeight * 0.42f)
        val sPx = with(density) { s.toPx() }
        stepPx[0] = if (flow) 0.72f * sPx else 0.64f * sPx
        val p = pos.value
        val c = p.roundToInt()
        for (i in (c - 2).coerceAtLeast(0)..(c + 2).coerceAtMost(songs.lastIndex)) key(songs[i].videoId) {
            val k = i - p
            val a = abs(k)
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            // Materialize, don't just fade: scale and opacity arrive together.
            val enter by animateFloatAsState(if (shown) 1f else 0f, spring(1f, 247f), label = "enter")
            Artwork(
                songs[i].thumbnailUrl.artworkAt(544),
                Modifier
                    .align(Alignment.Center)
                    .zIndex(10f - a)
                    .size(s)
                    .graphicsLayer {
                        val w = if (playing) sin((phase + k * 0.17f) * 6.2832f) else 0f
                        translationX = (if (flow) k * 0.72f * sPx else 0.24f * sPx * sin(k * 1.35f)) + w * 0.012f * sPx
                        translationY = (if (flow) 0f else k * 0.64f * sPx) + w * 0.02f * sPx
                        rotationZ = (if (flow) k * 7f else -k * 9f) + w * 1.6f
                        rotationY = if (flow) (-k * 30f).coerceIn(-55f, 55f) else 0f
                        rotationX = if (flow) 0f else (k * 14f).coerceIn(-28f, 28f)
                        val sc = (1f - 0.17f * a).coerceAtLeast(0.3f) * (0.92f + 0.08f * enter)
                        scaleX = sc
                        scaleY = sc
                        cameraDistance = 14f * density.density
                        alpha = ((1f - 0.22f * a) * enter).coerceIn(0f, 1f)
                    }
                    .shadow(if (a < 0.5f) 22.dp else 8.dp, RoundedCornerShape(20.dp), clip = false)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { play(i) },
                RoundedCornerShape(20.dp),
            )
        }
    }
}
