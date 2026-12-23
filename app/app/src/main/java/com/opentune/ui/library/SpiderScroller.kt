package com.opentune.ui.library

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A spider hangs from the top of a long list on a silk thread. Hold it and pull it down:
 * the thread grows, and the list scrolls to the matching place (top of the screen = first
 * song, bottom = last). Let go and it springs back up. For libraries too long to flick through.
 *
 * [ensureShown] must make the list hold at least that many rows (the page loads rows in steps).
 */
@Composable
fun BoxScope.SpiderScroller(
    listState: LazyListState,
    total: Int,
    headerRows: Int,
    ensureShown: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strand = ImageBitmap.imageResource(com.opentune.R.drawable.web_strand)
    val spiderPx = with(density) { 64.dp.toPx() }
    val restTop = with(density) { 58.dp.toPx() }          // spider's resting top, below the status bar padding
    var boxH by remember { mutableStateOf(0) }
    val pull = remember { Animatable(0f) }                 // 0..1 of the travel
    var dragging by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf(1) }

    val travel = (boxH - spiderPx - restTop - with(density) { 90.dp.toPx() }).coerceAtLeast(1f)
    // derivedStateOf: recompose only when the song index changes, not on every pull frame.
    val target by remember(total) { derivedStateOf { ((pull.value * (total - 1)).roundToInt()).coerceIn(0, (total - 1).coerceAtLeast(0)) } }
    // Read pull.value only inside draw/offset lambdas so each frame redraws, never recomposes.
    val yOf = { restTop + pull.value * travel }

    LaunchedEffect(target, dragging) {
        if (!dragging) return@LaunchedEffect
        label = target + 1
        ensureShown(target)
        androidx.compose.runtime.withFrameNanos { }
        listState.scrollToItem(target + headerRows)
    }

    Box(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .onSizeChanged { boxH = it.height },
    ) {
        // The silk: the tile repeated from the top edge down to the spider's back.
        Canvas(Modifier.fillMaxSize()) {
            val p = pull.value
            val y = restTop + p * travel
            val strandW = (30.dp + 20.dp * p).toPx()
            val tileH = strandW * (strand.height.toFloat() / strand.width)
            val cx = size.width - spiderPx / 2 - with(density) { 14.dp.toPx() }
            val bottom = y + spiderPx * 0.34f
            var top = -tileH * 0.5f
            // Splayed silk: the pull spreads loose fibres apart at the top and ties cross-links between them.
            val n = 9
            val spread = with(density) { 30.dp.toPx() } * p
            val sw = with(density) { 1.dp.toPx() }
            val silk = Color(0xCCE8ECFF)
            val topPts = List(n) { k -> cx + spread * (k - (n - 1) / 2f) / ((n - 1) / 2f) }
            for (k in 0 until n) {
                if (k == n / 2) continue
                val mid = cx + (topPts[k] - cx) * 0.55f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(topPts[k], 0f)
                    quadraticBezierTo(mid, bottom * 0.5f, cx, bottom)
                }
                drawPath(path, silk.copy(alpha = 0.25f + 0.45f * p), style = androidx.compose.ui.graphics.drawscope.Stroke(sw * (1.4f - 0.6f * p)))
            }
            if (p > 0.02f) {
                val rungs = 3 + (p * 14).toInt()
                for (r in 1..rungs) {
                    val t = r / (rungs + 1f)
                    val yy = bottom * t
                    val half = spread * (1f - t) * 0.9f
                    drawLine(silk.copy(alpha = 0.35f * p), Offset(cx - half, yy), Offset(cx + half, yy + sw * 2f), strokeWidth = sw * 0.7f)
                }
            }
            clipRect(top = 0f, bottom = bottom) {
                while (top < bottom) {
                    drawImage(
                        strand,
                        srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                        srcSize = IntSize(strand.width, strand.height),
                        dstOffset = IntOffset((cx - strandW / 2).roundToInt(), top.roundToInt()),
                        dstSize = IntSize(strandW.roundToInt(), tileH.roundToInt() + 1),
                        filterQuality = FilterQuality.High,
                    )
                    top += tileH
                }
            }
        }

        val spiderX = with(density) { 14.dp.toPx() }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(-spiderX.roundToInt(), yOf().roundToInt()) }
                .size(64.dp)
                .scale(if (dragging) 1.1f else 1f)
                .pointerInput(travel) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            scope.launch { pull.snapTo((pull.value + dy / travel).coerceIn(0f, 1f)) }
                        },
                        onDragEnd = {
                            dragging = false
                            scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
                        },
                        onDragCancel = {
                            dragging = false
                            scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
                        },
                    )
                },
        ) {
            Image(painterResource(com.opentune.R.drawable.spider_scroller), null, Modifier.fillMaxSize())
        }

        // First seconds on a long list: tell the user what the spider is.
        var hint by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(5000); hint = false }
        if (hint && !dragging) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-(spiderX + spiderPx + 10f).roundToInt(), (yOf() + spiderPx * 0.3f).roundToInt()) }
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Pull the spider to scroll", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (dragging) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-(spiderX + spiderPx + 10f).roundToInt(), (yOf() + spiderPx * 0.3f).roundToInt()) }
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("$label / $total", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * The spider for any list that isn't paged: it counts the list's own rows, and hangs only
 * once the list is longer than about three screens. [headerRows] are rows before the first song.
 */
@Composable
fun BoxScope.AutoSpider(listState: LazyListState, headerRows: Int = 0) {
    val count by remember(listState) { derivedStateOf { listState.layoutInfo.totalItemsCount } }
    val onScreen by remember(listState) { derivedStateOf { listState.layoutInfo.visibleItemsInfo.size } }
    // shortcut: the threshold reads the rows on screen once; a list of very tall rows hangs the spider later.
    if (count - headerRows > maxOf(14, onScreen * 3)) {
        SpiderScroller(listState, total = count - headerRows, headerRows = headerRows, ensureShown = {})
    }
}
