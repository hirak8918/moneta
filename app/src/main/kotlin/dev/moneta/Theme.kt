// Hallmark · Stat-Led · calm daily ledger · forest and lime from the Moneta mark
package dev.moneta

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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

private val Type = Typography().run {
    copy(
        displayLarge = displayLarge.copy(
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold,
            fontSize = 68.sp, lineHeight = 80.sp, letterSpacing = (-2).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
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
