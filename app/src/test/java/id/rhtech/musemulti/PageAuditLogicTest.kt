package id.rhtech.musemulti

import id.rhtech.musemulti.ui.AccountStatus
import id.rhtech.musemulti.ui.MuseAccount
import id.rhtech.musemulti.ui.MuseUsageQuota
import id.rhtech.musemulti.ui.TaskEmptyKind
import id.rhtech.musemulti.ui.metricFilledDots
import id.rhtech.musemulti.ui.quotaFreshnessLabel
import id.rhtech.musemulti.ui.resetAccountSessionState
import id.rhtech.musemulti.ui.shouldProbeTelemetry
import id.rhtech.musemulti.ui.sortedTasksForDisplay
import id.rhtech.musemulti.ui.taskCounts
import id.rhtech.musemulti.ui.taskEmptyKind
import id.rhtech.musemulti.ui.taskProgressFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageAuditLogicTest {

    @Test
    fun metricDotsAreHonestAtZeroAndFull() {
        assertEquals(0, metricFilledDots(0f))
        assertEquals(0, metricFilledDots(-1f))
        assertEquals(1, metricFilledDots(0.01f))
        assertEquals(8, metricFilledDots(0.5f))
        assertEquals(15, metricFilledDots(1f))
        assertEquals(15, metricFilledDots(2f))
    }

    @Test
    fun telemetryProbeRunsFirstTimeThenEveryInterval() {
        assertTrue(shouldProbeTelemetry(nowElapsedMs = 1_000L, lastProbeElapsedMs = 0L))
        assertFalse(shouldProbeTelemetry(nowElapsedMs = 20_000L, lastProbeElapsedMs = 1_000L))
        assertTrue(shouldProbeTelemetry(nowElapsedMs = 31_000L, lastProbeElapsedMs = 1_000L))
    }

    @Test
    fun quotaFreshnessAdmitsOldData() {
        val now = 100L * 60 * 60_000L
        assertEquals(
            "Sync kuota baru saja",
            quotaFreshnessLabel(now - 10_000L, "", now)
        )
        assertEquals(
            "Sync kuota 2 jam lalu",
            quotaFreshnessLabel(now - 2L * 60 * 60_000L, "", now)
        )
        assertEquals(
            "Data kuota lama • sync 1 hari lalu",
            quotaFreshnessLabel(now - 24L * 60 * 60_000L, "", now)
        )
        assertEquals(
            "Waktu sync belum tercatat",
            quotaFreshnessLabel(0L, "", now)
        )
    }

    @Test
    fun resetSessionClearsStaleAccountState() {
        val account = MuseAccount(
            id = "a1",
            label = "HULK",
            status = AccountStatus.ACTIVE,
            lastOpenedText = "Hari ini",
            openCount = 9,
            totalSessionSeconds = 3_600L,
            lastOpenedEpochMs = 123L,
            usageQuota = MuseUsageQuota(weeklyUsedPercent = 93),
            detectedName = "Rafiuddin",
            vmState = "RUNNING",
            vmName = "vm-1",
            sessionExpired = true,
            unreadCount = 4,
            pendingApprovalsCount = 2,
            scheduledTasks = listOf("cek")
        )

        val reset = resetAccountSessionState(account)

        assertEquals(AccountStatus.NEW, reset.status)
        assertEquals("Sesi direset", reset.lastOpenedText)
        assertEquals(0, reset.openCount)
        assertEquals(0L, reset.totalSessionSeconds)
        assertEquals(0L, reset.lastOpenedEpochMs)
        assertNull(reset.usageQuota)
        assertNull(reset.detectedName)
        assertNull(reset.vmState)
        assertNull(reset.vmName)
        assertFalse(reset.sessionExpired)
        assertEquals(0, reset.unreadCount)
        assertEquals(0, reset.pendingApprovalsCount)
        assertTrue(reset.scheduledTasks.isEmpty())
        assertEquals("HULK", reset.label)
    }

    @Test
    fun taskCountsAndDisplayOrder() {
        val tasks = listOf(
            task(1, "selesai"),
            task(2, "antre"),
            task(3, "berjalan"),
            task(4, "antre"),
            task(5, "berjalan")
        )

        val counts = taskCounts(tasks)
        assertEquals(5, counts.total)
        assertEquals(2, counts.antre)
        assertEquals(2, counts.berjalan)
        assertEquals(1, counts.selesai)
        assertEquals(
            listOf(5L, 3L, 4L, 2L, 1L),
            sortedTasksForDisplay(tasks).map { it.id }
        )
    }

    @Test
    fun taskEmptyKindDistinguishesBackendFilterAndError() {
        assertEquals(TaskEmptyKind.BACKEND_EMPTY, taskEmptyKind(0, 0, false))
        assertEquals(TaskEmptyKind.FILTER_EMPTY, taskEmptyKind(3, 0, false))
        assertEquals(TaskEmptyKind.LOAD_ERROR, taskEmptyKind(0, 0, true))
        assertEquals(TaskEmptyKind.NONE, taskEmptyKind(3, 1, true))
    }

    @Test
    fun taskProgressFractionIsBounded() {
        assertEquals(0f, taskProgressFraction(0, 0), 0.0001f)
        assertEquals(0.5f, taskProgressFraction(2, 4), 0.0001f)
        assertEquals(1f, taskProgressFraction(9, 4), 0.0001f)
    }

    private fun task(id: Long, status: String) = TaskRecord(
        id = id,
        title = "Tugas $id",
        detail = "",
        ownerMemberId = "hulk",
        status = status,
        createdByMemberId = "owner"
    )
}
