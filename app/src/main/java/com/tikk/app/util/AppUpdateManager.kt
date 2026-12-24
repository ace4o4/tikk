package com.tikk.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.tikk.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UpdateReleaseInfo(
    val versionName: String,
    val tagName: String,
    val assetName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val expectedSha256: String?
)

data class UpdateDebugInfo(
    val url: String,
    val statusCode: Int?,
    val tag: String?,
    val assetName: String?,
    val installedVersion: String,
    val installedCode: Long
) {
    fun formatForClipboard(): String = buildString {
        appendLine("URL: $url")
        appendLine("HTTP Status: ${statusCode ?: "offline/timeout"}")
        appendLine("Tag: ${tag ?: "none"}")
        appendLine("Asset: ${assetName ?: "none"}")
        appendLine("Installed: $installedVersion ($installedCode)")
    }.trim()
}

sealed class UpdateCheckResult {
    abstract val debugInfo: UpdateDebugInfo

    data class UpToDate(
        val message: String,
        override val debugInfo: UpdateDebugInfo
    ) : UpdateCheckResult()

    data class UpdateAvailable(
        val release: UpdateReleaseInfo,
        override val debugInfo: UpdateDebugInfo
    ) : UpdateCheckResult()

    data class Error(
        val message: String,
        override val debugInfo: UpdateDebugInfo
    ) : UpdateCheckResult()
}

object AppUpdateManager {
    val RELEASES_API: String
        get() = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest"

    fun getCurrentVersionName(context: Context): String {
        return runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: BuildConfig.VERSION_NAME
        }.getOrDefault(BuildConfig.VERSION_NAME)
    }

    @Suppress("DEPRECATION")
    fun getCurrentVersionCode(context: Context): Long {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
            else info.versionCode.toLong()
        }.getOrDefault(BuildConfig.VERSION_CODE.toLong())
    }

    suspend fun checkForUpdates(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = getCurrentVersionName(context)
        val currentCode = getCurrentVersionCode(context)
        val apiUrl = RELEASES_API
        var statusCode: Int? = null
        var parsedTag: String? = null
        var parsedAssetName: String? = null

        fun buildDebug() = UpdateDebugInfo(
            url = apiUrl,
            statusCode = statusCode,
            tag = parsedTag,
            assetName = parsedAssetName,
            installedVersion = currentVersion,
            installedCode = currentCode
        )

        if (BuildConfig.DEBUG) {
            return@withContext UpdateCheckResult.UpToDate(
                message = "Updates are disabled in debug builds.",
                debugInfo = buildDebug()
            )
        }

        try {
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Tikk-Android/$currentVersion")
            }
            statusCode = conn.responseCode

            when (statusCode) {
                404 -> {
                    return@withContext UpdateCheckResult.UpToDate(
                        message = "No updates published yet — you're on the latest version ($currentVersion)",
                        debugInfo = buildDebug()
                    )
                }
                403, 429 -> {
                    return@withContext UpdateCheckResult.Error(
                        message = "Too many checks, try again later.",
                        debugInfo = buildDebug()
                    )
                }
                !in 200..299 -> {
                    return@withContext UpdateCheckResult.Error(
                        message = "Could not check for updates right now.",
                        debugInfo = buildDebug()
                    )
                }
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val rawTag = json.optString("tag_name", "").trim()
            parsedTag = rawTag.ifBlank { null }
            val tag = rawTag.removePrefix("v").removePrefix("V").trim()
            val notes = json.optString("body", "")
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        parsedAssetName = name
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (tag.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate(
                    message = "You're on the latest version ($currentVersion)",
                    debugInfo = buildDebug()
                )
            }

            if (compareVersions(tag, currentVersion) > 0) {
                if (apkUrl.isBlank()) {
                    return@withContext UpdateCheckResult.Error(
                        message = "This release has no APK attached.",
                        debugInfo = buildDebug()
                    )
                }
                val shaRegex = Regex("""(?i)sha-?256\s*[:=]\s*([0-9a-f]{64})""")
                val expectedSha = shaRegex.find(notes)?.groupValues?.getOrNull(1)?.lowercase()
                UpdateCheckResult.UpdateAvailable(
                    release = UpdateReleaseInfo(
                        versionName = tag,
                        tagName = rawTag,
                        assetName = parsedAssetName ?: "Tikk-$tag.apk",
                        releaseNotes = notes.ifBlank { "Bug fixes and improvements." },
                        apkUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        expectedSha256 = expectedSha
                    ),
                    debugInfo = buildDebug()
                )
            } else {
                UpdateCheckResult.UpToDate(
                    message = "You're on the latest version ($currentVersion)",
                    debugInfo = buildDebug()
                )
            }
        } catch (_: Throwable) {
            UpdateCheckResult.Error(
                message = "You're offline. Check your connection and try again.",
                debugInfo = buildDebug()
            )
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: UpdateReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (BuildConfig.DEBUG) {
            return@withContext Result.failure(IllegalStateException("Updates are disabled in debug builds."))
        }
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "Tikk-${release.versionName}.apk")
            val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "Tikk-Android/${getCurrentVersionName(context)}")
            }
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSizeBytes
            val digest = MessageDigest.getInstance("SHA-256")
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(8192)
                    var readTotal = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        readTotal += n
                        if (total > 0) {
                            onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (release.expectedSha256 != null && actualSha != release.expectedSha256) {
                outFile.delete()
                error("Checksum mismatch — download rejected for safety.")
            }
            val archiveFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val archived = context.packageManager.getPackageArchiveInfo(
                outFile.absolutePath,
                archiveFlags
            )
            if (archived != null) {
                val installedVersion = getCurrentVersionName(context)
                val apkVersion = archived.versionName ?: release.versionName
                if (compareVersions(apkVersion, installedVersion) <= 0) {
                    outFile.delete()
                    error("This APK ($apkVersion) is not newer than installed ($installedVersion).")
                }
            }
            if (!verifyApkSignatureMatches(context, outFile)) {
                outFile.delete()
                error("Signature mismatch — update rejected because it was signed with a different key.")
            }
            outFile
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApkSignatureMatches(context: Context, apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val archived = pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
                    ?: return false
                val instSigs = installed.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet() ?: return false
                val archSigs = archived.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet() ?: return false
                instSigs.isNotEmpty() && instSigs == archSigs
            } else {
                val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                val archived = pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_SIGNATURES)
                    ?: return false
                val instSigs = installed.signatures?.map { it.toCharsString() }?.toSet() ?: return false
                val archSigs = archived.signatures?.map { it.toCharsString() }?.toSet() ?: return false
                instSigs.isNotEmpty() && instSigs == archSigs
            }
        }.getOrDefault(false)
    }

    fun launchInstaller(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        return true
    }

    fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
