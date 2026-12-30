package com.nover.optimizer

import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.net.Uri
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.nover.optimizer.data.LauncherIconHelper
import com.nover.optimizer.data.NoverPrefs
import com.nover.optimizer.data.RefreshBrand
import com.nover.optimizer.data.RefreshRateHelper
import com.nover.optimizer.data.UpdateChecker
import com.nover.optimizer.shizuku.ShizukuShell
import com.nover.optimizer.ui.*
import com.nover.optimizer.ui.theme.NoverTheme
import com.nover.optimizer.ui.theme.PaletteExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val shizukuRunningState = mutableStateOf(false)
    private val shizukuReadyState = mutableStateOf(false)

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == ShizukuShell.REQUEST_CODE) {
            shizukuRunningState.value = ShizukuShell.isShizukuRunning()
            shizukuReadyState.value = grantResult == PackageManager.PERMISSION_GRANTED
        }
    }
    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        shizukuRunningState.value = true
        shizukuReadyState.value = ShizukuShell.hasPermission()
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shizukuRunningState.value = false
        shizukuReadyState.value = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = NoverPrefs(this)

        shizukuRunningState.value = ShizukuShell.isShizukuRunning()
        shizukuReadyState.value = ShizukuShell.hasPermission()
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)

        val deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}"

        setContent {
            var darkTheme by remember { mutableStateOf(prefs.loadDarkTheme()) }
            var seed by remember { mutableStateOf(prefs.loadSeed()) }
            var branding by remember { mutableStateOf(prefs.loadBranding()) }
            var history by remember { mutableStateOf(prefs.loadHistory()) }
            var tab by remember { mutableIntStateOf(0) }
            var isOptimizing by remember { mutableStateOf(false) }
            var isScanning by remember { mutableStateOf(false) }
            var optStatusText by remember { mutableStateOf<String?>(null) }
            var telemetry by remember { mutableStateOf(DeviceTelemetry()) }
            var globalRefreshHz by remember { mutableIntStateOf(prefs.loadGlobalRefreshHz()) }
            var refreshBrand by remember { mutableStateOf(prefs.loadRefreshBrand()) }
            val supportedRates = remember { RefreshRateHelper.getSupportedRates(this@MainActivity) }
            var activeWatchPkg by remember { mutableStateOf<String?>(null) }
            var activeWatchName by remember { mutableStateOf<String?>(null) }
            var showRestoreDialog by remember { mutableStateOf(false) }
            var updateMessage by remember { mutableStateOf<String?>(null) }
            var updateHasNew by remember { mutableStateOf(false) }
            var updateDownloadUrl by remember { mutableStateOf<String?>(null) }
            var isCheckingUpdate by remember { mutableStateOf(false) }

            val shizukuRunning by shizukuRunningState
            val shizukuReady by shizukuReadyState
            val scope = rememberCoroutineScope()

            var logs by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
            var games by remember { mutableStateOf<List<GameProfile>>(emptyList()) }
            var metrics by remember { mutableStateOf(defaultMetrics()) }

            fun appendLog(cmd: String, out: String, code: Int) {
                val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                logs = listOf(LogEntry(time, cmd, out, code)) + logs.take(80)
            }

            fun recordHistory(before: Int, after: Int, note: String) {
                val stamp = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                val updated = (listOf(DnaHistoryEntry(stamp, before, after, note)) + history).take(15)
                history = updated
                prefs.saveHistory(updated)
            }

            fun readTelemetryNative(): DeviceTelemetry {
                return try {
                    val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
                    val mi = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(mi)
                    val freeRamGb = mi.availMem.toFloat() / (1024f * 1024f * 1024f)
                    val totalRamGb = mi.totalMem.toFloat() / (1024f * 1024f * 1024f)

                    val stat = StatFs(Environment.getDataDirectory().path)
                    val freeGb = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
                    val freeText = String.format(Locale.US, "%.1f GB", freeGb)

                    val battIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                    val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
                    val tempRaw = battIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
                    val voltage = battIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

                    DeviceTelemetry(
                        ramFreeGb = freeRamGb,
                        ramTotalGb = totalRamGb,
                        storageFreeText = freeText,
                        batteryTempC = tempRaw / 10f,
                        batteryLevel = pct,
                        batteryVoltageMv = voltage,
                        loaded = true
                    )
                } catch (_: Throwable) {
                    DeviceTelemetry()
                }
            }

            suspend fun readTelemetry(): DeviceTelemetry = withContext(Dispatchers.IO) {
                readTelemetryNative()
            }

            suspend fun refreshRealDna() {
                telemetry = readTelemetry()
                if (!ShizukuShell.hasPermission()) {
                    metrics = defaultMetrics()
                    return
                }
                isScanning = true
                telemetry = readTelemetry()
                val animRes = ShizukuShell.run("settings get global window_animation_scale", 5000L)
                val animVal = animRes.output.toFloatOrNull() ?: 1.0f
                val animOptimized = animRes.exitCode == 0 && animVal <= 0.5f

                val speedRes = ShizukuShell.run("settings get system speed_mode_enable", 5000L)
                val perfOpenRes = ShizukuShell.run("settings get system POWER_PERFORMANCE_MODE_OPEN", 5000L)
                val speedVal = speedRes.output.trim() == "1" || perfOpenRes.output.trim() == "1"

                metrics = listOf(
                    DnaMetric("soc", "Hardware & Bateria", "${deviceLabel} • ${String.format(Locale.US, "%.1f°C", telemetry.batteryTempC)}", if (telemetry.batteryTempC >= 42f) 68 else 92, isWeak = false),
                    DnaMetric("speed", "Energia (Xiaomi / HyperOS)", if (speedVal) "Desempenho ativo" else "Balanceado", if (speedVal) 96 else 78, isWeak = false),
                    DnaMetric(
                        "anim", "Escala de animações",
                        if (animOptimized) "Otimizada em ${animVal}x" else "Atual em ${animVal}x (ideal: 0.5x)",
                        if (animOptimized) 95 else 52, isWeak = true, fixed = animOptimized,
                        fixCmd = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5"
                    ),
                    DnaMetric("bg", "Apps em 2º plano", "Encerra caches ociosos", 46, isWeak = true, fixCmd = "cmd activity kill-all"),
                    DnaMetric("dex", "Otimização ART (Speed)", "Compila perfil do app e sistema", 50, isWeak = true, fixCmd = "cmd package compile -m speed-profile -f com.nover.optimizer || cmd package bg-dexopt-job"),
                    DnaMetric("trim", "Limpeza de cache & TRIM", "Libera cache e reduz latência", 54, isWeak = true, fixCmd = "pm trim-caches 999999999999")
                )
                isScanning = false
            }

            suspend fun applyGameCommands(profile: GameProfile) {
                prefs.saveGameProfile(profile)
                games = games.map { if (it.packageName == profile.packageName) profile else it }
                val modeStr = if (profile.perfMode) "performance" else "standard"
                val cmds = buildList {
                    if (profile.killBgOnLaunch) add("cmd activity kill-all")
                    if (profile.focusDnd) add("cmd notification set_dnd on")
                    add("cmd game mode $modeStr ${profile.packageName}")
                    if (profile.xiaomiSpeedMode) {
                        add("settings put system POWER_SAVE_MODE_OPEN 0")
                        add("settings put system POWER_PERFORMANCE_MODE_OPEN 1")
                        add("settings put system power_mode high-performance")
                        add("settings put system speed_mode_enable 1")
                        add("cmd power set-fixed-performance-mode-enabled true")
                    } else {
                        add("settings put system POWER_PERFORMANCE_MODE_OPEN 0")
                        add("settings put system power_mode middle")
                        add("settings put system speed_mode_enable 0")
                        add("cmd power set-fixed-performance-mode-enabled false")
                    }
                    if (profile.refreshRateHz > 0) {
                        addAll(RefreshRateHelper.buildApplyCommands(profile.refreshRateHz, refreshBrand))
                    }
                    add("setprop debug.hwui.renderer ${profile.renderer.hwuiProp}")
                    if (profile.renderer == RendererApi.VULKAN && profile.angleEnabled) {
                        add("settings put global angle_gl_driver_selection_pkgs ${profile.packageName}")
                        add("settings put global angle_gl_driver_selection_values angle")
                    } else {
                        add("settings delete global angle_gl_driver_selection_pkgs")
                        add("settings delete global angle_gl_driver_selection_values")
                    }
                    if (profile.downscale >= 0.99f) {
                        add("cmd game reset ${profile.packageName}")
                    } else {
                        val ds = String.format(Locale.US, "%.2f", profile.downscale)
                        add("cmd game set --mode 2 --downscale $ds ${profile.packageName}")
                    }
                }
                cmds.forEach { cmd ->
                    val res = ShizukuShell.run(cmd)
                    appendLog(res.command, res.output, res.exitCode)
                }
            }

            suspend fun restoreAfterGame(pkg: String) {
                val restoreCmds = listOf(
                    "settings put system POWER_PERFORMANCE_MODE_OPEN 0",
                    "settings put system power_mode middle",
                    "settings put system speed_mode_enable 0",
                    "cmd power set-fixed-performance-mode-enabled false",
                    "cmd notification set_dnd off",
                    "cmd game reset $pkg"
                ) + if (globalRefreshHz > 0) {
                    RefreshRateHelper.buildApplyCommands(globalRefreshHz, refreshBrand)
                } else {
                    RefreshRateHelper.buildRestoreCommands(refreshBrand)
                }
                restoreCmds.forEach { cmd ->
                    val res = ShizukuShell.run(cmd, 5000L)
                    appendLog(res.command, res.output, res.exitCode)
                }
            }

            suspend fun restoreEverything() {
                if (ShizukuShell.hasPermission()) {
                    val cmds = mutableListOf(
                        "settings put global window_animation_scale 1.0",
                        "settings put global transition_animation_scale 1.0",
                        "settings put global animator_duration_scale 1.0",
                        "settings put system POWER_PERFORMANCE_MODE_OPEN 0",
                        "settings put system power_mode middle",
                        "settings put system speed_mode_enable 0",
                        "cmd power set-fixed-performance-mode-enabled false",
                        "cmd notification set_dnd off",
                        *RefreshRateHelper.buildAllBrandsRestoreCommands().toTypedArray(),
                        "settings delete global angle_gl_driver_selection_pkgs",
                        "settings delete global angle_gl_driver_selection_values"
                    )
                    games.filter {
                        it.perfMode || it.xiaomiSpeedMode || it.downscale < 0.99f || it.angleEnabled || it.refreshRateHz > 0
                    }.forEach { g ->
                        cmds.add("cmd game reset ${g.packageName}")
                    }
                    cmds.forEach { cmd ->
                        val r = ShizukuShell.run(cmd, 6000L)
                        appendLog(r.command, r.output, r.exitCode)
                    }
                }
                // Reseta estado salvo no app
                prefs.deleteImage(branding.iconPath)
                prefs.deleteImage(branding.bannerPath)
                branding = BrandingState()
                prefs.saveBranding(branding)
                games = games.map {
                    val reset = it.copy(
                        perfMode = false,
                        xiaomiSpeedMode = false,
                        renderer = RendererApi.OPENGL,
                        angleEnabled = false,
                        downscale = 1.0f,
                        refreshRateHz = 0,
                        focusDnd = false,
                        killBgOnLaunch = false,
                        autoRestoreOnExit = true
                    )
                    prefs.saveGameProfile(reset)
                    reset
                }
                globalRefreshHz = 0
                refreshBrand = RefreshBrand.AUTO
                prefs.saveRefreshSettings(0, RefreshBrand.AUTO)
                activeWatchPkg = null
                activeWatchName = null
                history = emptyList()
                prefs.saveHistory(emptyList())
                refreshRealDna()
                optStatusText = "Tudo restaurado para o padrão!"
            }

            // Carrega apps/jogos e DNA inicial
            LaunchedEffect(Unit) {
                telemetry = readTelemetryNative()
                games = withContext(Dispatchers.IO) { loadInstalledApps(prefs) }
                refreshRealDna()
            }

            // Monitora jogo ativo para restaurar configurações ao sair
            LaunchedEffect(activeWatchPkg) {
                val pkg = activeWatchPkg ?: return@LaunchedEffect
                delay(6000L) // tempo para o jogo abrir
                while (activeWatchPkg == pkg) {
                    delay(4000L)
                    if (!ShizukuShell.hasPermission()) break
                    val top = ShizukuShell.run("dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | head -n 2", 4000L).output
                    if (top.isNotBlank() && !top.contains(pkg)) {
                        restoreAfterGame(pkg)
                        activeWatchPkg = null
                        activeWatchName = null
                        Toast.makeText(this@MainActivity, "Jogo fechado: configurações restauradas!", Toast.LENGTH_SHORT).show()
                        break
                    }
                }
            }

            val dnaScore = remember(metrics) { if (metrics.isEmpty()) 0 else metrics.map { it.score }.average().toInt() }
            val customAccent = if (branding.extractColorFromBanner) branding.bannerAccentArgb else null

            NoverTheme(darkTheme = darkTheme, seed = seed, customAccentArgb = customAccent) {
                Scaffold(
                    modifier = Modifier.systemBarsPadding(),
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
                                deviceLabel = deviceLabel,
                                branding = branding,
                                shizukuRunning = shizukuRunning,
                                shizukuReady = shizukuReady,
                                dnaScore = dnaScore,
                                telemetry = telemetry,
                                metrics = metrics,
                                history = history,
                                activeGameWatchName = activeWatchName,
                                isOptimizing = isOptimizing,
                                isScanning = isScanning,
                                optStatusText = optStatusText,
                                onOpenCustomize = { tab = 2 },
                                onConnectShizuku = {
                                    shizukuRunningState.value = ShizukuShell.isShizukuRunning()
                                    if (!shizukuRunningState.value) {
                                        Toast.makeText(this@MainActivity, "Abra o app Shizuku e ative-o primeiro.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        ShizukuShell.requestPermission()
                                        shizukuReadyState.value = ShizukuShell.hasPermission()
                                    }
                                },
                                onRescanClick = {
                                    scope.launch { refreshRealDna(); optStatusText = null }
                                },
                                onQuickProfileClick = { profile ->
                                    scope.launch {
                                        if (!ShizukuShell.hasPermission()) {
                                            Toast.makeText(this@MainActivity, "Conecte o Shizuku primeiro.", Toast.LENGTH_SHORT).show()
                                            return@launch
                                        }
                                        val cmds = when (profile) {
                                            QuickProfile.BALANCED -> listOf("settings put system POWER_PERFORMANCE_MODE_OPEN 0", "settings put system power_mode middle", "settings put system speed_mode_enable 0", "cmd power set-fixed-performance-mode-enabled false", "settings put global window_animation_scale 0.75") + RefreshRateHelper.buildRestoreCommands(refreshBrand)
                                            QuickProfile.BATTERY -> listOf("settings put system POWER_PERFORMANCE_MODE_OPEN 0", "settings put system power_mode low", "settings put system speed_mode_enable 0", "cmd power set-fixed-performance-mode-enabled false") + RefreshRateHelper.buildApplyCommands(60, refreshBrand)
                                            QuickProfile.GAMER -> listOf("settings put system POWER_SAVE_MODE_OPEN 0", "settings put system POWER_PERFORMANCE_MODE_OPEN 1", "settings put system power_mode high-performance", "settings put system speed_mode_enable 1", "cmd power set-fixed-performance-mode-enabled true", "settings put global window_animation_scale 0.5") + RefreshRateHelper.buildApplyCommands(120, refreshBrand)
                                            QuickProfile.COOL -> listOf("settings put system POWER_PERFORMANCE_MODE_OPEN 0", "settings put system power_mode middle", "settings put system speed_mode_enable 0", "cmd power set-fixed-performance-mode-enabled false", "cmd activity kill-all") + RefreshRateHelper.buildApplyCommands(60, refreshBrand)
                                        }
                                        cmds.forEach { c ->
                                            val r = ShizukuShell.run(c)
                                            appendLog(r.command, r.output, r.exitCode)
                                        }
                                        optStatusText = "Perfil ${profile.label} aplicado."
                                        refreshRealDna()
                                    }
                                },
                                globalRefreshHz = globalRefreshHz,
                                refreshBrand = refreshBrand,
                                supportedRates = supportedRates,
                                onSelectRefreshBrand = { b ->
                                    refreshBrand = b
                                    prefs.saveRefreshSettings(globalRefreshHz, b)
                                },
                                onApplyRefreshRate = { hz, b ->
                                    scope.launch {
                                        refreshBrand = b
                                        globalRefreshHz = hz
                                        prefs.saveRefreshSettings(hz, b)
                                        if (!ShizukuShell.hasPermission()) {
                                            Toast.makeText(this@MainActivity, "Conecte o Shizuku primeiro para aplicar a taxa.", Toast.LENGTH_SHORT).show()
                                            return@launch
                                        }
                                        val cmds = RefreshRateHelper.buildApplyCommands(hz, b)
                                        cmds.forEach { c ->
                                            val r = ShizukuShell.run(c, 5000L)
                                            appendLog(r.command, r.output, r.exitCode)
                                        }
                                        val label = if (hz <= 0) "Padrão (adaptativa)" else "${hz}Hz"
                                        optStatusText = "Taxa de atualização: $label (${RefreshRateHelper.resolveBrand(b).label})"
                                        Toast.makeText(this@MainActivity, "Aplicado: $label", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onTrimCacheClick = {
                                    scope.launch {
                                        val r = ShizukuShell.run("pm trim-caches 999999999999")
                                        appendLog(r.command, r.output, r.exitCode)
                                        optStatusText = if (r.exitCode == 0) "Cache limpo via pm trim-caches." else r.output
                                        telemetry = readTelemetry()
                                    }
                                },
                                onOptimizeClick = {
                                    scope.launch {
                                        if (!ShizukuShell.hasPermission()) {
                                            Toast.makeText(this@MainActivity, "Conecte o Shizuku primeiro.", Toast.LENGTH_SHORT).show()
                                            tab = 3
                                            return@launch
                                        }
                                        val before = dnaScore
                                        isOptimizing = true
                                        val updated = metrics.toMutableList()
                                        var okCount = 0
                                        for (i in updated.indices) {
                                            val m = updated[i]
                                            if (m.isWeak && !m.fixed && m.fixCmd != null) {
                                                optStatusText = "Aplicando: ${m.title}..."
                                                val res = ShizukuShell.run(m.fixCmd, timeoutMs = 45_000L)
                                                appendLog(res.command, res.output, res.exitCode)
                                                if (res.exitCode == 0) {
                                                    updated[i] = m.copy(fixed = true, score = 94)
                                                    metrics = updated.toList()
                                                    okCount++
                                                }
                                            }
                                        }
                                        val after = metrics.map { it.score }.average().toInt()
                                        if (okCount > 0) recordHistory(before, after, "DNA Otimizar ($okCount ajustes)")
                                        optStatusText = if (okCount > 0) "Concluído: $okCount otimização(ões) aplicada(s)." else "Alguns comandos falharam — veja o motivo na aba ADB."
                                        isOptimizing = false
                                    }
                                }
                            )

                            1 -> GamesScreen(
                                games = games,
                                onApplyProfile = { profile ->
                                    scope.launch {
                                        applyGameCommands(profile)
                                        Toast.makeText(this@MainActivity, "Perfil aplicado em ${profile.appName}!", Toast.LENGTH_SHORT).show()
                                        tab = 3
                                    }
                                },
                                onLaunchWithProfile = { profile ->
                                    scope.launch {
                                        applyGameCommands(profile)
                                        if (profile.autoRestoreOnExit) {
                                            activeWatchPkg = profile.packageName
                                            activeWatchName = profile.appName
                                        }
                                        val launchIntent = packageManager.getLaunchIntentForPackage(profile.packageName)
                                        if (launchIntent != null) startActivity(launchIntent)
                                        else Toast.makeText(this@MainActivity, "Não foi possível abrir o jogo.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCompileGameSpeed = { profile ->
                                    scope.launch {
                                        Toast.makeText(this@MainActivity, "Compilando ${profile.appName} (speed)...", Toast.LENGTH_SHORT).show()
                                        val r = ShizukuShell.run("cmd package compile -m speed -f ${profile.packageName}", timeoutMs = 60_000L)
                                        appendLog(r.command, r.output, r.exitCode)
                                        tab = 3
                                    }
                                }
                            )

                            2 -> CustomScreen(
                                branding = branding,
                                seed = seed,
                                darkTheme = darkTheme,
                                onImportIcon = { uri ->
                                    scope.launch(Dispatchers.IO) {
                                        val saved = prefs.importImage(uri, "icon")
                                        withContext(Dispatchers.Main) {
                                            if (saved != null) {
                                                branding = branding.copy(iconPath = saved)
                                                prefs.saveBranding(branding)
                                                Toast.makeText(this@MainActivity, "Ícone salvo!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                },
                                onResetIcon = {
                                    prefs.deleteImage(branding.iconPath)
                                    branding = branding.copy(iconPath = null)
                                    prefs.saveBranding(branding)
                                },
                                onImportBanner = { uri ->
                                    scope.launch(Dispatchers.IO) {
                                        val saved = prefs.importImage(uri, "banner")
                                        val accent = PaletteExtractor.extractAccentArgb(saved)
                                        withContext(Dispatchers.Main) {
                                            if (saved != null) {
                                                branding = branding.copy(bannerPath = saved, bannerAccentArgb = accent)
                                                prefs.saveBranding(branding)
                                                Toast.makeText(this@MainActivity, "Banner salvo!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                },
                                onResetBanner = {
                                    prefs.deleteImage(branding.bannerPath)
                                    branding = branding.copy(bannerPath = null, extractColorFromBanner = false, bannerAccentArgb = null)
                                    prefs.saveBranding(branding)
                                },
                                onUpdateBranding = {
                                    branding = it
                                    prefs.saveBranding(it)
                                },
                                onChangeSeed = { seed = it; prefs.saveTheme(darkTheme, it) },
                                onToggleDarkTheme = { darkTheme = !darkTheme; prefs.saveTheme(darkTheme, seed) },
                                onExportJson = { uri ->
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            contentResolver.openOutputStream(uri)?.use { it.write(prefs.exportConfigJson().toByteArray()) }
                                            withContext(Dispatchers.Main) { Toast.makeText(this@MainActivity, "Backup JSON exportado!", Toast.LENGTH_SHORT).show() }
                                        } catch (_: Throwable) {
                                            withContext(Dispatchers.Main) { Toast.makeText(this@MainActivity, "Erro ao exportar.", Toast.LENGTH_SHORT).show() }
                                        }
                                    }
                                },
                                onApplyOfficialIcon = {
                                    LauncherIconHelper.setOfficialLauncherIcon(this@MainActivity, seed)
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Ícone oficial alterado para ${seed.label}! (pode levar alguns segundos no launcher)",
                                        Toast.LENGTH_LONG
                                    ).show()
                                },
                                updateMessage = updateMessage,
                                updateHasNew = updateHasNew,
                                isCheckingUpdate = isCheckingUpdate,
                                onCheckUpdate = {
                                    scope.launch {
                                        isCheckingUpdate = true
                                        val info = UpdateChecker.check("3.5.0")
                                        updateMessage = info.message
                                        updateHasNew = info.hasUpdate
                                        updateDownloadUrl = info.downloadUrl ?: info.releasePageUrl
                                        isCheckingUpdate = false
                                    }
                                },
                                onOpenUpdateUrl = {
                                    val url = updateDownloadUrl ?: UpdateChecker.RELEASES_PAGE
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                onRestoreAllClick = { showRestoreDialog = true },
                                onImportJson = { uri ->
                                    scope.launch(Dispatchers.IO) {
                                        val ok = try {
                                            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                                            prefs.importConfigJson(raw)
                                        } catch (_: Throwable) { false }
                                        withContext(Dispatchers.Main) {
                                            if (ok) {
                                                darkTheme = prefs.loadDarkTheme()
                                                seed = prefs.loadSeed()
                                                branding = prefs.loadBranding()
                                                games = withContext(Dispatchers.IO) { loadInstalledApps(prefs) }
                                                Toast.makeText(this@MainActivity, "Backup restaurado!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(this@MainActivity, "Arquivo JSON inválido.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            )

                            3 -> AdbLogScreen(
                                shizukuRunning = shizukuRunning,
                                shizukuReady = shizukuReady,
                                logs = logs,
                                onRequestShizuku = {
                                    shizukuRunningState.value = ShizukuShell.isShizukuRunning()
                                    if (!shizukuRunningState.value) Toast.makeText(this@MainActivity, "Shizuku não está rodando.", Toast.LENGTH_SHORT).show()
                                    else { ShizukuShell.requestPermission(); shizukuReadyState.value = ShizukuShell.hasPermission() }
                                },
                                onClearLogs = { logs = emptyList() }
                            )
                        }
                    }
                }
                if (showRestoreDialog) {
                    AlertDialog(
                        onDismissRequest = { showRestoreDialog = false },
                        title = { Text("Restaurar tudo?") },
                        text = {
                            Text("Isso vai desfazer todas as otimizações ADB/Shizuku (animações, energia, taxa de atualização, ANGLE e downscale) e restaurar os perfis e visual padrão do NOVER.")
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showRestoreDialog = false
                                    scope.launch {
                                        restoreEverything()
                                        Toast.makeText(this@MainActivity, "Tudo restaurado!", Toast.LENGTH_SHORT).show()
                                        tab = 0
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFFDC2626))
                            ) { Text("Restaurar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRestoreDialog = false }) { Text("Cancelar") }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        super.onDestroy()
    }

    private fun defaultMetrics(): List<DnaMetric> = listOf(
        DnaMetric("soc", "Sistema & Hardware", "${Build.MANUFACTURER} ${Build.MODEL}", 92, isWeak = false),
        DnaMetric("display", "Tela & Interface", "Android ${Build.VERSION.RELEASE}", 90, isWeak = false),
        DnaMetric("anim", "Escala de animações", "Reduz para 0.5x para respostas mais rápidas", 52, isWeak = true, fixCmd = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5"),
        DnaMetric("bg", "Apps em 2º plano", "Encerra caches ociosos via ADB", 46, isWeak = true, fixCmd = "cmd activity kill-all"),
        DnaMetric("dex", "Otimização ART (Speed)", "Compila perfil do app e sistema", 50, isWeak = true, fixCmd = "cmd package compile -m speed-profile -f com.nover.optimizer || cmd package bg-dexopt-job"),
        DnaMetric("trim", "Limpeza de cache & TRIM", "Libera cache e reduz latência", 54, isWeak = true, fixCmd = "pm trim-caches 999999999999")
    )

    private fun loadInstalledApps(prefs: NoverPrefs): List<GameProfile> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != packageName }

        return apps.map { info ->
            val isGame = (info.category == ApplicationInfo.CATEGORY_GAME) ||
                ((info.flags and ApplicationInfo.FLAG_IS_GAME) != 0)
            val iconBmp = try { drawableToBitmap(pm.getApplicationIcon(info)) } catch (_: Throwable) { null }
            prefs.applySavedProfile(
                GameProfile(
                    packageName = info.packageName,
                    appName = pm.getApplicationLabel(info).toString(),
                    isGame = isGame,
                    icon = iconBmp
                )
            )
        }.sortedWith(compareByDescending<GameProfile> { it.isGame }.thenBy { it.appName.lowercase() })
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, 128, 128, true)
        }
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
