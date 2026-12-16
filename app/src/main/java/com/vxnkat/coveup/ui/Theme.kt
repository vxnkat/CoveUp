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

// Premium Light: soft blue-white, white cards, one strong blue accent.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6BFF),
    onPrimary = Color.White,
    background = Color(0xFFF2F5FC),
    onBackground = Color(0xFF0A1022),
    surface = Color.White,
    onSurface = Color(0xFF0A1022),
    surfaceVariant = Color(0xFFE6ECFA),
    onSurfaceVariant = Color(0xFF66708A),
    outline = Color(0xFF98A2BE),
    outlineVariant = Color(0xFFDDE5F7),
    error = Color(0xFFD93F55),
    secondaryContainer = Color(0xFFE6ECFA),
    onSecondaryContainer = Color(0xFF0A1022),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
)

// Premium Dark (the default): deep navy with a blue glow, like the reference design.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF2F6BFF),
    onPrimary = Color.White,
    background = Color(0xFF05070F),
    onBackground = Color(0xFFF4F7FF),
    surface = Color(0xFF0D1426),
    onSurface = Color(0xFFF4F7FF),
    surfaceVariant = Color(0xFF16213F),
    onSurfaceVariant = Color(0xFF8E98B3),
    outline = Color(0xFF4A5678),
    outlineVariant = Color(0xFF1C2749),
    error = Color(0xFFFF6B7A),
    secondaryContainer = Color(0xFF16213F),
    onSecondaryContainer = Color(0xFFF4F7FF),
    surfaceContainerLow = Color(0xFF0D1426),
    surfaceContainer = Color(0xFF0D1426),
    surfaceContainerHigh = Color(0xFF16213F),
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

/** Kept so older code compiles; the Gradient and RGB themes are gone, so this is always null. */
val LocalBackdrop = compositionLocalOf<Brush?> { null }

/** 0 = system, 1 = light, 2 = dark, 3 = crimson, 4 = nebula */
fun isDarkMode(mode: Int, systemDark: Boolean): Boolean = when (mode) {
    1 -> false
    2, 3, 4 -> true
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
    val scheme = when (mode) {
        3 -> CrimsonColors
        4 -> NebulaColors
        else -> if (isDarkMode(mode, systemDark)) DarkColors else LightColors
    }
    CompositionLocalProvider(LocalBackdrop provides null) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography) {
            // Gives every screen a proper default text/icon colour.
            Surface(
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                content = content,
            )
        }
    }
}
