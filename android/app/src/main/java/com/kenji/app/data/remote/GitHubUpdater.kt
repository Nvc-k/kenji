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
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

@Serializable
data class ReleaseMetadata(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val releaseNotes: String = ""
)

@Serializable
private data class GitHubReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val metadata: ReleaseMetadata) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
    data class ReadyToInstall(val installIntent: Intent, val apkFile: File) : UpdateDownloadResult
    data class NeedsInstallPermission(val permissionIntent: Intent, val apkFile: File) : UpdateDownloadResult
    data class Error(val message: String) : UpdateDownloadResult
}

class GitHubUpdater(
    private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 60_000
        }
    }

    suspend fun checkForUpdate(): UpdateCheckResult = checkLatestRelease()

    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val latestResponse = client.get(LATEST_RELEASE_URL) {
                header(HttpHeaders.Accept, "application/vnd.github+json")
                header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
            }

            val release: GitHubReleaseDto = when {
                latestResponse.status.isSuccess() -> latestResponse.body()
                latestResponse.status.value == 404 -> {
                    val listResponse = client.get(RELEASES_LIST_URL) {
                        header(HttpHeaders.Accept, "application/vnd.github+json")
                        header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
                    }
                    if (!listResponse.status.isSuccess()) {
                        return@withContext UpdateCheckResult.Error("GitHub API returned ${listResponse.status.value}")
                    }
                    val releases: List<GitHubReleaseDto> = listResponse.body()
                    releases.firstOrNull()
                        ?: return@withContext UpdateCheckResult.UpToDate
                }
                else -> {
                    return@withContext UpdateCheckResult.Error("GitHub API returned ${latestResponse.status.value}")
                }
            }

            val metadataAsset = release.assets.firstOrNull { it.name == METADATA_ASSET_NAME }
            val parsedMetadata = metadataAsset?.let { asset ->
                runCatching {
                    val metaResp = client.get(asset.browserDownloadUrl) {
                        header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
                    }
                    if (metaResp.status.isSuccess()) {
                        json.decodeFromString<ReleaseMetadata>(metaResp.bodyAsText())
                    } else {
                        null
                    }
                }.getOrNull()
            }

            val metadata = if (parsedMetadata != null && parsedMetadata.apkUrl.isNotBlank()) {
                parsedMetadata
            } else {
                val apkAsset = release.assets
                    .filter { it.name.endsWith(".apk", ignoreCase = true) }
                    .let { apks ->
                        apks.firstOrNull { it.name.contains("arm64-v8a", ignoreCase = true) }
                            ?: apks.firstOrNull { it.name.contains("kenji", ignoreCase = true) }
                            ?: apks.firstOrNull()
                    }
                    ?: return@withContext UpdateCheckResult.Error(
                        "Release ${release.tagName} has no APK asset"
                    )

                val cleanVersion = release.tagName
                    .removePrefix("v")
                    .ifBlank { release.name.removePrefix("v") }
                    .ifBlank { BuildConfig.VERSION_NAME }

                ReleaseMetadata(
                    versionCode = 0,
                    versionName = cleanVersion,
                    apkUrl = apkAsset.browserDownloadUrl,
                    sha256 = "",
                    releaseNotes = release.body.ifBlank { release.htmlUrl }
                )
            }

            val hasNewerCode = metadata.versionCode > 0 && metadata.versionCode > BuildConfig.VERSION_CODE
            val hasNewerSemVer = compareSemVer(metadata.versionName, BuildConfig.VERSION_NAME) > 0
            if (hasNewerCode || hasNewerSemVer) {
                UpdateCheckResult.UpdateAvailable(metadata)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Update check failed")
        }
    }

    suspend fun downloadAndVerify(metadata: ReleaseMetadata): UpdateDownloadResult = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "kenji-v${metadata.versionName}-arm64-v8a.apk")
            if (apkFile.exists()) apkFile.delete()

            val response = client.get(metadata.apkUrl) {
                header(HttpHeaders.UserAgent, "Kenji-Android/${BuildConfig.VERSION_NAME}")
            }
            if (!response.status.isSuccess()) {
                return@withContext UpdateDownloadResult.Error("APK download failed (${response.status.value})")
            }

            val channel = response.bodyAsChannel()
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            FileOutputStream(apkFile).use { out ->
                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    out.write(buffer, 0, read)
                }
            }

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (metadata.sha256.isNotBlank() &&
                !actualSha256.equals(metadata.sha256.trim(), ignoreCase = true)
            ) {
                apkFile.delete()
                return@withContext UpdateDownloadResult.Error(
                    "SHA-256 mismatch: expected ${metadata.sha256.take(12)}…, got ${actualSha256.take(12)}…"
                )
            }

            buildInstallOutcome(apkFile)
        } catch (e: Exception) {
            UpdateDownloadResult.Error(e.message ?: "APK download failed")
        }
    }

    fun buildInstallOutcome(apkFile: File): UpdateDownloadResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return UpdateDownloadResult.NeedsInstallPermission(permIntent, apkFile)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return UpdateDownloadResult.ReadyToInstall(installIntent, apkFile)
    }

    companion object {
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/Nvc-k/kenji/releases/latest"
        private const val RELEASES_LIST_URL = "https://api.github.com/repos/Nvc-k/kenji/releases?per_page=1"
        private const val METADATA_ASSET_NAME = "release-metadata.json"

        internal fun compareSemVer(a: String, b: String): Int {
            val partsA = a.removePrefix("v").split("-", "+")[0].split(".").map { it.toIntOrNull() ?: 0 }
            val partsB = b.removePrefix("v").split("-", "+")[0].split(".").map { it.toIntOrNull() ?: 0 }
            val len = maxOf(partsA.size, partsB.size)
            for (i in 0 until len) {
                val va = partsA.getOrElse(i) { 0 }
                val vb = partsB.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }
    }
}
