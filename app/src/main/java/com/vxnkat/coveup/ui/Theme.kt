package com.vxnkat.coveup.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vxnkat.coveup.R
import kotlinx.coroutines.delay

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D0D0D),
    onPrimary = Color(0xFFF5F5F3),
    background = Color(0xFFF4F4F2),
    onBackground = Color(0xFF0D0D0D),
    surface = Color.White,
    onSurface = Color(0xFF0D0D0D),
    surfaceVariant = Color(0xFFEAEAE7),
    onSurfaceVariant = Color(0xFF74746F),
    outline = Color(0xFF9A9A95),
    outlineVariant = Color(0xFFE3E3DF),
    error = Color(0xFFD93F45),
    secondaryContainer = Color(0xFFEAEAE7),
    onSecondaryContainer = Color(0xFF0D0D0D),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF0D0D0D),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF161616),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFF8C8C8C),
    outline = Color(0xFF6E6E6E),
    outlineVariant = Color(0xFF2A2A2A),
    error = Color(0xFFFF6369),
    secondaryContainer = Color(0xFF262626),
    onSecondaryContainer = Color(0xFFF2F2F2),
    surfaceContainerLow = Color(0xFF161616),
    surfaceContainer = Color(0xFF161616),
    surfaceContainerHigh = Color(0xFF1E1E1E),
)

private val CrimsonColors = darkColorScheme(
    primary = Color(0xFFE5384A),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFF0F0608),
    onBackground = Color(0xFFF8E9EB),
    surface = Color(0xFF1D0D10),
    onSurface = Color(0xFFF8E9EB),
    surfaceVariant = Color(0xFF2E1519),
    onSurfaceVariant = Color(0xFFB89A9E),
    outline = Color(0xFF8A6A6F),
    outlineVariant = Color(0xFF3A1D22),
    error = Color(0xFFFF8A8A),
    secondaryContainer = Color(0xFF3A1D22),
    onSecondaryContainer = Color(0xFFF8E9EB),
    surfaceContainerLow = Color(0xFF1D0D10),
    surfaceContainer = Color(0xFF1D0D10),
    surfaceContainerHigh = Color(0xFF2E1519),
)

private val NebulaColors = darkColorScheme(
    primary = Color(0xFF9A8CFF),
    onPrimary = Color(0xFF0A0916),
    background = Color(0xFF0A0916),
    onBackground = Color(0xFFEDEBFF),
    surface = Color(0xFF16132B),
    onSurface = Color(0xFFEDEBFF),
    surfaceVariant = Color(0xFF241F45),
    onSurfaceVariant = Color(0xFF9F99C9),
    outline = Color(0xFF6F6A9A),
    outlineVariant = Color(0xFF2B2650),
    error = Color(0xFFFF8A9A),
    secondaryContainer = Color(0xFF241F45),
    onSecondaryContainer = Color(0xFFEDEBFF),
    surfaceContainerLow = Color(0xFF16132B),
    surfaceContainer = Color(0xFF16132B),
    surfaceContainerHigh = Color(0xFF241F45),
)

/** The picture behind every screen for the Gradient and RGB themes (null = plain colour). */
val LocalBackdrop = compositionLocalOf<Brush?> { null }

private val GradientColors = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF2A1250),
    background = Color(0xFF120F2B),
    onBackground = Color(0xFFF6F3FF),
    surface = Color(0xFF1B1740),
    onSurface = Color(0xFFF6F3FF),
    surfaceVariant = Color(0xFF2D2760),
    onSurfaceVariant = Color(0xFFB9B2E6),
    outline = Color(0xFF8179C0),
    outlineVariant = Color(0xFF3A3378),
    error = Color(0xFFFF8FA3),
    secondaryContainer = Color(0xFF2D2760),
    onSecondaryContainer = Color(0xFFF6F3FF),
    surfaceContainerLow = Color(0xFF1B1740),
    surfaceContainer = Color(0xFF1B1740),
    surfaceContainerHigh = Color(0xFF2D2760),
)

private val GradientBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF1A2A6C), Color(0xFF5B2C91), Color(0xFFB21F5B)),
)

private fun rgbScheme(h: Float): ColorScheme = darkColorScheme(
    primary = Color.hsv(h, 0.55f, 1f),
    onPrimary = Color(0xFF0B0B10),
    background = Color(0xFF0D0D14),
    onBackground = Color(0xFFF1F1F7),
    surface = Color(0xFF16161F),
    onSurface = Color(0xFFF1F1F7),
    surfaceVariant = Color.hsv(h, 0.35f, 0.24f),
    onSurfaceVariant = Color(0xFFA9A9BC),
    outline = Color(0xFF7C7C90),
    outlineVariant = Color(0xFF2A2A36),
    error = Color(0xFFFF7A85),
    secondaryContainer = Color.hsv(h, 0.35f, 0.24f),
    onSecondaryContainer = Color(0xFFF1F1F7),
    surfaceContainerLow = Color(0xFF16161F),
    surfaceContainer = Color(0xFF16161F),
    surfaceContainerHigh = Color(0xFF1E1E2A),
)

private fun rgbBrush(h: Float): Brush = Brush.linearGradient(
    colors = listOf(
        Color.hsv(h, 0.60f, 0.26f),
        Color.hsv((h + 70f) % 360f, 0.60f, 0.16f),
        Color.hsv((h + 140f) % 360f, 0.60f, 0.24f),
    ),
)

/** 0 = system, 1 = light, 2 = dark, 3 = crimson, 4 = nebula, 5 = gradient, 6 = rgb */
fun isDarkMode(mode: Int, systemDark: Boolean): Boolean = when (mode) {
    1 -> false
    2, 3, 4, 5, 6 -> true
    else -> systemDark
}

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

private fun style(weight: FontWeight, size: Int, line: Int, spacing: Float = 0f) =
    TextStyle(fontFamily = Poppins, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private val AppTypography = Typography(
    displaySmall = style(FontWeight.SemiBold, 30, 36, -0.4f),
    headlineMedium = style(FontWeight.SemiBold, 24, 30, -0.2f),
    titleLarge = style(FontWeight.SemiBold, 19, 25),
    titleMedium = style(FontWeight.Medium, 15, 21),
    bodyLarge = style(FontWeight.Normal, 15, 22),
    bodyMedium = style(FontWeight.Normal, 14, 20),
    bodySmall = style(FontWeight.Normal, 12, 17),
    labelLarge = style(FontWeight.Medium, 15, 20),
    labelMedium = style(FontWeight.Medium, 13, 18),
    labelSmall = style(FontWeight.Medium, 11, 14, 0.6f),
)

@Composable
fun CoveUpTheme(mode: Int, systemDark: Boolean, content: @Composable () -> Unit) {
    // the RGB theme slowly walks round the colour wheel (1 degree every quarter second = 90 s per lap)
    var hue by remember { mutableFloatStateOf(210f) }
    LaunchedEffect(mode) {
        if (mode == 6) {
            while (true) {
                delay(250)
                hue = (hue + 1f) % 360f
            }
        }
    }

    val scheme = when (mode) {
        3 -> CrimsonColors
        4 -> NebulaColors
        5 -> GradientColors
        6 -> rgbScheme(hue)
        else -> if (isDarkMode(mode, systemDark)) DarkColors else LightColors
    }
    val brush: Brush? = when (mode) {
        5 -> GradientBrush
        6 -> rgbBrush(hue)
        else -> null
    }

    CompositionLocalProvider(LocalBackdrop provides brush) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            // Gives every screen a proper default text/icon colour.
            Surface(
                color = if (brush != null) Color.Transparent else MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                content = content,
            )
        }
    }
}
