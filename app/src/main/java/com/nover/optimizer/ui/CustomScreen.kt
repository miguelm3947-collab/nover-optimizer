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
    onToggleDarkTheme: () -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onApplyOfficialIcon: () -> Unit,
    updateMessage: String?,
    updateHasNew: Boolean,
    isCheckingUpdate: Boolean,
    onCheckUpdate: () -> Unit,
    onOpenUpdateUrl: () -> Unit,
    onRestoreAllClick: () -> Unit
) {
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onImportIcon(uri) }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onImportBanner(uri) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) onExportJson(uri) }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onImportJson(uri) }

    val iconClip = when (branding.iconShape) {
        IconShape.CIRCLE -> CircleShape
        IconShape.SQUIRCLE -> RoundedCornerShape(16.dp)
        IconShape.ROUNDED -> RoundedCornerShape(8.dp)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Estilo & Personalização", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceVariant)))
        ) {
            branding.bannerPath?.let { path ->
                val mod = Modifier.fillMaxSize().let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && branding.bannerBlurDp > 0f) it.blur(branding.bannerBlurDp.dp) else it
                }
                AsyncImage(model = File(path), contentDescription = null, contentScale = ContentScale.Crop, modifier = mod)
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = branding.bannerDim * 0.65f)))
            Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(50.dp).clip(iconClip).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    if (branding.iconPath != null) {
                        AsyncImage(model = File(branding.iconPath), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Text("N", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Column {
                    Text("NOVER", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Salvo automaticamente no aparelho", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                }
            }
        }

        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ícone do App", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Text("Escolher foto")
                    }
                    OutlinedButton(onClick = onResetIcon) { Text("Padrão") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconShape.entries.forEach { shape ->
                        FilterChip(selected = branding.iconShape == shape, onClick = { onUpdateBranding(branding.copy(iconShape = shape)) }, label = { Text(shape.label, fontSize = 11.sp) })
                    }
                }
                Button(
                    onClick = onApplyOfficialIcon,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aplicar ícone oficial (${seed.label}) no app")
                }
                Text(
                    "Dica: o Android não deixa apps trocarem o ícone original por uma foto da galeria sem reinstalar. Para usar uma foto real como ícone oficial sem criar atalho, use o script trocar-icone.sh no Termux e recompile.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Banner do App", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Text("Da galeria")
                    }
                    OutlinedButton(onClick = onResetBanner) { Text("Remover") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Extrair cor do banner", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = branding.extractColorFromBanner,
                        enabled = branding.bannerPath != null,
                        onCheckedChange = { onUpdateBranding(branding.copy(extractColorFromBanner = it)) }
                    )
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
                        FilterChip(selected = seed == p && !branding.extractColorFromBanner, onClick = {
                            onUpdateBranding(branding.copy(extractColorFromBanner = false))
                            onChangeSeed(p)
                        }, label = { Text(p.label, fontSize = 10.sp) })
                    }
                }
            }
        }

        // Backup / Export / Import JSON
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Backup de Tema e Perfis", fontWeight = FontWeight.Bold)
                Text("Exporte ou importe todas as configurações de jogos e visual em .json.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { exportPicker.launch("nover-backup.json") }, modifier = Modifier.weight(1f)) {
                        Text("Exportar JSON")
                    }
                    OutlinedButton(onClick = { importPicker.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.weight(1f)) {
                        Text("Importar JSON")
                    }
                }
            }
        }

        // Updates card (GitHub Releases)
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Atualizações do App", fontWeight = FontWeight.Bold)
                Text(
                    updateMessage ?: "Versão atual: v3.3.0 • Consulta o GitHub Releases.",
                    fontSize = 12.sp,
                    color = if (updateHasNew) Color(0xFF4ADE80) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCheckUpdate,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isCheckingUpdate) "Verificando..." else "Verificar atualização")
                    }
                    if (updateHasNew) {
                        OutlinedButton(onClick = onOpenUpdateUrl) {
                            Text("Baixar")
                        }
                    }
                }
            }
        }

        // Restore All card
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(Color(0xFF3E1C1C))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Restaurar Tudo", fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5))
                Text(
                    "Desfaz todas as otimizações ADB/Shizuku (animações, energia, taxa de atualização, Não Perturbe, ANGLE e downscale de jogos) e volta o app ao padrão.",
                    fontSize = 12.sp,
                    color = Color(0xFFFECACA)
                )
                Button(
                    onClick = onRestoreAllClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White)
                ) {
                    Text("Restaurar tudo para o padrão")
                }
            }
        }
    }
}
