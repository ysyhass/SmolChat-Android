package io.shubham0204.smollmandroid.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Palette matched to the Claude mobile app: warm ivory surfaces, near-black text,
// terracotta accent. Dark mode uses warm charcoal surfaces.
private val lightScheme =
    lightColorScheme(
        primary = Color(0xFFC96442),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF3E3DA),
        onPrimaryContainer = Color(0xFF6B2E18),
        secondary = Color(0xFF5E5D59),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8E6DC),
        onSecondaryContainer = Color(0xFF141413),
        tertiary = Color(0xFF5E5D59),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE8E6DC),
        onTertiaryContainer = Color(0xFF141413),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        background = Color(0xFFF5F4EE),
        onBackground = Color(0xFF141413),
        surface = Color(0xFFF5F4EE),
        onSurface = Color(0xFF141413),
        surfaceVariant = Color(0xFFE8E6DC),
        onSurfaceVariant = Color(0xFF5E5D59),
        outline = Color(0xFFB1ADA1),
        outlineVariant = Color(0xFFDAD7CB),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF30302E),
        inverseOnSurface = Color(0xFFF5F4EE),
        inversePrimary = Color(0xFFE8A48A),
        surfaceDim = Color(0xFFE3E1D8),
        surfaceBright = Color(0xFFFAF9F5),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF9F8F4),
        surfaceContainer = Color(0xFFEFEDE6),
        surfaceContainerHigh = Color(0xFFEAE8E0),
        surfaceContainerHighest = Color(0xFFE4E1D7),
    )

private val darkScheme =
    darkColorScheme(
        primary = Color(0xFFD97757),
        onPrimary = Color(0xFF1F1E1D),
        primaryContainer = Color(0xFF4A3026),
        onPrimaryContainer = Color(0xFFF5DCD0),
        secondary = Color(0xFFB7B5A9),
        onSecondary = Color(0xFF262624),
        secondaryContainer = Color(0xFF3D3D3A),
        onSecondaryContainer = Color(0xFFFAF9F5),
        tertiary = Color(0xFFB7B5A9),
        onTertiary = Color(0xFF262624),
        tertiaryContainer = Color(0xFF3D3D3A),
        onTertiaryContainer = Color(0xFFFAF9F5),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        background = Color(0xFF262624),
        onBackground = Color(0xFFFAF9F5),
        surface = Color(0xFF262624),
        onSurface = Color(0xFFFAF9F5),
        surfaceVariant = Color(0xFF3D3D3A),
        onSurfaceVariant = Color(0xFFB7B5A9),
        outline = Color(0xFF87867F),
        outlineVariant = Color(0xFF3D3D3A),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFFFAF9F5),
        inverseOnSurface = Color(0xFF262624),
        inversePrimary = Color(0xFFC96442),
        surfaceDim = Color(0xFF1F1E1D),
        surfaceBright = Color(0xFF3A3A37),
        surfaceContainerLowest = Color(0xFF1B1B19),
        surfaceContainerLow = Color(0xFF1F1E1D),
        surfaceContainer = Color(0xFF2A2A28),
        surfaceContainerHigh = Color(0xFF30302E),
        surfaceContainerHighest = Color(0xFF383835),
    )

@Composable
fun SmolLMAndroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off by default so the Claude palette is used; Material You would override it.
    dynamicColor: Boolean = false,
    content: @Composable() () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> darkScheme
            else -> lightScheme
        }
    MaterialTheme(colorScheme = colorScheme, content = content, typography = AppTypography)
}
