package id.rhtech.musemulti

import id.rhtech.musemulti.ui.currentActivityText
import id.rhtech.musemulti.ui.parseIsoToMs
import id.rhtech.musemulti.ui.relativeUpdatedText
import id.rhtech.musemulti.ui.taskProgressLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.0.3: logika murni kartu Tugas minimalis — aktivitas terkini,
 *  label progres, dan waktu relatif "diperbarui … lalu". */
class TaskCardLogicTest {

    private fun step(id: Long, label: String, done: Boolean, order: Int) =
        StepRecord(id, label, done, order, "", 2L)

    @Test
    fun currentActivityIsFirstUncheckedStep() {
        val steps = listOf(
            step(1, "Konfirmasi bobot", true, 0),
            step(2, "Isi nilai X1", false, 1),
            step(3, "Isi nilai X2", false, 2)
        )
        assertEquals("Sedang: Isi nilai X1", currentActivityText("berjalan", steps))
    }

    @Test
    fun currentActivityRespectsSortOrder() {
        val steps = listOf(
            step(2, "Kedua", false, 5),
            step(1, "Pertama", false, 1)
        )
        assertEquals("Sedang: Pertama", currentActivityText("berjalan", steps))
    }

    @Test
    fun currentActivityStates() {
        assertEquals("Menunggu dimulai", currentActivityText("antre", emptyList()))
        assertEquals(
            "Menunggu dimulai",
            currentActivityText("antre", listOf(step(1, "Siapkan", false, 0)))
        )
        assertEquals("Belum ada langkah", currentActivityText("berjalan", emptyList()))
        assertEquals(
            "Semua langkah selesai",
            currentActivityText("berjalan", listOf(step(1, "Beres", true, 0)))
        )
        assertEquals(
            "Selesai",
            currentActivityText("selesai", listOf(step(1, "Beres", true, 0)))
        )
    }

    @Test
    fun progressLabelCompact() {
        assertEquals("Belum ada langkah", taskProgressLabel(0, 0))
        assertEquals("2/2 langkah • 100%", taskProgressLabel(2, 2))
        assertEquals("1/4 langkah • 25%", taskProgressLabel(1, 4))
        assertEquals("0/3 langkah • 0%", taskProgressLabel(0, 3))
    }

    @Test
    fun parseIsoVariants() {
        val zulu = parseIsoToMs("2026-12-12T11:33:35.067568+00:00")
        val z = parseIsoToMs("2026-12-12T11:33:35Z")
        assertTrue(zulu != null && z != null)
        assertTrue(kotlin.math.abs(zulu!! - z!!) < 1_000L)
        assertNull(parseIsoToMs(""))
        assertNull(parseIsoToMs("bukan tanggal"))
    }

    @Test
    fun relativeUpdatedTextBuckets() {
        val base = parseIsoToMs("2026-12-12T12:00:00Z")!!
        assertEquals(
            "diperbarui baru saja",
            relativeUpdatedText("2026-12-12T12:00:00Z", base + 30_000L)
        )
        assertEquals(
            "diperbarui 5 mnt lalu",
            relativeUpdatedText("2026-12-12T12:00:00Z", base + 5 * 60_000L)
        )
        assertEquals(
            "diperbarui 3 jam lalu",
            relativeUpdatedText("2026-12-12T12:00:00Z", base + 3 * 3_600_000L)
        )
        assertEquals(
            "diperbarui 2 hari lalu",
            relativeUpdatedText("2026-12-12T12:00:00Z", base + 2 * 86_400_000L)
        )
        assertEquals("", relativeUpdatedText("", base))
        assertEquals("", relativeUpdatedText("rusak", base))
    }
}
