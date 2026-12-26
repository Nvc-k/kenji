package com.kenji.app.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.kenji.app.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class GitHubAsset(
    @SerialName("name") val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
)

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("name") val name: String = "",
    @SerialName("assets") val assets: List<GitHubAsset> = emptyList(),
)

data class AvailableUpdate(
    val versionName: String,
    val apkUrl: String,
)

object AppUpdateChecker {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/Nvc-k/kenji-v1/releases/latest"

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 120_000
        }
    }

    suspend fun checkForUpdate(): AvailableUpdate? = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.get(LATEST_RELEASE_URL) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
            }
            if (response.status == HttpStatusCode.NotFound ||
                response.status == HttpStatusCode.Unauthorized ||
                response.status == HttpStatusCode.Forbidden ||
                !response.status.isSuccess()
            ) {
                return@runCatching null
            }

            val release: GitHubRelease = response.body()
            val remoteVersion = release.tagName.removePrefix("v").trim()
            val remoteVersionCode = parseVersionCode(release.name) ?: parseVersionCode(release.tagName)

            val isNewer = if (remoteVersionCode != null) {
                remoteVersionCode > BuildConfig.VERSION_CODE
            } else {
                isNewerVersion(remoteVersion, BuildConfig.VERSION_NAME)
            }
            if (!isNewer) return@runCatching null

            val apkAsset = release.assets.firstOrNull { it.name == "kenji.apk" }
                ?: release.assets.firstOrNull { it.name.endsWith(".apk") }
                ?: return@runCatching null

            AvailableUpdate(
                versionName = remoteVersion,
                apkUrl = apkAsset.browserDownloadUrl,
            )
        }.getOrNull()
    }

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                error("Allow 'Install unknown apps' in Settings, then tap Update again")
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "kenji.apk")

            client.prepareGet(apkUrl) {
                header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    error("Download failed (${response.status.value})")
                }
                val total = response.contentLength() ?: -1L
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L

                apkFile.outputStream().use { out ->
                    while (!channel.isClosedForRead) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }

                if (total > 0 && downloaded != total) {
                    apkFile.delete()
                    error("Incomplete APK download ($downloaded / $total bytes)")
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile,
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    internal fun parseVersionCode(text: String): Int? {
        val idx = text.lastIndexOf('+')
        if (idx == -1 || idx == text.lastIndex) return null
        return text.substring(idx + 1).takeWhile { it.isDigit() }.toIntOrNull()
    }

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val remoteParts = remote.substringBefore("-").substringBefore("+").split(".").map { it.toIntOrNull() ?: 0 }
        val localParts = local.substringBefore("-").substringBefore("+").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
