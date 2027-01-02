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
import androidx.compose.ui.graphics.PathEffect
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
import kotlin.math.cos
import kotlin.math.sin

// Signature squishy Ditto-inspired pastel-lavender & morphing colors
val MorphBlobPink = Color(0xFFD99BFF)
val MorphBlobLilac = Color(0xFFB57BEE)
val MorphBlobCheek = Color(0xFFFF7EB6)
val MorphFaceDark = Color(0xFF1A1026)

/**
 * Shared Flipper-Zero-inspired mini scene drawing helper:
 * Draws an expressive, squishy Ditto-like morphing blob mascot with wavy limbs,
 * tiny dot eyes, rosy cheeks, cute curved smile, and optional accessories (glasses, shield, card morph).
 */
fun DrawScope.drawMorphMascot(
    center: Offset,
    radius: Float,
    wobble: Float,
    bodyColor: Color = MorphBlobPink,
    outlineColor: Color = MorphBlobLilac,
    happy: Boolean = true,
    determined: Boolean = false,
    wideEyes: Boolean = false,
    wearingGlasses: Boolean = false,
    morphIntoCardFraction: Float = 0f,
    eyeLookOffset: Offset = Offset.Zero,
    sleepy: Boolean = false,
    dizzy: Boolean = false
) {
    val squashX = 1f + wobble * 0.08f
    val squashY = 1f - wobble * 0.07f
    val rx = radius * squashX
    val ry = radius * 0.84f * squashY

    if (morphIntoCardFraction > 0.65f) {
        // Morphed directly into a cute NFC smart card with the blob's signature face!
        val cardW = rx * 2.15f
        val cardH = ry * 1.65f
        val left = center.x - cardW / 2f
        val top = center.y - cardH / 2f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(bodyColor, outlineColor)),
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(12.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.35f),
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(12.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )
        // Mini golden EMV chip on top-left corner of the morphed blob-card
        drawRoundRect(
            color = PulseAmber,
            topLeft = Offset(left + cardW * 0.10f, top + cardH * 0.18f),
            size = Size(cardW * 0.18f, cardH * 0.22f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
    } else {
        // Iconic squishy blob silhouette with bumpy arms, crown bumps, and soft wavy base
        val blob = Path().apply {
            moveTo(center.x - rx * 0.88f, center.y + ry * 0.62f)
            // Left stubby arm bump
            cubicTo(
                center.x - rx * 1.22f, center.y + ry * 0.18f,
                center.x - rx * 1.08f, center.y - ry * 0.32f,
                center.x - rx * 0.68f, center.y - ry * 0.44f
            )
            // Left crown bump -> top dip -> right crown bump
            cubicTo(
                center.x - rx * 0.56f, center.y - ry * 1.08f,
                center.x - rx * 0.12f, center.y - ry * 1.06f,
                center.x, center.y - ry * 0.86f
            )
            cubicTo(
                center.x + rx * 0.16f, center.y - ry * 1.08f,
                center.x + rx * 0.60f, center.y - ry * 1.04f,
                center.x + rx * 0.68f, center.y - ry * 0.42f
            )
            // Right stubby arm bump
            cubicTo(
                center.x + rx * 1.12f, center.y - ry * 0.30f,
                center.x + rx * 1.22f, center.y + ry * 0.22f,
                center.x + rx * 0.86f, center.y + ry * 0.64f
            )
            // Wavy squishy bottom
            cubicTo(
                center.x + rx * 0.46f, center.y + ry * 0.92f,
                center.x + rx * 0.16f, center.y + ry * 0.72f,
                center.x, center.y + ry * 0.82f
            )
            cubicTo(
                center.x - rx * 0.20f, center.y + ry * 0.92f,
                center.x - rx * 0.56f, center.y + ry * 0.88f,
                center.x - rx * 0.88f, center.y + ry * 0.62f
            )
            close()
        }

        // Soft glossy jelly fill
        drawPath(
            path = blob,
            brush = Brush.verticalGradient(
                colors = listOf(bodyColor, outlineColor),
                startY = center.y - ry,
                endY = center.y + ry
            )
        )
        drawPath(
            path = blob,
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )
        // Little jelly shine highlight on top-left bump
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = radius * 0.14f,
            center = Offset(center.x - rx * 0.36f, center.y - ry * 0.52f)
        )
    }

    // Signature Ditto-style eyes (or wide surprised eyes!)
    val eyeY = center.y - ry * (if (wideEyes) 0.14f else 0.10f) + eyeLookOffset.y
    val eyeSpread = rx * 0.34f
    val eyeR = (radius * 0.085f).coerceAtLeast(2.2.dp.toPx())
    val leftEye = Offset(center.x - eyeSpread + eyeLookOffset.x, eyeY)
    val rightEye = Offset(center.x + eyeSpread + eyeLookOffset.x, eyeY)

    if (sleepy) {
        val w = eyeR * 1.6f
        listOf(leftEye, rightEye).forEach { eye ->
            val lid = Path().apply {
                moveTo(eye.x - w, eye.y)
                quadraticTo(eye.x, eye.y + w * 0.75f, eye.x + w, eye.y)
            }
            drawPath(lid, MorphFaceDark, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    } else if (dizzy) {
        val r = eyeR * 1.45f
        listOf(leftEye, rightEye).forEach { eye ->
            drawLine(MorphFaceDark, eye + Offset(-r, -r), eye + Offset(r, r), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
            drawLine(MorphFaceDark, eye + Offset(r, -r), eye + Offset(-r, r), strokeWidth = 2.1.dp.toPx(), cap = StrokeCap.Round)
        }
    } else if (wideEyes) {
        val wideR = eyeR * 2.35f
        val pupilR = eyeR * 1.15f
        val shineR = eyeR * 0.45f
        listOf(leftEye, rightEye).forEach { eye ->
            // Big surprised white sclera + crisp dark ring
            drawCircle(Color.White, radius = wideR, center = eye)
            drawCircle(MorphFaceDark, radius = wideR, center = eye, style = Stroke(2.dp.toPx()))
            // Alert dark pupil + sparkle highlight
            drawCircle(MorphFaceDark, radius = pupilR, center = eye)
            drawCircle(Color.White, radius = shineR, center = eye + Offset(-pupilR * 0.38f, -pupilR * 0.38f))
        }
        // Raised surprised eyebrows
        val browY = eyeY - wideR - 3.dp.toPx()
        val leftBrow = Path().apply {
            moveTo(leftEye.x - wideR * 0.75f, browY + 2.dp.toPx())
            quadraticTo(leftEye.x, browY - 3.5.dp.toPx(), leftEye.x + wideR * 0.75f, browY + 1.dp.toPx())
        }
        val rightBrow = Path().apply {
            moveTo(rightEye.x - wideR * 0.75f, browY + 1.dp.toPx())
            quadraticTo(rightEye.x, browY - 3.5.dp.toPx(), rightEye.x + wideR * 0.75f, browY + 2.dp.toPx())
        }
        drawPath(leftBrow, MorphFaceDark, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(rightBrow, MorphFaceDark, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    } else {
        drawCircle(MorphFaceDark, radius = eyeR, center = leftEye)
        drawCircle(MorphFaceDark, radius = eyeR, center = rightEye)
    }

    if (determined && !wideEyes && !sleepy && !dizzy) {
        drawLine(MorphFaceDark, leftEye + Offset(-eyeR, -eyeR * 1.4f), leftEye + Offset(eyeR * 1.2f, -eyeR * 0.6f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(MorphFaceDark, rightEye + Offset(eyeR, -eyeR * 1.4f), rightEye + Offset(-eyeR * 1.2f, -eyeR * 0.6f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }

    if (wearingGlasses) {
        val gR = eyeR * 2.5f
        drawCircle(PulseTeal, radius = gR, center = leftEye, style = Stroke(2.dp.toPx()))
        drawCircle(PulseTeal, radius = gR, center = rightEye, style = Stroke(2.dp.toPx()))
        drawLine(PulseTeal, leftEye + Offset(gR, 0f), rightEye - Offset(gR, 0f), strokeWidth = 2.dp.toPx())
    }

    // Rosy cheeks
    drawCircle(MorphBlobCheek.copy(alpha = 0.48f), radius = eyeR * 1.45f, center = Offset(leftEye.x - eyeR * 1.6f, eyeY + eyeR * (if (wideEyes) 2.5f else 1.7f)))
    drawCircle(MorphBlobCheek.copy(alpha = 0.48f), radius = eyeR * 1.45f, center = Offset(rightEye.x + eyeR * 1.6f, eyeY + eyeR * (if (wideEyes) 2.5f else 1.7f)))

    if (wideEyes || sleepy) {
        // Cute surprised "O" mouth (or tiny relaxed snoozing oval)
        val mouthCenter = Offset(center.x + eyeLookOffset.x * 0.5f, eyeY + ry * (if (sleepy) 0.34f else 0.40f))
        val mw = rx * (if (sleepy) 0.14f else 0.22f)
        val mh = ry * (if (sleepy) 0.16f else 0.26f)
        drawOval(
            color = MorphFaceDark,
            topLeft = Offset(mouthCenter.x - mw / 2f, mouthCenter.y - mh / 2f),
            size = Size(mw, mh)
        )
        if (!sleepy) {
            drawOval(
                color = MorphBlobCheek.copy(alpha = 0.85f),
                topLeft = Offset(mouthCenter.x - mw * 0.30f, mouthCenter.y + mh * 0.04f),
                size = Size(mw * 0.60f, mh * 0.36f)
            )
        }
    } else if (dizzy) {
        // Cute wavy confused mouth
        val sy = eyeY + ry * 0.30f
        val sw = rx * 0.36f
        val wavy = Path().apply {
            moveTo(center.x - sw, sy)
            quadraticTo(center.x - sw * 0.5f, sy - ry * 0.10f, center.x, sy)
            quadraticTo(center.x + sw * 0.5f, sy + ry * 0.10f, center.x + sw, sy)
        }
        drawPath(wavy, MorphFaceDark, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
    } else {
        // Wide friendly smile
        val smilePath = Path().apply {
            val sy = eyeY + ry * 0.24f
            val sw = rx * 0.44f
            moveTo(center.x - sw + eyeLookOffset.x * 0.6f, sy)
            quadraticTo(
                center.x + eyeLookOffset.x * 0.6f,
                sy + (if (happy) ry * 0.24f else ry * 0.06f),
                center.x + sw + eyeLookOffset.x * 0.6f,
                sy
            )
        }
        drawPath(
            path = smilePath,
            color = MorphFaceDark,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * 1. SCAN / READ ANIMATION (Flipper-style Ditto scene)
 * Cute morphing blob curiously scanning an NFC tag with pulsing RF waves, then cheering on success!
 */
@Composable
fun NfcScanAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    isSuccess: Boolean = false
) {
    val primary = if (isSuccess) PulseEmerald else MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "scanMorph")
    val wave1 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "w1")
    val wave2 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, delayMillis = 900, easing = LinearEasing)), label = "w2")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.54f

        // RF waves pulsing between mascot and NFC tag
        listOf(wave1, wave2).forEach { p ->
            drawCircle(
                color = primary.copy(alpha = (1f - p) * 0.5f),
                radius = h * (0.14f + 0.36f * p),
                center = Offset(w * 0.50f, cy),
                style = Stroke(2.6.dp.toPx())
            )
        }

        // Cute NFC Tag Card floating on the right
        val tagW = w * 0.30f
        val tagH = h * 0.24f
        val tagX = w * 0.62f
        val tagY = cy - tagH * 0.45f + wobble * 3.dp.toPx()
        drawRoundRect(surfaceVariant, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(9.dp.toPx()))
        drawRoundRect(primary, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(9.dp.toPx()), style = Stroke(2.2.dp.toPx()))
        drawCircle(PulseSky, radius = tagH * 0.18f, center = Offset(tagX + tagW * 0.68f, tagY + tagH * 0.5f), style = Stroke(2.dp.toPx()))

        // Ditto-like mascot on the left leaning curiously toward the tag
        val mascotCenter = Offset(w * 0.33f, cy - bounce * 5.dp.toPx())
        drawMorphMascot(
            center = mascotCenter,
            radius = h * 0.23f,
            wobble = wobble,
            bodyColor = if (isSuccess) PulseTeal else MorphBlobPink,
            outlineColor = if (isSuccess) PulseEmerald else MorphBlobLilac,
            happy = true,
            eyeLookOffset = Offset(3.dp.toPx(), 0f)
        )

        if (isSuccess) {
            drawCheckmarkBadge(Offset(w * 0.78f, h * 0.26f), 15.dp.toPx(), PulseEmerald)
        }
    }
}

/**
 * 2. WRITE ANIMATION (Flipper-style Ditto scene)
 * Mascot beaming glowing data packets into an NFC tag until its memory fills up.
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

    val inf = rememberInfiniteTransition(label = "writeMorph")
    val packet by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1250, easing = LinearEasing)), label = "pkt")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
    val fillLevel by inf.animateFloat(0.15f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "fill")

    Canvas(modifier = modifier.size(width = size * 1.35f, height = size * 0.85f)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.54f

        // Left: Cute mascot beaming data
        drawMorphMascot(
            center = Offset(w * 0.22f, cy),
            radius = h * 0.28f,
            wobble = wobble,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac,
            eyeLookOffset = Offset(3.dp.toPx(), -1.dp.toPx())
        )

        // Right: Tag with filling memory bars
        val tagW = w * 0.28f
        val tagH = h * 0.44f
        val tagLeft = w * 0.66f
        val tagTop = cy - tagH / 2f
        drawRoundRect(surfaceVariant, Offset(tagLeft, tagTop), Size(tagW, tagH), CornerRadius(10.dp.toPx()))
        drawRoundRect(primary, Offset(tagLeft, tagTop), Size(tagW, tagH), CornerRadius(10.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        for (i in 0..2) {
            val barY = tagTop + tagH * (0.26f + i * 0.24f)
            val maxBarW = tagW * 0.68f
            val threshold = (i + 1) / 3f
            val frac = ((fillLevel - i * 0.33f) / 0.33f).coerceIn(0f, 1f)
            drawLine(onSurface.copy(alpha = 0.14f), Offset(tagLeft + tagW * 0.16f, barY), Offset(tagLeft + tagW * 0.16f + maxBarW, barY), 4.dp.toPx(), StrokeCap.Round)
            if (frac > 0f) {
                drawLine(if (fillLevel >= threshold) PulseEmerald else primary, Offset(tagLeft + tagW * 0.16f, barY), Offset(tagLeft + tagW * 0.16f + maxBarW * frac, barY), 4.dp.toPx(), StrokeCap.Round)
            }
        }

        // Flying glowing data packets along an arc
        val startX = w * 0.36f
        val endX = tagLeft - 6.dp.toPx()
        for (dot in 0..2) {
            val p = (packet + dot * 0.33f) % 1f
            val x = startX + (endX - startX) * p
            val arcY = cy - sin(p * PI).toFloat() * (h * 0.20f)
            drawCircle(if (dot % 2 == 0) primary else secondary, (4.5f + sin(p * PI).toFloat() * 1.8f).dp.toPx(), Offset(x, arcY))
        }
    }
}

/**
 * 3. CLONE / COPY ANIMATION (Pure Ditto Magic!)
 * Mascot absorbs Tag A on the left, morphs to match its color in the center, and copies to Tag B on the right!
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

    val inf = rememberInfiniteTransition(label = "cloneMorph")
    val flow by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "flow")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = size * 1.45f, height = size * 0.68f)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.52f
        val boxW = w * 0.20f
        val boxH = h * 0.44f

        // Source Tag (Left)
        val leftX = w * 0.05f
        val srcColor = if (!isWritingTargetPhase) primary else PulseEmerald
        drawRoundRect(surfaceVariant, Offset(leftX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()))
        drawRoundRect(srcColor, Offset(leftX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // Center Ditto Mascot morphing into the copied tag's color!
        drawMorphMascot(
            center = Offset(w * 0.50f, cy),
            radius = h * 0.30f,
            wobble = wobble,
            bodyColor = if (isWritingTargetPhase) PulseTeal else MorphBlobPink,
            outlineColor = if (isWritingTargetPhase) PulseSky else MorphBlobLilac,
            eyeLookOffset = Offset(if (isWritingTargetPhase) 3.dp.toPx() else -3.dp.toPx(), 0f)
        )

        // Target Tag (Right)
        val rightX = w * 0.75f
        val dstColor = if (isWritingTargetPhase) secondary else onSurface.copy(alpha = 0.3f)
        drawRoundRect(surfaceVariant, Offset(rightX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()))
        drawRoundRect(dstColor, Offset(rightX, cy - boxH / 2), Size(boxW, boxH), CornerRadius(9.dp.toPx()), style = Stroke(2.2.dp.toPx()))

        // Data beam
        val beamStart = if (!isWritingTargetPhase) leftX + boxW + 4.dp.toPx() else w * 0.62f
        val beamEnd = if (!isWritingTargetPhase) w * 0.38f else rightX - 4.dp.toPx()
        val beamColor = if (!isWritingTargetPhase) primary else secondary
        drawLine(beamColor.copy(alpha = 0.25f), Offset(beamStart, cy), Offset(beamEnd, cy), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(beamColor, 5.dp.toPx(), Offset(beamStart + (beamEnd - beamStart) * flow, cy))
    }
}

/**
 * 4. ERASE / FORMAT ANIMATION (Flipper-style Ditto scene)
 * Mascot gliding across a tag's memory grid, sweeping blocks clean like an eraser on a whiteboard!
 */
@Composable
fun NfcEraseAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 155.dp
) {
    val accent = PulseAmber
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "eraseMorph")
    val sweep by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing)), label = "sweep")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val rectW = w - pad * 2
        val rectH = h * 0.44f
        val topY = h * 0.46f

        drawRoundRect(surfaceVariant, Offset(pad, topY), Size(rectW, rectH), CornerRadius(12.dp.toPx()))
        drawRoundRect(accent.copy(alpha = 0.8f), Offset(pad, topY), Size(rectW, rectH), CornerRadius(12.dp.toPx()), style = Stroke(2.dp.toPx()))

        val cols = 4
        val rows = 2
        val cellW = (rectW - 20.dp.toPx()) / cols
        val cellH = (rectH - 18.dp.toPx()) / rows
        val sweepX = pad + rectW * sweep

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = pad + 10.dp.toPx() + c * cellW + 3.dp.toPx()
                val y = topY + 9.dp.toPx() + r * cellH + 3.dp.toPx()
                val cleaned = (x + cellW / 2) < sweepX
                drawRoundRect(
                    color = if (cleaned) onSurface.copy(alpha = 0.08f) else accent.copy(alpha = 0.55f),
                    topLeft = Offset(x, y),
                    size = Size(cellW - 6.dp.toPx(), cellH - 6.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }

        // Cute mascot sweeping above the grid!
        drawMorphMascot(
            center = Offset(sweepX.coerceIn(pad + 18.dp.toPx(), w - pad - 18.dp.toPx()), h * 0.25f),
            radius = h * 0.16f,
            wobble = wobble,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac
        )
        drawLine(accent, Offset(sweepX, topY - 4.dp.toPx()), Offset(sweepX, topY + rectH + 4.dp.toPx()), 2.8.dp.toPx(), StrokeCap.Round)
    }
}

/**
 * 4B. RAW MEMORY WIPE ANIMATION (Physical NTAG/Ultralight chip zeroizer)
 * NFCitto zapping a pinned IC microchip row-by-row from top to bottom, turning amber data
 * pages into clean emerald 0x00 zeroed cells with spark bursts.
 */
@Composable
fun NfcRawMemoryWipeAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 155.dp
) {
    val accent = PulseAmber
    val cleanColor = PulseEmerald
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    val inf = rememberInfiniteTransition(label = "rawWipeMorph")
    val rowSweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "rowSweep"
    )
    val wobble by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wobble"
    )
    val sparkPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing)),
        label = "spark"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Microchip package positioned on the right side
        val chipSize = w * 0.50f
        val chipLeft = w * 0.42f
        val chipTop = (h - chipSize) * 0.52f
        val pinLen = 6.dp.toPx()
        val pinCount = 4

        // Metallic IC pins on all 4 sides
        for (i in 0 until pinCount) {
            val frac = (i + 0.5f) / pinCount
            val px = chipLeft + chipSize * frac
            val py = chipTop + chipSize * frac
            // Top & bottom pins
            drawLine(outlineColor, Offset(px, chipTop - pinLen), Offset(px, chipTop), 2.4.dp.toPx(), StrokeCap.Round)
            drawLine(outlineColor, Offset(px, chipTop + chipSize), Offset(px, chipTop + chipSize + pinLen), 2.4.dp.toPx(), StrokeCap.Round)
            // Left & right pins
            drawLine(outlineColor, Offset(chipLeft - pinLen, py), Offset(chipLeft, py), 2.4.dp.toPx(), StrokeCap.Round)
            drawLine(outlineColor, Offset(chipLeft + chipSize, py), Offset(chipLeft + chipSize + pinLen, py), 2.4.dp.toPx(), StrokeCap.Round)
        }

        // Silicon chip body
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(chipLeft, chipTop),
            size = Size(chipSize, chipSize),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.85f),
            topLeft = Offset(chipLeft, chipTop),
            size = Size(chipSize, chipSize),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )

        // 4x4 memory page matrix inside the chip (swept vertically top -> bottom)
        val rows = 4
        val cols = 4
        val innerPad = 8.dp.toPx()
        val gridSize = chipSize - innerPad * 2
        val cellStep = gridSize / cols
        val cellGap = 3.dp.toPx()
        val beamY = chipTop + innerPad + gridSize * rowSweep

        for (r in 0 until rows) {
            val rowTop = chipTop + innerPad + r * cellStep + cellGap / 2f
            val rowCenterY = rowTop + (cellStep - cellGap) / 2f
            val isZeroed = rowCenterY < beamY - 2.dp.toPx()
            val isActiveRow = kotlin.math.abs(rowCenterY - beamY) <= cellStep * 0.55f

            for (c in 0 until cols) {
                val cellLeft = chipLeft + innerPad + c * cellStep + cellGap / 2f
                val cellSide = cellStep - cellGap
                val cellColor = when {
                    isActiveRow -> PulseCoral.copy(alpha = 0.85f)
                    isZeroed -> cleanColor.copy(alpha = 0.22f)
                    else -> accent.copy(alpha = 0.60f)
                }
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(cellLeft, rowTop),
                    size = Size(cellSide, cellSide),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                if (isZeroed) {
                    // Hollow ring representing 0x00 zeroed byte
                    drawCircle(
                        color = cleanColor.copy(alpha = 0.85f),
                        radius = cellSide * 0.24f,
                        center = Offset(cellLeft + cellSide / 2f, rowTop + cellSide / 2f),
                        style = Stroke(1.3.dp.toPx())
                    )
                } else if (!isActiveRow) {
                    // Solid tiny data dot representing non-zero hex byte
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = cellSide * 0.16f,
                        center = Offset(cellLeft + cellSide / 2f, rowTop + cellSide / 2f)
                    )
                }
            }
        }

        // Focused mascot on the left firing the zeroizer laser beam into the active page row
        val mascotCenter = Offset(w * 0.20f, (chipTop + chipSize * 0.5f) + wobble * 3.dp.toPx())
        val beamOrigin = Offset(mascotCenter.x + h * 0.13f, mascotCenter.y - 2.dp.toPx())
        val beamTarget = Offset(chipLeft + 3.dp.toPx(), beamY)

        // Laser ray from NFCitto to the chip's active page row
        drawLine(
            color = accent.copy(alpha = 0.30f),
            start = beamOrigin,
            end = beamTarget,
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent,
            start = beamOrigin,
            end = beamTarget,
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Horizontal zeroing scan beam across the microchip row
        drawLine(
            color = accent.copy(alpha = 0.32f),
            start = Offset(chipLeft - 2.dp.toPx(), beamY),
            end = Offset(chipLeft + chipSize + 2.dp.toPx(), beamY),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.92f),
            start = Offset(chipLeft + 2.dp.toPx(), beamY),
            end = Offset(chipLeft + chipSize - 2.dp.toPx(), beamY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Tiny spark particles bursting off the right side of the active row
        val sparkBaseX = chipLeft + chipSize + 3.dp.toPx()
        for (s in 0..2) {
            val angle = (-35f + s * 35f) * (PI / 180.0)
            val dist = (4.dp.toPx() + 9.dp.toPx() * ((sparkPhase + s * 0.33f) % 1f))
            val alpha = 1f - ((sparkPhase + s * 0.33f) % 1f)
            drawCircle(
                color = accent.copy(alpha = alpha * 0.9f),
                radius = 1.9.dp.toPx(),
                center = Offset(
                    sparkBaseX + (cos(angle) * dist).toFloat(),
                    beamY + (sin(angle) * dist).toFloat()
                )
            )
        }

        drawMorphMascot(
            center = mascotCenter,
            radius = h * 0.16f,
            wobble = wobble * 0.8f,
            happy = false,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac,
            eyeLookOffset = Offset(2.5.dp.toPx(), ((beamY - mascotCenter.y) / h) * 3.dp.toPx())
        )
    }
}

