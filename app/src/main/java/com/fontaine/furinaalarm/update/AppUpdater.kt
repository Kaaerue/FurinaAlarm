package com.fontaine.furinaalarm.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionNumber: Int,
    val tag: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long
)

/**
 * Pembaruan lewat GitHub Releases. Tag rilis berbentuk "v1.5.N" dan N sama dengan versionCode APK.
 */
object AppUpdater {
    private const val LATEST_URL = "https://api.github.com/repos/Kaaerue/FurinaAlarm/releases/latest"

    @Suppress("DEPRECATION")
    fun installedVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    /** Mengembalikan rilis terbaru, atau null kalau belum ada rilis. */
    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = connection.responseCode
            if (code == 404) return@withContext null
            if (code != 200) throw IOException("HTTP $code")

            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            val number = tag.substringAfterLast('.').toIntOrNull() ?: return@withContext null
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.getString("name").endsWith(".apk")) {
                    return@withContext ReleaseInfo(
                        versionNumber = number,
                        tag = tag,
                        notes = json.optString("body", ""),
                        apkUrl = asset.getString("browser_download_url"),
                        apkSizeBytes = asset.optLong("size", 0L)
                    )
                }
            }
            null
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "FurinaAlarm-update-${release.versionNumber}.apk")

        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            val code = connection.responseCode
            if (code != 200) throw IOException("HTTP $code")
            val reported = connection.contentLengthLong
            val total = if (reported > 0L) reported else release.apkSizeBytes

            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0L) {
                            onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            target
        } finally {
            connection.disconnect()
        }
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
