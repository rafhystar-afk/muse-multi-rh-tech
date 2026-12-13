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
    val lastActiveAt: String = "",
    /** v4.0.5: aktivitas terkini agent dari heartbeat
     *  (mis. "mengetik", "mengerjakan pengisian nilai"). Kosong bila
     *  agent diam/selesai atau backend belum dimigrasi. */
    val statusText: String = "",
    /** Kapan status_text terakhir diperbarui (ISO); dipakai untuk
     *  kedaluwarsa gelembung aktivitas. */
    val statusUpdatedAt: String = ""
)

data class MessageRecord(
    val id: Long,
    val memberId: String,
    val body: String,
    val createdAt: String,
    val fileName: String? = null,
    val fileSizeBytes: Long? = null,
    val fileUrl: String? = null,
    val fileMime: String? = null
) {
    /** Kartu file HANYA untuk tautan https nyata. JSON null dari server
     *  (pesan teks biasa) sudah menjadi null di parser; guard ini lapisan
     *  kedua agar pesan teks tidak pernah menampilkan kartu file. */
    val hasFileCard: Boolean
        get() = !fileUrl.isNullOrBlank() && fileUrl.startsWith("https://")
}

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
    val createdByMemberId: String,
    val createdAt: String = "",
    val updatedAt: String = ""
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
    val decidedOptionId: Long?,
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

/**
 * org.json quirk (bug alpha.13): optString() pada nilai JSON null
 * mengembalikan string literal "null", bukan fallback/kosong. Sejak SQL
 * penyiapan lengkap dijalankan, snapshot membawa kunci file_* bernilai
 * JSON null untuk pesan teks, sehingga UI mengira ada berkas bernama
 * "null". Semua parsing respons server WAJIB lewat helper ini: JSON
 * null / kunci hilang / string kosong -> null (atau fallback).
 */
internal fun JSONObject.nullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() }
}

internal fun JSONObject.stringOrEmpty(key: String): String =
    nullableString(key) ?: ""

internal fun JSONObject.stringOrDefault(key: String, fallback: String): String =
    nullableString(key) ?: fallback

internal fun JSONObject.nullableLong(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return optLong(key)
}

