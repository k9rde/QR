package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.ReleaseManifest
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

object AppReleaseConfig {
    const val GITHUB_OWNER = "k9rde"
    const val REPO_NAME = "QR"
    const val PAGES_BASE_URL = "https://$GITHUB_OWNER.github.io/$REPO_NAME"
    const val VERSION_MANIFEST_URL = "$PAGES_BASE_URL/version.json"
    const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_OWNER/$REPO_NAME/releases/latest"
    const val DIRECT_APK_URL = "$PAGES_BASE_URL/QR.apk"
    const val DOWNLOAD_PAGE_URL = "$PAGES_BASE_URL/?v=${BuildConfig.VERSION_NAME}"
}

class UpdateRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .cache(null)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(ReleaseManifest::class.java)

    suspend fun fetchLatestManifest(): Result<ReleaseManifest> = withContext(Dispatchers.IO) {
        val pagesResult = runCatching { fetchFromPagesManifest() }
        val githubResult = runCatching { fetchFromGitHubRelease() }

        val pagesManifest = pagesResult.getOrNull()
        val githubManifest = githubResult.getOrNull()

        when {
            pagesManifest != null && githubManifest != null -> {
                val chosen = if (
                    compareVersions(githubManifest.version, pagesManifest.version) > 0 ||
                    githubManifest.versionCode > pagesManifest.versionCode
                ) {
                    githubManifest
                } else {
                    pagesManifest
                }
                Result.success(chosen)
            }
            pagesManifest != null -> Result.success(pagesManifest)
            githubManifest != null -> Result.success(githubManifest)
            else -> Result.failure(
                pagesResult.exceptionOrNull()
                    ?: githubResult.exceptionOrNull()
                    ?: IllegalStateException("تعذر التحقق من التحديثات")
            )
        }
    }

    private fun fetchFromPagesManifest(): ReleaseManifest {
        val request = Request.Builder()
            .url("${AppReleaseConfig.VERSION_MANIFEST_URL}?t=${System.currentTimeMillis()}")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return adapter.fromJson(body) ?: error("Invalid manifest")
        }
    }

    private fun fetchFromGitHubRelease(): ReleaseManifest {
        val request = Request.Builder()
            .url("${AppReleaseConfig.GITHUB_LATEST_RELEASE_API}?t=${System.currentTimeMillis()}")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/vnd.github+json")
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("GitHub HTTP ${response.code}")
            }
            val json = JSONObject(response.body?.string().orEmpty())
            val tagName = json.optString("tag_name", "").trim()
            val cleanVersion = tagName.removePrefix("v").removePrefix("V").trim()
            if (cleanVersion.isBlank()) error("Empty release tag")

            val publishedDate = json.optString("published_at", "").take(10).ifBlank { "—" }
            val assets = json.optJSONArray("assets")
            var apkUrl = AppReleaseConfig.DIRECT_APK_URL
            var sizeMb = 15.0
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val url = asset.optString("browser_download_url", "")
                        if (url.isNotBlank()) apkUrl = url
                        val sizeBytes = asset.optLong("size", 0L)
                        if (sizeBytes > 0L) {
                            sizeMb = ((sizeBytes / (1024.0 * 1024.0)) * 10.0).toInt() / 10.0
                        }
                        break
                    }
                }
            }

            val bodyLines = json.optString("body", "")
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("*").trim() }
                .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("**") }
                .take(5)

            return ReleaseManifest(
                version = cleanVersion,
                versionCode = BuildConfig.VERSION_CODE,
                releaseDate = publishedDate,
                sizeMb = sizeMb,
                apkUrl = apkUrl,
                pageUrl = "${AppReleaseConfig.PAGES_BASE_URL}/?v=$cleanVersion",
                changelog = bodyLines.ifEmpty { listOf("تحديث جديد متاح عبر GitHub Releases (v$cleanVersion)") }
            )
        }
    }

    suspend fun downloadApkWithProgress(
        apkUrl: String,
        expectedSizeMb: Double,
        onProgress: (percent: Int, downloadedMb: Double, totalMb: Double) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(apkUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("تعذر تنزيل الملف (HTTP ${response.code})")
                }
                val body = response.body ?: error("ملف فارغ")
                val contentLength = body.contentLength()
                val totalBytes = if (contentLength > 0) contentLength else (expectedSizeMb * 1024 * 1024).toLong().coerceAtLeast(1L)
                val totalMb = totalBytes / (1024.0 * 1024.0)

                val outDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val outFile = File(outDir, "BarqScan-latest.apk")

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloadedBytes = 0L
                        var lastEmittedPercent = -1
                        while (true) {
                            if (!coroutineContext.isActive) {
                                throw CancellationException("Download cancelled")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val percent = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (percent != lastEmittedPercent) {
                                lastEmittedPercent = percent
                                onProgress(percent, downloadedBytes / (1024.0 * 1024.0), totalMb)
                            }
                        }
                        output.flush()
                    }
                }
                outFile
            }
        }
    }

    companion object {
        fun compareVersions(remoteVersion: String, localVersion: String): Int {
            val rParts = remoteVersion.removePrefix("v").removePrefix("V")
                .split(".", "-", "_")
                .mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val lParts = localVersion.removePrefix("v").removePrefix("V")
                .split(".", "-", "_")
                .mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return 0
        }

        fun isUpdateAvailable(
            manifest: ReleaseManifest,
            installedVersionCode: Int,
            installedVersionName: String
        ): Boolean {
            return manifest.versionCode > installedVersionCode ||
                compareVersions(manifest.version, installedVersionName) > 0
        }
    }
}
