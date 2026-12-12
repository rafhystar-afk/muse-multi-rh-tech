package id.rhtech.musemulti.ui

import id.rhtech.musemulti.StepRecord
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

/** v4.0.3: baris "sedang mengerjakan" pada kartu Tugas minimalis —
 *  langkah belum tercentang pertama adalah aktivitas terkini agent.
 *  Langkah dibuat/dicentang agent lewat backend; halaman hanya
 *  menampilkan keadaan terakhir dari polling. */
internal fun currentActivityText(status: String, steps: List<StepRecord>): String {
    if (status == "selesai") return "Selesai"
    if (steps.isEmpty()) {
        return if (status == "antre") "Menunggu dimulai" else "Belum ada langkah"
    }
    val next = steps.sortedBy { it.sortOrder }.firstOrNull { !it.isDone }
        ?: return "Semua langkah selesai"
    return if (status == "antre") {
        "Menunggu dimulai"
    } else {
        "Sedang: " + next.label.trim()
    }
}

/** Label progres ringkas kartu Tugas: "2/2 langkah • 100%". */
internal fun taskProgressLabel(doneSteps: Int, totalSteps: Int): String {
    if (totalSteps <= 0) return "Belum ada langkah"
    val done = doneSteps.coerceIn(0, totalSteps)
    val percent = (taskProgressFraction(done, totalSteps) * 100).toInt()
    return "$done/$totalSteps langkah \u2022 $percent%"
}

/** Parse ISO-8601 backend (updated_at) ke epoch ms; null bila kosong/
 *  tidak terbaca — UI menyembunyikan waktu, tidak mengarang. */
internal fun parseIsoToMs(iso: String): Long? {
    // Backend mengirim mikrodetik (mis. .067568); potong pecahan
    // detik menjadi 3 digit agar pola SSS membaca milidetik benar.
    val value = iso.trim().replace(Regex("""(\.\d{3})\d+"""), "$1")
    if (value.isEmpty()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )
    for (pattern in patterns) {
        try {
            val format = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
            if (pattern.endsWith("'Z'")) {
                format.timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            return format.parse(value)?.time
        } catch (_: Exception) {
            // Coba pola berikutnya.
        }
    }
    return null
}

/** "diperbarui 5 mnt lalu" dari updated_at tugas; kosong bila tidak
 *  ada waktu yang bisa dipercaya. nowMs disuntikkan agar teruji dan
 *  UI dapat menyegarkannya berkala tanpa polling baru. */
internal fun relativeUpdatedText(updatedAtIso: String, nowMs: Long): String {
    val updatedMs = parseIsoToMs(updatedAtIso) ?: return ""
    val ageMs = nowMs - updatedMs
    if (ageMs < 0) return "diperbarui baru saja"
    val minutes = ageMs / 60_000L
    return when {
        minutes < 1 -> "diperbarui baru saja"
        minutes < 60 -> "diperbarui $minutes mnt lalu"
        minutes < 60 * 24 -> "diperbarui ${minutes / 60} jam lalu"
        else -> "diperbarui ${minutes / (60 * 24)} hari lalu"
    }
}
