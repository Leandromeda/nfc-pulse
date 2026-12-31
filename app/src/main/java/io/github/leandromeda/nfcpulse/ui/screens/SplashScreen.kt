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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobLilac
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobPink
import io.github.leandromeda.nfcpulse.ui.components.drawMorphMascot
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import io.github.leandromeda.nfcpulse.ui.theme.PulseTealGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
    val coilProgress = remember { Animatable(0f) }
    val mascotScale = remember { Animatable(0.2f) }
    val mascotWobble = remember { Animatable(-1f) }
    val pulseRing1 = remember { Animatable(0f) }
    val pulseRing2 = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { coilProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch {
            delay(140)
            mascotScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch {
            mascotWobble.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            mascotWobble.animateTo(-0.4f, tween(600, easing = FastOutSlowInEasing))
        }
        launch { delay(250); pulseRing1.animateTo(1f, tween(1100, easing = LinearEasing)) }
        launch { delay(550); pulseRing2.animateTo(1f, tween(1100, easing = LinearEasing)) }
        launch { delay(480); textAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        delay(1800)
        exitAlpha.animateTo(0f, tween(280))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF102A36), Color(0xFF08131B), Color(0xFF050B10)),
                    radius = 900f
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(modifier = Modifier.size(215.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Expanding electromagnetic splash ripples
                listOf(pulseRing1.value, pulseRing2.value).forEach { p ->
                    if (p > 0f && p < 1f) {
                        drawCircle(
                            color = PulseTeal.copy(alpha = (1f - p) * 0.48f),
                            radius = size.minDimension * (0.20f + 0.34f * p),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx() * (1f - p * 0.5f))
                        )
                    }
                }

                // Ambient glow behind emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PulseTeal.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.40f
                    ),
                    radius = size.minDimension * 0.40f,
                    center = Offset(cx, cy)
                )

                // Inductive coil outer rounded square traced smoothly
                val boxSize = size.minDimension * 0.50f
                val half = boxSize / 2f
                val coilPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = cx - half,
                            top = cy - half,
                            right = cx + half,
                            bottom = cy + half,
                            cornerRadius = CornerRadius(20.dp.toPx())
                        )
                    )
                }
                val coilMeasure = PathMeasure().apply { setPath(coilPath, false) }
                val drawnCoil = Path()
                coilMeasure.getSegment(0f, coilMeasure.length * coilProgress.value, drawnCoil, true)
                drawPath(
                    path = drawnCoil,
                    brush = Brush.linearGradient(listOf(PulseTealGlow, PulseTeal, PulseSky)),
                    style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Cute squishy Ditto-like mascot popping joyfully inside the NFC coil!
                drawMorphMascot(
                    center = Offset(cx, cy + 2.dp.toPx()),
                    radius = size.minDimension * 0.17f * mascotScale.value,
                    wobble = mascotWobble.value,
                    bodyColor = MorphBlobPink,
                    outlineColor = MorphBlobLilac
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(textAlpha.value)
            ) {
                Text(
                    text = "NFC Pulse",
                    color = Color(0xFFF0FAFC),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Suite Completa de Engenharia NFC",
                    color = PulseTeal.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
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
