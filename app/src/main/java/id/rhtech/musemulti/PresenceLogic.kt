package id.rhtech.musemulti

import id.rhtech.musemulti.ui.parseIsoToMs

/**
 * v4.0.5: penanda kehadiran + aktivitas agent di Ruang Kerja
 * (seperti grup asli) dan keputusan notifikasi pesan baru per akun.
 * Logika murni, diuji unit test; nowMs disuntikkan pemanggil.
 */

/** Titik hijau kehadiran: agent aktif memakai tokennya <= 2 menit. */
internal const val PRESENCE_ONLINE_WINDOW_MS = 2 * 60_000L

/** Status aktivitas tampil hanya bila segar <= 3 menit; sesudah itu
 *  dianggap basi dan gelembungnya hilang sendiri. */
internal const val PRESENCE_STATUS_WINDOW_MS = 3 * 60_000L

/** Jeda minimum notifikasi pesan baru untuk akun yang sama, agar
 *  balasan panjang yang terdeteksi berkali-kali tidak membanjiri
 *  bilah notifikasi. Notifikasi berikutnya menggantikan yang lama. */
internal const val ACCOUNT_NOTIFY_COOLDOWN_MS = 2 * 60_000L

internal fun isPresenceOnline(lastActiveAtIso: String, nowMs: Long): Boolean {
    val activeMs = parseIsoToMs(lastActiveAtIso) ?: return false
    val ageMs = nowMs - activeMs
    return ageMs in 0..PRESENCE_ONLINE_WINDOW_MS
}

/** Kata yang menandakan agent benar-benar sedang mengetik/merespons
 *  chat Owner atau mengerjakan permintaannya. Hanya status seperti
 *  ini yang boleh tampil sebagai gelembung aktivitas (v4.0.7). */
private val TYPING_WORKING_KEYWORDS = listOf(
    "mengetik", "merespons", "merespon", "membalas",
    "mengerjakan", "menyusun", "menulis", "memproses"
)

/** Status kehadiran/diam yang TIDAK boleh tampil sebagai gelembung:
 *  memeriksa, memantau, aktif, terhubung, dan sejenisnya. Bila ragu,
 *  sembunyikan — gelembung hanya untuk mengetik/merespons/mengerjakan. */
private val IDLE_STATUS_KEYWORDS = listOf(
    "memeriksa", "memantau", "aktif", "terhubung", "online",
    "standby", "menunggu", "idle", "siap", "hadir"
)

internal fun isTypingOrWorkingStatus(statusText: String): Boolean {
    val status = statusText.lowercase()
    if (status.isBlank()) return false
    if (IDLE_STATUS_KEYWORDS.any { it in status }) return false
    return TYPING_WORKING_KEYWORDS.any { it in status }
}

internal fun isStatusFresh(statusUpdatedAtIso: String, nowMs: Long): Boolean {
    val updatedMs = parseIsoToMs(statusUpdatedAtIso) ?: return false
    val ageMs = nowMs - updatedMs
    return ageMs in 0..PRESENCE_STATUS_WINDOW_MS
}

/**
 * Baris aktivitas di atas composer, mis.
 * "LOKI sedang mengetik…" atau gabungan ringkas
 * "LOKI sedang mengerjakan nilai… • KAPTEN sedang mengetik…".
 * Hanya anggota non-Owner yang statusnya jelas mengetik/merespons/
 * mengerjakan permintaan Owner dan segar; status kehadiran seperti
 * "aktif", "terhubung", "memeriksa/memantau Ruang Kerja" tidak
 * pernah ditampilkan (v4.0.7).
 * Null bila tidak ada yang sedang beraktivitas.
 */
internal fun workspaceActivityText(
    members: List<MemberRecord>,
    ownerMemberId: String,
    nowMs: Long
): String? {
    val active = members.filter { member ->
        !member.isOwner &&
            member.id != ownerMemberId &&
            isTypingOrWorkingStatus(member.statusText) &&
            isStatusFresh(member.statusUpdatedAt, nowMs)
    }
    if (active.isEmpty()) return null
    val parts = active.take(3).map { member ->
        val status = member.statusText.trim().trimEnd('…', '.')
        "${member.displayName} sedang $status…"
    }
    val extra = active.size - parts.size
    return if (extra > 0) {
        parts.joinToString(" • ") + " • +$extra agent lain"
    } else {
        parts.joinToString(" • ")
    }
}

/**
 * Keputusan notifikasi pesan baru per akun Beranda: hanya bila
 * pemantauan latar belakang menyala, akun itu bukan yang sedang
 * dibuka di latar depan, dan jeda anti-banjir sudah lewat.
 * Isi notifikasi selalu umum ("Pesan baru dari <NAMA>") — isi pesan
 * akun tidak pernah ditampilkan; hanya Ruang Kerja yang menampilkan
 * isi pesan langsung.
 */
internal fun shouldNotifyAccountMessage(
    monitorEnabled: Boolean,
    isForegroundAccount: Boolean,
    lastNotifiedMs: Long,
    nowMs: Long
): Boolean {
    if (!monitorEnabled || isForegroundAccount) return false
    if (lastNotifiedMs <= 0L) return true
    return nowMs - lastNotifiedMs >= ACCOUNT_NOTIFY_COOLDOWN_MS
}

internal fun accountMessageNotificationText(accountLabel: String): String =
    "Pesan baru dari $accountLabel"
