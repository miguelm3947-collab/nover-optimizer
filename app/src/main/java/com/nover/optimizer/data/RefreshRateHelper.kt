package com.nover.optimizer.data

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import kotlin.math.roundToInt

enum class RefreshBrand(val label: String, val note: String) {
    AUTO("Auto", "Detecta automaticamente a marca do aparelho"),
    UNIVERSAL("Universal", "Chaves padrão do Android"),
    XIAOMI("Xiaomi/POCO", "MIUI / HyperOS / Redmi"),
    SAMSUNG("Samsung", "One UI"),
    MOTOROLA("Motorola", "MyUX / Hello UI"),
    VIVO("Vivo/iQOO", "FuntouchOS / OriginOS"),
    ONEPLUS("OnePlus/OPPO", "ColorOS / OxygenOS / Realme")
}

object RefreshRateHelper {
    val selectableRates = listOf(0, 60, 90, 120, 144)

    fun detectBrand(): RefreshBrand {
        val m = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return when {
            m.contains("xiaomi") || m.contains("poco") || m.contains("redmi") -> RefreshBrand.XIAOMI
            m.contains("samsung") -> RefreshBrand.SAMSUNG
            m.contains("motorola") || m.contains("moto") -> RefreshBrand.MOTOROLA
            m.contains("vivo") || m.contains("iqoo") -> RefreshBrand.VIVO
            m.contains("oneplus") || m.contains("oppo") || m.contains("realme") || m.contains("oplus") -> RefreshBrand.ONEPLUS
            else -> RefreshBrand.UNIVERSAL
        }
    }

    fun resolveBrand(selected: RefreshBrand): RefreshBrand {
        return if (selected == RefreshBrand.AUTO) detectBrand() else selected
    }

    @Suppress("DEPRECATION")
    fun getSupportedRates(activity: Activity): List<Int> {
        return try {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                (activity.getSystemService(Activity.WINDOW_SERVICE) as WindowManager).defaultDisplay
            }
            val rates = display?.supportedModes
                ?.map { it.refreshRate.roundToInt() }
                ?.filter { it in 30..240 }
                ?.distinct()
                ?.sorted()
                .orEmpty()
            if (rates.isNotEmpty()) rates else listOf(60)
        } catch (_: Throwable) {
            listOf(60)
        }
    }

    fun buildApplyCommands(hz: Int, selectedBrand: RefreshBrand): List<String> {
        val brand = resolveBrand(selectedBrand)
        if (hz <= 0) return buildRestoreCommands(brand)

        return when (brand) {
            RefreshBrand.XIAOMI -> listOf(
                "settings put system peak_refresh_rate $hz",
                "settings put system user_refresh_rate $hz",
                "settings put system min_refresh_rate ${hz}.0",
                "settings put secure miui_refresh_rate $hz",
                "settings put secure user_refresh_rate $hz"
            )
            RefreshBrand.SAMSUNG -> listOf(
                "settings put system peak_refresh_rate ${hz}.0",
                "settings put system min_refresh_rate ${hz}.0",
                "settings put secure refresh_rate_mode ${if (hz >= 90) 1 else 0}"
            )
            RefreshBrand.MOTOROLA -> listOf(
                "settings put system peak_refresh_rate ${hz}.0",
                "settings put system min_refresh_rate ${hz}.0",
                "settings put system user_refresh_rate $hz"
            )
            RefreshBrand.VIVO -> listOf(
                "settings put system peak_refresh_rate ${hz}.0",
                "settings put system min_refresh_rate ${hz}.0",
                "settings put system user_refresh_rate $hz",
                "settings put global peak_refresh_rate ${hz}.0"
            )
            RefreshBrand.ONEPLUS -> {
                val oplusVal = when {
                    hz <= 60 -> 2
                    hz <= 90 -> 1
                    else -> 3
                }
                listOf(
                    "settings put system peak_refresh_rate ${hz}.0",
                    "settings put system min_refresh_rate ${hz}.0",
                    "settings put secure oplus_customize_screen_refresh_rate $oplusVal"
                )
            }
            RefreshBrand.UNIVERSAL, RefreshBrand.AUTO -> listOf(
                "settings put system peak_refresh_rate ${hz}.0",
                "settings put system min_refresh_rate ${hz}.0",
                "settings put system user_refresh_rate ${hz}.0"
            )
        }
    }

    fun buildRestoreCommands(selectedBrand: RefreshBrand): List<String> {
        val brand = resolveBrand(selectedBrand)
        val base = mutableListOf(
            "settings delete system min_refresh_rate",
            "settings delete system peak_refresh_rate",
            "settings delete system user_refresh_rate"
        )
        when (brand) {
            RefreshBrand.XIAOMI -> {
                base.add("settings delete secure miui_refresh_rate")
                base.add("settings delete secure user_refresh_rate")
            }
            RefreshBrand.SAMSUNG -> {
                base.add("settings delete secure refresh_rate_mode")
            }
            RefreshBrand.VIVO -> {
                base.add("settings delete global peak_refresh_rate")
            }
            RefreshBrand.ONEPLUS -> {
                base.add("settings put secure oplus_customize_screen_refresh_rate 0")
            }
            else -> Unit
        }
        return base
    }

    fun buildAllBrandsRestoreCommands(): List<String> = listOf(
        "settings delete system min_refresh_rate",
        "settings delete system peak_refresh_rate",
        "settings delete system user_refresh_rate",
        "settings delete secure miui_refresh_rate",
        "settings delete secure user_refresh_rate",
        "settings delete secure refresh_rate_mode",
        "settings delete global peak_refresh_rate",
        "settings delete secure oplus_customize_screen_refresh_rate"
    )

    fun previewSummary(hz: Int, selectedBrand: RefreshBrand): String {
        val brand = resolveBrand(selectedBrand)
        return if (hz <= 0) {
            "Padrão (${brand.label}): remove limites fixos para taxa adaptativa."
        } else {
            when (brand) {
                RefreshBrand.XIAOMI -> "Xiaomi/POCO: peak/user/miui_refresh_rate = ${hz}Hz"
                RefreshBrand.SAMSUNG -> "Samsung: peak/min = ${hz}.0Hz + refresh_rate_mode"
                RefreshBrand.MOTOROLA -> "Motorola: peak/min/user_refresh_rate = ${hz}Hz"
                RefreshBrand.VIVO -> "Vivo/iQOO: system + global peak/min/user = ${hz}Hz"
                RefreshBrand.ONEPLUS -> "OnePlus/OPPO/Realme: peak/min = ${hz}.0Hz + oplus_customize_screen_refresh_rate"
                else -> "Universal: peak/min/user_refresh_rate = ${hz}.0Hz"
            }
        }
    }
}
