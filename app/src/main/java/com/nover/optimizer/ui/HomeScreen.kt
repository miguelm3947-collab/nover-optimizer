package com.nover.optimizer.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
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
import com.nover.optimizer.BrandingState
import com.nover.optimizer.DnaMetric
import com.nover.optimizer.IconShape
import java.io.File

@Composable
fun HomeScreen(
    deviceLabel: String,
    branding: BrandingState,
    shizukuRunning: Boolean,
    shizukuReady: Boolean,
    dnaScore: Int,
    metrics: List<DnaMetric>,
    isOptimizing: Boolean,
    isScanning: Boolean,
    optStatusText: String?,
    onOptimizeClick: () -> Unit,
    onRescanClick: () -> Unit,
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
        animationSpec = tween(durationMillis = 650),
        label = "dna_ring"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Customizable Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    )
            ) {
                branding.bannerPath?.let { path ->
                    val imgMod = Modifier.fillMaxSize().let { base ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && branding.bannerBlurDp > 0f) {
                            base.blur(branding.bannerBlurDp.dp)
                        } else base
                    }
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Banner do app",
                        contentScale = ContentScale.Crop,
                        modifier = imgMod
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = branding.bannerDim * 0.35f),
                                    Color.Black.copy(alpha = branding.bannerDim)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusColor = when {
                            shizukuReady -> Color(0xFF86EFAC)
                            shizukuRunning -> Color(0xFFFCD34D)
                            else -> Color(0xFFFCA5A5)
                        }
                        val statusText = when {
                            shizukuReady -> "● Shizuku Ativo"
                            shizukuRunning -> "● Autorizar Shizuku"
                            else -> "● Shizuku Parado"
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { onConnectShizuku() }
                        ) {
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenCustomize,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Personalizar", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(iconClip)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (branding.iconPath != null) {
                                AsyncImage(
                                    model = File(branding.iconPath),
                                    contentDescription = "Ícone do app",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    "N",
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column {
                            Text("NOVER v2", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            Text(deviceLabel, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // DNA NOVER Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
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
                                Text("$dnaScore", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                                Text("DNA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DNA NOVER", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            val weakPending = metrics.count { it.isWeak && !it.fixed }
                            Text(
                                when {
                                    isScanning -> "Lendo dados reais do aparelho..."
                                    weakPending == 0 -> "Todos os pontos fracos foram otimizados."
                                    !shizukuReady -> "$weakPending ajuste(s) pendente(s). Conecte o Shizuku para otimizar."
                                    else -> "$weakPending ponto(s) fraco(s) pronto(s) para otimizar."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!optStatusText.isNullOrBlank()) {
                        Text(
                            optStatusText,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOptimizeClick,
                            enabled = !isOptimizing && !isScanning,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isOptimizing) "Otimizando..." else "Otimizar")
                        }
                        FilledTonalButton(
                            onClick = onRescanClick,
                            enabled = !isOptimizing && !isScanning,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Metrics
        items(metrics, key = { it.id }) { metric ->
            val okColor = if (!metric.isWeak || metric.fixed) Color(0xFF4ADE80) else Color(0xFFFBBF24)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(metric.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (metric.fixed) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                            }
                        }
                        Text("${metric.score}", fontWeight = FontWeight.ExtraBold, color = okColor)
                    }
                    Text(metric.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { metric.score / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = okColor
                    )
                }
            }
        }
    }
}
