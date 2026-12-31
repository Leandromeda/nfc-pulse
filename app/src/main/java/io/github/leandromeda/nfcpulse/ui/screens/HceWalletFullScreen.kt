package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.HceProfile
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import io.github.leandromeda.nfcpulse.ui.theme.PulseTealGlow
import kotlinx.coroutines.delay

/**
 * Full-screen digital-wallet-style HCE emulation view (inspired by Google Wallet / Samsung Wallet / Apple Pay).
 * Opens automatically when launching a virtual card from a Home Screen shortcut, or manually via "Modo Carteira".
 */
@Composable
fun HceWalletFullScreen(
    profile: HceProfile,
    hceEnabled: Boolean,
    latestApdu: ApduExchange?,
    onToggleHce: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val cardEnterScale = remember { Animatable(0.86f) }
    var initialLogId by remember { mutableStateOf(latestApdu?.id) }
    var readerDetectedPulse by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cardEnterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    LaunchedEffect(latestApdu?.id) {
        val currentId = latestApdu?.id
        if (currentId != null && currentId != initialLogId) {
            initialLogId = currentId
            readerDetectedPulse = true
            delay(2600)
            readerDetectedPulse = false
        }
    }

    val inf = rememberInfiniteTransition(label = "walletAnim")
    val wave1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "wave1"
    )
    val wave2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, delayMillis = 660, easing = LinearEasing)),
        label = "wave2"
    )
    val wave3 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, delayMillis = 1320, easing = LinearEasing)),
        label = "wave3"
    )
    val shimmer by inf.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing)),
        label = "shimmer"
    )
    val breathe by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )

    val cardGradient = remember(profile.mode, profile.recordKind) {
        when {
            profile.mode == "CUSTOM_AID" -> listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFF1E1B4B))
            profile.recordKind == RecordKind.URL -> listOf(Color(0xFF0F3D5E), Color(0xFF0284C7), Color(0xFF0C2340))
            profile.recordKind == RecordKind.TEXT -> listOf(Color(0xFF064E3B), Color(0xFF0D9488), Color(0xFF052E2B))
            else -> listOf(Color(0xFF1E293B), Color(0xFF0F766E), Color(0xFF0B1324))
        }
    }
    val accentColor = when {
        readerDetectedPulse -> PulseEmerald
        hceEnabled -> PulseTealGlow
        else -> PulseAmber
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF050912), Color(0xFF0B1424), Color(0xFF04070E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Soft ambient radial glow behind the contactless reader + card
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = if (hceEnabled) 0.18f else 0.08f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.34f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width / 2f, size.height * 0.34f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Close / App + Live Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f)
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar carteira", tint = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .scale(if (hceEnabled) breathe else 1f)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        SingleLineText(
                            text = when {
                                readerDetectedPulse -> "LEITOR DETECTADO"
                                hceEnabled -> "NFC ATIVO"
                                else -> "EMULAÇÃO PAUSADA"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Center Stack: Wallet Contactless Pulse + Realistic 3D Virtual Card
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Google/Apple Wallet style radiating contactless ripple
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        if (hceEnabled) {
                            listOf(wave1, wave2, wave3).forEach { progress ->
                                drawCircle(
                                    color = accentColor.copy(alpha = (1f - progress) * 0.52f),
                                    radius = size.minDimension * (0.20f + 0.30f * progress),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.6.dp.toPx() * (1f - progress * 0.45f))
                                )
                            }
                        }
                        drawCircle(
                            color = accentColor.copy(alpha = if (hceEnabled) 0.16f else 0.08f),
                            radius = 27.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = accentColor.copy(alpha = if (hceEnabled) 0.65f else 0.35f),
                            radius = 27.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(1.8.dp.toPx())
                        )
                    }
                    Icon(
                        imageVector = if (readerDetectedPulse) Icons.Rounded.CheckCircle else Icons.Rounded.Contactless,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(30.dp)
                            .scale(if (hceEnabled) breathe else 1f)
                    )
                }

                Spacer(Modifier.height(6.dp))
                SingleLineText(
                    text = when {
                        readerDetectedPulse -> "Transação NFC concluída!"
                        hceEnabled -> "Aproxime do leitor"
                        else -> "Toque em Retomar para emular"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hceEnabled) "Segure a traseira do aparelho próxima ao leitor NFC"
                    else "A emulação HCE está pausada no momento",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                // Realistic ISO/IEC 7810 ID-1 Virtual Card (1.586:1 aspect ratio)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.586f)
                        .scale(cardEnterScale.value)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = accentColor,
                            spotColor = accentColor
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(cardGradient))
                ) {
                    // Card metallic shimmer, decorative RF arcs, EMV gold chip & glossy border
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle concentric geometric rings on card background
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.height * 0.85f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f),
                            style = Stroke(1.5.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.height * 0.58f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f),
                            style = Stroke(1.2.dp.toPx())
                        )

                        // Holographic shimmer sweep across card face
                        if (hceEnabled) {
                            val sx = size.width * shimmer
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.16f),
                                        PulseTealGlow.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sx - size.width * 0.35f, 0f),
                                    end = Offset(sx + size.width * 0.18f, size.height)
                                )
                            )
                        }

                        // Realistic golden EMV contact chip on left-middle
                        val chipW = 46.dp.toPx()
                        val chipH = 34.dp.toPx()
                        val chipLeft = 22.dp.toPx()
                        val chipTop = size.height * 0.36f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFF59E0B))
                            ),
                            topLeft = Offset(chipLeft, chipTop),
                            size = Size(chipW, chipH),
                            cornerRadius = CornerRadius(6.dp.toPx())
                        )
                        val lineCol = Color(0xFF78350F).copy(alpha = 0.55f)
                        drawLine(lineCol, Offset(chipLeft, chipTop + chipH * 0.35f), Offset(chipLeft + chipW, chipTop + chipH * 0.35f), 1.dp.toPx())
                        drawLine(lineCol, Offset(chipLeft, chipTop + chipH * 0.65f), Offset(chipLeft + chipW, chipTop + chipH * 0.65f), 1.dp.toPx())
                        drawLine(lineCol, Offset(chipLeft + chipW * 0.35f, chipTop), Offset(chipLeft + chipW * 0.35f, chipTop + chipH), 1.dp.toPx())
                        drawLine(lineCol, Offset(chipLeft + chipW * 0.65f, chipTop), Offset(chipLeft + chipW * 0.65f, chipTop + chipH), 1.dp.toPx())

                        // Contactless symbol on right side of chip row
                        val waveCx = size.width - 34.dp.toPx()
                        val waveCy = chipTop + chipH / 2f
                        listOf(7.dp.toPx(), 12.dp.toPx(), 17.dp.toPx()).forEach { r ->
                            val arc = Path().apply {
                                moveTo(waveCx - r * 0.3f, waveCy - r * 0.72f)
                                quadraticTo(waveCx + r * 0.48f, waveCy, waveCx - r * 0.3f, waveCy + r * 0.72f)
                            }
                            drawPath(
                                path = arc,
                                color = Color.White.copy(alpha = 0.78f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Crisp outer rim (turns emerald on reader detection)
                        drawRoundRect(
                            color = if (readerDetectedPulse) PulseEmerald else Color.White.copy(alpha = 0.28f),
                            cornerRadius = CornerRadius(22.dp.toPx()),
                            style = Stroke(width = if (readerDetectedPulse) 2.5.dp.toPx() else 1.2.dp.toPx())
                        )
                    }

                    // Card Typography Overlay
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NFC PULSE",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.28f)
                            ) {
                                SingleLineText(
                                    text = if (profile.mode == "CUSTOM_AID") "CUSTOM AID" else "TYPE 4 NDEF",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PulseTealGlow
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SingleLineText(
                                text = profile.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (profile.mode == "CUSTOM_AID") {
                                    "AID F04E464350554C5345 • ${profile.customHexPayload.ifBlank { profile.primaryValue }}"
                                } else {
                                    "${profile.recordKind.titlePt} • ${profile.primaryValue}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Live APDU detection pill when a reader taps
                AnimatedVisibility(
                    visible = readerDetectedPulse && latestApdu != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PulseEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PulseEmerald, modifier = Modifier.size(18.dp))
                            SingleLineText(
                                text = "Leitor respondeu • SW=${latestApdu?.statusWord ?: "9000"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PulseEmerald
                            )
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onToggleHce(!hceEnabled) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hceEnabled) Color(0xFF1E293B) else PulseTeal,
                        contentColor = if (hceEnabled) Color.White else Color(0xFF041016)
                    ),
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (hceEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    SingleLineText(if (hceEnabled) "Pausar NFC" else "Retomar NFC")
                }

                OutlinedButton(
                    onClick = onClose,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    SingleLineText("Abrir App", color = PulseSky)
                }
            }
        }
    }
}
