package com.opentune.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.opentune.data.history.History
import com.opentune.data.history.PlayRecord
import com.opentune.data.history.Wrapped
import com.opentune.ui.wrapped.ArtTile
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Your year as a deck of solid, high-contrast cards you swipe through (no glass, so the text stays
 * readable): the last 365 days first, then two cards for each month that has listening. The days
 * card opens the month picker, and a month in the picker jumps to that month's cards.
 */
private class DeckCard(val id: String, val tint: Color, val body: @Composable ColumnScope.(go: (String) -> Unit) -> Unit)

private const val DAY_MS = 86_400_000L
private val White = Color.White
private val Soft = Color.White.copy(alpha = 0.78f)

@Composable
fun ListeningDeck(onClose: () -> Unit) {
    val records by History.records.collectAsState()
    val cards = remember(records) { deckCards(records) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val pager = rememberPagerState { cards.size }
        val scope = rememberCoroutineScope()
        val go: (String) -> Unit = { id -> cards.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { scope.launch { pager.animateScrollToPage(it) } } }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${pager.currentPage + 1} / ${cards.size}", color = Soft, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF2C2C2E)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("✕", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 28.dp, vertical = 8.dp), pageSpacing = 14.dp) { i ->
                    val card = cards[i]
                    Box(
                        Modifier.fillMaxSize().padding(bottom = 24.dp)
                            .graphicsLayer {
                                // Swiped like a dating-app card: it tilts and shrinks as it leaves.
                                val off = pager.currentPage + pager.currentPageOffsetFraction - i
                                rotationZ = off * 7f
                                val s = 1f - abs(off).coerceAtMost(1f) * 0.07f
                                scaleX = s; scaleY = s
                                alpha = 1f - abs(off).coerceAtMost(1f) * 0.25f
                            }
                            .clip(RoundedCornerShape(32.dp))
                            .background(Brush.verticalGradient(listOf(card.tint, card.tint.darker()))),
                    ) {
                        Column(Modifier.fillMaxSize().padding(26.dp), verticalArrangement = Arrangement.Center) { card.body(this, go) }
                    }
                }
            }
        }
    }
}

private fun Color.darker() = Color(red * 0.55f, green * 0.55f, blue * 0.55f)

private val Tints = listOf(0xFF3A2C9E, 0xFF9B1D4A, 0xFF0B6E5C, 0xFFB5500B, 0xFF1D4FA8, 0xFF6A2A9C).map { Color(it) }

