package io.github.leandromeda.nfcpulse.data.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.leandromeda.nfcpulse.BuildConfig
import io.github.leandromeda.nfcpulse.domain.model.ReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

object VersionComparator {
    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    /** Returns > 0 if remote is newer than current, 0 if equal, < 0 if older. */
    fun compare(remoteRaw: String, currentRaw: String): Int {
        val rParts = normalize(remoteRaw).split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = normalize(currentRaw).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return 0
    }
}

class AppUpdater(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    // Explicit timeouts + follow redirects + identity encoding to avoid stalled/corrupt APK downloads
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatestRelease(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "NFC-Pulse-Android/${BuildConfig.VERSION_NAME}")
            .build()

        runCatching {
            client.newCall(req).execute().use { response ->
                if (response.code == 404) return@use null
                if (!response.isSuccessful) {
                    throw IOException("GitHub API retornou HTTP ${response.code}")
                }
                val bodyStr = response.body?.string() ?: throw IOException("Resposta vazia da GitHub API")
                val dto = json.decodeFromString<GitHubReleaseDto>(bodyStr)
                val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?: throw IOException("Nenhum arquivo APK encontrado na release ${dto.tagName}")

                // Optional SHA-256 verification from release notes or .sha256 asset
                val shaAsset = dto.assets.firstOrNull { it.name.endsWith(".sha256", ignoreCase = true) }
                val expectedSha = shaAsset?.let { fetchSha256Text(it.browserDownloadUrl) }
                    ?: extractSha256FromBody(dto.body)

                ReleaseInfo(
                    tagName = dto.tagName,
                    versionName = VersionComparator.normalize(dto.tagName),
                    title = dto.name.ifBlank { "NFC Pulse ${dto.tagName}" },
                    changelog = dto.body.ifBlank { "Melhorias gerais de desempenho e estabilidade." },
                    publishedAt = dto.publishedAt.take(10),
                    apkName = apkAsset.name,
                    apkDownloadUrl = apkAsset.browserDownloadUrl,
                    apkSizeBytes = apkAsset.size,
                    sha256Expected = expectedSha,
                    htmlUrl = dto.htmlUrl
                )
            }
        }
    }

    /**
     * Streams APK cleanly to an atomic .part file, flushes & fsyncs to disk, validates exact byte count,
     * ZIP magic header, optional SHA-256 checksum, and Android package archive integrity before renaming.
     */
    suspend fun downloadAndVerifyApk(
        release: ReleaseInfo,
        onProgress: (bytesDownloaded: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit,
        onVerifying: () -> Unit
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseCache = context.externalCacheDir ?: context.cacheDir
            val updatesDir = File(baseCache, "updates").apply { mkdirs() }
            // Clean previous partial files
            updatesDir.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }

            val safeName = release.apkName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val finalFile = File(updatesDir, safeName)
            val partFile = File(updatesDir, "$safeName.part")
            if (partFile.exists()) partFile.delete()

            val request = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("Accept", "application/octet-stream")
                .header("Accept-Encoding", "identity") // Prevent transparent gzip mismatch on binary APK
                .header("User-Agent", "NFC-Pulse-Android/${BuildConfig.VERSION_NAME}")
                .build()

            val digest = MessageDigest.getInstance("SHA-256")

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Falha ao baixar APK (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Corpo do download vazio")
                val expectedBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

                val buffer = ByteArray(32 * 1024)
                var downloaded = 0L
                val startTime = SystemClock.elapsedRealtime()
                var lastReport = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { fos ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            fos.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read

                            val now = SystemClock.elapsedRealtime()
                            if (now - lastReport >= 120L || (expectedBytes > 0 && downloaded >= expectedBytes)) {
                                val elapsedSec = ((now - startTime).coerceAtLeast(1L)) / 1000.0
                                val speed = (downloaded / elapsedSec).toLong()
                                onProgress(downloaded, expectedBytes, speed)
                                lastReport = now
                            }
                        }
                        fos.flush()
                        runCatching { fos.fd.sync() }
                    }
                }

                if (expectedBytes > 0 && downloaded != expectedBytes) {
                    partFile.delete()
                    throw IOException("Download incompleto ($downloaded de $expectedBytes bytes). Tente novamente.")
                }
            }

            onVerifying()

            // Verify ZIP/APK header magic bytes (PK\x03\x04)
            val header = ByteArray(4)
            partFile.inputStream().use { it.read(header) }
            if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte() || header[2] != 0x03.toByte() || header[3] != 0x04.toByte()) {
                partFile.delete()
                throw IOException("Arquivo baixado não é um pacote APK válido.")
            }

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xFF) }
            if (!release.sha256Expected.isNullOrBlank() &&
                !actualSha256.equals(release.sha256Expected.trim(), ignoreCase = true)
            ) {
                partFile.delete()
                throw IOException("Verificação SHA-256 falhou! O arquivo pode estar corrompido.")
            }

            // Verify Android can parse the downloaded APK & package name matches
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    partFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(partFile.absolutePath, 0)
            }
            if (archiveInfo == null || archiveInfo.packageName != context.packageName.removeSuffix(".debug")) {
                partFile.delete()
                throw IOException("Pacote APK inválido ou incompatível com NFC Pulse.")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            finalFile to actualSha256
        }
    }

    fun canRequestPackageInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun createUnknownSourcesPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun fetchSha256Text(url: String): String? = runCatching {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            resp.body?.string()?.trim()?.split(Regex("\\s+"))?.firstOrNull()
                ?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
        }
    }.getOrNull()

    private fun extractSha256FromBody(body: String): String? {
        val regex = Regex("SHA-?256[:\\s`]*([0-9a-fA-F]{64})", RegexOption.IGNORE_CASE)
        return regex.find(body)?.groupValues?.getOrNull(1)
    }
}
