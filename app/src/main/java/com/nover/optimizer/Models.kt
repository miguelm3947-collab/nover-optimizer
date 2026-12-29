package com.nover.optimizer

import android.graphics.Bitmap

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

enum class QuickProfile(val label: String, val desc: String) {
    BALANCED("Equilibrado", "Animações 0.75x e modo padrão"),
    BATTERY("Bateria", "60Hz e modo econômico"),
    GAMER("Gamer", "120Hz, speed_mode e anim. 0.5x"),
    COOL("Frio", "60Hz, sem turbo e kill-all")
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

data class DeviceTelemetry(
    val ramFreeGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val storageFreeText: String = "—",
    val batteryTempC: Float = 0f,
    val batteryLevel: Int = 0,
    val batteryVoltageMv: Int = 0,
    val batteryHealth: String = "Boa",
    val loaded: Boolean = false
)

data class DnaHistoryEntry(
    val timestamp: String,
    val beforeScore: Int,
    val afterScore: Int,
    val note: String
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
    val downscale: Float = 1.0f,
    val refreshRateHz: Int = 0, // 0 = padrão, 60, 90, 120
    val focusDnd: Boolean = false,
    val killBgOnLaunch: Boolean = false,
    val autoRestoreOnExit: Boolean = true
)

data class BrandingState(
    val iconPath: String? = null,
    val bannerPath: String? = null,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val bannerDim: Float = 0.68f,
    val bannerBlurDp: Float = 0f,
    val extractColorFromBanner: Boolean = false,
    val bannerAccentArgb: Int? = null
)

data class LogEntry(
    val timestamp: String,
    val command: String,
    val output: String,
    val exitCode: Int
)
