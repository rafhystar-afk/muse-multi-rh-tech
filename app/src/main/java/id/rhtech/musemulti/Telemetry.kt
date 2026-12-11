package id.rhtech.musemulti

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import androidx.webkit.WebViewCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Satu snapshot telemetri perangkat + koneksi muse.ai (semua dari
 *  data asli; nilai yang tidak dapat diukur = null dan ditampilkan
 *  "tidak tersedia" — JANGAN dikarang). */
data class TelemetrySnapshot(
    val latencyMs: Long?,
    val heapUsedMb: Long,
    val heapMaxMb: Long,
    val ramUsedPercent: Int?,
    val ramTotalMb: Long,
    val ramAvailMb: Long,
    val profileDataMb: Long,
    val freeSpaceMb: Long,
    val webViewVersion: String?,
    /** Ukuran berkas APK aplikasi ini (MB) — dipakai kolom "App"
     *  di kartu Performa & Koneksi tab Monitor. */
    val appSizeMb: Long
)

object Telemetry {
    /** Ukur latensi muse.ai: HEAD, fallback GET dengan Range 0-0.
     *  null bila offline / gagal / di luar 200-399. */
    suspend fun probeLatencyMs(): Long? = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        runCatching {
            var conn = (URL("https://muse.ai").openConnection() as HttpURLConnection)
                .apply {
                    requestMethod = "HEAD"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
            var code = conn.responseCode
            conn.disconnect()
            if (code !in 200..399) {
                conn = (URL("https://muse.ai").openConnection() as HttpURLConnection)
                    .apply {
                        requestMethod = "GET"
                        setRequestProperty("Range", "bytes=0-0")
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                code = conn.responseCode
                conn.disconnect()
                if (code !in 200..399) return@runCatching null
            }
            System.currentTimeMillis() - started
        }.getOrNull()
    }

    /** Kumpulkan semua metrik lokal (heap, RAM, data profil, ruang
     *  kosong, versi WebView) + latensi. Dipanggil berkala HANYA saat
     *  tab Monitor/Sesi dibuka — jangan dipanggil dari halaman lain. */
    suspend fun collect(context: Context): TelemetrySnapshot =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val runtime = Runtime.getRuntime()
            val heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
            val heapMaxMb = runtime.maxMemory() / (1024 * 1024)
            val activityManager =
                app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            val ramTotalMb = memoryInfo.totalMem / (1024 * 1024)
            val ramAvailMb = memoryInfo.availMem / (1024 * 1024)
            val ramUsedPercent = if (memoryInfo.totalMem > 0) {
                ((memoryInfo.totalMem - memoryInfo.availMem) * 100 /
                    memoryInfo.totalMem).toInt()
            } else {
                null
            }
            val profileDataMb = dirSizeMb(File(app.dataDir, "app_webview"))
            val stat = StatFs(app.dataDir.absolutePath)
            val freeSpaceMb = stat.availableBytes / (1024 * 1024)
            val webViewVersion = runCatching {
                WebViewCompat.getCurrentWebViewPackage(app)?.versionName
            }.getOrNull()
            val appSizeMb = runCatching {
                File(app.applicationInfo.sourceDir).length() / (1024 * 1024)
            }.getOrDefault(0L)
            TelemetrySnapshot(
                latencyMs = probeLatencyMs(),
                heapUsedMb = heapUsedMb,
                heapMaxMb = heapMaxMb,
                ramUsedPercent = ramUsedPercent,
                ramTotalMb = ramTotalMb,
                ramAvailMb = ramAvailMb,
                profileDataMb = profileDataMb,
                freeSpaceMb = freeSpaceMb,
                webViewVersion = webViewVersion,
                appSizeMb = appSizeMb
            )
        }

    /** Ukuran direktori dalam MB; dibatasi 200.000 entri agar tidak
     *  lama. 0 bila direktori tidak ada / tidak bisa dibaca. */
    private fun dirSizeMb(dir: File): Long {
        var total = 0L
        var seen = 0
        fun walk(file: File) {
            if (seen > 200_000) return
            seen++
            if (file.isFile) {
                total += file.length()
            } else if (file.isDirectory) {
                file.listFiles()?.forEach { walk(it) }
            }
        }
        runCatching { walk(dir) }
        return total / (1024 * 1024)
    }
}

fun formatMb(mb: Long): String = if (mb >= 1024) {
    String.format("%.1f GB", mb / 1024.0)
} else {
    "$mb MB"
}
