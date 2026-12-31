package io.github.leandromeda.nfcpulse.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSlotState
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val ChameleonSlotPalette = listOf(
    Color(0xFF00D4C4), // Slot 1 - Electric Teal
    Color(0xFF10B981), // Slot 2 - Lush Emerald
    Color(0xFF38BDF8), // Slot 3 - Sky Cyan
    Color(0xFFF59E0B), // Slot 4 - Solar Amber
    Color(0xFF22C55E), // Slot 5 - Leaf Green
    Color(0xFF06B6D4), // Slot 6 - Lagoon
    Color(0xFFF97316), // Slot 7 - Terracotta Orange
    Color(0xFF14B8A6)  // Slot 8 - Jade
)

/**
 * Friendly animated Chameleon mascot whose skin smoothly camouflages to the active slot/mode,
 * with a swiveling turret eye, curled spiral RF tail, and subtle breathing motion.
 */
@Composable
fun ChameleonMascotAnimation(
    isConnected: Boolean,
    isReaderMode: Boolean,
    activeSlot: Int,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val targetColor = when {
        !isConnected -> MaterialTheme.colorScheme.outline
        isReaderMode -> PulseAmber
        else -> ChameleonSlotPalette[activeSlot.coerceIn(0, 7)]
    }
    val skinColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "chameleonSkin"
    )
    val accentGlow = if (isReaderMode) PulseSky else PulseTeal

    val inf = rememberInfiniteTransition(label = "chameleonHero")
    val breathe by inf.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val eyeAngle by inf.animateFloat(-0.6f, 0.9f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eye")
    val rfWave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "rf")

    Canvas(modifier = modifier.size(width = size * 1.25f, height = size)) {
        val w = this.size.width
        val h = this.size.height

        // RF waves radiating from curled spiral tail when connected
        if (isConnected) {
            val tailCenter = Offset(w * 0.24f, h * 0.62f)
            for (i in 0..1) {
                val p = (rfWave + i * 0.5f) % 1f
                drawCircle(
                    color = skinColor.copy(alpha = (1f - p) * 0.45f),
                    radius = h * (0.12f + 0.26f * p),
                    center = tailCenter,
                    style = Stroke(2.5.dp.toPx())
                )
            }
        }

        // Branch perch
        drawLine(
            color = skinColor.copy(alpha = 0.26f),
            start = Offset(w * 0.14f, h * 0.80f),
            end = Offset(w * 0.88f, h * 0.80f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawStylizedChameleon(
            bodyOffset = Offset(0f, breathe),
            skinColor = skinColor,
            highlightColor = accentGlow,
            eyeAngleRad = eyeAngle,
            mouthOpenFraction = 0f
        )
    }
}

/**
 * Friendly Chameleon flicking an electromagnetic "tongue" pulse to capture an HF 13.56 MHz
 * or LF 125 kHz card and pull its data back!
 */
@Composable
fun ChameleonTongueScanAnimation(
    isScanning: Boolean,
    isLfFrequency: Boolean,
    modifier: Modifier = Modifier
) {
    val skinColor by animateColorAsState(
        targetValue = if (isLfFrequency) PulseAmber else PulseTeal,
        animationSpec = tween(400),
        label = "scanSkin"
    )
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh
    val inf = rememberInfiniteTransition(label = "tongueScan")
    val cycle by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(if (isScanning) 1100 else 2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tongue")

    Canvas(modifier = modifier.size(width = 270.dp, height = 115.dp)) {
        val w = this.size.width
        val h = this.size.height

        // Exact transform shared between chameleon drawing and mouth anchor
        val ox = -w * 0.04f
        val oy = h * 0.02f
        val sx = 0.56f
        val sy = 0.94f
        val sw = w * sx
        val sh = h * sy

        // Mouth opening sits cleanly between snout tip (0.91, 0.49) and lower jaw (0.84, 0.55)
        val mouthX = ox + sw * 0.855f
        val mouthY = oy + sh * 0.515f

        // Right: Target RFID/NFC tag card
        val tagX = w * 0.72f
        val tagY = h * 0.28f
        val tagW = w * 0.23f
        val tagH = h * 0.46f
        drawRoundRect(surfaceVariant, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(10.dp.toPx()))
        drawRoundRect(skinColor, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(10.dp.toPx()), style = Stroke(2.2.dp.toPx()))
        drawCircle(skinColor.copy(alpha = 0.5f), radius = 6.dp.toPx(), center = Offset(tagX + tagW * 0.5f, tagY + tagH * 0.5f), style = Stroke(2.dp.toPx()))

        // Electromagnetic "tongue" drawn first from inside the mouth so there is zero gap
        val reach = if (isScanning) cycle else cycle * 0.72f
        val targetX = tagX + tagW * 0.22f
        val tipX = mouthX + (targetX - mouthX) * reach
        val tipY = mouthY - sin(reach * PI).toFloat() * 7.dp.toPx()
        if (reach > 0.04f) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(skinColor, Color(0xFFFF6B9D))),
                start = Offset(mouthX - 4.dp.toPx(), mouthY),
                end = Offset(tipX, tipY),
                strokeWidth = 4.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFF6B9D), radius = 5.5.dp.toPx(), center = Offset(tipX, tipY))
            if (reach > 0.85f) {
                drawCircle(skinColor.copy(alpha = 0.4f), radius = 13.dp.toPx(), center = Offset(tipX, tipY), style = Stroke(2.dp.toPx()))
            }
        }

        // Draw chameleon on top so the tongue emerges naturally from the mouth cavity
        drawStylizedChameleon(
            bodyOffset = Offset(ox, oy),
            scaleX = sx,
            scaleY = sy,
            skinColor = skinColor,
            highlightColor = PulseEmerald,
            eyeAngleRad = 0.1f,
            mouthOpenFraction = if (isScanning) cycle else cycle * 0.45f
        )
    }
}