internal fun JSONObject.longOrDefault(key: String, fallback: Long = 0L): Long =
    nullableLong(key) ?: fallback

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
                    displayName = item.stringOrDefault("display_name", item.getString("member_id")),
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
            memberId = result.stringOrDefault("member_id", memberId),
            displayName = result.stringOrDefault("display_name", displayName),
            token = result.getString("token")
        )
    }

    suspend fun snapshot(
        config: WorkspaceRecord,
        deviceToken: String,
        afterId: Long = 0L
    ): SnapshotRecord {
        val result = rpcObject(
            config,
            "mm_snapshot",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_after_id", afterId)
                .put("p_limit", 200)
        )
        return parseSnapshot(result)
    }

    internal fun parseSnapshot(result: JSONObject): SnapshotRecord {
        val members = result.optJSONArray("members") ?: JSONArray()
        val messages = result.optJSONArray("messages") ?: JSONArray()
        val retracted = result.optJSONArray("retracted_ids") ?: JSONArray()
        return SnapshotRecord(
            members = List(members.length()) { index ->
                val item = members.getJSONObject(index)
                MemberRecord(
                    id = item.stringOrEmpty("member_id"),
                    displayName = item.stringOrDefault(
                        "display_name", item.stringOrEmpty("member_id")
                    ),
                    role = item.stringOrDefault("role", "Agent"),
                    colorHex = item.stringOrDefault("color_hex", "#64748B"),
                    isOwner = item.optBoolean("is_owner", false),
                    lastActiveAt = item.stringOrEmpty("last_active_at"),
                    statusText = item.stringOrEmpty("status_text"),
                    statusUpdatedAt = item.stringOrEmpty("status_updated_at")
                )
            },
            messages = List(messages.length()) { index ->
                parseMessage(messages.getJSONObject(index))
            },
            retractedIds = buildSet {
                for (i in 0 until retracted.length()) {
                    if (!retracted.isNull(i)) add(retracted.optLong(i))
                }
            }
        )
    }

    internal fun parseMessage(item: JSONObject): MessageRecord = MessageRecord(
        id = item.longOrDefault("id"),
        memberId = item.stringOrEmpty("member_id"),
        body = item.stringOrEmpty("body"),
        createdAt = item.stringOrEmpty("created_at"),
        fileName = item.nullableString("file_name"),
        fileSizeBytes = item.nullableLong("file_size_bytes"),
        fileUrl = item.nullableString("file_url"),
        fileMime = item.nullableString("file_mime")
    )

    suspend fun send(config: WorkspaceRecord, deviceToken: String, text: String) {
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
        rpcObject(
            config,
            "mm_retract_message",
            JSONObject()
                .put("p_device_token", deviceToken)
                .put("p_message_id", messageId)
        )
    }

    suspend fun tasks(config: WorkspaceRecord, deviceToken: String): List<TaskRecord> {
        val array = rpcArray(
            config,
            "mm_tasks",
            JSONObject().put("p_device_token", deviceToken)
        )
        return parseTasks(array)
    }

    internal fun parseTasks(array: JSONArray): List<TaskRecord> =
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            TaskRecord(
                id = item.longOrDefault("id"),
                title = item.stringOrEmpty("title"),
                detail = item.stringOrEmpty("detail"),
                ownerMemberId = item.stringOrEmpty("owner_member_id"),
                status = item.stringOrDefault("status", "antre"),
                createdByMemberId = item.stringOrEmpty("created_by_member_id"),
                createdAt = item.stringOrEmpty("created_at"),
                updatedAt = item.stringOrEmpty("updated_at")
            )
        }


    suspend fun createTask(
        config: WorkspaceRecord,
        deviceToken: String,
        title: String,
        detail: String,
        ownerMemberId: String
    ) {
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
        val array = rpcArray(
            config,
            "mm_steps",
            JSONObject().put("p_device_token", deviceToken).put("p_task_id", taskId)
        )
        return parseSteps(array, taskId)
    }

    internal fun parseSteps(array: JSONArray, taskId: Long): List<StepRecord> =
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            StepRecord(
                stepId = item.longOrDefault("id"),
                label = item.stringOrEmpty("title"),
                isDone = item.optBoolean("done", false),
                sortOrder = if (item.isNull("position")) index
                    else item.optInt("position", index),
                completedBy = item.stringOrEmpty("done_by_member_id"),
                parentTaskId = item.longOrDefault("task_id", taskId)
            )
        }.sortedBy { it.sortOrder }


    suspend fun createStep(
        config: WorkspaceRecord,
        deviceToken: String,
        taskId: Long,
        title: String
    ) {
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

    internal fun parseApprovals(array: JSONArray): List<ApprovalRecord> =
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            ApprovalRecord(
                id = item.longOrDefault("id"),
                requesterMemberId = item.stringOrEmpty("requester_member_id"),
                action = item.stringOrEmpty("action"),
                detail = item.stringOrEmpty("detail"),
                reason = item.stringOrEmpty("reason"),
                impact = item.stringOrEmpty("impact"),
                status = item.stringOrDefault("status", "pending"),
                note = item.stringOrEmpty("note"),
                decidedByMemberId = item.stringOrEmpty("decided_by_member_id"),
                createdAt = item.stringOrEmpty("created_at"),
                decidedAt = item.stringOrEmpty("decided_at")
            )
        }

    suspend fun choiceSets(
        config: WorkspaceRecord,
        deviceToken: String
    ): List<ChoiceSetRecord> {
        val array = rpcArray(
            config,
            "mm_choice_sets",
            JSONObject().put("p_device_token", deviceToken)
        )
        return parseChoiceSets(array)
    }

    internal fun parseChoiceSets(array: JSONArray): List<ChoiceSetRecord> =
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val options = item.optJSONArray("options") ?: JSONArray()
            ChoiceSetRecord(
                id = item.longOrDefault("id"),
                requesterMemberId = item.stringOrEmpty("requester_member_id"),
                title = item.stringOrEmpty("title"),
                description = item.stringOrEmpty("description"),
                status = item.stringOrDefault("status", "pending"),
                decidedOptionId = item.nullableLong("decided_option_id"),
                decidedByMemberId = item.stringOrEmpty("decided_by_member_id"),
                createdAt = item.stringOrEmpty("created_at"),
                decidedAt = item.stringOrEmpty("decided_at"),
                options = List(options.length()) { optionIndex ->
                    val option = options.getJSONObject(optionIndex)
                    ChoiceOptionRecord(
                        id = option.longOrDefault("id"),
                        setId = option.longOrDefault("set_id", item.longOrDefault("id")),
                        label = option.stringOrEmpty("label"),
                        detail = option.stringOrEmpty("detail"),
                        pros = option.stringOrEmpty("pros"),
                        cons = option.stringOrEmpty("cons"),
                        position = if (option.isNull("position")) optionIndex
                            else option.optInt("position", optionIndex)
                    )
                }.sortedBy { it.position }
            )
        }

    suspend fun decideChoice(
        config: WorkspaceRecord,
        deviceToken: String,
        setId: Long,
        optionId: Long
    ) {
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
                    json.stringOrEmpty("message").ifBlank { json.stringOrEmpty("hint") }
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
