package com.rahul.auraplay.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.rahul.auraplay.data.AuraThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
    val glassTint: Color,
    val glassSpecularBorder: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val overlayBackdrop: Color,
    val panelBackground: Color,
    val panelBorder: Color,
    val panelCornerRadius: Dp,
    val panelOuterMargin: Dp,
    val panelBorderWidth: Dp,
    val glowColor: Color,
    val glowSecondary: Color,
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

    val capsuleBorderBrush: Brush
        get() = Brush.linearGradient(
            listOf(
                glassSpecularBorder,
                glowColor.copy(alpha = 0.55f),
                glowSecondary.copy(alpha = 0.35f)
            )
        )

    val appBackgroundBrush: Brush
        get() = Brush.verticalGradient(
            listOf(appSurfaceElevated, appBackground, appBackground)
        )
}

fun auraTokensFor(
    mode: AuraThemeMode,
    adaptedPrimaryArgb: Int = 0,
    adaptedSecondaryArgb: Int = 0
): AuraThemeTokens {
    val base = when (mode) {
        AuraThemeMode.LIQUID_GLASS -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF070A12),
            appSurface = Color(0xFF0E1422),
            appSurfaceElevated = Color(0xFF151E32),
            glassTint = Color.White.copy(alpha = 0.10f),
            glassSpecularBorder = Color.White.copy(alpha = 0.24f),
            cardBackground = Color(0x1AFFFFFF),
            cardBorder = Color(0x38FFFFFF),
            overlayBackdrop = Color(0x4A060912),
            panelBackground = Color(0xB8111828),
            panelBorder = Color(0x3DFFFFFF),
            panelCornerRadius = 28.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFF00F2FE),
            glowSecondary = Color(0xFF4FACFE),
            accentPrimary = Color(0xFF00F2FE),
            accentSecondary = Color(0xFF4FACFE),
            seekBarStart = Color(0xFF00F2FE),
            seekBarEnd = Color(0xFF4FACFE),
            seekBarGlow = Color(0x9900F2FE),
            iconPrimary = Color(0xFFFFFFFF),
            iconMuted = Color(0xFFB8C4DA),
            textPrimary = Color(0xFFF6F9FF),
            textSecondary = Color(0xFFA0AEC6),
            playButtonContainer = Color(0xFFFFFFFF),
            playButtonContent = Color(0xFF070A12),
            hudContainer = Color(0xCC0D1322),
            hudBorder = Color(0x40FFFFFF),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = PoppinsFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.AURORA -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF060713),
            appSurface = Color(0xFF0E1024),
            appSurfaceElevated = Color(0xFF161938),
            glassTint = Color(0x1F7C4DFF),
            glassSpecularBorder = Color(0x4D00E5FF),
            cardBackground = Color(0x1C7C4DFF),
            cardBorder = Color(0x448E6BFF),
            overlayBackdrop = Color(0x52060714),
            panelBackground = Color(0xBF0F1228),
            panelBorder = Color(0x557C4DFF),
            panelCornerRadius = 28.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFF7C4DFF),
            glowSecondary = Color(0xFF00E5FF),
            accentPrimary = Color(0xFF00E5FF),
            accentSecondary = Color(0xFF7C4DFF),
            seekBarStart = Color(0xFF7C4DFF),
            seekBarEnd = Color(0xFF00E5FF),
            seekBarGlow = Color(0x997C4DFF),
            iconPrimary = Color(0xFFF3F6FF),
            iconMuted = Color(0xFFB3B8E0),
            textPrimary = Color(0xFFF6F7FF),
            textSecondary = Color(0xFFA7B0D8),
            playButtonContainer = Color(0xFF00E5FF),
            playButtonContent = Color(0xFF060713),
            hudContainer = Color(0xD410132B),
            hudBorder = Color(0x5500E5FF),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = PoppinsFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.NEON_GLOW -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF0D0614),
            appSurface = Color(0xFF180A22),
            appSurfaceElevated = Color(0xFF241033),
            glassTint = Color(0x22FF2E93),
            glassSpecularBorder = Color(0x59FF2E93),
            cardBackground = Color(0x1FFF2E93),
            cardBorder = Color(0x4DFF2E93),
            overlayBackdrop = Color(0x570B0412),
            panelBackground = Color(0xC41A0B26),
            panelBorder = Color(0x66FF2E93),
            panelCornerRadius = 28.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFFFF2E93),
            glowSecondary = Color(0xFF9D4EDD),
            accentPrimary = Color(0xFFFF2E93),
            accentSecondary = Color(0xFF9D4EDD),
            seekBarStart = Color(0xFFFF2E93),
            seekBarEnd = Color(0xFF9D4EDD),
            seekBarGlow = Color(0xAAFF2E93),
            iconPrimary = Color(0xFFFFF2F9),
            iconMuted = Color(0xFFD9A7C7),
            textPrimary = Color(0xFFFFF5FA),
            textSecondary = Color(0xFFD0A2C4),
            playButtonContainer = Color(0xFFFF2E93),
            playButtonContent = Color(0xFFFFFFFF),
            hudContainer = Color(0xD9190A24),
            hudBorder = Color(0x66FF2E93),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = OrbitronFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.NEON_MIDNIGHT -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF060B1A),
            appSurface = Color(0xFF0B142C),
            appSurfaceElevated = Color(0xFF112045),
            glassTint = Color(0x1F3A86FF),
            glassSpecularBorder = Color(0x5200BBF9),
            cardBackground = Color(0x1C3A86FF),
            cardBorder = Color(0x4A3A86FF),
            overlayBackdrop = Color(0x54040814),
            panelBackground = Color(0xC40A1329),
            panelBorder = Color(0x553A86FF),
            panelCornerRadius = 26.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFF3A86FF),
            glowSecondary = Color(0xFF00BBF9),
            accentPrimary = Color(0xFF00BBF9),
            accentSecondary = Color(0xFF3A86FF),
            seekBarStart = Color(0xFF3A86FF),
            seekBarEnd = Color(0xFF00BBF9),
            seekBarGlow = Color(0x993A86FF),
            iconPrimary = Color(0xFFF0F6FF),
            iconMuted = Color(0xFF9BB4DB),
            textPrimary = Color(0xFFF2F7FF),
            textSecondary = Color(0xFF93ACCF),
            playButtonContainer = Color(0xFF3A86FF),
            playButtonContent = Color(0xFFFFFFFF),
            hudContainer = Color(0xD90A1329),
            hudBorder = Color(0x5500BBF9),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = PoppinsFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.EMERALD_GLOW -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF040B08),
            appSurface = Color(0xFF081510),
            appSurfaceElevated = Color(0xFF0E241C),
            glassTint = Color(0x1A00FF87),
            glassSpecularBorder = Color(0x5900FF87),
            cardBackground = Color(0x1A00FF87),
            cardBorder = Color(0x5500FF87),
            overlayBackdrop = Color(0x59030A07),
            panelBackground = Color(0xCC07140F),
            panelBorder = Color(0x8800FF87),
            panelCornerRadius = 24.dp,
            panelOuterMargin = 12.dp,
            panelBorderWidth = 1.2.dp,
            glowColor = Color(0xFF00FF87),
            glowSecondary = Color(0xFF00D4AA),
            accentPrimary = Color(0xFF00FF87),
            accentSecondary = Color(0xFF00D4AA),
            seekBarStart = Color(0xFF00FF87),
            seekBarEnd = Color(0xFF00D4AA),
            seekBarGlow = Color(0xAA00FF87),
            iconPrimary = Color(0xFFECFFF6),
            iconMuted = Color(0xFF7EC9A8),
            textPrimary = Color(0xFFEFFFF7),
            textSecondary = Color(0xFF83C7AA),
            playButtonContainer = Color(0xFF00FF87),
            playButtonContent = Color(0xFF030B07),
            hudContainer = Color(0xDD07140F),
            hudBorder = Color(0x8800FF87),
            showCyberBrackets = true,
            showAmbientAura = true,
            displayFont = OrbitronFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.OBSIDIAN -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF000000),
            appSurface = Color(0xFF050505),
            appSurfaceElevated = Color(0xFF0E0E0E),
            glassTint = Color(0x14FFFFFF),
            glassSpecularBorder = Color(0x36FFFFFF),
            cardBackground = Color(0xCC080808),
            cardBorder = Color(0x2EFFFFFF),
            overlayBackdrop = Color(0x4A000000),
            panelBackground = Color(0xE6050505),
            panelBorder = Color(0x38FFFFFF),
            panelCornerRadius = 24.dp,
            panelOuterMargin = 12.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFFFFFFFF),
            glowSecondary = Color(0xFFA8B2C1),
            accentPrimary = Color(0xFFFFFFFF),
            accentSecondary = Color(0xFFB8C0CC),
            seekBarStart = Color(0xFFFFFFFF),
            seekBarEnd = Color(0xFFB8C0CC),
            seekBarGlow = Color(0x4DFFFFFF),
            iconPrimary = Color(0xFFFFFFFF),
            iconMuted = Color(0xFF9499A3),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF9A9FA8),
            playButtonContainer = Color(0xFFFFFFFF),
            playButtonContent = Color(0xFF000000),
            hudContainer = Color(0xE8060606),
            hudBorder = Color(0x38FFFFFF),
            showCyberBrackets = false,
            showAmbientAura = false,
            displayFont = PoppinsFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.SAKURA -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF140910),
            appSurface = Color(0xFF1E0F19),
            appSurfaceElevated = Color(0xFF2D1625),
            glassTint = Color(0x20FF758F),
            glassSpecularBorder = Color(0x52FFB3C6),
            cardBackground = Color(0x1CFF758F),
            cardBorder = Color(0x4AFFB3C6),
            overlayBackdrop = Color(0x5412080E),
            panelBackground = Color(0xC4200F1A),
            panelBorder = Color(0x55FF758F),
            panelCornerRadius = 28.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFFFF758F),
            glowSecondary = Color(0xFFFFB3C6),
            accentPrimary = Color(0xFFFF758F),
            accentSecondary = Color(0xFFFFB3C6),
            seekBarStart = Color(0xFFFF758F),
            seekBarEnd = Color(0xFFFFB3C6),
            seekBarGlow = Color(0x99FF758F),
            iconPrimary = Color(0xFFFFF2F5),
            iconMuted = Color(0xFFDCA8B8),
            textPrimary = Color(0xFFFFF5F8),
            textSecondary = Color(0xFFD5A6B5),
            playButtonContainer = Color(0xFFFF758F),
            playButtonContent = Color(0xFF1A0810),
            hudContainer = Color(0xD9210F1B),
            hudBorder = Color(0x55FFB3C6),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = CinzelFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.SUNSET -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF120907),
            appSurface = Color(0xFF1C0E0A),
            appSurfaceElevated = Color(0xFF2B150E),
            glassTint = Color(0x1FFF4D4D),
            glassSpecularBorder = Color(0x55FF9E00),
            cardBackground = Color(0x1CFF6B2B),
            cardBorder = Color(0x4DFF8A3D),
            overlayBackdrop = Color(0x57110805),
            panelBackground = Color(0xC91C0D08),
            panelBorder = Color(0x55FF6B2B),
            panelCornerRadius = 26.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFFFF4D4D),
            glowSecondary = Color(0xFFFF9E00),
            accentPrimary = Color(0xFFFF9E00),
            accentSecondary = Color(0xFFFF4D4D),
            seekBarStart = Color(0xFFFF4D4D),
            seekBarEnd = Color(0xFFFF9E00),
            seekBarGlow = Color(0x99FF6B2B),
            iconPrimary = Color(0xFFFFF5EE),
            iconMuted = Color(0xFFD6AE96),
            textPrimary = Color(0xFFFFF7F2),
            textSecondary = Color(0xFFD1A890),
            playButtonContainer = Color(0xFFFF6B2B),
            playButtonContent = Color(0xFFFFFFFF),
            hudContainer = Color(0xDC1C0E09),
            hudBorder = Color(0x55FF9E00),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = CinzelFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )

        AuraThemeMode.VIOLET -> AuraThemeTokens(
            mode = mode,
            appBackground = Color(0xFF0A0616),
            appSurface = Color(0xFF130B28),
            appSurfaceElevated = Color(0xFF1D123D),
            glassTint = Color(0x208338EC),
            glassSpecularBorder = Color(0x59C77DFF),
            cardBackground = Color(0x1F8338EC),
            cardBorder = Color(0x4DC77DFF),
            overlayBackdrop = Color(0x54080414),
            panelBackground = Color(0xC7140C2B),
            panelBorder = Color(0x55C77DFF),
            panelCornerRadius = 28.dp,
            panelOuterMargin = 14.dp,
            panelBorderWidth = 1.dp,
            glowColor = Color(0xFF8338EC),
            glowSecondary = Color(0xFFC77DFF),
            accentPrimary = Color(0xFFC77DFF),
            accentSecondary = Color(0xFF8338EC),
            seekBarStart = Color(0xFF8338EC),
            seekBarEnd = Color(0xFFC77DFF),
            seekBarGlow = Color(0xAA8338EC),
            iconPrimary = Color(0xFFF6F0FF),
            iconMuted = Color(0xFFBFA6DC),
            textPrimary = Color(0xFFF8F4FF),
            textSecondary = Color(0xFFB8A0D8),
            playButtonContainer = Color(0xFFC77DFF),
            playButtonContent = Color(0xFF0A0616),
            hudContainer = Color(0xD9140C2B),
            hudBorder = Color(0x55C77DFF),
            showCyberBrackets = false,
            showAmbientAura = true,
            displayFont = PoppinsFontFamily,
            bodyFont = PoppinsFontFamily,
            monoFont = JetBrainsMonoFontFamily
        )
    }

    if (adaptedPrimaryArgb == 0) return base

    val p = Color(adaptedPrimaryArgb)
    val s = if (adaptedSecondaryArgb != 0) Color(adaptedSecondaryArgb) else p.copy(alpha = 0.85f)
    return base.copy(
        glowColor = p,
        glowSecondary = s,
        accentPrimary = p,
        accentSecondary = s,
        seekBarStart = p,
        seekBarEnd = s,
        seekBarGlow = p.copy(alpha = 0.65f),
        glassSpecularBorder = p.copy(alpha = 0.45f),
        panelBorder = p.copy(alpha = 0.48f),
        hudBorder = p.copy(alpha = 0.45f),
        playButtonContainer = p,
        playButtonContent = Color(0xFF070910)
    )
}

