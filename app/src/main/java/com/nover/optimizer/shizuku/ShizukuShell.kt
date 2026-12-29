package com.nover.optimizer.shizuku

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val command: String
)

object ShizukuShell {
    const val REQUEST_CODE = 1001

    fun isShizukuRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun hasPermission(): Boolean {
        if (!isShizukuRunning()) return false
        return try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun requestPermission() {
        try {
            if (isShizukuRunning() && !hasPermission()) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (_: Throwable) {}
    }

    suspend fun run(command: String, timeoutMs: Long = 20_000L): ShellResult {
        if (!isShizukuRunning()) {
            return ShellResult(
                exitCode = -1,
                output = "Shizuku parado. Abra o app Shizuku e ative via Depuração por Wi-Fi.",
                command = command
            )
        }
        if (!hasPermission()) {
            return ShellResult(
                exitCode = -2,
                output = "Permissão do Shizuku pendente. Toque em Conectar Shizuku.",
                command = command
            )
        }

        return withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                var process: Process? = null
                try {
                    val method: Method = Shizuku::class.java.getDeclaredMethod(
                        "newProcess",
                        Array<String>::class.java,
                        Array<String>::class.java,
                        String::class.java
                    )
                    method.isAccessible = true
                    process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
                    val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
                    val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
                    val code = process.waitFor()
                    val combined = buildString {
                        if (stdout.isNotBlank()) append(stdout.trim())
                        if (stderr.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(stderr.trim())
                        }
                        if (isEmpty()) append("OK")
                    }
                    ShellResult(code, combined, command)
                } catch (t: Throwable) {
                    ShellResult(-3, "Erro: ${t.message ?: t.javaClass.simpleName}", command)
                } finally {
                    try { process?.destroy() } catch (_: Throwable) {}
                }
            }
        } ?: ShellResult(-4, "Tempo esgotado (${timeoutMs / 1000}s) aguardando resposta do comando.", command)
    }
}
