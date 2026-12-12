package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** alpha.16: keputusan izin mikrofon WebView + isi notifikasi unduhan. */
class VoiceDownloadLogicTest {

    @Test
    fun museOriginIsTrusted() {
        assertTrue(isTrustedMuseOrigin("https://muse.ai"))
        assertTrue(isTrustedMuseOrigin("https://www.muse.ai/chat"))
        assertTrue(isTrustedMuseOrigin("https://api.muse.ai:443"))
    }

    @Test
    fun otherOriginsAreNotTrusted() {
        assertFalse(isTrustedMuseOrigin("https://evil.example"))
        assertFalse(isTrustedMuseOrigin("https://muse.ai.evil.example"))
        assertFalse(isTrustedMuseOrigin("https://notmuse.ai"))
        assertFalse(isTrustedMuseOrigin("http://muse.ai"))
        assertFalse(isTrustedMuseOrigin(null))
        assertFalse(isTrustedMuseOrigin(""))
    }

    @Test
    fun audioGrantedWhenRuntimePermissionAlreadyGranted() {
        assertEquals(
            MicPermissionDecision.GRANT,
            decideMicPermission(
                "https://muse.ai",
                listOf(WEB_RESOURCE_AUDIO_CAPTURE),
                audioPermissionGranted = true
            )
        )
    }

    @Test
    fun audioRequestsRuntimePermissionWhenNotGranted() {
        assertEquals(
            MicPermissionDecision.REQUEST_RUNTIME_PERMISSION,
            decideMicPermission(
                "https://muse.ai",
                listOf(WEB_RESOURCE_AUDIO_CAPTURE),
                audioPermissionGranted = false
            )
        )
    }

    @Test
    fun mixedAudioVideoStillServesAudioOnly() {
        // Keputusan GRANT berarti hanya resource audio yang diberikan
        // ke WebView (lihat onPermissionRequest); kamera tidak ikut.
        assertEquals(
            MicPermissionDecision.GRANT,
            decideMicPermission(
                "https://muse.ai",
                listOf(WEB_RESOURCE_AUDIO_CAPTURE, WEB_RESOURCE_VIDEO_CAPTURE),
                audioPermissionGranted = true
            )
        )
    }

    @Test
    fun videoOnlyAndForeignOriginAreDenied() {
        assertEquals(
            MicPermissionDecision.DENY,
            decideMicPermission(
                "https://muse.ai",
                listOf(WEB_RESOURCE_VIDEO_CAPTURE),
                audioPermissionGranted = true
            )
        )
        assertEquals(
            MicPermissionDecision.DENY,
            decideMicPermission(
                "https://evil.example",
                listOf(WEB_RESOURCE_AUDIO_CAPTURE),
                audioPermissionGranted = true
            )
        )
        assertEquals(
            MicPermissionDecision.DENY,
            decideMicPermission("https://muse.ai", emptyList(), audioPermissionGranted = true)
        )
    }

    @Test
    fun downloadSuccessNotificationContent() {
        val content = downloadNotificationContent("laporan.pdf", success = true)
        assertEquals("Unduhan selesai", content.title)
        assertTrue(content.text.contains("laporan.pdf"))
    }

    @Test
    fun downloadFailureNotificationContent() {
        val content = downloadNotificationContent("laporan.pdf", success = false)
        assertEquals("Unduhan gagal", content.title)
        assertTrue(content.text.contains("laporan.pdf"))
        // Nama kosong tidak menghasilkan notifikasi aneh.
        assertTrue(downloadNotificationContent("  ", success = true).text.contains("Berkas"))
    }

    @Test
    fun imageMimeDetection() {
        assertTrue(isImageMime("image/jpeg"))
        assertTrue(isImageMime("image/png"))
        assertTrue(isImageMime("image/webp"))
        assertTrue(isImageMime("image/gif"))
        assertTrue(isImageMime("IMAGE/JPEG"))
        assertFalse(isImageMime("application/pdf"))
        assertFalse(isImageMime("image/svg+xml"))
        assertFalse(isImageMime(null))
        assertFalse(isImageMime(""))
    }

    @Test
    fun driveFileIdExtraction() {
        assertEquals(
            "1AbC_dEf-234567890",
            driveFileIdFromUrl("https://drive.google.com/file/d/1AbC_dEf-234567890/view?usp=drivesdk")
        )
        assertEquals(
            "1AbC_dEf-234567890",
            driveFileIdFromUrl("https://drive.google.com/open?id=1AbC_dEf-234567890")
        )
        assertEquals(
            "1AbC_dEf-234567890",
            driveFileIdFromUrl("https://drive.google.com/uc?id=1AbC_dEf-234567890&export=download")
        )
        assertEquals(null, driveFileIdFromUrl("https://example.com/foto.jpg"))
        assertEquals(null, driveFileIdFromUrl(null))
        assertEquals(null, driveFileIdFromUrl(""))
    }

    @Test
    fun driveMediaUrlBuilding() {
        assertEquals(
            "https://www.googleapis.com/drive/v3/files/abc123?alt=media",
            driveMediaUrl("abc123")
        )
    }
}
