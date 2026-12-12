package id.rhtech.musemulti

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Unggah berkas langsung ke folder Drive bersama (alpha.15).
 *
 * Alur: tombol lampiran -> pemilih berkas sistem -> berkas diunggah
 * langsung ke folder Drive yang dikonfigurasi di Pengaturan Ruang
 * Kerja -> kartu berkas muncul otomatis di chat. Formulir manual
 * "Kirim berkas Drive" (nama/tautan/ukuran diketik tangan) dihapus
 * atas perintah Bos 12 Des 2026.
 *
 * Otorisasi memakai Google Identity Services AuthorizationClient
 * (lihat TeamScreens) yang memberi access token OAuth; unggahan
 * memakai Drive REST API protokol resumable:
 *   1. POST /upload/drive/v3/files?uploadType=resumable
 *      (metadata nama + parents=[folderId]) -> header Location
 *   2. PUT isi berkas ke Location -> JSON berkas (id, webViewLink)
 * Berkas mewarisi pembagian folder bersama, jadi kartu di chat
 * langsung bisa dibuka penerima.
 */
object DriveUpload {

    /**
     * Scope OAuth Drive. SENGAJA scope penuh "drive", bukan
     * "drive.file": drive.file hanya mencakup berkas yang dibuat/
     * dibuka aplikasi ini, sehingga mengunggah KE folder lama yang
     * tidak dibuat aplikasi (folder bersama Bos) umumnya ditolak
     * 403. Scope disimpan di satu konstanta ini agar mudah
     * dipersempit kelak bila alurnya berubah.
     *
     * Penyiapan satu kali oleh Bos di Google Cloud Console:
     * buat Android OAuth client (package id.rhtech.musemulti,
     * SHA-1 sertifikat penandatangan), aktifkan Drive API, dan
     * tambahkan akun Bos sebagai test user bila layar persetujuan
     * masih dalam pengujian. Tidak ada client secret di aplikasi.
     */
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive"

    /** Batas ukuran satu berkas: 200 MB. */
    const val MAX_FILE_BYTES: Long = 200L * 1024L * 1024L

    data class UploadedFile(
        val name: String,
        val sizeBytes: Long?,
        val webViewLink: String,
        val mimeType: String
    )

    data class PickedFile(
        val name: String,
        val sizeBytes: Long?,
        val mimeType: String
    )

    class DriveUploadException(message: String) : Exception(message)

    /** Metadata JSON untuk sesi unggah (murni, diuji unit test). */
    internal fun uploadMetadataJson(name: String, folderId: String): String =
        JSONObject()
            .put("name", name)
            .put("parents", JSONArray().put(folderId))
            .toString()

    /**
     * Isi pesan kartu berkas (murni, diuji unit test): draf composer
     * menjadi keterangan bila ada; bila kosong, keterangan singkat
     * saja — nama berkas sudah tampil di kartu, tidak diduplikasi.
     * Hasil selalu 1..100.000 karakter sesuai batas server.
     */
    internal fun fileMessageBody(draft: String): String =
        draft.trim().ifBlank { "Berkas terlampir" }.take(MAX_MESSAGE_CHARS)

    /** Pesan penolakan berkas terlalu besar, atau null bila boleh. */
    internal fun tooLargeMessage(sizeBytes: Long?): String? =
        if (sizeBytes != null && sizeBytes > MAX_FILE_BYTES) {
            "Berkas terlalu besar (${WorkspaceApi.formatFileSize(sizeBytes)}). " +
                "Batas unggah ${WorkspaceApi.formatFileSize(MAX_FILE_BYTES)} " +
                "per berkas."
        } else {
            null
        }

