package id.rhtech.musemulti

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AccountRecord(
    val id: String,
    val label: String,
    val accentId: String = "mint",
    val avatarText: String = "",
    val lastOpenedText: String = "Belum dibuka",
    val targetUrl: String = "https://muse.ai",
    val openCount: Int = 0,
    val lastOpenedEpochMs: Long = 0L,
    val workspaceEnabled: Boolean = false,
    val workspaceMemberId: String = "",
    val workspaceRole: String = "Agent",
    val agentSetupStatus: String = "NOT_PREPARED",
    /** Kuota mingguan muse.ai (persen terpakai) dari probe WebView akun
     *  yang sudah dibuka. -1 = belum pernah diukur; JANGAN diisi angka
     *  lain tanpa hasil probe nyata. */
    val weeklyQuotaPercent: Int = -1,
    val quotaResetText: String = "",
    val quotaMeasuredAtEpochMs: Long = 0L,
    /** Kuota Additional (persen terpakai) dari probe yang sama. -1 = belum
     *  pernah diukur / tidak tampil di halaman. */
    val additionalQuotaPercent: Int = -1,
    /** Nama paket muse.ai (mis. "Pro") bila tampil di halaman Usage. */
    val planName: String = "",
    /** Total detik sesi akun ini dibuka (akumulasi dari buka/tutup). */
    val totalSessionSeconds: Long = 0L,
    /** Deteksi panel muse.ai di WebView akun (-1 = belum terdeteksi):
     *  jumlah approval menunggu dan tugas terjadwal. */
    val panelApprovals: Int = -1,
    val panelScheduled: Int = -1
) {
    val initials: String
        get() = avatarText.trim().take(2).uppercase(Locale.ROOT).ifEmpty {
            label.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                .take(2).joinToString("") { it.first().uppercase() }
                .ifEmpty { "M" }
        }
}

data class OwnerRecord(
    val callName: String = "Bos",
    val displayName: String = "",
    val memberId: String = "owner"
)

data class WorkspaceRecord(
    val owner: OwnerRecord = OwnerRecord(),
    val workspaceName: String = "Ruang Kerja",
    val workspaceEnabled: Boolean = true,
    val supabaseUrl: String = "",
    val publishableKey: String = "",
    val driveFolderUrl: String = "",
    /** Mode kompatibel data lama (alpha.12): baca tabel bridge_* lewat
     *  REST Supabase dan tulis lewat relay PHP lama (backendUrl).
     *  Mati secara bawaan; pengguna backend baru membiarkannya mati. */
    val legacyCompatibilityMode: Boolean = false,
    val backendUrl: String = ""
) {
    val ready: Boolean
        get() = workspaceEnabled && supabaseUrl.isNotBlank() && publishableKey.isNotBlank()
}

object Vault {
    private const val PREFS = "rh_tech_secure_values"
    private const val ALIAS = "muse_multi_rh_tech_local_config"
    private const val TRANSFORM = "AES/GCM/NoPadding"

