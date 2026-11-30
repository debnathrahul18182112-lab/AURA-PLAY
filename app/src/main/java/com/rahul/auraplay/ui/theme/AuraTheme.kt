package com.rahul.auraplay.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.rahul.auraplay.data.AuraThemeMode

val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.Medium),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold)
)

val OrbitronFontFamily = FontFamily(
    Font(R.font.orbitron, FontWeight.Normal),
    Font(R.font.orbitron, FontWeight.Medium),
    Font(R.font.orbitron, FontWeight.Bold)
)

val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal),
    Font(R.font.cinzel, FontWeight.Medium),
    Font(R.font.cinzel, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

@Immutable
data class AuraThemeTokens(
    val mode: AuraThemeMode,
    val appBackground: Color,
    val appSurface: Color,
    val appSurfaceElevated: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val overlayBackdrop: Color,
    val panelBackground: Color,
    val panelBorder: Color,
    val panelCornerRadius: Dp,
    val panelOuterMargin: Dp,
    val panelBorderWidth: Dp,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val seekBarStart: Color,
    val seekBarEnd: Color,
    val seekBarGlow: Color,
    val iconPrimary: Color,
    val iconMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val playButtonContainer: Color,
    val playButtonContent: Color,
    val hudContainer: Color,
    val hudBorder: Color,
    val showCyberBrackets: Boolean,
    val showAmbientAura: Boolean,
    val displayFont: FontFamily,
    val bodyFont: FontFamily,
    val monoFont: FontFamily
) {
    val seekBarBrush: Brush
        get() = Brush.horizontalGradient(listOf(seekBarStart, seekBarEnd))

    val appBackgroundBrush: Brush
        get() = when (mode) {
            AuraThemeMode.GLASSMORPHISM -> Brush.verticalGradient(
                listOf(Color(0xFF141728), Color(0xFF0A0B12), Color(0xFF07080D))
            )
            AuraThemeMode.OLED_MINIMAL -> Brush.verticalGradient(
                listOf(Color(0xFF000000), Color(0xFF000000))
            )
            AuraThemeMode.NEON_CYBER -> Brush.verticalGradient(
                listOf(Color(0xFF030B05), Color(0xFF020604), Color(0xFF010402))
            )
            AuraThemeMode.AMBIENT_CINEMA -> Brush.verticalGradient(
                listOf(Color(0xFF190C06), Color(0xFF0C0806), Color(0xFF060505))
            )
        }
}

fun auraTokensFor(mode: AuraThemeMode): AuraThemeTokens = when (mode) {
    AuraThemeMode.GLASSMORPHISM -> AuraThemeTokens(
        mode = mode,
        appBackground = Color(0xFF0A0B12),
        appSurface = Color(0xFF121524),
        appSurfaceElevated = Color(0xFF1A1E33),
        cardBackground = Color(0x14FFFFFF),
        cardBorder = Color(0x24FFFFFF),
        overlayBackdrop = Color(0x520A0A12),
        panelBackground = Color(0xCC121422),
        panelBorder = Color(0x2BFFFFFF),
        panelCornerRadius = 24.dp,
        panelOuterMargin = 14.dp,
        panelBorderWidth = 1.dp,
        accentPrimary = Color(0xFF00F2FE),
        accentSecondary = Color(0xFF4FACFE),
        seekBarStart = Color(0xFF00F2FE),
        seekBarEnd = Color(0xFF4FACFE),
        seekBarGlow = Color(0x8800F2FE),
        iconPrimary = Color(0xFFFFFFFF),
        iconMuted = Color(0xFFB4BCD0),
        textPrimary = Color(0xFFF6F8FF),
        textSecondary = Color(0xFF9EA6BC),
        playButtonContainer = Color(0xFFFFFFFF),
        playButtonContent = Color(0xFF08090F),
        hudContainer = Color(0xD90B0D18),
        hudBorder = Color(0x2EFFFFFF),
        showCyberBrackets = false,
        showAmbientAura = false,
        displayFont = PoppinsFontFamily,
        bodyFont = PoppinsFontFamily,
        monoFont = JetBrainsMonoFontFamily
    )

    AuraThemeMode.OLED_MINIMAL -> AuraThemeTokens(
        mode = mode,
        appBackground = Color(0xFF000000),
        appSurface = Color(0xFF000000),
        appSurfaceElevated = Color(0xFF0D0D0D),
        cardBackground = Color(0xFF060606),
        cardBorder = Color(0xFF222222),
        overlayBackdrop = Color(0x40000000),
        panelBackground = Color(0xF0000000),
        panelBorder = Color(0xFF242424),
        panelCornerRadius = 0.dp,
        panelOuterMargin = 0.dp,
        panelBorderWidth = 1.dp,
        accentPrimary = Color(0xFFFFFFFF),
        accentSecondary = Color(0xFFB0B0B0),
        seekBarStart = Color(0xFFFFFFFF),
        seekBarEnd = Color(0xFFFFFFFF),
        seekBarGlow = Color.Transparent,
        iconPrimary = Color(0xFFFFFFFF),
        iconMuted = Color(0xFF888888),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF888888),
        playButtonContainer = Color(0xFFFFFFFF),
        playButtonContent = Color(0xFF000000),
        hudContainer = Color(0xF2000000),
        hudBorder = Color(0xFF262626),
        showCyberBrackets = false,
        showAmbientAura = false,
        displayFont = PoppinsFontFamily,
        bodyFont = PoppinsFontFamily,
        monoFont = JetBrainsMonoFontFamily
    )

    AuraThemeMode.NEON_CYBER -> AuraThemeTokens(
        mode = mode,
        appBackground = Color(0xFF020905),
        appSurface = Color(0xFF050A05),
        appSurfaceElevated = Color(0xFF0A160B),
        cardBackground = Color(0xD9050C06),
        cardBorder = Color(0x9900FF66),
        overlayBackdrop = Color(0x78020A04),
        panelBackground = Color(0xE0050A05),
        panelBorder = Color(0xFF00FF66),
        panelCornerRadius = 4.dp,
        panelOuterMargin = 0.dp,
        panelBorderWidth = 1.5.dp,
        accentPrimary = Color(0xFF00FF66),
        accentSecondary = Color(0xFFFF0055),
        seekBarStart = Color(0xFF00FF66),
        seekBarEnd = Color(0xFFFF0055),
        seekBarGlow = Color(0x9900FF66),
        iconPrimary = Color(0xFF00FF66),
        iconMuted = Color(0xFF56B87A),
        textPrimary = Color(0xFFE6FFF0),
        textSecondary = Color(0xFF72C692),
        playButtonContainer = Color(0xFF00FF66),
        playButtonContent = Color(0xFF030A04),
        hudContainer = Color(0xE8040C05),
        hudBorder = Color(0xFF00FF66),
        showCyberBrackets = true,
        showAmbientAura = false,
        displayFont = OrbitronFontFamily,
        bodyFont = PoppinsFontFamily,
        monoFont = JetBrainsMonoFontFamily
    )

    AuraThemeMode.AMBIENT_CINEMA -> AuraThemeTokens(
        mode = mode,
        appBackground = Color(0xFF0A0706),
        appSurface = Color(0xFF140D09),
        appSurfaceElevated = Color(0xFF1F140E),
        cardBackground = Color(0x1AFF7A29),
        cardBorder = Color(0x4DFF8C38),
        overlayBackdrop = Color(0x5A0A0604),
        panelBackground = Color(0xE00D0805),
        panelBorder = Color(0x4DFF7020),
        panelCornerRadius = 16.dp,
        panelOuterMargin = 8.dp,
        panelBorderWidth = 1.dp,
        accentPrimary = Color(0xFFFF5500),
        accentSecondary = Color(0xFFFFA500),
        seekBarStart = Color(0xFFFF5500),
        seekBarEnd = Color(0xFFFF9A00),
        seekBarGlow = Color(0x99FF5500),
        iconPrimary = Color(0xFFFFF4EA),
        iconMuted = Color(0xFFCFA58A),
        textPrimary = Color(0xFFFFF6EE),
        textSecondary = Color(0xFFC9A68E),
        playButtonContainer = Color(0xFFFF5500),
        playButtonContent = Color(0xFFFFFFFF),
        hudContainer = Color(0xE6140A06),
        hudBorder = Color(0x55FF6B1A),
        showCyberBrackets = false,
        showAmbientAura = true,
        displayFont = CinzelFontFamily,
        bodyFont = PoppinsFontFamily,
        monoFont = JetBrainsMonoFontFamily
    )
}