/**
 * 5. LOCK / PASSWORD SECURITY ANIMATION (Flipper-style Ditto guardian!)
 * Determined Ditto mascot guarding a pulsing padlock shield.
 */
@Composable
fun NfcLockAnimation(
    isDangerPermanent: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 155.dp
) {
    val accent = if (isDangerPermanent) PulseCoral else PulseAmber
    val inf = rememberInfiniteTransition(label = "lockMorph")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing)), label = "pulse")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        // Protective halo ring
        drawCircle(accent.copy(alpha = (1f - pulse) * 0.45f), this.size.minDimension * (0.28f + 0.20f * pulse), Offset(cx, cy), style = Stroke(3.dp.toPx()))

        // Padlock shackle on top of mascot's head (morphed into a guardian lock!)
        val shackleW = this.size.width * 0.28f
        val shackleH = this.size.height * 0.20f
        drawArc(
            color = accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - shackleW / 2f, cy - this.size.height * 0.34f),
            size = Size(shackleW, shackleH * 1.4f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        )

        drawMorphMascot(
            center = Offset(cx, cy + 8.dp.toPx()),
            radius = this.size.minDimension * 0.24f,
            wobble = wobble * 0.5f,
            bodyColor = if (isDangerPermanent) Color(0xFFFF8A8A) else Color(0xFFFFCE73),
            outlineColor = accent,
            happy = !isDangerPermanent,
            determined = true
        )
    }
}

