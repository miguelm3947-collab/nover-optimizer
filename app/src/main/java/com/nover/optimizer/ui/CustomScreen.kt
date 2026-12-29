package com.nover.optimizer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nover.optimizer.BrandingState
import com.nover.optimizer.IconShape
import com.nover.optimizer.ui.theme.SeedPalette

@Composable
fun CustomScreen(
    branding: BrandingState,
    seed: SeedPalette,
    darkTheme: Boolean,
    onUpdateBranding: (BrandingState) -> Unit,
    onChangeSeed: (SeedPalette) -> Unit,
    onToggleDarkTheme: () -> Unit
) {
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdateBranding(branding.copy(iconUri = uri))
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdateBranding(branding.copy(bannerUri = uri))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Estilo & Personalização", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // Icon photo card
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ícone do App", fontWeight = FontWeight.Bold)
                Text("Escolha uma foto da galeria para o ícone interno do NOVER.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Escolher foto") }
                    OutlinedButton(onClick = { onUpdateBranding(branding.copy(iconUri = null)) }) { Text("Padrão") }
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

        // Banner photo card
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Banner do App", fontWeight = FontWeight.Bold)
                Text("Escolha uma foto da galeria para o topo da aba Início.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Da galeria") }
                    OutlinedButton(onClick = { onUpdateBranding(branding.copy(bannerUri = null)) }) { Text("Remover") }
                }
                Text("Escurecimento: ${(branding.bannerDim * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = branding.bannerDim, onValueChange = { onUpdateBranding(branding.copy(bannerDim = it)) }, valueRange = 0.15f..0.9f)
                Text("Desfoque: ${branding.bannerBlurDp.toInt()}dp", fontSize = 12.sp)
                Slider(value = branding.bannerBlurDp, onValueChange = { onUpdateBranding(branding.copy(bannerBlurDp = it)) }, valueRange = 0f..14f)
            }
        }

        // Theme card
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tema Material You", fontWeight = FontWeight.Bold)
                    Switch(checked = darkTheme, onCheckedChange = { onToggleDarkTheme() })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedPalette.entries.forEach { p ->
                        FilterChip(selected = seed == p, onClick = { onChangeSeed(p) }, label = { Text(p.label, fontSize = 11.sp) })
                    }
                }
            }
        }
    }
}