val LocalAuraTheme = staticCompositionLocalOf { auraTokensFor(AuraThemeMode.LIQUID_GLASS) }

@Composable
fun AuraPlayTheme(
    themeMode: AuraThemeMode,
    adaptedGlowPrimaryArgb: Int = 0,
    adaptedGlowSecondaryArgb: Int = 0,
    content: @Composable () -> Unit
) {
    val tokens = auraTokensFor(themeMode, adaptedGlowPrimaryArgb, adaptedGlowSecondaryArgb)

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
            letterSpacing = if (tokens.displayFont == OrbitronFontFamily) 1.0.sp else 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = tokens.displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp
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

    val shapes = Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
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

/**
 * Reusable AKARI translucent glass capsule modifier with specular gradient border and ambient glow shadow.
 */
@Composable
fun Modifier.akariGlassCapsule(
    shape: Shape = RoundedCornerShape(50),
    fillColor: Color = LocalAuraTheme.current.panelBackground,
    elevation: Dp = 10.dp
): Modifier {
    val tokens = LocalAuraTheme.current
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = tokens.glowColor.copy(alpha = 0.45f),
            spotColor = tokens.glowSecondary.copy(alpha = 0.5f)
        )
        .clip(shape)
        .background(fillColor)
        .background(
            Brush.verticalGradient(
                listOf(tokens.glassTint, Color.Transparent)
            )
        )
        .border(1.dp, tokens.capsuleBorderBrush, shape)
}

