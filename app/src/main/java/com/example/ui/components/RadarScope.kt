package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MissionThemeMode
import com.example.data.model.RadarBlip
import com.example.data.model.RadarBlipSource
import com.example.data.model.RadarThreatLevel
import com.example.data.model.SubjectCode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMissionTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun TacticalRadarScope(
    blips: List<RadarBlip>,
    selectedBlipId: String?,
    onBlipSelected: (RadarBlip?) -> Unit,
    modifier: Modifier = Modifier,
    sweepEnabled: Boolean = true,
    sweepSpeedMultiplier: Float = 1f,
    showLabels: Boolean = true,
    alertMode: Boolean = false
) {
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val durationMs = (5600f / sweepSpeedMultiplier.coerceAtLeast(0.5f)).toInt()
    val rawAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reticle_pulse"
    )

    val themeMode = LocalMissionTheme.current
    val cs = MaterialTheme.colorScheme
    val sweepAngle = if (sweepEnabled) rawAngle else 42f
    val beamPrimary = when {
        alertMode -> cs.error
        themeMode == MissionThemeMode.SPACE_MISSION -> cs.primary
        else -> cs.secondary
    }
    val lockAccent = if (themeMode == MissionThemeMode.SPACE_MISSION) cs.secondary else cs.primary
    val trackAccent = if (themeMode == MissionThemeMode.SPACE_MISSION) cs.primary else cs.tertiary
    val clearedAccent = if (themeMode == MissionThemeMode.SPACE_MISSION) cs.tertiary else cs.secondary
    val scopeSurface = cs.surface
    val scopeBg = cs.background
    val scopeBorder = cs.outline
    val labelMuted = cs.onSurfaceVariant
    val errorColor = cs.error

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = "Interactive SSC Board tactical tracking radar" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(blips, showLabels) {
                    detectTapGestures { tapOffset ->
                        val minDim = size.width.coerceAtMost(size.height).toFloat()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = minDim * (if (showLabels) 0.42f else 0.46f)
                        val hitThreshold = minDim * 0.085f

                        val closest = blips.minByOrNull { blip ->
                            val pos = polarToCartesian(center, blip.angleDeg, blip.radiusFraction * maxRadius)
                            hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                        }
                        if (closest != null) {
                            val pos = polarToCartesian(center, closest.angleDeg, closest.radiusFraction * maxRadius)
                            val dist = hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                            if (dist <= hitThreshold) {
                                onBlipSelected(closest)
                            } else {
                                onBlipSelected(null)
                            }
                        } else {
                            onBlipSelected(null)
                        }
                    }
                }
        ) {
            val minDim = size.width.coerceAtMost(size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = minDim * (if (showLabels) 0.42f else 0.46f)

            // Deep scope backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        scopeSurface.copy(alpha = 0.95f),
                        scopeBg
                    ),
                    center = center,
                    radius = maxRadius * 1.12f
                ),
                radius = maxRadius * 1.06f,
                center = center
            )

            // Outer metallic bezel ring
            drawCircle(
                color = scopeBorder,
                radius = maxRadius * 1.05f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = beamPrimary.copy(alpha = 0.35f),
                radius = maxRadius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Azimuth degree ticks around outer bezel
            for (deg in 0 until 360 step 5) {
                val isMajor = deg % 30 == 0
                val isMid = deg % 15 == 0
                val innerR = when {
                    isMajor -> maxRadius * 0.945f
                    isMid -> maxRadius * 0.968f
                    else -> maxRadius * 0.982f
                }
                val start = polarToCartesian(center, deg.toFloat(), innerR)
                val end = polarToCartesian(center, deg.toFloat(), maxRadius)
                drawLine(
                    color = if (isMajor) beamPrimary.copy(alpha = 0.55f) else scopeBorder.copy(alpha = 0.65f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.8.dp.toPx()
                )
            }

            // Concentric tactical range rings
            val ringFractions = listOf(0.28f, 0.52f, 0.74f, 0.92f)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            ringFractions.forEachIndexed { idx, frac ->
                val ringColor = when (idx) {
                    0 -> errorColor.copy(alpha = 0.28f)
                    1 -> lockAccent.copy(alpha = 0.24f)
                    else -> beamPrimary.copy(alpha = 0.20f)
                }
                drawCircle(
                    color = ringColor,
                    radius = maxRadius * frac,
                    center = center,
                    style = Stroke(
                        width = if (idx == 0) 1.2.dp.toPx() else 1.dp.toPx(),
                        pathEffect = if (idx == 1 || idx == 2) dashEffect else null
                    )
                )
            }

            // Subject Sector radial dividers (every 60°)
            for (deg in 0 until 360 step 60) {
                val end = polarToCartesian(center, deg.toFloat(), maxRadius)
                drawLine(
                    color = scopeBorder.copy(alpha = 0.75f),
                    start = center,
                    end = end,
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Fine crosshair ticks
            drawLine(
                color = beamPrimary.copy(alpha = 0.25f),
                start = Offset(center.x - maxRadius, center.y),
                end = Offset(center.x + maxRadius, center.y),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = beamPrimary.copy(alpha = 0.25f),
                start = Offset(center.x, center.y - maxRadius),
                end = Offset(center.x, center.y + maxRadius),
                strokeWidth = 0.8.dp.toPx()
            )

            // Rotating phosphor sweep cone
            rotate(degrees = sweepAngle - 90f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.76f to Color.Transparent,
                        0.92f to beamPrimary.copy(alpha = 0.14f),
                        0.995f to beamPrimary.copy(alpha = 0.40f),
                        1.0f to Color.Transparent,
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                    size = Size(maxRadius * 2f, maxRadius * 2f)
                )
                // Leading radar beam edge
                drawLine(
                    color = beamPrimary.copy(alpha = 0.92f),
                    start = center,
                    end = Offset(center.x + maxRadius, center.y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center origin diamond (Exam Ground Zero)
            drawCircle(
                color = lockAccent,
                radius = 4.dp.toPx(),
                center = center
            )
            drawCircle(
                color = lockAccent.copy(alpha = 0.35f * (1f - pulseProgress)),
                radius = (6f + 16f * pulseProgress).dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Draw Sector labels around perimeter
            if (showLabels) {
                drawSectorLabels(textMeasurer, center, maxRadius, labelMuted)
            }

            // Draw live radar blips with phosphor sweep flare!
            blips.forEach { blip ->
                val pos = polarToCartesian(center, blip.angleDeg, blip.radiusFraction * maxRadius)
                val deltaDeg = normalizePositiveAngle(sweepAngle - blip.angleDeg)
                val sweepDecay = when {
                    !sweepEnabled -> 0.5f
                    deltaDeg < 110f -> (1f - deltaDeg / 110f).coerceIn(0f, 1f)
                    else -> 0.15f
                }

                val isSelected = blip.id == selectedBlipId
                val blipColor = when {
                    blip.threat == RadarThreatLevel.CRITICAL -> errorColor
                    blip.source == RadarBlipSource.CUSTOM_TRACK && blip.threat != RadarThreatLevel.SECURED -> trackAccent
                    blip.threat == RadarThreatLevel.SECURED -> clearedAccent
                    else -> lockAccent
                }

                // Echo glow ring after sweep passes
                if (sweepDecay > 0.28f || isSelected) {
                    val echoRadius = (5f + (1f - sweepDecay) * 14f).dp.toPx()
                    drawCircle(
                        color = blipColor.copy(alpha = (sweepDecay * 0.55f).coerceIn(0.15f, 0.7f)),
                        radius = echoRadius,
                        center = pos,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Shape: Diamond for custom tracks, Triangle for sticky alerts, Circle for syllabus
                val baseSize = (if (isSelected) 6.5f else if (blip.threat == RadarThreatLevel.CRITICAL) 5.2f else 4.2f).dp.toPx()
                val alpha = if (isSelected || blip.threat == RadarThreatLevel.CRITICAL) 1f else (0.55f + sweepDecay * 0.45f)

                when (blip.source) {
                    RadarBlipSource.CUSTOM_TRACK -> {
                        val diamond = Path().apply {
                            moveTo(pos.x, pos.y - baseSize * 1.25f)
                            lineTo(pos.x + baseSize * 1.25f, pos.y)
                            lineTo(pos.x, pos.y + baseSize * 1.25f)
                            lineTo(pos.x - baseSize * 1.25f, pos.y)
                            close()
                        }
                        drawPath(diamond, color = blipColor.copy(alpha = alpha))
                    }
                    RadarBlipSource.STICKY_NOTE -> {
                        val tri = Path().apply {
                            moveTo(pos.x, pos.y - baseSize * 1.25f)
                            lineTo(pos.x + baseSize * 1.15f, pos.y + baseSize)
                            lineTo(pos.x - baseSize * 1.15f, pos.y + baseSize)
                            close()
                        }
                        drawPath(tri, color = blipColor.copy(alpha = alpha))
                    }
                    RadarBlipSource.SYLLABUS -> {
                        drawCircle(
                            color = blipColor.copy(alpha = alpha),
                            radius = baseSize,
                            center = pos
                        )
                    }
                }

                // Locked target rotating crosshair reticle
                if (isSelected) {
                    drawTargetLockReticle(center = pos, color = lockAccent, pulse = pulseProgress)
                    // Dashed vector line from origin to locked target
                    drawLine(
                        color = lockAccent.copy(alpha = 0.55f),
                        start = center,
                        end = pos,
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSectorLabels(
    textMeasurer: TextMeasurer,
    center: Offset,
    maxRadius: Float,
    textColor: Color
) {
    val labelStyle = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        color = textColor
    )
    SubjectCode.entries.forEach { sector ->
        val midAngle = (sector.sectorStartDeg + sector.sectorEndDeg) / 2f
        val pos = polarToCartesian(center, midAngle, maxRadius * 1.13f)
        val measured = textMeasurer.measure(sector.shortLabel, style = labelStyle)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                pos.x - measured.size.width / 2f,
                pos.y - measured.size.height / 2f
            )
        )
    }

    // Ring range labels along 180°/0° axis
    val ringStyle = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 7.5.sp,
        color = textColor.copy(alpha = 0.65f)
    )
    listOf("CRIT" to 0.28f, "HIGH" to 0.52f, "MOD" to 0.74f).forEach { (tag, frac) ->
        val pos = polarToCartesian(center, 180f, maxRadius * frac)
        val measured = textMeasurer.measure(tag, style = ringStyle)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(pos.x + 4.dp.toPx(), pos.y - measured.size.height - 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawTargetLockReticle(center: Offset, color: Color, pulse: Float) {
    val r = (13f + pulse * 4f).dp.toPx()
    val corner = 5.dp.toPx()
    val strokeW = 2.dp.toPx()

    // Outer dashed ring
    drawCircle(
        color = color.copy(alpha = 0.85f),
        radius = r,
        center = center,
        style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
    )

    // 4 tactical corner brackets
    val box = r + 3.dp.toPx()
    // Top-left
    drawLine(color, Offset(center.x - box, center.y - box), Offset(center.x - box + corner, center.y - box), strokeW)
    drawLine(color, Offset(center.x - box, center.y - box), Offset(center.x - box, center.y - box + corner), strokeW)
    // Top-right
    drawLine(color, Offset(center.x + box, center.y - box), Offset(center.x + box - corner, center.y - box), strokeW)
    drawLine(color, Offset(center.x + box, center.y - box), Offset(center.x + box, center.y - box + corner), strokeW)
    // Bottom-left
    drawLine(color, Offset(center.x - box, center.y + box), Offset(center.x - box + corner, center.y + box), strokeW)
    drawLine(color, Offset(center.x - box, center.y + box), Offset(center.x - box, center.y + box - corner), strokeW)
    // Bottom-right
    drawLine(color, Offset(center.x + box, center.y + box), Offset(center.x + box - corner, center.y + box), strokeW)
    drawLine(color, Offset(center.x + box, center.y + box), Offset(center.x + box, center.y + box - corner), strokeW)
}

private fun polarToCartesian(center: Offset, angleDeg: Float, radius: Float): Offset {
    val rad = (angleDeg - 90f) * (PI / 180.0)
    return Offset(
        x = center.x + (radius * cos(rad)).toFloat(),
        y = center.y + (radius * sin(rad)).toFloat()
    )
}

private fun normalizePositiveAngle(angle: Float): Float {
    val m = angle % 360f
    return if (m < 0f) m + 360f else m
}
