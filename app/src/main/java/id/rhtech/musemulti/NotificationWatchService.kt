package id.rhtech.musemulti

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * v4.0.9: mode "Notifikasi selalu aktif".
 *
 * Penyebab notifikasi kadang tidak muncul saat HP diam: polling
 * hanya hidup di MainActivity (mati saat proses dibunuh) dan
 * WorkManager paling cepat 15 menit, itu pun sering ditunda Doze
 * dan penghemat baterai pabrikan (mis. Infinix). Layanan latar
 * depan ini menjaga proses tetap hidup dan memeriksa Ruang Kerja
 * tiap 45 detik, jadi pesan agent dan permintaan keputusan tetap
 * masuk ke bilah notifikasi walau aplikasi tertutup dan HP terkunci.
 *
 * Harganya jujur: satu notifikasi tetap berprioritas rendah selama
 * mode ini menyala, dan sedikit baterai. Matikan saklarnya di
 * Pengaturan bila tidak mau; pemeriksaan WorkManager 15 menit tetap
 * jalan sebagai cadangan. Notifikasi akun Beranda tetap hanya dari
 * tab hangat selagi aplikasi hidup — layanan ini tidak menghidupkan
 * WebView.
 */
object NotificationWatchLogic {

    /** Jeda pemeriksaan normal layanan pemantau. */
    const val POLL_INTERVAL_MS = 45_000L

    /** Jeda maksimum saat pemeriksaan gagal beruntun (jaringan mati). */
    const val MAX_BACKOFF_MS = 5 * 60_000L

    /** Layanan hanya jalan bila kedua saklar menyala. */
    fun shouldRun(alwaysActive: Boolean, workspaceNotifications: Boolean): Boolean =
        alwaysActive && workspaceNotifications

    /** Jeda berikutnya: normal bila berhasil, mundur bertahap bila gagal. */
    fun nextDelayMs(consecutiveFailures: Int): Long {
        if (consecutiveFailures <= 0) return POLL_INTERVAL_MS
        val shifted = POLL_INTERVAL_MS shl consecutiveFailures.coerceAtMost(3)
        return shifted.coerceAtMost(MAX_BACKOFF_MS)
    }
}

object NotificationWatch {
    private const val APP_PREFS = "muse_app_prefs"
    private const val KEY_ALWAYS_ACTIVE = "notifications_always_active"

    /**
     * Saklar "Notifikasi selalu aktif" (default menyala, karena
     * keluhannya justru notifikasi hilang saat HP diam; pengguna
     * bisa mematikannya di Pengaturan).
     */
    fun isAlwaysActive(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ALWAYS_ACTIVE, true)

    fun setAlwaysActive(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ALWAYS_ACTIVE, enabled).apply()
        sync(context)
    }

    /** Nyalakan/matikan layanan mengikuti kedua saklar. */
    fun sync(context: Context) {
        val app = context.applicationContext
        if (NotificationWatchLogic.shouldRun(
                isAlwaysActive(app), WorkspaceNotifier.isEnabled(app)
            )
        ) {
            runCatching {
                ContextCompat.startForegroundService(
                    app, Intent(app, NotificationWatchService::class.java)
                )
            }
        } else {
            runCatching { app.stopService(Intent(app, NotificationWatchService::class.java)) }
        }
    }
}

class NotificationWatchService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val notification = MuseNotificationHelper.watchNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                MuseNotificationHelper.NOTIFICATION_ID_WATCH,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(MuseNotificationHelper.NOTIFICATION_ID_WATCH, notification)
        }
        scope.launch {
            var failures = 0
            while (isActive) {
                val ok = runCatching {
                    WorkspaceNotifier.check(
                        this@NotificationWatchService,
                        viewingWorkspace = WorkspaceNotifier.viewingWorkspaceNow
                    )
                }.getOrDefault(false)
                // v4.1.0: estafet antar-agent ikut diperiksa di sini
                // agar tetap berjalan saat aplikasi tertutup/HP diam.
                runCatching {
                    EstafetEngine.tick(this@NotificationWatchService)
                }
                failures = if (ok) 0 else failures + 1
                delay(NotificationWatchLogic.nextDelayMs(failures))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        START_STICKY

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

/** Hidupkan lagi layanan pemantau sesudah HP dinyalakan ulang. */
class NotificationWatchBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationWatch.sync(context)
        }
    }
}
