package id.rhtech.musemulti

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * v4.0.2: notifikasi bilah status untuk Ruang Kerja — pesan baru dari
 * agent serta persetujuan/pilihan yang menunggu keputusan Owner.
 *
 * Tanpa push (FCM): deteksi memakai polling RPC Supabase yang sudah
 * ada. Selagi proses aplikasi hidup, MainActivity memeriksa berkala
 * (~10 detik). v4.0.9 menambah mode "Notifikasi selalu aktif":
 * layanan latar depan memeriksa tiap 45 detik walau aplikasi
 * tertutup dan HP diam (penyebab lama notifikasi hilang: polling
 * MainActivity mati bersama proses, WorkManager 15 menit ditunda
 * Doze/penghemat baterai pabrikan). Bila mode itu dimatikan,
 * WorkManager memeriksa paling cepat tiap 15 menit sebagai
 * cadangan. Tetap bukan push seketika; batasan ini ditulis jujur
 * di catatan rilis dan README.
 *
 * Anti-duplikat/spam: watermark persisten (id pesan terakhir + id
 * persetujuan/pilihan yang sudah dinotifikasi). Pemeriksaan pertama
 * hanya menginisialisasi watermark tanpa notifikasi, agar riwayat
 * lama tidak membanjiri bilah notifikasi setelah update. Banyak pesan
 * baru digabung menjadi satu notifikasi ringkasan. Pesan Owner sendiri
 * dan pesan yang ditarik tidak dinotifikasi, dan tidak ada notifikasi
 * selagi Owner sedang membuka tab Ruang Kerja di latar depan.
 */

data class WorkspaceNotifierState(
    val initialized: Boolean = false,
    val lastMessageId: Long = 0L,
    val notifiedApprovalIds: Set<Long> = emptySet(),
    val notifiedChoiceIds: Set<Long> = emptySet()
)

data class WorkspaceMessageBatch(
    val count: Int,
    val senderCount: Int,
    val latestSenderName: String,
    val latestPreview: String
)

data class WorkspaceNotificationPlan(
    /** Ringkasan pesan baru yang perlu dinotifikasi; null = tidak ada. */
    val messages: WorkspaceMessageBatch?,
    /** Persetujuan pending yang belum pernah dinotifikasi. */
    val newApprovalCount: Int,
    /** Pilihan pending yang belum pernah dinotifikasi. */
    val newChoiceCount: Int,
    /** Total persetujuan + pilihan yang sedang menunggu keputusan. */
    val pendingDecisionCount: Int,
    val nextState: WorkspaceNotifierState
)

/** Pratinjau satu pesan untuk notifikasi; berkas/gambar disebut apa adanya. */
internal fun workspaceMessagePreview(message: MessageRecord): String {
    if (message.hasFileCard) {
        val name = message.fileName?.takeIf { it.isNotBlank() } ?: "berkas"
        val isImage = message.fileMime?.startsWith("image/") == true
        val caption = message.body.trim()
        val label = if (isImage) "Mengirim gambar: $name" else "Mengirim berkas: $name"
        return if (caption.isEmpty()) label else "$label — $caption"
    }
    return message.body.trim().replace(Regex("\\s+"), " ").take(140)
}

/**
 * Logika murni perencanaan notifikasi (diuji unit test).
 *
 * [approvals]/[choiceSets] null berarti pemuatan gagal: bagian itu
 * dilewati dan watermark-nya dipertahankan, agar kegagalan jaringan
 * sesaat tidak membuat persetujuan lama dinotifikasi ulang.
 */
internal fun planWorkspaceNotifications(
    state: WorkspaceNotifierState,
    snapshot: SnapshotRecord,
    approvals: List<ApprovalRecord>?,
    choiceSets: List<ChoiceSetRecord>?,
    ownerMemberId: String,
    viewingWorkspace: Boolean
): WorkspaceNotificationPlan {
    val pendingApprovals = approvals?.filter { it.status == "pending" }
    val pendingChoices = choiceSets?.filter { it.status == "pending" }
    val pendingDecisionCount =
        (pendingApprovals?.size ?: 0) + (pendingChoices?.size ?: 0)
    val maxMessageId = snapshot.messages.maxOfOrNull { it.id } ?: state.lastMessageId

    if (!state.initialized) {
        return WorkspaceNotificationPlan(
            messages = null,
            newApprovalCount = 0,
            newChoiceCount = 0,
            pendingDecisionCount = pendingDecisionCount,
            nextState = WorkspaceNotifierState(
                initialized = true,
                lastMessageId = maxMessageId,
                notifiedApprovalIds = pendingApprovals?.map { it.id }?.toSet()
                    ?: state.notifiedApprovalIds,
                notifiedChoiceIds = pendingChoices?.map { it.id }?.toSet()
                    ?: state.notifiedChoiceIds
            )
        )
    }

    val fresh = snapshot.messages
        .filter {
            it.id > state.lastMessageId &&
                it.memberId != ownerMemberId &&
                it.id !in snapshot.retractedIds
        }
        .sortedBy { it.id }
    val batch = if (fresh.isEmpty() || viewingWorkspace) {
        null
    } else {
        val latest = fresh.last()
        val senderName = snapshot.members
            .firstOrNull { it.id == latest.memberId }?.displayName
            ?.takeIf { it.isNotBlank() } ?: latest.memberId
        WorkspaceMessageBatch(
            count = fresh.size,
            senderCount = fresh.map { it.memberId }.distinct().size,
            latestSenderName = senderName,
            latestPreview = workspaceMessagePreview(latest)
        )
    }

    val newApprovals = pendingApprovals
        ?.count { it.id !in state.notifiedApprovalIds } ?: 0
    val newChoices = pendingChoices
        ?.count { it.id !in state.notifiedChoiceIds } ?: 0

    return WorkspaceNotificationPlan(
        messages = batch,
        newApprovalCount = if (viewingWorkspace) 0 else newApprovals,
        newChoiceCount = if (viewingWorkspace) 0 else newChoices,
        pendingDecisionCount = pendingDecisionCount,
        nextState = WorkspaceNotifierState(
            initialized = true,
            lastMessageId = maxOf(state.lastMessageId, maxMessageId),
            // Set yang sudah diputuskan tidak akan kembali; simpan
            // hanya id yang masih pending agar penyimpanan tidak tumbuh.
            notifiedApprovalIds = pendingApprovals?.map { it.id }?.toSet()
                ?: state.notifiedApprovalIds,
            notifiedChoiceIds = pendingChoices?.map { it.id }?.toSet()
                ?: state.notifiedChoiceIds
        )
    )
}

