package com.nover.optimizer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class SeedPalette(val label: String, val primary: Color, val container: Color) {
    LAVENDER("Lavanda", Color(0xFFC9BFFF), Color(0xFF473890)),
    EMERALD("Esmeralda", Color(0xFF7FDAA6), Color(0xFF005231)),
    AMBER("Âmbar", Color(0xFFF7BD57), Color(0xFF5E4100)),
    OCEAN("Oceano", Color(0xFF8CCAFF), Color(0xFF004A73))
}

@Composable
fun NoverTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useDynamicColor: Boolean = false,
    seed: SeedPalette = SeedPalette.LAVENDER,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = seed.primary,
            onPrimary = Color(0xFF1A1530),
            primaryContainer = seed.container,
            onPrimaryContainer = Color(0xFFF0ECFF),
            background = Color(0xFF121117),
            surface = Color(0xFF121117),
            surfaceVariant = Color(0xFF21202A),
            onSurfaceVariant = Color(0xFFC8C3D1)
        )
        else -> lightColorScheme(
            primary = seed.container,
            onPrimary = Color.White,
            primaryContainer = seed.primary.copy(alpha = 0.4f),
            onPrimaryContainer = Color(0xFF1C1826),
            background = Color(0xFFFDF7FF),
            surface = Color(0xFFFDF7FF),
            surfaceVariant = Color(0xFFF0EBF5),
            onSurfaceVariant = Color(0xFF49454F)
        )
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
