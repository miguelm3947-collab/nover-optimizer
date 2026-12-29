package com.nover.optimizer

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.nover.optimizer.shizuku.ShizukuShell
import com.nover.optimizer.ui.*
import com.nover.optimizer.ui.theme.NoverTheme
import com.nover.optimizer.ui.theme.SeedPalette
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)

        val installedGames = loadInstalledGames()

        setContent {
            var darkTheme by remember { mutableStateOf(true) }
            var seed by remember { mutableStateOf(SeedPalette.LAVENDER) }
            var tab by remember { mutableIntStateOf(0) }
            var branding by remember { mutableStateOf(BrandingState()) }
            var isOptimizing by remember { mutableStateOf(false) }
            var shizukuReady by remember { mutableStateOf(ShizukuShell.hasPermission()) }
            val scope = rememberCoroutineScope()

            var logs by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
            var games by remember { mutableStateOf(installedGames) }
            var metrics by remember {
                mutableStateOf(
                    listOf(
                        DnaMetric("soc", "Hardware & CPU", "Pronto para leitura do aparelho", 92, isWeak = false),
                        DnaMetric("display", "Taxa de atualização", "Verifique suporte a 90/120Hz", 90, isWeak = false),
                        DnaMetric(
                            "anim", "Escala de animações", "Reduz para 0.5x para respostas mais rápidas", 52, isWeak = true,
                            fixCmd = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5"
                        ),
                        DnaMetric(
                            "bg", "Processos em 2º plano", "Encerra caches ociosos via ADB", 44, isWeak = true,
                            fixCmd = "cmd activity kill-all"
                        ),
                        DnaMetric(
                            "dex", "Compilação ART (Dexopt)", "Otimiza pacotes instalados", 48, isWeak = true,
                            fixCmd = "cmd package bg-dexopt-job"
                        ),
                        DnaMetric(
                            "trim", "TRIM do armazenamento", "Reduz latência de escrita", 54, isWeak = true,
                            fixCmd = "sm fstrim"
                        )
                    )
                )
            }

            fun appendLog(cmd: String, out: String, code: Int) {
                val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                logs = listOf(LogEntry(time, cmd, out, code)) + logs.take(60)
            }

            val dnaScore = remember(metrics) {
                if (metrics.isEmpty()) 0 else metrics.map { it.score }.average().toInt()
            }

            NoverTheme(darkTheme = darkTheme, seed = seed) {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Rounded.Home, null) }, label = { Text("Início") })
                            NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Rounded.SportsEsports, null) }, label = { Text("Jogos") })
                            NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Rounded.Palette, null) }, label = { Text("Estilo") })
                            NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Rounded.Terminal, null) }, label = { Text("ADB") })
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        when (tab) {
                            0 -> HomeScreen(
                                branding = branding,
                                shizukuReady = shizukuReady,
                                dnaScore = dnaScore,
                                metrics = metrics,
                                isOptimizing = isOptimizing,
                                onOpenCustomize = { tab = 2 },
                                onConnectShizuku = {
                                    ShizukuShell.requestPermission()
                                    shizukuReady = ShizukuShell.hasPermission()
                                },
                                onRescanClick = {
                                    metrics = metrics.map {
                                        if (it.isWeak) it.copy(fixed = false, score = 48) else it
                                    }
                                },
                                onOptimizeClick = {
                                    scope.launch {
                                        isOptimizing = true
                                        shizukuReady = ShizukuShell.hasPermission()
                                        val updated = metrics.toMutableList()
                                        for (i in updated.indices) {
                                            val m = updated[i]
                                            if (m.isWeak && !m.fixed && m.fixCmd != null) {
                                                val res = ShizukuShell.run(m.fixCmd)
                                                appendLog(res.command, res.output, res.exitCode)
                                                if (res.exitCode == 0) {
                                                    updated[i] = m.copy(fixed = true, score = 94)
                                                    metrics = updated.toList()
                                                }
                                            }
                                        }
                                        isOptimizing = false
                                    }
                                }
                            )

                            1 -> GamesScreen(
                                games = games,
                                onApplyProfile = { profile ->
                                    scope.launch {
                                        games = games.map { if (it.packageName == profile.packageName) profile else it }
                                        val modeStr = if (profile.perfMode) "performance" else "standard"
                                        val cmds = buildList {
                                            add("cmd game mode $modeStr ${profile.packageName}")
                                            if (profile.xiaomiSpeedMode) add("settings put system speed_mode_enable 1")
                                            add("setprop debug.hwui.renderer ${profile.renderer.hwuiProp}")
                                            if (profile.renderer == RendererApi.VULKAN && profile.angleEnabled) {
                                                add("settings put global angle_gl_driver_selection_pkgs ${profile.packageName}")
                                                add("settings put global angle_gl_driver_selection_values angle")
                                            }
                                            add("cmd game set --mode 2 --downscale ${"%.2f".format(Locale.US, profile.downscale)} ${profile.packageName}")
                                        }
                                        cmds.forEach { cmd ->
                                            val res = ShizukuShell.run(cmd)
                                            appendLog(res.command, res.output, res.exitCode)
                                        }
                                        tab = 3
                                    }
                                }
                            )

                            2 -> CustomScreen(
                                branding = branding,
                                seed = seed,
                                darkTheme = darkTheme,
                                onUpdateBranding = { branding = it },
                                onChangeSeed = { seed = it },
                                onToggleDarkTheme = { darkTheme = !darkTheme }
                            )

                            3 -> AdbLogScreen(
                                shizukuReady = shizukuReady,
                                logs = logs,
                                onRequestShizuku = {
                                    ShizukuShell.requestPermission()
                                    shizukuReady = ShizukuShell.hasPermission()
                                },
                                onClearLogs = { logs = emptyList() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun loadInstalledGames(): List<GameProfile> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != packageName }
            .take(30)

        return apps.map { info ->
            GameProfile(
                packageName = info.packageName,
                appName = pm.getApplicationLabel(info).toString()
            )
        }
    }
}
