package com.garnew.app.data.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.garnew.app.BuildConfig
import com.garnew.app.R
import com.garnew.app.config.SupportLinks
import com.garnew.app.data.text.AndroidGarnewTextProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("html_url") val htmlUrl: String = SupportLinks.GITHUB_RELEASES_URL,
    @SerialName("body") val body: String = "",
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

data class AvailableUpdate(
    val versionName: String,
    val releaseNotes: String,
    val assetName: String,
    val assetSizeBytes: Long,
    val downloadUrl: String,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val update: AvailableUpdate) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkInstallResult {
    data object InstallerLaunched : ApkInstallResult
    data object NeedsInstallPermission : ApkInstallResult
    data class Error(val message: String) : ApkInstallResult
}

/**
 * Built-in In-App Updater for the `github` distribution flavor.
 * Strictly disabled in `galaxy` flavor via `BuildConfig.ENABLE_IN_APP_UPDATER`.
 */
@Singleton
class GitHubReleaseUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val text: AndroidGarnewTextProvider
) {

    suspend fun checkForUpdate(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) {
            return@withContext UpdateCheckResult.UpToDate(currentVersionName)
        }

        try {
            val request = Request.Builder()
                .url(SupportLinks.GITHUB_LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Garnew-Android/$currentVersionName")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error(
                        text.string(R.string.updater_error_format, "HTTP ${response.code}")
                    )
                }
                val rawBody = response.body?.string().orEmpty()
                val release = json.decodeFromString<GitHubReleaseDto>(rawBody)
                val remoteVersion = normalizeVersion(release.tagName.ifBlank { release.name })
                val localVersion = normalizeVersion(currentVersionName)

                if (compareSemVer(remoteVersion, localVersion) <= 0) {
                    return@withContext UpdateCheckResult.UpToDate(localVersion)
                }

                val selectedAsset = selectBestGithubReleaseApk(release.assets)
                    ?: return@withContext UpdateCheckResult.Error(
                        text.string(R.string.updater_no_matching_apk)
                    )

                UpdateCheckResult.UpdateAvailable(
                    AvailableUpdate(
                        versionName = remoteVersion,
                        releaseNotes = release.body.trim(),
                        assetName = selectedAsset.name,
                        assetSizeBytes = selectedAsset.size,
                        downloadUrl = selectedAsset.downloadUrl,
                        htmlUrl = release.htmlUrl
                    )
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                text.string(R.string.updater_error_format, e.localizedMessage ?: "network error")
            )
        }
    }

    suspend fun downloadAndVerifyApk(
        update: AvailableUpdate,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            // Clean previous cached APKs
            updatesDir.listFiles()?.forEach { it.delete() }

            val targetFile = File(updatesDir, update.assetName.ifBlank { "garnew-update.apk" })
            val request = Request.Builder()
                .url(update.downloadUrl)
                .header("User-Agent", "Garnew-Android/${BuildConfig.VERSION_NAME}")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body ?: error("Empty download body")
                val totalBytes = if (body.contentLength() > 0L) body.contentLength() else update.assetSizeBytes

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress(((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!verifyDownloadedApk(targetFile, update.assetSizeBytes)) {
                targetFile.delete()
                error(text.string(R.string.updater_verify_failed))
            }
            onProgress(100)
            targetFile
        }
    }

    fun canInstallPackages(): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createInstallPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchApkInstaller(apkFile: File): ApkInstallResult {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) {
            return ApkInstallResult.Error(text.string(R.string.updater_galaxy_note))
        }
        if (!canInstallPackages()) {
            return ApkInstallResult.NeedsInstallPermission
        }
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            ApkInstallResult.InstallerLaunched
        } catch (e: Exception) {
            ApkInstallResult.Error(e.localizedMessage ?: text.string(R.string.updater_verify_failed))
        }
    }

    private fun verifyDownloadedApk(file: File, expectedSize: Long): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        if (expectedSize > 0L && file.length() != expectedSize) return false

        // Verify ZIP/APK magic bytes ("PK\x03\x04")
        val header = ByteArray(4)
        FileInputStream(file).use { fis ->
            if (fis.read(header) != 4) return false
        }
        val isZipHeader = header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
        if (!isZipHeader) return false

        // Verify valid Android package archive matching com.garnew.app
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }
        return archiveInfo != null && archiveInfo.packageName == context.packageName
    }

    companion object {
        /**
         * Strictly selects the best signed GitHub release APK asset:
         * 1. Ignores non-APK files, `*-galaxy-*`, and `*-unsigned.apk`.
         * 2. Prefers `*-github-release.apk`.
         * 3. Falls back to `*-release.apk` (still excluding galaxy/unsigned).
         * 4. Never selects debug APKs when a release APK is required, unless no release exists?
         *    Per spec: strictly matches `*-github-release.apk` with fallback to `*-release.apk`,
         *    ignoring `*-galaxy-*` and `*-unsigned.apk`, preferring release over debug.
         */
        fun selectBestGithubReleaseApk(assets: List<GitHubAssetDto>): GitHubAssetDto? {
            val candidates = assets.filter { asset ->
                val lower = asset.name.lowercase()
                lower.endsWith(".apk") &&
                    !lower.contains("-galaxy-") &&
                    !lower.contains("galaxy_") &&
                    !lower.contains("unsigned") &&
                    asset.downloadUrl.isNotBlank()
            }

            // Priority 1: exact *-github-release.apk
            candidates.firstOrNull { it.name.lowercase().endsWith("-github-release.apk") }
                ?.let { return it }

            // Priority 2: fallback *-release.apk (signed, non-galaxy)
            candidates.firstOrNull { it.name.lowercase().endsWith("-release.apk") }
                ?.let { return it }

            return null
        }

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

        /** Compares dotted numeric SemVer strings (e.g., "1.2.0" vs "1.1.9"). */
        fun compareSemVer(a: String, b: String): Int {
            val partsA = normalizeVersion(a).split(".").map { it.toIntOrNull() ?: 0 }
            val partsB = normalizeVersion(b).split(".").map { it.toIntOrNull() ?: 0 }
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
