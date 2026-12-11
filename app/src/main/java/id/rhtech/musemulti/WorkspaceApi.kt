package id.rhtech.musemulti

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class MemberRecord(
    val id: String,
    val displayName: String,
    val role: String,
    val colorHex: String,
    val isOwner: Boolean,
    /** Terakhir kali agent memakai tokennya (heartbeat/snapshot/kirim).
     *  Kosong bila token belum pernah dipakai. */
    val lastActiveAt: String = ""
)

data class MessageRecord(
    val id: Long,
    val memberId: String,
    val body: String,
    val createdAt: String,
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val fileUrl: String = "",
    val fileMime: String = ""
)

data class SnapshotRecord(
    val members: List<MemberRecord>,
    val messages: List<MessageRecord>,
    val retractedIds: Set<Long>
)

data class TaskRecord(
    val id: Long,
    val title: String,
    val detail: String,
    val ownerMemberId: String,
    val status: String,
    val createdByMemberId: String
)

data class StepRecord(
    val stepId: Long,
    val label: String,
    val isDone: Boolean,
    val sortOrder: Int,
    val completedBy: String,
    val parentTaskId: Long
)

data class ApprovalRecord(
    val id: Long,
    val requesterMemberId: String,
    val action: String,
    val detail: String,
    val reason: String,
    val impact: String,
    val status: String,
    val note: String,
    val decidedByMemberId: String,
    val createdAt: String,
    val decidedAt: String
)

data class ChoiceOptionRecord(
    val id: Long,
    val setId: Long,
    val label: String,
    val detail: String,
    val pros: String,
    val cons: String,
    val position: Int
)

data class ChoiceSetRecord(
    val id: Long,
    val requesterMemberId: String,
    val title: String,
    val description: String,
    val status: String,
    val decidedOptionId: Long,
    val decidedByMemberId: String,
    val createdAt: String,
    val decidedAt: String,
    val options: List<ChoiceOptionRecord>
)

data class AgentGrant(
    val memberId: String,
    val displayName: String,
    val token: String
)

data class BootstrapOutcome(
    val deviceToken: String,
    val agents: List<AgentGrant>
)

class WorkspaceException(message: String) : Exception(message)

object WorkspaceApi {
    suspend fun bootstrap(
        config: WorkspaceRecord,
        secret: String,
        members: JSONArray
    ): BootstrapOutcome {
        val body = JSONObject()
            .put("p_bootstrap_secret", secret)
            .put("p_owner_id", config.owner.memberId)
            .put(
                "p_owner_name",
                config.owner.displayName.ifBlank { config.owner.callName }
            )
            .put("p_workspace_name", config.workspaceName)
            .put("p_members", members)
        val result = rpcObject(config, "mm_bootstrap", body)
        val agents = result.optJSONArray("agents") ?: JSONArray()
        return BootstrapOutcome(
            deviceToken = result.getString("device_token"),
            agents = List(agents.length()) { index ->
                val item = agents.getJSONObject(index)
                AgentGrant(
                    memberId = item.getString("member_id"),
                    displayName = item.optString("display_name", item.getString("member_id")),
                    token = item.getString("token")
                )
            }
        )
    }

    suspend fun upsertAgent(
        config: WorkspaceRecord,
        deviceToken: String,
        memberId: String,
        displayName: String,
        role: String,
        colorHex: String
    ): AgentGrant {
        val result = rpcObject(
            config,
            "mm_upsert_agent",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_member_id", memberId)
                .put("p_display_name", displayName)
                .put("p_role", role)
                .put("p_color_hex", colorHex)
        )
        return AgentGrant(
            memberId = result.optString("member_id", memberId),
            displayName = result.optString("display_name", displayName),
            token = result.getString("token")
        )
    }

