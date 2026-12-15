package id.rhtech.musemulti

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

/**
 * v4.1.0: dua ide dari peraja v1.4.x, ditulis bersih sendiri.
 *
 * 1) Geser-untuk-balas: balasan mengutip pesan asal sebagai baris
 *    pertama berformat tetap `> Membalas @ID: "cuplikan"` agar agent
 *    yang membaca chat paham konteksnya tanpa perubahan backend, dan
 *    aplikasi menggambarnya sebagai blok kutipan.
 *
 * 2) Estafet otomatis antar-agent: Owner memilih urutan agent dan
 *    instruksi awal; aplikasi mengirim pesan @mention ke agent
 *    pertama, lalu setiap kali agent yang sedang ditunggu membalas,
 *    aplikasi otomatis meneruskan hasilnya ke agent berikutnya.
 *    State disimpan terenkripsi (Vault) beserta id pesan terakhir
 *    yang diproses, jadi restart aplikasi/HP tidak menggandakan
 *    atau menghilangkan langkah. Mesinnya diperiksa dari polling
 *    Ruang Kerja (5 detik), polling MainActivity (10 detik),
 *    layanan pemantau notifikasi (45 detik, jalan saat HP diam),
 *    dan WorkManager (15 menit) — mana pun yang hidup.
 */

// ---------------------------------------------------------------------
// Kutipan balasan (geser-untuk-balas)
// ---------------------------------------------------------------------

internal data class ReplyQuote(val memberId: String, val excerpt: String)

internal object ReplyQuoteLogic {
    const val MAX_EXCERPT_CHARS = 160

    private val QUOTE_LINE =
        Regex("""^> Membalas @([A-Za-z0-9_.\-]+): "(.*)"$""")

    /** Cuplikan satu baris dari badan pesan (kutipan lama dibuang). */
    fun excerptOf(body: String): String {
        val withoutQuote = parse(body)?.second ?: body
        val singleLine = withoutQuote.trim()
            .replace(Regex("\\s+"), " ")
            .replace("\"", "'")
        return if (singleLine.length <= MAX_EXCERPT_CHARS) {
            singleLine
        } else {
            singleLine.take(MAX_EXCERPT_CHARS - 1).trimEnd() + "\u2026"
        }
    }

    /** Badan pesan balasan lengkap: baris kutipan + teks Owner. */
    fun buildReplyBody(
        quotedMemberId: String,
        quotedBody: String,
        replyText: String
    ): String =
        "> Membalas @$quotedMemberId: \"${excerptOf(quotedBody)}\"\n" +
            replyText.trim()

    /**
     * Pisahkan baris kutipan pertama dari sisa badan pesan.
     * Mengembalikan null bila baris pertama bukan format kutipan
     * persis seperti yang dibuat [buildReplyBody] — pesan biasa
     * tidak pernah berubah tampilannya.
     */
    fun parse(body: String): Pair<ReplyQuote, String>? {
        val firstLine = body.lineSequence().firstOrNull() ?: return null
        val match = QUOTE_LINE.matchEntire(firstLine.trim()) ?: return null
        val rest = body.substring(firstLine.length).trimStart('\n', '\r')
        return ReplyQuote(
            memberId = match.groupValues[1],
            excerpt = match.groupValues[2]
        ) to rest
    }
}

// ---------------------------------------------------------------------
// Estafet antar-agent: state + mesin keputusan murni
// ---------------------------------------------------------------------

