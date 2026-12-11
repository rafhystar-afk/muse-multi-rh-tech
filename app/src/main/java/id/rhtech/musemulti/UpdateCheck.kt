package id.rhtech.musemulti

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cek update dari GitHub Releases repo KITA SENDIRI
 * (rafhystar-afk/muse-multi-rh-tech) — ditulis bersih, bukan dari
 * repo mana pun. Unduh lewat DownloadManager, pasang lewat
 * FileProvider + izin REQUEST_INSTALL_PACKAGES.
 */
data class ReleaseInfo(
    val tag: String,
    val name: String,
    val body: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val fileName: String
)

object UpdateCheck {
    private const val REPO = "rafhystar-afk/muse-multi-rh-tech"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"

    /** Ambil rilis terbaru (prerelease termasuk, karena rilis kita
     *  prerelease). Mengembalikan null bila jaringan/API gagal —
     *  pemanggil menampilkan "tidak dapat memeriksa" tanpa error keras. */
    suspend fun checkLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Muse-RH-Tech")
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (conn.responseCode != 200) return@runCatching null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val tag = root.optString("tag_name").ifBlank { return@runCatching null }
            val assets = root.optJSONArray("assets") ?: return@runCatching null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (name.endsWith(".apk")) {
                    return@runCatching ReleaseInfo(
                        tag = tag,
                        name = root.optString("name", tag),
                        body = root.optString("body", ""),
                        apkUrl = asset.optString("browser_download_url"),
                        apkSizeBytes = asset.optLong("size", 0L),
                        fileName = name
                    )
                }
            }
            null
        }.getOrNull()
    }

    /** true bila tag rilis lebih baru dari versi aplikasi yang terpasang.
     *  Membandingkan "3.0.0-alpha.1" dan sejenisnya per segmen angka. */
    fun isNewer(tag: String, currentVersionName: String): Boolean {
        fun parts(version: String): List<Int> =
            version.trim().removePrefix("v")
                .split(Regex("[^0-9]+")).filter { it.isNotEmpty() }
                .mapNotNull { it.toIntOrNull() }
        val a = parts(tag)
        val b = parts(currentVersionName)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun formatSize(bytes: Long): String = when {
        bytes <= 0 -> ""
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    /** Mulai unduhan APK lewat DownloadManager, lalu pasang setelah
     *  unduhan selesai. Mengembalikan pesan hasil untuk ditampilkan. */
    suspend fun downloadAndInstall(context: Context, info: ReleaseInfo): String =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pm = app.packageManager
                if (!pm.canRequestPackageInstalls()) {
                    withContext(Dispatchers.Main) {
                        app.startActivity(
                            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                                .setData(Uri.parse("package:${app.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    return@withContext "Izinkan \"Pasang aplikasi tak dikenal\" " +
                        "untuk aplikasi ini, lalu tekan Unduh & Pasang lagi."
                }
            }
            val manager = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(info.apkUrl))
                .setTitle(info.fileName)
                .setDescription("Muse Multi RH Tech ${info.tag}")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    info.fileName
                )
            val downloadId = manager.enqueue(request)
            // Tunggu unduhan selesai (polling DownloadManager).
            var done = false
            var success = false
            repeat(600) {
                val cursor = manager.query(
                    DownloadManager.Query().setFilterById(downloadId)
                )
                cursor?.use {
                    if (it.moveToFirst()) {
                        val status = it.getInt(
                            it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                        )
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                done = true
                                success = true
                            }
                            DownloadManager.STATUS_FAILED -> done = true
                        }
                    }
                }
                if (done) return@repeat
                delay(1000)
            }
            if (!success) return@withContext "Unduhan gagal atau terlalu lama. Coba lagi."
            val file = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                info.fileName
            )
            if (!file.exists()) return@withContext "Berkas unduhan tidak ditemukan."
            val uri = FileProvider.getUriForFile(
                app,
                "${app.packageName}.fileprovider",
                file
            )
            val install = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(install)
            "Pemasang dibuka — ikuti langkah pasang di layar."
        }
}
