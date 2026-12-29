package com.nover.optimizer.data

import android.content.Context
import android.net.Uri
import com.nover.optimizer.BrandingState
import com.nover.optimizer.GameProfile
import com.nover.optimizer.IconShape
import com.nover.optimizer.RendererApi
import com.nover.optimizer.ui.theme.SeedPalette
import org.json.JSONObject
import java.io.File

class NoverPrefs(private val context: Context) {
    private val prefs = context.getSharedPreferences("nover_prefs_v2", Context.MODE_PRIVATE)

    fun saveTheme(darkTheme: Boolean, seed: SeedPalette) {
        prefs.edit()
            .putBoolean("dark_theme", darkTheme)
            .putString("seed", seed.name)
            .apply()
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)

    fun loadSeed(): SeedPalette {
        val raw = prefs.getString("seed", SeedPalette.LAVENDER.name) ?: SeedPalette.LAVENDER.name
        return SeedPalette.entries.firstOrNull { it.name == raw } ?: SeedPalette.LAVENDER
    }

    fun saveBranding(state: BrandingState) {
        prefs.edit()
            .putString("icon_path", state.iconPath)
            .putString("banner_path", state.bannerPath)
            .putString("icon_shape", state.iconShape.name)
            .putFloat("banner_dim", state.bannerDim)
            .putFloat("banner_blur", state.bannerBlurDp)
            .apply()
    }

    fun loadBranding(): BrandingState {
        val iconPath = prefs.getString("icon_path", null)?.takeIf { File(it).exists() }
        val bannerPath = prefs.getString("banner_path", null)?.takeIf { File(it).exists() }
        val shapeRaw = prefs.getString("icon_shape", IconShape.SQUIRCLE.name)
        val shape = IconShape.entries.firstOrNull { it.name == shapeRaw } ?: IconShape.SQUIRCLE
        return BrandingState(
            iconPath = iconPath,
            bannerPath = bannerPath,
            iconShape = shape,
            bannerDim = prefs.getFloat("banner_dim", 0.68f),
            bannerBlurDp = prefs.getFloat("banner_blur", 0f)
        )
    }

    /** Copia a imagem da galeria para o armazenamento interno do app para nunca perder permissão. */
    fun importImage(uri: Uri, targetName: String): String? {
        return try {
            val outFile = File(context.filesDir, "${targetName}_${System.currentTimeMillis()}.img")
            // Limpa cópias antigas do mesmo tipo
            context.filesDir.listFiles { f -> f.name.startsWith("${targetName}_") }?.forEach { it.delete() }
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (outFile.exists() && outFile.length() > 0) outFile.absolutePath else null
        } catch (_: Throwable) {
            null
        }
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Throwable) {}
    }

    fun saveGameProfile(profile: GameProfile) {
        val obj = JSONObject().apply {
            put("perfMode", profile.perfMode)
            put("xiaomiSpeedMode", profile.xiaomiSpeedMode)
            put("renderer", profile.renderer.name)
            put("angleEnabled", profile.angleEnabled)
            put("downscale", profile.downscale.toDouble())
        }
        prefs.edit().putString("game_${profile.packageName}", obj.toString()).apply()
    }

    fun applySavedProfile(base: GameProfile): GameProfile {
        val raw = prefs.getString("game_${base.packageName}", null) ?: return base
        return try {
            val obj = JSONObject(raw)
            val renderer = RendererApi.entries.firstOrNull {
                it.name == obj.optString("renderer", RendererApi.OPENGL.name)
            } ?: RendererApi.OPENGL
            base.copy(
                perfMode = obj.optBoolean("perfMode", false),
                xiaomiSpeedMode = obj.optBoolean("xiaomiSpeedMode", false),
                renderer = renderer,
                angleEnabled = obj.optBoolean("angleEnabled", false) && renderer == RendererApi.VULKAN,
                downscale = obj.optDouble("downscale", 1.0).toFloat().coerceIn(0.5f, 1.0f)
            )
        } catch (_: Throwable) {
            base
        }
    }
}
