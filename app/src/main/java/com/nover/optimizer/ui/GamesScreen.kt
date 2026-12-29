package com.nover.optimizer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nover.optimizer.GameProfile
import com.nover.optimizer.RendererApi
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    games: List<GameProfile>,
    onApplyProfile: (GameProfile) -> Unit
) {
    var selectedGame by remember { mutableStateOf<GameProfile?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Jogos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Segure no ícone do jogo para abrir o painel de otimização",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(games, key = { it.packageName }) { game ->
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            onClick = { selectedGame = game },
                            onLongClick = { selectedGame = game }
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                game.appName.take(1).uppercase(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            game.appName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        val apiLabel = if (game.renderer == RendererApi.VULKAN && game.angleEnabled) "Vulkan+ANGLE" else game.renderer.label
                        Text(
                            "$apiLabel • ${(game.downscale * 100).roundToInt()}%",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(draft.appName, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(draft.packageName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                TabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Desempenho", fontSize = 11.sp) })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Renderizador", fontSize = 11.sp) })
                    Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Resolução", fontSize = 11.sp) })
                }

                when (tabIndex) {
                    0 -> {
                        Text("Modo Desempenho", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Ativa o modo de desempenho para este jogo via cmd game mode. Em celulares Xiaomi/HyperOS, também ativa speed_mode_enable 1, alterando o ícone da bateria na barra de status.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ativar Modo Desempenho")
                            Switch(
                                checked = draft.perfMode,
                                onCheckedChange = {
                                    draft = draft.copy(perfMode = it, xiaomiSpeedMode = if (it) draft.xiaomiSpeedMode else false)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Modo Desempenho Xiaomi (Bateria)")
                            Switch(
                                checked = draft.xiaomiSpeedMode,
                                enabled = draft.perfMode,
                                onCheckedChange = { draft = draft.copy(xiaomiSpeedMode = it) }
                            )
                        }
                    }

                    1 -> {
                        Text("Renderizador Gráfico", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Escolha entre OpenGL, SkiaGL e Vulkan. A opção adicional ANGLE só fica disponível quando o Vulkan está ativo.",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ANGLE (opção adicional)", fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (draft.renderer == RendererApi.VULKAN) "Disponível com Vulkan ativo"
                                    else "Ative o Vulkan primeiro para liberar",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draft.angleEnabled,
                                enabled = draft.renderer == RendererApi.VULKAN,
                                onCheckedChange = { draft = draft.copy(angleEnabled = it) }
                            )
                        }
                    }

                    2 -> {
                        Text("Resolução e Escala (cmd game mode)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Altera apenas a resolução interna do jogo usando downscaleFactor, sem alterar a resolução nativa do seu aparelho.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Escala: ${"%.2f".format(draft.downscale)}x (${(draft.downscale * 100).roundToInt()}%)",
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = draft.downscale,
                            onValueChange = { draft = draft.copy(downscale = (it * 20).roundToInt() / 20f) },
                            valueRange = 0.5f..1.0f
                        )
                        Text(
                            "cmd game set --mode 2 --downscale ${"%.2f".format(draft.downscale)} ${draft.packageName}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Button(
                    onClick = {
                        onApplyProfile(draft)
                        selectedGame = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Aplicar via Shizuku")
                }
            }
        }
    }
}
