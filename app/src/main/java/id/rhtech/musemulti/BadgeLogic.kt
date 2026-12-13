package id.rhtech.musemulti

import id.rhtech.musemulti.ui.MuseAccount

/**
 * Lencana pesan belum dibaca per akun (v4.0.6).
 *
 * Keluhan Bos 13 Des 2026: sesudah pembaruan, lencana merah pada kartu
 * akun hilang. Penyebabnya hitungan direset saat kembali ke Beranda dan
 * tab WebView menjadi dingin sesudah aplikasi dimulai ulang, sehingga
 * deteksi pesan baru berhenti sampai akun dibuka lagi satu per satu.
 *
 * Aturan sekarang: hitungan hanya direset saat akunnya benar-benar
 * dibuka; saat aplikasi dimulai, akun yang terakhir dipakai dihangatkan
 * lagi di latar belakang (maksimal batas tab hangat) supaya deteksi
 * lanjut jalan. Selama jendela penyiapan baseline sesudah re-warm,
 * sinyal pesan masuk diabaikan agar pesan lama yang baru selesai
 * dirender tidak terhitung sebagai pesan baru.
 */

/** Batas tab hangat; samakan dengan MuseWebViewManager.MAX_WARM_WEBVIEWS. */
internal const val MAX_REWARM_ACCOUNTS = 3

/** Jendela abaikan sinyal sesudah re-warm (baseline halaman disiapkan). */
internal const val REWARM_BASELINE_SUPPRESS_MS = 25_000L

/**
 * Akun yang dihangatkan ulang saat aplikasi dimulai: yang pernah dibuka,
 * paling baru dipakai lebih dulu, maksimal [limit]. Toggle Pantau Pesan
 * Latar Belakang mati = tidak ada re-warm.
 */
internal fun selectRewarmAccounts(
    accounts: List<MuseAccount>,
    monitorEnabled: Boolean,
    limit: Int = MAX_REWARM_ACCOUNTS
): List<MuseAccount> {
    if (!monitorEnabled || limit <= 0) return emptyList()
    return accounts
        .filter { it.openCount > 0 && it.lastOpenedEpochMs > 0L }
        .sortedByDescending { it.lastOpenedEpochMs }
        .take(limit)
}

/**
 * Sinyal pesan masuk dihitung hanya bila akun bukan yang sedang dibuka
 * dan jendela baseline re-warm sudah lewat.
 */
internal fun shouldCountIncomingMessage(
    isForegroundAccount: Boolean,
    nowMs: Long,
    suppressUntilMs: Long
): Boolean = !isForegroundAccount && nowMs >= suppressUntilMs

/** Hitungan sesudah akun dibuka: lencana hilang. */
internal fun unreadAfterOpen(): Int = 0

/** Hitungan sesudah kembali ke Beranda: lencana bertahan apa adanya. */
internal fun unreadAfterReturnHome(current: Int): Int = current.coerceAtLeast(0)
