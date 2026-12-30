package com.nover.optimizer.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nover.optimizer.*
import com.nover.optimizer.data.RefreshBrand
import com.nover.optimizer.data.RefreshRateHelper
import java.io.File
import java.util.Locale

@Composable
fun HomeScreen(
    deviceLabel: String,
    branding: BrandingState,
    shizukuRunning: Boolean,
    shizukuReady: Boolean,
    dnaScore: Int,
    telemetry: DeviceTelemetry,
    metrics: List<DnaMetric>,
    history: List<DnaHistoryEntry>,
    activeGameWatchName: String?,
    isOptimizing: Boolean,
    isScanning: Boolean,
    optStatusText: String?,
    onOptimizeClick: () -> Unit,
    onRescanClick: () -> Unit,
    onQuickProfileClick: (QuickProfile) -> Unit,
    globalRefreshHz: Int,
    refreshBrand: RefreshBrand,
    supportedRates: List<Int>,
    onSelectRefreshBrand: (RefreshBrand) -> Unit,
    onApplyRefreshRate: (Int, RefreshBrand) -> Unit,
    onTrimCacheClick: () -> Unit,
    onOpenCustomize: () -> Unit,
    onConnectShizuku: () -> Unit
) {
    val iconClip = when (branding.iconShape) {
        IconShape.CIRCLE -> CircleShape
        IconShape.SQUIRCLE -> RoundedCornerShape(14.dp)
        IconShape.ROUNDED -> RoundedCornerShape(8.dp)
    }
    val animatedScore by animateFloatAsState(
        targetValue = dnaScore / 100f,
        animationSpec = tween(650),
        label = "dna_ring"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceVariant)))
            ) {
                branding.bannerPath?.let { path ->
                    val mod = Modifier.fillMaxSize().let {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && branding.bannerBlurDp > 0f) it.blur(branding.bannerBlurDp.dp) else it
                    }
                    AsyncImage(model = File(path), contentDescription = "Banner", contentScale = ContentScale.Crop, modifier = mod)
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = branding.bannerDim * 0.35f), Color.Black.copy(alpha = branding.bannerDim)))
                    )
                )
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val color = when {
                            shizukuReady -> Color(0xFF86EFAC)
                            shizukuRunning -> Color(0xFFFCD34D)
                            else -> Color(0xFFFCA5A5)
                        }
                        val label = when {
                            shizukuReady -> "● Shizuku Ativo"
                            shizukuRunning -> "● Autorizar Shizuku"
                            else -> "● Shizuku Parado"
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { onConnectShizuku() }
                        ) {
                            Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        IconButton(
                            onClick = onOpenCustomize,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Personalizar", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(50.dp).clip(iconClip).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (branding.iconPath != null) {
                                AsyncImage(model = File(branding.iconPath), contentDescription = "Ícone", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Text("N", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                        Column {
                            Text("NOVER v3.5", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                            Text(deviceLabel, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Active Auto-Restore Watcher chip
        if (activeGameWatchName != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            "Monitorando $activeGameWatchName (restaura ao sair)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // DNA NOVER Card
        item {
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { animatedScore },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 9.dp,
                                color = when {
                                    dnaScore >= 85 -> Color(0xFF4ADE80)
                                    dnaScore >= 65 -> Color(0xFFFBBF24)
                                    else -> Color(0xFFF87171)
                                },
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$dnaScore", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                Text("DNA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DNA NOVER", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            val weakPending = metrics.count { it.isWeak && !it.fixed }
                            Text(
                                when {
                                    isScanning -> "Lendo sensores e sistema..."
                                    weakPending == 0 -> "Tudo otimizado no aparelho!"
                                    else -> "$weakPending ponto(s) fraco(s) detectado(s)."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!optStatusText.isNullOrBlank()) {
                        Text(optStatusText, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOptimizeClick, enabled = !isOptimizing && !isScanning, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isOptimizing) "Otimizando..." else "Otimizar")
                        }
                        FilledTonalButton(onClick = onTrimCacheClick, enabled = !isOptimizing, shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = "Limpar cache", modifier = Modifier.size(18.dp))
                        }
                        FilledTonalButton(onClick = onRescanClick, enabled = !isOptimizing && !isScanning, shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reescanear", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Quick 1-Tap Profiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Perfis rápidos", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickProfile.entries.forEach { profile ->
                        AssistChip(
                            onClick = { onQuickProfileClick(profile) },
                            label = { Text(profile.label, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }

        // Universal Refresh Rate Card
        item {
            val effectiveBrand = RefreshRateHelper.resolveBrand(refreshBrand)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Taxa de atualização (Hz)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "Marca: ${effectiveBrand.label} • Tela: ${supportedRates.joinToString("/")}Hz",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                if (globalRefreshHz <= 0) "Auto" else "${globalRefreshHz}Hz",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RefreshBrand.entries.forEach { b ->
                            FilterChip(
                                selected = refreshBrand == b,
                                onClick = { onSelectRefreshBrand(b) },
                                label = { Text(b.label, fontSize = 10.5.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RefreshRateHelper.selectableRates.forEach { hz ->
                            val supported = hz == 0 || supportedRates.any { kotlin.math.abs(it - hz) <= 2 }
                            val label = when {
                                hz == 0 -> "Padrão"
                                supported -> "${hz}Hz ✓"
                                else -> "${hz}Hz"
                            }
                            FilterChip(
                                selected = globalRefreshHz == hz,
                                onClick = { onApplyRefreshRate(hz, refreshBrand) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    Text(
                        RefreshRateHelper.previewSummary(globalRefreshHz, refreshBrand),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Real Hardware / Battery Telemetry Card
        item {
            val isHot = telemetry.batteryTempC >= 42f
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    if (isHot) Color(0xFF451A1A) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                )
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hardware & Bateria", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (isHot) {
                            Text("⚠ Alta temp.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TelemetryChip(
                            label = "Temp.",
                            value = if (telemetry.batteryTempC > 0f) String.format(Locale.US, "%.1f°C", telemetry.batteryTempC) else "—"
                        )
                        TelemetryChip(
                            label = "RAM Livre",
                            value = if (telemetry.ramTotalGb > 0f) String.format(Locale.US, "%.1f/%.0fGB", telemetry.ramFreeGb, telemetry.ramTotalGb) else "—"
                        )
                        TelemetryChip(label = "Espaço", value = telemetry.storageFreeText)
                        TelemetryChip(
                            label = "Bateria",
                            value = if (telemetry.batteryLevel > 0) "${telemetry.batteryLevel}%" else "—"
                        )
                    }
                }
            }
        }

        // Metrics
        items(metrics, key = { it.id }) { metric ->
            val okColor = if (!metric.isWeak || metric.fixed) Color(0xFF4ADE80) else Color(0xFFFBBF24)
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(metric.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (metric.fixed) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                        }
                        Text("${metric.score}", fontWeight = FontWeight.ExtraBold, color = okColor)
                    }
                    Text(metric.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { metric.score / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = okColor
                    )
                }
            }
        }

        // DNA Evolution History
        if (history.isNotEmpty()) {
            item {
                Text("Histórico de evolução", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(history.take(5)) { entry ->
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(entry.note, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(entry.timestamp, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "${entry.beforeScore} → ${entry.afterScore}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color(0xFF4ADE80)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
