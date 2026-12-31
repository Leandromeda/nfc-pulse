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
import androidx.compose.ui.geometry.Size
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
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import io.github.leandromeda.nfcpulse.ui.theme.PulseTealGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
    val coilProgress = remember { Animatable(0f) }
    val nWaveProgress = remember { Animatable(0f) }
    val pulseRing1 = remember { Animatable(0f) }
    val pulseRing2 = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val textAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            coilProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            nWaveProgress.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch {
            delay(250)
            pulseRing1.animateTo(1f, tween(1100, easing = LinearEasing))
        }
        launch {
            delay(550)
            pulseRing2.animateTo(1f, tween(1100, easing = LinearEasing))
        }
        launch {
            delay(500)
            textAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        delay(1750)
        exitAlpha.animateTo(0f, tween(280))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E2933), Color(0xFF08131B), Color(0xFF050B10)),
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
            Canvas(modifier = Modifier.size(210.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val scale = logoScale.value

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
                        colors = listOf(PulseTeal.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.38f
                    ),
                    radius = size.minDimension * 0.38f,
                    center = Offset(cx, cy)
                )

                // Inductive coil outer rounded square traced smoothly
                val boxSize = size.minDimension * 0.46f * scale
                val half = boxSize / 2f
                val coilPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = cx - half,
                            top = cy - half,
                            right = cx + half,
                            bottom = cy + half,
                            cornerRadius = CornerRadius(18.dp.toPx())
                        )
                    )
                }
                val coilMeasure = PathMeasure().apply { setPath(coilPath, false) }
                val drawnCoil = Path()
                coilMeasure.getSegment(0f, coilMeasure.length * coilProgress.value, drawnCoil, true)
                drawPath(
                    path = drawnCoil,
                    brush = Brush.linearGradient(listOf(PulseTealGlow, PulseTeal, PulseSky)),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Inner stylized NFC N-pulse path
                val nPath = Path().apply {
                    val left = cx - half * 0.46f
                    val right = cx + half * 0.46f
                    val top = cy - half * 0.44f
                    val bottom = cy + half * 0.44f
                    moveTo(left, bottom)
                    lineTo(left, top)
                    lineTo(right, bottom)
                    lineTo(right, top)
                }
                val nMeasure = PathMeasure().apply { setPath(nPath, false) }
                val drawnN = Path()
                nMeasure.getSegment(0f, nMeasure.length * nWaveProgress.value, drawnN, true)
                drawPath(
                    path = drawnN,
                    brush = Brush.linearGradient(listOf(Color.White, PulseTealGlow, PulseSky)),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Central energy core node
                if (nWaveProgress.value > 0.45f) {
                    val coreAlpha = ((nWaveProgress.value - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    drawCircle(
                        color = PulseTealGlow.copy(alpha = coreAlpha),
                        radius = 6.dp.toPx() * coreAlpha,
                        center = Offset(cx, cy)
                    )
                }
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