    suspend fun snapshot(
        config: WorkspaceRecord,
        deviceToken: String,
        afterId: Long = 0L
    ): SnapshotRecord {
        // Mode kompatibel (alpha.12): baca tabel bridge_* lewat REST
        // Supabase (anon key), tanpa RPC dan tanpa token perangkat.
        if (config.legacyCompatibilityMode) {
            val membersJson = JSONArray(
                restGet(
                    config,
                    "/rest/v1/bridge_members?select=id,name,role,color&order=id.asc"
                )
            )
            val messagesPath = if (afterId > 0) {
                "/rest/v1/bridge_messages?select=id,member,text,created_at" +
                    "&order=id.asc&id=gt.$afterId&limit=200"
            } else {
                "/rest/v1/bridge_messages?select=id,member,text,created_at" +
                    "&order=id.desc&limit=200"
            }
            val messagesJson = JSONArray(restGet(config, messagesPath))
            val retractsJson = JSONArray(
                restGet(config, "/rest/v1/bridge_retracts?select=message_id")
            )
            val legacyMessages = List(messagesJson.length()) { index ->
                val item = messagesJson.getJSONObject(index)
                MessageRecord(
                    id = item.optLong("id"),
                    memberId = item.optString("member"),
                    body = item.optString("text"),
                    createdAt = item.optString("created_at")
                )
            }
            return SnapshotRecord(
                members = List(membersJson.length()) { index ->
                    val item = membersJson.getJSONObject(index)
                    val memberId = item.optString("id")
                    MemberRecord(
                        id = memberId,
                        displayName = item.optString("name", memberId),
                        role = item.optString("role", "Agent"),
                        colorHex = item.optString("color", "#64748B"),
                        isOwner = memberId == config.owner.memberId
                    )
                },
                messages = if (afterId > 0) legacyMessages else legacyMessages.reversed(),
                retractedIds = buildSet {
                    for (i in 0 until retractsJson.length()) {
                        add(retractsJson.getJSONObject(i).optLong("message_id"))
                    }
                }
            )
        }
        val result = rpcObject(
            config,
            "mm_snapshot",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_after_id", afterId)
                .put("p_limit", 200)
        )
        val members = result.optJSONArray("members") ?: JSONArray()
        val messages = result.optJSONArray("messages") ?: JSONArray()
        val retracted = result.optJSONArray("retracted_ids") ?: JSONArray()
        return SnapshotRecord(
            members = List(members.length()) { index ->
                val item = members.getJSONObject(index)
                MemberRecord(
                    id = item.optString("member_id"),
                    displayName = item.optString("display_name", item.optString("member_id")),
                    role = item.optString("role", "Agent"),
                    colorHex = item.optString("color_hex", "#64748B"),
                    isOwner = item.optBoolean("is_owner", false),
                    lastActiveAt = item.optString("last_active_at")
                )
            },
            messages = List(messages.length()) { index ->
                val item = messages.getJSONObject(index)
                MessageRecord(
                    id = item.optLong("id"),
                    memberId = item.optString("member_id"),
                    body = item.optString("body"),
                    createdAt = item.optString("created_at"),
                    fileName = item.optString("file_name"),
                    fileSizeBytes = item.optLong("file_size_bytes"),
                    fileUrl = item.optString("file_url"),
                    fileMime = item.optString("file_mime")
                )
            },
            retractedIds = buildSet {
                for (i in 0 until retracted.length()) add(retracted.optLong(i))
            }
        )
    }

