package com.rideapp.rider

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

enum class VehicleKind { BIKE, AUTO, CAB }

private val Ink = Color(0xFF2B2228)
private val Violet = Color(0xFF7C3AED)
private val VioletSoft = Color(0xFFEDE7FB)
private val Yellow = Color(0xFFF7B500)
private val Roof = Color(0xFF3A3036)
private val Glass = Color(0xFFC9BEF0)
private val WhiteBody = Color(0xFFFFFFFF)
private val Edge = Color(0xFFD9D2E8)
private val Red = Color(0xFFFF5A7A)

/** Vehicle ka illustration. Coordinates 200x120 ke grid par define hain, phir canvas size ke hisaab se scale hote hain. */
@Composable
fun VehicleArt(kind: VehicleKind, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1.6f)) {
        when (kind) {
            VehicleKind.BIKE -> drawBike()
            VehicleKind.AUTO -> drawAuto()
            VehicleKind.CAB -> drawCab()
        }
    }
}

private fun DrawScope.pt(x: Float, y: Float): Offset =
    Offset(x * size.width / 200f, y * size.height / 120f)

private fun DrawScope.u(v: Float): Float = v * size.width / 200f

private fun DrawScope.vh(v: Float): Float = v * size.height / 120f

private fun Path.mv(o: Offset) = moveTo(o.x, o.y)

private fun Path.ln(o: Offset) = lineTo(o.x, o.y)

// ───────────── Bike (motorcycle side view) ─────────────
private fun DrawScope.drawBike() {
    // wheels
    for (cx in listOf(46f, 154f)) {
        drawCircle(color = Ink, radius = u(25f), center = pt(cx, 86f))
        drawCircle(color = VioletSoft, radius = u(14f), center = pt(cx, 86f))
        drawCircle(color = Violet, radius = u(4f), center = pt(cx, 86f))
    }
    // swing arm aur frame
    drawLine(Ink, pt(46f, 86f), pt(98f, 80f), strokeWidth = u(5f), cap = StrokeCap.Round)
    drawLine(Ink, pt(98f, 80f), pt(122f, 60f), strokeWidth = u(5f), cap = StrokeCap.Round)
    // front fork
    drawLine(Ink, pt(154f, 86f), pt(146f, 44f), strokeWidth = u(6f), cap = StrokeCap.Round)
    // handlebar
    drawLine(Ink, pt(146f, 44f), pt(160f, 34f), strokeWidth = u(5f), cap = StrokeCap.Round)
    // body / fairing
    val body = Path().apply {
        mv(pt(60f, 70f))
        ln(pt(92f, 50f))
        ln(pt(124f, 48f))
        ln(pt(140f, 62f))
        ln(pt(128f, 80f))
        ln(pt(84f, 84f))
        ln(pt(60f, 80f))
        close()
    }
    drawPath(body, Violet)
    // seat
    drawRoundRect(
        color = Ink,
        topLeft = pt(88f, 40f),
        size = Size(u(40f), vh(10f)),
        cornerRadius = CornerRadius(u(5f))
    )
    // windscreen
    val screen = Path().apply {
        mv(pt(138f, 62f))
        ln(pt(150f, 40f))
        ln(pt(158f, 44f))
        ln(pt(146f, 66f))
        close()
    }
    drawPath(screen, Glass)
    // headlight
    drawCircle(color = Yellow, radius = u(5f), center = pt(164f, 48f))
}

// ───────────── Auto-rickshaw (yellow-black, 3 wheeler) ─────────────
private fun DrawScope.drawAuto() {
    // lower yellow body
    val lower = Path().apply {
        mv(pt(22f, 56f))
        ln(pt(178f, 56f))
        ln(pt(186f, 100f))
        ln(pt(14f, 100f))
        close()
    }
    drawPath(lower, Yellow)
    // dark canopy / roof
    val roof = Path().apply {
        mv(pt(44f, 14f))
        ln(pt(156f, 14f))
        ln(pt(178f, 56f))
        ln(pt(22f, 56f))
        close()
    }
    drawPath(roof, Roof)
    // passenger window
    drawRoundRect(
        color = Roof,
        topLeft = pt(56f, 64f),
        size = Size(u(88f), vh(18f)),
        cornerRadius = CornerRadius(u(5f))
    )
    // wheels
    for (cx in listOf(44f, 156f)) {
        drawCircle(color = Ink, radius = u(16f), center = pt(cx, 104f))
        drawCircle(color = Edge, radius = u(6f), center = pt(cx, 104f))
    }
    // headlight
    drawCircle(color = WhiteBody, radius = u(4f), center = pt(182f, 72f))
}

// ───────────── Cab (sedan, side view) ─────────────
private fun DrawScope.drawCab() {
    // lower body
    drawRoundRect(
        color = WhiteBody,
        topLeft = pt(14f, 64f),
        size = Size(u(172f), vh(34f)),
        cornerRadius = CornerRadius(u(14f))
    )
    drawRoundRect(
        color = Edge,
        topLeft = pt(14f, 64f),
        size = Size(u(172f), vh(34f)),
        cornerRadius = CornerRadius(u(14f)),
        style = Stroke(width = u(2f))
    )
    // cabin
    val cabin = Path().apply {
        mv(pt(50f, 64f))
        ln(pt(72f, 30f))
        ln(pt(132f, 30f))
        ln(pt(156f, 64f))
        close()
    }
    drawPath(cabin, WhiteBody)
    drawPath(cabin, Edge, style = Stroke(width = u(2f)))
    // windows
    val w1 = Path().apply {
        mv(pt(62f, 62f))
        ln(pt(78f, 38f))
        ln(pt(100f, 38f))
        ln(pt(100f, 62f))
        close()
    }
    drawPath(w1, Glass)
    val w2 = Path().apply {
        mv(pt(106f, 38f))
        ln(pt(128f, 38f))
        ln(pt(146f, 62f))
        ln(pt(106f, 62f))
        close()
    }
    drawPath(w2, Glass)
    // purple accent stripe
    drawRoundRect(
        color = Violet,
        topLeft = pt(14f, 88f),
        size = Size(u(172f), vh(4f)),
        cornerRadius = CornerRadius(u(2f))
    )
    // wheels
    for (cx in listOf(50f, 150f)) {
        drawCircle(color = Ink, radius = u(17f), center = pt(cx, 98f))
        drawCircle(color = Edge, radius = u(7f), center = pt(cx, 98f))
    }
    // lights
    drawCircle(color = Yellow, radius = u(4f), center = pt(184f, 72f))
    drawCircle(color = Red, radius = u(4f), center = pt(16f, 72f))
}
