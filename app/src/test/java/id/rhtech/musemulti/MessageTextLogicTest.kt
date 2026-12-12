package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.0.4: batas pesan 100.000 karakter, penghitung, pelipatan
 *  pesan panjang, dan galat backend lama. */
class MessageTextLogicTest {

    @Test
    fun limitIs100k() {
        assertEquals(100_000, MAX_MESSAGE_CHARS)
        assertTrue(canSendMessage("a".repeat(100_000)))
        assertFalse(canSendMessage("a".repeat(100_001)))
        assertFalse(canSendMessage("   "))
        assertTrue(canSendMessage("halo @loki"))
    }

    @Test
    fun counterOnlyNearLimit() {
        assertFalse(showMessageCounter(2_000))
        assertFalse(showMessageCounter(90_000))
        assertTrue(showMessageCounter(90_001))
        assertEquals(9_999, messageCharsRemaining(90_001))
        assertEquals("Sisa 9.999 karakter", messageCounterText(90_001))
        assertTrue(messageCounterText(100_500).contains("Melebihi batas"))
        assertTrue(messageCounterText(100_500).contains("500"))
    }

    @Test
    fun tooLongTextIsClear() {
        val text = messageTooLongText(120_000)
        assertTrue(text.contains("120.000"))
        assertTrue(text.contains("100.000"))
        assertTrue(text.contains("Draf"))
    }

    @Test
    fun longMessageCollapse() {
        assertFalse(isLongMessage("a".repeat(1_500)))
        assertTrue(isLongMessage("a".repeat(1_501)))
        val short = "pesan pendek @loki"
        assertEquals(short, collapsedMessagePreview(short))
        val long = ("kata ".repeat(400)).trim()
        val preview = collapsedMessagePreview(long)
        assertTrue(preview.length <= COLLAPSED_PREVIEW_CHARS + 1)
        assertTrue(preview.endsWith("…"))
        assertFalse(preview.dropLast(1).endsWith(" "))
    }

    @Test
    fun oldBackendLengthErrorGuidesMigration() {
        val guided = friendlySendError("Pesan harus 1-2000 karakter", 5_000)
        assertTrue(guided.contains("batas lama 2.000"))
        assertTrue(guided.contains("SQL"))
        assertTrue(guided.contains("Draf"))
        // Galat lain diteruskan apa adanya.
        assertEquals(
            "Token anggota ditolak",
            friendlySendError("Token anggota ditolak", 5_000)
        )
        // Pesan pendek yang ditolak bukan soal batas lama.
        assertEquals(
            "Pesan harus 1-2000 karakter",
            friendlySendError("Pesan harus 1-2000 karakter", 100)
        )
    }

    @Test
    fun migrationSqlIsShortAndComplete() {
        val sql = MESSAGE_LIMIT_MIGRATION_SQL
        assertTrue(sql.lines().size <= 14)
        assertTrue(sql.contains("drop constraint if exists messages_body_check"))
        assertTrue(sql.contains("between 1 and 100000"))
        assertTrue(sql.contains("mm_send_message"))
        assertTrue(sql.contains("mm_agent_send_message"))
        assertTrue(MESSAGE_LIMIT_UPDATE_NOTE.contains("100.000"))
        assertTrue(MESSAGE_LIMIT_UPDATE_NOTE.contains("SQL Editor"))
    }

    @Test
    fun workRulesMentionMaxChars() {
        assertTrue(WORKSPACE_WORK_RULES.contains("100.000 karakter"))
    }
}
