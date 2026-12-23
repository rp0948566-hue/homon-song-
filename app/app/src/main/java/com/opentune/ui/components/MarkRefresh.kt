package com.opentune.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.opentune.data.settings.AppSettings
import com.opentune.ui.theme.songAccents
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Pull to refresh with the OpenTune mark. Pulling brings the mark in and
 * fills it with the accent from left to right, the page coming down after
 * the finger with some give; passing the line gives a tick and a pop. While
 * it loads, the mark sways like a sound wave with light running across it;
 * when it's done, it shrinks away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * What the page paints behind itself (a washed page's colours): it stays put as the page
     * comes down, so the room the pull opens above the page shows the page's own backdrop
     * running on up under the status bar, not a plain band.
     */
    backdrop: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val still = AppSettings.ui.collectAsState().value.reduceAnimation
    val haptics = rememberHaptics()
    // Only a refresh the person pulled for shows the mark and holds the page down for it. One the
    // page starts on its own (coming back to it, say) loads quietly underneath: shown, the mark
    // slid in over whatever was at the top of the page without the page moving to make room.
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) { if (!isRefreshing) pulled = false }
    val showing = isRefreshing && pulled
    val loading by androidx.compose.runtime.rememberUpdatedState(showing)
    // A tick as the pull passes the line (not as the indicator settles while loading).
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }.distinctUntilChanged().collect { past ->
            if (past && !loading) haptics.tick()
        }
    }
    // Scrolling the page while it loads tucks the mark away and lets the page
    // back up, so the mark doesn't sit over the content scrolling under it.
    var tucked by remember { mutableStateOf(false) }
    val tuck by androidx.compose.animation.core.animateFloatAsState(if (tucked) 1f else 0f, tween(220), label = "tuck")
    LaunchedEffect(showing) { if (!showing) tucked = false }
    val watchScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (loading && available.y < 0f) tucked = true
                return Offset.Zero
            }
        }
    }
    PullToRefreshBox(
        isRefreshing = showing,
        onRefresh = { pulled = true; haptics.press(); onRefresh() },
        state = state,
        modifier = modifier,
        indicator = { MarkIndicator(state, showing, still, Modifier.align(Alignment.TopCenter).graphicsLayer { alpha = 1f - tuck }) },
    ) {
        backdrop?.invoke(this)
        // The page follows the pull, slowing as it goes, and holds a little down while loading.
        Box(
            Modifier
                .nestedScroll(watchScroll)
                .graphicsLayer {
                    val f = state.distanceFraction
                    translationY = (1f - tuck) * PULL_ROOM.toPx() * (if (f <= 1f) f else 1f + (1f - 1f / f) * 0.6f)
                },
        ) { content() }
    }
}

/** How far the page comes down at the line. */
private val PULL_ROOM = 72.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkIndicator(state: PullToRefreshState, refreshing: Boolean, still: Boolean, modifier: Modifier) {
    val mark = remember { markPath() }
    // The colours of the song that's playing, so the mark matches the player.
    val (ink, inkEnd) = songAccents()
    val faint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    // A pop as the line is passed, and as the load finishes.
    val pop = remember { Animatable(0f) }
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }.distinctUntilChanged().collect { past ->
            if (past && !still) {
                pop.snapTo(1f)
                pop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f))
            }
        }
    }
    // Read while drawing, so the sway redraws the mark without composing it on each frame.
    val swayClock = if (refreshing && !still) {
        rememberInfiniteTransition(label = "refresh").animateFloat(0f, 1f, infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart), label = "sway")
    } else null
    Canvas(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 18.dp)
            .size(width = 56.dp, height = 40.dp)
            .graphicsLayer {
                val f = state.distanceFraction.coerceIn(0f, 1.6f)
                alpha = (f * 1.6f).coerceIn(0f, 1f)
                // Comes in small and grows with the pull, a little past full when stretched.
                val grow = 0.55f + 0.45f * f.coerceAtMost(1f) + 0.1f * (f - 1f).coerceAtLeast(0f) + 0.18f * pop.value
                scaleX = grow
                scaleY = grow
                translationY = -20.dp.toPx() * (1f - f.coerceAtMost(1f))
            },
    ) {
        // A plain ring (the logo mark is gone): fills as you pull, turns while loading.
        val d = size.height * 0.8f
        val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        val sz = androidx.compose.ui.geometry.Size(d, d)
        val w = 3.dp.toPx()
        val turn = swayClock?.value ?: 0f
        val sweep = if (refreshing) 270f else 360f * state.distanceFraction.coerceIn(0f, 1f)
        drawArc(faint, 0f, 360f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
        drawArc(ink, if (refreshing) 360f * turn else -90f, sweep, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

// Where the mark sits in the icon's 108-unit square.
private const val MARK_LEFT = 27.8f
private const val MARK_RIGHT = 80.3f
private const val MARK_TOP = 34.9f
private const val MARK_BOTTOM = 73.1f
