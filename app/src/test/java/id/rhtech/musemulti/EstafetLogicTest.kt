package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.1.0: kutipan balasan + mesin estafet antar-agent. */
class EstafetLogicTest {

    private fun message(id: Long, memberId: String, body: String) =
        MessageRecord(id = id, memberId = memberId, body = body, createdAt = "")

    private fun state(
        stepIndex: Int = 0,
        lastProcessed: Long = 100L,
        stepStartedAtMs: Long = 1_000_000L,
        pausedSinceMs: Long = 0L,
        timeoutMinutes: Int = 10
    ) = EstafetState(
        sequenceIds = listOf("loki", "thor", "kapten"),
        sequenceNames = listOf("LOKI", "THOR", "KAPTEN"),
        stepIndex = stepIndex,
        instruction = "Buat drafnya",
        followUp = EstafetLogic.DEFAULT_FOLLOW_UP,
        timeoutMinutes = timeoutMinutes,
        stepStartedAtMs = stepStartedAtMs,
        lastProcessedMessageId = lastProcessed,
        startedAtMs = stepStartedAtMs,
        pausedSinceMs = pausedSinceMs
    )

    // --- kutipan balasan ---

    @Test
    fun replyBodyEmbedsQuoteFirstLine() {
        val body = ReplyQuoteLogic.buildReplyBody(
            "loki", "Nilai XI sudah saya sesuaikan.", "Baik, lanjutkan."
        )
        assertEquals(
            "> Membalas @loki: \"Nilai XI sudah saya sesuaikan.\"\n" +
                "Baik, lanjutkan.",
            body
        )
    }

    @Test
    fun quoteParsesBackAndPlainMessagesUntouched() {
        val body = ReplyQuoteLogic.buildReplyBody(
            "thor", "Video selesai.", "Mantap."
        )
        val parsed = ReplyQuoteLogic.parse(body)
        assertEquals("thor", parsed?.first?.memberId)
        assertEquals("Video selesai.", parsed?.first?.excerpt)
        assertEquals("Mantap.", parsed?.second)
        assertNull(ReplyQuoteLogic.parse("Pesan biasa tanpa kutipan"))
        assertNull(ReplyQuoteLogic.parse("> kutipan markdown biasa"))
        assertNull(ReplyQuoteLogic.parse(""))
    }

    @Test
    fun excerptIsSingleLineQuotelessAndTruncated() {
        val long = "baris satu\nbaris \"dua\" " + "x".repeat(300)
        val excerpt = ReplyQuoteLogic.excerptOf(long)
        assertTrue(!excerpt.contains("\n"))
        assertTrue(!excerpt.contains("\""))
        assertTrue(excerpt.length <= ReplyQuoteLogic.MAX_EXCERPT_CHARS)
        assertTrue(excerpt.endsWith("\u2026"))
    }

    @Test
    fun excerptStripsExistingQuote() {
        val quoted = ReplyQuoteLogic.buildReplyBody(
            "loki", "Isi asli", "Balasan pertama"
        )
        assertEquals("Balasan pertama", ReplyQuoteLogic.excerptOf(quoted))
    }

    // --- validasi urutan ---

    @Test
    fun sequenceValidation() {
        assertNull(
            EstafetLogic.validateSequence(listOf("loki", "thor"), "owner")
        )
        assertTrue(
            EstafetLogic.validateSequence(listOf("loki"), "owner") != null
        )
        assertTrue(
            EstafetLogic.validateSequence(
                listOf("a", "b", "c", "d", "e", "f", "g"), "owner"
            ) != null
        )
        assertTrue(
            EstafetLogic.validateSequence(
                listOf("loki", "loki"), "owner"
            ) != null
        )
        assertTrue(
            EstafetLogic.validateSequence(
                listOf("owner", "loki"), "owner"
            ) != null
        )
    }

    // --- mesin estafet ---

    @Test
    fun waitsWithoutReply() {
        val decision = EstafetLogic.evaluate(
            state(), emptyList(), emptySet(),
            hasNewPendingDecision = false, nowMs = 1_060_000L
        )
        assertEquals(EstafetDecision.Wait, decision)
    }

    @Test
    fun advancesOnCurrentAgentReplyOnly() {
        val messages = listOf(
            message(101, "owner", "pesan owner sendiri"),
            message(102, "thor", "agent lain duluan"),
            message(103, "loki", "hasil langkah satu"),
            message(104, "loki", "pesan kedua loki")
        )
        val decision = EstafetLogic.evaluate(
            state(), messages, emptySet(),
            hasNewPendingDecision = false, nowMs = 1_060_000L
        )
        assertTrue(decision is EstafetDecision.Advance)
        assertEquals(103L, (decision as EstafetDecision.Advance).reply.id)
    }

