package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regresi field Tautan Folder Drive di hub "Pengaturan Ruang Kerja"
 * (12 Des 2026, alpha.11): field itu memakai TeamStore.driveFolderId
 * untuk validasi dan driveFolderWebUrl untuk "Uji folder" — logika yang
 * sama dengan Profil Owner (alpha.15). Test ini mengunci perilaku
 * parsing-nya: tautan folder penuh, ID polos, dan penolakan masukan
 * yang tidak dikenali.
 */
class DriveFolderLinkTest {

    private val folderId = "1n36XqkbiUu2GV93F6IeF2TrmOTPT8o1W"
    private val folderUrl = "https://drive.google.com/drive/folders/$folderId"

    @Test
    fun `tautan folder penuh menghasilkan id`() {
        assertEquals(folderId, TeamStore.driveFolderId(folderUrl))
        assertEquals(
            folderId,
            TeamStore.driveFolderId("$folderUrl?usp=sharing")
        )
    }

    @Test
    fun `id polos diterima apa adanya`() {
        assertEquals(folderId, TeamStore.driveFolderId(folderId))
        assertEquals(folderId, TeamStore.driveFolderId("  $folderId  "))
    }

    @Test
    fun `kosong dan tautan bukan folder ditolak`() {
        assertNull(TeamStore.driveFolderId(""))
        assertNull(TeamStore.driveFolderId("   "))
        assertNull(TeamStore.driveFolderId("https://drive.google.com/drive/folders/"))
        assertNull(TeamStore.driveFolderId("https://example.com/abc"))
        assertNull(TeamStore.driveFolderId("id-terlalu-pendek"))
    }

    @Test
    fun `tautan web kanonis dibangun dari id`() {
        assertEquals(folderUrl, TeamStore.driveFolderWebUrl(folderUrl))
        assertEquals(folderUrl, TeamStore.driveFolderWebUrl(folderId))
        assertNull(TeamStore.driveFolderWebUrl(""))
        assertNull(TeamStore.driveFolderWebUrl("https://example.com/abc"))
    }
}
