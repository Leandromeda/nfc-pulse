package io.github.leandromeda.nfcpulse.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
 * Polished animated Chameleon mascot whose skin shifts cohesively to the active slot/mode,
 * with organic curved silhouette, smooth coiled tail, grounded feet on branch, and expressive eye.
 */
@Composable
fun ChameleonMascotAnimation(
    isConnected: Boolean,
    isReaderMode: Boolean,
    activeSlot: Int,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val targetBody = when {
        !isConnected -> Color(0xFF4C6878)
        isReaderMode -> PulseAmber
        else -> ChameleonSlotPalette[activeSlot.coerceIn(0, 7)]
    }
    val targetShade = when {
        !isConnected -> Color(0xFF2F4552)
        isReaderMode -> Color(0xFFD97706)
        else -> ChameleonSlotPalette[activeSlot.coerceIn(0, 7)].copy(
            red = (ChameleonSlotPalette[activeSlot.coerceIn(0, 7)].red * 0.72f).coerceIn(0f, 1f),
            green = (ChameleonSlotPalette[activeSlot.coerceIn(0, 7)].green * 0.80f).coerceIn(0f, 1f),
            blue = (ChameleonSlotPalette[activeSlot.coerceIn(0, 7)].blue * 0.88f).coerceIn(0f, 1f)
        )
    }

    val skinColor by animateColorAsState(targetBody, tween(500, easing = FastOutSlowInEasing), label = "chameleonSkin")
    val shadeColor by animateColorAsState(targetShade, tween(500, easing = FastOutSlowInEasing), label = "chameleonShade")

    val inf = rememberInfiniteTransition(label = "chameleonHero")
    val breathe by inf.animateFloat(-1.8f, 1.8f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val eyeAngle by inf.animateFloat(-0.55f, 0.75f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eye")
    val rfWave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "rf")

    Canvas(modifier = modifier.size(width = size * 1.28f, height = size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle RF ripples behind curled tail when connected
        if (isConnected) {
            val tailCenter = Offset(w * 0.24f, h * 0.59f)
            for (i in 0..1) {
                val p = (rfWave + i * 0.5f) % 1f
                drawCircle(
                    color = skinColor.copy(alpha = (1f - p) * 0.42f),
                    radius = h * (0.11f + 0.24f * p),
                    center = tailCenter,
                    style = Stroke(2.2.dp.toPx())
                )
            }
        }

        // Branch perch
        val branchY = h * 0.81f
        drawLine(
            color = skinColor.copy(alpha = 0.30f),
            start = Offset(w * 0.14f, branchY),
            end = Offset(w * 0.88f, branchY),
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawRefinedChameleon(
            ox = 0f,
            oy = 0f,
            sw = w,
            sh = h,
            breatheOffsetY = breathe,
            branchY = branchY,
            skinColor = skinColor,
            shadeColor = shadeColor,
            eyeAngleRad = eyeAngle,
            showSmile = true
        )
    }
}

/**
 * Friendly Chameleon flicking an electromagnetic "tongue" straight out of its mouth
 * to capture an HF 13.56 MHz or LF 125 kHz card!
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
    val shadeColor by animateColorAsState(
        targetValue = if (isLfFrequency) Color(0xFFD97706) else Color(0xFF008F85),
        animationSpec = tween(400),
        label = "scanShade"
    )
    val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh
    val inf = rememberInfiniteTransition(label = "tongueScan")
    val cycle by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (isScanning) 1150 else 2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tongue"
    )

    Canvas(modifier = modifier.size(width = 276.dp, height = 118.dp)) {
        val w = this.size.width
        val h = this.size.height

        val ox = -w * 0.02f
        val oy = h * 0.02f
        val sw = w * 0.56f
        val sh = h * 0.94f
        val branchY = oy + sh * 0.82f

        // Exact mouth cavity coordinates matching drawRefinedChameleon snout
        val mouthX = ox + sw * 0.865f
        val mouthY = oy + sh * 0.545f

        // Branch under chameleon
        drawLine(
            color = skinColor.copy(alpha = 0.25f),
            start = Offset(ox + sw * 0.16f, branchY),
            end = Offset(ox + sw * 0.86f, branchY),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Right: Target RFID/NFC card
        val tagX = w * 0.72f
        val tagY = h * 0.27f
        val tagW = w * 0.23f
        val tagH = h * 0.46f
        drawRoundRect(surfaceVariant, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(10.dp.toPx()))
        drawRoundRect(skinColor, Offset(tagX, tagY), Size(tagW, tagH), CornerRadius(10.dp.toPx()), style = Stroke(2.2.dp.toPx()))
        drawCircle(skinColor.copy(alpha = 0.55f), radius = 6.dp.toPx(), center = Offset(tagX + tagW * 0.5f, tagY + tagH * 0.5f), style = Stroke(2.dp.toPx()))

        // Tongue drawn directly from inside mouth cavity to target card
        val reach = if (isScanning) cycle else cycle * 0.78f
        val targetX = tagX + tagW * 0.22f
        val tipX = mouthX + (targetX - mouthX) * reach
        val tipY = mouthY - sin(reach * PI).toFloat() * 6.dp.toPx()
        if (reach > 0.04f) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(skinColor, Color(0xFFFF6B9D))),
                start = Offset(mouthX - 6.dp.toPx(), mouthY),
                end = Offset(tipX, tipY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFF6B9D), radius = 5.2.dp.toPx(), center = Offset(tipX, tipY))
            if (reach > 0.84f) {
                drawCircle(skinColor.copy(alpha = 0.42f), radius = 12.dp.toPx(), center = Offset(tipX, tipY), style = Stroke(2.dp.toPx()))
            }
        }

        // Draw chameleon on top so tongue emerges seamlessly from mouth
        drawRefinedChameleon(
            ox = ox,
            oy = oy,
            sw = sw,
            sh = sh,
            breatheOffsetY = 0f,
            branchY = branchY,
            skinColor = skinColor,
            shadeColor = shadeColor,
            eyeAngleRad = 0.05f,
            showSmile = false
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
                border = if (isSelected) BorderStroke(1.8.dp, slotColor) else null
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
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape)) {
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

/**
 * Refined, cohesive vector chameleon illustration:
 * - Grounded bent legs gripping the branch (never floating or stabbing through)
 * - Smooth organic curved casque crest (no harsh triangle)
 * - Seamless rump-to-spiral tail
 * - Cohesive shading gradient & expressive well-proportioned chameleon eye + gentle smile
 */
private fun DrawScope.drawRefinedChameleon(
    ox: Float,
    oy: Float,
    sw: Float,
    sh: Float,
    breatheOffsetY: Float,
    branchY: Float,
    skinColor: Color,
    shadeColor: Color,
    eyeAngleRad: Float,
    showSmile: Boolean
) {
    val by = oy + breatheOffsetY

    // 1. Back (far) limbs drawn behind torso, firmly gripping the branch
    val backLegColor = shadeColor.copy(alpha = 0.85f)
    val limbWidth = (sw * 0.036f).coerceIn(3.5.dp.toPx(), 6.5.dp.toPx())
    val backRearLeg = Path().apply {
        moveTo(ox + sw * 0.45f, by + sh * 0.62f)
        quadraticTo(ox + sw * 0.41f, by + sh * 0.72f, ox + sw * 0.46f, branchY - 1.dp.toPx())
    }
    val backFrontLeg = Path().apply {
        moveTo(ox + sw * 0.66f, by + sh * 0.61f)
        quadraticTo(ox + sw * 0.71f, by + sh * 0.71f, ox + sw * 0.68f, branchY - 1.dp.toPx())
    }
    drawPath(backRearLeg, backLegColor, style = Stroke(limbWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(backFrontLeg, backLegColor, style = Stroke(limbWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // 2. Smooth spiral tail flowing organically from the lower back
    val tailPath = Path().apply {
        moveTo(ox + sw * 0.36f, by + sh * 0.61f)
        cubicTo(
            ox + sw * 0.16f, by + sh * 0.73f,
            ox + sw * 0.13f, by + sh * 0.46f,
            ox + sw * 0.25f, by + sh * 0.47f
        )
        cubicTo(
            ox + sw * 0.33f, by + sh * 0.48f,
            ox + sw * 0.31f, by + sh * 0.59f,
            ox + sw * 0.25f, by + sh * 0.58f
        )
    }
    drawPath(
        path = tailPath,
        brush = Brush.linearGradient(
            colors = listOf(shadeColor, skinColor),
            start = Offset(ox + sw * 0.14f, by + sh * 0.46f),
            end = Offset(ox + sw * 0.36f, by + sh * 0.66f)
        ),
        style = Stroke(width = (sw * 0.048f).coerceIn(4.5.dp.toPx(), 8.5.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 3. Organic arched chameleon torso + rounded casque head
    val bodyPath = Path().apply {
        moveTo(ox + sw * 0.33f, by + sh * 0.61f)
        // Smooth arched back
        cubicTo(
            ox + sw * 0.34f, by + sh * 0.28f,
            ox + sw * 0.58f, by + sh * 0.23f,
            ox + sw * 0.70f, by + sh * 0.33f
        )
        // Gentle rounded casque crest on top of head (smooth curve, no sharp spike)
        cubicTo(
            ox + sw * 0.74f, by + sh * 0.22f,
            ox + sw * 0.81f, by + sh * 0.23f,
            ox + sw * 0.84f, by + sh * 0.33f
        )
        // Rounded snout
        cubicTo(
            ox + sw * 0.90f, by + sh * 0.40f,
            ox + sw * 0.92f, by + sh * 0.49f,
            ox + sw * 0.87f, by + sh * 0.55f
        )
        // Chin and soft curved belly
        cubicTo(
            ox + sw * 0.80f, by + sh * 0.65f,
            ox + sw * 0.54f, by + sh * 0.68f,
            ox + sw * 0.33f, by + sh * 0.61f
        )
        close()
    }

    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(skinColor, shadeColor),
            startY = by + sh * 0.22f,
            endY = by + sh * 0.70f
        )
    )

    // Subtle soft belly highlight along bottom curve
    val bellyPath = Path().apply {
        moveTo(ox + sw * 0.40f, by + sh * 0.61f)
        quadraticTo(ox + sw * 0.62f, by + sh * 0.66f, ox + sw * 0.82f, by + sh * 0.57f)
    }
    drawPath(bellyPath, Color.White.copy(alpha = 0.16f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))

    // 4. Organic curved camouflage tiger-stripes matching the spine arch
    for (i in 0..2) {
        val sx = ox + sw * (0.44f + i * 0.085f)
        val stripe = Path().apply {
            moveTo(sx, by + sh * 0.34f)
            quadraticTo(sx + sw * 0.025f, by + sh * 0.45f, sx - sw * 0.015f, by + sh * 0.54f)
        }
        drawPath(stripe, Color.White.copy(alpha = 0.22f), style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round))
    }

    // 5. Foreground articulated legs with cute mitten toes gripping the branch
    val frontRearLeg = Path().apply {
        moveTo(ox + sw * 0.48f, by + sh * 0.61f)
        quadraticTo(ox + sw * 0.44f, by + sh * 0.72f, ox + sw * 0.49f, branchY - 1.dp.toPx())
    }
    val frontForeLeg = Path().apply {
        moveTo(ox + sw * 0.69f, by + sh * 0.60f)
        quadraticTo(ox + sw * 0.74f, by + sh * 0.70f, ox + sw * 0.71f, branchY - 1.dp.toPx())
    }
    drawPath(frontRearLeg, skinColor, style = Stroke(limbWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(frontForeLeg, skinColor, style = Stroke(limbWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Little mitten feet resting cleanly on the branch
    drawCircle(skinColor, radius = limbWidth * 0.62f, center = Offset(ox + sw * 0.49f, branchY - 1.dp.toPx()))
    drawCircle(skinColor, radius = limbWidth * 0.62f, center = Offset(ox + sw * 0.71f, branchY - 1.dp.toPx()))

    // 6. Expressive, well-proportioned chameleon turret eye
    val eyeCenter = Offset(ox + sw * 0.775f, by + sh * 0.425f)
    val eyeR = sh * 0.082f
    drawCircle(shadeColor, radius = eyeR * 1.18f, center = eyeCenter)
    drawCircle(Color(0xFFF3FAFC), radius = eyeR * 0.86f, center = eyeCenter)
    val pupil = Offset(
        eyeCenter.x + cos(eyeAngleRad) * eyeR * 0.28f,
        eyeCenter.y + sin(eyeAngleRad) * eyeR * 0.22f
    )
    drawCircle(Color(0xFF0B1620), radius = eyeR * 0.40f, center = pupil)
    drawCircle(Color.White, radius = eyeR * 0.14f, center = pupil + Offset(-eyeR * 0.14f, -eyeR * 0.14f))

    // 7. Gentle friendly smile contour on the snout
    if (showSmile) {
        val smile = Path().apply {
            moveTo(ox + sw * 0.81f, by + sh * 0.545f)
            quadraticTo(ox + sw * 0.855f, by + sh * 0.56f, ox + sw * 0.885f, by + sh * 0.525f)
        }
        drawPath(smile, Color(0xFF0B1620).copy(alpha = 0.65f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/**
 * Live 8-LED hardware preview strip simulating Chameleon Ultra's LED animation modes
 * (FULL, MINIMAL, SYMMETRIC, NONE) in real time inside the Config tab!
 */
@Composable
fun ChameleonLedModePreviewAnimation(
    mode: io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "chameleonLedPreview")
    val wave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "wave")
    val breathe by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        // Sleek dark Chameleon LED strip housing
        drawRoundRect(
            color = Color(0xFF141B24),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(12.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(12.dp.toPx()),
            style = Stroke(1.dp.toPx())
        )

        val padX = 20.dp.toPx()
        val span = (size.width - padX * 2f).coerceAtLeast(1f)
        val cy = size.height / 2f

        for (i in 0 until 8) {
            val x = padX + (span * i / 7f)
            val ledColor = ChameleonSlotPalette[i]
            val intensity = when (mode) {
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode.FULL -> {
                    val pos = wave * 14f
                    val sweepIdx = if (pos <= 7f) pos else 14f - pos
                    val dist = kotlin.math.abs(i - sweepIdx)
                    (1f - dist / 2.6f).coerceIn(0.18f, 1f)
                }
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode.SYMMETRIC -> {
                    val distFromCenter = kotlin.math.abs(i - 3.5f)
                    val targetRadius = wave * 4.2f
                    val diff = kotlin.math.abs(distFromCenter - targetRadius)
                    (1f - diff / 1.5f).coerceIn(0.15f, 1f)
                }
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode.MINIMAL -> {
                    if (i == 0) 0.35f + 0.65f * breathe else 0.10f
                }
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode.NONE -> 0.08f
            }

            if (intensity > 0.25f) {
                drawCircle(
                    color = ledColor.copy(alpha = intensity * 0.36f),
                    radius = (6f + 4.5f * intensity).dp.toPx(),
                    center = Offset(x, cy)
                )
            }
            drawCircle(
                color = if (intensity <= 0.12f) Color.Gray.copy(alpha = 0.28f) else ledColor.copy(alpha = intensity),
                radius = 4.5.dp.toPx(),
                center = Offset(x, cy)
            )
        }
    }
}
