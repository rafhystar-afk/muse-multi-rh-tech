package id.rhtech.musemulti

import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengelola VPN WireGuard dalam aplikasi (v4.0.8).
 *
 * Hanya trafik Muse Multi yang lewat VPN: konfigurasi selalu ditulis
 * ulang oleh [VpnLogic.restrictConfigToApp] dan diverifikasi ulang
 * sesudah di-parse — bila IncludedApplications bukan tepat paket
 * aplikasi ini, tunnel tidak dinyalakan.
 *
 * Konfigurasi (termasuk kunci privat) disimpan terenkripsi lewat
 * [Vault] (AES-GCM, kunci AndroidKeyStore), tidak pernah dicatat ke
 * log, dan tidak ada konfigurasi bawaan di dalam APK. Kosong sampai
 * pengguna menempel konfigurasi servernya sendiri.
 */
object VpnManager {

    private const val CONFIG_KEY = "vpn_wireguard_config_v1"

    data class UiState(
        val status: VpnLogic.Status = VpnLogic.Status.OFF,
        val sinceMs: Long = 0L,
        val hasConfig: Boolean = false,
        val endpoint: String? = null,
        val error: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var backend: GoBackend? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = VpnLogic.TUNNEL_NAME
        override fun onStateChange(newState: Tunnel.State) {
            // Keadaan resmi dibaca ulang dari backend di refreshState();
            // callback ini hanya pemicu agar UI tidak basi.
            if (newState == Tunnel.State.DOWN) {
                _state.value = _state.value.copy(
                    status = VpnLogic.Status.OFF,
                    sinceMs = 0L
                )
            }
        }
    }

    private fun backend(context: Context): GoBackend =
        backend ?: synchronized(this) {
            backend ?: GoBackend(context.applicationContext).also { backend = it }
        }

    fun hasConfig(context: Context): Boolean =
        !Vault.read(context, CONFIG_KEY).isNullOrBlank()

    /** Konfigurasi tersimpan (untuk ditampilkan kembali di editor). */
    fun savedConfig(context: Context): String = Vault.read(context, CONFIG_KEY) ?: ""

    /**
     * Simpan konfigurasi sesudah divalidasi parser WireGuard.
     * Mengembalikan pesan galat Bahasa Indonesia, atau null bila tersimpan.
     */
    fun saveConfig(context: Context, configText: String): String? {
        VpnLogic.configProblem(configText)?.let { return it }
        val restricted = VpnLogic.restrictConfigToApp(configText, context.packageName)
        val parsed = parseOrNull(restricted)
            ?: return "Konfigurasi tidak bisa dibaca. Periksa lagi kunci, alamat, dan endpoint-nya."
        if (!onlyThisApp(parsed, context.packageName)) {
            return "Konfigurasi ditolak: VPN harus hanya untuk aplikasi ini."
        }
        Vault.write(context, CONFIG_KEY, configText.trim())
        _state.value = _state.value.copy(
            hasConfig = true,
            endpoint = VpnLogic.endpointOf(configText),
            error = null
        )
        return null
    }

    fun deleteConfig(context: Context) {
        stop(context)
        Vault.erase(context, CONFIG_KEY)
        _state.value = UiState()
    }

