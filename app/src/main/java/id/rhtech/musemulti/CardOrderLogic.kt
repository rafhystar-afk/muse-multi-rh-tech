package id.rhtech.musemulti

import kotlin.math.roundToInt

/**
 * Logika murni urutan kartu akun Beranda (alpha.17): drag-and-drop
 * di grid "SEMUA KARTU". Urutan daftar akun itu sendiri yang
 * disimpan (accounts_json di AccountRepository, kunci stabil = ID
 * akun), jadi urutan bertahan sesudah aplikasi ditutup, akun baru
 * menempel di akhir (createAndOpenAccount menambah di akhir), dan
 * akun terhapus hilang dari daftar tanpa merusak urutan sisanya.
 * Deck/carousel di atas memakai daftar yang sama.
 */

/** Pindahkan item dari [fromIndex] ke [toIndex] (dijepit ke rentang valid). */
internal fun <T> moveItemInList(list: List<T>, fromIndex: Int, toIndex: Int): List<T> {
    if (list.isEmpty()) return list
    val from = fromIndex.coerceIn(0, list.lastIndex)
    val to = toIndex.coerceIn(0, list.lastIndex)
    if (from == to) return list
    val result = list.toMutableList()
    val item = result.removeAt(from)
    result.add(to, item)
    return result
}

/**
 * Rekonsiliasi hasil reorder pada daftar tersaring (mis. filter
 * "Aktif") ke daftar penuh, berdasarkan ID stabil: slot di daftar
 * penuh yang ditempati ID subset diisi ulang mengikuti urutan
 * subset baru; akun tersembunyi (tidak lolos filter) tetap di
 * posisinya. ID subset yang tidak dikenal (akun baru) menempel di
 * akhir; ID yang sudah terhapus dari daftar penuh diabaikan.
 */
internal fun reconcileFilteredReorder(
    fullIds: List<String>,
    reorderedSubsetIds: List<String>
): List<String> {
    val fullSet = fullIds.toSet()
    val subsetInFull = reorderedSubsetIds.filter { it in fullSet }
    val subsetSet = subsetInFull.toSet()
    val queue = ArrayDeque(subsetInFull)
    val result = fullIds.map { id ->
        if (id in subsetSet) queue.removeFirst() else id
    }.toMutableList()
    // Akun subset yang belum ada di daftar penuh (baru dibuat):
    // tempel di akhir, urutannya mengikuti subset.
    reorderedSubsetIds.filter { it !in fullSet }.forEach { result += it }
    return result
}

/**
 * Indeks slot tujuan drag: pusat kartu yang diseret ([centerX],
 * [centerY] dalam piksel relatif ke pojok kiri-atas grid) dipetakan
 * ke kolom/baris terdekat pada grid [columns] kolom dengan sel
 * [cellWidth] x [cellHeight] dan jarak [spacing]. Hasil dijepit ke
 * 0..[itemCount]-1.
 */
internal fun dragTargetIndex(
    centerX: Float,
    centerY: Float,
    cellWidth: Float,
    cellHeight: Float,
    spacing: Float,
    columns: Int,
    itemCount: Int
): Int {
    if (itemCount <= 0 || columns <= 0) return 0
    val stepX = cellWidth + spacing
    val stepY = cellHeight + spacing
    if (stepX <= 0f || stepY <= 0f) return 0
    val column = ((centerX - cellWidth / 2f) / stepX).roundToInt()
        .coerceIn(0, columns - 1)
    val row = ((centerY - cellHeight / 2f) / stepY).roundToInt()
        .coerceAtLeast(0)
    return (row * columns + column).coerceIn(0, itemCount - 1)
}

/** Pojok kiri-atas slot [index] dalam piksel relatif ke grid. */
internal fun slotOffsetPx(
    index: Int,
    cellWidth: Float,
    cellHeight: Float,
    spacing: Float,
    columns: Int
): Pair<Float, Float> {
    val column = index % columns
    val row = index / columns
    return column * (cellWidth + spacing) to row * (cellHeight + spacing)
}
