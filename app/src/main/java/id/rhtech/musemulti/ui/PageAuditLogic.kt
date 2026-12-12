package id.rhtech.musemulti.ui

import id.rhtech.musemulti.TaskRecord
import kotlin.math.roundToInt

/** Logika murni alpha.18 untuk halaman Monitor, Sesi, dan Tugas.
 *  Dipisah dari Compose agar kejujuran angka/keadaan kosong dapat
 *  diuji tanpa perangkat. */

/** Jumlah titik terisi untuk rasio 0..1. Nol berarti benar-benar
 *  nol titik; nilai positif kecil tetap terlihat satu titik. */
internal fun metricFilledDots(ratio: Float, totalSlots: Int = 15): Int {
    if (totalSlots <= 0 || ratio.isNaN() || ratio <= 0f) return 0
    return (ratio.coerceIn(0f, 1f) * totalSlots).roundToInt()
        .coerceIn(1, totalSlots)
}

/** Probe jaringan Monitor/Sesi tidak perlu setiap 5 detik, tetapi
 *  latensi juga tidak boleh membeku sejak halaman pertama dibuka. */
internal fun shouldProbeTelemetry(
    nowElapsedMs: Long,
    lastProbeElapsedMs: Long,
    intervalMs: Long = 30_000L
): Boolean = lastProbeElapsedMs <= 0L || nowElapsedMs - lastProbeElapsedMs >= intervalMs

/** Label kesegaran kuota. Kuota hasil probe WebView dapat berumur
 *  lama; halaman harus mengakuinya, bukan tampak selalu live. */
internal fun quotaFreshnessLabel(
    syncedAtEpochMs: Long,
    syncedAtText: String,
    nowEpochMs: Long
): String {
    if (syncedAtEpochMs <= 0L) {
        return if (syncedAtText.isBlank()) {
            "Waktu sync belum tercatat"
        } else {
            "Sync terakhir $syncedAtText"
        }
    }
    val ageMs = (nowEpochMs - syncedAtEpochMs).coerceAtLeast(0L)
    val ageText = when {
        ageMs < 60_000L -> "baru saja"
        ageMs < 60 * 60_000L -> "${ageMs / 60_000L} menit lalu"
        ageMs < 24 * 60 * 60_000L -> "${ageMs / (60 * 60_000L)} jam lalu"
        else -> "${ageMs / (24 * 60 * 60_000L)} hari lalu"
    }
    return if (ageMs >= 6 * 60 * 60_000L) {
        "Data kuota lama • sync $ageText"
    } else {
        "Sync kuota $ageText"
    }
}

/** Reset sesi mengembalikan akun ke keadaan belum dibuka. Statistik
 *  lama tidak boleh tertinggal seolah sesi login masih ada. */
internal fun resetAccountSessionState(account: MuseAccount): MuseAccount = account.copy(
    status = AccountStatus.NEW,
    lastOpenedText = "Sesi direset",
    openCount = 0,
    totalSessionSeconds = 0L,
    lastOpenedEpochMs = 0L,
    usageQuota = null,
    detectedName = null,
    vmState = null,
    vmName = null,
    sessionExpired = false,
    unreadCount = 0,
    pendingApprovalsCount = 0,
    scheduledTasks = emptyList()
)

internal data class TaskCounts(
    val total: Int,
    val antre: Int,
    val berjalan: Int,
    val selesai: Int
)

internal fun taskCounts(tasks: List<TaskRecord>): TaskCounts = TaskCounts(
    total = tasks.size,
    antre = tasks.count { it.status == "antre" },
    berjalan = tasks.count { it.status == "berjalan" },
    selesai = tasks.count { it.status == "selesai" }
)

/** Tugas aktif tampil dulu; selesai di bawah. Di dalam status yang
 *  sama, tugas terbaru (id terbesar) tampil dulu. */
internal fun sortedTasksForDisplay(tasks: List<TaskRecord>): List<TaskRecord> =
    tasks.sortedWith(
        compareBy<TaskRecord> {
            when (it.status) {
                "berjalan" -> 0
                "antre" -> 1
                "selesai" -> 2
                else -> 3
            }
        }.thenByDescending { it.id }
    )

internal enum class TaskEmptyKind {
    NONE,
    BACKEND_EMPTY,
    FILTER_EMPTY,
    LOAD_ERROR
}

/** Bedakan backend benar-benar kosong, filter kosong, dan gagal
 *  muat. Ketiganya dulu tampak sama: halaman nyaris kosong. */
internal fun taskEmptyKind(
    totalTasks: Int,
    shownTasks: Int,
    hasError: Boolean
): TaskEmptyKind = when {
    shownTasks > 0 -> TaskEmptyKind.NONE
    hasError && totalTasks == 0 -> TaskEmptyKind.LOAD_ERROR
    totalTasks == 0 -> TaskEmptyKind.BACKEND_EMPTY
    else -> TaskEmptyKind.FILTER_EMPTY
}

internal fun taskProgressFraction(doneSteps: Int, totalSteps: Int): Float =
    if (totalSteps <= 0) 0f else (doneSteps.coerceIn(0, totalSteps).toFloat() / totalSteps)
