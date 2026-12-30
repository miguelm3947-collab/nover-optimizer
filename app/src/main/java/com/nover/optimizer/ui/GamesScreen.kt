package com.nover.optimizer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nover.optimizer.GameProfile
import com.nover.optimizer.RendererApi
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    games: List<GameProfile>,
    onApplyProfile: (GameProfile) -> Unit,
    onLaunchWithProfile: (GameProfile) -> Unit,
    onCompileGameSpeed: (GameProfile) -> Unit
) {
    var selectedGame by remember { mutableStateOf<GameProfile?>(null) }
    var query by remember { mutableStateOf("") }
    var onlyGames by remember { mutableStateOf(false) }

    val filtered = remember(games, query, onlyGames) {
        games.filter { g ->
            (!onlyGames || g.isGame) &&
                (query.isBlank() || g.appName.contains(query, ignoreCase = true) || g.packageName.contains(query, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Jogos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text("Segure no ícone para configurar todas as funções", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar jogo ou pacote...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !onlyGames, onClick = { onlyGames = false }, label = { Text("Todos (${games.size})") })
            FilterChip(selected = onlyGames, onClick = { onlyGames = true }, label = { Text("Só jogos (${games.count { it.isGame }})") })
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum app encontrado.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.packageName }) { game ->
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .combinedClickable(onClick = { selectedGame = game }, onLongClick = { selectedGame = game })
                    ) {
                        Column(
                            Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (game.icon != null) {
                                    Image(bitmap = game.icon.asImageBitmap(), contentDescription = game.appName, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text(game.appName.take(1).uppercase(), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(game.appName, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            val api = if (game.renderer == RendererApi.VULKAN && game.angleEnabled) "Vulkan+ANGLE" else game.renderer.label
                            val hz = if (game.refreshRateHz > 0) " • ${game.refreshRateHz}Hz" else ""
                            Text("$api • ${(game.downscale * 100).roundToInt()}%$hz", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    selectedGame?.let { initial ->
        var draft by remember(initial.packageName) { mutableStateOf(initial) }
        var tabIndex by remember { mutableIntStateOf(0) }

        ModalBottomSheet(onDismissRequest = { selectedGame = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (draft.icon != null) {
                        Image(bitmap = draft.icon!!.asImageBitmap(), contentDescription = null, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
                    }
                    Column {
                        Text(draft.appName, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(draft.packageName, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Perf.", fontSize = 11.sp) })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Render", fontSize = 11.sp) })
                    Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Escala", fontSize = 11.sp) })
                    Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Extras", fontSize = 11.sp) })
                }

                when (tabIndex) {
                    0 -> {
                        Text("Configurações de energia", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Alterna entre Balanceado e Desempenho (Xiaomi/HyperOS: POWER_PERFORMANCE_MODE_OPEN + power_mode + speed_mode_enable) e ativa cmd game mode.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !draft.xiaomiSpeedMode,
                                onClick = { draft = draft.copy(xiaomiSpeedMode = false) },
                                label = { Text("Balanceado") }
                            )
                            FilterChip(
                                selected = draft.xiaomiSpeedMode,
                                onClick = { draft = draft.copy(perfMode = true, xiaomiSpeedMode = true) },
                                label = { Text("Desempenho ⚡") }
                            )
                        }
                        SwitchRow("Forçar cmd game mode performance", draft.perfMode) {
                            draft = draft.copy(perfMode = it, xiaomiSpeedMode = if (it) draft.xiaomiSpeedMode else false)
                        }
                        Text(
                            if (draft.xiaomiSpeedMode) "Ativa: Desempenho (POWER_PERFORMANCE_MODE_OPEN=1, power_mode=high-performance, speed_mode_enable=1)"
                            else "Ativa: Balanceado (POWER_PERFORMANCE_MODE_OPEN=0, power_mode=middle, speed_mode_enable=0)",
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    1 -> {
                        Text("Renderizador Gráfico", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "OpenGL, SkiaGL ou Vulkan. O ANGLE é uma opção adicional liberada apenas quando o Vulkan está ativo.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RendererApi.entries.forEach { api ->
                                FilterChip(
                                    selected = draft.renderer == api,
                                    onClick = {
                                        draft = draft.copy(
                                            renderer = api,
                                            angleEnabled = if (api == RendererApi.VULKAN) draft.angleEnabled else false
                                        )
                                    },
                                    label = { Text(api.label) }
                                )
                            }
                        }
                        SwitchRow(
                            title = if (draft.renderer == RendererApi.VULKAN) "ANGLE (adicional)" else "ANGLE (requer Vulkan)",
                            checked = draft.angleEnabled,
                            enabled = draft.renderer == RendererApi.VULKAN
                        ) { draft = draft.copy(angleEnabled = it) }
                    }

                    2 -> {
                        Text("Resolução e Escala (cmd game mode)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Reduz apenas a resolução interna do jogo via downscale, sem mudar a resolução do aparelho.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val dsText = String.format(Locale.US, "%.2f", draft.downscale)
                        Text("Escala: ${dsText}x (${(draft.downscale * 100).roundToInt()}%)", fontWeight = FontWeight.Bold)
                        Slider(
                            value = draft.downscale.coerceIn(0.2f, 0.9f),
                            onValueChange = { draft = draft.copy(downscale = ((it * 20).roundToInt() / 20f).coerceIn(0.2f, 0.9f)) },
                            valueRange = 0.2f..0.9f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(0.2f, 0.4f, 0.6f, 0.75f, 0.9f).forEach { p ->
                                FilterChip(
                                    selected = abs(draft.downscale - p) < 0.01f,
                                    onClick = { draft = draft.copy(downscale = p) },
                                    label = { Text("${(p * 100).roundToInt()}%", fontSize = 10.sp) }
                                )
                            }
                        }
                        if (draft.downscale < 0.99f) {
                            TextButton(onClick = { draft = draft.copy(downscale = 1.0f) }) {
                                Text("Restaurar resolução nativa (100%)", fontSize = 11.sp)
                            }
                        }
                        Text(
                            if (draft.downscale >= 0.99f) "cmd game reset ${draft.packageName}"
                            else "cmd game set --mode 2 --downscale $dsText ${draft.packageName}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    3 -> {
                        Text("Extras & Foco", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Taxa de atualização (Hz)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "Padrão", 60 to "60Hz", 90 to "90Hz", 120 to "120Hz", 144 to "144Hz").forEach { (hz, label) ->
                                FilterChip(
                                    selected = draft.refreshRateHz == hz,
                                    onClick = { draft = draft.copy(refreshRateHz = hz) },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }
                        SwitchRow("Ativar Não Perturbe ao jogar", draft.focusDnd) { draft = draft.copy(focusDnd = it) }
                        SwitchRow("Fechar apps em 2º plano ao abrir", draft.killBgOnLaunch) { draft = draft.copy(killBgOnLaunch = it) }
                        SwitchRow("Restaurar ao sair do jogo", draft.autoRestoreOnExit) { draft = draft.copy(autoRestoreOnExit = it) }
                        OutlinedButton(
                            onClick = { onCompileGameSpeed(draft) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Otimizar código (dexopt speed)")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onApplyProfile(draft)
                            selectedGame = null
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) { Text("Aplicar") }

                    Button(
                        onClick = {
                            onLaunchWithProfile(draft)
                            selectedGame = null
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Jogar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChange)
    }
}
