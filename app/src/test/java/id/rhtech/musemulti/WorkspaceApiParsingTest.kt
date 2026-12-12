package id.rhtech.musemulti

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bug alpha.13 (screenshot Bos 12 Des 2026 11:31 WITA): sejak SQL
 * penyiapan lengkap dijalankan, snapshot membawa kunci file_* bernilai
 * JSON null untuk pesan teks; optString() mengubahnya menjadi string
 * "null" sehingga setiap pesan teks menampilkan kartu file palsu
 * "null / 0 B". Parser harus mengubah JSON null/kunci hilang/string
 * kosong menjadi null, dan kartu file hanya untuk tautan https nyata.
 */
class WorkspaceApiParsingTest {

    @Test
    fun `pesan teks dengan file JSON null tidak punya kartu file`() {
        val message = WorkspaceApi.parseMessage(
            JSONObject(
                """
                {"id":17,"member_id":"loki","body":"Halo Bos",
                 "created_at":"2026-12-12T03:14:19Z",
                 "file_name":null,"file_size_bytes":null,
                 "file_url":null,"file_mime":null}
                """.trimIndent()
            )
        )
        assertNull(message.fileName)
        assertNull(message.fileSizeBytes)
        assertNull(message.fileUrl)
        assertNull(message.fileMime)
        assertFalse(message.hasFileCard)
    }

    @Test
    fun `pesan tanpa kunci file tidak punya kartu file`() {
        val message = WorkspaceApi.parseMessage(
            JSONObject(
                """{"id":1,"member_id":"hulk","body":"Siap","created_at":""}"""
            )
        )
        assertNull(message.fileName)
        assertNull(message.fileSizeBytes)
        assertNull(message.fileUrl)
        assertNull(message.fileMime)
        assertFalse(message.hasFileCard)
    }

    @Test
    fun `pesan dengan file asli terparse benar`() {
        val message = WorkspaceApi.parseMessage(
            JSONObject(
                """
                {"id":2,"member_id":"hulk","body":"Berkas terlampir",
                 "created_at":"2026-12-12T03:20:00Z",
                 "file_name":"laporan.pdf","file_size_bytes":2457600,
                 "file_url":"https://drive.google.com/file/d/abc/view",
                 "file_mime":"application/pdf"}
                """.trimIndent()
            )
        )
        assertEquals("laporan.pdf", message.fileName)
        assertEquals(2457600L, message.fileSizeBytes)
        assertEquals(
            "https://drive.google.com/file/d/abc/view", message.fileUrl
        )
        assertEquals("application/pdf", message.fileMime)
        assertTrue(message.hasFileCard)
    }

    @Test
    fun `guard kartu file menolak blank dan non-https`() {
        assertFalse(MessageRecord(1, "hulk", "x", "", fileUrl = "").hasFileCard)
        assertFalse(MessageRecord(1, "hulk", "x", "", fileUrl = "  ").hasFileCard)
        assertFalse(
            MessageRecord(1, "hulk", "x", "", fileUrl = "http://contoh.id/a")
                .hasFileCard
        )
        assertFalse(MessageRecord(1, "hulk", "x", "").hasFileCard)
    }

    @Test
    fun `snapshot last_active_at JSON null menjadi kosong bukan string null`() {
        val snapshot = WorkspaceApi.parseSnapshot(
            JSONObject(
                """
                {"members":[{"member_id":"owner","display_name":"Rafiuddin",
                  "role":"Owner","color_hex":"#EAB308","is_owner":true,
                  "last_active_at":null}],
                 "messages":[],"retracted_ids":[null,5]}
                """.trimIndent()
            )
        )
        assertEquals("", snapshot.members[0].lastActiveAt)
        assertEquals(setOf(5L), snapshot.retractedIds)
    }

    @Test
    fun `persetujuan dan pilihan JSON null tidak menjadi string null`() {
        val approvals = WorkspaceApi.parseApprovals(
            JSONArray(
                """
                [{"id":1,"requester_member_id":"hulk","action":"Backup",
                  "detail":null,"reason":null,"impact":null,
                  "status":"pending","note":null,
                  "decided_by_member_id":null,
                  "created_at":"2026-12-12T03:00:00Z","decided_at":null}]
                """.trimIndent()
            )
        )
        assertEquals("", approvals[0].detail)
        assertEquals("", approvals[0].note)
        assertEquals("", approvals[0].decidedByMemberId)
        assertEquals("", approvals[0].decidedAt)

        val sets = WorkspaceApi.parseChoiceSets(
            JSONArray(
                """
                [{"id":1,"requester_member_id":"hulk","title":"Pilih",
                  "description":null,"status":"pending",
                  "decided_option_id":null,"decided_by_member_id":null,
                  "created_at":"","decided_at":null,
                  "options":[{"id":9,"set_id":1,"label":"A","detail":null,
                    "pros":null,"cons":null,"position":0}]}]
                """.trimIndent()
            )
        )
        assertNull(sets[0].decidedOptionId)
        assertEquals("", sets[0].description)
        assertEquals("", sets[0].decidedByMemberId)
        assertEquals("", sets[0].options[0].detail)
    }

    @Test
    fun `tugas dan langkah JSON null tidak menjadi string null`() {
        val tasks = WorkspaceApi.parseTasks(
            JSONArray(
                """
                [{"id":1,"title":"Backup","detail":null,
                  "owner_member_id":"hulk","status":null,
                  "created_by_member_id":"owner"}]
                """.trimIndent()
            )
        )
        assertEquals("", tasks[0].detail)
        assertEquals("antre", tasks[0].status)

        val steps = WorkspaceApi.parseSteps(
            JSONArray(
                """
                [{"id":1,"title":"Langkah","done":false,"position":null,
                  "done_by_member_id":null,"task_id":1}]
                """.trimIndent()
            ),
            taskId = 1L
        )
        assertEquals("", steps[0].completedBy)
        assertEquals(0, steps[0].sortOrder)
    }
}
