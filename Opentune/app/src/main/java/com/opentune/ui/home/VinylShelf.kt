package com.opentune.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opentune.data.model.Song
import com.opentune.ui.components.Artwork

/** "Your recent Vinyls": sleeves on a shelf; the one in front slides its record out. */
@Composable
internal fun VinylShelf(songs: List<Song>, onPlay: (Song) -> Unit) {
    if (songs.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
        Text(
            "Your recent Vinyls", style = RefTitle, color = Color.White,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        val state = rememberLazyListState()
        Box {
            // The shelf: a pale strip the sleeves stand on.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp)
                    .shadow(10.dp, RectangleShape, ambientColor = Color(0x30000000), spotColor = Color(0x30000000)).background(Color(0xFF2A2A2A)),
            )
            LazyRow(
                state = state,
                flingBehavior = rememberSnapFlingBehavior(state, snapPosition = SnapPosition.Start),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 14.dp, bottom = 14.dp),
            ) {
                itemsIndexed(songs.take(12), key = { _, s -> s.videoId }) { i, song ->
                    // How far this sleeve is into the front slot, 0..1, read at draw time so scrolling stays smooth.
                    fun progress(): Float {
                        val info = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i } ?: return 0f
                        return (1f - kotlin.math.abs(info.offset.toFloat()) / info.size).coerceIn(0f, 1f)
                    }
                    Box(Modifier.width(236.dp).height(156.dp).springClick { onPlay(song) }, contentAlignment = Alignment.CenterStart) {
                        Canvas(
                            Modifier.size(148.dp).graphicsLayer {
                                val t = progress()
                                translationX = (8.dp + 84.dp * t).toPx()
                            },
                        ) {
                            val r = size.minDimension / 2
                            drawCircle(Color(0xFF3A3A3A), r, center)
                            for (k in 1..5) drawCircle(Color.White.copy(alpha = 0.12f), r * (0.35f + k * 0.12f), center, style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
                            drawCircle(Color(0xFFE0443E), r * 0.28f, center)
                            drawCircle(Color.White, r * 0.05f, center)
                        }
                        Artwork(
                            song.thumbnailUrl, Modifier.size(156.dp).shadow(12.dp, RectangleShape),
                            RectangleShape,
                        )
                    }
                }
            }
        }
    }
}