/**
 * Chameleon 360° rotating turret-eye radar animation for MFKey32 stealth listener & HF/LF Sniffer.
 */
@Composable
fun ChameleonSniffEyeAnimation(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 110.dp
) {
    val accent = if (isActive) PulseEmerald else MaterialTheme.colorScheme.outline
    val inf = rememberInfiniteTransition(label = "sniffEye")
    val sweep by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "sweep")

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.42f

        // Outer concentric chameleon eye lid rings
        drawCircle(accent.copy(alpha = 0.14f), radius = r, center = Offset(cx, cy))
        drawCircle(accent, radius = r, center = Offset(cx, cy), style = Stroke(2.5.dp.toPx()))
        drawCircle(accent.copy(alpha = 0.5f), radius = r * 0.68f, center = Offset(cx, cy), style = Stroke(1.8.dp.toPx()))

        if (isActive) {
            drawArc(
                color = accent.copy(alpha = 0.42f),
                startAngle = sweep,
                sweepAngle = 75f,
                useCenter = true,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2, r * 2)
            )
        }

        // Swiveling pupil following the scan angle
        val rad = Math.toRadians(sweep.toDouble())
        val pupilOffset = if (isActive) Offset((cos(rad) * r * 0.22f).toFloat(), (sin(rad) * r * 0.22f).toFloat()) else Offset.Zero
        drawCircle(Color(0xFF071017), radius = r * 0.30f, center = Offset(cx, cy) + pupilOffset)
        drawCircle(accent, radius = r * 0.12f, center = Offset(cx, cy) + pupilOffset * 1.15f)
    }
}

/**
 * Interactive 8-LED physical Chameleon Ultra Slot selector bar (Slots 1..8)
 * with dual HF (teal) + LF (amber) activity indicators per slot.
 */
