package com.nover.optimizer.ui

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.nover.optimizer.IconShape
import com.nover.optimizer.ui.theme.SeedPalette
import java.io.File

@Composable
fun CustomScreen(
    branding: BrandingState,
    seed: SeedPalette,
    darkTheme: Boolean,
    onImportIcon: (Uri) -> Unit,
    onResetIcon: () -> Unit,
    onImportBanner: (Uri) -> Unit,
    onResetBanner: () -> Unit,
    onUpdateBranding: (BrandingState) -> Unit,
    onChangeSeed: (SeedPalette) -> Unit,
    onToggleDarkTheme: () -> Unit
) {
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportIcon(uri)
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBanner(uri)
    }

    val iconClip = when (branding.iconShape) {
        IconShape.CIRCLE -> CircleShape
        IconShape.SQUIRCLE -> RoundedCornerShape(16.dp)
        IconShape.ROUNDED -> RoundedCornerShape(8.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Estilo & Personalização", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // Live preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(24.dp))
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
                val mod = Modifier.fillMaxSize().let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && branding.bannerBlurDp > 0f) it.blur(branding.bannerBlurDp.dp) else it
                }
                AsyncImage(model = File(path), contentDescription = null, contentScale = ContentScale.Crop, modifier = mod)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = branding.bannerDim * 0.65f))
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(52.dp).clip(iconClip).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    if (branding.iconPath != null) {
                        AsyncImage(model = File(branding.iconPath), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text("N", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Column {
                    Text("NOVER", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Prévia salva automaticamente", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                }
            }
        }

        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ícone do App", fontWeight = FontWeight.Bold)
                Text("Foto copiada para o app (não some ao fechar).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Escolher foto") }
                    OutlinedButton(onClick = onResetIcon) { Text("Padrão") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconShape.entries.forEach { shape ->
                        FilterChip(
                            selected = branding.iconShape == shape,
                            onClick = { onUpdateBranding(branding.copy(iconShape = shape)) },
                            label = { Text(shape.label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Banner do App", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Da galeria") }
                    OutlinedButton(onClick = onResetBanner) { Text("Remover") }
                }
                Text("Escurecimento: ${(branding.bannerDim * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = branding.bannerDim, onValueChange = { onUpdateBranding(branding.copy(bannerDim = it)) }, valueRange = 0.15f..0.9f)
                Text("Desfoque (Android 12+): ${branding.bannerBlurDp.toInt()}dp", fontSize = 12.sp)
                Slider(value = branding.bannerBlurDp, onValueChange = { onUpdateBranding(branding.copy(bannerBlurDp = it)) }, valueRange = 0f..14f)
            }
        }

        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo Escuro", fontWeight = FontWeight.Bold)
                    Switch(checked = darkTheme, onCheckedChange = { onToggleDarkTheme() })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedPalette.entries.forEach { p ->
                        FilterChip(selected = seed == p, onClick = { onChangeSeed(p) }, label = { Text(p.label, fontSize = 10.sp) })
                    }
                }
            }
        }
    }
}
