package com.nover.optimizer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    games: List<GameProfile>,
    onApplyProfile: (GameProfile) -> Unit
) {
    var selectedGame by remember { mutableStateOf<GameProfile?>(null) }
    var query by remember { mutableStateOf("") }
    var onlyGames by remember { mutableStateOf(false) }

    val filtered = remember(games, query, onlyGames) {
        games.filter { g ->
            (!onlyGames || g.isGame) &&
                (query.isBlank() ||
                    g.appName.contains(query, ignoreCase = true) ||
                    g.packageName.contains(query, ignoreCase = true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Jogos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Toque e segure no ícone para abrir o painel em abas",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            FilterChip(
                selected = !onlyGames,
                onClick = { onlyGames = false },
                label = { Text("Todos (${games.size})") }
            )
            FilterChip(
                selected = onlyGames,
                onClick = { onlyGames = true },
                label = { Text("Só jogos (${games.count { it.isGame }})") }
            )
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (onlyGames) "Nenhum app classificado como jogo. Toque em \"Todos\"."
                    else "Nenhum app encontrado.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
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
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (game.icon != null) {
                                    Image(
                                        bitmap = game.icon.asImageBitmap(),
                                        contentDescription = game.appName,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        game.appName.take(1).uppercase(),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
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
                                buildString {
                                    append(apiLabel)
                                    append(" • ${(game.downscale * 100).roundToInt()}%")
                                    if (game.xiaomiSpeedMode) append(" ⚡")
                                },
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (draft.icon != null) {
                        Image(
                            bitmap = draft.icon!!.asImageBitmap(),
                            contentDescription = draft.appName,
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Column {
                        Text(draft.appName, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(draft.packageName, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
                            "Ativa o modo de desempenho via cmd game mode. Em celulares Xiaomi/HyperOS, também ativa speed_mode_enable 1, mudando o ícone da bateria na barra de status.",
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
                                    draft = draft.copy(
                                        perfMode = it,
                                        xiaomiSpeedMode = if (it) draft.xiaomiSpeedMode else false
                                    )
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Perfil Xiaomi (Ícone Bateria)")
                                Text("Desativar envia speed_mode_enable 0", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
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
                            "Escolha entre OpenGL, SkiaGL e Vulkan. A opção adicional ANGLE só fica liberada quando o Vulkan estiver ativo.",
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
                            "Altera somente a resolução interna do jogo selecionado, sem modificar a resolução nativa da tela do aparelho.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val dsText = String.format(Locale.US, "%.2f", draft.downscale)
                        Text("Escala: ${dsText}x (${(draft.downscale * 100).roundToInt()}%)", fontWeight = FontWeight.Bold)
                        Slider(
                            value = draft.downscale,
                            onValueChange = { draft = draft.copy(downscale = (it * 20).roundToInt() / 20f) },
                            valueRange = 0.5f..1.0f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5f, 0.7f, 0.85f, 1.0f).forEach { p ->
                                FilterChip(
                                    selected = kotlin.math.abs(draft.downscale - p) < 0.01f,
                                    onClick = { draft = draft.copy(downscale = p) },
                                    label = { Text("${(p * 100).roundToInt()}%") }
                                )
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
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            draft = draft.copy(
                                perfMode = false,
                                xiaomiSpeedMode = false,
                                renderer = RendererApi.OPENGL,
                                angleEnabled = false,
                                downscale = 1.0f
                            )
                        },
                        shape = RoundedCornerShape(50)
                    ) { Text("Padrão") }

                    Button(
                        onClick = {
                            onApplyProfile(draft)
                            selectedGame = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) { Text("Aplicar via Shizuku") }
                }
            }
        }
    }
}