internal data class EstafetState(
    /** ID anggota berurutan, tanpa Owner, 2..6 agent. */
    val sequenceIds: List<String>,
    /** Nama tampilan sejajar [sequenceIds], untuk banner/notifikasi. */
    val sequenceNames: List<String>,
    /** Indeks agent yang sedang ditunggu balasannya. */
    val stepIndex: Int,
    val instruction: String,
    val followUp: String,
    val timeoutMinutes: Int,
    /** Kapan langkah saat ini dimulai (epoch ms). */
    val stepStartedAtMs: Long,
    /** Id pesan terakhir yang sudah diproses mesin estafet. */
    val lastProcessedMessageId: Long,
    /** Kapan estafet dimulai (epoch ms). */
    val startedAtMs: Long,
    /** >0 bila estafet sedang jeda menunggu keputusan Owner. */
    val pausedSinceMs: Long = 0L,
    /** Keputusan pending yang sudah ada saat langkah dimulai;
     *  hanya keputusan BARU di luar daftar ini yang menjeda. */
    val baselineApprovalIds: Set<Long> = emptySet(),
    val baselineChoiceIds: Set<Long> = emptySet()
) {
    val totalSteps: Int get() = sequenceIds.size
    val currentAgentId: String get() = sequenceIds[stepIndex]
    val currentAgentName: String
        get() = sequenceNames.getOrElse(stepIndex) { currentAgentId }
    val isLastStep: Boolean get() = stepIndex >= sequenceIds.lastIndex
    val isPaused: Boolean get() = pausedSinceMs > 0L
}

internal sealed interface EstafetDecision {
    /** Belum ada balasan dan belum timeout: terus menunggu. */
    data object Wait : EstafetDecision

    /** Keputusan baru menunggu Owner: jeda (timeout ikut berhenti). */
    data object Pause : EstafetDecision

    /** Keputusan sudah diputuskan: lanjut, jam langkah digeser. */
    data class Resume(val shiftedState: EstafetState) : EstafetDecision

    /** Agent membalas dan masih ada agent berikutnya. */
    data class Advance(val reply: MessageRecord) : EstafetDecision

    /** Agent terakhir membalas: estafet selesai. */
    data class Finish(val reply: MessageRecord) : EstafetDecision

    /** Tidak ada balasan sampai batas waktu langkah. */
    data object Timeout : EstafetDecision
}

internal object EstafetLogic {
    const val MIN_AGENTS = 2
    const val MAX_AGENTS = 6
    const val DEFAULT_FOLLOW_UP = "Lanjutkan dari hasil agent sebelumnya di atas."
    val TIMEOUT_CHOICES_MINUTES = listOf(5, 10, 20)

    fun validateSequence(ids: List<String>, ownerMemberId: String): String? = when {
        ids.size < MIN_AGENTS -> "Pilih minimal $MIN_AGENTS agent untuk estafet."
        ids.size > MAX_AGENTS -> "Maksimal $MAX_AGENTS agent dalam satu estafet."
        ids.distinct().size != ids.size -> "Agent yang sama tidak bisa dipilih dua kali."
        ownerMemberId in ids -> "Owner tidak ikut dalam urutan estafet."
        else -> null
    }

    /**
     * Balasan yang ditunggu: pesan pertama dari agent saat ini yang
     * id-nya lebih baru dari yang sudah diproses, tidak ditarik, dan
     * berbadan tidak kosong. Pesan Owner dan pesan lama tidak pernah
     * memicu langkah berikutnya.
     */
    fun findReply(
        state: EstafetState,
        messages: List<MessageRecord>,
        retractedIds: Set<Long>
    ): MessageRecord? = messages
        .filter {
            it.id > state.lastProcessedMessageId &&
                it.memberId == state.currentAgentId &&
                it.id !in retractedIds &&
                it.body.isNotBlank()
        }
        .minByOrNull { it.id }

