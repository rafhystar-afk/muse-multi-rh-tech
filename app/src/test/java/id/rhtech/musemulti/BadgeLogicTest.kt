package id.rhtech.musemulti

import id.rhtech.musemulti.ui.MuseAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lencana pesan belum dibaca (v4.0.6): bertahan melewati pembaruan dan
 * mulai ulang aplikasi, hanya hilang saat akun dibuka; re-warm akun
 * terakhir dipakai tanpa menghitung pesan lama sebagai baru.
 */
class BadgeLogicTest {

    private fun account(
        id: String,
        openCount: Int = 1,
        lastOpenedEpochMs: Long = 1_000L,
        unreadCount: Int = 0
    ) = MuseAccount(
        id = id,
        label = id.uppercase(),
        openCount = openCount,
        lastOpenedEpochMs = lastOpenedEpochMs,
        unreadCount = unreadCount
    )

    @Test
    fun rewarmPicksMostRecentlyUsedUpToWarmLimit() {
        val accounts = listOf(
            account("hulk", lastOpenedEpochMs = 500L),
            account("loki", lastOpenedEpochMs = 900L),
            account("thor", lastOpenedEpochMs = 700L),
            account("kapten", lastOpenedEpochMs = 800L),
            account("baru", openCount = 0, lastOpenedEpochMs = 0L)
        )
        val picked = selectRewarmAccounts(accounts, monitorEnabled = true)
        assertEquals(listOf("loki", "kapten", "thor"), picked.map { it.id })
    }

    @Test
    fun rewarmSkipsNeverOpenedAndRespectsToggle() {
        val accounts = listOf(
            account("hulk", lastOpenedEpochMs = 500L),
            account("baru", openCount = 0, lastOpenedEpochMs = 9_999L)
        )
        assertEquals(
            listOf("hulk"),
            selectRewarmAccounts(accounts, monitorEnabled = true).map { it.id }
        )
        assertTrue(selectRewarmAccounts(accounts, monitorEnabled = false).isEmpty())
    }

    @Test
    fun baselineWindowSuppressesOldMessagesAfterRewarm() {
        val start = 100_000L
        val suppressUntil = start + REWARM_BASELINE_SUPPRESS_MS
        // Pesan lama yang baru selesai dirender: tidak dihitung.
        assertFalse(
            shouldCountIncomingMessage(
                isForegroundAccount = false,
                nowMs = start + 5_000L,
                suppressUntilMs = suppressUntil
            )
        )
        // Balasan yang benar-benar baru sesudah baseline siap: dihitung.
        assertTrue(
            shouldCountIncomingMessage(
                isForegroundAccount = false,
                nowMs = suppressUntil,
                suppressUntilMs = suppressUntil
            )
        )
        // Akun yang sedang dibuka tidak pernah menambah lencana sendiri.
        assertFalse(
            shouldCountIncomingMessage(
                isForegroundAccount = true,
                nowMs = suppressUntil + 60_000L,
                suppressUntilMs = suppressUntil
            )
        )
    }

    @Test
    fun badgeClearsOnlyWhenAccountOpened() {
        assertEquals(0, unreadAfterOpen())
        assertEquals(2, unreadAfterReturnHome(2))
        assertEquals(0, unreadAfterReturnHome(0))
    }

    @Test
    fun v406CodeExceedsRenumberedV405() {
        // Penomoran diulang pada build 4.0.5 (versionCode 40008); cek
        // update membandingkan versionCode dari penanda catatan rilis.
        val releaseCode = GitHubUpdateManager.parseReleaseVersionCode(
            "Catatan rilis.\n\nversionCode: 40009"
        )
        assertEquals(40009L, releaseCode)
        assertTrue(
            GitHubUpdateManager.isUpdateAvailable(
                latestVersion = "4.0.6",
                latestVersionCode = releaseCode,
                currentVersion = "4.0.5",
                currentVersionCode = 40008
            )
        )
        assertFalse(
            GitHubUpdateManager.isUpdateAvailable(
                latestVersion = "4.0.6",
                latestVersionCode = releaseCode,
                currentVersion = "4.0.6",
                currentVersionCode = 40009
            )
        )
    }
}
