package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Ruang Kerja minimalis (v3.0.0-alpha.13): bilah persetujuan/pilihan
 * hanya tampil bila ada yang menunggu keputusan, dan @mention di
 * badan pesan disorot. Logika murni diuji di JVM; tampilannya
 * diverifikasi lewat kode/dex dan uji ponsel.
 */
class WorkspaceUiLogicTest {

    @Test
    fun `tidak ada yang menunggu berarti bilah disembunyikan`() {
        assertNull(pendingDecisionSummary(0, 0))
    }

    @Test
    fun `satu persetujuan menunggu`() {
        assertEquals("1 persetujuan menunggu", pendingDecisionSummary(1, 0))
    }

    @Test
    fun `pilihan saja yang menunggu`() {
        assertEquals("2 pilihan menunggu", pendingDecisionSummary(0, 2))
    }

    @Test
    fun `persetujuan dan pilihan digabung satu bilah`() {
        assertEquals(
            "1 persetujuan menunggu · 1 pilihan menunggu",
            pendingDecisionSummary(1, 1)
        )
    }

    // Lonceng pengingat keputusan (alpha.17).

    @Test
    fun `lencana lonceng menjumlah persetujuan dan pilihan menunggu`() {
        assertEquals(
            3,
            pendingDecisionCount(
                listOf("pending", "approved", "pending"),
                listOf("open", "decided")
            )
        )
        assertEquals(0, pendingDecisionCount(emptyList(), emptyList()))
        assertEquals(
            0,
            pendingDecisionCount(
                listOf("approved", "rejected"),
                listOf("decided")
            )
        )
    }

    @Test
    fun `lencana disembunyikan saat nol dan dijepit 99 plus`() {
        assertNull(decisionBadgeText(0))
        assertEquals("1", decisionBadgeText(1))
        assertEquals("12", decisionBadgeText(12))
        assertEquals("99+", decisionBadgeText(150))
    }

    @Test
    fun `deskripsi lonceng menyebut jumlah menunggu`() {
        assertEquals(
            "Pengingat keputusan, 2 menunggu keputusan Anda",
            decisionBellDescription(2)
        )
        assertEquals(
            "Pengingat keputusan, tidak ada yang menunggu",
            decisionBellDescription(0)
        )
    }

    @Test
    fun `mention di tengah pesan terdeteksi`() {
        val segments = mentionSegments("Halo @hulk, tolong cek @kapten ya")
        assertEquals(
            listOf(
                MentionSegment("Halo ", false),
                MentionSegment("@hulk", true),
                MentionSegment(", tolong cek ", false),
                MentionSegment("@kapten", true),
                MentionSegment(" ya", false)
            ),
            segments
        )
    }

    @Test
    fun `pesan tanpa mention satu potongan biasa`() {
        assertEquals(
            listOf(MentionSegment("Siap, terima kasih semuanya.", false)),
            mentionSegments("Siap, terima kasih semuanya.")
        )
    }

    @Test
    fun `mention di awal dan akhir pesan`() {
        assertEquals(
            listOf(
                MentionSegment("@loki", true),
                MentionSegment(" siap ", false),
                MentionSegment("@thor", true)
            ),
            mentionSegments("@loki siap @thor")
        )
    }
}
