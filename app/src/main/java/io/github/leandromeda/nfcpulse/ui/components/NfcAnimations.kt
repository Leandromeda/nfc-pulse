package io.github.leandromeda.nfcpulse.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import kotlin.math.PI
import kotlin.math.sin

/**
 * 1. SCAN / READ ANIMATION
 * Shows a smartphone gently approaching an NFC tag with concentric RF ripples.
 */
@Composable
fun NfcScanAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    isSuccess: Boolean = false
) {
    val primary = if (isSuccess) PulseEmerald else MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "scan")
    val wave1 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "w1")
    val wave2 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, delayMillis = 600, easing = LinearEasing)), label = "w2")
    val wave3 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, delayMillis = 1200, easing = LinearEasing)), label = "w3")
    val hover by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hover")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val radiusMax = this.size.minDimension * 0.46f

        // Concentric pulsing RF field rings
        listOf(wave1, wave2, wave3).forEach { progress ->
            val r = radiusMax * (0.22f + 0.78f * progress)
            drawCircle(
                color = primary.copy(alpha = (1f - progress) * 0.55f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx() * (1f - progress * 0.4f))
            )
        }

        // Stylized NFC Tag Card on the right
        val cardW = this.size.width * 0.34f
        val cardH = this.size.height * 0.24f
        val cardX = cx + this.size.width * 0.06f
        val cardY = cy - cardH * 0.1f
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(cardX, cardY),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = primary.copy(alpha = 0.85f),
            topLeft = Offset(cardX, cardY),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        // Mini chip lines on tag
        drawCircle(
            color = secondary,
            radius = cardH * 0.18f,
            center = Offset(cardX + cardW * 0.72f, cardY + cardH * 0.5f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Smartphone gliding gently on the left
        val phoneW = this.size.width * 0.28f
        val phoneH = this.size.height * 0.46f
        val phoneX = cx - phoneW - this.size.width * 0.02f + hover * 0.6f
        val phoneY = cy - phoneH * 0.58f + hover * 0.4f
        drawRoundRect(
            color = onSurface.copy(alpha = 0.12f),
            topLeft = Offset(phoneX, phoneY),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(12.dp.toPx())
        )
        drawRoundRect(
            color = onSurface.copy(alpha = 0.9f),
            topLeft = Offset(phoneX, phoneY),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(12.dp.toPx()),
            style = Stroke(width = 2.5.dp.toPx())
        )
        // Phone antenna hotspot glow
        drawCircle(
            color = primary,
            radius = 5.dp.toPx(),
            center = Offset(phoneX + phoneW * 0.5f, phoneY + phoneH * 0.28f)
        )

        if (isSuccess) {
            drawCheckmarkBadge(Offset(cx, cy), 18.dp.toPx(), PulseEmerald)
        }
    }
}

/**
 * 2. WRITE ANIMATION
 * Shows data packets flowing from Phone into NFC Tag with glowing transfer arcs.
 */