    /**
     * Keputusan mesin untuk satu pemeriksaan. [hasNewPendingDecision]
     * true bila ada persetujuan/pilihan pending yang belum ada saat
     * langkah dimulai (dihitung pemanggil dari baseline state).
     * Balasan yang sudah tiba selalu menang atas timeout dan jeda,
     * agar hasil agent tidak hilang.
     */
    fun evaluate(
        state: EstafetState,
        messages: List<MessageRecord>,
        retractedIds: Set<Long>,
        hasNewPendingDecision: Boolean,
        nowMs: Long
    ): EstafetDecision {
        findReply(state, messages, retractedIds)?.let { reply ->
            return if (state.isLastStep) {
                EstafetDecision.Finish(reply)
            } else {
                EstafetDecision.Advance(reply)
            }
        }
        if (hasNewPendingDecision) {
            return if (state.isPaused) EstafetDecision.Wait
            else EstafetDecision.Pause
        }
        if (state.isPaused) {
            // Jeda selesai: geser awal langkah sebesar lama jeda
            // supaya waktu menunggu keputusan tidak memakan timeout.
            val pauseMs = (nowMs - state.pausedSinceMs).coerceAtLeast(0L)
            return EstafetDecision.Resume(
                state.copy(
                    stepStartedAtMs = state.stepStartedAtMs + pauseMs,
                    pausedSinceMs = 0L
                )
            )
        }
        val deadlineMs = state.stepStartedAtMs + state.timeoutMinutes * 60_000L
        return if (nowMs >= deadlineMs) {
            EstafetDecision.Timeout
        } else {
            EstafetDecision.Wait
        }
    }

    /** Pesan Owner untuk langkah pertama. */
    fun firstStepMessage(state: EstafetState): String =
        "@${state.currentAgentId} ${state.instruction.trim()}\n\n" +
            "(Estafet otomatis langkah 1 dari ${state.totalSteps}: " +
            "${state.sequenceNames.joinToString(" \u2192 ")}. " +
            "Balasanmu diteruskan aplikasi ke agent berikutnya.)"

    /** Pesan Owner meneruskan hasil agent sebelumnya. */
    fun nextStepMessage(
        state: EstafetState,
        previousReply: MessageRecord
    ): String {
        val nextIndex = state.stepIndex + 1
        val nextId = state.sequenceIds[nextIndex]
        val previousName = state.currentAgentName
        return "@$nextId ${state.followUp.trim()}\n\n" +
            "> Hasil @$previousName: " +
            "\"${ReplyQuoteLogic.excerptOf(previousReply.body)}\"\n\n" +
            "(Estafet otomatis langkah ${nextIndex + 1} dari " +
            "${state.totalSteps}: " +
            "${state.sequenceNames.joinToString(" \u2192 ")}.)"
    }

    /** Pesan penutup sesudah agent terakhir membalas. */
    fun finishMessage(state: EstafetState): String =
        "Estafet selesai: " +
            state.sequenceNames.joinToString(" \u2192 ") +
            " (${state.totalSteps} langkah). Hasil terakhir dari " +
            "@${state.currentAgentId} ada di pesan sebelumnya."

    /** Pesan saat langkah melewati batas waktu. */
    fun timeoutMessage(state: EstafetState): String =
        "Estafet berhenti di langkah ${state.stepIndex + 1} dari " +
            "${state.totalSteps}: tidak ada balasan dari " +
            "@${state.currentAgentId} dalam ${state.timeoutMinutes} menit. " +
            "Mulai estafet baru bila ingin mencoba lagi."

    /** Teks banner status di Ruang Kerja. */
    fun bannerText(state: EstafetState, nowMs: Long): String {
        val elapsedMinutes =
            ((nowMs - state.stepStartedAtMs).coerceAtLeast(0L) / 60_000L)
        val waiting = if (state.isPaused) {
            "jeda, menunggu keputusan Anda"
        } else {
            "menunggu @${state.currentAgentId}"
        }
        return "Estafet langkah ${state.stepIndex + 1}/${state.totalSteps} " +
            "(${state.sequenceNames.joinToString(" \u2192 ")}) \u00b7 " +
            "$waiting \u00b7 ${elapsedMinutes} mnt"
    }
}

// ---------------------------------------------------------------------
// Penyimpanan state (terenkripsi) + mesin yang menjalankan estafet
// ---------------------------------------------------------------------

internal object EstafetStore {
    private const val KEY = "estafet_state_v1"

