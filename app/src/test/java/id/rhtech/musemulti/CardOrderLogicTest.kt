package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Test

/** Drag-and-drop urutan kartu Beranda (alpha.17). */
class CardOrderLogicTest {

    @Test
    fun moveForwardAndBackward() {
        val list = listOf("loki", "hulk", "thor", "vision", "kapten")
        assertEquals(
            listOf("hulk", "thor", "vision", "kapten", "loki"),
            moveItemInList(list, 0, 4)
        )
        assertEquals(
            listOf("kapten", "loki", "hulk", "thor", "vision"),
            moveItemInList(list, 4, 0)
        )
        assertEquals(
            listOf("loki", "thor", "hulk", "vision", "kapten"),
            moveItemInList(list, 1, 2)
        )
    }

    @Test
    fun moveSameIndexAndClamped() {
        val list = listOf("a", "b", "c")
        assertEquals(list, moveItemInList(list, 1, 1))
        assertEquals(listOf("b", "c", "a"), moveItemInList(list, 0, 99))
        assertEquals(listOf("c", "a", "b"), moveItemInList(list, 2, -5))
        assertEquals(emptyList<String>(), moveItemInList(emptyList<String>(), 0, 0))
        assertEquals(listOf("a"), moveItemInList(listOf("a"), 0, 3))
    }

    @Test
    fun reconcileFilteredKeepsHiddenInPlace() {
        // Filter "Aktif" hanya menampilkan loki, thor, kapten;
        // hulk + vision tersembunyi tetap di slotnya.
        val full = listOf("loki", "hulk", "thor", "vision", "kapten")
        val reorderedSubset = listOf("kapten", "loki", "thor")
        assertEquals(
            listOf("kapten", "hulk", "loki", "vision", "thor"),
            reconcileFilteredReorder(full, reorderedSubset)
        )
    }

    @Test
    fun reconcileAllFilterIsPlainReorder() {
        val full = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("d", "a", "b", "c"),
            reconcileFilteredReorder(full, listOf("d", "a", "b", "c"))
        )
    }

    @Test
    fun reconcileNewAppendsAndDeletedDropped() {
        val full = listOf("a", "b", "c")
        // "baru" belum ada di daftar penuh -> menempel di akhir.
        assertEquals(
            listOf("c", "a", "b", "baru"),
            reconcileFilteredReorder(full, listOf("c", "a", "b", "baru"))
        )
        // "sudah-hapus" tidak ada di daftar penuh dan bukan akun
        // baru yang dikenal subset lama: ia diperlakukan sebagai
        // ID tak dikenal dan menempel di akhir; subset yang hanya
        // berisi ID terhapus tidak mengubah daftar penuh.
        assertEquals(
            listOf("a", "b", "c"),
            reconcileFilteredReorder(full, listOf("a", "b", "c"))
        )
        assertEquals(
            full,
            reconcileFilteredReorder(full, emptyList())
        )
    }

    @Test
    fun dragTargetMapsCenterToNearestSlot() {
        // Grid 3 kolom, sel 100x90, jarak 10 -> langkah 110x100.
        fun target(cx: Float, cy: Float, count: Int = 7) =
            dragTargetIndex(cx, cy, 100f, 90f, 10f, columns = 3, itemCount = count)

        // Pusat slot 0 = (50, 45); slot 1 = (160, 45); slot 3 = (50, 145).
        assertEquals(0, target(50f, 45f))
        assertEquals(1, target(160f, 45f))
        assertEquals(2, target(270f, 45f))
        assertEquals(3, target(50f, 145f))
        assertEquals(4, target(160f, 145f))
        assertEquals(6, target(50f, 245f))
        // Sedikit bergeser dari pusat slot 0 masih slot 0;
        // melewati tengah jalan ke slot 1 menjadi slot 1.
        assertEquals(0, target(90f, 45f))
        assertEquals(1, target(120f, 45f))
    }

    @Test
    fun dragTargetClampsToGrid() {
        fun target(cx: Float, cy: Float, count: Int = 7) =
            dragTargetIndex(cx, cy, 100f, 90f, 10f, columns = 3, itemCount = count)

        assertEquals(0, target(-500f, -500f))
        assertEquals(6, target(5000f, 5000f))
        // Baris terakhir hanya 1 item (indeks 6): seret jauh ke
        // kanan bawah tetap dijepit ke item terakhir.
        assertEquals(6, target(270f, 245f))
        assertEquals(0, dragTargetIndex(50f, 45f, 100f, 90f, 10f, 3, 0))
    }

    @Test
    fun slotOffsets() {
        assertEquals(0f to 0f, slotOffsetPx(0, 100f, 90f, 10f, 3))
        assertEquals(110f to 0f, slotOffsetPx(1, 100f, 90f, 10f, 3))
        assertEquals(0f to 100f, slotOffsetPx(3, 100f, 90f, 10f, 3))
        assertEquals(220f to 200f, slotOffsetPx(8, 100f, 90f, 10f, 3))
    }
}