    /**
     * Nyalakan VPN. Bila izin VPN sistem belum diberikan, kembalikan
     * Intent dialog izinnya (pemanggil meluncurkannya, lalu memanggil
     * start() lagi sesudah pengguna menyetujui). Mengembalikan null
     * bila proses menyalakan sudah berjalan di latar belakang.
     */
    fun start(context: Context): Intent? {
        val app = context.applicationContext
        val raw = Vault.read(app, CONFIG_KEY)
        if (raw.isNullOrBlank()) {
            _state.value = _state.value.copy(
                error = "Belum ada konfigurasi. Tempel konfigurasi WireGuard dulu, lalu simpan."
            )
            return null
        }
        val restricted = VpnLogic.restrictConfigToApp(raw, app.packageName)
        val parsed = parseOrNull(restricted)
        if (parsed == null || !onlyThisApp(parsed, app.packageName)) {
            _state.value = _state.value.copy(
                status = VpnLogic.Status.OFF,
                error = "Konfigurasi tersimpan tidak valid. Periksa lagi isinya."
            )
            return null
        }
        val permissionIntent = VpnService.prepare(app)
        if (permissionIntent != null) return permissionIntent

        _state.value = _state.value.copy(
            status = VpnLogic.Status.CONNECTING,
            hasConfig = true,
            endpoint = VpnLogic.endpointOf(raw),
            error = null
        )
        scope.launch {
            runCatching {
                backend(app).setState(tunnel, Tunnel.State.UP, parsed)
            }.onSuccess {
                val up = runCatching { backend(app).getState(tunnel) }
                    .getOrNull() == Tunnel.State.UP
                if (up) {
                    _state.value = _state.value.copy(
                        status = VpnLogic.Status.ON,
                        sinceMs = System.currentTimeMillis(),
                        error = null
                    )
                    MuseNotificationHelper.showVpnActive(app)
                } else {
                    _state.value = _state.value.copy(
                        status = VpnLogic.Status.OFF,
                        sinceMs = 0L,
                        error = "VPN tidak jadi menyala. Coba lagi, atau periksa konfigurasi servernya."
                    )
                }
            }.onFailure {
                _state.value = _state.value.copy(
                    status = VpnLogic.Status.OFF,
                    sinceMs = 0L,
                    error = "VPN gagal dinyalakan. Periksa konfigurasi dan koneksi internet, lalu coba lagi."
                )
            }
        }
        return null
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching { backend(app).setState(tunnel, Tunnel.State.DOWN, null) }
            MuseNotificationHelper.cancelVpnActive(app)
            _state.value = _state.value.copy(
                status = VpnLogic.Status.OFF,
                sinceMs = 0L
            )
        }
    }

    /**
     * Baca keadaan sebenarnya dari backend. Dipanggil saat layar VPN
     * dibuka agar status tidak mengarang: sesudah aplikasi dimulai
     * ulang, tunnel yang tidak dikenal backend dilaporkan mati.
     */
    fun refreshState(context: Context) {
        val app = context.applicationContext
        val config = Vault.read(app, CONFIG_KEY)
        scope.launch {
            val running = runCatching { backend(app).runningTunnelNames }
                .getOrDefault(emptySet())
            val ownState = runCatching { backend(app).getState(tunnel) }.getOrNull()
            val isOn = ownState == Tunnel.State.UP || VpnLogic.TUNNEL_NAME in running
            _state.value = _state.value.copy(
                status = when {
                    isOn -> VpnLogic.Status.ON
                    _state.value.status == VpnLogic.Status.CONNECTING ->
                        VpnLogic.Status.CONNECTING
                    else -> VpnLogic.Status.OFF
                },
                sinceMs = if (isOn) _state.value.sinceMs else 0L,
                hasConfig = !config.isNullOrBlank(),
                endpoint = config?.let { VpnLogic.endpointOf(it) }
            )
            if (!isOn) MuseNotificationHelper.cancelVpnActive(app)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    /**
     * IP publik aplikasi ini saat ini. Selagi VPN menyala, permintaan
     * ini ikut lewat VPN (karena hanya aplikasi ini yang diarahkan),
     * jadi hasilnya IP server VPN. Mengembalikan null bila gagal.
     */
    suspend fun publicIp(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL("https://api.ipify.org").openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "MuseMulti-RH-Tech")
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                connection.inputStream.bufferedReader().use { it.readText() }
                    .trim()
                    .takeIf { it.isNotBlank() && it.length <= 64 }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private fun parseOrNull(configText: String): Config? = runCatching {
        Config.parse(BufferedReader(StringReader(configText)))
    }.getOrNull()

    /** Penjaga terakhir: tunnel hanya boleh memuat paket ini sendiri. */
    private fun onlyThisApp(config: Config, packageName: String): Boolean {
        val included = config.`interface`.includedApplications
        val excluded = config.`interface`.excludedApplications
        return included == setOf(packageName) && excluded.isEmpty()
    }
}
