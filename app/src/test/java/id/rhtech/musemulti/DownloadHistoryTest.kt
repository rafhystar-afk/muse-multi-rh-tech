package id.rhtech.musemulti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regresi daftar "Unduhan" dalam aplikasi (alpha.10): DownloadRecord
 * diserialisasi ke JSON saat dicatat dan dibaca kembali saat daftar
 * dibuka. Test ini mengunci round-trip JSON untuk unduhan blob
 * (URI MediaStore) maupun unduhan https biasa (ID DownloadManager),
 * serta perilaku data rusak (entri tanpa nama ditolak).
 */
class DownloadHistoryTest {

    @Test
    fun `unduhan blob round-trip JSON`() {
        val record = DownloadRecord(
            id = "rec-1",
            name = "laporan.pdf",
            sizeBytes = 123456L,
            mime = "application/pdf",
            finishedAtEpochMs = 1765500000000L,
            uriString = "content://media/external/downloads/42",
            downloadManagerId = null
        )
        val parsed = DownloadRecord.fromJson(record.toJson())
        assertEquals(record, parsed)
    }

    @Test
    fun `unduhan DownloadManager round-trip JSON`() {
        val record = DownloadRecord(
            id = "rec-2",
            name = "video.mp4",
            sizeBytes = 0L,
            mime = "video/mp4",
            finishedAtEpochMs = 1765500000000L,
            uriString = null,
            downloadManagerId = 987L
        )
        val parsed = DownloadRecord.fromJson(record.toJson())
        assertEquals(record, parsed)
    }

    @Test
    fun `entri tanpa nama ditolak`() {
        val raw = JSONObject()
            .put("id", "rec-3")
            .put("name", "")
            .put("sizeBytes", 10L)
        assertNull(DownloadRecord.fromJson(raw))
    }

    @Test
    fun `field lama tanpa downloadManagerId tetap terbaca`() {
        val raw = JSONObject()
            .put("id", "rec-4")
            .put("name", "lama.txt")
            .put("sizeBytes", 5L)
            .put("mime", "text/plain")
            .put("finishedAtEpochMs", 1000L)
        val parsed = DownloadRecord.fromJson(raw)
        assertEquals("lama.txt", parsed?.name)
        assertNull(parsed?.downloadManagerId)
        assertNull(parsed?.uriString)
    }
}