val LocalAuraTheme = staticCompositionLocalOf { auraTokensFor(AuraThemeMode.GLASSMORPHISM) }

@Composable
fun AuraPlayTheme(
    themeMode: AuraThemeMode,
    content: @Composable () -> Unit
) {
    val tokens = auraTokensFor(themeMode)

    val colorScheme = darkColorScheme(
        primary = tokens.accentPrimary,
        onPrimary = tokens.playButtonContent,
        secondary = tokens.accentSecondary,
        onSecondary = Color.Black,
        background = tokens.appBackground,
        onBackground = tokens.textPrimary,
        surface = tokens.appSurface,
        onSurface = tokens.textPrimary,
        surfaceVariant = tokens.appSurfaceElevated,
        onSurfaceVariant = tokens.textSecondary,
        outline = tokens.cardBorder,
        error = Color(0xFFFF4D6D),
        onError = Color.White
    )

    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = if (themeMode == AuraThemeMode.NEON_CYBER) 1.2.sp else 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = if (themeMode == AuraThemeMode.NEON_CYBER) 0.8.sp else 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = tokens.bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp
        ),
        labelSmall = TextStyle(
            fontFamily = tokens.monoFont,
            fontWeight = FontWeight.Normal,
            fontSize = 10.sp,
            lineHeight = 12.sp
        )
    )

    val corner = if (themeMode == AuraThemeMode.OLED_MINIMAL) 0.dp
    else if (themeMode == AuraThemeMode.NEON_CYBER) 6.dp
    else 16.dp

    val shapes = Shapes(
        small = RoundedCornerShape(corner / 2),
        medium = RoundedCornerShape(corner),
        large = RoundedCornerShape(tokens.panelCornerRadius)
    )

    CompositionLocalProvider(LocalAuraTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