    fun write(context: Context, key: String, value: String?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (value.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val sealed = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(sealed, Base64.NO_WRAP)
        prefs.edit().putString(key, payload).apply()
    }

    fun read(context: Context, key: String): String? {
        val payload = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, null) ?: return null
        return runCatching {
            val splitAt = payload.indexOf(':')
            require(splitAt > 0)
            val iv = Base64.decode(payload.substring(0, splitAt), Base64.NO_WRAP)
            val sealed = Base64.decode(payload.substring(splitAt + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(sealed), Charsets.UTF_8)
        }.getOrNull()
    }

    fun erase(context: Context, key: String) = write(context, key, null)

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

class LocalStore(context: Context) {
    private val app = context.applicationContext
    private val accountPrefs = app.getSharedPreferences("muse_multi_accounts", Context.MODE_PRIVATE)

    fun accounts(): List<AccountRecord> {
        if (!accountPrefs.contains(ACCOUNTS_KEY)) {
            val first = listOf(AccountRecord(id = "muse_profile_1", label = "Muse 1"))
            saveAccounts(first)
            return first
        }
        val raw = accountPrefs.getString(ACCOUNTS_KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                AccountRecord(
                    id = item.getString("id"),
                    label = item.getString("label"),
                    accentId = item.optString("accentId", "mint"),
                    avatarText = item.optString("avatarText", ""),
                    lastOpenedText = item.optString("lastOpenedText", "Belum dibuka"),
                    targetUrl = item.optString("targetUrl", "https://muse.ai"),
                    openCount = item.optInt("openCount", 0),
                    lastOpenedEpochMs = item.optLong("lastOpenedEpochMs", 0L),
                    workspaceEnabled = item.optBoolean("workspaceEnabled", false),
                    workspaceMemberId = item.optString("workspaceMemberId", ""),
                    workspaceRole = item.optString("workspaceRole", "Agent"),
                    agentSetupStatus = item.optString("agentSetupStatus", "NOT_PREPARED"),
                    weeklyQuotaPercent = item.optInt("weeklyQuotaPercent", -1),
                    quotaResetText = item.optString("quotaResetText", ""),
                    quotaMeasuredAtEpochMs = item.optLong("quotaMeasuredAtEpochMs", 0L),
                    additionalQuotaPercent = item.optInt("additionalQuotaPercent", -1),
                    planName = item.optString("planName", ""),
                    totalSessionSeconds = item.optLong("totalSessionSeconds", 0L),
                    panelApprovals = item.optInt("panelApprovals", -1),
                    panelScheduled = item.optInt("panelScheduled", -1)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAccounts(accounts: List<AccountRecord>) {
        val previous = mutableMapOf<String, JSONObject>()
        accountPrefs.getString(ACCOUNTS_KEY, null)?.let { raw ->
            runCatching {
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    previous[item.optString("id")] = JSONObject(item.toString())
                }
            }
        }
        val output = JSONArray()
        accounts.forEach { account ->
            val item = previous[account.id] ?: JSONObject()
            item.put("id", account.id)
            item.put("label", account.label)
            item.put("status", if (account.openCount > 0) "ACTIVE" else "NEW")
            item.put("accentId", account.accentId)
            item.put("avatarText", account.avatarText)
            item.put("lastOpenedText", account.lastOpenedText)
            item.put("targetUrl", account.targetUrl)
            item.put("openCount", account.openCount)
            item.put("lastOpenedEpochMs", account.lastOpenedEpochMs)
            item.put("workspaceEnabled", account.workspaceEnabled)
            item.put("workspaceMemberId", account.workspaceMemberId)
            item.put("workspaceRole", account.workspaceRole)
            item.put("agentSetupStatus", account.agentSetupStatus)
            item.put("weeklyQuotaPercent", account.weeklyQuotaPercent)
            item.put("quotaResetText", account.quotaResetText)
            item.put("quotaMeasuredAtEpochMs", account.quotaMeasuredAtEpochMs)
            item.put("additionalQuotaPercent", account.additionalQuotaPercent)
            item.put("planName", account.planName)
            item.put("totalSessionSeconds", account.totalSessionSeconds)
            item.put("panelApprovals", account.panelApprovals)
            item.put("panelScheduled", account.panelScheduled)
            output.put(item)
        }
        accountPrefs.edit().putString(ACCOUNTS_KEY, output.toString()).apply()
    }

    fun newAccountId(): String =
        "muse_" + UUID.randomUUID().toString().replace("-", "").take(12)

    fun suggestedLabel(accounts: List<AccountRecord>): String {
        val used = accounts.map { it.label.trim().lowercase(Locale.ROOT) }.toSet()
        var number = 1
        while ("muse $number" in used) number++
        return "Muse $number"
    }

    fun openedText(): String =
        "Dibuka " + SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(Date())

    fun workspace(): WorkspaceRecord {
        val raw = Vault.read(app, CONFIG_KEY) ?: return WorkspaceRecord()
        return runCatching {
            val root = JSONObject(raw)
            val owner = root.optJSONObject("owner") ?: JSONObject()
            WorkspaceRecord(
                owner = OwnerRecord(
                    callName = owner.optString("callName", "Bos").ifBlank { "Bos" },
                    displayName = owner.optString("displayName", ""),
                    memberId = owner.optString("memberId", "owner").ifBlank { "owner" }
                ),
                workspaceName = root.optString("workspaceName", "Ruang Kerja")
                    .ifBlank { "Ruang Kerja" },
                workspaceEnabled = root.optBoolean("workspaceEnabled", true),
                supabaseUrl = normalizeSupabaseUrl(root.optString("supabaseUrl", "")),
                publishableKey = root.optString("supabasePublishableKey", "").trim(),
                driveFolderUrl = root.optString("driveFolderUrl", "").trim(),
                legacyCompatibilityMode = root.optBoolean("legacyCompatibilityMode", false),
                backendUrl = root.optString("backendUrl", "").trim()
            )
        }.getOrDefault(WorkspaceRecord())
    }

    fun saveWorkspace(record: WorkspaceRecord) {
        val clean = record.copy(
            owner = record.owner.copy(
                callName = record.owner.callName.trim().ifBlank { "Bos" },
                displayName = record.owner.displayName.trim(),
                memberId = record.owner.memberId.trim().lowercase(Locale.ROOT)
                    .ifBlank { "owner" }
            ),
            workspaceName = record.workspaceName.trim().ifBlank { "Ruang Kerja" },
            supabaseUrl = normalizeSupabaseUrl(record.supabaseUrl),
            publishableKey = record.publishableKey.trim(),
            driveFolderUrl = record.driveFolderUrl.trim(),
            backendUrl = record.backendUrl.trim()
        )
        val root = Vault.read(app, CONFIG_KEY)
            ?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
        root.put(
            "owner",
            JSONObject()
                .put("callName", clean.owner.callName)
                .put("displayName", clean.owner.displayName)
                .put("memberId", clean.owner.memberId)
        )
        root.put("workspaceName", clean.workspaceName)
        root.put("workspaceEnabled", clean.workspaceEnabled)
        root.put("supabaseUrl", clean.supabaseUrl)
        root.put("supabasePublishableKey", clean.publishableKey)
        root.put("driveFolderUrl", clean.driveFolderUrl)
        root.put("legacyCompatibilityMode", clean.legacyCompatibilityMode)
        root.put("backendUrl", clean.backendUrl)
        Vault.write(app, CONFIG_KEY, root.toString())
    }

    fun deviceToken(): String? =
        Vault.read(app, DEVICE_KEY)?.takeIf { it.isNotBlank() }

    fun saveDeviceToken(token: String) = Vault.write(app, DEVICE_KEY, token)

    fun bootstrapSecret(create: Boolean): String? {
        Vault.read(app, BOOTSTRAP_KEY)?.takeIf { it.isNotBlank() }?.let { return it }
        if (!create) return null
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val secret = bytes.joinToString("") { "%02x".format(it) }
        Vault.write(app, BOOTSTRAP_KEY, secret)
        return secret
    }

    fun clearBootstrapSecret() = Vault.erase(app, BOOTSTRAP_KEY)

    fun packets(): Map<String, String> {
        val raw = Vault.read(app, PACKETS_KEY) ?: return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return buildMap {
            root.keys().forEach { memberId ->
                root.optString(memberId).takeIf { it.isNotBlank() }
                    ?.let { put(memberId, it) }
            }
        }
    }

    fun savePackets(packets: Map<String, String>) {
        val root = JSONObject()
        packets.forEach { (memberId, packet) -> root.put(memberId, packet) }
        Vault.write(app, PACKETS_KEY, root.toString())
    }

    fun darkTheme(): Boolean =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .getBoolean("dark_theme", false)

    fun saveDarkTheme(enabled: Boolean) {
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .edit().putBoolean("dark_theme", enabled).apply()
    }

    /** Preferensi v3: pantau pesan latar belakang (badge belum dibaca)
     *  dan cek update otomatis dari GitHub Releases saat aplikasi dibuka. */
    fun monitorBackground(): Boolean =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .getBoolean("monitor_background", true)

    fun saveMonitorBackground(enabled: Boolean) {
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .edit().putBoolean("monitor_background", enabled).apply()
    }

    fun autoUpdateCheck(): Boolean =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .getBoolean("auto_update_check", true)

    fun saveAutoUpdateCheck(enabled: Boolean) {
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_update_check", enabled).apply()
    }

    /** Bunyi geser kartu deck Beranda (efek "flick" hasil sintesis;
     *  default menyala). */
    fun cardSoundEnabled(): Boolean =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .getBoolean("card_sound", true)

    fun saveCardSoundEnabled(enabled: Boolean) {
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .edit().putBoolean("card_sound", enabled).apply()
    }

    fun lastUpdateCheckMs(): Long =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .getLong("last_update_check_ms", 0L)

    fun saveLastUpdateCheckMs(value: Long) {
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)
            .edit().putLong("last_update_check_ms", value).apply()
    }

    /** Catat satu buka akun hari ini (tanggal yyyy-MM-dd -> jumlah
     *  buka), retensi 14 hari, untuk grafik "Aktivitas 7 Hari" di
     *  tab Monitor. Disimpan lokal, tanpa backend. */
    fun recordDailyOpen() {
        val prefs = app.getSharedPreferences("usage_stats", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val root = runCatching {
            JSONObject(prefs.getString(DAILY_OPENS_KEY, null) ?: "{}")
        }.getOrDefault(JSONObject())
        root.put(today, root.optInt(today, 0) + 1)
        val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
        val cutoffDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cutoff))
        root.keys().asSequence().toList().forEach { key ->
            if (key < cutoffDate) root.remove(key)
        }
        prefs.edit().putString(DAILY_OPENS_KEY, root.toString()).apply()
    }

    /** Peta tanggal yyyy-MM-dd -> jumlah buka akun hari itu. */
    fun dailyOpens(): Map<String, Int> {
        val prefs = app.getSharedPreferences("usage_stats", Context.MODE_PRIVATE)
        val root = runCatching {
            JSONObject(prefs.getString(DAILY_OPENS_KEY, null) ?: "{}")
        }.getOrDefault(JSONObject())
        return buildMap {
            root.keys().forEach { key -> put(key, root.optInt(key, 0)) }
        }
    }

    companion object {
        private const val ACCOUNTS_KEY = "accounts_json"
        private const val CONFIG_KEY = "workspace_config_v1"
        private const val DEVICE_KEY = "workspace_device_token_v1"
        private const val BOOTSTRAP_KEY = "sql_bootstrap_secret"
        private const val PACKETS_KEY = "agent_setup_packets_v1"
        private const val DAILY_OPENS_KEY = "daily_opens_json"

        fun normalizeSupabaseUrl(value: String): String {
            val trimmed = value.trim().trimEnd('/')
            val dashboard = Regex(
                "^https://supabase\\.com/dashboard/project/([a-z0-9]+).*$",
                RegexOption.IGNORE_CASE
            ).matchEntire(trimmed)
            return if (dashboard != null) {
                "https://${dashboard.groupValues[1].lowercase(Locale.ROOT)}.supabase.co"
            } else {
                trimmed
            }
        }

        fun sha256Hex(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }

        /** Ambil ID folder dari tautan Drive, atau dari ID polos.
         *  Mengembalikan null bila tautan tidak dikenali. */
        fun driveFolderId(value: String): String? {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) return null
            Regex("drive/folders/([A-Za-z0-9_-]+)")
                .find(trimmed)?.let { return it.groupValues[1] }
            if (Regex("^[A-Za-z0-9_-]{20,}$").matches(trimmed)) return trimmed
            return null
        }

        fun driveFolderWebUrl(value: String): String? =
            driveFolderId(value)?.let { "https://drive.google.com/drive/folders/$it" }
    }
}