    fun load(context: Context): EstafetState? {
        val raw = Vault.read(context.applicationContext, KEY) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            fun strings(name: String): List<String> {
                val array = root.optJSONArray(name) ?: JSONArray()
                return List(array.length()) { array.optString(it) }
                    .filter { it.isNotBlank() }
            }
            fun longs(name: String): Set<Long> {
                val array = root.optJSONArray(name) ?: JSONArray()
                return buildSet {
                    for (i in 0 until array.length()) add(array.optLong(i))
                }
            }
            val ids = strings("sequenceIds")
            if (ids.size < EstafetLogic.MIN_AGENTS) return null
            EstafetState(
                sequenceIds = ids,
                sequenceNames = strings("sequenceNames"),
                stepIndex = root.optInt("stepIndex", 0)
                    .coerceIn(0, ids.lastIndex),
                instruction = root.optString("instruction"),
                followUp = root.optString(
                    "followUp", EstafetLogic.DEFAULT_FOLLOW_UP
                ),
                timeoutMinutes = root.optInt("timeoutMinutes", 10),
                stepStartedAtMs = root.optLong("stepStartedAtMs"),
                lastProcessedMessageId =
                    root.optLong("lastProcessedMessageId"),
                startedAtMs = root.optLong("startedAtMs"),
                pausedSinceMs = root.optLong("pausedSinceMs"),
                baselineApprovalIds = longs("baselineApprovalIds"),
                baselineChoiceIds = longs("baselineChoiceIds")
            )
        }.getOrNull()
    }

    fun save(context: Context, state: EstafetState?) {
        if (state == null) {
            Vault.erase(context.applicationContext, KEY)
            return
        }
        val root = JSONObject()
            .put("sequenceIds", JSONArray(state.sequenceIds))
            .put("sequenceNames", JSONArray(state.sequenceNames))
            .put("stepIndex", state.stepIndex)
            .put("instruction", state.instruction)
            .put("followUp", state.followUp)
            .put("timeoutMinutes", state.timeoutMinutes)
            .put("stepStartedAtMs", state.stepStartedAtMs)
            .put("lastProcessedMessageId", state.lastProcessedMessageId)
            .put("startedAtMs", state.startedAtMs)
            .put("pausedSinceMs", state.pausedSinceMs)
            .put(
                "baselineApprovalIds",
                JSONArray(state.baselineApprovalIds.toList())
            )
            .put(
                "baselineChoiceIds",
                JSONArray(state.baselineChoiceIds.toList())
            )
        Vault.write(context.applicationContext, KEY, root.toString())
    }
}

/**
 * Menjalankan estafet: memulai, membatalkan, dan memeriksa balasan.
 * Semua jalan masuk (polling UI, layanan pemantau, WorkManager)
 * melewati kunci yang sama dan state disimpan SEBELUM pesan langkah
 * berikutnya dikirim sejauh mungkin, supaya satu balasan hanya
 * memicu tepat satu langkah berikutnya.
 */
internal object EstafetEngine {
    private val mutex = Mutex()

    fun current(context: Context): EstafetState? =
        EstafetStore.load(context)