    @Test
    fun ignoresOldAndRetractedReplies() {
        val messages = listOf(
            message(100, "loki", "pesan lama sebelum langkah"),
            message(101, "loki", "sudah ditarik")
        )
        val decision = EstafetLogic.evaluate(
            state(), messages, setOf(101L),
            hasNewPendingDecision = false, nowMs = 1_060_000L
        )
        assertEquals(EstafetDecision.Wait, decision)
    }

    @Test
    fun dedupeAfterClaimingReply() {
        // Sesudah balasan 103 diklaim (lastProcessed maju), pemeriksaan
        // ulang dengan pesan yang sama tidak memicu langkah lagi untuk
        // agent yang sama; mesin kini menunggu agent berikutnya.
        val advanced = state(stepIndex = 1, lastProcessed = 103L)
        val messages = listOf(message(103, "loki", "hasil langkah satu"))
        val decision = EstafetLogic.evaluate(
            advanced, messages, emptySet(),
            hasNewPendingDecision = false, nowMs = 1_120_000L
        )
        assertEquals(EstafetDecision.Wait, decision)
    }

    @Test
    fun finishesOnLastAgentReply() {
        val decision = EstafetLogic.evaluate(
            state(stepIndex = 2),
            listOf(message(150, "kapten", "selesai semua")),
            emptySet(),
            hasNewPendingDecision = false, nowMs = 1_060_000L
        )
        assertTrue(decision is EstafetDecision.Finish)
    }

    @Test
    fun timeoutStopsEstafet() {
        val decision = EstafetLogic.evaluate(
            state(stepStartedAtMs = 0L, timeoutMinutes = 5),
            emptyList(), emptySet(),
            hasNewPendingDecision = false, nowMs = 5 * 60_000L
        )
        assertEquals(EstafetDecision.Timeout, decision)
    }

    @Test
    fun replyBeatsTimeout() {
        val decision = EstafetLogic.evaluate(
            state(stepStartedAtMs = 0L, timeoutMinutes = 5),
            listOf(message(101, "loki", "baru sempat balas")),
            emptySet(),
            hasNewPendingDecision = false, nowMs = 60 * 60_000L
        )
        assertTrue(decision is EstafetDecision.Advance)
    }

    @Test
    fun newDecisionPausesAndResumeShiftsDeadline() {
        val paused = EstafetLogic.evaluate(
            state(), emptyList(), emptySet(),
            hasNewPendingDecision = true, nowMs = 1_060_000L
        )
        assertEquals(EstafetDecision.Pause, paused)

        val pausedState = state(pausedSinceMs = 1_060_000L)
        // Selama jeda, timeout tidak berjalan.
        val stillPaused = EstafetLogic.evaluate(
            pausedState, emptyList(), emptySet(),
            hasNewPendingDecision = true, nowMs = 9_999_999L
        )
        assertEquals(EstafetDecision.Wait, stillPaused)

        val resumed = EstafetLogic.evaluate(
            pausedState, emptyList(), emptySet(),
            hasNewPendingDecision = false, nowMs = 1_360_000L
        )
        assertTrue(resumed is EstafetDecision.Resume)
        val shifted = (resumed as EstafetDecision.Resume).shiftedState
        assertEquals(0L, shifted.pausedSinceMs)
        assertEquals(1_000_000L + 300_000L, shifted.stepStartedAtMs)
    }

    @Test
    fun stepMessagesMentionAndQuote() {
        val first = EstafetLogic.firstStepMessage(state())
        assertTrue(first.startsWith("@loki Buat drafnya"))
        assertTrue(first.contains("langkah 1 dari 3"))

        val next = EstafetLogic.nextStepMessage(
            state(), message(103, "loki", "Draf selesai dibuat.")
        )
        assertTrue(next.startsWith("@thor "))
        assertTrue(next.contains("> Hasil @LOKI: \"Draf selesai dibuat.\""))
        assertTrue(next.contains("langkah 2 dari 3"))

        assertTrue(
            EstafetLogic.finishMessage(state(stepIndex = 2))
                .contains("Estafet selesai")
        )
        assertTrue(
            EstafetLogic.timeoutMessage(state()).contains("10 menit")
        )
        assertTrue(
            EstafetLogic.bannerText(state(), 1_180_000L)
                .contains("langkah 1/3")
        )
    }
}
