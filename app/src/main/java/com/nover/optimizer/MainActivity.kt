package com.nover.optimizer

import android.content.Intent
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
import com.nover.optimizer.data.NoverPrefs
import com.nover.optimizer.shizuku.ShizukuShell
import com.nover.optimizer.ui.*
import com.nover.optimizer.ui.theme.NoverTheme
import kotlinx.coroutines.Dispatchers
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
            var tab by remember { mutableIntStateOf(0) }
            var isOptimizing by remember { mutableStateOf(false) }
            var isScanning by remember { mutableStateOf(false) }
            var optStatusText by remember { mutableStateOf<String?>(null) }
            val shizukuRunning by shizukuRunningState
            val shizukuReady by shizukuReadyState
            val scope = rememberCoroutineScope()

            var logs by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
            var games by remember { mutableStateOf<List<GameProfile>>(emptyList()) }

            var metrics by remember {
                mutableStateOf(defaultMetrics())
            }

            fun appendLog(cmd: String, out: String, code: Int) {
                val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                logs = listOf(LogEntry(time, cmd, out, code)) + logs.take(80)
            }

            suspend fun refreshRealDna() {
                if (!ShizukuShell.hasPermission()) {
                    metrics = defaultMetrics()
                    return
                }
                isScanning = true
                val animRes = ShizukuShell.run("settings get global window_animation_scale")
                val animVal = animRes.output.toFloatOrNull() ?: 1.0f
                val animOptimized = animRes.exitCode == 0 && animVal <= 0.5f

                val speedRes = ShizukuShell.run("settings get system speed_mode_enable")
                val speedVal = speedRes.output.trim() == "1"

                metrics = listOf(
                    DnaMetric("soc", "Sistema & Hardware", deviceLabel, 92, isWeak = false),
                    DnaMetric(
                        "speed",
                        "Modo Desempenho (Xiaomi)",
                        if (speedVal) "Ativo (speed_mode_enable=1)" else "Normal (pode ativar nos jogos)",
                        if (speedVal) 96 else 78,
                        isWeak = false
                    ),
                    DnaMetric(
                        "anim",
                        "Escala de animações",
                        if (animOptimized) "Otimizada em ${animVal}x" else "Atual em ${animVal}x (recomendado: 0.5x)",
                        if (animOptimized) 95 else 52,
                        isWeak = true,
                        fixed = animOptimized,
                        fixCmd = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5"
                    ),
                    DnaMetric(
                        "bg",
                        "Apps em 2º plano",
                        "Encerra processos ociosos via Activity Manager",
                        46,
                        isWeak = true,
                        fixCmd = "cmd activity kill-all"
                    ),
                    DnaMetric(
                        "dex",
                        "Compilação ART (Dexopt)",
                        "Otimiza abertura e fluidez dos apps",
                        50,
                        isWeak = true,
                        fixCmd = "cmd package bg-dexopt-job"
                    ),
                    DnaMetric(
                        "trim",
                        "TRIM do armazenamento",
                        "Libera blocos ociosos e reduz latência",
                        54,
                        isWeak = true,
                        fixCmd = "sm fstrim"
                    )
                )
                isScanning = false
            }

            // Carrega apps/jogos em background com ícones reais
            LaunchedEffect(Unit) {
                games = withContext(Dispatchers.IO) { loadInstalledApps(prefs) }
                refreshRealDna()
            }

            val dnaScore = remember(metrics) {
                if (metrics.isEmpty()) 0 else metrics.map { it.score }.average().toInt()
            }

            NoverTheme(darkTheme = darkTheme, seed = seed) {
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
                                metrics = metrics,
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
                                    scope.launch {
                                        refreshRealDna()
                                        optStatusText = null
                                        Toast.makeText(this@MainActivity, "DNA NOVER atualizado!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onOptimizeClick = {
                                    scope.launch {
                                        shizukuRunningState.value = ShizukuShell.isShizukuRunning()
                                        shizukuReadyState.value = ShizukuShell.hasPermission()
                                        if (!shizukuReadyState.value) {
                                            Toast.makeText(this@MainActivity, "Conecte e autorize o Shizuku primeiro.", Toast.LENGTH_SHORT).show()
                                            tab = 3
                                            return@launch
                                        }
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
                                        optStatusText = if (okCount > 0) "Concluído: $okCount otimização(ões) aplicada(s)." else "Nenhuma pendência aplicada."
                                        isOptimizing = false
                                    }
                                }
                            )

                            1 -> GamesScreen(
                                games = games,
                                onApplyProfile = { profile ->
                                    scope.launch {
                                        prefs.saveGameProfile(profile)
                                        games = games.map { if (it.packageName == profile.packageName) profile else it }
                                        val modeStr = if (profile.perfMode) "performance" else "standard"
                                        val cmds = buildList {
                                            add("cmd game mode $modeStr ${profile.packageName}")
                                            add("settings put system speed_mode_enable ${if (profile.xiaomiSpeedMode) "1" else "0"}")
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
                                        Toast.makeText(this@MainActivity, "Perfil salvo para ${profile.appName}!", Toast.LENGTH_SHORT).show()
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
                                                Toast.makeText(this@MainActivity, "Ícone atualizado!", Toast.LENGTH_SHORT).show()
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
                                        withContext(Dispatchers.Main) {
                                            if (saved != null) {
                                                branding = branding.copy(bannerPath = saved)
                                                prefs.saveBranding(branding)
                                                Toast.makeText(this@MainActivity, "Banner atualizado!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                },
                                onResetBanner = {
                                    prefs.deleteImage(branding.bannerPath)
                                    branding = branding.copy(bannerPath = null)
                                    prefs.saveBranding(branding)
                                },
                                onUpdateBranding = {
                                    branding = it
                                    prefs.saveBranding(it)
                                },
                                onChangeSeed = {
                                    seed = it
                                    prefs.saveTheme(darkTheme, it)
                                },
                                onToggleDarkTheme = {
                                    darkTheme = !darkTheme
                                    prefs.saveTheme(darkTheme, seed)
                                }
                            )

                            3 -> AdbLogScreen(
                                shizukuRunning = shizukuRunning,
                                shizukuReady = shizukuReady,
                                logs = logs,
                                onRequestShizuku = {
                                    shizukuRunningState.value = ShizukuShell.isShizukuRunning()
                                    if (!shizukuRunningState.value) {
                                        Toast.makeText(this@MainActivity, "Shizuku não está rodando.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        ShizukuShell.requestPermission()
                                        shizukuReadyState.value = ShizukuShell.hasPermission()
                                    }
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
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        super.onDestroy()
    }

    private fun defaultMetrics(): List<DnaMetric> = listOf(
        DnaMetric("soc", "Sistema & Hardware", "${Build.MANUFACTURER} ${Build.MODEL}", 92, isWeak = false),
        DnaMetric("display", "Tela & Interface", "Android ${Build.VERSION.RELEASE}", 90, isWeak = false),
        DnaMetric(
            "anim", "Escala de animações", "Reduz para 0.5x para respostas mais rápidas", 52, isWeak = true,
            fixCmd = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5"
        ),
        DnaMetric("bg", "Apps em 2º plano", "Encerra caches ociosos via ADB", 46, isWeak = true, fixCmd = "cmd activity kill-all"),
        DnaMetric("dex", "Compilação ART (Dexopt)", "Otimiza pacotes instalados", 50, isWeak = true, fixCmd = "cmd package bg-dexopt-job"),
        DnaMetric("trim", "TRIM do armazenamento", "Reduz latência de escrita", 54, isWeak = true, fixCmd = "sm fstrim")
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
            val iconBmp = try {
                drawableToBitmap(pm.getApplicationIcon(info))
            } catch (_: Throwable) {
                null
            }
            val base = GameProfile(
                packageName = info.packageName,
                appName = pm.getApplicationLabel(info).toString(),
                isGame = isGame,
                icon = iconBmp
            )
            prefs.applySavedProfile(base)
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
