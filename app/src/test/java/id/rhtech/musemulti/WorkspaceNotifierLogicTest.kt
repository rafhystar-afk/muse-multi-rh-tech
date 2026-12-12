package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v4.0.2: logika murni perencanaan notifikasi Ruang Kerja —
 * inisialisasi watermark, batch pesan, dedupe persetujuan/pilihan,
 * pesan Owner/ditarik dilewati, dan diam selagi membuka Ruang Kerja.
 */
class WorkspaceNotifierLogicTest {

    private fun member(id: String, name: String, owner: Boolean = false) =
        MemberRecord(id, name, if (owner) "owner" else "agent", "#000000", owner)

    private fun message(
        id: Long,
        memberId: String,
        body: String = "halo",
        fileName: String? = null,
        fileMime: String? = null
    ) = MessageRecord(
        id = id,
        memberId = memberId,
        body = body,
        createdAt = "2026-12-12T00:00:00Z",
        fileName = fileName,
        fileSizeBytes = if (fileName != null) 1234L else null,
        fileUrl = if (fileName != null) "https://drive.google.com/file/d/x" else null,
        fileMime = fileMime
    )

    private fun approval(id: Long, status: String = "pending") = ApprovalRecord(
        id = id, requesterMemberId = "hulk", action = "Backup",
        detail = "", reason = "", impact = "", status = status,
        note = "", decidedByMemberId = "", createdAt = "", decidedAt = ""
    )

    private fun choice(id: Long, status: String = "pending") = ChoiceSetRecord(
        id = id, requesterMemberId = "loki", title = "Pilih", description = "",
        status = status, decidedOptionId = null, decidedByMemberId = "",
        createdAt = "", decidedAt = "", options = emptyList()
    )

    private val members = listOf(
        member("owner", "Bos", owner = true),
        member("hulk", "HULK"),
        member("loki", "LOKI")
    )

    private fun snapshot(
        messages: List<MessageRecord>,
        retracted: Set<Long> = emptySet()
    ) = SnapshotRecord(members, messages, retracted)

    @Test
    fun firstCheckOnlyInitializesWatermark() {
        val plan = planWorkspaceNotifications(
            state = WorkspaceNotifierState(),
            snapshot = snapshot(listOf(message(5, "hulk"), message(7, "loki"))),
            approvals = listOf(approval(1)),
            choiceSets = listOf(choice(2)),
            ownerMemberId = "owner",
            viewingWorkspace = false
        )
        assertNull(plan.messages)
        assertEquals(0, plan.newApprovalCount)
        assertEquals(0, plan.newChoiceCount)
        assertTrue(plan.nextState.initialized)
        assertEquals(7L, plan.nextState.lastMessageId)
        assertEquals(setOf(1L), plan.nextState.notifiedApprovalIds)
        assertEquals(setOf(2L), plan.nextState.notifiedChoiceIds)
    }

    @Test
    fun newAgentMessagesBatchIntoOneSummary() {
        val state = WorkspaceNotifierState(initialized = true, lastMessageId = 7)
        val plan = planWorkspaceNotifications(
            state = state,
            snapshot = snapshot(
                listOf(
                    message(8, "hulk", "satu"),
                    message(9, "owner", "pesan sendiri"),
                    message(10, "loki", "dua"),
                    message(11, "hulk", "ditarik")
                ),
                retracted = setOf(11L)
            ),
            approvals = emptyList(),
            choiceSets = emptyList(),
            ownerMemberId = "owner",
            viewingWorkspace = false
        )
        val batch = plan.messages!!
        assertEquals(2, batch.count)
        assertEquals(2, batch.senderCount)
        assertEquals("LOKI", batch.latestSenderName)
        assertEquals("dua", batch.latestPreview)
        // Watermark maju melewati pesan sendiri + yang ditarik juga.
        assertEquals(11L, plan.nextState.lastMessageId)
    }

