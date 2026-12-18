package com.opentune.ui.search

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.Composable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vector artwork for a browse tile, drawn in code so it stays sharp at any density.
 * Everything is white at low alpha with a top-to-bottom fade, so it sits on any tile colour.
 */
@Composable
internal fun CategoryArt(name: String, modifier: Modifier) {
    Canvas(modifier) {
        val s = size.minDimension
        val fill = Brush.verticalGradient(listOf(Color.White.copy(alpha = .42f), Color.White.copy(alpha = .12f)))
        when (name) {
            "Hindi" -> clapper(s, fill)
            "Punjabi" -> dhol(s, fill)
            "Hip-Hop" -> mic(s, fill)
            "Gym" -> dumbbell(s, fill)
            "Chill" -> headphones(s, fill)
            "Love" -> heart(s, fill)
            "Party" -> discoBall(s, fill)
            "Devotional" -> diya(s, fill)
            "Rock" -> guitar(s, fill)
            "Pop" -> star(s, fill)
            "Classical" -> tabla(s, fill)
            "Sleep" -> moon(s, fill)
            "Focus" -> target(s, fill)
            else -> vinyl(s, fill)
        }
    }
}

private val line = Color.White.copy(alpha = .55f)

private fun DrawScope.clapper(s: Float, f: Brush) {
    drawRoundRect(f, Offset(.08f * s, .42f * s), Size(.84f * s, .5f * s), CornerRadius(.06f * s))
    rotate(-14f, Offset(.1f * s, .4f * s)) {
        drawRoundRect(f, Offset(.08f * s, .22f * s), Size(.84f * s, .17f * s), CornerRadius(.04f * s))
        for (i in 0 until 4) drawLine(line, Offset((.22f + i * .2f) * s, .22f * s), Offset((.14f + i * .2f) * s, .39f * s), .035f * s)
    }
    drawCircle(line, .1f * s, Offset(.5f * s, .68f * s), style = Stroke(.03f * s))
}

private fun DrawScope.dhol(s: Float, f: Brush) {
    val p = Path().apply {
        moveTo(.1f * s, .3f * s); cubicTo(.3f * s, .22f * s, .7f * s, .22f * s, .9f * s, .3f * s)
        lineTo(.82f * s, .8f * s); cubicTo(.65f * s, .9f * s, .35f * s, .9f * s, .18f * s, .8f * s); close()
    }
    drawPath(p, f)
    for (i in 0 until 6) {
        val x = (.2f + i * .12f) * s
        drawLine(line, Offset(x, .3f * s), Offset(x + (if (i % 2 == 0) .06f else -.06f) * s, .8f * s), .02f * s)
    }
    drawOval(line, Offset(.1f * s, .24f * s), Size(.8f * s, .12f * s), style = Stroke(.025f * s))
}

private fun DrawScope.mic(s: Float, f: Brush) {
    drawRoundRect(f, Offset(.34f * s, .1f * s), Size(.32f * s, .5f * s), CornerRadius(.16f * s))
    for (i in 1..4) drawLine(line, Offset(.34f * s, (.1f + i * .1f) * s), Offset(.66f * s, (.1f + i * .1f) * s), .015f * s)
    drawArc(line, 0f, 180f, false, Offset(.22f * s, .3f * s), Size(.56f * s, .5f * s), style = Stroke(.04f * s, cap = StrokeCap.Round))
    drawLine(line, Offset(.5f * s, .8f * s), Offset(.5f * s, .94f * s), .04f * s, StrokeCap.Round)
    drawLine(line, Offset(.36f * s, .94f * s), Offset(.64f * s, .94f * s), .04f * s, StrokeCap.Round)
}

private fun DrawScope.dumbbell(s: Float, f: Brush) {
    rotate(-30f, Offset(.5f * s, .5f * s)) {
        drawRoundRect(f, Offset(.3f * s, .46f * s), Size(.4f * s, .08f * s), CornerRadius(.03f * s))
        drawRoundRect(f, Offset(.16f * s, .26f * s), Size(.12f * s, .48f * s), CornerRadius(.04f * s))
        drawRoundRect(f, Offset(.72f * s, .26f * s), Size(.12f * s, .48f * s), CornerRadius(.04f * s))
        drawRoundRect(f, Offset(.05f * s, .34f * s), Size(.09f * s, .32f * s), CornerRadius(.03f * s))
        drawRoundRect(f, Offset(.86f * s, .34f * s), Size(.09f * s, .32f * s), CornerRadius(.03f * s))
    }
}

private fun DrawScope.headphones(s: Float, f: Brush) {
    drawArc(line, 180f, 180f, false, Offset(.16f * s, .12f * s), Size(.68f * s, .7f * s), style = Stroke(.06f * s, cap = StrokeCap.Round))
    drawRoundRect(f, Offset(.1f * s, .46f * s), Size(.22f * s, .4f * s), CornerRadius(.09f * s))
    drawRoundRect(f, Offset(.68f * s, .46f * s), Size(.22f * s, .4f * s), CornerRadius(.09f * s))
}

private fun heartPath(s: Float, ox: Float, oy: Float, k: Float) = Path().apply {
    moveTo(ox + .5f * k * s, oy + .9f * k * s)
    cubicTo(ox + -.1f * k * s, oy + .5f * k * s, ox + .1f * k * s, oy + .05f * k * s, ox + .5f * k * s, oy + .3f * k * s)
    cubicTo(ox + .9f * k * s, oy + .05f * k * s, ox + 1.1f * k * s, oy + .5f * k * s, ox + .5f * k * s, oy + .9f * k * s); close()
}

