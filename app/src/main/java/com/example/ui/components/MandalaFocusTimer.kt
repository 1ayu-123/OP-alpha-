package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.model.MissionThemeMode
import com.example.ui.theme.LocalMissionTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sacred Geometric Mandala Art fused with R&AW Tactical Precision
 * (and transforms into an Orbital Astrolabe Mandala in Space Mission Mode!)
 */
@Composable
fun MandalaFocusTimer(
    progress: Float, // 0f..1f elapsed
    isRunning: Boolean,
    isRestPhase: Boolean,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    val themeMode = LocalMissionTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val border = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    val bg = MaterialTheme.colorScheme.background

    val activeAccent = if (isRestPhase) secondary else primary
    val secondaryAccent = if (isRestPhase) tertiary else secondary

    val infiniteTransition = rememberInfiniteTransition(label = "mandala_anim")
    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 32000 else 90000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rot"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 22000 else 65000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rot"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 3400 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.width.coerceAtMost(size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = minDim * 0.45f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (isRunning) 0.16f else 0.08f),
                        secondaryAccent.copy(alpha = 0.05f),
                        bg.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = outerR * 1.18f
                ),
                radius = outerR * 1.18f,
                center = center
            )

            // Outer Space stars or tactical compass ring
            if (themeMode == MissionThemeMode.SPACE_MISSION) {
                for (i in 0 until 24) {
                    val ang = i * 15f + slowRotation * 0.1f
                    val dist = outerR * (1.03f + (i % 3) * 0.045f)
                    val p = polarPoint(center, ang, dist)
                    drawCircle(
                        color = (if (i % 2 == 0) primary else secondary).copy(alpha = 0.45f),
                        radius = (if (i % 3 == 0) 2.2f else 1.2f).dp.toPx(),
                        center = p
                    )
                }
            }

            // Outer R&AW azimuth degree bezel (72 crisp ticks)
            drawCircle(
                color = border,
                radius = outerR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            for (deg in 0 until 360 step 5) {
                val isMajor = deg % 30 == 0
                val isCardinal = deg % 90 == 0
                val inner = when {
                    isCardinal -> outerR * 0.90f
                    isMajor -> outerR * 0.93f
                    else -> outerR * 0.96f
                }
                drawLine(
                    color = when {
                        isCardinal -> activeAccent.copy(alpha = 0.85f)
                        isMajor -> secondaryAccent.copy(alpha = 0.6f)
                        else -> border.copy(alpha = 0.7f)
                    },
                    start = polarPoint(center, deg.toFloat(), inner),
                    end = polarPoint(center, deg.toFloat(), outerR),
                    strokeWidth = (if (isCardinal) 2f else if (isMajor) 1.3f else 0.7f).dp.toPx()
                )
            }

            // Progress arc sweeping smoothly around inner bezel
            val progressR = outerR * 0.89f
            drawCircle(
                color = surface,
                radius = progressR,
                center = center,
                style = Stroke(width = 5.5.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    0f to secondaryAccent,
                    0.5f to activeAccent,
                    1f to activeAccent
                ),
                startAngle = -90f,
                sweepAngle = (progress.coerceIn(0f, 1f)) * 360f,
                useCenter = false,
                topLeft = Offset(center.x - progressR, center.y - progressR),
                size = Size(progressR * 2f, progressR * 2f),
                style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Outer Sacred Lotus Mandala Ring (12 rotating petals)
            rotate(degrees = slowRotation, pivot = center) {
                drawMandalaPetals(
                    center = center,
                    baseRadius = outerR * 0.60f * breathe,
                    tipRadius = outerR * 0.83f * breathe,
                    petalCount = 12,
                    color = activeAccent.copy(alpha = if (isRunning) 0.55f else 0.32f),
                    fillAlpha = 0.08f
                )
            }

            // Mid Counter-Rotating Star Geometry (two interlocking triangles / Sri-inspired hexagram + octagon)
            rotate(degrees = counterRotation, pivot = center) {
                val starR = outerR * 0.67f
                drawRegularPolygon(center, starR, 6, 0f, secondaryAccent.copy(alpha = 0.45f), 1.2.dp.toPx())
                drawRegularPolygon(center, starR, 6, 30f, activeAccent.copy(alpha = 0.40f), 1.2.dp.toPx())
                drawCircle(
                    color = activeAccent.copy(alpha = 0.35f),
                    radius = starR,
                    center = center,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                )
                // Satellite pearl nodes at 6 vertices
                for (i in 0 until 6) {
                    val vPos = polarPoint(center, i * 60f, starR)
                    drawCircle(
                        color = if (themeMode == MissionThemeMode.SPACE_MISSION) primary else activeAccent,
                        radius = 3.dp.toPx(),
                        center = vPos
                    )
                }
            }

            // Inner sacred 8-petal lotus ring
            rotate(degrees = slowRotation * 1.4f, pivot = center) {
                drawMandalaPetals(
                    center = center,
                    baseRadius = outerR * 0.42f,
                    tipRadius = outerR * 0.58f,
                    petalCount = 8,
                    color = secondaryAccent.copy(alpha = if (isRunning) 0.58f else 0.36f),
                    fillAlpha = 0.09f
                )
            }

            // R&AW Tactical Crosshair brackets framing the digital readout
            val coreR = outerR * 0.47f
            drawCircle(
                color = bg.copy(alpha = 0.88f),
                radius = coreR,
                center = center
            )
            drawCircle(
                color = activeAccent.copy(alpha = 0.55f),
                radius = coreR,
                center = center,
                style = Stroke(width = 1.3.dp.toPx())
            )
            // Subtle dot garland around inner core
            for (deg in 0 until 360 step 15) {
                val p = polarPoint(center, deg.toFloat(), coreR * 0.91f)
                drawCircle(
                    color = if (deg % 45 == 0) activeAccent.copy(alpha = 0.7f) else border.copy(alpha = 0.8f),
                    radius = (if (deg % 45 == 0) 1.8f else 1.1f).dp.toPx(),
                    center = p
                )
            }
        }

        centerContent()
    }
}

