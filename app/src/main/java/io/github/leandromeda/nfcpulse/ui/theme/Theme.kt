package io.github.leandromeda.nfcpulse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.leandromeda.nfcpulse.domain.model.ThemeMode

val PulseTeal = Color(0xFF00D4C4)
val PulseTealDeep = Color(0xFF007A70)
val PulseTealGlow = Color(0xFF5CFCEB)
val PulseSky = Color(0xFF38BDF8)
val PulseCobalt = Color(0xFF2563EB)
val PulseAmber = Color(0xFFF59E0B)
val PulseEmerald = Color(0xFF10B981)
val PulseCoral = Color(0xFFEF4444)

private val DarkColors = darkColorScheme(
    primary = PulseTeal,
    onPrimary = Color(0xFF00201D),
    primaryContainer = Color(0xFF004F48),
    onPrimaryContainer = Color(0xFF7AF8EC),
    secondary = PulseSky,
    onSecondary = Color(0xFF002333),
    secondaryContainer = Color(0xFF0C364D),
    onSecondaryContainer = Color(0xFFC2EBFF),
    tertiary = PulseAmber,
    onTertiary = Color(0xFF291800),
    tertiaryContainer = Color(0xFF472C00),
    onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF081118),
    onBackground = Color(0xFFE6EFF5),
    surface = Color(0xFF0D1720),
    onSurface = Color(0xFFE6EFF5),
    surfaceVariant = Color(0xFF162330),
    onSurfaceVariant = Color(0xFF9FB2C2),
    surfaceContainerLow = Color(0xFF0F1A24),
    surfaceContainer = Color(0xFF13202C),
    surfaceContainerHigh = Color(0xFF192938),
    outline = Color(0xFF2A3D4F),
    outlineVariant = Color(0xFF1E2E3D),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3A0005),
    errorContainer = Color(0xFF5C1117),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColors = lightColorScheme(
    primary = PulseTealDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F7F2),
    onPrimaryContainer = Color(0xFF002A26),
    secondary = PulseCobalt,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E9FF),
    onSecondaryContainer = Color(0xFF001C3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7C2),
    onTertiaryContainer = Color(0xFF331500),
    background = Color(0xFFF3F7FA),
    onBackground = Color(0xFF0E1B24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0E1B24),
    surfaceVariant = Color(0xFFE4ECF2),
    onSurfaceVariant = Color(0xFF475B6B),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFEEF4F8),
    surfaceContainerHigh = Color(0xFFE2EBF2),
    outline = Color(0xFFB8C7D4),
    outlineVariant = Color(0xFFD5E0E8),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF450A0A)
)

val NfcPulseTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun NfcPulseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = NfcPulseTypography,
        content = content
    )
}
