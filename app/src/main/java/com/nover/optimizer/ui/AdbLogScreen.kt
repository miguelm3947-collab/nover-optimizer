package com.nover.optimizer.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nover.optimizer.LogEntry

@Composable
fun AdbLogScreen(
    shizukuRunning: Boolean,
    shizukuReady: Boolean,
    logs: List<LogEntry>,
    onRequestShizuku: () -> Unit,
    onClearLogs: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ADB & Shizuku", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onRequestShizuku, modifier = Modifier.weight(1f)) {
                Text(
                    when {
                        shizukuReady -> "Shizuku conectado"
                        shizukuRunning -> "Autorizar Shizuku"
                        else -> "Verificar Shizuku"
                    }
                )
            }
            OutlinedButton(
                onClick = {
                    val text = logs.joinToString("\n") { "[${it.timestamp}] (exit ${it.exitCode}) $ ${it.command}\n${it.output}" }
                    if (text.isNotBlank()) {
                        clipboard.setText(AnnotatedString(text))
                        Toast.makeText(context, "Log copiado!", Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text("Copiar") }
            OutlinedButton(onClick = onClearLogs) { Text("Limpar") }
        }

        if (logs.isEmpty()) {
            Text("Nenhum comando executado nesta sessão.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(logs) { entry ->
                    val statusColor = if (entry.exitCode == 0) Color(0xFF4ADE80) else Color(0xFFF87171)
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(entry.timestamp, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("exit ${entry.exitCode}", fontSize = 10.sp, color = statusColor, fontWeight = FontWeight.Bold)
                            }
                            Text("$ ${entry.command}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                            Text(entry.output, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
