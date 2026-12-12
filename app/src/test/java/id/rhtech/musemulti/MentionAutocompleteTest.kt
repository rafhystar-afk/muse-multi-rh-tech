package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Panggilan @mention di composer (alpha.15): mengetik "@" membuka
 * saran anggota, ketuk menyisipkan "@id " menggantikan teks parsial.
 */
class MentionAutocompleteTest {

    private val members = listOf(
        MemberRecord("owner", "Rafiuddin", "Owner", "#EAB308", true),
        MemberRecord("hulk", "HULK", "Agent", "#1F9D55", false),
        MemberRecord("kapten", "KAPTEN", "Agent", "#B87314", false),
        MemberRecord("loki", "LOKI", "Agent", "#2F7CF6", false),
        MemberRecord("thor", "THOR", "Agent", "#EC6619", false)
    )

    @Test
    fun `mengetik at di awal memicu saran kosong`() {
        val query = activeMentionQuery("@", 1)
        assertEquals(MentionQuery(0, ""), query)
    }

    @Test
    fun `query parsial sesudah spasi terdeteksi`() {
        val text = "Halo @hu"
        assertEquals(MentionQuery(5, "hu"), activeMentionQuery(text, text.length))
    }

    @Test
    fun `kursor di tengah mention memakai teks sebelum kursor`() {
        val text = "@hulk siap"
        assertEquals(MentionQuery(0, "hu"), activeMentionQuery(text, 3))
    }

    @Test
    fun `alamat email tidak memicu saran`() {
        val text = "kirim ke bos@contoh"
        assertNull(activeMentionQuery(text, text.length))
    }

    @Test
    fun `tanpa at tidak ada saran`() {
        assertNull(activeMentionQuery("halo semua", 10))
        assertNull(activeMentionQuery("", 0))
    }

    @Test
    fun `spasi sesudah mention menutup saran`() {
        val text = "@hulk "
        assertNull(activeMentionQuery(text, text.length))
    }

    @Test
    fun `filter cocok id dan nama tanpa owner`() {
        assertEquals(
            listOf("hulk", "kapten", "loki", "thor"),
            filterMentionMembers(members, "", "owner").map { it.id }
        )
        assertEquals(
            listOf("kapten"),
            filterMentionMembers(members, "kap", "owner").map { it.id }
        )
        assertEquals(
            listOf("thor"),
            filterMentionMembers(members, "THO", "owner").map { it.id }
        )
        assertEquals(
            emptyList<String>(),
            filterMentionMembers(members, "rafi", "owner").map { it.id }
        )
    }

    @Test
    fun `sisipkan mention menggantikan parsial dan kursor sesudahnya`() {
        val (text, cursor) = applyMention("Halo @hu", MentionQuery(5, "hu"), "hulk")
        assertEquals("Halo @hulk ", text)
        assertEquals(text.length, cursor)
    }

    @Test
    fun `sisipkan mention di tengah mempertahankan sisa teks`() {
        val (text, cursor) = applyMention(
            "@lo tolong cek", MentionQuery(0, "lo"), "loki"
        )
        assertEquals("@loki  tolong cek", text)
        assertEquals(6, cursor)
    }
}
