package id.rhtech.musemulti

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logika murni VPN WireGuard dalam aplikasi (v4.0.8).
 *
 * VPN ini HANYA membawa trafik Muse Multi sendiri: konfigurasi
 * wg-quick yang ditempel pengguna selalu ditulis ulang agar
 * IncludedApplications berisi tepat satu paket, yaitu paket aplikasi
 * ini. Aplikasi lain di HP tidak ikut lewat VPN, apa pun isi
 * konfigurasi aslinya.
 */
object VpnLogic {

    /** Nama tunnel WireGuard (batas nama antarmuka wg: maks 15 aksara). */
    const val TUNNEL_NAME = "musemulti"

    enum class Status { OFF, CONNECTING, ON }

    /**
     * Tulis ulang konfigurasi wg-quick: hapus semua baris
     * IncludedApplications/ExcludedApplications di bagian [Interface],
     * lalu sisipkan satu baris IncludedApplications berisi paket
     * aplikasi ini saja. Bagian lain tidak disentuh.
     */
    fun restrictConfigToApp(configText: String, packageName: String): String {
        val lines = configText.replace("\r\n", "\n").split("\n")
        val out = mutableListOf<String>()
        var inInterface = false
        var inserted = false
        for (raw in lines) {
            val line = raw.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                inInterface = line.equals("[Interface]", ignoreCase = true)
                out.add(raw)
                if (inInterface && !inserted) {
                    out.add("IncludedApplications = $packageName")
                    inserted = true
                }
                continue
            }
            if (inInterface) {
                val key = line.substringBefore("=", "").trim()
                if (key.equals("IncludedApplications", ignoreCase = true) ||
                    key.equals("ExcludedApplications", ignoreCase = true)
                ) {
                    continue
                }
            }
            out.add(raw)
        }
        return out.joinToString("\n").trim() + "\n"
    }

    /**
     * Pemeriksaan awal yang ramah: kembalikan pesan galat Bahasa
     * Indonesia bila konfigurasi jelas belum lengkap, atau null bila
     * lolos pemeriksaan awal (validasi penuh tetap dilakukan parser
     * WireGuard saat menyimpan/menyalakan).
     */
    fun configProblem(configText: String): String? {
        val text = configText.trim()
        if (text.isEmpty()) return "Konfigurasi masih kosong."
        var section = ""
        val keys = mutableSetOf<String>()
        for (raw in text.lines()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) continue
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.removeSurrounding("[", "]").trim().lowercase(Locale.ROOT)
                keys.add("section:$section")
                continue
            }
            val key = line.substringBefore("=", "").trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty()) keys.add("$section.$key")
        }
        if ("section:interface" !in keys) return "Bagian [Interface] tidak ditemukan."
        if ("interface.privatekey" !in keys) return "PrivateKey di [Interface] belum ada."
        if ("interface.address" !in keys) return "Address di [Interface] belum ada."
        if ("section:peer" !in keys) return "Bagian [Peer] tidak ditemukan."
        if ("peer.publickey" !in keys) return "PublicKey di [Peer] belum ada."
        if ("peer.endpoint" !in keys) return "Endpoint di [Peer] belum ada."
        if ("peer.allowedips" !in keys) return "AllowedIPs di [Peer] belum ada."
        return null
    }

    /** Ambil nilai Endpoint pertama (host:port) untuk ditampilkan. */
    fun endpointOf(configText: String): String? {
        var inPeer = false
        for (raw in configText.lines()) {
            val line = raw.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                inPeer = line.equals("[Peer]", ignoreCase = true)
                continue
            }
            if (inPeer) {
                val key = line.substringBefore("=", "").trim()
                if (key.equals("Endpoint", ignoreCase = true)) {
                    return line.substringAfter("=", "").trim().ifBlank { null }
                }
            }
        }
        return null
    }

    /** Label status untuk layar VPN. */
    fun statusLabel(status: Status, sinceMs: Long, nowMs: Long): String = when (status) {
        Status.OFF -> "Mati"
        Status.CONNECTING -> "Menyambung…"
        Status.ON -> {
            if (sinceMs <= 0L) {
                "Terhubung"
            } else {
                val jam = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(sinceMs))
                val menit = ((nowMs - sinceMs) / 60_000L).coerceAtLeast(0L)
                if (menit < 1L) "Terhubung sejak $jam" else "Terhubung sejak $jam ($menit mnt)"
            }
        }
    }
}
