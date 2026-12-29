package com.nover.optimizer

import android.net.Uri

enum class RendererApi(val label: String, val hwuiProp: String) {
    OPENGL("OpenGL", "opengl"),
    SKIAGL("SkiaGL", "skiagl"),
    VULKAN("Vulkan", "skiavk")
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
    val perfMode: Boolean = false,
    val xiaomiSpeedMode: Boolean = false,
    val renderer: RendererApi = RendererApi.OPENGL,
    val angleEnabled: Boolean = false,
    val downscale: Float = 1.0f
)

data class BrandingState(
    val iconUri: Uri? = null,
    val bannerUri: Uri? = null,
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
