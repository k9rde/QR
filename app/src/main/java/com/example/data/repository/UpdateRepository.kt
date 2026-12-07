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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

object AppReleaseConfig {
    const val GITHUB_OWNER = "k9rde"
    const val REPO_NAME = "QR"
    const val PAGES_BASE_URL = "https://$GITHUB_OWNER.github.io/$REPO_NAME"
    const val VERSION_MANIFEST_URL = "$PAGES_BASE_URL/version.json"
    const val DIRECT_APK_URL = "$PAGES_BASE_URL/QR.apk"
    const val DOWNLOAD_PAGE_URL = "$PAGES_BASE_URL/?v=${BuildConfig.VERSION_NAME}"
}

class UpdateRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(ReleaseManifest::class.java)

    suspend fun fetchLatestManifest(): Result<ReleaseManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("${AppReleaseConfig.VERSION_MANIFEST_URL}?t=${System.currentTimeMillis()}")
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                adapter.fromJson(body) ?: error("Invalid manifest")
            }
        }
    }

    suspend fun downloadApkWithProgress(
        apkUrl: String,
        expectedSizeMb: Double,
        onProgress: (percent: Int, downloadedMb: Double, totalMb: Double) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(apkUrl).build()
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
}
