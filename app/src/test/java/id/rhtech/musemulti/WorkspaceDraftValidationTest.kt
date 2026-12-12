package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regresi validasi draf Profil Owner inline di Pengaturan Ruang Kerja
 * (v3.0.0-alpha.12). Logika dipindah apa adanya dari OwnerScreen lama;
 * cabang mode kompatibel dihapus bersama modenya.
 */
class WorkspaceDraftValidationTest {

    private fun validDraft() = WorkspaceRecord(
        owner = OwnerRecord(
            callName = "Bos",
            displayName = "Rafiuddin",
            memberId = "owner"
        ),
        workspaceName = "Ruang Kerja",
        workspaceEnabled = true,
        supabaseUrl = "https://project-ref.supabase.co",
        publishableKey = "sb_publishable_contoh",
        driveFolderUrl = "https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUv"
    )

    @Test
    fun `draf valid lolos`() {
        assertNull(validateWorkspaceDraft(validDraft()))
    }

    @Test
    fun `panggilan kosong ditolak`() {
        val draft = validDraft().copy(
            owner = validDraft().owner.copy(callName = "  ")
        )
        assertEquals("Panggilan Owner wajib diisi.", validateWorkspaceDraft(draft))
    }

    @Test
    fun `id owner tidak valid ditolak`() {
        val draft = validDraft().copy(
            owner = validDraft().owner.copy(memberId = "Bos Besar!")
        )
        assertEquals(
            "ID Owner hanya boleh huruf kecil, angka, garis bawah, dan tanda hubung.",
            validateWorkspaceDraft(draft)
        )
    }

    @Test
    fun `nama ruang kosong ditolak`() {
        val draft = validDraft().copy(workspaceName = "")
        assertEquals("Nama Ruang Kerja wajib diisi.", validateWorkspaceDraft(draft))
    }

    @Test
    fun `url bukan https ditolak saat ruang kerja aktif`() {
        val draft = validDraft().copy(supabaseUrl = "project-ref.supabase.co")
        assertEquals(
            "Project URL Supabase harus diawali https://.",
            validateWorkspaceDraft(draft)
        )
    }

    @Test
    fun `kunci kosong ditolak saat ruang kerja aktif`() {
        val draft = validDraft().copy(publishableKey = "")
        assertEquals(
            "Publishable/anon key wajib diisi.",
            validateWorkspaceDraft(draft)
        )
    }

    @Test
    fun `tautan drive tidak dikenali ditolak`() {
        val draft = validDraft().copy(driveFolderUrl = "https://example.com/folder")
        assertEquals(
            "Tautan Folder Drive tidak dikenali. Tempel tautan folder Drive, " +
                "contoh: https://drive.google.com/drive/folders/<id folder>.",
            validateWorkspaceDraft(draft)
        )
    }

    @Test
    fun `ruang kerja nonaktif boleh tanpa url dan kunci`() {
        val draft = validDraft().copy(
            workspaceEnabled = false,
            supabaseUrl = "",
            publishableKey = "",
            driveFolderUrl = ""
        )
        assertNull(validateWorkspaceDraft(draft))
    }
}
