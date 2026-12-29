package com.nover.optimizer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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

@Composable
fun HomeScreen(
    branding: BrandingState,
    shizukuReady: Boolean,
    dnaScore: Int,
    metrics: List<DnaMetric>,
    isOptimizing: Boolean,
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Customizable App Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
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
                if (branding.bannerUri != null) {
                    AsyncImage(
                        model = branding.bannerUri,
                        contentDescription = "Banner do app",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(branding.bannerBlurDp.dp)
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
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { onConnectShizuku() }
                        ) {
                            Text(
                                text = if (shizukuReady) "● Shizuku Ativo" else "● Conectar Shizuku",
                                color = if (shizukuReady) Color(0xFF86EFAC) else Color(0xFFFCD34D),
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
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Personalizar",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(iconClip)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (branding.iconUri != null) {
                                AsyncImage(
                                    model = branding.iconUri,
                                    contentDescription = "Ícone do app",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    "N",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column {
                            Text(
                                "NOVER",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "DNA NOVER • Otimização ADB / Shizuku",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // DNA NOVER Score Card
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
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { dnaScore / 100f },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 9.dp,
                                color = if (dnaScore >= 85) Color(0xFF4ADE80) else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$dnaScore", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                Text("DNA", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DNA NOVER", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            val weakPending = metrics.count { it.isWeak && !it.fixed }
                            Text(
                                if (weakPending == 0) "Todos os pontos fracos foram otimizados."
                                else "$weakPending ponto(s) fraco(s) pronto(s) para otimizar via Shizuku.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOptimizeClick,
                            enabled = !isOptimizing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isOptimizing) "Otimizando..." else "Otimizar")
                        }
                        FilledTonalButton(
                            onClick = onRescanClick,
                            enabled = !isOptimizing,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Metrics List
        items(metrics, key = { it.id }) { metric ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(metric.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            "${metric.score}",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (!metric.isWeak || metric.fixed) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                        )
                    }
                    Text(metric.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { metric.score / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (!metric.isWeak || metric.fixed) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                    )
                }
            }
        }
    }
}
