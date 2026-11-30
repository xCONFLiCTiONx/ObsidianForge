package cc.xconflictionx.obsidianforge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ForgeColors {
    val Background = Color(0xFF121214)
    val NavSurface = Color(0xFF151518)
    val CardSurface = Color(0xFF1A1A1E)
    val RaisedSurface = Color(0xFF222227)
    val Border = Color(0xFF2C2C33)
    val BorderHover = Color(0xFF52525B)

    val Orange = Color(0xFFF38020)
    val OrangeBright = Color(0xFFFAAD3F)
    val OrangeContainer = Color(0xFF2B1B0E)

    val Success = Color(0xFF22C55E)
    val SuccessContainer = Color(0xFF0E2918)
    val Danger = Color(0xFFEF4444)
    val DangerContainer = Color(0xFF331417)

    val TextPrimary = Color(0xFFF4F4F5)
    val TextMuted = Color(0xFFA1A1AA)
    val TextSubtle = Color(0xFF71717A)
}

private val ObsidianColorScheme = darkColorScheme(
    primary = ForgeColors.Orange,
    onPrimary = ForgeColors.Background,
    primaryContainer = ForgeColors.OrangeContainer,
    onPrimaryContainer = ForgeColors.OrangeBright,
    secondary = ForgeColors.OrangeBright,
    onSecondary = ForgeColors.Background,
    background = ForgeColors.Background,
    onBackground = ForgeColors.TextPrimary,
    surface = ForgeColors.CardSurface,
    onSurface = ForgeColors.TextPrimary,
    surfaceVariant = ForgeColors.RaisedSurface,
    onSurfaceVariant = ForgeColors.TextMuted,
    outline = ForgeColors.Border,
    error = ForgeColors.Danger,
    onError = ForgeColors.TextPrimary
)

private val ObsidianTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun ObsidianForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = ObsidianTypography,
        content = content
    )
}
