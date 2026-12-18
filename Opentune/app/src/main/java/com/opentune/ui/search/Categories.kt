package com.opentune.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.ui.components.appleGlassFace

/** A browse tile: its name, the search it runs, and the two ends of its colour. */
private class Category(val name: String, val query: String, val from: Color, val to: Color)

private val CATEGORIES = listOf(
    Category("Hindi", "hindi songs", Color(0xFFFF2D55), Color(0xFFB0124A)),
    Category("Punjabi", "punjabi songs", Color(0xFFFF9F0A), Color(0xFFC25A00)),
    Category("Hip-Hop", "hip hop", Color(0xFF5E5CE6), Color(0xFF2B2A8F)),
    Category("Gym", "gym workout songs", Color(0xFFFF453A), Color(0xFF8C1B14)),
    Category("Chill", "chill lofi", Color(0xFF64D2FF), Color(0xFF1B6E9B)),
    Category("Love", "love songs", Color(0xFFFF375F), Color(0xFF9E1B45)),
    Category("Party", "party songs", Color(0xFFBF5AF2), Color(0xFF6A1FA0)),
    Category("Devotional", "devotional bhajan", Color(0xFFFFD60A), Color(0xFFB08400)),
    Category("Rock", "rock", Color(0xFF30D158), Color(0xFF127A32)),
    Category("Pop", "pop hits", Color(0xFF0A84FF), Color(0xFF0B3F8F)),
    Category("Classical", "indian classical", Color(0xFFAC8E68), Color(0xFF5E4A2F)),
    Category("Sleep", "sleep calm music", Color(0xFF3A3A8C), Color(0xFF14143D)),
    Category("Focus", "focus instrumental", Color(0xFF40C8E0), Color(0xFF0E5E6E)),
    Category("Retro", "old hindi classics", Color(0xFFFF8A65), Color(0xFF8C3A1E)),
)

/** "Browse all": two columns of glass colour tiles; a tap runs that category's search. Nothing is stored. */
@Composable
internal fun CategoryGrid(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Browse all", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
        CATEGORIES.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { c -> Tile(c, Modifier.weight(1f)) { onPick(c.query) } }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Tile(c: Category, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.aspectRatio(1.7f).clip(shape)
            .background(Brush.linearGradient(listOf(c.from, c.to)))
            .appleGlassFace(shape)
            .clickable(onClick = onClick),
    ) {
        // Per-category vector artwork, tucked into the bottom-right corner.
        CategoryArt(c.name, Modifier.align(Alignment.BottomEnd).fillMaxHeight(.78f).aspectRatio(1f).padding(end = 8.dp, bottom = 8.dp))
        Text(
            c.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White,
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
        )
    }
}