@Composable
fun ChameleonSlotLedBar(
    slots: List<ChameleonSlotState>,
    activeSlot: Int,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (idx in 0 until 8) {
            val slot = slots.getOrNull(idx) ?: ChameleonSlotState(idx)
            val isSelected = idx == activeSlot
            val slotColor = ChameleonSlotPalette[idx]
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectSlot(idx) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) slotColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.8.dp, slotColor) else null
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) slotColor else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .let {
                                    it.padding(0.dp)
                                }
                        ) {
                            Canvas(modifier = Modifier.size(6.dp)) {
                                drawCircle(if (slot.hfEnabled) PulseTeal else Color.Gray.copy(alpha = 0.25f))
                            }
                        }
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape)) {
                            Canvas(modifier = Modifier.size(6.dp)) {
                                drawCircle(if (slot.lfEnabled) PulseAmber else Color.Gray.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStylizedChameleon(
    bodyOffset: Offset,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    skinColor: Color,
    highlightColor: Color,
    eyeAngleRad: Float,
    mouthOpenFraction: Float
) {
    val w = size.width * scaleX
    val h = size.height * scaleY
    val ox = bodyOffset.x
    val oy = bodyOffset.y

    // Curled spiral tail on the left
    val tailPath = Path().apply {
        moveTo(ox + w * 0.34f, oy + h * 0.65f)
        cubicTo(ox + w * 0.16f, oy + h * 0.72f, ox + w * 0.14f, oy + h * 0.48f, ox + w * 0.25f, oy + h * 0.48f)
        cubicTo(ox + w * 0.33f, oy + h * 0.48f, ox + w * 0.32f, oy + h * 0.60f, ox + w * 0.25f, oy + h * 0.59f)
    }
    drawPath(
        path = tailPath,
        color = skinColor,
        style = Stroke(width = 7.dp.toPx() * scaleX.coerceAtLeast(0.7f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Arched chameleon torso + casque head crest
    val bodyPath = Path().apply {
        moveTo(ox + w * 0.32f, oy + h * 0.65f)
        cubicTo(ox + w * 0.34f, oy + h * 0.28f, ox + w * 0.62f, oy + h * 0.24f, ox + w * 0.72f, oy + h * 0.34f)
        // Iconic chameleon head helmet/casque
        lineTo(ox + w * 0.77f, oy + h * 0.22f)
        cubicTo(ox + w * 0.85f, oy + h * 0.28f, ox + w * 0.90f, oy + h * 0.40f, ox + w * 0.91f, oy + h * 0.49f)
        // Snout & lower jaw
        lineTo(ox + w * 0.84f, oy + h * (0.55f + mouthOpenFraction * 0.05f))
        cubicTo(ox + w * 0.76f, oy + h * 0.66f, ox + w * 0.50f, oy + h * 0.70f, ox + w * 0.32f, oy + h * 0.65f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.linearGradient(
            colors = listOf(skinColor.copy(alpha = 0.85f), skinColor, highlightColor.copy(alpha = 0.85f)),
            start = Offset(ox + w * 0.3f, oy + h * 0.25f),
            end = Offset(ox + w * 0.9f, oy + h * 0.7f)
        )
    )

    // Camouflage stripes on torso
    for (i in 0..2) {
        val sx = ox + w * (0.44f + i * 0.085f)
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(sx, oy + h * 0.37f),
            end = Offset(sx - w * 0.02f, oy + h * 0.56f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Two little gripping legs resting on branch
    drawLine(skinColor, Offset(ox + w * 0.46f, oy + h * 0.64f), Offset(ox + w * 0.44f, oy + h * 0.79f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(skinColor, Offset(ox + w * 0.68f, oy + h * 0.63f), Offset(ox + w * 0.71f, oy + h * 0.79f), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)

    // Expressive turret eye
    val eyeCenter = Offset(ox + w * 0.78f, oy + h * 0.42f)
    val eyeR = h * 0.095f
    drawCircle(Color(0xFF0A1620), radius = eyeR, center = eyeCenter)
    drawCircle(Color.White.copy(alpha = 0.92f), radius = eyeR * 0.72f, center = eyeCenter)
    val pupil = Offset(
        eyeCenter.x + cos(eyeAngleRad) * eyeR * 0.28f,
        eyeCenter.y + sin(eyeAngleRad) * eyeR * 0.22f
    )
    drawCircle(Color(0xFF071017), radius = eyeR * 0.34f, center = pupil)
    drawCircle(Color.White, radius = eyeR * 0.12f, center = pupil + Offset(-1.5f, -1.5f))
}