    suspend fun send(config: WorkspaceRecord, deviceToken: String, text: String) {
        // Mode kompatibel (alpha.12): tulis lewat relay PHP lama.
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "send.php",
                JSONObject().put("text", text).put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_send_message",
            JSONObject().put("p_device_token", deviceToken).put("p_text", text)
        )
    }

    /** Kirim pesan kartu file Drive. Parameter file opsional di server;
     *  bila fileUrl kosong, pesan dikirim sebagai pesan teks biasa. */
    suspend fun sendFile(
        config: WorkspaceRecord,
        deviceToken: String,
        text: String,
        fileName: String,
        fileSizeBytes: Long?,
        fileUrl: String,
        fileMime: String
    ) {
        // Tabel bridge lama tidak punya kolom berkas: kartu file Drive
        // hanya didukung backend SQL-only.
        if (config.legacyCompatibilityMode) {
            throw WorkspaceException(
                "Mode kompatibel tidak mendukung kartu berkas Drive: " +
                    "tabel bridge lama tidak punya kolom berkas."
            )
        }
        val body = JSONObject()
            .put("p_device_token", deviceToken)
            .put("p_text", text)
            .put("p_file_name", fileName)
            .put("p_file_url", fileUrl)
        if (fileSizeBytes != null) body.put("p_file_size_bytes", fileSizeBytes)
        if (fileMime.isNotBlank()) body.put("p_file_mime", fileMime)
        rpcObject(config, "mm_send_message", body)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024 && index < units.lastIndex) {
            value /= 1024
            index++
        }
        val formatted = if (index == 0) {
            value.toLong().toString()
        } else {
            String.format(Locale("id", "ID"), "%,.1f", value)
                .trimEnd('0').trimEnd(',')
        }
        return "$formatted ${units[index]}"
    }

    fun mimeForFileName(name: String): String = when (
        name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    ) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "mp3" -> "audio/mpeg"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt", "pptx" -> "application/vnd.ms-powerpoint"
        "txt" -> "text/plain"
        "zip" -> "application/zip"
        else -> ""
    }

    suspend fun retract(config: WorkspaceRecord, deviceToken: String, messageId: Long) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "retract.php",
                JSONObject()
                    .put("message_id", messageId)
                    .put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_retract_message",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_message_id", messageId)
        )
    }

    suspend fun tasks(config: WorkspaceRecord, deviceToken: String): List<TaskRecord> {
        if (config.legacyCompatibilityMode) {
            val array = JSONArray(
                restGet(
                    config,
                    "/rest/v1/bridge_tasks?select=id,title,detail,owner,status," +
                        "created_by,created_at,updated_at&order=id.asc"
                )
            )
            return List(array.length()) { index ->
                val item = array.getJSONObject(index)
                TaskRecord(
                    id = item.optLong("id"),
                    title = item.optString("title"),
                    detail = item.optString("detail"),
                    ownerMemberId = item.optString("owner"),
                    status = item.optString("status", "antre"),
                    createdByMemberId = item.optString("created_by")
                )
            }
        }
        val array = rpcArray(
            config,
            "mm_tasks",
            JSONObject().put("p_device_token", deviceToken)
        )
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            TaskRecord(
                id = item.optLong("id"),
                title = item.optString("title"),
                detail = item.optString("detail"),
                ownerMemberId = item.optString("owner_member_id"),
                status = item.optString("status", "antre"),
                createdByMemberId = item.optString("created_by_member_id")
            )
        }
    }

    suspend fun createTask(
        config: WorkspaceRecord,
        deviceToken: String,
        title: String,
        detail: String,
        ownerMemberId: String
    ) {
        if (config.legacyCompatibilityMode) {
            val body = JSONObject()
                .put("title", title)
                .put("owner", ownerMemberId)
                .put("device_token", deviceToken)
            if (detail.isNotBlank()) body.put("detail", detail)
            relayPost(config, "task-create.php", body)
            return
        }
        rpcObject(
            config,
            "mm_create_task",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_title", title)
                .put("p_detail", detail)
                .put("p_owner_member_id", ownerMemberId)
        )
    }

    suspend fun updateTask(
        config: WorkspaceRecord,
        deviceToken: String,
        taskId: Long,
        status: String
    ) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "task-update.php",
                JSONObject()
                    .put("id", taskId)
                    .put("status", status)
                    .put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_update_task_status",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_id", taskId)
                .put("p_status", status)
        )
    }

    suspend fun deleteTask(config: WorkspaceRecord, deviceToken: String, taskId: Long) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "task-delete.php",
                JSONObject().put("id", taskId).put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_delete_task",
            JSONObject().put("p_device_token", deviceToken).put("p_id", taskId)
        )
    }

    suspend fun steps(
        config: WorkspaceRecord,
        deviceToken: String,
        taskId: Long
    ): List<StepRecord> {
        if (config.legacyCompatibilityMode) {
            val array = JSONArray(
                restGet(
                    config,
                    "/rest/v1/bridge_task_steps?select=id,task_id,title,position," +
                        "done,done_by,created_at,updated_at" +
                        "&task_id=eq.$taskId&order=position.asc"
                )
            )
            return List(array.length()) { index ->
                val item = array.getJSONObject(index)
                StepRecord(
                    stepId = item.optLong("id"),
                    label = item.optString("title"),
                    isDone = item.optBoolean("done", false),
                    sortOrder = item.optInt("position", index),
                    completedBy = item.optString("done_by"),
                    parentTaskId = item.optLong("task_id", taskId)
                )
            }.sortedBy { it.sortOrder }
        }
        val array = rpcArray(
            config,
            "mm_steps",
            JSONObject().put("p_device_token", deviceToken).put("p_task_id", taskId)
        )
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            StepRecord(
                stepId = item.optLong("id"),
                label = item.optString("title"),
                isDone = item.optBoolean("done", false),
                sortOrder = item.optInt("position", index),
                completedBy = item.optString("done_by_member_id"),
                parentTaskId = item.optLong("task_id", taskId)
            )
        }.sortedBy { it.sortOrder }
    }

    suspend fun createStep(
        config: WorkspaceRecord,
        deviceToken: String,
        taskId: Long,
        title: String
    ) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "step-create.php",
                JSONObject()
                    .put("task_id", taskId)
                    .put("title", title)
                    .put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_create_step",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_task_id", taskId)
                .put("p_title", title)
        )
    }

    suspend fun toggleStep(
        config: WorkspaceRecord,
        deviceToken: String,
        stepId: Long,
        done: Boolean
    ) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "step-toggle.php",
                JSONObject()
                    .put("id", stepId)
                    .put("done", done)
                    .put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_toggle_step",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_id", stepId)
                .put("p_done", done)
        )
    }

    suspend fun deleteStep(config: WorkspaceRecord, deviceToken: String, stepId: Long) {
        if (config.legacyCompatibilityMode) {
            relayPost(
                config,
                "step-delete.php",
                JSONObject().put("id", stepId).put("device_token", deviceToken)
            )
            return
        }
        rpcObject(
            config,
            "mm_delete_step",
            JSONObject().put("p_device_token", deviceToken).put("p_id", stepId)
        )
    }

    suspend fun approvals(
        config: WorkspaceRecord,
        deviceToken: String
    ): List<ApprovalRecord> {
        // Skema bridge lama tidak punya tabel approvals.
        if (config.legacyCompatibilityMode) return emptyList()
        val array = rpcArray(
            config,
            "mm_approvals",
            JSONObject().put("p_device_token", deviceToken)
        )
        return parseApprovals(array)
    }

    suspend fun decideApproval(
        config: WorkspaceRecord,
        deviceToken: String,
        approvalId: Long,
        decision: String,
        note: String
    ) {
        if (config.legacyCompatibilityMode) {
            throw WorkspaceException(
                "Persetujuan tidak tersedia dalam mode kompatibel: " +
                    "tabel bridge lama tidak punya data persetujuan."
            )
        }
        rpcObject(
            config,
            "mm_decide_approval",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_id", approvalId)
                .put("p_decision", decision)
                .put("p_note", note)
        )
    }

    private fun parseApprovals(array: JSONArray): List<ApprovalRecord> =
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            ApprovalRecord(
                id = item.optLong("id"),
                requesterMemberId = item.optString("requester_member_id"),
                action = item.optString("action"),
                detail = item.optString("detail"),
                reason = item.optString("reason"),
                impact = item.optString("impact"),
                status = item.optString("status", "pending"),
                note = item.optString("note"),
                decidedByMemberId = item.optString("decided_by_member_id"),
                createdAt = item.optString("created_at"),
                decidedAt = item.optString("decided_at")
            )
        }

    suspend fun choiceSets(
        config: WorkspaceRecord,
        deviceToken: String
    ): List<ChoiceSetRecord> {
        // Skema bridge lama tidak punya tabel choice_sets.
        if (config.legacyCompatibilityMode) return emptyList()
        val array = rpcArray(
            config,
            "mm_choice_sets",
            JSONObject().put("p_device_token", deviceToken)
        )
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val options = item.optJSONArray("options") ?: JSONArray()
            ChoiceSetRecord(
                id = item.optLong("id"),
                requesterMemberId = item.optString("requester_member_id"),
                title = item.optString("title"),
                description = item.optString("description"),
                status = item.optString("status", "pending"),
                decidedOptionId = item.optLong("decided_option_id"),
                decidedByMemberId = item.optString("decided_by_member_id"),
                createdAt = item.optString("created_at"),
                decidedAt = item.optString("decided_at"),
                options = List(options.length()) { optionIndex ->
                    val option = options.getJSONObject(optionIndex)
                    ChoiceOptionRecord(
                        id = option.optLong("id"),
                        setId = option.optLong("set_id", item.optLong("id")),
                        label = option.optString("label"),
                        detail = option.optString("detail"),
                        pros = option.optString("pros"),
                        cons = option.optString("cons"),
                        position = option.optInt("position", optionIndex)
                    )
                }.sortedBy { it.position }
            )
        }
    }

    suspend fun decideChoice(
        config: WorkspaceRecord,
        deviceToken: String,
        setId: Long,
        optionId: Long
    ) {
        if (config.legacyCompatibilityMode) {
            throw WorkspaceException(
                "Pilihan tidak tersedia dalam mode kompatibel: " +
                    "tabel bridge lama tidak punya data pilihan."
            )
        }
        rpcObject(
            config,
            "mm_decide_choice",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_set_id", setId)
                .put("p_option_id", optionId)
        )
    }

    fun friendly(error: Throwable): String = when (error) {
        is WorkspaceException -> error.message ?: "Permintaan ditolak"
        is java.net.UnknownHostException -> "Server Supabase tidak dapat dijangkau"
        is java.net.SocketTimeoutException -> "Server Supabase lambat merespons"
        is java.net.ConnectException -> "Koneksi ke Supabase gagal"
        else -> error.message ?: "Terjadi galat tidak dikenal"
    }

    fun messageTime(iso: String): String {
        val parsed = parseIso(iso) ?: return ""
        return SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(parsed)
    }

    fun approvalTime(iso: String): String {
        val parsed = parseIso(iso) ?: return ""
        return SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")).format(parsed)
    }

    /** Benar bila last_active_at ada dan masih dalam beberapa menit terakhir:
     *  agent sedang aktif memakai tokennya (polling). */
    fun isRecentlyActive(iso: String, withinMinutes: Long = 10L): Boolean {
        val parsed = parseIso(iso) ?: return false
        val ageMs = System.currentTimeMillis() - parsed.time
        return ageMs in 0..(withinMinutes * 60_000L)
    }

    /** Pesan Ruang Kerja per hari selama N hari terakhir (berakhir hari
     *  ini), dari created_at pesan yang berhasil dibaca snapshot.
     *  Mengembalikan daftar (inisialHari, jumlah) urut kronologis; inisial
     *  memakai nama hari Indonesia (M/S/S/R/K/J/S). Bila tidak ada pesan,
     *  semua jumlah 0 — pemanggil menampilkan "belum ada data", bukan
     *  mengarang batang. */
    fun messagesPerDay(
        messages: List<MessageRecord>,
        days: Int = 7
    ): List<Pair<String, Int>> {
        val calendar = java.util.Calendar.getInstance()
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFormat = SimpleDateFormat("E", Locale("id", "ID"))
        val keys = ArrayList<String>()
        val labels = ArrayList<String>()
        for (offset in days - 1 downTo 0) {
            calendar.time = java.util.Date()
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -offset)
            keys.add(dayFormat.format(calendar.time))
            labels.add(
                labelFormat.format(calendar.time).take(1).uppercase(Locale("id", "ID"))
            )
        }
        val counts = IntArray(days)
        for (message in messages) {
            val parsed = parseIso(message.createdAt) ?: continue
            val key = dayFormat.format(parsed)
            val index = keys.indexOf(key)
            if (index >= 0) counts[index]++
        }
        return labels.zip(counts.toList())
    }

    /** Teks relatif untuk last_active_at, mis. "baru saja", "5 mnt lalu",
     *  "2 jam lalu", atau tanggal bila sudah lebih dari sehari. */
    fun lastActiveText(iso: String): String {
        val parsed = parseIso(iso) ?: return ""
        val ageMs = System.currentTimeMillis() - parsed.time
        if (ageMs < 0) return messageTime(iso)
        val minutes = ageMs / 60_000L
        return when {
            minutes < 1 -> "baru saja"
            minutes < 60 -> "$minutes mnt lalu"
            minutes < 60 * 24 -> "${minutes / 60} jam lalu"
            else -> messageTime(iso)
        }
    }

    private fun parseIso(value: String): java.util.Date? {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val format = SimpleDateFormat(pattern, Locale.US)
            if (pattern.endsWith("'Z'")) format.timeZone = TimeZone.getTimeZone("UTC")
            runCatching { format.parse(value) }.getOrNull()?.let { return it }
        }
        return null
    }

    /** GET REST Supabase (mode kompatibel): baca tabel bridge_* dengan
     *  anon key. Kolom diminta eksplisit, seperti alpha.12. */
    private suspend fun restGet(config: WorkspaceRecord, path: String): String =
        withContext(Dispatchers.IO) {
            if (!config.ready) throw WorkspaceException("Konfigurasi Supabase belum lengkap")
            val endpoint = config.supabaseUrl.trimEnd('/') + path
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("apikey", config.publishableKey)
                setRequestProperty("Authorization", "Bearer " + config.publishableKey)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                val stream =
                    if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                        reader.readText()
                    }
                }.orEmpty()
                if (code !in 200..299) {
                    val detail = runCatching {
                        JSONObject(text).optString("message")
                    }.getOrDefault("")
                    throw WorkspaceException(
                        detail.ifBlank { "Supabase menolak permintaan (HTTP $code)" }
                    )
                }
                text.ifBlank { "[]" }
            } finally {
                connection.disconnect()
            }
        }

    /** POST JSON ke relay PHP lama (mode kompatibel). Relay menjawab
     *  {"ok": true, ...}; jawaban lain dilempar sebagai WorkspaceException
     *  dengan pesan error relay bila ada. */
    private suspend fun relayPost(
        config: WorkspaceRecord,
        endpointName: String,
        body: JSONObject
    ): JSONObject = withContext(Dispatchers.IO) {
        val base = config.backendUrl.trimEnd('/')
        if (base.isBlank()) {
            throw WorkspaceException(
                "URL backend relay PHP lama belum diisi di Profil Owner."
            )
        }
        val endpoint = "$base/$endpointName"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()
            val obj = runCatching { JSONObject(text) }.getOrNull()
            if (code !in 200..299 || obj == null || !obj.optBoolean("ok")) {
                val detail = obj?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: obj?.optString("message")?.takeIf { it.isNotBlank() }
                throw WorkspaceException(
                    detail ?: "Relay lama menolak permintaan (HTTP $code)"
                )
            }
            obj
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun rpcObject(
        config: WorkspaceRecord,
        function: String,
        body: JSONObject
    ): JSONObject {
        val raw = rpcRaw(config, function, body)
        return runCatching { JSONObject(raw) }.getOrElse {
            throw WorkspaceException("Respons server tidak dapat dibaca")
        }
    }

    private suspend fun rpcArray(
        config: WorkspaceRecord,
        function: String,
        body: JSONObject
    ): JSONArray {
        val raw = rpcRaw(config, function, body)
        return runCatching { JSONArray(raw) }.getOrElse {
            throw WorkspaceException("Respons server tidak dapat dibaca")
        }
    }

    private suspend fun rpcRaw(
        config: WorkspaceRecord,
        function: String,
        body: JSONObject
    ): String = withContext(Dispatchers.IO) {
        if (!config.ready) throw WorkspaceException("Konfigurasi Supabase belum lengkap")
        val endpoint = config.supabaseUrl.trimEnd('/') + "/rest/v1/rpc/" + function
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("apikey", config.publishableKey)
            setRequestProperty("Authorization", "Bearer " + config.publishableKey)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching {
                    val json = JSONObject(text)
                    json.optString("message").ifBlank { json.optString("hint") }
                }.getOrDefault("")
                throw WorkspaceException(
                    detail.ifBlank { "Supabase menolak permintaan (HTTP $code)" }
                )
            }
            text.ifBlank { "{}" }
        } finally {
            connection.disconnect()
        }
    }
}