    /**
     * Mulai estafet baru. Mengembalikan pesan galat Bahasa Indonesia
     * bila gagal, null bila berhasil. Hanya satu estafet dalam satu
     * waktu.
     */
    suspend fun start(
        context: Context,
        sequenceIds: List<String>,
        sequenceNames: List<String>,
        instruction: String,
        followUp: String,
        timeoutMinutes: Int
    ): String? = mutex.withLock {
        val app = context.applicationContext
        if (EstafetStore.load(app) != null) {
            return "Masih ada estafet yang berjalan. Batalkan dulu " +
                "sebelum memulai yang baru."
        }
        val store = TeamStore(app)
        val config = store.workspace()
        val token = store.deviceToken()
        if (!config.ready || token.isNullOrBlank()) {
            return "Ruang Kerja belum terhubung."
        }
        EstafetLogic.validateSequence(sequenceIds, config.owner.memberId)
            ?.let { return it }
        if (instruction.isBlank()) return "Isi instruksi awal dulu."
        val now = System.currentTimeMillis()
        val state = EstafetState(
            sequenceIds = sequenceIds,
            sequenceNames = sequenceNames,
            stepIndex = 0,
            instruction = instruction.trim(),
            followUp = followUp.trim()
                .ifBlank { EstafetLogic.DEFAULT_FOLLOW_UP },
            timeoutMinutes = timeoutMinutes,
            stepStartedAtMs = now,
            lastProcessedMessageId = 0L,
            startedAtMs = now
        )
        try {
            // Baseline: pesan dan keputusan yang sudah ada sebelum
            // estafet dimulai tidak boleh memicu/menjeda langkah 1.
            val before = WorkspaceApi.snapshot(config, token)
            val baseline = state.copy(
                lastProcessedMessageId =
                    before.messages.maxOfOrNull { it.id } ?: 0L,
                baselineApprovalIds = pendingApprovalIds(config, token),
                baselineChoiceIds = pendingChoiceIds(config, token)
            )
            WorkspaceApi.send(
                config, token, EstafetLogic.firstStepMessage(baseline)
            )
            val after = runCatching {
                WorkspaceApi.snapshot(config, token)
            }.getOrNull()
            EstafetStore.save(
                app,
                baseline.copy(
                    stepStartedAtMs = System.currentTimeMillis(),
                    lastProcessedMessageId = maxOf(
                        baseline.lastProcessedMessageId,
                        after?.messages?.maxOfOrNull { it.id } ?: 0L
                    )
                )
            )
            // Pastikan layanan pemantau hidup agar estafet tetap
            // berjalan saat HP diam (mengikuti saklar notifikasi).
            NotificationWatch.sync(app)
            null
        } catch (failure: Exception) {
            WorkspaceApi.friendly(failure)
        }
    }

    /** Batalkan estafet berjalan; memberi tahu agent lewat chat. */
    suspend fun cancel(context: Context) = mutex.withLock {
        val app = context.applicationContext
        val state = EstafetStore.load(app) ?: return@withLock
        EstafetStore.save(app, null)
        val store = TeamStore(app)
        val config = store.workspace()
        val token = store.deviceToken()
        if (config.ready && !token.isNullOrBlank()) {
            runCatching {
                WorkspaceApi.send(
                    config, token,
                    "Estafet dibatalkan di langkah " +
                        "${state.stepIndex + 1} dari ${state.totalSteps} " +
                        "(sedang menunggu @${state.currentAgentId})."
                )
            }
        }
        MuseNotificationHelper.showEstafet(
            app, "Estafet dibatalkan",
            "Estafet ${state.sequenceNames.joinToString(" \u2192 ")} " +
                "dihentikan."
        )
    }