    /** Nama/ukuran/jenis berkas terpilih dari pemilih sistem. */
    fun describePickedFile(context: Context, uri: Uri): PickedFile {
        var name: String? = null
        var size: Long? = null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        name = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }
        }
        val safeName = name?.trim()?.takeIf { it.isNotEmpty() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Berkas"
        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
            ?: WorkspaceApi.mimeForFileName(safeName).ifBlank {
                "application/octet-stream"
            }
        return PickedFile(safeName.take(240), size, mime)
    }

    /**
     * Unggah [uri] ke folder [folderId] memakai [accessToken].
     * [onProgress] menerima (byte terkirim, total byte atau -1).
     * Galat dilempar sebagai DriveUploadException berpesan tenang
     * Bahasa Indonesia — teks mentah server tidak pernah ditampilkan.
     */
    suspend fun upload(
        context: Context,
        uri: Uri,
        picked: PickedFile,
        folderId: String,
        accessToken: String,
        onProgress: (sent: Long, total: Long) -> Unit
    ): UploadedFile = withContext(Dispatchers.IO) {
        val sessionUrl = startResumableSession(picked, folderId, accessToken)
        val result = putFileBytes(context, uri, picked, sessionUrl, onProgress)
        val link = result.optString("webViewLink").trim()
        if (link.isBlank() || !link.startsWith("https://")) {
            throw DriveUploadException(
                "Unggahan selesai tetapi tautan berkas tidak diterima. " +
                    "Periksa folder Drive, lalu coba lagi."
            )
        }
        UploadedFile(
            name = result.optString("name").trim().ifBlank { picked.name },
            sizeBytes = result.optString("size").toLongOrNull() ?: picked.sizeBytes,
            webViewLink = link,
            mimeType = result.optString("mimeType").trim().ifBlank { picked.mimeType }
        )
    }

    private fun startResumableSession(
        picked: PickedFile,
        folderId: String,
        accessToken: String
    ): String {
        val url = URL(
            "https://www.googleapis.com/upload/drive/v3/files" +
                "?uploadType=resumable&fields=id,name,webViewLink,size,mimeType"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Upload-Content-Type", picked.mimeType)
            picked.sizeBytes?.let {
                setRequestProperty("X-Upload-Content-Length", it.toString())
            }
        }
        try {
            val metadata = uploadMetadataJson(picked.name, folderId)
                .toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(metadata.size)
            connection.outputStream.use { it.write(metadata) }
            val code = connection.responseCode
            if (code !in 200..299) throw friendlyHttpError(code)
            return connection.getHeaderField("Location")?.takeIf { it.isNotBlank() }
                ?: throw DriveUploadException(
                    "Sesi unggah Drive tidak dimulai. Coba lagi sebentar."
                )
        } catch (failure: DriveUploadException) {
            throw failure
        } catch (failure: IOException) {
            throw DriveUploadException(
                "Tidak bisa menghubungi Google Drive. Periksa koneksi, lalu coba lagi."
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun putFileBytes(
        context: Context,
        uri: Uri,
        picked: PickedFile,
        sessionUrl: String,
        onProgress: (sent: Long, total: Long) -> Unit
    ): JSONObject {
        val connection = (URL(sessionUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 30_000
            readTimeout = 120_000
            doOutput = true
            setRequestProperty("Content-Type", picked.mimeType)
            if (picked.sizeBytes != null) {
                setFixedLengthStreamingMode(picked.sizeBytes)
            } else {
                setChunkedStreamingMode(256 * 1024)
            }
        }
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw DriveUploadException(
                    "Berkas terpilih tidak bisa dibaca. Pilih berkas lain."
                )
            input.use { stream ->
                connection.outputStream.use { output ->
                    val buffer = ByteArray(256 * 1024)
                    var sent = 0L
                    var lastReported = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        sent += read
                        if (sent - lastReported >= 512 * 1024) {
                            lastReported = sent
                            onProgress(sent, picked.sizeBytes ?: -1L)
                        }
                    }
                    onProgress(sent, picked.sizeBytes ?: sent)
                }
            }
            val code = connection.responseCode
            if (code !in 200..299) throw friendlyHttpError(code)
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            return runCatching { JSONObject(text) }.getOrElse {
                throw DriveUploadException(
                    "Jawaban Google Drive tidak dikenali. Periksa folder Drive, " +
                        "lalu coba lagi."
                )
            }
        } catch (failure: DriveUploadException) {
            throw failure
        } catch (failure: IOException) {
            throw DriveUploadException(
                "Unggahan terputus di tengah jalan. Periksa koneksi, lalu coba lagi."
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun friendlyHttpError(code: Int): DriveUploadException =
        DriveUploadException(
            when (code) {
                401 -> "Izin Google Drive kedaluwarsa. Coba unggah lagi " +
                    "untuk memberi izin ulang."
                403 -> "Google menolak unggahan. Pastikan akun Google yang " +
                    "dipakai punya akses Editor ke folder bersama, lalu coba lagi."
                404 -> "Folder Drive bersama tidak ditemukan. Periksa tautan " +
                    "folder di Pengaturan Ruang Kerja."
                413 -> "Berkas terlalu besar untuk diunggah."
                in 500..599 -> "Google Drive sedang bermasalah. Coba lagi sebentar."
                else -> "Unggahan ditolak Google Drive. Coba lagi sebentar."
            }
        )
}