object WorkspaceNotifier {
    /**
     * v4.0.9: true selagi Owner membuka tab Ruang Kerja di latar
     * depan (diisi MainActivity). Layanan pemantau membacanya agar
     * tidak menotifikasi pesan yang sedang dilihat Owner.
     */
    @Volatile
    var viewingWorkspaceNow: Boolean = false

    private const val PREFS = "workspace_notifications"
    private const val APP_PREFS = "muse_app_prefs"
    private const val KEY_ENABLED = "workspace_notifications_enabled"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_LAST_MESSAGE_ID = "last_message_id"
    private const val KEY_APPROVAL_IDS = "notified_approval_ids"
    private const val KEY_CHOICE_IDS = "notified_choice_ids"
    private const val WORK_NAME = "workspace_notifications_periodic"

    /** Toggle "Notifikasi Ruang Kerja" di Pengaturan (default menyala). */
    fun isEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) schedule(context) else cancel(context)
    }

    /** Pemeriksaan latar belakang berkala (minimum 15 menit, Android). */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<WorkspaceNotificationWorker>(
            15, TimeUnit.MINUTES
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        ).build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
            )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(WORK_NAME)
    }

    private val lock = Any()

    /**
     * Satu pemeriksaan: muat snapshot + persetujuan + pilihan, rencanakan,
     * simpan watermark, lalu tampilkan notifikasi yang perlu. Aman
     * dipanggil bersamaan dari polling dalam aplikasi dan WorkManager —
     * watermark disimpan di dalam kunci sebelum notifikasi ditampilkan,
     * sehingga tidak ada notifikasi ganda.
     *
     * Mengembalikan false bila pemeriksaan gagal (mis. jaringan), agar
     * WorkManager dapat mencoba lagi.
     */
    suspend fun check(context: Context, viewingWorkspace: Boolean): Boolean {
        val app = context.applicationContext
        if (!isEnabled(app)) return true
        val store = TeamStore(app)
        val config = store.workspace()
        val token = store.deviceToken()
        if (!config.ready || token.isNullOrBlank()) return true

        val snapshot = try {
            WorkspaceApi.snapshot(config, token)
        } catch (failure: Exception) {
            return false
        }
        val approvals = runCatching { WorkspaceApi.approvals(config, token) }
            .getOrNull()
        val choiceSets = runCatching { WorkspaceApi.choiceSets(config, token) }
            .getOrNull()

        synchronized(lock) {
            if (!isEnabled(app)) return true
            val plan = planWorkspaceNotifications(
                state = loadState(app),
                snapshot = snapshot,
                approvals = approvals,
                choiceSets = choiceSets,
                ownerMemberId = config.owner.memberId,
                viewingWorkspace = viewingWorkspace
            )
            saveState(app, plan.nextState)
            plan.messages?.let { batch ->
                MuseNotificationHelper.showWorkspaceMessages(app, batch)
            }
            if (plan.newApprovalCount > 0 || plan.newChoiceCount > 0) {
                MuseNotificationHelper.showWorkspaceDecisions(
                    app,
                    newApprovalCount = plan.newApprovalCount,
                    newChoiceCount = plan.newChoiceCount,
                    pendingDecisionCount = plan.pendingDecisionCount
                )
            }
        }
        return true
    }

    private fun loadState(context: Context): WorkspaceNotifierState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fun ids(key: String): Set<Long> =
            prefs.getString(key, null)
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.toSet()
                ?: emptySet()
        return WorkspaceNotifierState(
            initialized = prefs.getBoolean(KEY_INITIALIZED, false),
            lastMessageId = prefs.getLong(KEY_LAST_MESSAGE_ID, 0L),
            notifiedApprovalIds = ids(KEY_APPROVAL_IDS),
            notifiedChoiceIds = ids(KEY_CHOICE_IDS)
        )
    }

    private fun saveState(context: Context, state: WorkspaceNotifierState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_INITIALIZED, state.initialized)
            .putLong(KEY_LAST_MESSAGE_ID, state.lastMessageId)
            .putString(KEY_APPROVAL_IDS, state.notifiedApprovalIds.joinToString(","))
            .putString(KEY_CHOICE_IDS, state.notifiedChoiceIds.joinToString(","))
            .apply()
    }
}

/** Pemeriksaan berkala saat aplikasi tertutup (WorkManager, >= 15 menit). */
class WorkspaceNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ok = WorkspaceNotifier.check(applicationContext, viewingWorkspace = false)
        // v4.1.0: cadangan pemeriksaan estafet bila layanan pemantau mati.
        runCatching { EstafetEngine.tick(applicationContext) }
        return if (ok) Result.success() else Result.retry()
    }
}
