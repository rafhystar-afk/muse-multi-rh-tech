package id.rhtech.musemulti

/**
 * Logika murni alpha.16 (tanpa dependensi Android agar bisa diuji di JVM):
 * keputusan izin mikrofon WebView dan isi notifikasi unduhan.
 */

/** Nilai PermissionRequest.RESOURCE_AUDIO_CAPTURE di Android WebView. */
const val WEB_RESOURCE_AUDIO_CAPTURE = "android.webkit.resource.AUDIO_CAPTURE"

/** Nilai PermissionRequest.RESOURCE_VIDEO_CAPTURE (tidak pernah diberikan). */
const val WEB_RESOURCE_VIDEO_CAPTURE = "android.webkit.resource.VIDEO_CAPTURE"

enum class MicPermissionDecision {
    /** Berikan akses audio ke WebView sekarang. */
    GRANT,

    /** Tolak permintaan WebView (origin/resource tidak diizinkan). */
    DENY,

    /** Minta izin RECORD_AUDIO ke pengguna dulu, lalu putuskan. */
    REQUEST_RUNTIME_PERMISSION
}

/**
 * Origin hanya dipercaya bila https dan host-nya muse.ai atau
 * subdomainnya. Parsing manual (tanpa android.net.Uri) agar murni.
 */
fun isTrustedMuseOrigin(origin: String?): Boolean {
    val raw = origin?.trim().orEmpty()
    if (!raw.startsWith("https://", ignoreCase = true)) return false
    val host = raw.substringAfter("://")
        .substringBefore('/')
        .substringBefore(':')
        .substringBefore('?')
        .substringBefore('#')
        .lowercase()
    return host == "muse.ai" || host.endsWith(".muse.ai")
}

/**
 * Keputusan untuk WebChromeClient.onPermissionRequest:
 * - hanya origin muse.ai yang boleh meminta mikrofon;
 * - hanya resource audio yang diberikan (kamera tidak dalam cakupan,
 *   permintaan campuran audio+video hanya mendapat audionya);
 * - bila izin runtime belum diberikan, minta dulu ke pengguna.
 */
fun decideMicPermission(
    origin: String?,
    resources: List<String>,
    audioPermissionGranted: Boolean
): MicPermissionDecision {
    if (!isTrustedMuseOrigin(origin)) return MicPermissionDecision.DENY
    if (WEB_RESOURCE_AUDIO_CAPTURE !in resources) return MicPermissionDecision.DENY
    return if (audioPermissionGranted) {
        MicPermissionDecision.GRANT
    } else {
        MicPermissionDecision.REQUEST_RUNTIME_PERMISSION
    }
}

/** Isi notifikasi unduhan (judul + teks) dalam Bahasa Indonesia. */
data class DownloadNotificationContent(val title: String, val text: String)

fun downloadNotificationContent(fileName: String, success: Boolean): DownloadNotificationContent {
    val name = fileName.trim().ifBlank { "Berkas" }
    return if (success) {
        DownloadNotificationContent(
            title = "Unduhan selesai",
            text = "$name tersimpan di folder Unduhan. Ketuk untuk membuka."
        )
    } else {
        DownloadNotificationContent(
            title = "Unduhan gagal",
            text = "$name tidak berhasil diunduh. Coba lagi dari muse.ai."
        )
    }
}
