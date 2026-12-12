package id.rhtech.musemulti

import id.rhtech.musemulti.ui.HomeTab
import id.rhtech.musemulti.ui.returnTabForOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kembali dari profil agent mendarat di tab asal (alpha.14). */
class NavigationReturnTest {

    @Test
    fun `dari ruang kerja kembali ke ruang kerja`() {
        assertEquals(HomeTab.WORKSPACE, returnTabForOrigin(HomeTab.WORKSPACE))
    }

    @Test
    fun `dari beranda kembali ke beranda`() {
        assertEquals(HomeTab.ACCOUNTS, returnTabForOrigin(HomeTab.ACCOUNTS))
        assertEquals(HomeTab.ACCOUNTS, returnTabForOrigin(HomeTab.BERANDA))
    }

    @Test
    fun `asal lain dipertahankan apa adanya`() {
        assertEquals(HomeTab.MONITOR, returnTabForOrigin(HomeTab.MONITOR))
        assertEquals(HomeTab.SESSIONS, returnTabForOrigin(HomeTab.SESSIONS))
        assertEquals(HomeTab.TASKS, returnTabForOrigin(HomeTab.TASKS))
    }

    @Test
    fun `scroll tersimpan tidak ditimpa saat kembali dari profil`() {
        // Kembali dari profil: pesan terakhir sama, posisi scroll di
        // tengah -> jangan gulir otomatis.
        assertFalse(shouldAutoScrollWorkspace(18L, 18L, 7))
        // Pesan baru tiba -> gulir ke bawah.
        assertTrue(shouldAutoScrollWorkspace(18L, 19L, 7))
        // Masuk pertama dari atas -> gulir ke pesan terakhir.
        assertTrue(shouldAutoScrollWorkspace(null, 18L, 0))
        // Muatan pertama dengan posisi tersimpan -> pertahankan.
        assertFalse(shouldAutoScrollWorkspace(null, 18L, 7))
    }
}
