package id.rhtech.musemulti

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * alpha.16: memuat pratinjau gambar dari Drive untuk chat Ruang Kerja.
 *
 * Rute yang dipakai: Drive API `files.get?alt=media` dengan token
 * Google dari AuthorizationClient yang sama dengan unggahan (scope
 * Drive penuh). Token diminta diam-diam (tanpa layar persetujuan):
 * Bos sudah memberi izin saat unggahan pertama, jadi pratinjau
 * langsung jalan; bila izin belum ada, pemuatan gagal tenang dan UI
 * jatuh ke kartu berkas biasa — pratinjau tidak pernah memunculkan
 * layar persetujuan sendiri.
 *
 * Gambar di-downsample (sisi terpanjang maks. 1280 px) dan di-cache
 * di memori + disk (cacheDir/drive-images) agar gulir chat ringan
 * dan tidak OOM untuk foto besar.
 */
object DriveImageLoader {
    private const val MAX_DIMENSION = 1280
    private const val MAX_BYTES = 25L * 1024L * 1024L
    private const val TOKEN_TTL_MS = 50L * 60L * 1000L

    private val memoryCache = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceAtLeast(4096)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedTokenAtMs: Long = 0L

    /** Muat bitmap pratinjau untuk [fileId]; lempar Exception bila gagal. */
    suspend fun load(context: Context, fileId: String): Bitmap {
        memoryCache.get(fileId)?.let { return it }
        return withContext(Dispatchers.IO) {
            memoryCache.get(fileId)?.let { return@withContext it }
            val cacheFile = cacheFile(context, fileId)
            if (cacheFile.exists() && cacheFile.length() > 0) {
                BitmapFactory.decodeFile(cacheFile.absolutePath)?.let { bitmap ->
                    memoryCache.put(fileId, bitmap)
                    return@withContext bitmap
                }
            }
            val bitmap = downloadAndDecode(context, fileId)
            runCatching {
                cacheFile.parentFile?.mkdirs()
                FileOutputStream(cacheFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            }
            memoryCache.put(fileId, bitmap)
            bitmap
        }
    }

    private fun cacheFile(context: Context, fileId: String): File =
        File(File(context.cacheDir, "drive-images"), "$fileId.jpg")

    private suspend fun downloadAndDecode(context: Context, fileId: String): Bitmap {
        var token = accessToken(context)
        var bytes = downloadBytes(fileId, token)
        if (bytes == null) {
            // Token mungkin kedaluwarsa: buang cache dan coba sekali lagi.
            cachedToken = null
            token = accessToken(context)
            bytes = downloadBytes(fileId, token)
        }
        val data = bytes ?: error("Gambar tidak dapat dimuat dari Drive")
        return decodeDownsampled(data)
    }

    /** Null khusus untuk 401/403 agar pemanggil bisa menyegarkan token. */
    private fun downloadBytes(fileId: String, token: String): ByteArray? {
        val connection = URL(driveMediaUrl(fileId)).openConnection() as HttpURLConnection
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            val code = connection.responseCode
            if (code == 401 || code == 403) return null
            if (code !in 200..299) error("Drive menjawab $code")
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) error("Gambar terlalu besar untuk pratinjau")
                    out.write(buffer, 0, read)
                }
                return out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun decodeDownsampled(data: ByteArray): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("Berkas bukan gambar yang bisa ditampilkan")
        }
        var sample = 1
        var width = bounds.outWidth
        var height = bounds.outHeight
        while (width > MAX_DIMENSION || height > MAX_DIMENSION) {
            sample *= 2
            width /= 2
            height /= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(data, 0, data.size, options)
            ?: error("Gambar tidak dapat dibaca")
    }

    /**
     * Token akses Drive tanpa UI. Bila Google masih butuh layar
     * persetujuan (hasResolution), lempar Exception — pratinjau tidak
     * memunculkan persetujuan sendiri; izin diberikan lewat unggahan.
     */
    private suspend fun accessToken(context: Context): String {
        val cached = cachedToken
        if (!cached.isNullOrBlank() &&
            System.currentTimeMillis() - cachedTokenAtMs < TOKEN_TTL_MS
        ) {
            return cached
        }
        val token = suspendCancellableCoroutine { continuation ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DriveUpload.DRIVE_SCOPE)))
                .build()
            Identity.getAuthorizationClient(context).authorize(request)
                .addOnSuccessListener { result ->
                    val value = result.accessToken
                    if (!result.hasResolution() && !value.isNullOrBlank()) {
                        continuation.resume(value)
                    } else {
                        continuation.resumeWithException(
                            IllegalStateException("Izin Google Drive belum diberikan")
                        )
                    }
                }
                .addOnFailureListener { failure ->
                    continuation.resumeWithException(failure)
                }
        }
        cachedToken = token
        cachedTokenAtMs = System.currentTimeMillis()
        return token
    }
}