@Composable
fun NfcWriteAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 170.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "write")
    val packet by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "pkt")
    val fillLevel by inf.animateFloat(0.15f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "fill")

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.5f

        // Phone (Left)
        val phoneW = w * 0.24f
        val phoneH = h * 0.48f
        val phoneLeft = w * 0.1f
        val phoneTop = cy - phoneH / 2f
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = onSurface.copy(alpha = 0.85f),
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(2.2.dp.toPx())
        )

        // Tag (Right) with filling memory bars
        val tagW = w * 0.28f
        val tagH = h * 0.34f
        val tagLeft = w * 0.64f
        val tagTop = cy - tagH / 2f
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(tagLeft, tagTop),
            size = Size(tagW, tagH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = primary,
            topLeft = Offset(tagLeft, tagTop),
            size = Size(tagW, tagH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(2.2.dp.toPx())
        )

        // 3 filling memory bars inside tag
        for (i in 0..2) {
            val barY = tagTop + tagH * (0.26f + i * 0.24f)
            val maxBarW = tagW * 0.68f
            val threshold = (i + 1) / 3f
            val frac = ((fillLevel - i * 0.33f) / 0.33f).coerceIn(0f, 1f)
            drawLine(
                color = onSurface.copy(alpha = 0.15f),
                start = Offset(tagLeft + tagW * 0.16f, barY),
                end = Offset(tagLeft + tagW * 0.16f + maxBarW, barY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (frac > 0f) {
                drawLine(
                    color = if (fillLevel >= threshold) PulseEmerald else primary,
                    start = Offset(tagLeft + tagW * 0.16f, barY),
                    end = Offset(tagLeft + tagW * 0.16f + maxBarW * frac, barY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Curved transmission stream + moving data packets
        val startX = phoneLeft + phoneW + 4.dp.toPx()
        val endX = tagLeft - 4.dp.toPx()
        for (dot in 0..2) {
            val p = (packet + dot * 0.33f) % 1f
            val x = startX + (endX - startX) * p
            val arcY = cy - sin(p * PI).toFloat() * (h * 0.16f)
            drawCircle(
                color = if (dot % 2 == 0) primary else secondary,
                radius = (4.5f + sin(p * PI).toFloat() * 2f).dp.toPx(),
                center = Offset(x, arcY)
            )
        }
    }
}

/**
 * 3. CLONE / COPY ANIMATION
 * Visual two-step pipeline: Source Tag -> Phone -> Target Tag.
 */
@Composable
fun NfcCloneAnimation(
    isWritingTargetPhase: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "clone")
    val flow by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "flow")

    Canvas(modifier = modifier.size(width = size * 1.35f, height = size * 0.65f)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.5f

        val boxW = w * 0.22f
        val boxH = h * 0.44f

        // Source Tag (Left)
        val leftX = w * 0.05f
        val srcColor = if (!isWritingTargetPhase) primary else PulseEmerald
        drawRoundRect(surfaceVariant, Offset(leftX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()))
        drawRoundRect(srcColor, Offset(leftX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // Center Phone
        val phoneW = w * 0.18f
        val phoneH = h * 0.68f
        val phoneX = w * 0.5f - phoneW / 2
        drawRoundRect(surfaceVariant, Offset(phoneX, cy - phoneH / 2), Size(phoneW, phoneH), CornerRadius(10.dp.toPx()))
        drawRoundRect(onSurface.copy(alpha = 0.85f), Offset(phoneX, cy - phoneH / 2), Size(phoneW, phoneH), CornerRadius(10.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // Target Tag (Right)
        val rightX = w * 0.73f
        val dstColor = if (isWritingTargetPhase) secondary else onSurface.copy(alpha = 0.3f)
        drawRoundRect(surfaceVariant, Offset(rightX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()))
        drawRoundRect(dstColor, Offset(rightX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // Active transfer beam
        val beamStart = if (!isWritingTargetPhase) leftX + boxW + 6.dp.toPx() else phoneX + phoneW + 6.dp.toPx()
        val beamEnd = if (!isWritingTargetPhase) phoneX - 6.dp.toPx() else rightX - 6.dp.toPx()
        val beamColor = if (!isWritingTargetPhase) primary else secondary

        drawLine(
            color = beamColor.copy(alpha = 0.25f),
            start = Offset(beamStart, cy),
            end = Offset(beamEnd, cy),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        val dotX = beamStart + (beamEnd - beamStart) * flow
        drawCircle(color = beamColor, radius = 5.5.dp.toPx(), center = Offset(dotX, cy))
    }
}

/**
 * 4. ERASE / FORMAT ANIMATION
 * Sweeping wipe scanner beam cleaning memory cells on a tag.
 */
@Composable
fun NfcEraseAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 150.dp
) {
    val accent = PulseAmber
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "erase")
    val sweep by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing)), label = "sweep")

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.14f
        val rectW = w - pad * 2
        val rectH = h * 0.62f
        val topY = (h - rectH) / 2f

        drawRoundRect(surfaceVariant, Offset(pad, topY), Size(rectW, rectH), CornerRadius(14.dp.toPx()))
        drawRoundRect(accent.copy(alpha = 0.8f), Offset(pad, topY), Size(rectW, rectH), CornerRadius(14.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // 4x3 memory grid blocks
        val cols = 4
        val rows = 3
        val cellW = (rectW - 24.dp.toPx()) / cols
        val cellH = (rectH - 22.dp.toPx()) / rows
        val sweepX = pad + rectW * sweep

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = pad + 12.dp.toPx() + c * cellW + 3.dp.toPx()
                val y = topY + 11.dp.toPx() + r * cellH + 3.dp.toPx()
                val cleaned = (x + cellW / 2) < sweepX
                drawRoundRect(
                    color = if (cleaned) onSurface.copy(alpha = 0.08f) else accent.copy(alpha = 0.55f),
                    topLeft = Offset(x, y),
                    size = Size(cellW - 6.dp.toPx(), cellH - 6.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }

        // Glowing sweep laser line
        drawLine(
            color = accent,
            start = Offset(sweepX, topY - 8.dp.toPx()),
            end = Offset(sweepX, topY + rectH + 8.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * 5. LOCK / PASSWORD SECURITY ANIMATION
 * Animated padlock snapping shut with expanding protective shield halo.
 */
@Composable
fun NfcLockAnimation(
    isDangerPermanent: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp
) {
    val accent = if (isDangerPermanent) PulseCoral else PulseAmber
    val inf = rememberInfiniteTransition(label = "lock")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing)), label = "pulse")
    val shackleLift by inf.animateFloat(8f, 0f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "shackle")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        // Expanding security halo
        drawCircle(
            color = accent.copy(alpha = (1f - pulse) * 0.45f),
            radius = this.size.minDimension * (0.28f + 0.2f * pulse),
            center = Offset(cx, cy),
            style = Stroke(3.dp.toPx())
        )

        // Padlock shackle
        val shackleW = this.size.width * 0.26f
        val shackleH = this.size.height * 0.22f
        val shackleTop = cy - shackleH - 2.dp.toPx() - shackleLift
        drawArc(
            color = accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - shackleW / 2f, shackleTop),
            size = Size(shackleW, shackleH * 1.4f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Padlock body
        val bodyW = this.size.width * 0.42f
        val bodyH = this.size.height * 0.30f
        drawRoundRect(
            color = accent.copy(alpha = 0.22f),
            topLeft = Offset(cx - bodyW / 2f, cy - 4.dp.toPx()),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(cx - bodyW / 2f, cy - 4.dp.toPx()),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(2.5.dp.toPx())
        )
        // Keyhole dot
        drawCircle(color = accent, radius = 5.dp.toPx(), center = Offset(cx, cy + bodyH * 0.42f))
    }
}

/**
 * 6. HCE CARD EMULATION BROADCAST ANIMATION
 * Phone actively radiating contactless RF waves toward a virtual terminal.
 */
@Composable
fun NfcHceBroadcastAnimation(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 165.dp
) {
    val activeColor = if (isActive) PulseTeal else MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "hce")
    val wave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "wave")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        if (isActive) {
            for (i in 0..2) {
                val p = (wave + i * 0.33f) % 1f
                drawArc(
                    color = activeColor.copy(alpha = (1f - p) * 0.75f),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - this.size.width * (0.14f + 0.32f * p), cy - this.size.height * (0.14f + 0.32f * p)),
                    size = Size(this.size.width * (0.28f + 0.64f * p), this.size.height * (0.28f + 0.64f * p)),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Virtual Card / Phone emblem
        val cardW = this.size.width * 0.46f
        val cardH = this.size.height * 0.34f
        val left = cx - cardW * 0.7f
        val top = cy - cardH / 2f
        drawRoundRect(surfaceVariant, Offset(left, top), Size(cardW, cardH), CornerRadius(12.dp.toPx()))
        drawRoundRect(activeColor, Offset(left, top), Size(cardW, cardH), CornerRadius(12.dp.toPx()), style = Stroke(2.5.dp.toPx()))
        // Gold EMV chip icon inside virtual card
        drawRoundRect(
            color = if (isActive) PulseAmber else onSurface.copy(alpha = 0.25f),
            topLeft = Offset(left + 10.dp.toPx(), top + cardH * 0.32f),
            size = Size(16.dp.toPx(), 12.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
    }
}

/**
 * 7. AUTOMATION / TASKS PIPELINE ANIMATION
 * Shows an NFC trigger node igniting connected action steps sequentially.
 */
@Composable
fun NfcAutomationAnimation(
    modifier: Modifier = Modifier,
    activeStep: Int = -1
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    val inf = rememberInfiniteTransition(label = "auto")
    val pulse by inf.animateFloat(0f, 3f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "step")

    Canvas(modifier = modifier.size(width = 220.dp, height = 64.dp)) {
        val cy = this.size.height / 2f
        val xs = listOf(this.size.width * 0.14f, this.size.width * 0.38f, this.size.width * 0.62f, this.size.width * 0.86f)
        val highlighted = if (activeStep >= 0) activeStep.coerceIn(0, 3) else pulse.toInt().coerceIn(0, 3)

        // Connecting edges
        for (i in 0..2) {
            val edgeActive = i < highlighted
            drawLine(
                color = if (edgeActive) primary else outline.copy(alpha = 0.4f),
                start = Offset(xs[i], cy),
                end = Offset(xs[i + 1], cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Nodes
        xs.forEachIndexed { idx, x ->
            val isLit = idx <= highlighted
            val nodeColor = when {
                idx == 0 -> primary
                isLit -> if (idx == 3) PulseEmerald else secondary
                else -> outline.copy(alpha = 0.35f)
            }
            if (idx == highlighted) {
                drawCircle(nodeColor.copy(alpha = 0.28f), radius = 19.dp.toPx(), center = Offset(x, cy))
            }
            drawCircle(nodeColor, radius = 11.dp.toPx(), center = Offset(x, cy))
        }
    }
}

/**
 * 8. APDU / RAW HEX PACKET EXCHANGE ANIMATION
 */
@Composable
fun NfcApduStreamAnimation(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val amber = PulseAmber
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "apdu")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "t")

    Canvas(modifier = modifier.size(width = 210.dp, height = 74.dp)) {
        val w = this.size.width
        val h = this.size.height

        // Left: Host Phone
        drawRoundRect(surfaceVariant, Offset(8.dp.toPx(), h * 0.18f), Size(38.dp.toPx(), h * 0.64f), CornerRadius(8.dp.toPx()))
        drawRoundRect(primary, Offset(8.dp.toPx(), h * 0.18f), Size(38.dp.toPx(), h * 0.64f), CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))

        // Right: Smart Card Chip
        drawRoundRect(surfaceVariant, Offset(w - 48.dp.toPx(), h * 0.22f), Size(40.dp.toPx(), h * 0.56f), CornerRadius(8.dp.toPx()))
        drawRoundRect(amber, Offset(w - 48.dp.toPx(), h * 0.22f), Size(40.dp.toPx(), h * 0.56f), CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))

        // Top C-APDU stream (left -> right)
        val x1 = 52.dp.toPx()
        val x2 = w - 54.dp.toPx()
        drawLine(primary.copy(alpha = 0.25f), Offset(x1, h * 0.36f), Offset(x2, h * 0.36f), strokeWidth = 2.5.dp.toPx())
        drawCircle(primary, 4.5.dp.toPx(), Offset(x1 + (x2 - x1) * t, h * 0.36f))

        // Bottom R-APDU stream (right -> left)
        drawLine(amber.copy(alpha = 0.25f), Offset(x1, h * 0.64f), Offset(x2, h * 0.64f), strokeWidth = 2.5.dp.toPx())
        drawCircle(amber, 4.5.dp.toPx(), Offset(x2 - (x2 - x1) * t, h * 0.64f))
    }
}

/**
 * 9. RF SIGNAL BENCHMARK WAVE ANIMATION
 */
@Composable
fun NfcBenchmarkAnimation(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inf = rememberInfiniteTransition(label = "bench")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "phase")

    Canvas(modifier = modifier.size(width = 220.dp, height = 72.dp)) {
        val path = Path()
        val midY = this.size.height / 2f
        val amp = this.size.height * 0.34f
        val steps = 70
        for (i in 0..steps) {
            val frac = i / steps.toFloat()
            val x = frac * this.size.width
            val envelope = sin(frac * PI).toFloat()
            val y = midY + sin(frac * 18f - phase) * amp * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.2f), primary, secondary, primary.copy(alpha = 0.2f))),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawCheckmarkBadge(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = center)
    val path = Path().apply {
        moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.1f, center.y + radius * 0.36f)
        lineTo(center.x + radius * 0.45f, center.y - radius * 0.32f)
    }
    drawPath(path, Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