    @Test
    fun noDuplicateOnNextCheck() {
        val state = WorkspaceNotifierState(initialized = true, lastMessageId = 7)
        val snap = snapshot(listOf(message(8, "hulk")))
        val first = planWorkspaceNotifications(
            state, snap, listOf(approval(1)), listOf(choice(1)),
            "owner", viewingWorkspace = false
        )
        assertEquals(1, first.messages!!.count)
        assertEquals(1, first.newApprovalCount)
        assertEquals(1, first.newChoiceCount)

        val second = planWorkspaceNotifications(
            first.nextState, snap, listOf(approval(1)), listOf(choice(1)),
            "owner", viewingWorkspace = false
        )
        assertNull(second.messages)
        assertEquals(0, second.newApprovalCount)
        assertEquals(0, second.newChoiceCount)
        assertEquals(2, second.pendingDecisionCount)
    }

    @Test
    fun viewingWorkspaceSuppressesAndAdvances() {
        val state = WorkspaceNotifierState(initialized = true, lastMessageId = 7)
        val plan = planWorkspaceNotifications(
            state = state,
            snapshot = snapshot(listOf(message(8, "hulk"))),
            approvals = listOf(approval(3)),
            choiceSets = listOf(choice(4)),
            ownerMemberId = "owner",
            viewingWorkspace = true
        )
        assertNull(plan.messages)
        assertEquals(0, plan.newApprovalCount)
        assertEquals(0, plan.newChoiceCount)
        assertEquals(8L, plan.nextState.lastMessageId)
        assertEquals(setOf(3L), plan.nextState.notifiedApprovalIds)
        assertEquals(setOf(4L), plan.nextState.notifiedChoiceIds)
    }

    @Test
    fun failedApprovalLoadKeepsWatermark() {
        val state = WorkspaceNotifierState(
            initialized = true,
            lastMessageId = 7,
            notifiedApprovalIds = setOf(1L),
            notifiedChoiceIds = setOf(2L)
        )
        val plan = planWorkspaceNotifications(
            state = state,
            snapshot = snapshot(emptyList()),
            approvals = null,
            choiceSets = null,
            ownerMemberId = "owner",
            viewingWorkspace = false
        )
        assertEquals(0, plan.newApprovalCount)
        assertEquals(setOf(1L), plan.nextState.notifiedApprovalIds)
        assertEquals(setOf(2L), plan.nextState.notifiedChoiceIds)
    }

    @Test
    fun decidedItemsPrunedAndNewOnesCounted() {
        val state = WorkspaceNotifierState(
            initialized = true,
            lastMessageId = 7,
            notifiedApprovalIds = setOf(1L),
            notifiedChoiceIds = setOf(2L)
        )
        val plan = planWorkspaceNotifications(
            state = state,
            snapshot = snapshot(emptyList()),
            approvals = listOf(approval(1, status = "approved"), approval(5)),
            choiceSets = listOf(choice(2, status = "decided")),
            ownerMemberId = "owner",
            viewingWorkspace = false
        )
        assertEquals(1, plan.newApprovalCount)
        assertEquals(0, plan.newChoiceCount)
        assertEquals(1, plan.pendingDecisionCount)
        assertEquals(setOf(5L), plan.nextState.notifiedApprovalIds)
        assertEquals(emptySet<Long>(), plan.nextState.notifiedChoiceIds)
    }

    @Test
    fun fileAndImagePreviewsAreSensible() {
        val image = message(8, "hulk", body = "", fileName = "foto.png", fileMime = "image/png")
        assertEquals("Mengirim gambar: foto.png", workspaceMessagePreview(image))
        val file = message(9, "hulk", body = "laporan", fileName = "rapor.pdf", fileMime = "application/pdf")
        assertEquals("Mengirim berkas: rapor.pdf — laporan", workspaceMessagePreview(file))
        val text = message(10, "hulk", body = "  baris\nbaru   rapi ")
        assertEquals("baris baru rapi", workspaceMessagePreview(text))
    }
}
