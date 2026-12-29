package com.nover.optimizer.tile

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nover.optimizer.shizuku.ShizukuShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoverSpeedTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        if (!ShizukuShell.hasPermission()) {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.subtitle = "Sem Shizuku"
            tile.updateTile()
            return
        }
        scope.launch {
            val res = ShizukuShell.run("settings get system speed_mode_enable", timeoutMs = 4000L)
            val isOn = res.output.trim() == "1"
            tile.state = if (isOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.subtitle = if (isOn) "Ativo" else "Normal"
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        if (!ShizukuShell.hasPermission()) return
        val nextOn = tile.state != Tile.STATE_ACTIVE
        scope.launch {
            val res = ShizukuShell.run("settings put system speed_mode_enable ${if (nextOn) "1" else "0"}", timeoutMs = 4000L)
            if (res.exitCode == 0) {
                tile.state = if (nextOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                tile.subtitle = if (nextOn) "Ativo" else "Normal"
                tile.updateTile()
            }
        }
    }
}