/**
 * Full-bleed AKARI atmospheric background with optional blurred Custom Gallery Backdrop photo
 * and subtle dual-orb radial theme glow.
 */
@Composable
fun AkariAmbientBackdrop(
    customBackdropPath: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAuraTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.appBackgroundBrush)
    ) {
        if (customBackdropPath.isNotBlank()) {
            val file = File(customBackdropPath)
            if (file.exists()) {
                val imgModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.fillMaxSize().blur(28.dp)
                } else {
                    Modifier.fillMaxSize()
                }
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = imgModifier
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x9906080F),
                                    Color(0xB806080F),
                                    Color(0xD605070D)
                                )
                            )
                        )
                )
            }
        }

        // Ambient dual radial glow orbs matching active AKARI theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusPrimary = size.width * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.glowColor.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = radiusPrimary
                ),
                radius = radiusPrimary,
                center = Offset(size.width * 0.15f, size.height * 0.12f)
            )
            val radiusSecondary = size.width * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.glowSecondary.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.85f),
                    radius = radiusSecondary
                ),
                radius = radiusSecondary,
                center = Offset(size.width * 0.88f, size.height * 0.85f)
            )
        }
    }
}

/**
 * Copies a user-picked gallery photo safely into app-internal storage and extracts two vibrant
 * dominant glow accent colors for AKARI's "Auto-adapt glow theme to photo" feature.
 */
