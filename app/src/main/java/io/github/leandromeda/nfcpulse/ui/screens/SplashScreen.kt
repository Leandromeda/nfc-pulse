package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobLilac
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobPink
import io.github.leandromeda.nfcpulse.ui.components.drawMorphMascot
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import io.github.leandromeda.nfcpulse.ui.theme.PulseTealGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-tech animated splash screen (~3.5s, tap anywhere to skip):
 * Cyber PCB traces, counter-rotating RF HUD arcs, 13.56 MHz radar sweep,
 * inductive coil trace, holographic mascot emergence, and live boot telemetry.
 */
@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
    val gridAlpha = remember { Animatable(0f) }
    val circuitProgress = remember { Animatable(0f) }
    val coilProgress = remember { Animatable(0f) }
    val radarAngle = remember { Animatable(0f) }
    val hudRotation = remember { Animatable(0f) }
    val mascotScale = remember { Animatable(0.15f) }
    val mascotWobble = remember { Animatable(-1f) }
    val pulseRing1 = remember { Animatable(0f) }
    val pulseRing2 = remember { Animatable(0f) }
    val pulseRing3 = remember { Animatable(0f) }
    val bootProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { gridAlpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        launch { circuitProgress.animateTo(1f, tween(1350, easing = FastOutSlowInEasing)) }
        launch {
            delay(250)
            coilProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        launch { radarAngle.animateTo(720f, tween(3400, easing = LinearEasing)) }
        launch { hudRotation.animateTo(240f, tween(3400, easing = LinearEasing)) }
        launch {
            delay(520)
            mascotScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            delay(500)
            mascotWobble.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            mascotWobble.animateTo(-0.7f, tween(650, easing = FastOutSlowInEasing))
            mascotWobble.animateTo(0.5f, tween(650, easing = FastOutSlowInEasing))
            mascotWobble.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
        }
        launch { delay(400); pulseRing1.animateTo(1f, tween(1300, easing = LinearEasing)) }
        launch { delay(1150); pulseRing2.animateTo(1f, tween(1300, easing = LinearEasing)) }
        launch { delay(1900); pulseRing3.animateTo(1f, tween(1300, easing = LinearEasing)) }
        launch { delay(650); textAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch { delay(150); bootProgress.animateTo(1f, tween(3000, easing = FastOutSlowInEasing)) }

        delay(3350)
        exitAlpha.animateTo(0f, tween(320))
        onFinished()
    }

    val telemetryLine = when {
        bootProgress.value < 0.34f -> "RF FIELD 13.56 MHz • CALIBRATING..."
        bootProgress.value < 0.68f -> "ISO 14443 / NDEF / HCE / BLE • SYNC"
        bootProgress.value < 0.94f -> "CHAMELEON ULTRA & LF 125 kHz • READY"
        else -> "NFC PULSE ENGINE • ONLINE [9000]"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF13293D), Color(0xFF07111C), Color(0xFF03070C)),
                    radius = 1100f
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Fullscreen cyber tech grid & PCB circuit traces converging on center
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gAlpha = gridAlpha.value
            val step = 36.dp.toPx()
            val gridColor = PulseTeal.copy(alpha = 0.055f * gAlpha)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            // 4 symmetrical PCB traces drawing inward with glowing data pulses
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val cp = circuitProgress.value
            val traceSpecs = listOf(
                listOf(Offset(0f, cy - 160.dp.toPx()), Offset(cx - 110.dp.toPx(), cy - 160.dp.toPx()), Offset(cx - 72.dp.toPx(), cy - 92.dp.toPx())),
                listOf(Offset(size.width, cy - 160.dp.toPx()), Offset(cx + 110.dp.toPx(), cy - 160.dp.toPx()), Offset(cx + 72.dp.toPx(), cy - 92.dp.toPx())),
                listOf(Offset(0f, cy + 165.dp.toPx()), Offset(cx - 118.dp.toPx(), cy + 165.dp.toPx()), Offset(cx - 74.dp.toPx(), cy + 92.dp.toPx())),
                listOf(Offset(size.width, cy + 165.dp.toPx()), Offset(cx + 118.dp.toPx(), cy + 165.dp.toPx()), Offset(cx + 74.dp.toPx(), cy + 92.dp.toPx()))
            )
            traceSpecs.forEach { pts ->
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    lineTo(pts[1].x, pts[1].y)
                    lineTo(pts[2].x, pts[2].y)
                }
                val pm = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                pm.getSegment(0f, pm.length * cp, seg, true)
                drawPath(
                    path = seg,
                    color = PulseSky.copy(alpha = 0.28f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                if (cp > 0.05f && cp < 0.99f) {
                    val headPos = pm.getPosition(pm.length * cp)
                    drawCircle(PulseTealGlow.copy(alpha = 0.85f), radius = 3.5.dp.toPx(), center = headPos)
                } else if (cp >= 0.99f) {
                    drawCircle(PulseTeal.copy(alpha = 0.65f), radius = 3.dp.toPx(), center = pts.last())
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            // Tech HUD Emblem + Radar Sweep + Inductive Coil + Mascot
            Canvas(modifier = Modifier.size(250.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val minD = size.minDimension

                // 3 sequential expanding electromagnetic splash ripples
                listOf(pulseRing1.value, pulseRing2.value, pulseRing3.value).forEach { p ->
                    if (p > 0f && p < 1f) {
                        drawCircle(
                            color = PulseTeal.copy(alpha = (1f - p) * 0.50f),
                            radius = minD * (0.20f + 0.30f * p),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.6.dp.toPx() * (1f - p * 0.5f))
                        )
                    }
                }

                // Rotating RF radar sweep wedge
                rotate(degrees = radarAngle.value, pivot = Offset(cx, cy)) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.96f to PulseTealGlow.copy(alpha = 0.28f),
                            1.0f to PulseTealGlow.copy(alpha = 0.60f),
                            center = Offset(cx, cy)
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = Offset(cx - minD * 0.44f, cy - minD * 0.44f),
                        size = Size(minD * 0.88f, minD * 0.88f)
                    )
                }

                // Outer HUD segmented ring rotating clockwise
                rotate(degrees = hudRotation.value, pivot = Offset(cx, cy)) {
                    val outerR = minD * 0.44f
                    val arcTopLeft = Offset(cx - outerR, cy - outerR)
                    val arcSize = Size(outerR * 2f, outerR * 2f)
                    for (i in 0 until 4) {
                        drawArc(
                            color = if (i % 2 == 0) PulseTeal.copy(alpha = 0.55f) else PulseSky.copy(alpha = 0.45f),
                            startAngle = i * 90f + 12f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Precision degree tick marks around outer HUD ring
                    for (deg in 0 until 360 step 15) {
                        val rad = deg * (PI / 180.0)
                        val inner = outerR - (if (deg % 45 == 0) 6.dp.toPx() else 3.dp.toPx())
                        val p1 = Offset(cx + (cos(rad) * inner).toFloat(), cy + (sin(rad) * inner).toFloat())
                        val p2 = Offset(cx + (cos(rad) * outerR).toFloat(), cy + (sin(rad) * outerR).toFloat())
                        drawLine(PulseTeal.copy(alpha = 0.25f), p1, p2, strokeWidth = 1.dp.toPx())
                    }
                }

                // Counter-rotating dashed holographic inner ring
                rotate(degrees = -hudRotation.value * 1.4f, pivot = Offset(cx, cy)) {
                    drawCircle(
                        color = MorphBlobPink.copy(alpha = 0.42f),
                        radius = minD * 0.35f,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }

                // Ambient core glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PulseTeal.copy(alpha = 0.25f), MorphBlobLilac.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = minD * 0.36f
                    ),
                    radius = minD * 0.36f,
                    center = Offset(cx, cy)
                )

                // Inductive NFC coil rounded square traced smoothly
                val boxSize = minD * 0.48f
                val half = boxSize / 2f
                val coilPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = cx - half,
                            top = cy - half,
                            right = cx + half,
                            bottom = cy + half,
                            cornerRadius = CornerRadius(22.dp.toPx())
                        )
                    )
                }
                val coilMeasure = PathMeasure().apply { setPath(coilPath, false) }
                val drawnCoil = Path()
                coilMeasure.getSegment(0f, coilMeasure.length * coilProgress.value, drawnCoil, true)
                drawPath(
                    path = drawnCoil,
                    brush = Brush.linearGradient(listOf(PulseTealGlow, PulseTeal, PulseSky, MorphBlobPink)),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Cute squishy Ditto-like mascot popping joyfully inside the NFC coil!
                drawMorphMascot(
                    center = Offset(cx, cy + 2.dp.toPx()),
                    radius = minD * 0.16f * mascotScale.value,
                    wobble = mascotWobble.value,
                    bodyColor = MorphBlobPink,
                    outlineColor = MorphBlobLilac
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(textAlpha.value)
            ) {
                Text(
                    text = "NFC Pulse",
                    color = Color(0xFFF0FAFC),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "NFC & RFID • HF 13,56 MHz / LF 125 kHz",
                    color = PulseTeal.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Tech boot progress bar + live RF telemetry readout
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A1926).copy(alpha = 0.85f),
                    modifier = Modifier.width(268.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = telemetryLine,
                                color = if (bootProgress.value >= 0.94f) PulseEmerald else PulseTealGlow,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Text(
                                text = "${(bootProgress.value * 100).toInt()}%",
                                color = PulseSky,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.10f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bootProgress.value.coerceIn(0.02f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(PulseTeal, PulseSky, MorphBlobPink))
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "por @Leandromeda",
                    color = Color(0xFF7B93A6),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}
