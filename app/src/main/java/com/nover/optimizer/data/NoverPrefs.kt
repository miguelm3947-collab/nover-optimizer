package com.nover.optimizer.data

import android.content.Context
import android.net.Uri
import com.nover.optimizer.*
import com.nover.optimizer.ui.theme.SeedPalette
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class NoverPrefs(private val context: Context) {
    private val prefs = context.getSharedPreferences("nover_prefs_v3", Context.MODE_PRIVATE)

    fun saveTheme(darkTheme: Boolean, seed: SeedPalette) {
        prefs.edit().putBoolean("dark_theme", darkTheme).putString("seed", seed.name).apply()
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)

    fun loadSeed(): SeedPalette {
        val raw = prefs.getString("seed", SeedPalette.LAVENDER.name)
        return SeedPalette.entries.firstOrNull { it.name == raw } ?: SeedPalette.LAVENDER
    }

    fun saveRefreshSettings(hz: Int, brand: RefreshBrand) {
        prefs.edit()
            .putInt("global_refresh_hz", hz)
            .putString("refresh_brand", brand.name)
            .apply()
    }

    fun loadGlobalRefreshHz(): Int = prefs.getInt("global_refresh_hz", 0)

    fun loadRefreshBrand(): RefreshBrand {
        val raw = prefs.getString("refresh_brand", RefreshBrand.AUTO.name)
        return RefreshBrand.entries.firstOrNull { it.name == raw } ?: RefreshBrand.AUTO
    }

    fun saveBranding(state: BrandingState) {
        prefs.edit()
            .putString("icon_path", state.iconPath)
            .putString("banner_path", state.bannerPath)
            .putString("icon_shape", state.iconShape.name)
            .putFloat("banner_dim", state.bannerDim)
            .putFloat("banner_blur", state.bannerBlurDp)
            .putBoolean("extract_banner_color", state.extractColorFromBanner)
            .apply {
                if (state.bannerAccentArgb != null) putInt("banner_accent", state.bannerAccentArgb)
                else remove("banner_accent")
            }
            .apply()
    }

    fun loadBranding(): BrandingState {
        val iconPath = prefs.getString("icon_path", null)?.takeIf { File(it).exists() }
        val bannerPath = prefs.getString("banner_path", null)?.takeIf { File(it).exists() }
        val shapeRaw = prefs.getString("icon_shape", IconShape.SQUIRCLE.name)
        val shape = IconShape.entries.firstOrNull { it.name == shapeRaw } ?: IconShape.SQUIRCLE
        val hasAccent = prefs.contains("banner_accent")
        return BrandingState(
            iconPath = iconPath,
            bannerPath = bannerPath,
            iconShape = shape,
            bannerDim = prefs.getFloat("banner_dim", 0.68f),
            bannerBlurDp = prefs.getFloat("banner_blur", 0f),
            extractColorFromBanner = prefs.getBoolean("extract_banner_color", false),
            bannerAccentArgb = if (hasAccent) prefs.getInt("banner_accent", 0) else null
        )
    }

    fun importImage(uri: Uri, targetName: String): String? = try {
        val outFile = File(context.filesDir, "${targetName}_${System.currentTimeMillis()}.img")
        context.filesDir.listFiles { f -> f.name.startsWith("${targetName}_") }?.forEach { it.delete() }
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (outFile.exists() && outFile.length() > 0) outFile.absolutePath else null
    } catch (_: Throwable) {
        null
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        try { File(path).takeIf { it.exists() }?.delete() } catch (_: Throwable) {}
    }

    fun saveGameProfile(profile: GameProfile) {
        val obj = JSONObject().apply {
            put("perfMode", profile.perfMode)
            put("xiaomiSpeedMode", profile.xiaomiSpeedMode)
            put("renderer", profile.renderer.name)
            put("angleEnabled", profile.angleEnabled)
            put("downscale", profile.downscale.toDouble())
            put("refreshRateHz", profile.refreshRateHz)
            put("focusDnd", profile.focusDnd)
            put("killBgOnLaunch", profile.killBgOnLaunch)
            put("autoRestoreOnExit", profile.autoRestoreOnExit)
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
                downscale = obj.optDouble("downscale", 1.0).toFloat().coerceIn(0.2f, 1.0f),
                refreshRateHz = obj.optInt("refreshRateHz", 0),
                focusDnd = obj.optBoolean("focusDnd", false),
                killBgOnLaunch = obj.optBoolean("killBgOnLaunch", false),
                autoRestoreOnExit = obj.optBoolean("autoRestoreOnExit", true)
            )
        } catch (_: Throwable) {
            base
        }
    }

    fun saveHistory(list: List<DnaHistoryEntry>) {
        val arr = JSONArray()
        list.take(15).forEach { e ->
            arr.put(JSONObject().apply {
                put("t", e.timestamp)
                put("b", e.beforeScore)
                put("a", e.afterScore)
                put("n", e.note)
            })
        }
        prefs.edit().putString("dna_history", arr.toString()).apply()
    }

    fun loadHistory(): List<DnaHistoryEntry> {
        val raw = prefs.getString("dna_history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(DnaHistoryEntry(o.optString("t"), o.optInt("b"), o.optInt("a"), o.optString("n")))
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Exporta tema e todos os perfis de jogos em JSON */
    fun exportConfigJson(): String {
        val root = JSONObject()
        root.put("version", 3)
        root.put("darkTheme", loadDarkTheme())
        root.put("seed", loadSeed().name)
        val b = loadBranding()
        root.put("iconShape", b.iconShape.name)
        root.put("bannerDim", b.bannerDim.toDouble())
        root.put("bannerBlurDp", b.bannerBlurDp.toDouble())
        root.put("extractColorFromBanner", b.extractColorFromBanner)
        root.put("globalRefreshHz", loadGlobalRefreshHz())
        root.put("refreshBrand", loadRefreshBrand().name)

        val gamesObj = JSONObject()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith("game_") && v is String) {
                gamesObj.put(k.removePrefix("game_"), JSONObject(v))
            }
        }
        root.put("games", gamesObj)
        return root.toString(2)
    }

    /** Importa tema e perfis de jogos de um JSON */
    fun importConfigJson(raw: String): Boolean = try {
        val root = JSONObject(raw)
        val editor = prefs.edit()
        if (root.has("darkTheme")) editor.putBoolean("dark_theme", root.getBoolean("darkTheme"))
        if (root.has("seed")) editor.putString("seed", root.getString("seed"))
        if (root.has("iconShape")) editor.putString("icon_shape", root.getString("iconShape"))
        if (root.has("bannerDim")) editor.putFloat("banner_dim", root.getDouble("bannerDim").toFloat())
        if (root.has("bannerBlurDp")) editor.putFloat("banner_blur", root.getDouble("bannerBlurDp").toFloat())
        if (root.has("extractColorFromBanner")) editor.putBoolean("extract_banner_color", root.getBoolean("extractColorFromBanner"))
        if (root.has("globalRefreshHz")) editor.putInt("global_refresh_hz", root.getInt("globalRefreshHz"))
        if (root.has("refreshBrand")) editor.putString("refresh_brand", root.getString("refreshBrand"))
        val gamesObj = root.optJSONObject("games")
        if (gamesObj != null) {
            val keys = gamesObj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                editor.putString("game_$pkg", gamesObj.getJSONObject(pkg).toString())
            }
        }
        editor.apply()
        true
    } catch (_: Throwable) {
        false
    }
}