object BackdropPaletteExtractor {

    suspend fun importAndExtractColors(
        context: Context,
        sourceUri: Uri
    ): Triple<String, Int, Int>? = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(context.filesDir, "auraplay_custom_backdrop.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val sample = BitmapFactory.decodeFile(destFile.absolutePath, opts)
                ?: return@withContext Triple(
                    destFile.absolutePath,
                    Color(0xFF00F2FE).toArgb(),
                    Color(0xFF4FACFE).toArgb()
                )

            val (primary, secondary) = extractVibrantPair(sample)
            sample.recycle()
            Triple(destFile.absolutePath, primary, secondary)
        }.getOrNull()
    }

    private fun extractVibrantPair(bitmap: Bitmap): Pair<Int, Int> {
        val hueBuckets = IntArray(24)
        val hsv = FloatArray(3)
        val stepX = (bitmap.width / 32).coerceAtLeast(1)
        val stepY = (bitmap.height / 32).coerceAtLeast(1)

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                android.graphics.Color.colorToHSV(pixel, hsv)
                if (hsv[1] > 0.25f && hsv[2] > 0.20f) {
                    val bucket = ((hsv[0] / 15f).toInt()).coerceIn(0, 23)
                    hueBuckets[bucket] += (hsv[1] * 10f).toInt().coerceAtLeast(1)
                }
                x += stepX
            }
            y += stepY
        }

        val primaryBucket = hueBuckets.indices.maxByOrNull { hueBuckets[it] } ?: 12
        val secondaryBucket = hueBuckets.indices
            .filter { kotlin.math.abs(it - primaryBucket) in 3..21 }
            .maxByOrNull { hueBuckets[it] }
            ?: ((primaryBucket + 5) % 24)

        val primaryHue = (primaryBucket * 15f + 7.5f) % 360f
        val secondaryHue = (secondaryBucket * 15f + 7.5f) % 360f

        val primaryColor = android.graphics.Color.HSVToColor(floatArrayOf(primaryHue, 0.78f, 0.96f))
        val secondaryColor = android.graphics.Color.HSVToColor(floatArrayOf(secondaryHue, 0.72f, 0.92f))
        return primaryColor to secondaryColor
    }
}
