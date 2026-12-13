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

/**
 * v4.0.8: gelembung bertahap sesudah Owner mengirim pesan, atas
 * permintaan Bos 13 Des 2026 — "Pesan disampaikan ke LOKI" lalu
 * "LOKI mulai memeriksa" lalu "LOKI mulai mengetik". Tahap pertama
 * dari aplikasi sendiri (kirim berhasil ke server), tahap kedua
 * dari aktivitas agent sesudah pesan terkirim (heartbeat/polling
 * atau status "memeriksa pesan"), tahap ketiga dari status
 * mengetik/merespons/mengerjakan. Gelembung hilang saat agent
 * membalas atau kedaluwarsa, supaya tidak menggantung.
 */

/** Tahap "disampaikan" saja kedaluwarsa lebih cepat: bila agent
 *  belum terlihat memeriksa dalam 90 detik, gelembung hilang. */
internal const val DELIVERY_STAGE_WINDOW_MS = 90_000L

/** Batas keseluruhan gelembung bertahap sejak pesan terkirim. */
internal const val DELIVERY_TOTAL_WINDOW_MS = 3 * 60_000L

/** Pesan Owner yang baru terkirim dan sedang ditunggu balasannya. */
internal data class PendingDelivery(
    /** ID anggota yang dituju (@mention, atau semua agent). */
    val targetIds: Set<String>,
    /** Waktu kirim berhasil (epoch ms jam ponsel). */
    val sentAtMs: Long,
    /** ID pesan terakhir sebelum kirim; balasan agent sesudah ID
     *  ini mengakhiri gelembung untuk agent itu. */
    val lastMessageIdBefore: Long
)

/** Agent yang dituju pesan Owner: yang di-@mention, atau semua
 *  agent bila tidak ada mention. Mention Owner sendiri diabaikan. */
internal fun deliveryTargets(
    text: String,
    members: List<MemberRecord>,
    ownerMemberId: String
): Set<String> {
    val agents = members.filter { !it.isOwner && it.id != ownerMemberId }
    val mentioned = agents.filter { member ->
        Regex("(?i)@${Regex.escape(member.id)}(?![A-Za-z0-9_])")
            .containsMatchIn(text)
    }.map { it.id }.toSet()
    return if (mentioned.isNotEmpty()) mentioned
    else agents.map { it.id }.toSet()
}

/** Status tahap memeriksa pesan Owner (tahap 2). Hanya tampil di
 *  dalam urutan sesudah Owner mengirim pesan; sebagai status diam
 *  biasa tetap disembunyikan oleh filter v4.0.7. */
internal fun isCheckingMessageStatus(statusText: String): Boolean {
    val status = statusText.lowercase()
    return "memeriksa pesan" in status || "membaca pesan" in status ||
        "memeriksa chat" in status || "membaca chat" in status
}

internal enum class DeliveryStage { DELIVERED, CHECKING, TYPING }

/**
 * Tahap satu agent untuk pesan yang baru dikirim Owner, atau null
 * bila gelembungnya selesai/kedaluwarsa. [sentAtMs] sebaiknya waktu
 * pesan Owner menurut server bila sudah terbaca di snapshot, agar
 * perbandingan dengan last_active_at tidak meleset karena beda jam.
 */
internal fun deliveryStage(
    member: MemberRecord,
    pending: PendingDelivery,
    sentAtMs: Long,
    replied: Boolean,
    nowMs: Long
): DeliveryStage? {
    if (replied) return null
    val ageMs = nowMs - pending.sentAtMs
    if (ageMs < 0 || ageMs > DELIVERY_TOTAL_WINDOW_MS) return null
    val statusFresh = isStatusFresh(member.statusUpdatedAt, nowMs)
    if (statusFresh && isTypingOrWorkingStatus(member.statusText)) {
        return DeliveryStage.TYPING
    }
    val activeMs = parseIsoToMs(member.lastActiveAt)
    val statusMs = parseIsoToMs(member.statusUpdatedAt)
    val seenSinceSend = (activeMs != null && activeMs > sentAtMs) ||
        (statusMs != null && statusMs > sentAtMs)
    if ((statusFresh && isCheckingMessageStatus(member.statusText)) ||
        seenSinceSend
    ) {
        return DeliveryStage.CHECKING
    }
    return if (ageMs <= DELIVERY_STAGE_WINDOW_MS) {
        DeliveryStage.DELIVERED
    } else {
        null
    }
}

private fun deliveryStagePart(
    member: MemberRecord,
    stage: DeliveryStage
): String = when (stage) {
    DeliveryStage.DELIVERED -> "Pesan disampaikan ke ${member.displayName}…"
    DeliveryStage.CHECKING -> "${member.displayName} mulai memeriksa…"
    DeliveryStage.TYPING -> {
        val status = member.statusText.lowercase()
        if ("mengerjakan" in status || "menyusun" in status ||
            "memproses" in status
        ) {
            val detail = member.statusText.trim().trimEnd('…', '.')
            "${member.displayName} sedang $detail…"
        } else {
            "${member.displayName} mulai mengetik…"
        }
    }
}

/**
 * Teks gelembung bertahap untuk agent yang dituju, maks 3 baris
 * ringkas + "+N". Null bila tidak ada pesan yang ditunggu, semua
 * sudah membalas, atau sudah kedaluwarsa.
 */
internal fun deliveryBubbleText(
    members: List<MemberRecord>,
    messages: List<MessageRecord>,
    ownerMemberId: String,
    pending: PendingDelivery?,
    nowMs: Long
): String? {
    if (pending == null || pending.targetIds.isEmpty()) return null
    // Waktu pesan Owner menurut server (pesan Owner pertama sesudah
    // lastMessageIdBefore) untuk membandingkan aktivitas agent.
    val ownerMessageMs = messages
        .filter { it.id > pending.lastMessageIdBefore }
        .firstOrNull { it.memberId == ownerMemberId }
        ?.let { parseIsoToMs(it.createdAt) }
    val sentAtMs = ownerMessageMs ?: pending.sentAtMs
    val parts = members
        .filter { it.id in pending.targetIds && !it.isOwner }
        .mapNotNull { member ->
            val replied = messages.any {
                it.id > pending.lastMessageIdBefore &&
                    it.memberId == member.id
            }
            deliveryStage(member, pending, sentAtMs, replied, nowMs)
                ?.let { deliveryStagePart(member, it) }
        }
    if (parts.isEmpty()) return null
    val shown = parts.take(3)
    val extra = parts.size - shown.size
    return if (extra > 0) {
        shown.joinToString(" • ") + " • +$extra agent lain"
    } else {
        shown.joinToString(" • ")
    }
}
