package id.rhtech.musemulti.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class AccountStatus(val label: String) {
    ACTIVE("Aktif"),
    NEW("Baru")
}

enum class AccountFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Aktif"),
    NEW("Baru")
}

/** Navigasi peraja v1.3.3: Beranda ("Akun"), Monitor, Sesi, Pengaturan —
 *  tombol "+" Tambah Akun di tengah (lihat EditorialBottomNavBar).
 *  BERANDA/WORKSPACE/TASKS adalah nilai DORMAN untuk navigasi tim RH Tech
 *  (TeamScreens.kt, tidak terekspos di UI alpha.7) supaya halaman tim
 *  (Ruang Kerja, Tugas) bisa dibangun kembali satu persatu sesudahnya. */
/** Tab tujuan saat kembali dari WebView akun: tab asal saat akun
 *  dibuka (alpha.14). BERANDA adalah alias lama tanpa konten, jadi
 *  dipetakan ke ACCOUNTS. */
fun returnTabForOrigin(origin: HomeTab): HomeTab =
    if (origin == HomeTab.BERANDA) HomeTab.ACCOUNTS else origin

enum class HomeTab(val label: String) {
    ACCOUNTS("Akun"),
    MONITOR("Monitor"),
    SESSIONS("Sesi"),
    SETTINGS("Pengaturan"),
    BERANDA("Beranda"),
    WORKSPACE("Ruang Kerja"),
    TASKS("Tugas")
}

enum class AccentPreset(
    val id: String,
    val label: String,
    val color: Color
) {
    ORANGE("emerald", "Oranye", Color(0xFFEC6619)),
    TEAL("mint", "Hijau", Color(0xFF1F9D55)),
    CYAN("cyan", "Biru", Color(0xFF2F7CF6)),
    LAVENDER("lavender", "Ungu", Color(0xFF7C5CFC)),
    PINK("coral", "Rose", Color(0xFFD9538F)),
    YELLOW("amber", "Ochre", Color(0xFFB87314));

    companion object {
        fun fromId(id: String): AccentPreset =
            entries.firstOrNull { it.id == id } ?: ORANGE
    }
}

enum class AvatarIconPreset(
    val id: String,
    val label: String
) {
    INITIALS("initials", "Inisial"),
    PERSON("person", "Profil"),
    HEADPHONES("headphones", "Audio"),
    WORK("work", "Kerja"),
    CODE("code", "Kode"),
    FACE("face", "Santai"),
    BOLT("bolt", "Cepat");

    companion object {
        fun fromId(id: String?): AvatarIconPreset =
            entries.firstOrNull { it.id == id } ?: INITIALS
    }
}

@Immutable
data class MuseUsageQuota(
    val planName: String = "",
    val weeklyUsedPercent: Int? = null,
    val weeklyResetText: String = "",
    val additionalUsedPercent: Int? = null,
    val additionalLeftText: String = "",
    val additionalPermanent: Boolean = false,
    val syncedAtEpochMs: Long = 0L,
    val syncedAtText: String = ""
)

@Immutable
data class MuseAccount(
    val id: String,
    val label: String,
    val status: AccountStatus = AccountStatus.NEW,
    val accentId: String = AccentPreset.ORANGE.id,
    val avatarPath: String? = null,
    val avatarIconId: String = AvatarIconPreset.INITIALS.id,
    val lastOpenedText: String = "Belum dibuka",
    val targetUrl: String = MUSE_BASE_URL,
    val openCount: Int = 0,
    val totalSessionSeconds: Long = 0L,
    val lastOpenedEpochMs: Long = 0L,
    val usageQuota: MuseUsageQuota? = null,
    val detectedName: String? = null,
    val vmState: String? = null,
    val vmName: String? = null,
    val sessionExpired: Boolean = false,
    val unreadCount: Int = 0,
    val pendingApprovalsCount: Int = 0,
    val scheduledTasks: List<String> = emptyList(),
    /** Ruang Kerja (port dari kode bersih RH Tech): keikutsertaan agent,
     *  ID anggota, peran, status paket, dan inisial avatar teks.
     *  Disimpan di SharedPreferences yang sama ("muse_multi_accounts",
     *  "accounts_json") sehingga akun dari alpha.5 terbawa otomatis. */
    val workspaceEnabled: Boolean = false,
    val workspaceMemberId: String = "",
    val workspaceRole: String = "Agent",
    val agentSetupStatus: String = "NOT_PREPARED",
    val avatarText: String = ""
) {
    val accentColor: Color
        get() = AccentPreset.fromId(accentId).color

    val initials: String
        get() = avatarText.trim().take(2).uppercase(Locale.ROOT).ifEmpty {
            label
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifEmpty { "M" }
        }

    /** Kuota mingguan muse.ai (persen terpakai) dari probe WebView akun
     *  yang sudah dibuka. -1 = belum pernah diukur. */
    val weeklyQuotaPercent: Int
        get() = usageQuota?.weeklyUsedPercent ?: -1

    /** Kuota Additional (persen terpakai). -1 = belum terukur / tak tampil. */
    val additionalQuotaPercent: Int
        get() = usageQuota?.additionalUsedPercent ?: -1

    val planName: String
        get() = usageQuota?.planName.orEmpty()

    val quotaResetText: String
        get() = usageQuota?.weeklyResetText.orEmpty()

    val quotaMeasuredAtEpochMs: Long
        get() = usageQuota?.syncedAtEpochMs ?: 0L

    /** Deteksi panel muse.ai di WebView akun (-1 = belum terdeteksi). */
    val panelApprovals: Int
        get() = pendingApprovalsCount

    val panelScheduled: Int
        get() = scheduledTasks.size

    companion object {
        const val MUSE_BASE_URL = "https://muse.ai"
    }
}

@Immutable
data class DailyActivityPoint(
    val dayLabel: String,
    val count: Int
)

@Immutable
data class HomeTelemetry(
    val appHeapUsedMb: Int = 0,
    val appHeapMaxMb: Int = 1,
    val deviceRamUsedGb: Float = 0f,
    val deviceRamTotalGb: Float = 0f,
    val deviceRamPercent: Int = 0,
    val profileStorageBytes: Long = 0L,
    val deviceFreeGb: Float = 0f,
    val webViewVersion: String = "-",
    val multiProfileSupported: Boolean = true,
    val warmWebViewCount: Int = 0,
    val cookieProfileCount: Int = 0,
    val museOnline: Boolean? = null,
    val museLatencyMs: Long? = null,
    val museHttpStatus: Int? = null,
    val isProbing: Boolean = false,
    val lastUpdatedText: String = "-"
)
