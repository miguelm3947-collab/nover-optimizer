package com.nover.optimizer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

enum class SeedPalette(val label: String, val primary: Color, val container: Color) {
    LAVENDER("Lavanda", Color(0xFFC9BFFF), Color(0xFF473890)),
    EMERALD("Esmeralda", Color(0xFF7FDAA6), Color(0xFF005231)),
    AMBER("Âmbar", Color(0xFFF7BD57), Color(0xFF5E4100)),
    OCEAN("Oceano", Color(0xFF8CCAFF), Color(0xFF004A73))
}

@Composable
fun NoverTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    seed: SeedPalette = SeedPalette.LAVENDER,
    customAccentArgb: Int? = null,
    content: @Composable () -> Unit
) {
    val accentColor = customAccentArgb?.let { Color(it) }
    val primaryDark = accentColor?.let { lerp(it, Color.White, 0.30f) } ?: seed.primary
    val containerDark = accentColor?.let { lerp(it, Color.Black, 0.45f) } ?: seed.container
    val primaryLight = accentColor?.let { lerp(it, Color.Black, 0.25f) } ?: seed.container
    val containerLight = accentColor?.let { lerp(it, Color.White, 0.65f) } ?: seed.primary.copy(alpha = 0.4f)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryDark,
            onPrimary = Color(0xFF14111F),
            primaryContainer = containerDark,
            onPrimaryContainer = Color(0xFFF3EFFF),
            background = Color(0xFF121117),
            surface = Color(0xFF121117),
            surfaceVariant = Color(0xFF21202A),
            onSurfaceVariant = Color(0xFFC8C3D1)
        )
    } else {
        lightColorScheme(
            primary = primaryLight,
            onPrimary = Color.White,
            primaryContainer = containerLight,
            onPrimaryContainer = Color(0xFF1C1826),
            background = Color(0xFFFDF7FF),
            surface = Color(0xFFFDF7FF),
            surfaceVariant = Color(0xFFF0EBF5),
            onSurfaceVariant = Color(0xFF49454F)
        )
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