/**
 * 6. HCE CARD EMULATION BROADCAST ANIMATION
 * - Standby (isActive = false): Curious NFCitto eyeing a floating holographic smart-card blueprint
 *   with marching dashed outline, morph sparkles, EMV chip preview, and a standby pause badge.
 * - Active (isActive = true): NFCitto literally morphs into a glowing contactless smart card
 *   radiating animated RF waves!
 */
@Composable
fun NfcHceBroadcastAnimation(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 165.dp
) {
    val activeColor = if (isActive) PulseTeal else PulseSky
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outline
    val inf = rememberInfiniteTransition(label = "hceMorph")
    val wave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "wave")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
    val hover by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hover")

    Canvas(modifier = modifier.size(width = size * 1.35f, height = size * 0.85f)) {
        val w = this.size.width
        val h = this.size.height
        val cy = h * 0.50f

        if (isActive) {
            val cx = w * 0.36f
            val floatY = hover * 3.dp.toPx()

            // Soft ground shadow under morphed floating card
            drawOval(
                color = PulseTeal.copy(alpha = 0.18f),
                topLeft = Offset(cx - h * 0.34f, cy + h * 0.31f),
                size = Size(h * 0.68f, h * 0.12f)
            )

            // Radiating RF arcs to the right
            for (i in 0..2) {
                val p = (wave + i * 0.33f) % 1f
                drawArc(
                    color = activeColor.copy(alpha = (1f - p) * 0.78f),
                    startAngle = -52f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = Offset(cx + 12.dp.toPx() - h * (0.20f + 0.38f * p), cy + floatY - h * (0.20f + 0.38f * p)),
                    size = Size(h * (0.40f + 0.76f * p), h * (0.40f + 0.76f * p)),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Sparkle particles riding the active RF signal
            for (s in 0..1) {
                val sp = (wave + s * 0.5f) % 1f
                val sx = cx + h * (0.38f + 0.42f * sp)
                val sy = cy + floatY + (if (s == 0) -1f else 1f) * h * 0.16f * sin(sp * PI.toFloat())
                drawCircle(
                    color = (if (s == 0) PulseEmerald else PulseSky).copy(alpha = (1f - sp) * 0.85f),
                    radius = (3.2f - 1.4f * sp).dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            // NFCitto morphed into a glowing virtual smart card!
            drawMorphMascot(
                center = Offset(cx, cy + floatY),
                radius = h * 0.30f,
                wobble = wobble,
                bodyColor = PulseTeal,
                outlineColor = PulseSky,
                morphIntoCardFraction = 1f
            )
        } else {
            // Standby scene: vibrant NFCitto on left eyeing a floating holographic card blueprint on right
            val mascotX = w * 0.25f
            val mascotY = cy + hover * 2.5.dp.toPx()
            val mascotR = h * 0.27f

            // Ground shadow under NFCitto
            drawOval(
                color = MorphBlobLilac.copy(alpha = 0.20f),
                topLeft = Offset(mascotX - mascotR * 0.85f, cy + mascotR * 0.92f),
                size = Size(mascotR * 1.7f, mascotR * 0.34f)
            )

            // NFCitto looking curiously toward the smart-card mold on the right
            val lookX = (2.6f + 0.8f * wobble).dp.toPx()
            drawMorphMascot(
                center = Offset(mascotX, mascotY),
                radius = mascotR,
                wobble = wobble * 0.75f,
                bodyColor = MorphBlobPink,
                outlineColor = MorphBlobLilac,
                happy = true,
                eyeLookOffset = Offset(lookX, -0.8.dp.toPx()),
                morphIntoCardFraction = 0f
            )

            // Animated morph dots / chevrons hinting "ready to morph into card"
            val dotsStartX = w * 0.43f
            val dotsEndX = w * 0.54f
            for (d in 0..2) {
                val frac = d / 2f
                val pulse = ((wave * 3f - d + 3f) % 3f)
                val alpha = (1f - (pulse / 2.2f).coerceIn(0f, 1f)) * 0.85f + 0.15f
                val dotX = dotsStartX + (dotsEndX - dotsStartX) * frac
                val dotY = cy - sin((wave + frac) * 2f * PI.toFloat()) * 2.5.dp.toPx()
                drawCircle(
                    color = if (d == 1) MorphBlobPink.copy(alpha = alpha) else PulseSky.copy(alpha = alpha),
                    radius = (2.1f + 1.1f * alpha).dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }

            // Floating holographic smart-card blueprint on the right
            val cardW = h * 0.64f
            val cardH = h * 0.44f
            val cardCx = w * 0.75f
            val cardCy = cy - hover * 3.dp.toPx()
            val cardLeft = cardCx - cardW / 2f
            val cardTop = cardCy - cardH / 2f
            val cornerR = CornerRadius(10.dp.toPx())

            // Shadow under card blueprint
            drawOval(
                color = PulseSky.copy(alpha = 0.14f),
                topLeft = Offset(cardCx - cardW * 0.42f, cy + cardH * 0.62f),
                size = Size(cardW * 0.84f, h * 0.10f)
            )

            // Translucent holographic fill
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        PulseSky.copy(alpha = 0.14f),
                        MorphBlobPink.copy(alpha = 0.12f)
                    ),
                    start = Offset(cardLeft, cardTop),
                    end = Offset(cardLeft + cardW, cardTop + cardH)
                ),
                topLeft = Offset(cardLeft, cardTop),
                size = Size(cardW, cardH),
                cornerRadius = cornerR
            )

            // Marching-ants dashed blueprint border
            drawRoundRect(
                color = PulseSky.copy(alpha = 0.78f),
                topLeft = Offset(cardLeft, cardTop),
                size = Size(cardW, cardH),
                cornerRadius = cornerR,
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(8.dp.toPx(), 5.dp.toPx()),
                        phase = -wave * 13.dp.toPx()
                    )
                )
            )

            // Golden EMV chip preview (top-left of blueprint card)
            val chipW = cardW * 0.20f
            val chipH = cardH * 0.26f
            val chipX = cardLeft + cardW * 0.12f
            val chipY = cardTop + cardH * 0.22f
            drawRoundRect(
                color = PulseAmber.copy(alpha = 0.30f + 0.18f * (0.5f + 0.5f * hover)),
                topLeft = Offset(chipX, chipY),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = PulseAmber.copy(alpha = 0.85f),
                topLeft = Offset(chipX, chipY),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(1.4.dp.toPx())
            )

            // Two subtle placeholder data lines along bottom-left of blueprint card
            val lineY1 = cardTop + cardH * 0.68f
            val lineY2 = cardTop + cardH * 0.81f
            drawLine(
                color = outlineColor.copy(alpha = 0.42f),
                start = Offset(chipX, lineY1),
                end = Offset(cardLeft + cardW * 0.62f, lineY1),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = outlineColor.copy(alpha = 0.28f),
                start = Offset(chipX, lineY2),
                end = Offset(cardLeft + cardW * 0.44f, lineY2),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Subtle breathing standby contactless icon on right side of blueprint card
            val rfCx = cardLeft + cardW * 0.72f
            val rfCy = cardTop + cardH * 0.56f
            val rfAlpha = 0.32f + 0.25f * (0.5f + 0.5f * sin(wave * 2f * PI.toFloat()))
            for (arcIdx in 0..1) {
                val r = (5.5f + arcIdx * 4.5f).dp.toPx()
                drawArc(
                    color = PulseSky.copy(alpha = rfAlpha),
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(rfCx - r, rfCy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Crisp Pause / Standby badge on top-right corner of the card blueprint
            val badgeR = 8.5.dp.toPx()
            val badgeCenter = Offset(cardLeft + cardW - 4.dp.toPx(), cardTop + 4.dp.toPx())
            drawCircle(color = surfaceLow, radius = badgeR + 1.5.dp.toPx(), center = badgeCenter)
            drawCircle(color = PulseAmber.copy(alpha = 0.22f), radius = badgeR, center = badgeCenter)
            drawCircle(color = PulseAmber, radius = badgeR, center = badgeCenter, style = Stroke(1.6.dp.toPx()))
            val barHalfH = 3.2.dp.toPx()
            val barOffsetX = 2.1.dp.toPx()
            drawLine(
                color = PulseAmber,
                start = Offset(badgeCenter.x - barOffsetX, badgeCenter.y - barHalfH),
                end = Offset(badgeCenter.x - barOffsetX, badgeCenter.y + barHalfH),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = PulseAmber,
                start = Offset(badgeCenter.x + barOffsetX, badgeCenter.y - barHalfH),
                end = Offset(badgeCenter.x + barOffsetX, badgeCenter.y + barHalfH),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 7. AUTOMATION / TASKS PIPELINE ANIMATION (Mascot sparking a chain of actions!)
 */
@Composable
fun NfcAutomationAnimation(
    modifier: Modifier = Modifier,
    activeStep: Int = -1
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    val inf = rememberInfiniteTransition(label = "autoMorph")
    val pulse by inf.animateFloat(0f, 3f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "step")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 240.dp, height = 74.dp)) {
        val cy = this.size.height / 2f
        val xs = listOf(this.size.width * 0.16f, this.size.width * 0.42f, this.size.width * 0.66f, this.size.width * 0.88f)
        val highlighted = if (activeStep >= 0) activeStep.coerceIn(0, 3) else pulse.toInt().coerceIn(0, 3)

        for (i in 0..2) {
            drawLine(
                color = if (i < highlighted) primary else outline.copy(alpha = 0.38f),
                start = Offset(xs[i], cy),
                end = Offset(xs[i + 1], cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // First node is our Ditto mascot triggering the domino chain!
        drawMorphMascot(
            center = Offset(xs[0], cy),
            radius = 19.dp.toPx(),
            wobble = wobble,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac
        )

        for (idx in 1..3) {
            val isLit = idx <= highlighted
            val nodeColor = when {
                isLit && idx == 3 -> PulseEmerald
                isLit -> secondary
                else -> outline.copy(alpha = 0.35f)
            }
            if (idx == highlighted) {
                drawCircle(nodeColor.copy(alpha = 0.28f), radius = 17.dp.toPx(), center = Offset(xs[idx], cy))
            }
            drawCircle(nodeColor, radius = 10.dp.toPx(), center = Offset(xs[idx], cy))
        }
    }
}

/**
 * 8. APDU / RAW HEX PACKET EXCHANGE ANIMATION (Hacker-glasses Ditto trading APDUs with a Smart Card!)
 */
@Composable
fun NfcApduStreamAnimation(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val amber = PulseAmber
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

    val inf = rememberInfiniteTransition(label = "apduMorph")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "t")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 230.dp, height = 84.dp)) {
        val w = this.size.width
        val h = this.size.height

        // Left: Hacker-glasses Ditto sending C-APDU
        drawMorphMascot(
            center = Offset(34.dp.toPx(), h * 0.52f),
            radius = 22.dp.toPx(),
            wobble = wobble,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac,
            wearingGlasses = true,
            eyeLookOffset = Offset(2.dp.toPx(), 0f)
        )

        // Right: Gold Smart Card Chip
        drawRoundRect(surfaceVariant, Offset(w - 50.dp.toPx(), h * 0.22f), Size(42.dp.toPx(), h * 0.56f), CornerRadius(8.dp.toPx()))
        drawRoundRect(amber, Offset(w - 50.dp.toPx(), h * 0.22f), Size(42.dp.toPx(), h * 0.56f), CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))

        val x1 = 62.dp.toPx()
        val x2 = w - 56.dp.toPx()
        drawLine(primary.copy(alpha = 0.28f), Offset(x1, h * 0.36f), Offset(x2, h * 0.36f), 2.5.dp.toPx())
        drawCircle(primary, 4.5.dp.toPx(), Offset(x1 + (x2 - x1) * t, h * 0.36f))

        drawLine(amber.copy(alpha = 0.28f), Offset(x1, h * 0.64f), Offset(x2, h * 0.64f), 2.5.dp.toPx())
        drawCircle(amber, 4.5.dp.toPx(), Offset(x2 - (x2 - x1) * t, h * 0.64f))
    }
}

/**
 * 9. RF SIGNAL BENCHMARK WAVE ANIMATION (Ditto joyfully surfing the live RF sine wave!)
 */
@Composable
fun NfcBenchmarkAnimation(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inf = rememberInfiniteTransition(label = "benchMorph")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "phase")

    Canvas(modifier = modifier.size(width = 230.dp, height = 84.dp)) {
        val path = Path()
        val midY = this.size.height * 0.60f
        val amp = this.size.height * 0.24f
        val steps = 70
        for (i in 0..steps) {
            val frac = i / steps.toFloat()
            val x = frac * this.size.width
            val envelope = sin(frac * PI).toFloat()
            val y = midY + sin(frac * 16f - phase) * amp * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.2f), primary, secondary, primary.copy(alpha = 0.2f))),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Ditto surfing right on top of the wave crest!
        val surferY = midY + sin(8f - phase) * amp - 18.dp.toPx()
        drawMorphMascot(
            center = Offset(this.size.width * 0.50f, surferY),
            radius = 16.dp.toPx(),
            wobble = cos(phase) * 0.8f,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac
        )
    }
}

/**
 * 10. HARDWARE DIAGNOSTICS MASCOT (Detective Ditto with glasses inspecting connected hardware!)
 */
@Composable
fun DittoHardwareHeroAnimation(
    externalConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (externalConnected) PulseEmerald else PulseTeal
    val inf = rememberInfiniteTransition(label = "hwMorph")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")
    val ring by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ring")

    Canvas(modifier = modifier.size(width = 180.dp, height = 110.dp)) {
        val cx = this.size.width / 2f
        val cy = this.size.height * 0.54f
        drawCircle(accent.copy(alpha = (1f - ring) * 0.45f), this.size.height * (0.24f + 0.30f * ring), Offset(cx, cy), style = Stroke(2.5.dp.toPx()))
        drawMorphMascot(
            center = Offset(cx, cy),
            radius = 30.dp.toPx(),
            wobble = wobble,
            bodyColor = if (externalConnected) PulseTeal else MorphBlobPink,
            outlineColor = if (externalConnected) PulseEmerald else MorphBlobLilac,
            wearingGlasses = true
        )
    }
}

/**
 * 11. UPDATE STATUS MASCOT:
 * - isUpToDate = true  -> joyful bouncing Ditto mascot with emerald sparkles & happy smile!
 * - isUpToDate = false -> wide-eyed excited Ditto mascot with pulsing amber/cyan alert sparks!
 */
@Composable
fun DittoUpdateStatusAnimation(
    isUpToDate: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "updateMascot")
    val bounce by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (isUpToDate) 850 else 520, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bounce"
    )
    val ring by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "ring"
    )
    val sparklePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "sparkle"
    )

    val accent = if (isUpToDate) PulseEmerald else PulseAmber

    Canvas(modifier = modifier.size(width = 160.dp, height = 104.dp)) {
        val cx = size.width / 2f
        val baseCy = size.height * 0.58f
        val hop = (if (isUpToDate) 7.dp.toPx() else 4.dp.toPx()) * bounce
        val wobble = if (isUpToDate) (bounce - 0.5f) * 1.4f else sin(sparklePhase * 3f) * 0.9f

        // Soft shadow underneath that shrinks when mascot jumps
        drawOval(
            color = accent.copy(alpha = 0.22f * (1f - bounce * 0.35f)),
            topLeft = Offset(cx - 26.dp.toPx(), baseCy + 24.dp.toPx()),
            size = Size(52.dp.toPx(), 10.dp.toPx())
        )

        // Pulsing ring aura behind mascot
        drawCircle(
            color = accent.copy(alpha = (1f - ring) * 0.42f),
            radius = size.height * (0.24f + 0.28f * ring),
            center = Offset(cx, baseCy - hop * 0.4f),
            style = Stroke(2.2.dp.toPx())
        )

        // Floating sparkles (happy stars for UpToDate, or alert "!" sparks for Available)
        if (isUpToDate) {
            val starOffsets = listOf(
                Offset(cx - 46.dp.toPx(), baseCy - 18.dp.toPx() + sin(sparklePhase) * 5.dp.toPx()),
                Offset(cx + 46.dp.toPx(), baseCy - 14.dp.toPx() + cos(sparklePhase) * 5.dp.toPx()),
                Offset(cx + 34.dp.toPx(), baseCy - 34.dp.toPx() - sin(sparklePhase) * 4.dp.toPx())
            )
            starOffsets.forEachIndexed { idx, pos ->
                val r = (if (idx == 2) 4.dp else 5.5.dp).toPx() * (0.75f + 0.25f * sin(sparklePhase + idx))
                val c = if (idx == 1) PulseTeal else PulseEmerald
                drawLine(c, pos + Offset(-r, 0f), pos + Offset(r, 0f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(c, pos + Offset(0f, -r), pos + Offset(0f, r), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        } else {
            // Two excited exclamation marks (!) popping on left and right
            val leftBang = Offset(cx - 46.dp.toPx(), baseCy - 20.dp.toPx() - hop * 0.7f)
            val rightBang = Offset(cx + 46.dp.toPx(), baseCy - 20.dp.toPx() - hop * 0.7f)
            listOf(leftBang to PulseAmber, rightBang to PulseSky).forEach { (pos, col) ->
                drawLine(col, pos + Offset(0f, -10.dp.toPx()), pos + Offset(0f, 1.dp.toPx()), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(col, radius = 2.2.dp.toPx(), center = pos + Offset(0f, 7.dp.toPx()))
            }
        }

        // Expressive Ditto mascot
        drawMorphMascot(
            center = Offset(cx, baseCy - hop),
            radius = 28.dp.toPx(),
            wobble = wobble,
            bodyColor = MorphBlobPink,
            outlineColor = MorphBlobLilac,
            happy = isUpToDate,
            wideEyes = !isUpToDate,
            eyeLookOffset = if (isUpToDate) Offset(0f, -1.dp.toPx() * bounce) else Offset(sin(sparklePhase * 2f) * 1.5.dp.toPx(), -1.5.dp.toPx())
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

/**
 * 12. WRITER STUDIO MASCOT (Gravar empty state)
 * Creative Ditto mascot hovering a glowing stylus beside a blank NFC tag with floating idea sparks.
 */
@Composable
fun DittoWriterCreateAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "writerCreateMascot")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "phase")
    val writeMotion by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "write")

    Canvas(modifier = modifier.size(width = 186.dp, height = 84.dp)) {
        val cy = size.height * 0.56f
        val mascotCenter = Offset(size.width * 0.34f, cy + sin(phase) * 2.5.dp.toPx())
        val tagLeft = size.width * 0.58f
        val tagTop = cy - 22.dp.toPx()
        val tagW = 54.dp.toPx()
        val tagH = 42.dp.toPx()

        // Blank NFC tag card on the right
        drawRoundRect(
            color = PulseTeal.copy(alpha = 0.14f),
            topLeft = Offset(tagLeft, tagTop),
            size = Size(tagW, tagH),
            cornerRadius = CornerRadius(9.dp.toPx())
        )
        drawRoundRect(
            color = PulseTeal.copy(alpha = 0.65f),
            topLeft = Offset(tagLeft, tagTop),
            size = Size(tagW, tagH),
            cornerRadius = CornerRadius(9.dp.toPx()),
            style = Stroke(1.8.dp.toPx())
        )
        // Animated writing lines appearing on the tag
        val line1 = 0.35f + 0.65f * writeMotion
        val line2 = (writeMotion * 1.2f).coerceIn(0f, 1f)
        drawLine(PulseTeal, Offset(tagLeft + 9.dp.toPx(), tagTop + 14.dp.toPx()), Offset(tagLeft + 9.dp.toPx() + 34.dp.toPx() * line1, tagTop + 14.dp.toPx()), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(PulseSky, Offset(tagLeft + 9.dp.toPx(), tagTop + 24.dp.toPx()), Offset(tagLeft + 9.dp.toPx() + 26.dp.toPx() * line2, tagTop + 24.dp.toPx()), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(MorphBlobPink, Offset(tagLeft + 9.dp.toPx(), tagTop + 33.dp.toPx()), Offset(tagLeft + 9.dp.toPx() + 18.dp.toPx() * line2, tagTop + 33.dp.toPx()), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)

        // Glowing floating stylus tip between Ditto and the tag
        val penTip = Offset(tagLeft + 9.dp.toPx() + 24.dp.toPx() * writeMotion, tagTop + 13.dp.toPx() + 10.dp.toPx() * writeMotion)
        val penTail = penTip + Offset(-16.dp.toPx(), -14.dp.toPx())
        drawLine(PulseAmber, penTail, penTip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, radius = 2.dp.toPx(), center = penTip)

        // Floating creative idea sparkles
        listOf(
            Offset(mascotCenter.x - 32.dp.toPx(), cy - 24.dp.toPx() + sin(phase) * 4.dp.toPx()) to PulseTeal,
            Offset(mascotCenter.x + 12.dp.toPx(), cy - 31.dp.toPx() + cos(phase) * 3.dp.toPx()) to PulseAmber,
            Offset(tagLeft + tagW + 8.dp.toPx(), cy - 18.dp.toPx() - sin(phase) * 4.dp.toPx()) to PulseSky
        ).forEach { (pt, col) ->
            drawCircle(col.copy(alpha = 0.85f), radius = 3.dp.toPx(), center = pt)
        }

        drawMorphMascot(
            center = mascotCenter,
            radius = 23.dp.toPx(),
            wobble = sin(phase * 1.5f) * 0.7f,
            happy = true,
            eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 13. CARDPUTER ADV BRIDGE MASCOT (Reactive: IDLE / USB_TX / WIFI_TX / TAG_FOUND)
 * Hacker-glasses NFCitto communicating with a mini CardPuter Adv over USB-C cable, Wi-Fi waves,
 * or celebrating a newly captured UID!
 */
@Composable
fun DittoCardPuterBridgeAnimation(
    mode: String = "IDLE",
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "cardPuterMascot")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "phase")
    val packet by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(if (mode == "IDLE") 1400 else 850, easing = LinearEasing)), label = "packet")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")

    Canvas(modifier = modifier.size(width = 236.dp, height = 100.dp)) {
        val cy = size.height * 0.56f
        val mascotLift = if (mode == "TAG_FOUND") -bounce * 6.dp.toPx() else sin(phase) * 2.5.dp.toPx()
        val mascotCenter = Offset(size.width * 0.21f, cy + mascotLift)
        val cpLeft = size.width * 0.56f
        val cpTop = cy - 26.dp.toPx()
        val cpW = 80.dp.toPx()
        val cpH = 52.dp.toPx()

        val linkStart = Offset(mascotCenter.x + 26.dp.toPx(), cy)
        val linkEnd = Offset(cpLeft - 4.dp.toPx(), cy)

        // Link visualization reacts to transport mode!
        when (mode) {
            "USB_TX" -> {
                // Glowing USB-C cable + fast teal data bursts
                drawLine(PulseTeal.copy(alpha = 0.85f), linkStart, linkEnd, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(
                    color = PulseTeal,
                    topLeft = Offset(linkEnd.x - 5.dp.toPx(), cy - 5.dp.toPx()),
                    size = Size(8.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                for (i in 0..2) {
                    val p = (packet + i * 0.33f) % 1f
                    drawCircle(PulseEmerald, radius = 3.6.dp.toPx(), center = Offset(linkStart.x + (linkEnd.x - linkStart.x) * p, cy - 6.dp.toPx()))
                    drawCircle(PulseSky, radius = 3.0.dp.toPx(), center = Offset(linkEnd.x - (linkEnd.x - linkStart.x) * p, cy + 6.dp.toPx()))
                }
            }
            "WIFI_TX" -> {
                // Wireless Wi-Fi arcs radiating across the bridge
                val midX = (linkStart.x + linkEnd.x) / 2f
                for (i in 0..2) {
                    val p = (packet + i * 0.33f) % 1f
                    val r = (8f + 22f * p).dp.toPx()
                    drawArc(
                        color = PulseSky.copy(alpha = (1f - p) * 0.9f),
                        startAngle = -55f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(linkStart.x - r * 0.4f, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawCircle(PulseSky, radius = 3.5.dp.toPx(), center = Offset(midX, cy))
            }
            "TAG_FOUND" -> {
                // Celebratory emerald connection + floating confetti sparkles
                drawLine(PulseEmerald.copy(alpha = 0.7f), linkStart, linkEnd, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                val confettiColors = listOf(PulseEmerald, PulseAmber, MorphBlobPink, PulseSky)
                confettiColors.forEachIndexed { idx, col ->
                    val angle = phase + idx * (PI.toFloat() / 2f)
                    val cxSpark = (linkStart.x + linkEnd.x) / 2f + cos(angle) * 16.dp.toPx()
                    val cySpark = cy - 16.dp.toPx() + sin(angle) * 10.dp.toPx()
                    drawCircle(col, radius = 3.dp.toPx(), center = Offset(cxSpark, cySpark))
                }
            }
            else -> {
                // Standby gentle bidirectional packets
                drawLine(PulseTeal.copy(alpha = 0.3f), linkStart, linkEnd, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                val txPos = Offset(linkStart.x + (linkEnd.x - linkStart.x) * packet, cy - 6.dp.toPx())
                val rxPos = Offset(linkEnd.x - (linkEnd.x - linkStart.x) * packet, cy + 6.dp.toPx())
                drawCircle(PulseTeal, radius = 3.5.dp.toPx(), center = txPos)
                drawCircle(PulseSky, radius = 3.5.dp.toPx(), center = rxPos)
            }
        }

        // Mini CardPuter Adv body (compact cyber handheld with screen + QWERTY dots)
        val borderColor = when (mode) {
            "TAG_FOUND" -> PulseEmerald
            "USB_TX" -> PulseTeal
            else -> PulseSky.copy(alpha = 0.72f)
        }
        drawRoundRect(
            color = Color(0xFF1F2937),
            topLeft = Offset(cpLeft, cpTop),
            size = Size(cpW, cpH),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(cpLeft, cpTop),
            size = Size(cpW, cpH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )
        // Mini screen on top half of CardPuter
        val screenColor = if (mode == "TAG_FOUND") PulseEmerald.copy(alpha = 0.35f) else PulseTeal.copy(alpha = 0.22f)
        drawRoundRect(
            color = screenColor,
            topLeft = Offset(cpLeft + 7.dp.toPx(), cpTop + 6.dp.toPx()),
            size = Size(cpW - 14.dp.toPx(), 18.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        if (mode == "TAG_FOUND") {
            val check = Path().apply {
                moveTo(cpLeft + cpW * 0.38f, cpTop + 15.dp.toPx())
                lineTo(cpLeft + cpW * 0.47f, cpTop + 20.dp.toPx())
                lineTo(cpLeft + cpW * 0.64f, cpTop + 10.dp.toPx())
            }
            drawPath(check, PulseEmerald, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            drawLine(
                if (mode == "USB_TX") PulseTeal else PulseAmber,
                Offset(cpLeft + 11.dp.toPx(), cpTop + 15.dp.toPx()),
                Offset(cpLeft + 11.dp.toPx() + (cpW - 26.dp.toPx()) * (0.35f + 0.65f * packet), cpTop + 15.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Mini QWERTY keyboard grid dots on lower half
        for (row in 0..2) {
            for (col in 0..6) {
                val kx = cpLeft + 10.dp.toPx() + col * 9.8.dp.toPx()
                val ky = cpTop + 30.dp.toPx() + row * 6.5.dp.toPx()
                val lit = mode == "USB_TX" && ((row * 7 + col) == (packet * 20).toInt() % 21)
                drawCircle(
                    if (lit) PulseTeal else Color.White.copy(alpha = if ((row + col) % 3 == 0) 0.65f else 0.3f),
                    radius = if (lit) 2.2.dp.toPx() else 1.6.dp.toPx(),
                    center = Offset(kx, ky)
                )
            }
        }
        // Pulsing RF wave arc above CardPuter antenna
        val waveAlpha = (1f - packet) * 0.78f
        drawArc(
            color = (if (mode == "TAG_FOUND") PulseEmerald else PulseSky).copy(alpha = waveAlpha),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(cpLeft + cpW - 22.dp.toPx(), cpTop - 14.dp.toPx() - packet * 6.dp.toPx()),
            size = Size(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Hacker-glasses NFCitto
        drawMorphMascot(
            center = mascotCenter,
            radius = 24.dp.toPx(),
            wobble = if (mode == "TAG_FOUND") (bounce - 0.5f) * 1.6f else sin(phase * 1.4f) * 0.7f,
            happy = true,
            determined = mode == "USB_TX" || mode == "WIFI_TX",
            wearingGlasses = true,
            eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 14. NXP ORIGINALITY DETECTIVE MASCOT
 * Detective Ditto with a sweeping magnifying glass inspecting an ECC-signed NXP chip.
 * - isVerifiedOriginal == null  -> inspecting
 * - isVerifiedOriginal == true  -> celebrating verified authentic chip!
 * - isVerifiedOriginal == false -> wide-eyed alert!
 */
@Composable
fun DittoNxpDetectiveAnimation(
    isVerifiedOriginal: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "nxpDetectiveMascot")
    val sweep by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "sweep")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")

    val accent = when (isVerifiedOriginal) {
        true -> PulseEmerald
        false -> PulseAmber
        null -> PulseTeal
    }

    Canvas(modifier = modifier.size(width = 190.dp, height = 92.dp)) {
        val cy = size.height * 0.56f
        val mascotCenter = Offset(size.width * 0.30f, cy - (if (isVerifiedOriginal == true) pulse * 4.dp.toPx() else 0f))
        val chipCenter = Offset(size.width * 0.72f, cy)
        val chipR = 22.dp.toPx()

        // NXP silicon chip with pins
        for (i in -1..1) {
            val offset = i * 10.dp.toPx()
            drawLine(accent.copy(alpha = 0.6f), Offset(chipCenter.x - chipR - 6.dp.toPx(), chipCenter.y + offset), Offset(chipCenter.x + chipR + 6.dp.toPx(), chipCenter.y + offset), strokeWidth = 2.dp.toPx())
            drawLine(accent.copy(alpha = 0.6f), Offset(chipCenter.x + offset, chipCenter.y - chipR - 6.dp.toPx()), Offset(chipCenter.x + offset, chipCenter.y + chipR + 6.dp.toPx()), strokeWidth = 2.dp.toPx())
        }
        drawRoundRect(
            color = Color(0xFF16202A),
            topLeft = Offset(chipCenter.x - chipR, chipCenter.y - chipR),
            size = Size(chipR * 2f, chipR * 2f),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(chipCenter.x - chipR, chipCenter.y - chipR),
            size = Size(chipR * 2f, chipR * 2f),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )

        // Laser scan line across chip or verified badge
        if (isVerifiedOriginal == true) {
            drawCheckmarkBadge(chipCenter, 12.dp.toPx(), PulseEmerald)
        } else {
            val scanY = chipCenter.y - chipR * 0.65f + chipR * 1.3f * pulse
            drawLine(accent.copy(alpha = 0.85f), Offset(chipCenter.x - chipR + 4.dp.toPx(), scanY), Offset(chipCenter.x + chipR - 4.dp.toPx(), scanY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }

        // Animated magnifying glass hovering over the chip
        val lensCenter = chipCenter + Offset(cos(sweep) * 7.dp.toPx(), sin(sweep) * 5.dp.toPx())
        drawCircle(accent.copy(alpha = 0.16f), radius = 14.dp.toPx(), center = lensCenter)
        drawCircle(Color.White.copy(alpha = 0.85f), radius = 14.dp.toPx(), center = lensCenter, style = Stroke(2.5.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.85f), lensCenter + Offset(10.dp.toPx(), 10.dp.toPx()), lensCenter + Offset(20.dp.toPx(), 20.dp.toPx()), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)

        drawMorphMascot(
            center = mascotCenter,
            radius = 24.dp.toPx(),
            wobble = sin(sweep) * 0.7f,
            happy = isVerifiedOriginal != false,
            wideEyes = isVerifiedOriginal == false,
            wearingGlasses = isVerifiedOriginal == null,
            eyeLookOffset = Offset(3.dp.toPx(), sin(sweep) * 1.2.dp.toPx())
        )
    }
}

/**
 * 15. TAG DIFF JUDGE MASCOT
 * Center Ditto with eyes darting left <-> right comparing Tag A and Tag B!
 */
@Composable
fun DittoTagDiffAnimation(
    isIdentical: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "tagDiffMascot")
    val look by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "look")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")

    val accent = when (isIdentical) {
        true -> PulseEmerald
        false -> PulseAmber
        null -> PulseTeal
    }

    Canvas(modifier = modifier.size(width = 216.dp, height = 88.dp)) {
        val cy = size.height * 0.56f
        val leftTag = Offset(size.width * 0.16f, cy)
        val rightTag = Offset(size.width * 0.84f, cy)
        val mascotCenter = Offset(size.width * 0.50f, cy - (if (isIdentical == true) bounce * 4.dp.toPx() else 0f))

        // Tag A card (left) & Tag B card (right)
        listOf(leftTag to PulseTeal, rightTag to if (isIdentical == false) PulseAmber else PulseSky).forEachIndexed { idx, (pt, col) ->
            val highlight = if (idx == 0) (1f - look).coerceIn(0f, 1f) else (1f + look).coerceIn(0f, 1f)
            drawRoundRect(
                color = col.copy(alpha = 0.14f + 0.14f * highlight),
                topLeft = Offset(pt.x - 20.dp.toPx(), pt.y - 22.dp.toPx()),
                size = Size(40.dp.toPx(), 44.dp.toPx()),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawRoundRect(
                color = col.copy(alpha = 0.55f + 0.4f * highlight),
                topLeft = Offset(pt.x - 20.dp.toPx(), pt.y - 22.dp.toPx()),
                size = Size(40.dp.toPx(), 44.dp.toPx()),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(1.8.dp.toPx())
            )
            // Mini data bars inside tag
            drawLine(col, Offset(pt.x - 11.dp.toPx(), pt.y - 7.dp.toPx()), Offset(pt.x + 11.dp.toPx(), pt.y - 7.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(col.copy(alpha = 0.7f), Offset(pt.x - 11.dp.toPx(), pt.y + 2.dp.toPx()), Offset(pt.x + (if (idx == 1 && isIdentical == false) 4.dp.toPx() else 11.dp.toPx()), pt.y + 2.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(col.copy(alpha = 0.5f), Offset(pt.x - 11.dp.toPx(), pt.y + 11.dp.toPx()), Offset(pt.x + 6.dp.toPx(), pt.y + 11.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }

        // Comparison dashed link pulse
        drawCircle(accent.copy(alpha = 0.75f), radius = 3.dp.toPx(), center = Offset(size.width * (0.50f + look * 0.22f), cy - 28.dp.toPx()))

        // Judge Ditto looking back and forth between Tag A and Tag B
        drawMorphMascot(
            center = mascotCenter,
            radius = 23.dp.toPx(),
            wobble = look * 0.65f,
            happy = isIdentical != false,
            wideEyes = isIdentical == false,
            eyeLookOffset = Offset(look * 4.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 16. SLEEPY NFC OFF MASCOT
 * Cute compact snoozing Ditto with closed eyes and floating "zZz" bubbles when NFC is disabled.
 */
@Composable
fun DittoSleepyNfcAnimation(
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "sleepyNfcMascot")
    val breath by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "breath")
    val zFloat by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "zFloat")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.44f
        val cy = this.size.height * 0.62f

        drawMorphMascot(
            center = Offset(cx, cy),
            radius = this.size.minDimension * 0.34f,
            wobble = sin(breath) * 0.85f,
            sleepy = true
        )

        // Two tiny floating Z glyphs drifting up-right
        listOf(0f, 0.5f).forEach { offset ->
            val t = (zFloat + offset) % 1f
            val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.85f
            val zx = this.size.width * (0.72f + 0.14f * t)
            val zy = this.size.height * (0.42f - 0.32f * t)
            val zs = (3.5.dp.toPx() + 2.dp.toPx() * t)
            val zPath = Path().apply {
                moveTo(zx - zs, zy - zs)
                lineTo(zx + zs, zy - zs)
                lineTo(zx - zs, zy + zs)
                lineTo(zx + zs, zy + zs)
            }
            drawPath(zPath, PulseAmber.copy(alpha = alpha), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * 17. EMPTY STATE / VIRGIN TAG MASCOT (ReadScreen History empty & No-NDEF Tag)
 */
@Composable
fun DittoEmptySearchAnimation(
    isVirginTag: Boolean = false,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "emptySearchMascot")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "phase")

    Canvas(modifier = modifier.size(width = 140.dp, height = 84.dp)) {
        val cy = size.height * 0.58f
        val mascotCenter = Offset(size.width * 0.38f, cy + sin(phase) * 2.5.dp.toPx())

        if (isVirginTag) {
            // Blank fresh tag held beside Ditto
            val tx = size.width * 0.64f
            val ty = cy - 18.dp.toPx() - sin(phase) * 3.dp.toPx()
            drawRoundRect(PulseTeal.copy(alpha = 0.15f), Offset(tx, ty), Size(34.dp.toPx(), 42.dp.toPx()), CornerRadius(7.dp.toPx()))
            drawRoundRect(PulseTeal.copy(alpha = 0.7f), Offset(tx, ty), Size(34.dp.toPx(), 42.dp.toPx()), CornerRadius(7.dp.toPx()), style = Stroke(1.8.dp.toPx()))
            // Plus sign in center of blank tag
            val pc = Offset(tx + 17.dp.toPx(), ty + 21.dp.toPx())
            drawLine(PulseTeal, pc + Offset(-6.dp.toPx(), 0f), pc + Offset(6.dp.toPx(), 0f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(PulseTeal, pc + Offset(0f, -6.dp.toPx()), pc + Offset(0f, 6.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        } else {
            // Curious magnifying glass swaying right
            val lens = Offset(size.width * 0.72f + cos(phase) * 6.dp.toPx(), cy - 6.dp.toPx() + sin(phase) * 4.dp.toPx())
            drawCircle(PulseSky.copy(alpha = 0.18f), radius = 13.dp.toPx(), center = lens)
            drawCircle(PulseSky, radius = 13.dp.toPx(), center = lens, style = Stroke(2.4.dp.toPx()))
            drawLine(PulseSky, lens + Offset(9.dp.toPx(), 9.dp.toPx()), lens + Offset(18.dp.toPx(), 18.dp.toPx()), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
        }

        drawMorphMascot(
            center = mascotCenter,
            radius = 23.dp.toPx(),
            wobble = sin(phase) * 0.75f,
            happy = true,
            eyeLookOffset = Offset(cos(phase) * 3.dp.toPx(), 0f)
        )
    }
}

/**
 * 18. AES-256 VAULT GUARDIAN MASCOT (Encrypted Note Record)
 */
@Composable
fun DittoVaultGuardianAnimation(
    isUnlocked: Boolean,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "vaultGuardianMascot")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val accent = if (isUnlocked) PulseEmerald else PulseAmber

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height * 0.56f
        drawCircle(accent.copy(alpha = 0.14f + 0.10f * pulse), radius = this.size.minDimension * 0.44f, center = Offset(cx, cy))
        drawMorphMascot(
            center = Offset(cx, cy - (if (isUnlocked) pulse * 3.dp.toPx() else 0f)),
            radius = this.size.minDimension * 0.34f,
            wobble = (pulse - 0.5f) * 1.1f,
            happy = isUnlocked,
            determined = !isUnlocked,
            wearingGlasses = !isUnlocked
        )
    }
}

/**
 * 19. UPDATER INTERMEDIATE STATES MASCOT (Checking / Downloading / Error)
 */
@Composable
fun DittoUpdateProgressAnimation(
    mode: String, // "CHECKING", "DOWNLOADING", "ERROR"
    progress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "updaterProgressMascot")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "spin")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")
    val drop by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "drop")

    val accent = when (mode) {
        "DOWNLOADING" -> PulseTeal
        "ERROR" -> PulseCoral
        else -> PulseSky
    }

    Canvas(modifier = modifier.size(width = 150.dp, height = 96.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.58f

        when (mode) {
            "CHECKING" -> {
                // Rotating radar sweep arc
                drawArc(
                    color = accent.copy(alpha = 0.55f),
                    startAngle = spin,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(cx - 38.dp.toPx(), cy - 38.dp.toPx()),
                    size = Size(76.dp.toPx(), 76.dp.toPx()),
                    style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawMorphMascot(
                    center = Offset(cx, cy),
                    radius = 25.dp.toPx(),
                    wobble = (bounce - 0.5f) * 1.0f,
                    wearingGlasses = true,
                    eyeLookOffset = Offset(cos(spin * PI / 180f).toFloat() * 3.dp.toPx(), sin(spin * PI / 180f).toFloat() * 1.5.dp.toPx())
                )
            }
            "DOWNLOADING" -> {
                // Circular download progress ring around joyfully bouncing Ditto
                drawCircle(accent.copy(alpha = 0.16f), radius = 38.dp.toPx(), center = Offset(cx, cy), style = Stroke(3.5.dp.toPx()))
                drawArc(
                    color = PulseEmerald,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0.05f, 1f),
                    useCenter = false,
                    topLeft = Offset(cx - 38.dp.toPx(), cy - 38.dp.toPx()),
                    size = Size(76.dp.toPx(), 76.dp.toPx()),
                    style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                // Falling data droplets
                listOf(-18.dp.toPx(), 0f, 18.dp.toPx()).forEachIndexed { idx, dx ->
                    val t = (drop + idx * 0.33f) % 1f
                    drawCircle(PulseSky.copy(alpha = (1f - t) * 0.85f), radius = 2.6.dp.toPx(), center = Offset(cx + dx, cy - 42.dp.toPx() + t * 22.dp.toPx()))
                }
                drawMorphMascot(
                    center = Offset(cx, cy - bounce * 4.dp.toPx()),
                    radius = 24.dp.toPx(),
                    wobble = (bounce - 0.5f) * 1.4f,
                    happy = true
                )
            }
            else -> {
                // Dizzy error mascot with wobbling alert sparks
                val shake = sin(spin * PI / 90f).toFloat() * 2.dp.toPx()
                drawCircle(PulseCoral.copy(alpha = 0.16f), radius = 34.dp.toPx(), center = Offset(cx, cy))
                drawMorphMascot(
                    center = Offset(cx + shake, cy),
                    radius = 25.dp.toPx(),
                    wobble = (bounce - 0.5f) * 0.9f,
                    dizzy = true
                )
            }
        }
    }
}

/**
 * 20. DEVELOPER CARD WAVING MASCOT WITH FLOATING HEART
 */
@Composable
fun DittoDeveloperWaveAnimation(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "devWaveMascot")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")
    val heartFloat by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "heartFloat")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.46f
        val cy = this.size.height * 0.60f

        drawMorphMascot(
            center = Offset(cx, cy - bounce * 3.dp.toPx()),
            radius = this.size.minDimension * 0.34f,
            wobble = (bounce - 0.5f) * 1.3f,
            happy = true
        )

        // Tiny floating heart popping up-right
        val hAlpha = sin(heartFloat * PI).toFloat().coerceIn(0f, 1f)
        val hx = this.size.width * 0.78f
        val hy = this.size.height * (0.42f - 0.28f * heartFloat)
        val hr = 3.2.dp.toPx()
        val heartPath = Path().apply {
            moveTo(hx, hy + hr * 1.2f)
            cubicTo(hx - hr * 1.9f, hy, hx - hr * 1.6f, hy - hr * 1.6f, hx, hy - hr * 0.4f)
            cubicTo(hx + hr * 1.6f, hy - hr * 1.6f, hx + hr * 1.9f, hy, hx, hy + hr * 1.2f)
            close()
        }
        drawPath(heartPath, MorphBlobCheek.copy(alpha = hAlpha))
    }
}

/**
 * 21. CARDPUTER `.nfc` / MICRO-SD FILE TRANSFER ANIMATION
 * NFCitto sliding a cute notched microSD `.nfc` chip between phone and CardPuter Adv!
 */
@Composable
fun DittoNfcFileTransferAnimation(
    isSuccess: Boolean = false,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "nfcFileTransfer")
    val slide by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing)), label = "slide")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 210.dp, height = 76.dp)) {
        val cy = size.height * 0.54f
        val leftX = size.width * 0.18f
        val rightX = size.width * 0.82f

        // Dotted transfer rail
        drawLine(
            color = (if (isSuccess) PulseEmerald else PulseAmber).copy(alpha = 0.5f),
            start = Offset(leftX + 24.dp.toPx(), cy),
            end = Offset(rightX - 24.dp.toPx(), cy),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), phase = -slide * 11.dp.toPx())
        )

        // Sliding microSD `.nfc` chip icon
        val sdX = (leftX + 28.dp.toPx()) + ((rightX - 28.dp.toPx()) - (leftX + 28.dp.toPx())) * slide
        val sdW = 20.dp.toPx()
        val sdH = 24.dp.toPx()
        val sdTop = cy - sdH / 2f - sin(slide * PI.toFloat()) * 6.dp.toPx()
        val sdLeft = sdX - sdW / 2f
        val sdPath = Path().apply {
            moveTo(sdLeft, sdTop + 5.dp.toPx())
            lineTo(sdLeft + 5.dp.toPx(), sdTop)
            lineTo(sdLeft + sdW, sdTop)
            lineTo(sdLeft + sdW, sdTop + sdH)
            lineTo(sdLeft, sdTop + sdH)
            close()
        }
        drawPath(sdPath, if (isSuccess) PulseEmerald else PulseAmber)
        drawPath(sdPath, Color.White.copy(alpha = 0.45f), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
        // Gold microSD contacts
        for (i in 0..2) {
            drawLine(
                Color(0xFF1F2937),
                Offset(sdLeft + 5.dp.toPx() + i * 4.dp.toPx(), sdTop + 4.dp.toPx()),
                Offset(sdLeft + 5.dp.toPx() + i * 4.dp.toPx(), sdTop + 10.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Right: mini SD slot receptacle
        drawRoundRect(
            color = Color(0xFF1F2937),
            topLeft = Offset(rightX - 18.dp.toPx(), cy - 18.dp.toPx()),
            size = Size(36.dp.toPx(), 36.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
        drawRoundRect(
            color = (if (isSuccess) PulseEmerald else PulseSky).copy(alpha = 0.75f),
            topLeft = Offset(rightX - 18.dp.toPx(), cy - 18.dp.toPx()),
            size = Size(36.dp.toPx(), 36.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(1.8.dp.toPx())
        )
        drawRoundRect(
            color = (if (isSuccess) PulseEmerald else PulseAmber).copy(alpha = 0.4f),
            topLeft = Offset(rightX - 11.dp.toPx(), cy - 3.dp.toPx()),
            size = Size(22.dp.toPx(), 6.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx())
        )

        // Left: happy NFCitto nudging the `.nfc` file
        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 20.dp.toPx(),
            wobble = wobble * 0.8f,
            happy = true,
            eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 22. CHAMELEON FIRMWARE DFU UPDATE ANIMATION (FLASHING / SUCCESS / ERROR)
 */
@Composable
fun DittoChameleonDfuAnimation(
    mode: String = "FLASHING",
    progress: Float = 0.55f,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "chameleonDfuMascot")
    val flow by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "flow")
    val bounce by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bounce")

    Canvas(modifier = modifier.size(width = 210.dp, height = 84.dp)) {
        val cy = size.height * 0.54f
        val leftX = size.width * 0.24f
        val rightX = size.width * 0.74f

        when (mode) {
            "SUCCESS" -> {
                drawCircle(PulseEmerald.copy(alpha = 0.16f), radius = 34.dp.toPx(), center = Offset(size.width / 2f, cy))
                drawMorphMascot(
                    center = Offset(size.width / 2f, cy - bounce * 5.dp.toPx()),
                    radius = 24.dp.toPx(),
                    wobble = (bounce - 0.5f) * 1.4f,
                    happy = true
                )
                val sparkles = listOf(
                    Offset(size.width * 0.28f, cy - 18.dp.toPx()),
                    Offset(size.width * 0.72f, cy - 16.dp.toPx()),
                    Offset(size.width * 0.66f, cy + 18.dp.toPx())
                )
                sparkles.forEachIndexed { idx, p ->
                    drawCircle(
                        if (idx == 0) PulseEmerald else PulseAmber,
                        radius = (2.5f + 1.5f * ((flow + idx * 0.3f) % 1f)).dp.toPx(),
                        center = p
                    )
                }
            }
            "ERROR" -> {
                val shake = sin(flow * 4f * PI.toFloat()) * 2.dp.toPx()
                drawCircle(PulseCoral.copy(alpha = 0.16f), radius = 32.dp.toPx(), center = Offset(size.width / 2f, cy))
                drawMorphMascot(
                    center = Offset(size.width / 2f + shake, cy),
                    radius = 24.dp.toPx(),
                    wobble = (bounce - 0.5f) * 0.8f,
                    dizzy = true
                )
            }
            else -> {
                // Firmware blocks streaming from NFCitto to Chameleon MCU chip
                for (i in 0..2) {
                    val p = (flow + i * 0.33f) % 1f
                    val bx = (leftX + 24.dp.toPx()) + ((rightX - 24.dp.toPx()) - (leftX + 24.dp.toPx())) * p
                    drawRoundRect(
                        color = PulseTeal.copy(alpha = 0.9f),
                        topLeft = Offset(bx - 4.dp.toPx(), cy - 4.dp.toPx() - sin(p * PI.toFloat()) * 8.dp.toPx()),
                        size = Size(8.dp.toPx(), 8.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }

                // Right: Chameleon MCU chip filling up with live progress
                val chipSize = 42.dp.toPx()
                val chipLeft = rightX - chipSize / 2f
                val chipTop = cy - chipSize / 2f
                // Pins
                for (pin in 0..3) {
                    val py = chipTop + 7.dp.toPx() + pin * 9.dp.toPx()
                    drawLine(PulseSky.copy(alpha = 0.6f), Offset(chipLeft - 5.dp.toPx(), py), Offset(chipLeft, py), strokeWidth = 2.dp.toPx())
                    drawLine(PulseSky.copy(alpha = 0.6f), Offset(chipLeft + chipSize, py), Offset(chipLeft + chipSize + 5.dp.toPx(), py), strokeWidth = 2.dp.toPx())
                }
                drawRoundRect(Color(0xFF1F2937), Offset(chipLeft, chipTop), Size(chipSize, chipSize), CornerRadius(8.dp.toPx()))
                val fillH = chipSize * progress.coerceIn(0.08f, 1f)
                drawRoundRect(
                    color = PulseTeal.copy(alpha = 0.45f),
                    topLeft = Offset(chipLeft + 2.dp.toPx(), chipTop + chipSize - fillH),
                    size = Size(chipSize - 4.dp.toPx(), fillH - 2.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
                drawRoundRect(PulseTeal, Offset(chipLeft, chipTop), Size(chipSize, chipSize), CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))

                // Left: Tech-glasses NFCitto flashing firmware
                drawMorphMascot(
                    center = Offset(leftX, cy),
                    radius = 22.dp.toPx(),
                    wobble = (bounce - 0.5f) * 1.1f,
                    determined = true,
                    wearingGlasses = true,
                    eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
                )
            }
        }
    }
}

/**
 * 23. T5577 125 kHz LF KEYFOB WRITER ANIMATION
 * NFCitto radiating warm amber 125 kHz LF waves toward a round RFID keyfob!
 */
@Composable
fun DittoT5577FobAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "t5577FobMascot")
    val wave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "wave")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 210.dp, height = 80.dp)) {
        val cy = size.height * 0.52f
        val leftX = size.width * 0.24f
        val fobX = size.width * 0.74f

        // Warm amber 125 kHz LF waves
        for (i in 0..2) {
            val p = (wave + i * 0.33f) % 1f
            val r = (10f + 24f * p).dp.toPx()
            drawArc(
                color = PulseAmber.copy(alpha = (1f - p) * 0.85f),
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(leftX + 12.dp.toPx() - r * 0.3f, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Round 125 kHz RFID Keyfob (teardrop/circle body + keyring hole + copper coil)
        val fobR = 22.dp.toPx()
        drawCircle(PulseSky.copy(alpha = 0.22f), radius = fobR + 4.dp.toPx() * wave, center = Offset(fobX, cy))
        drawCircle(
            brush = Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))),
            radius = fobR,
            center = Offset(fobX, cy)
        )
        drawCircle(PulseSky.copy(alpha = 0.7f), radius = fobR, center = Offset(fobX, cy), style = Stroke(2.dp.toPx()))
        // Copper LF coil inside keyfob
        drawCircle(PulseAmber.copy(alpha = 0.65f + 0.3f * sin(wave * 2f * PI.toFloat())), radius = fobR * 0.58f, center = Offset(fobX, cy), style = Stroke(2.dp.toPx()))
        // Keyring loop on right edge
        drawCircle(Color(0xFFCBD5E1), radius = 5.dp.toPx(), center = Offset(fobX + fobR + 2.dp.toPx(), cy), style = Stroke(2.2.dp.toPx()))

        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 22.dp.toPx(),
            wobble = wobble * 0.8f,
            determined = true,
            eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 24. MIFARE MAGIC GEN4 MAGICIAN ANIMATION
 * NFCitto wearing a cute magician top hat waving a wand over a color-shifting Magic Card!
 */
@Composable
fun DittoMagicGen4Animation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "magicGen4Mascot")
    val phase by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "phase")
    val sparkle by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sparkle")

    Canvas(modifier = modifier.size(width = 210.dp, height = 88.dp)) {
        val cy = size.height * 0.58f
        val leftX = size.width * 0.27f
        val cardX = size.width * 0.74f

        // Magic wand pointing at card
        val wandTip = Offset(leftX + 36.dp.toPx(), cy - 14.dp.toPx() + sin(phase * 2f) * 3.dp.toPx())
        drawLine(Color(0xFF2D1B4E), Offset(leftX + 18.dp.toPx(), cy + 2.dp.toPx()), wandTip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(PulseAmber, radius = (3.5f + 1.5f * sparkle).dp.toPx(), center = wandTip)

        // Floating magic stars between wand and Gen4 card
        listOf(
            Offset((wandTip.x + cardX) / 2f, cy - 22.dp.toPx()),
            Offset((wandTip.x + cardX) / 2f + 10.dp.toPx(), cy - 4.dp.toPx())
        ).forEachIndexed { idx, pos ->
            val r = (2.4f + 1.6f * (if (idx == 0) sparkle else 1f - sparkle)).dp.toPx()
            drawCircle(if (idx == 0) PulseAmber else MorphBlobPink, radius = r, center = pos)
        }

        // Color-shifting Magic Card Gen4
        val cardColors = listOf(PulseTeal, MorphBlobPink, PulseAmber)
        val cIdx = ((phase / (2f * PI.toFloat())) * 3f).toInt().coerceIn(0, 2)
        val cardColor = cardColors[cIdx]
        val cardW = 48.dp.toPx()
        val cardH = 32.dp.toPx()
        drawRoundRect(
            brush = Brush.linearGradient(listOf(cardColor, PulseSky)),
            topLeft = Offset(cardX - cardW / 2f, cy - cardH / 2f + sin(phase) * 2.5.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(cardX - cardW / 2f, cy - cardH / 2f + sin(phase) * 2.5.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = Stroke(1.6.dp.toPx())
        )
        // Mini EMV chip
        drawRoundRect(
            color = PulseAmber,
            topLeft = Offset(cardX - cardW * 0.34f, cy - cardH * 0.16f + sin(phase) * 2.5.dp.toPx()),
            size = Size(10.dp.toPx(), 8.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )

        // Magician NFCitto + Top Hat
        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 22.dp.toPx(),
            wobble = sin(phase) * 0.6f,
            happy = true,
            eyeLookOffset = Offset(2.2.dp.toPx(), 0f)
        )
        // Cute magician top hat perched on top of NFCitto
        val hatBaseY = cy - 18.dp.toPx()
        drawRoundRect(Color(0xFF1F1633), Offset(leftX - 18.dp.toPx(), hatBaseY), Size(36.dp.toPx(), 5.dp.toPx()), CornerRadius(2.5.dp.toPx()))
        drawRoundRect(Color(0xFF1F1633), Offset(leftX - 11.dp.toPx(), hatBaseY - 15.dp.toPx()), Size(22.dp.toPx(), 16.dp.toPx()), CornerRadius(4.dp.toPx()))
        drawRect(MorphBlobPink, Offset(leftX - 11.dp.toPx(), hatBaseY - 4.dp.toPx()), Size(22.dp.toPx(), 3.dp.toPx()))
    }
}

/**
 * 25. MIFARE KEY DICTIONARIES ANIMATION
 * Detective NFCitto spinning golden keys toward a MIFARE sector lock!
 */
@Composable
fun DittoKeyDictionaryAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "keyDictMascot")
    val orbit by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "orbit")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 200.dp, height = 78.dp)) {
        val cy = size.height * 0.54f
        val leftX = size.width * 0.28f
        val lockX = size.width * 0.72f

        // Orbiting golden key tokens
        for (k in 0..2) {
            val angle = orbit + k * (2f * PI.toFloat() / 3f)
            val kx = (leftX + lockX) / 2f + cos(angle) * 18.dp.toPx()
            val ky = cy + sin(angle) * 14.dp.toPx()
            drawCircle(PulseAmber, radius = 4.dp.toPx(), center = Offset(kx, ky), style = Stroke(2.dp.toPx()))
            drawLine(PulseAmber, Offset(kx + 4.dp.toPx(), ky), Offset(kx + 10.dp.toPx(), ky), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }

        // Mini sector padlock on right
        drawArc(
            color = PulseTeal,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(lockX - 9.dp.toPx(), cy - 22.dp.toPx()),
            size = Size(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = PulseTeal.copy(alpha = 0.28f),
            topLeft = Offset(lockX - 14.dp.toPx(), cy - 11.dp.toPx()),
            size = Size(28.dp.toPx(), 24.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawRoundRect(
            color = PulseTeal,
            topLeft = Offset(lockX - 14.dp.toPx(), cy - 11.dp.toPx()),
            size = Size(28.dp.toPx(), 24.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(2.dp.toPx())
        )
        drawCircle(PulseAmber, radius = 3.dp.toPx(), center = Offset(lockX, cy + 1.dp.toPx()))

        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 21.dp.toPx(),
            wobble = wobble * 0.7f,
            wearingGlasses = true,
            eyeLookOffset = Offset(2.2.dp.toPx(), 0f)
        )
    }
}

/**
 * 26. HEX MATRIX INSPECTOR ANIMATION (Empty Hex tab in ReadScreen)
 * Hacker-glasses NFCitto inspecting a shimmering grid of animated hex memory cells!
 */
@Composable
fun DittoHexMatrixAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "hexMatrixMascot")
    val tick by inf.animateFloat(0f, 12f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "tick")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 210.dp, height = 84.dp)) {
        val cy = size.height * 0.52f
        val leftX = size.width * 0.24f
        val gridLeft = size.width * 0.49f
        val gridTop = cy - 24.dp.toPx()

        val activeCell = tick.toInt() % 12
        val cellW = 19.dp.toPx()
        val cellH = 13.dp.toPx()
        val gap = 4.dp.toPx()
        for (row in 0..2) {
            for (col in 0..3) {
                val idx = row * 4 + col
                val isHot = idx == activeCell
                val isNear = (idx + 1) % 12 == activeCell
                val cellColor = when {
                    isHot -> PulseTeal
                    isNear -> PulseSky.copy(alpha = 0.55f)
                    (row + col) % 2 == 0 -> MorphBlobPink.copy(alpha = 0.22f)
                    else -> PulseSky.copy(alpha = 0.16f)
                }
                val x = gridLeft + col * (cellW + gap)
                val y = gridTop + row * (cellH + gap)
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(x, y),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(3.5.dp.toPx())
                )
                if (isHot) {
                    drawRoundRect(
                        color = PulseEmerald,
                        topLeft = Offset(x, y),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(3.5.dp.toPx()),
                        style = Stroke(1.4.dp.toPx())
                    )
                }
            }
        }

        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 22.dp.toPx(),
            wobble = wobble * 0.7f,
            wearingGlasses = true,
            eyeLookOffset = Offset(2.6.dp.toPx(), -0.5.dp.toPx())
        )
    }
}

/**
 * 27. QR CODE PEEKING MASCOT ANIMATION (Top of QrCodeDialog)
 */
@Composable
fun DittoQrPeekAnimation(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "qrPeekMascot")
    val peek by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "peek")

    Canvas(modifier = modifier.size(width = size * 1.4f, height = size * 0.82f)) {
        val cx = this.size.width / 2f
        val cy = this.size.height * 0.62f
        // Cute NFCitto peeking cheerfully with a tiny QR corner bracket on each side
        drawMorphMascot(
            center = Offset(cx, cy - peek * 4.dp.toPx()),
            radius = this.size.height * 0.42f,
            wobble = (peek - 0.5f) * 1.2f,
            happy = true
        )
        // Mini QR finder corner accents left & right
        val bracketLen = 9.dp.toPx()
        val stroke = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftCorner = Path().apply {
            moveTo(10.dp.toPx(), 16.dp.toPx())
            lineTo(10.dp.toPx(), 7.dp.toPx())
            lineTo(10.dp.toPx() + bracketLen, 7.dp.toPx())
        }
        val rightCorner = Path().apply {
            moveTo(this@Canvas.size.width - 10.dp.toPx() - bracketLen, 7.dp.toPx())
            lineTo(this@Canvas.size.width - 10.dp.toPx(), 7.dp.toPx())
            lineTo(this@Canvas.size.width - 10.dp.toPx(), 16.dp.toPx())
        }
        drawPath(leftCorner, PulseTeal, style = stroke)
        drawPath(rightCorner, PulseSky, style = stroke)
    }
}

/**
 * 28. HCE APDU RADAR STANDBY ANIMATION (Empty APDU monitor in EmulateAutomateScreen)
 */
@Composable
fun DittoApduRadarAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "apduRadarMascot")
    val sweep by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "sweep")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 190.dp, height = 78.dp)) {
        val cy = size.height * 0.54f
        val leftX = size.width * 0.28f
        val radarX = size.width * 0.72f
        val radarR = 24.dp.toPx()

        // Sweeping APDU radar disc
        drawCircle(PulseEmerald.copy(alpha = 0.12f), radius = radarR, center = Offset(radarX, cy))
        drawCircle(PulseEmerald.copy(alpha = 0.45f), radius = radarR, center = Offset(radarX, cy), style = Stroke(1.6.dp.toPx()))
        drawCircle(PulseEmerald.copy(alpha = 0.28f), radius = radarR * 0.55f, center = Offset(radarX, cy), style = Stroke(1.2.dp.toPx()))
        drawArc(
            color = PulseEmerald.copy(alpha = 0.55f),
            startAngle = sweep,
            sweepAngle = 70f,
            useCenter = true,
            topLeft = Offset(radarX - radarR, cy - radarR),
            size = Size(radarR * 2f, radarR * 2f)
        )
        drawCircle(PulseTeal, radius = 3.dp.toPx(), center = Offset(radarX, cy))

        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 20.dp.toPx(),
            wobble = wobble * 0.75f,
            happy = true,
            eyeLookOffset = Offset(2.5.dp.toPx(), 0f)
        )
    }
}

/**
 * 29. AUTOMATION GEARS BUILDER ANIMATION (Empty Automations state in EmulateAutomateScreen)
 */
@Composable
fun DittoAutomationGearsAnimation(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "autoGearsMascot")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "angle")
    val wobble by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "wobble")

    Canvas(modifier = modifier.size(width = 200.dp, height = 82.dp)) {
        val cy = size.height * 0.54f
        val leftX = size.width * 0.26f
        val g1 = Offset(size.width * 0.63f, cy - 5.dp.toPx())
        val g2 = Offset(size.width * 0.80f, cy + 12.dp.toPx())

        fun drawMiniGear(center: Offset, radius: Float, rotDeg: Float, color: Color, teeth: Int) {
            for (i in 0 until teeth) {
                val rad = ((rotDeg + i * (360f / teeth)) * PI / 180.0).toFloat()
                val sx = center.x + cos(rad) * (radius - 1.dp.toPx())
                val sy = center.y + sin(rad) * (radius - 1.dp.toPx())
                val ex = center.x + cos(rad) * (radius + 4.dp.toPx())
                val ey = center.y + sin(rad) * (radius + 4.dp.toPx())
                drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(color.copy(alpha = 0.25f), radius = radius, center = center)
            drawCircle(color, radius = radius, center = center, style = Stroke(2.4.dp.toPx()))
            drawCircle(color, radius = radius * 0.34f, center = center)
        }

        drawMiniGear(g1, 14.dp.toPx(), angle, PulseTeal, 8)
        drawMiniGear(g2, 10.dp.toPx(), -angle * 1.33f, PulseAmber, 6)

        drawMorphMascot(
            center = Offset(leftX, cy),
            radius = 21.dp.toPx(),
            wobble = wobble * 0.85f,
            happy = true,
            eyeLookOffset = Offset(2.2.dp.toPx(), -0.5.dp.toPx())
        )
    }
}