    /**
     * Satu pemeriksaan mesin. Aman dipanggil berkala dari mana pun;
     * diam saja bila tidak ada estafet berjalan.
     */
    suspend fun tick(context: Context) = mutex.withLock {
        val app = context.applicationContext
        val state = EstafetStore.load(app) ?: return@withLock
        val store = TeamStore(app)
        val config = store.workspace()
        val token = store.deviceToken()
        if (!config.ready || token.isNullOrBlank()) return@withLock
        val snapshot = runCatching {
            WorkspaceApi.snapshot(config, token)
        }.getOrNull() ?: return@withLock
        val approvalIds = pendingApprovalIds(config, token)
        val choiceIds = pendingChoiceIds(config, token)
        val hasNewPendingDecision =
            approvalIds.any { it !in state.baselineApprovalIds } ||
                choiceIds.any { it !in state.baselineChoiceIds }
        val now = System.currentTimeMillis()
        when (
            val decision = EstafetLogic.evaluate(
                state = state,
                messages = snapshot.messages,
                retractedIds = snapshot.retractedIds,
                hasNewPendingDecision = hasNewPendingDecision,
                nowMs = now
            )
        ) {
            EstafetDecision.Wait -> Unit
            EstafetDecision.Pause -> {
                EstafetStore.save(app, state.copy(pausedSinceMs = now))
                MuseNotificationHelper.showEstafet(
                    app, "Estafet jeda",
                    "Menunggu keputusan Anda sebelum lanjut ke " +
                        "@${state.currentAgentId}."
                )
            }
            is EstafetDecision.Resume -> {
                EstafetStore.save(app, decision.shiftedState)
            }
            is EstafetDecision.Advance -> {
                val nextState = state.copy(
                    stepIndex = state.stepIndex + 1,
                    stepStartedAtMs = now,
                    pausedSinceMs = 0L,
                    // Klaim balasan ini dulu sebelum mengirim, agar
                    // pemeriksaan bersamaan tidak mengirim dua kali.
                    lastProcessedMessageId = maxOf(
                        state.lastProcessedMessageId, decision.reply.id
                    ),
                    baselineApprovalIds = approvalIds,
                    baselineChoiceIds = choiceIds
                )
                EstafetStore.save(app, nextState)
                val sent = runCatching {
                    WorkspaceApi.send(
                        config, token,
                        EstafetLogic.nextStepMessage(state, decision.reply)
                    )
                }.isSuccess
                if (sent) {
                    val after = runCatching {
                        WorkspaceApi.snapshot(config, token)
                    }.getOrNull()
                    EstafetStore.save(
                        app,
                        nextState.copy(
                            stepStartedAtMs = System.currentTimeMillis(),
                            lastProcessedMessageId = maxOf(
                                nextState.lastProcessedMessageId,
                                after?.messages?.maxOfOrNull { it.id } ?: 0L
                            )
                        )
                    )
                    MuseNotificationHelper.showEstafet(
                        app, "Estafet lanjut",
                        "${state.currentAgentName} selesai, diteruskan " +
                            "ke ${nextState.currentAgentName} " +
                            "(langkah ${nextState.stepIndex + 1}/" +
                            "${nextState.totalSteps})."
                    )
                }
                // Bila kirim gagal (jaringan), state sudah maju dan
                // balasan terklaim; langkah berikutnya tidak terkirim
                // ulang otomatis — banner tetap menunjukkan agent
                // yang ditunggu dan Bos bisa membatalkan/memulai lagi.
                // Ini pilihan sadar anti-duplikat.
            }
            is EstafetDecision.Finish -> {
                EstafetStore.save(app, null)
                runCatching {
                    WorkspaceApi.send(
                        config, token, EstafetLogic.finishMessage(state)
                    )
                }
                MuseNotificationHelper.showEstafet(
                    app, "Estafet selesai",
                    state.sequenceNames.joinToString(" \u2192 ") +
                        " selesai (${state.totalSteps} langkah)."
                )
            }
            EstafetDecision.Timeout -> {
                EstafetStore.save(app, null)
                runCatching {
                    WorkspaceApi.send(
                        config, token, EstafetLogic.timeoutMessage(state)
                    )
                }
                MuseNotificationHelper.showEstafet(
                    app, "Estafet berhenti",
                    "Tidak ada balasan dari ${state.currentAgentName} " +
                        "dalam ${state.timeoutMinutes} menit."
                )
            }
        }
    }

    private suspend fun pendingApprovalIds(
        config: WorkspaceRecord,
        token: String
    ): Set<Long> = runCatching {
        WorkspaceApi.approvals(config, token)
            .filter { it.status == "pending" }
            .map { it.id }
            .toSet()
    }.getOrDefault(emptySet())

    private suspend fun pendingChoiceIds(
        config: WorkspaceRecord,
        token: String
    ): Set<Long> = runCatching {
        WorkspaceApi.choiceSets(config, token)
            .filter { it.status == "pending" }
            .map { it.id }
            .toSet()
    }.getOrDefault(emptySet())
}
