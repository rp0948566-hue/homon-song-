package com.opentune.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.ui.ChromeTab

/** Reference bottom bar: full-width white bar, round notch in the middle, black Search button in it. */
@Composable
internal fun RefBottomBar(tabs: List<ChromeTab>, selected: Int?, onSelect: (Int) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    // Transparent: only a faint fade behind the row so labels stay readable over the page.
    Row(
        modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF121212).copy(alpha = 0.85f)))).navigationBarsPadding().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val half = (tabs.size + 1) / 2
        @Composable fun Item(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, go: () -> Unit) {
            Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null, onClick = go), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val c = if (on) Color.White else Color(0xFFB3B3B3)
                Icon(icon, label, Modifier.size(24.dp), tint = c)
                androidx.compose.material3.Text(label, color = c, fontSize = 10.sp, maxLines = 1)
            }
        }
        tabs.forEachIndexed { i, t ->
            if (i == half) Item(Icons.Filled.Search, "Search", false, onSearch)
            Item(if (i == selected) t.selectedIcon else t.icon, t.label, i == selected) { onSelect(i) }
        }
    }
}
