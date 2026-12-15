package id.rhtech.musemulti

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

object MuseNotificationHelper {
    const val EXTRA_ACCOUNT_ID = "extra_account_id"
    const val EXTRA_OPEN_DOWNLOADS = "extra_open_downloads"
    // v4.0.2: ketuk notifikasi Ruang Kerja membuka tab Ruang Kerja;
    // notifikasi keputusan sekalian membuka panel lonceng keputusan.
    const val EXTRA_OPEN_WORKSPACE = "extra_open_workspace"
    const val EXTRA_OPEN_DECISIONS = "extra_open_decisions"
    private const val CHANNEL_MESSAGES = "muse_incoming_messages"
    private const val CHANNEL_APPROVALS = "muse_approvals"
    private const val CHANNEL_DOWNLOADS = "unduhan"
    // v4.0.9: notifikasi tetap layanan pemantau notifikasi.
    private const val CHANNEL_WATCH = "pantau_notifikasi"
    const val NOTIFICATION_ID_WATCH = 4109

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Pesan Masuk Muse",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pesan baru Ruang Kerja dan balasan akun Muse AI"
        }

        val approvalChannel = NotificationChannel(
            CHANNEL_APPROVALS,
            "Persetujuan Muse",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi persetujuan dan pilihan Ruang Kerja yang menunggu keputusan Anda"
        }

        // alpha.16: unduhan blob dari muse.ai selesai/gagal.
        val downloadChannel = NotificationChannel(
            CHANNEL_DOWNLOADS,
            "Unduhan",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifikasi unduhan berkas dari muse.ai selesai atau gagal"
        }

        val watchChannel = NotificationChannel(
            CHANNEL_WATCH,
            "Pantau Notifikasi",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Penanda mode Notifikasi selalu aktif sedang jalan"
            setShowBadge(false)
        }

        manager.createNotificationChannel(msgChannel)
        manager.createNotificationChannel(approvalChannel)
        manager.createNotificationChannel(downloadChannel)
        manager.createNotificationChannel(watchChannel)
    }

    /**
     * v4.0.9: notifikasi tetap (ongoing) berprioritas rendah untuk
     * layanan pemantau "Notifikasi selalu aktif". Ketuk membuka
     * aplikasi. Hilang saat saklarnya dimatikan di Pengaturan.
     */
    fun watchNotification(context: Context): android.app.Notification {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_WATCH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_WATCH)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle("Notifikasi Ruang Kerja selalu aktif")
            .setContentText("Memantau pesan agent dan permintaan keputusan")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(pendingIntent)
            .build()
    }

    /** Hapus sisa kanal VPN v4.0.8 sesudah fitur VPN dicabut (v4.0.9). */
    fun deleteLegacyVpnChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as? NotificationManager ?: return
        runCatching { manager.deleteNotificationChannel("vpn") }
        runCatching { NotificationManagerCompat.from(context).cancel(4108) }
    }

    fun showIncomingMessage(
        context: Context,
        accountId: String,
        accountLabel: String,
        preview: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val contentText = preview.trim().ifEmpty { "Ada pesan baru di akun $accountLabel" }
        val pendingIntent = buildAccountPendingIntent(context, accountId, requestCodeOffset = 100)

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle("$accountLabel • Pesan Baru")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("msg_$accountId").hashCode(), notification)
        }
    }

    fun showApprovalAlert(
        context: Context,
        accountId: String,
        accountLabel: String,
        count: Int
    ) {
        if (count <= 0 || !canPostNotifications(context)) return
        ensureChannels(context)

        val contentText = "$count permintaan persetujuan menunggu di $accountLabel"
        val pendingIntent = buildAccountPendingIntent(context, accountId, requestCodeOffset = 200)

        val notification = NotificationCompat.Builder(context, CHANNEL_APPROVALS)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle("$accountLabel • Approval Dibutuhkan")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("appr_$accountId").hashCode(), notification)
        }
    }

    /**
     * v4.0.2: ringkasan pesan Ruang Kerja baru (satu notifikasi untuk
     * banyak pesan). Ketuk membuka tab Ruang Kerja. Id notifikasi tetap
     * agar ringkasan berikutnya menggantikan yang lama, bukan menumpuk.
     */
    fun showWorkspaceMessages(context: Context, batch: WorkspaceMessageBatch) {
        if (batch.count <= 0 || !canPostNotifications(context)) return
        ensureChannels(context)
        val title = if (batch.count == 1) {
            "Ruang Kerja • ${batch.latestSenderName}"
        } else {
            "Ruang Kerja • ${batch.count} pesan baru"
        }
        val text = if (batch.count == 1) {
            batch.latestPreview
        } else {
            "${batch.latestSenderName}: ${batch.latestPreview}"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setNumber(batch.count)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(
                buildWorkspacePendingIntent(context, openDecisions = false)
            )
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_WORKSPACE_MESSAGES, notification)
        }
    }

    /**
     * v4.0.2: persetujuan/pilihan baru yang menunggu keputusan Owner.
     * Ketuk membuka tab Ruang Kerja sekaligus panel lonceng keputusan.
     */
    fun showWorkspaceDecisions(
        context: Context,
        newApprovalCount: Int,
        newChoiceCount: Int,
        pendingDecisionCount: Int
    ) {
        if ((newApprovalCount <= 0 && newChoiceCount <= 0) ||
            !canPostNotifications(context)
        ) return
        ensureChannels(context)
        val parts = mutableListOf<String>()
        if (newApprovalCount > 0) parts += "$newApprovalCount persetujuan"
        if (newChoiceCount > 0) parts += "$newChoiceCount pilihan"
        val text = "${parts.joinToString(" dan ")} menunggu keputusan Anda" +
            if (pendingDecisionCount > newApprovalCount + newChoiceCount) {
                " (total $pendingDecisionCount menunggu)"
            } else {
                ""
            }
        val notification = NotificationCompat.Builder(context, CHANNEL_APPROVALS)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle("Ruang Kerja • Keputusan dibutuhkan")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setNumber(pendingDecisionCount)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(
                buildWorkspacePendingIntent(context, openDecisions = true)
            )
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_WORKSPACE_DECISIONS, notification)
        }
    }

    private fun buildWorkspacePendingIntent(
        context: Context,
        openDecisions: Boolean
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_WORKSPACE, true)
            putExtra(EXTRA_OPEN_DECISIONS, openDecisions)
        }
        return PendingIntent.getActivity(
            context,
            if (openDecisions) REQUEST_CODE_DECISIONS else REQUEST_CODE_MESSAGES,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private const val NOTIFICATION_ID_WORKSPACE_MESSAGES = 4102
    private const val NOTIFICATION_ID_WORKSPACE_DECISIONS = 4103
    private const val REQUEST_CODE_MESSAGES = 4102
    private const val REQUEST_CODE_DECISIONS = 4103

    /**
     * v4.1.0: kemajuan estafet antar-agent (lanjut/jeda/selesai/
     * berhenti/dibatalkan). Ketuk membuka tab Ruang Kerja. Id tetap
     * agar kabar berikutnya menggantikan yang lama.
     */
    fun showEstafet(context: Context, title: String, text: String) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle("Ruang Kerja \u2022 $title")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(
                buildWorkspacePendingIntent(context, openDecisions = false)
            )
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_ESTAFET, notification)
        }
    }

    private const val NOTIFICATION_ID_ESTAFET = 4110

    /**
     * alpha.16: notifikasi unduhan blob selesai/gagal. Ketuk membuka
     * berkasnya (URI MediaStore, atau FileProvider untuk berkas lama
     * Android < 10); bila berkas tidak bisa dibuka, ketuk membuka
     * daftar Unduhan dalam aplikasi. Bila izin notifikasi ditolak,
     * fungsi ini diam saja dan unduhan tetap berjalan.
     */
    fun showDownloadFinished(
        context: Context,
        fileName: String,
        uriString: String?,
        filePath: String?,
        mime: String,
        success: Boolean
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val content = downloadNotificationContent(fileName, success)
        val pendingIntent = buildDownloadPendingIntent(context, fileName, uriString, filePath, mime, success)

        val notification = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_notif_muse)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("dl_${fileName}_${System.currentTimeMillis()}").hashCode(), notification)
        }
    }

    private fun buildDownloadPendingIntent(
        context: Context,
        fileName: String,
        uriString: String?,
        filePath: String?,
        mime: String,
        success: Boolean
    ): PendingIntent {
        val requestCode = ("dl_open_${fileName}_${System.currentTimeMillis()}").hashCode()
        if (success) {
            val uri: Uri? = uriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
                ?: filePath?.let { path ->
                    runCatching {
                        val file = File(path)
                        if (!file.exists()) null
                        else FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                    }.getOrNull()
                }
            if (uri != null) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime.ifBlank { "*/*" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                // Hanya pakai ACTION_VIEW bila ada aplikasi yang bisa
                // membukanya; selain itu jatuh ke daftar Unduhan.
                val resolvable = runCatching {
                    context.packageManager.queryIntentActivities(viewIntent, 0).isNotEmpty()
                }.getOrDefault(false)
                if (resolvable) {
                    return PendingIntent.getActivity(
                        context,
                        requestCode,
                        viewIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
        }
        val fallback = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DOWNLOADS, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            fallback,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAccountPendingIntent(
        context: Context,
        accountId: String,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACCOUNT_ID, accountId)
        }
        return PendingIntent.getActivity(
            context,
            accountId.hashCode() + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