private fun DrawScope.heart(s: Float, f: Brush) {
    drawPath(heartPath(s, .05f * s, .05f * s, 1f), f)
    drawPath(heartPath(s, .55f * s, .0f, .4f), Brush.verticalGradient(listOf(line, Color.White.copy(alpha = .15f))))
}

private fun DrawScope.discoBall(s: Float, f: Brush) {
    val c = Offset(.5f * s, .55f * s); val r = .36f * s
    drawLine(line, Offset(.5f * s, 0f), Offset(.5f * s, .19f * s), .025f * s)
    drawCircle(f, r, c)
    for (i in 1..3) drawOval(line, Offset(c.x - r * i / 3.5f, c.y - r), Size(2 * r * i / 3.5f, 2 * r), style = Stroke(.012f * s))
    for (i in -2..2) drawLine(line, Offset(c.x - r, c.y + i * r / 3f), Offset(c.x + r, c.y + i * r / 3f), .012f * s)
    for ((x, y) in listOf(.12f to .2f, .88f to .3f, .85f to .85f)) sparkle(Offset(x * s, y * s), .06f * s)
}

private fun DrawScope.sparkle(c: Offset, r: Float) {
    drawLine(line, Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * .35f, StrokeCap.Round)
    drawLine(line, Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * .35f, StrokeCap.Round)
}

private fun DrawScope.diya(s: Float, f: Brush) {
    val bowl = Path().apply {
        moveTo(.08f * s, .6f * s); cubicTo(.2f * s, .95f * s, .8f * s, .95f * s, .92f * s, .6f * s)
        cubicTo(.7f * s, .66f * s, .3f * s, .66f * s, .08f * s, .6f * s); close()
    }
    drawPath(bowl, f)
    val flame = Path().apply {
        moveTo(.5f * s, .06f * s); cubicTo(.72f * s, .3f * s, .68f * s, .58f * s, .5f * s, .6f * s)
        cubicTo(.32f * s, .58f * s, .28f * s, .3f * s, .5f * s, .06f * s); close()
    }
    drawPath(flame, Brush.verticalGradient(listOf(line, Color.White.copy(alpha = .2f))))
}

private fun DrawScope.guitar(s: Float, f: Brush) {
    rotate(40f, Offset(.5f * s, .5f * s)) {
        drawRoundRect(f, Offset(.46f * s, -.05f * s), Size(.08f * s, .6f * s), CornerRadius(.02f * s))
        drawRoundRect(line, Offset(.43f * s, -.1f * s), Size(.14f * s, .14f * s), CornerRadius(.03f * s))
        drawOval(f, Offset(.2f * s, .5f * s), Size(.6f * s, .42f * s))
        drawOval(f, Offset(.28f * s, .38f * s), Size(.44f * s, .34f * s))
        drawCircle(line, .07f * s, Offset(.5f * s, .66f * s), style = Stroke(.025f * s))
    }
}

private fun DrawScope.star(s: Float, f: Brush) {
    val p = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) .46f * s else .2f * s
        val a = -PI / 2 + i * PI / 5
        val x = (.5f * s + r * cos(a)).toFloat(); val y = (.52f * s + r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close(); drawPath(p, f)
    sparkle(Offset(.9f * s, .12f * s), .07f * s); sparkle(Offset(.1f * s, .85f * s), .05f * s)
}

private fun DrawScope.tabla(s: Float, f: Brush) {
    drawRoundRect(f, Offset(.04f * s, .5f * s), Size(.4f * s, .42f * s), CornerRadius(.1f * s))
    drawOval(line, Offset(.04f * s, .4f * s), Size(.4f * s, .2f * s), style = Stroke(.025f * s))
    drawOval(line, Offset(.14f * s, .45f * s), Size(.2f * s, .1f * s))
    drawRoundRect(f, Offset(.54f * s, .3f * s), Size(.42f * s, .62f * s), CornerRadius(.1f * s))
    drawOval(line, Offset(.54f * s, .2f * s), Size(.42f * s, .2f * s), style = Stroke(.025f * s))
    drawOval(line, Offset(.65f * s, .25f * s), Size(.2f * s, .1f * s))
}

private fun DrawScope.moon(s: Float, f: Brush) {
    val c = Path().apply {
        moveTo(.62f * s, .08f * s)
        cubicTo(.2f * s, .1f * s, .05f * s, .6f * s, .4f * s, .88f * s)
        cubicTo(.65f * s, 1.02f * s, .92f * s, .85f * s, .96f * s, .66f * s)
        cubicTo(.6f * s, .7f * s, .45f * s, .3f * s, .62f * s, .08f * s); close()
    }
    drawPath(c, f)
    sparkle(Offset(.82f * s, .22f * s), .07f * s); sparkle(Offset(.92f * s, .45f * s), .04f * s); sparkle(Offset(.7f * s, .4f * s), .03f * s)
}

private fun DrawScope.target(s: Float, f: Brush) {
    val c = Offset(.5f * s, .5f * s)
    drawCircle(f, .44f * s, c); drawCircle(line, .44f * s, c, style = Stroke(.02f * s))
    drawCircle(line, .3f * s, c, style = Stroke(.025f * s)); drawCircle(line, .16f * s, c, style = Stroke(.03f * s))
    drawCircle(line, .06f * s, c)
}

private fun DrawScope.vinyl(s: Float, f: Brush) {
    val c = Offset(.5f * s, .5f * s)
    drawCircle(f, .46f * s, c)
    for (r in listOf(.38f, .3f, .22f)) drawCircle(line.copy(alpha = .3f), r * s, c, style = Stroke(.012f * s))
    drawCircle(line, .12f * s, c); drawCircle(Color.Black.copy(alpha = .35f), .025f * s, c)
}
