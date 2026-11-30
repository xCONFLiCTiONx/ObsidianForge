package cc.xconflictionx.obsidianforge.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import cc.xconflictionx.obsidianforge.model.RelicDefinition
import cc.xconflictionx.obsidianforge.model.RelicShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RelicArtwork(
    relic: RelicDefinition,
    unlocked: Boolean,
    markLevel: Int = 1,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "relic_anim")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val activePulse = if (animate && unlocked) pulse else 1f
    val activeOrbit = if (animate && unlocked) orbitAngle else 0f

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        val primary = if (unlocked) relic.primaryColor else Color(0xFF3F3F46)
        val secondary = if (unlocked) relic.secondaryColor else Color(0xFF27272A)

        // Rarity aura glow when unlocked
        if (unlocked) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.38f),
                        secondary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.45f * activePulse
                ),
                radius = r * 1.45f * activePulse,
                center = Offset(cx, cy)
            )
        }

        // Subtle pedestal hex ring
        val hexPath = polygonPath(cx, cy, r * 1.12f, 6, -90f)
        drawPath(
            path = hexPath,
            color = if (unlocked) primary.copy(alpha = 0.35f) else Color(0xFF2C2C33),
            style = Stroke(width = if (unlocked) 2.2f else 1.5f)
        )

        // Mark II / Mark III orbital mastery rings
        if (unlocked && markLevel >= 2) {
            rotate(activeOrbit, pivot = Offset(cx, cy)) {
                drawArc(
                    color = secondary.copy(alpha = 0.7f),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.24f, cy - r * 1.24f),
                    size = Size(r * 2.48f, r * 2.48f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primary.copy(alpha = 0.7f),
                    startAngle = 180f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.24f, cy - r * 1.24f),
                    size = Size(r * 2.48f, r * 2.48f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                )
            }
        }
        if (unlocked && markLevel >= 3) {
            rotate(-activeOrbit * 1.4f, pivot = Offset(cx, cy)) {
                for (i in 0 until 4) {
                    val a = (i * 90.0) * PI / 180.0
                    val px = cx + (cos(a) * r * 1.24f).toFloat()
                    val py = cy + (sin(a) * r * 1.24f).toFloat()
                    drawCircle(color = Color(0xFFFFF3D6), radius = 3.5f, center = Offset(px, py))
                }
            }
        }

        // Draw unique Relic geometry
        when (relic.shape) {
            RelicShape.COMPASS -> drawCompass(cx, cy, r, primary, secondary, unlocked, activeOrbit)
            RelicShape.GAUNTLET -> drawGauntlet(cx, cy, r, primary, secondary, unlocked)
            RelicShape.AUTOMATON_CORE -> drawAutomatonCore(cx, cy, r, primary, secondary, unlocked, activeOrbit)
            RelicShape.REACTOR -> drawReactor(cx, cy, r, primary, secondary, unlocked, activePulse)
            RelicShape.CHRONOMETER -> drawChronometer(cx, cy, r, primary, secondary, unlocked, activeOrbit)
            RelicShape.CROWN -> drawCrown(cx, cy, r, primary, secondary, unlocked)
            RelicShape.MONOLITH -> drawMonolith(cx, cy, r, primary, secondary, unlocked)
            RelicShape.BLADE -> drawBlade(cx, cy, r, primary, secondary, unlocked)
            RelicShape.LANTERN -> drawLantern(cx, cy, r, primary, secondary, unlocked, activePulse)
            RelicShape.ORRERY -> drawOrrery(cx, cy, r, primary, secondary, unlocked, activeOrbit)
            RelicShape.SOVEREIGN_MASK -> drawMask(cx, cy, r, primary, secondary, unlocked)
            RelicShape.OBSIDIAN_HEART -> drawObsidianHeart(cx, cy, r, primary, secondary, unlocked, activePulse)
        }
    }
}

