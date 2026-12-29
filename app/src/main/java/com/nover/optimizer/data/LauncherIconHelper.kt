package com.nover.optimizer.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.nover.optimizer.IconShape
import com.nover.optimizer.MainActivity
import com.nover.optimizer.ui.theme.SeedPalette
import java.io.File

object LauncherIconHelper {
    private val aliases = mapOf(
        SeedPalette.LAVENDER to ".IconLavender",
        SeedPalette.EMERALD to ".IconEmerald",
        SeedPalette.AMBER to ".IconAmber",
        SeedPalette.OCEAN to ".IconOcean"
    )

    /** Troca o ícone OFICIAL do app na tela inicial usando activity-alias. */
    fun setOfficialLauncherIcon(context: Context, seed: SeedPalette) {
        val pm = context.packageManager
        val pkg = context.packageName
        aliases.forEach { (palette, cls) ->
            val state = if (palette == seed) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(pkg, "$pkg$cls"),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    /** Cria um atalho REAL na tela inicial com a foto exata escolhida da galeria. */
    fun pinCustomPhotoShortcut(context: Context, imagePath: String?, shape: IconShape): Boolean {
        if (imagePath.isNullOrBlank()) return false
        val file = File(imagePath)
        if (!file.exists()) return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false

        return try {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return false
            val cropped = cropToShape(raw, 256, shape)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "nover_custom_icon_${System.currentTimeMillis()}")
                .setShortLabel("NOVER")
                .setLongLabel("NOVER")
                .setIcon(IconCompat.createWithBitmap(cropped))
                .setIntent(launchIntent)
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } catch (_: Throwable) {
            false
        }
    }

    private fun cropToShape(src: Bitmap, size: Int, shape: IconShape): Bitmap {
        val minEdge = minOf(src.width, src.height)
        val xOff = (src.width - minEdge) / 2
        val yOff = (src.height - minEdge) / 2
        val square = Bitmap.createBitmap(src, xOff, yOff, minEdge, minEdge)
        val scaled = Bitmap.createScaledBitmap(square, size, size, true)

        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        val radius = when (shape) {
            IconShape.CIRCLE -> size / 2f
            IconShape.SQUIRCLE -> size * 0.28f
            IconShape.ROUNDED -> size * 0.16f
        }
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        return out
    }
}
