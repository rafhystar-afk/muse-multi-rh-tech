package id.rhtech.musemulti

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unggah Drive langsung (alpha.15): logika murni metadata unggah,
 * isi pesan kartu berkas, batas ukuran, dan parse ID folder dari
 * tautan yang dikonfigurasi di Pengaturan Ruang Kerja.
 */
class DriveUploadLogicTest {

    private val folderId = "1n36XqkbiUu2GV93F6IeF2TrmOTPT8o1W"

    @Test
    fun `id folder diparse dari tautan drive`() {
        assertEquals(
            folderId,
            TeamStore.driveFolderId(
                "https://drive.google.com/drive/folders/$folderId?usp=sharing"
            )
        )
        assertNull(TeamStore.driveFolderId(""))
        assertNull(TeamStore.driveFolderId("https://example.com/folder"))
    }

    @Test
    fun `metadata unggah berisi nama dan folder tujuan`() {
        val metadata = JSONObject(
            DriveUpload.uploadMetadataJson("laporan.pdf", folderId)
        )
        assertEquals("laporan.pdf", metadata.getString("name"))
        val parents = metadata.getJSONArray("parents")
        assertEquals(1, parents.length())
        assertEquals(folderId, parents.getString(0))
    }

    @Test
    fun `isi pesan memakai draf atau keterangan singkat`() {
        assertEquals("Berkas terlampir", DriveUpload.fileMessageBody(""))
        assertEquals("Berkas terlampir", DriveUpload.fileMessageBody("   "))
        assertEquals(
            "Ini laporannya @hulk",
            DriveUpload.fileMessageBody("  Ini laporannya @hulk  ")
        )
        assertTrue(DriveUpload.fileMessageBody("x".repeat(5000)).length == 5000)
        assertTrue(DriveUpload.fileMessageBody("x".repeat(150000)).length == 100000)
    }

    @Test
    fun `berkas melebihi batas ditolak dengan pesan jelas`() {
        assertNull(DriveUpload.tooLargeMessage(null))
        assertNull(DriveUpload.tooLargeMessage(1024))
        assertNull(DriveUpload.tooLargeMessage(DriveUpload.MAX_FILE_BYTES))
        val message = DriveUpload.tooLargeMessage(DriveUpload.MAX_FILE_BYTES + 1)
        assertNotNull(message)
        assertTrue(message!!.contains("terlalu besar"))
    }

    @Test
    fun `format ukuran berkas terbaca manusia`() {
        assertEquals("0 B", WorkspaceApi.formatFileSize(0))
        assertEquals("512 B", WorkspaceApi.formatFileSize(512))
        assertTrue(WorkspaceApi.formatFileSize(2_500_000).contains("MB"))
        assertTrue(
            WorkspaceApi.formatFileSize(DriveUpload.MAX_FILE_BYTES)
                .contains("200")
        )
    }

    @Test
    fun `scope drive adalah scope penuh yang terdokumentasi`() {
        assertEquals(
            "https://www.googleapis.com/auth/drive",
            DriveUpload.DRIVE_SCOPE
        )
    }
}
