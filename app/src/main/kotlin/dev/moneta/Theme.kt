// Moneta · monthly activity · Space Grotesk and the original forest/lime palette
package dev.moneta

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF00331B)
private val Lime = Color(0xFFD5FA13)
private val Paper = Color(0xFFF8FAF5)
private val Ink = Color(0xFF10281D)

private val Light = lightColorScheme(
    primary = Color(0xFF00613F), onPrimary = Paper,
    primaryContainer = Forest, onPrimaryContainer = Paper,
    secondary = Color(0xFF345744), onSecondary = Paper,
    secondaryContainer = Lime, onSecondaryContainer = Forest,
    surface = Paper, onSurface = Ink, background = Paper, onBackground = Ink,
    onSurfaceVariant = Color(0xFF506257), surfaceVariant = Color(0xFFE2ECE2),
    surfaceContainer = Color(0xFFECF2EB), surfaceContainerHigh = Color(0xFFE6EFE5),
    surfaceContainerHighest = Color(0xFFDCE8DE),
    outline = Color(0xFF68786E), outlineVariant = Color(0xFFD7E0D8)
)

private val Dark = darkColorScheme(
    primary = Lime, onPrimary = Forest,
    primaryContainer = Forest, onPrimaryContainer = Paper,
    secondary = Color(0xFFA9D3B9), onSecondary = Ink,
    secondaryContainer = Lime, onSecondaryContainer = Forest,
    surface = Color(0xFF0D1812), onSurface = Paper,
    background = Color(0xFF0D1812), onBackground = Paper,
    onSurfaceVariant = Color(0xFFB7C9BC), surfaceVariant = Color(0xFF2A3C31),
    surfaceContainer = Color(0xFF16271D), surfaceContainerHigh = Color(0xFF203528),
    surfaceContainerHighest = Color(0xFF2B4334),
    outline = Color(0xFF99ADA0), outlineVariant = Color(0xFF34473B)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val SpaceGrotesk = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(R.font.space_medium, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

private val Type = Typography().run {
    copy(
        displayLarge = displayLarge.copy(
            fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold,
            fontSize = 48.sp, lineHeight = 54.sp, letterSpacing = (-2).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = displayMedium.copy(fontFamily = SpaceGrotesk),
        displaySmall = displaySmall.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        headlineLarge = headlineLarge.copy(fontFamily = SpaceGrotesk),
        headlineMedium = headlineMedium.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
        headlineSmall = headlineSmall.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontFamily = SpaceGrotesk),
        bodyLarge = bodyLarge.copy(fontFamily = SpaceGrotesk),
        bodyMedium = bodyMedium.copy(fontFamily = SpaceGrotesk),
        bodySmall = bodySmall.copy(fontFamily = SpaceGrotesk),
        labelLarge = labelLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontFamily = SpaceGrotesk),
        labelSmall = labelSmall.copy(fontFamily = SpaceGrotesk)
    )
}

@Composable
fun MonetaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Type,
        content = content
    )
}
