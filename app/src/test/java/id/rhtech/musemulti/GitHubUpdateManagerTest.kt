package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regresi bug false update (11 Des 2026, alpha.7):
 * rilis terbaru v3.0.0-alpha.7 — persis versi yang terpasang — ditawarkan
 * sebagai update hantu "v3.0.0-alpha.7 -> v3.0.0", karena
 * extractNumericVersion membuang akhiran "-alpha.7" sehingga tag
 * "v3.0.0-alpha.7" dibandingkan sebagai stabil "3.0.0".
 * Perbaikan: bandingkan versi LENGKAP (normalizeTagVersion) + normalisasi
 * catatan rilis (normalizeReleaseNotes). isNewerVersion tidak diubah.
 */
class GitHubUpdateManagerTest {

    /** Jalur keputusan persis seperti checkForUpdate: normalisasi tag
     * lalu bandingkan dengan versi terpasang. */
    private fun isUpdateAvailable(latestTag: String, installedVersion: String): Boolean {
        return GitHubUpdateManager.isNewerVersion(
            GitHubUpdateManager.normalizeTagVersion(latestTag),
            installedVersion
        )
    }

    // (a) Terpasang alpha.7, rilis terbaru v3.0.0-alpha.7 -> UpToDate.
    @Test
    fun sameAlphaVersionIsNotAnUpdate() {
        assertFalse(isUpdateAvailable("v3.0.0-alpha.7", "3.0.0-alpha.7"))
        assertFalse(isUpdateAvailable("3.0.0-alpha.7", "3.0.0-alpha.7"))
    }

    // (b) Terpasang alpha.7, rilis terbaru v3.0.0-alpha.8 -> Available.
    @Test
    fun nextAlphaVersionIsAnUpdate() {
        assertTrue(isUpdateAvailable("v3.0.0-alpha.8", "3.0.0-alpha.7"))
        assertFalse(isUpdateAvailable("v3.0.0-alpha.7", "3.0.0-alpha.8"))
    }

    // (c) Terpasang alpha.7, rilis stabil 3.0.0 -> Available.
    @Test
    fun stableReleaseIsNewerThanAlpha() {
        assertTrue(isUpdateAvailable("v3.0.0", "3.0.0-alpha.7"))
        assertTrue(isUpdateAvailable("3.0.0", "3.0.0-alpha.7"))
    }

    // (d) Terpasang alpha.8, rilis terbaru v3.0.0-alpha.7 -> UpToDate.
    @Test
    fun olderAlphaVersionIsNotAnUpdate() {
        assertFalse(isUpdateAvailable("v3.0.0-alpha.7", "3.0.0-alpha.8"))
        assertFalse(isUpdateAvailable("v3.0.0-alpha.8", "3.0.0-alpha.8"))
    }

    // (f) v4.0.0 stabil lebih baru dari alpha terakhir v3.0.0-alpha.18;
    // terpasang 4.0.0 tidak ditawari update hantu.
    @Test
    fun v4StableIsNewerThanLastAlpha() {
        assertTrue(isUpdateAvailable("v4.0.0", "3.0.0-alpha.18"))
        assertFalse(isUpdateAvailable("v4.0.0", "4.0.0"))
        assertFalse(isUpdateAvailable("v3.0.0-alpha.18", "4.0.0"))
    }

    // (g) v4.0.1 (koreksi logo Desain 7) lebih baru dari v4.0.0;
    // terpasang 4.0.1 tidak ditawari update hantu.
    @Test
    fun v401IsNewerThanV400() {
        assertTrue(isUpdateAvailable("v4.0.1", "4.0.0"))
        assertFalse(isUpdateAvailable("v4.0.1", "4.0.1"))
        assertFalse(isUpdateAvailable("v4.0.0", "4.0.1"))
    }

    // (h) v4.0.2 (notifikasi Ruang Kerja) lebih baru dari v4.0.1;
    // terpasang 4.0.2 tidak ditawari update hantu.
    @Test
    fun v402IsNewerThanV401() {
        assertTrue(isUpdateAvailable("v4.0.2", "4.0.1"))
        assertFalse(isUpdateAvailable("v4.0.2", "4.0.2"))
        assertFalse(isUpdateAvailable("v4.0.1", "4.0.2"))
    }

    // (i) v4.0.3 (Tugas minimalis) lebih baru dari v4.0.2;
    // terpasang 4.0.3 tidak ditawari update hantu.
    @Test
    fun v403IsNewerThanV402() {
        assertTrue(isUpdateAvailable("v4.0.3", "4.0.2"))
        assertFalse(isUpdateAvailable("v4.0.3", "4.0.3"))
        assertFalse(isUpdateAvailable("v4.0.2", "4.0.3"))
    }

