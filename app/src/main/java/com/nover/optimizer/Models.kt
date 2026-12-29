package com.nover.optimizer

import android.graphics.Bitmap

enum class RendererApi(val label: String, val hwuiProp: String, val desc: String) {
    OPENGL("OpenGL", "opengl", "Maior compatibilidade"),
    SKIAGL("SkiaGL", "skiagl", "UI e 2D mais fluidos"),
    VULKAN("Vulkan", "skiavk", "Menor carga na CPU")
}

enum class IconShape(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Círculo"),
    ROUNDED("Quadrado")
}

data class DnaMetric(
    val id: String,
    val title: String,
    val detail: String,
    val score: Int,
    val isWeak: Boolean,
    val fixCmd: String? = null,
    val fixed: Boolean = false
)

data class GameProfile(
    val packageName: String,
    val appName: String,
    val isGame: Boolean = false,
    val icon: Bitmap? = null,
    val perfMode: Boolean = false,
    val xiaomiSpeedMode: Boolean = false,
    val renderer: RendererApi = RendererApi.OPENGL,
    val angleEnabled: Boolean = false,
    val downscale: Float = 1.0f
)

data class BrandingState(
    val iconPath: String? = null,
    val bannerPath: String? = null,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val bannerDim: Float = 0.68f,
    val bannerBlurDp: Float = 0f
)

data class LogEntry(
    val timestamp: String,
    val command: String,
    val output: String,
    val exitCode: Int
)
