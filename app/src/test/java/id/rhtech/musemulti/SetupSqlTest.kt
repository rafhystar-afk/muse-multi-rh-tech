package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Salin SQL penyiapan (alpha.14): salinan harus LENGKAP — seluruh
 * 1.328 baris aset, berakhir dengan select "backend siap", placeholder
 * terganti hash 64 hex, tanpa pemotongan.
 */
class SetupSqlTest {

    private fun assetText(): String {
        val candidates = listOf(
            File("src/main/assets/supabase_setup.sql"),
            File("app/src/main/assets/supabase_setup.sql")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("aset supabase_setup.sql tidak ditemukan dari ${File(".").absolutePath}")
        return file.readBytes().toString(Charsets.UTF_8)
    }

    @Test
    fun `sql hasil render lengkap sama barisnya dengan aset`() {
        val asset = assetText()
        val hash = "a".repeat(64)
        val sql = renderSetupSql(asset, hash)
        assertEquals(1328, setupSqlLineCount(asset))
        assertEquals(setupSqlLineCount(asset), setupSqlLineCount(sql))
        assertTrue(sql.trimEnd().endsWith(SETUP_SQL_LAST_LINE))
        assertFalse(sql.contains("__BOOTSTRAP_HASH__"))
        assertTrue(sql.contains(hash))
        // v4.0.4: batas pesan 100.000 + blok migrasi idempoten.
        assertTrue(asset.contains("char_length(body) between 1 and 100000"))
        assertTrue(asset.contains("messages_body_check"))
        assertTrue(asset.contains("Pesan harus 1-100000 karakter"))
        assertFalse(asset.contains("char_length(body) between 1 and 2000"))
        // v4.0.5: snapshot mengembalikan status aktivitas anggota.
        assertTrue(asset.contains("'status_text', coalesce(s.status_text, '')"))
        assertTrue(asset.contains("'status_updated_at', s.updated_at"))
        // Tidak terpotong: panjang hanya berubah sebesar selisih
        // placeholder -> hash pada setiap kemunculan.
        val occurrences = asset.split("__BOOTSTRAP_HASH__").size - 1
        assertTrue(occurrences >= 1)
        assertEquals(
            asset.length + occurrences * (64 - "__BOOTSTRAP_HASH__".length),
            sql.length
        )
    }

    @Test
    fun `hitung baris dan format angka Indonesia`() {
        assertEquals(0, setupSqlLineCount(""))
        assertEquals(1, setupSqlLineCount("select 1;"))
        assertEquals(2, setupSqlLineCount("a\nb\n"))
        assertEquals(2, setupSqlLineCount("a\nb"))
        assertEquals("1.303", formatCountId(1303))
        assertEquals("42", formatCountId(42))
    }

    @Test
    fun `urutan tumpukan profil owner dulu lalu nama`() {
        val members = listOf(
            MemberRecord("thor", "THOR", "Agent", "#EC6619", false),
            MemberRecord("owner", "Rafiuddin", "Owner", "#EAB308", true),
            MemberRecord("hulk", "HULK", "Agent", "#1F9D55", false),
            MemberRecord("kapten", "KAPTEN", "Agent", "#B87314", false)
        )
        assertEquals(
            listOf("owner", "hulk", "kapten", "thor"),
            orderedMembersForStack(members).map { it.id }
        )
    }

    @Test
    fun `indikator aktif dropdown hanya untuk aktivitas 5 menit terakhir`() {
        val format = java.text.SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US
        ).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        val now = System.currentTimeMillis()
        val recent = format.format(java.util.Date(now - 60_000L))
        val stale = format.format(java.util.Date(now - 30 * 60_000L))
        assertTrue(WorkspaceApi.isRecentlyActive(recent, withinMinutes = 5L))
        assertFalse(WorkspaceApi.isRecentlyActive(stale, withinMinutes = 5L))
        assertFalse(WorkspaceApi.isRecentlyActive("", withinMinutes = 5L))
        assertFalse(WorkspaceApi.isRecentlyActive("null", withinMinutes = 5L))
    }
}