    // (j) v4.0.4 (batas pesan 100.000) lebih baru dari v4.0.3;
    // terpasang 4.0.4 tidak ditawari update hantu.
    @Test
    fun v404IsNewerThanV403() {
        assertTrue(isUpdateAvailable("v4.0.4", "4.0.3"))
        assertFalse(isUpdateAvailable("v4.0.4", "4.0.4"))
        assertFalse(isUpdateAvailable("v4.0.3", "4.0.4"))
    }

    // (k) v4.0.5 (kehadiran + notifikasi akun) lebih baru dari
    // v4.0.4; terpasang 4.0.5 tidak ditawari update hantu.
    @Test
    fun v405IsNewerThanV404() {
        assertTrue(isUpdateAvailable("v4.0.5", "4.0.4"))
        assertFalse(isUpdateAvailable("v4.0.5", "4.0.5"))
        assertFalse(isUpdateAvailable("v4.0.4", "4.0.5"))
    }

    // v4.0.6 (header Ruang Kerja dikembalikan) lebih baru dari
    // v4.0.5; terpasang 4.0.6 tidak ditawari update hantu.
    @Test
    fun v406IsNewerThanV405() {
        assertTrue(isUpdateAvailable("v4.0.6", "4.0.5"))
        assertFalse(isUpdateAvailable("v4.0.6", "4.0.6"))
        assertFalse(isUpdateAvailable("v4.0.5", "4.0.6"))
    }

    // Penomoran diulang dari v4.0.5 (13 Des 2026): build gelembung
    // bertahap memakai versionName 4.0.5 dengan versionCode 40008.
    // Keputusan update memakai versionCode, jadi ponsel di 4.0.7
    // (40007) melihatnya sebagai update dan yang sudah memasangnya
    // (40008) tidak ditawari update hantu.
    @Test
    fun renumberedV405UsesVersionCode() {
        assertTrue(
            GitHubUpdateManager.isUpdateAvailable("4.0.5", 40008L, "4.0.7", 40007L)
        )
        assertFalse(
            GitHubUpdateManager.isUpdateAvailable("4.0.5", 40008L, "4.0.5", 40008L)
        )
        assertFalse(
            GitHubUpdateManager.isUpdateAvailable("4.0.5", 40008L, "4.0.5", 40009L)
        )
        assertEquals(
            40008L,
            GitHubUpdateManager.parseReleaseVersionCode("catatan\nversionCode: 40008\n")
        )
        assertEquals(0L, GitHubUpdateManager.parseReleaseVersionCode("tanpa penanda"))
        // Tanpa penanda versionCode, kembali ke versionName.
        assertTrue(
            GitHubUpdateManager.isUpdateAvailable("4.0.6", 0L, "4.0.5", 40008L)
        )
        assertFalse(
            GitHubUpdateManager.isUpdateAvailable("4.0.5", 0L, "4.0.5", 40008L)
        )
    }

    @Test
    fun normalizeTagVersionKeepsAlphaSuffix() {
        assertEquals("3.0.0-alpha.7", GitHubUpdateManager.normalizeTagVersion("v3.0.0-alpha.7"))
        assertEquals("3.0.0-alpha.8", GitHubUpdateManager.normalizeTagVersion("  v3.0.0-alpha.8 "))
        assertEquals("3.0.0", GitHubUpdateManager.normalizeTagVersion("v3.0.0"))
        assertEquals("3.0.0-alpha.8", GitHubUpdateManager.normalizeTagVersion("V3.0.0-alpha.8"))
        assertEquals("3.0.0-alpha.8", GitHubUpdateManager.normalizeTagVersion("3.0.0-alpha.8"))
    }

    // (e) body rilis JSON null / kosong / string "null" -> tidak ada
    // teks "null" di dialog (kotak catatan disembunyikan UI bila kosong).
    @Test
    fun normalizeReleaseNotesTreatsNullAsEmpty() {
        assertEquals("", GitHubUpdateManager.normalizeReleaseNotes(null))
        assertEquals("", GitHubUpdateManager.normalizeReleaseNotes("null"))
        assertEquals("", GitHubUpdateManager.normalizeReleaseNotes("NULL"))
        assertEquals("", GitHubUpdateManager.normalizeReleaseNotes("   "))
        assertEquals("", GitHubUpdateManager.normalizeReleaseNotes("  null  "))
    }

    @Test
    fun normalizeReleaseNotesKeepsRealNotes() {
        assertEquals(
            "Perbaikan bug pemeriksa update.",
            GitHubUpdateManager.normalizeReleaseNotes("  Perbaikan bug pemeriksa update.  ")
        )
    }
}
