package com.whatsauto.agent.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseUpdateInfo) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

class GitHubUpdateChecker {

    suspend fun checkLatestRelease(
        owner: String,
        repo: String,
        currentVersion: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (owner.isBlank() || repo.isBlank()) {
            return@withContext UpdateCheckResult.Error("Repositorio no configurado")
        }

        val endpoint = "https://api.github.com/repos/$owner/$repo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MC-AutoAgent/$currentVersion")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.UpToDate
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val responseBody = BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                reader.readText()
            }

            val release = parseReleaseJson(responseBody)
                ?: return@withContext UpdateCheckResult.Error("Respuesta invalida de GitHub")

            if (isNewerVersion(release.versionName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Sin conexion")
        } finally {
            connection?.disconnect()
        }
    }

    fun parseReleaseJson(jsonBody: String): ReleaseUpdateInfo? {
        return runCatching {
            val json = JSONObject(jsonBody)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) return null
            val cleanVersion = stripVersionPrefix(tagName)
            val body = json.optString("body", "").trim()
                .ifEmpty { "Mejoras de estabilidad, seguridad y rendimiento." }
            val htmlUrl = json.optString("html_url", "").trim()

            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
                        apkUrl = downloadUrl
                        break
                    }
                }
            }

            ReleaseUpdateInfo(
                tagName = tagName,
                versionName = cleanVersion,
                releaseNotes = body,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl
            )
        }.getOrNull()
    }

    fun stripVersionPrefix(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V").trim()
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        return compareSemanticVersions(remoteVersion, currentVersion) > 0
    }

    fun compareSemanticVersions(remote: String, current: String): Int {
        val remoteParts = parseVersionParts(remote)
        val currentParts = parseVersionParts(current)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun parseVersionParts(version: String): List<Int> {
        val cleaned = stripVersionPrefix(version)
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isEmpty()) return listOf(0)
        return cleaned.split(".").map { part ->
            part.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }
}
