package id.rhtech.musemulti

import id.rhtech.musemulti.ui.shortWeeklyResetText
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regresi bug "Sisa N%" melipat vertikal (11 Des 2026, alpha.8):
 * teks reset kuota yang panjang ("Weekly • Reset Batas mingguan diatur
 * ulang pada 18 Des") menjepit "Sisa 78%"/"Sisa 25%" hingga satu karakter
 * per baris di kartu akun Monitor. Perbaikan (alpha.9): baris memakai
 * weight + ellipsis untuk teks reset dan softWrap=false untuk "Sisa N%",
 * plus kalimat reset dipersingkat ke "Reset: <tanggal>" agar tanggalnya
 * tetap terlihat. Test ini mengunci perilaku pemendekannya.
 */
class MonitorResetTextTest {

    @Test
    fun `kalimat probe Indonesia dipersingkat ke tanggal`() {
        assertEquals("Reset: 18 Des", shortWeeklyResetText("Batas mingguan diatur ulang pada 18 Des"))
        assertEquals("Reset: 15 Des", shortWeeklyResetText("Batas mingguan diatur ulang pada 15 Des"))
    }

    @Test
    fun `kalimat Inggris dipersingkat ke tanggal`() {
        assertEquals("Reset: Dec 18", shortWeeklyResetText("Weekly limit resets on Dec 18"))
    }

    @Test
    fun `kosong tetap kosong`() {
        assertEquals("", shortWeeklyResetText(""))
        assertEquals("", shortWeeklyResetText("   "))
    }

    @Test
    fun `tanpa kata pengantar tanggal dipakai kalimat penuh`() {
        assertEquals("Reset 18 Des", shortWeeklyResetText("18 Des"))
        assertEquals(
            "Reset Batas mingguan diatur ulang 18 Des",
            shortWeeklyResetText("Batas mingguan diatur ulang 18 Des")
        )
    }
}
