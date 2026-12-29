package com.nover.optimizer.shizuku

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        if (isShizukuRunning() && !hasPermission()) {
            Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        if (!isShizukuRunning()) {
            return@withContext ShellResult(
                exitCode = -1,
                output = "Shizuku não está em execução. Abra o app Shizuku e ative via Depuração por Wi-Fi.",
                command = command
            )
        }
        if (!hasPermission()) {
            return@withContext ShellResult(
                exitCode = -2,
                output = "Permissão do Shizuku ainda não concedida.",
                command = command
            )
        }
        try {
            // Usa o método newProcess do Shizuku via reflection (compatível com Shizuku API 13+)
            val method: Method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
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
        }
    }
}
