package com.nover.optimizer.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val currentVersion: String,
    val latestTag: String?,
    val downloadUrl: String?,
    val releasePageUrl: String,
    val notes: String?,
    val hasUpdate: Boolean,
    val message: String
)

object UpdateChecker {
    private const val REPO = "miguelm3947-collab/nover-optimizer"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases"
    private const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"

    suspend fun check(currentVersion: String): UpdateInfo = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(API_LATEST).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NOVER-Android/$currentVersion")
            }
            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateInfo(
                    currentVersion = currentVersion,
                    latestTag = null,
                    downloadUrl = null,
                    releasePageUrl = RELEASES_PAGE,
                    notes = null,
                    hasUpdate = false,
                    message = "Nenhuma release publicada ainda no GitHub. Você já está na v$currentVersion."
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateInfo(
                    currentVersion = currentVersion,
                    latestTag = null,
                    downloadUrl = null,
                    releasePageUrl = RELEASES_PAGE,
                    notes = null,
                    hasUpdate = false,
                    message = "Não foi possível consultar atualizações (HTTP $code)."
                )
            }
            val body = conn.inputStream.bufferedReader().readText()
            val obj = JSONObject(body)
            val tag = obj.optString("tag_name", "").trim()
            val htmlUrl = obj.optString("html_url", RELEASES_PAGE)
            val notes = obj.optString("body", "").take(300)
            var apkUrl: String? = null
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", null)
                        break
                    }
                }
            }
            val cleanLatest = tag.removePrefix("v").removePrefix("V")
            val newer = isNewerVersion(cleanLatest, currentVersion)
            UpdateInfo(
                currentVersion = currentVersion,
                latestTag = tag.ifBlank { null },
                downloadUrl = apkUrl ?: htmlUrl,
                releasePageUrl = htmlUrl,
                notes = notes.ifBlank { null },
                hasUpdate = newer,
                message = if (newer) "Nova versão disponível: $tag" else "Você já está na versão mais recente (v$currentVersion)."
            )
        } catch (t: Throwable) {
            UpdateInfo(
                currentVersion = currentVersion,
                latestTag = null,
                downloadUrl = null,
                releasePageUrl = RELEASES_PAGE,
                notes = null,
                hasUpdate = false,
                message = "Erro ao verificar atualização: ${t.message ?: "sem conexão"}"
            )
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val max = maxOf(lParts.size, cParts.size)
        for (i in 0 until max) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