private fun polygonPath(cx: Float, cy: Float, radius: Float, sides: Int, startDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val rad = ((startDeg + i * (360f / sides)) * PI / 180.0)
        val x = cx + (cos(rad) * radius).toFloat()
        val y = cy + (sin(rad) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawCompass(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, orbit: Float) {
    drawCircle(color = Color(0xFF18181D), radius = r * 0.85f, center = Offset(cx, cy))
    drawCircle(color = s, radius = r * 0.85f, center = Offset(cx, cy), style = Stroke(width = 4f))
    rotate(if (u) sin(orbit * PI / 180.0).toFloat() * 14f else 0f, pivot = Offset(cx, cy)) {
        val north = Path().apply {
            moveTo(cx, cy - r * 0.72f)
            lineTo(cx + r * 0.18f, cy)
            lineTo(cx - r * 0.18f, cy)
            close()
        }
        val south = Path().apply {
            moveTo(cx, cy + r * 0.72f)
            lineTo(cx + r * 0.18f, cy)
            lineTo(cx - r * 0.18f, cy)
            close()
        }
        drawPath(north, color = p)
        drawPath(south, color = s.copy(alpha = 0.7f))
    }
    drawCircle(color = if (u) Color(0xFFFFF3D6) else Color(0xFF52525B), radius = r * 0.12f, center = Offset(cx, cy))
}

private fun DrawScope.drawGauntlet(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean) {
    val plate = Path().apply {
        moveTo(cx - r * 0.45f, cy - r * 0.55f)
        lineTo(cx + r * 0.45f, cy - r * 0.55f)
        lineTo(cx + r * 0.55f, cy + r * 0.15f)
        lineTo(cx + r * 0.32f, cy + r * 0.72f)
        lineTo(cx - r * 0.32f, cy + r * 0.72f)
        lineTo(cx - r * 0.55f, cy + r * 0.15f)
        close()
    }
    drawPath(plate, color = Color(0xFF1E1E26))
    drawPath(plate, color = s, style = Stroke(width = 3.5f))
    // Glowing knuckle conduits
    for (i in -1..1) {
        drawRoundRect(
            color = p,
            topLeft = Offset(cx + i * r * 0.28f - r * 0.08f, cy - r * 0.42f),
            size = Size(r * 0.16f, r * 0.32f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
    drawLine(
        color = if (u) Color(0xFFFFF3D6) else p,
        start = Offset(cx, cy - r * 0.05f),
        end = Offset(cx, cy + r * 0.52f),
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawAutomatonCore(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, orbit: Float) {
    rotate(orbit * 0.5f, pivot = Offset(cx, cy)) {
        val gear = polygonPath(cx, cy, r * 0.82f, 8, 22.5f)
        drawPath(gear, color = Color(0xFF1D1D24))
        drawPath(gear, color = s, style = Stroke(width = 4f))
    }
    drawCircle(color = p.copy(alpha = 0.25f), radius = r * 0.48f, center = Offset(cx, cy))
    drawCircle(color = p, radius = r * 0.32f, center = Offset(cx, cy), style = Stroke(width = 4f))
    drawCircle(color = if (u) Color(0xFFFFF3D6) else s, radius = r * 0.14f, center = Offset(cx, cy))
}

private fun DrawScope.drawReactor(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, pulse: Float) {
    val outer = polygonPath(cx, cy, r * 0.86f, 6, 0f)
    drawPath(outer, color = Color(0xFF1D1619))
    drawPath(outer, color = s, style = Stroke(width = 3.5f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(if (u) Color(0xFFFFF3D6) else p, p, Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 0.6f * pulse
        ),
        radius = r * 0.58f * pulse,
        center = Offset(cx, cy)
    )
    drawCircle(color = s, radius = r * 0.42f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
}

private fun DrawScope.drawChronometer(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, orbit: Float) {
    drawCircle(color = Color(0xFF1A1820), radius = r * 0.82f, center = Offset(cx, cy))
    drawCircle(color = p, radius = r * 0.82f, center = Offset(cx, cy), style = Stroke(width = 4f))
    for (i in 0 until 12) {
        val rad = i * 30.0 * PI / 180.0
        val x1 = cx + (cos(rad) * r * 0.65f).toFloat()
        val y1 = cy + (sin(rad) * r * 0.65f).toFloat()
        val x2 = cx + (cos(rad) * r * 0.78f).toFloat()
        val y2 = cy + (sin(rad) * r * 0.78f).toFloat()
        drawLine(s, Offset(x1, y1), Offset(x2, y2), strokeWidth = 2.2f)
    }
    rotate(orbit, pivot = Offset(cx, cy)) {
        drawLine(p, Offset(cx, cy), Offset(cx, cy - r * 0.54f), strokeWidth = 4f, cap = StrokeCap.Round)
    }
    rotate(-orbit * 0.25f, pivot = Offset(cx, cy)) {
        drawLine(if (u) Color(0xFFFFF3D6) else s, Offset(cx, cy), Offset(cx + r * 0.36f, cy), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawCrown(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean) {
    val crown = Path().apply {
        moveTo(cx - r * 0.72f, cy + r * 0.45f)
        lineTo(cx - r * 0.82f, cy - r * 0.35f)
        lineTo(cx - r * 0.35f, cy + r * 0.05f)
        lineTo(cx, cy - r * 0.68f)
        lineTo(cx + r * 0.35f, cy + r * 0.05f)
        lineTo(cx + r * 0.82f, cy - r * 0.35f)
        lineTo(cx + r * 0.72f, cy + r * 0.45f)
        close()
    }
    drawPath(crown, color = p.copy(alpha = if (u) 0.85f else 0.4f))
    drawPath(crown, color = s, style = Stroke(width = 3.2f))
    drawCircle(color = if (u) Color(0xFFFFF3D6) else s, radius = r * 0.12f, center = Offset(cx, cy + r * 0.14f))
}

private fun DrawScope.drawMonolith(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean) {
    val shard = Path().apply {
        moveTo(cx, cy - r * 0.92f)
        lineTo(cx + r * 0.46f, cy - r * 0.12f)
        lineTo(cx + r * 0.28f, cy + r * 0.82f)
        lineTo(cx - r * 0.28f, cy + r * 0.82f)
        lineTo(cx - r * 0.46f, cy - r * 0.12f)
        close()
    }
    drawPath(shard, color = Color(0xFF152230))
    drawPath(shard, color = p, style = Stroke(width = 3.5f))
    val inner = Path().apply {
        moveTo(cx, cy - r * 0.65f)
        lineTo(cx + r * 0.18f, cy)
        lineTo(cx, cy + r * 0.55f)
        lineTo(cx - r * 0.18f, cy)
        close()
    }
    drawPath(inner, color = if (u) s else p.copy(alpha = 0.5f))
}

private fun DrawScope.drawBlade(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean) {
    rotate(35f, pivot = Offset(cx, cy)) {
        val blade = Path().apply {
            moveTo(cx, cy - r * 0.95f)
            lineTo(cx + r * 0.20f, cy + r * 0.30f)
            lineTo(cx, cy + r * 0.42f)
            lineTo(cx - r * 0.20f, cy + r * 0.30f)
            close()
        }
        drawPath(blade, color = p)
        drawPath(blade, color = if (u) Color(0xFFFFF3D6) else s, style = Stroke(width = 2.4f))
        // Crossguard & hilt
        drawLine(s, Offset(cx - r * 0.42f, cy + r * 0.34f), Offset(cx + r * 0.42f, cy + r * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)
        drawLine(s, Offset(cx, cy + r * 0.38f), Offset(cx, cy + r * 0.82f), strokeWidth = 5.5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawLantern(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, pulse: Float) {
    val cage = Path().apply {
        moveTo(cx - r * 0.36f, cy - r * 0.62f)
        lineTo(cx + r * 0.36f, cy - r * 0.62f)
        lineTo(cx + r * 0.56f, cy + r * 0.12f)
        lineTo(cx + r * 0.32f, cy + r * 0.72f)
        lineTo(cx - r * 0.32f, cy + r * 0.72f)
        lineTo(cx - r * 0.56f, cy + r * 0.12f)
        close()
    }
    drawPath(cage, color = Color(0xFF162028))
    drawPath(cage, color = s, style = Stroke(width = 3.5f))
    drawCircle(
        color = if (u) p else p.copy(alpha = 0.4f),
        radius = r * 0.28f * pulse,
        center = Offset(cx, cy + r * 0.05f)
    )
    drawCircle(color = Color(0xFFFFF3D6), radius = r * 0.10f, center = Offset(cx, cy + r * 0.05f))
}

private fun DrawScope.drawOrrery(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, orbit: Float) {
    drawCircle(color = p, radius = r * 0.84f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
    rotate(orbit, pivot = Offset(cx, cy)) {
        drawOval(
            color = s,
            topLeft = Offset(cx - r * 0.82f, cy - r * 0.34f),
            size = Size(r * 1.64f, r * 0.68f),
            style = Stroke(width = 2.6f)
        )
        drawCircle(color = s, radius = 5f, center = Offset(cx + r * 0.82f, cy))
    }
    rotate(-orbit * 0.8f + 60f, pivot = Offset(cx, cy)) {
        drawOval(
            color = p.copy(alpha = 0.85f),
            topLeft = Offset(cx - r * 0.82f, cy - r * 0.34f),
            size = Size(r * 1.64f, r * 0.68f),
            style = Stroke(width = 2.6f)
        )
    }
    drawCircle(color = if (u) Color(0xFFFFF3D6) else p, radius = r * 0.22f, center = Offset(cx, cy))
}

private fun DrawScope.drawMask(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean) {
    val helm = Path().apply {
        moveTo(cx, cy - r * 0.88f)
        lineTo(cx + r * 0.68f, cy - r * 0.30f)
        lineTo(cx + r * 0.50f, cy + r * 0.58f)
        lineTo(cx, cy + r * 0.88f)
        lineTo(cx - r * 0.50f, cy + r * 0.58f)
        lineTo(cx - r * 0.68f, cy - r * 0.30f)
        close()
    }
    drawPath(helm, color = Color(0xFF211824))
    drawPath(helm, color = p, style = Stroke(width = 3.5f))
    // Glowing visors
    drawLine(if (u) s else p, Offset(cx - r * 0.40f, cy - r * 0.08f), Offset(cx - r * 0.10f, cy + r * 0.02f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(if (u) s else p, Offset(cx + r * 0.40f, cy - r * 0.08f), Offset(cx + r * 0.10f, cy + r * 0.02f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(p, Offset(cx, cy - r * 0.62f), Offset(cx, cy + r * 0.55f), strokeWidth = 2.2f)
}

private fun DrawScope.drawObsidianHeart(cx: Float, cy: Float, r: Float, p: Color, s: Color, u: Boolean, pulse: Float) {
    val outer = Path().apply {
        moveTo(cx, cy - r * 0.94f)
        lineTo(cx + r * 0.72f, cy - r * 0.14f)
        lineTo(cx, cy + r * 0.94f)
        lineTo(cx - r * 0.72f, cy - r * 0.14f)
        close()
    }
    drawPath(outer, color = Color(0xFF1A161A))
    drawPath(outer, color = p, style = Stroke(width = 4f))
    val core = Path().apply {
        moveTo(cx, cy - r * 0.62f * pulse)
        lineTo(cx + r * 0.36f * pulse, cy - r * 0.08f)
        lineTo(cx, cy + r * 0.62f * pulse)
        lineTo(cx - r * 0.36f * pulse, cy - r * 0.08f)
        close()
    }
    drawPath(
        core,
        brush = Brush.verticalGradient(
            listOf(if (u) Color(0xFFFFF3D6) else s, s, p),
            startY = cy - r * 0.6f,
            endY = cy + r * 0.6f
        )
    )
}