@Composable private fun Eyebrow(t: String) = Text(t.uppercase(Locale.getDefault()), color = Soft, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
@Composable private fun Hero(t: String, size: Int = 56) = Text(t, color = White, fontSize = size.sp, lineHeight = (size * 1.08f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
@Composable private fun Body(t: String) = Text(t, color = Soft, fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium)
@Composable private fun Gap(h: Int = 14) = Spacer(Modifier.height(h.dp))

@Composable
private fun Ring(progress: Float, centre: String, sub: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val w = 26.dp.toPx()
            val inset = w / 2
            val sz = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(w))
            drawArc(Color.White, -90f, 360f * progress.coerceIn(0.01f, 1f), false, Offset(inset, inset), sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centre, color = White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = Soft, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }
}

@Composable
private fun Face(e: Wrapped.Entry, size: Int, rank: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (rank != null) Text(rank, color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
        ArtTile(e.thumbnailUrl, e.title, Modifier.size(size.dp), RoundedCornerShape(14.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(e.title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${e.plays} plays · ${grouped(e.minutes)} min", color = Soft, fontSize = 14.sp, maxLines = 1)
        }
    }
}

private fun vibeOf(s: Wrapped.Summary) = s.genres.firstOrNull()?.first?.let { "$it · ${s.clock.title}" } ?: s.clock.title
private fun pct(min: Long, days: Int) = "%.1f%%".format(Locale.US, min * 100.0 / (days * 1440.0))
private fun hours(min: Long) = if (min >= 120) "${grouped(min / 60)} hours" else "${grouped(min)} min"

private fun deckCards(records: List<PlayRecord>): List<DeckCard> = buildList {
    val now = System.currentTimeMillis()
    val y = Wrapped.summarize(records, now - 365 * DAY_MS, now)
    if (y.isEmpty) {
        add(DeckCard("empty", Tints[0]) { Hero("Nothing yet", 44); Gap(); Body("Play some music and your year shows up here, card by card.") })
        return@buildList
    }
    var n = 0
    fun tint() = Tints[n++ % Tints.size]

    add(DeckCard("intro", tint()) {
        Eyebrow("Your last 365 days"); Gap(); Hero(grouped(y.minutes), 72); Text("minutes of music", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Gap(); Body("That's ${hours(y.minutes)} across ${grouped(y.plays.toLong())} plays. Swipe →")
    })
    add(DeckCard("days", tint()) { go ->
        val active = y.days.size
        Ring(active / 365f, "$active", "of 365 days")
        Gap(); Body("You listened ${pct(y.minutes, 365)} of the whole year.")
        Gap(8); Text("Tap to pick a month →", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { go("picker") })
    })

    // Months, newest first in the grid; only the ones with listening get cards.
    class M(val label: String, val days: Int, val s: Wrapped.Summary)
    val months = (11 downTo 0).map { back ->
        val c = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.MONTH, -back); set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val start = c.timeInMillis
        val dim = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        val label = c.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault()) ?: ""
        back to M(label, dim, Wrapped.summarize(records, start, minOf(now, start + dim * DAY_MS - 1)))
    }
    add(DeckCard("picker", tint()) { go ->
        Eyebrow("Pick a month"); Gap()
        months.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (back, m) ->
                    val has = !m.s.isEmpty
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = if (has) 0.22f else 0.08f))
                            .clickable(enabled = has) { go("m$back") }.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(m.label.take(3), color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(if (has) "${grouped(m.s.minutes)}m" else "–", color = Soft, fontSize = 13.sp)
                    }
                }
            }
        }
    })

    y.topArtists.firstOrNull()?.let { a ->
        add(DeckCard("artist", tint()) {
            Eyebrow("Your top artist"); Gap()
            ArtTile(a.thumbnailUrl, a.title, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(28.dp)); Gap(18)
            Hero(a.title, 38); Body("${a.plays} plays · ${grouped(a.minutes)} minutes")
        })
    }
    y.topSongs.firstOrNull()?.let { s ->
        add(DeckCard("song", tint()) {
            Eyebrow("Song of the year"); Gap()
            ArtTile(s.thumbnailUrl, s.title, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(28.dp)); Gap(18)
            Hero(s.title, 34); Body("${s.subtitle} · ${s.plays} plays")
        })
    }
    if (y.topSongs.size > 1) add(DeckCard("top5", tint()) {
        Eyebrow("Your top 5 songs"); Gap(18)
        y.topSongs.take(5).forEachIndexed { i, e -> Face(e, 54, "${i + 1}"); Gap(12) }
    })
    if (y.topArtists.size > 1) add(DeckCard("artists5", tint()) {
        Eyebrow("Your top artists"); Gap(18)
        y.topArtists.take(5).forEachIndexed { i, e -> Face(e, 54, "${i + 1}"); Gap(12) }
    })
    add(DeckCard("clock", tint()) {
        Eyebrow("Your vibe"); Gap(); Hero(y.clock.title, 52); Gap(); Body(y.clock.line)
        Gap(); Body("Peak hour: ${hourName(y.peakHour)}")
    })
    if (y.genres.isNotEmpty()) add(DeckCard("genres", tint()) {
        Eyebrow("Your sound"); Gap(18)
        val top = y.genres.first().second.coerceAtLeast(1L)
        y.genres.forEach { (g, m) ->
            Text(g, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.padding(top = 6.dp, bottom = 14.dp).fillMaxWidth(m.toFloat() / top).height(10.dp).clip(CircleShape).background(White))
        }
    })
    y.busiestDayMs?.let { d ->
        add(DeckCard("busiest", tint()) {
            Eyebrow("Biggest day"); Gap()
            Hero(java.text.SimpleDateFormat("d MMMM", Locale.getDefault()).format(java.util.Date(d)), 48); Gap()
            Body("${grouped(y.busiestDayMinutes)} minutes in one day.")
        })
    }
    if (y.streakDays > 1) add(DeckCard("streak", tint()) {
        Eyebrow("Longest streak"); Gap(); Hero("${y.streakDays} days", 60); Gap(); Body("In a row, with music every day.")
    })
    add(DeckCard("counts", tint()) {
        Eyebrow("The whole year"); Gap(18)
        Hero(grouped(y.songs.toLong()), 52); Body("different songs"); Gap(18)
        Hero(grouped(y.artists.toLong()), 52); Body("different artists")
    })

    // Two cards for each month with listening.
    months.forEach { (back, m) ->
        if (m.s.isEmpty) return@forEach
        add(DeckCard("m$back", tint()) { go ->
            Eyebrow("Month in review"); Gap(); Hero(m.label, 50); Gap()
            Ring(m.s.days.size / m.days.toFloat(), "${m.s.days.size}", "of ${m.days} days")
            Gap(); Body("${grouped(m.s.minutes)} minutes · ${pct(m.s.minutes, m.days)} of the month")
            Gap(8); Text("Vibe: ${vibeOf(m.s)}", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Gap(8); Text("All months ↑", color = Soft, fontSize = 14.sp, modifier = Modifier.clickable { go("picker") })
        })
        add(DeckCard("m$back-b", tint()) {
            Eyebrow("${m.label} favourites"); Gap(16)
            m.s.topArtists.firstOrNull()?.let { a -> Text("Top artist", color = Soft, fontSize = 14.sp); Gap(6); Face(a, 64); Gap(22) }
            m.s.topSongs.firstOrNull()?.let { s -> Text("Most played song", color = Soft, fontSize = 14.sp); Gap(6); Face(s, 64); Gap(22) }
            m.s.topSongs.drop(1).take(2).forEachIndexed { i, e -> Face(e, 44, "${i + 2}"); Gap(10) }
        })
    }
}
