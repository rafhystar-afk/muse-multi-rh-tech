package id.rhtech.musemulti

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Penyimpanan konfigurasi tim RH Tech — port dari LocalStore kode bersih
 * (v3.0.0-alpha.1-5). Akun disimpan AccountRepository (SharedPreferences
 * "muse_multi_accounts" yang sama, jadi akun alpha.5 terbawa); di sini
 * hanya konfigurasi Ruang Kerja / Profil Owner / token perangkat / paket
 * agent / preferensi UI.
 *
 * MIGRASI: Vault memakai SharedPreferences "rh_tech_secure_values" dan
 * alias AndroidKeyStore "muse_multi_rh_tech_local_config" yang SAMA
 * dengan kode bersih, dan package + sertifikat signing juga sama — jadi
 * konfigurasi terenkripsi (Supabase URL/key, token perangkat, paket
 * agent, rahasia bootstrap) dari alpha.5 dapat dibaca langsung tanpa
 * penyiapan ulang.
 */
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

class TeamStore(context: Context) {
    private val app = context.applicationContext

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

    private fun uiPrefs() =
        app.getSharedPreferences("ui_preferences", Context.MODE_PRIVATE)

    fun darkTheme(): Boolean = uiPrefs().getBoolean("dark_theme", false)

    fun saveDarkTheme(enabled: Boolean) {
        uiPrefs().edit().putBoolean("dark_theme", enabled).apply()
    }

    /** Preferensi v3: pantau pesan latar belakang (badge belum dibaca)
     *  dan cek update otomatis dari GitHub Releases saat aplikasi dibuka. */
    fun monitorBackground(): Boolean = uiPrefs().getBoolean("monitor_background", true)

    fun saveMonitorBackground(enabled: Boolean) {
        uiPrefs().edit().putBoolean("monitor_background", enabled).apply()
    }

    fun autoUpdateCheck(): Boolean = uiPrefs().getBoolean("auto_update_check", true)

    fun saveAutoUpdateCheck(enabled: Boolean) {
        uiPrefs().edit().putBoolean("auto_update_check", enabled).apply()
    }

    /** Bunyi geser kartu deck Beranda (efek "flick" hasil sintesis;
     *  default menyala). */
    fun cardSoundEnabled(): Boolean = uiPrefs().getBoolean("card_sound", true)

    fun saveCardSoundEnabled(enabled: Boolean) {
        uiPrefs().edit().putBoolean("card_sound", enabled).apply()
    }

    fun lastUpdateCheckMs(): Long = uiPrefs().getLong("last_update_check_ms", 0L)

    fun saveLastUpdateCheckMs(value: Long) {
        uiPrefs().edit().putLong("last_update_check_ms", value).apply()
    }

    /** Migrasi sekali jalan (alpha.6): preferensi peraja lama di
     *  "muse_app_prefs" (card_sound_enabled, bg_monitor_enabled)
     *  disalin ke "ui_preferences" bila kunci barunya belum ada.
     *  Dipanggil sekali saat aplikasi dibuka. */
    fun migrateLegacyAppPrefs() {
        val legacy = app.getSharedPreferences("muse_app_prefs", Context.MODE_PRIVATE)
        val target = uiPrefs()
        val editor = target.edit()
        var changed = false
        if (!target.contains("card_sound") && legacy.contains("card_sound_enabled")) {
            editor.putBoolean("card_sound", legacy.getBoolean("card_sound_enabled", true))
            changed = true
        }
        if (!target.contains("monitor_background") && legacy.contains("bg_monitor_enabled")) {
            editor.putBoolean(
                "monitor_background",
                legacy.getBoolean("bg_monitor_enabled", true)
            )
            changed = true
        }
        if (changed) editor.apply()
    }

    /** Peta tanggal yyyy-MM-dd -> jumlah buka akun hari itu, untuk grafik
     *  "Aktivitas 7 Hari" di tab Monitor. Menggabungkan dua sumber:
     *  "usage_stats" (kode bersih alpha.2-5) dan "muse_multi_accounts"
     *  (basis peraja) — jadi riwayat buka lama tetap terhitung. */
    fun dailyOpens(): Map<String, Int> {
        val merged = mutableMapOf<String, Int>()
        listOf("usage_stats", "muse_multi_accounts").forEach { prefsName ->
            val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val root = runCatching {
                JSONObject(prefs.getString(DAILY_OPENS_KEY, null) ?: "{}")
            }.getOrDefault(JSONObject())
            root.keys().forEach { key ->
                merged[key] = maxOf(merged[key] ?: 0, root.optInt(key, 0))
            }
        }
        return merged
    }

    companion object {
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

        /** Teks tanggal buka terakhir, "Dibuka dd MMM, HH:mm". */
        fun openedText(): String =
            "Dibuka " + SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(Date())
    }
}