private fun DrawScope.drawMandalaPetals(
    center: Offset,
    baseRadius: Float,
    tipRadius: Float,
    petalCount: Int,
    color: Color,
    fillAlpha: Float
) {
    val step = 360f / petalCount
    val halfSpread = step * 0.42f
    for (i in 0 until petalCount) {
        val midAngle = i * step
        val leftBase = polarPoint(center, midAngle - halfSpread, baseRadius)
        val rightBase = polarPoint(center, midAngle + halfSpread, baseRadius)
        val tip = polarPoint(center, midAngle, tipRadius)
        val ctrlLeft = polarPoint(center, midAngle - halfSpread * 0.55f, (baseRadius + tipRadius) * 0.56f)
        val ctrlRight = polarPoint(center, midAngle + halfSpread * 0.55f, (baseRadius + tipRadius) * 0.56f)

        val path = Path().apply {
            moveTo(leftBase.x, leftBase.y)
            quadraticTo(ctrlLeft.x, ctrlLeft.y, tip.x, tip.y)
            quadraticTo(ctrlRight.x, ctrlRight.y, rightBase.x, rightBase.y)
            close()
        }
        drawPath(path, color = color.copy(alpha = fillAlpha))
        drawPath(path, color = color, style = Stroke(width = 1.1.dp.toPx()))

        // Inner sacred spine line
        val spineStart = polarPoint(center, midAngle, baseRadius * 1.04f)
        val spineEnd = polarPoint(center, midAngle, tipRadius * 0.90f)
        drawLine(
            color = color.copy(alpha = 0.45f),
            start = spineStart,
            end = spineEnd,
            strokeWidth = 0.8.dp.toPx()
        )
    }
}

private fun DrawScope.drawRegularPolygon(
    center: Offset,
    radius: Float,
    sides: Int,
    startAngleDeg: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path()
    for (i in 0 until sides) {
        val pt = polarPoint(center, startAngleDeg + (i * 360f / sides), radius)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

private fun polarPoint(center: Offset, angleDeg: Float, radius: Float): Offset {
    val rad = (angleDeg - 90f) * (PI / 180.0)
    return Offset(
        x = center.x + (radius * cos(rad)).toFloat(),
        y = center.y + (radius * sin(rad)).toFloat()
    )
}
