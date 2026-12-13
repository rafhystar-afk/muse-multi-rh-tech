package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * v4.0.5: penanda kehadiran (titik hijau <= 2 menit), gelembung
 * aktivitas (status segar <= 3 menit, gabungan ringkas), dan
 * keputusan notifikasi pesan baru per akun (umum, anti-banjir).
 */
class PresenceLogicTest {

    private fun iso(epochMs: Long): String {
        val format = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US
        ).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return format.format(Date(epochMs))
    }

    private fun member(
        id: String,
        name: String,
        owner: Boolean = false,
        status: String = "",
        statusAgeMs: Long = 0L,
        nowMs: Long
    ) = MemberRecord(
        id = id,
        displayName = name,
        role = if (owner) "Owner" else "Agent",
        colorHex = "#64748B",
        isOwner = owner,
        lastActiveAt = iso(nowMs),
        statusText = status,
        statusUpdatedAt = if (status.isEmpty()) "" else iso(nowMs - statusAgeMs)
    )

    @Test
    fun `titik hijau hanya untuk aktivitas 2 menit terakhir`() {
        val now = 1_800_000_000_000L
        assertTrue(isPresenceOnline(iso(now - 30_000L), now))
        assertTrue(isPresenceOnline(iso(now - 120_000L), now))
        assertFalse(isPresenceOnline(iso(now - 121_000L), now))
        assertFalse(isPresenceOnline("", now))
        assertFalse(isPresenceOnline("bukan-tanggal", now))
    }

    @Test
    fun `status aktivitas segar 3 menit lalu kedaluwarsa`() {
        val now = 1_800_000_000_000L
        assertTrue(isStatusFresh(iso(now - 60_000L), now))
        assertTrue(isStatusFresh(iso(now - 180_000L), now))
        assertFalse(isStatusFresh(iso(now - 181_000L), now))
        assertFalse(isStatusFresh("", now))
    }

    @Test
    fun `gelembung aktivitas satu agent dan gabungan ringkas`() {
        val now = 1_800_000_000_000L
        val loki = member("loki", "LOKI", status = "mengetik", nowMs = now)
        assertEquals(
            "LOKI sedang mengetik…",
            workspaceActivityText(listOf(loki), "owner", now)
        )
        val kapten = member(
            "kapten", "KAPTEN",
            status = "mengerjakan laporan cuaca…", nowMs = now
        )
        assertEquals(
            "LOKI sedang mengetik… • KAPTEN sedang mengerjakan laporan cuaca…",
            workspaceActivityText(listOf(loki, kapten), "owner", now)
        )
        // Lebih dari 3 agent aktif diringkas.
        val thor = member("thor", "THOR", status = "mengetik", nowMs = now)
        val hulk = member("hulk", "HULK", status = "mengetik", nowMs = now)
        assertEquals(
            "LOKI sedang mengetik… • KAPTEN sedang mengerjakan laporan cuaca… • " +
                "THOR sedang mengetik… • +1 agent lain",
            workspaceActivityText(listOf(loki, kapten, thor, hulk), "owner", now)
        )
    }

    @Test
    fun `gelembung kosong untuk owner status kosong dan status basi`() {
        val now = 1_800_000_000_000L
        val owner = member(
            "owner", "Bos", owner = true, status = "mengetik", nowMs = now
        )
        val idle = member("loki", "LOKI", nowMs = now)
        val stale = member(
            "thor", "THOR", status = "mengetik",
            statusAgeMs = 10 * 60_000L, nowMs = now
        )
        assertNull(workspaceActivityText(listOf(owner, idle, stale), "owner", now))
        assertNull(workspaceActivityText(emptyList(), "owner", now))
    }

    @Test
    fun `gelembung hanya untuk mengetik merespons mengerjakan`() {
        // Tampil: mengetik/merespons/membalas/mengerjakan dsb.
        assertTrue(isTypingOrWorkingStatus("mengetik…"))
        assertTrue(isTypingOrWorkingStatus("mengerjakan pengisian nilai…"))
        assertTrue(isTypingOrWorkingStatus("membalas pesan Owner"))
        assertTrue(isTypingOrWorkingStatus("merespons chat Owner"))
        assertTrue(isTypingOrWorkingStatus("menyusun laporan"))
        // Sembunyi: status kehadiran/diam, termasuk frasa nyata agent.
        assertFalse(isTypingOrWorkingStatus("KAPTEN aktif, memeriksa Ruang Kerja"))
        assertFalse(isTypingOrWorkingStatus("online - LOKI terhubung kembali"))
        assertFalse(isTypingOrWorkingStatus("THOR terhubung"))
        assertFalse(isTypingOrWorkingStatus("memantau Ruang Kerja"))
        assertFalse(isTypingOrWorkingStatus("aktif"))
        assertFalse(isTypingOrWorkingStatus("siap membantu"))
        assertFalse(isTypingOrWorkingStatus("menunggu tugas"))
        assertFalse(isTypingOrWorkingStatus(""))
        // Ragu (campuran diam + kerja): sembunyikan.
        assertFalse(isTypingOrWorkingStatus("aktif memeriksa dan mengerjakan"))
    }

    @Test
    fun `gelembung menyaring status kehadiran agent nyata`() {
        val now = 1_800_000_000_000L
        val kapten = member(
            "kapten", "KAPTEN",
            status = "KAPTEN aktif, memeriksa Ruang Kerja", nowMs = now
        )
        val loki = member(
            "loki", "LOKI",
            status = "online - LOKI terhubung kembali", nowMs = now
        )
        val thor = member(
            "thor", "THOR", status = "THOR terhubung", nowMs = now
        )
        assertNull(
            workspaceActivityText(listOf(kapten, loki, thor), "owner", now)
        )
        val typing = member(
            "loki", "LOKI", status = "mengetik", nowMs = now
        )
        assertEquals(
            "LOKI sedang mengetik…",
            workspaceActivityText(listOf(kapten, typing, thor), "owner", now)
        )
    }

    @Test
    fun `notifikasi akun umum anti banjir dan hormati toggle`() {
        val now = 1_800_000_000_000L
        assertEquals(
            "Pesan baru dari LOKI",
            accountMessageNotificationText("LOKI")
        )
        // Pertama kali: beri tahu.
        assertTrue(shouldNotifyAccountMessage(true, false, 0L, now))
        // Dalam jeda 2 menit: diam (anti-banjir).
        assertFalse(
            shouldNotifyAccountMessage(true, false, now - 60_000L, now)
        )
        // Jeda lewat: beri tahu lagi.
        assertTrue(
            shouldNotifyAccountMessage(true, false, now - 120_000L, now)
        )
        // Toggle mati atau akun sedang dibuka: tidak pernah.
        assertFalse(shouldNotifyAccountMessage(false, false, 0L, now))
        assertFalse(shouldNotifyAccountMessage(true, true, 0L, now))
    }

    @Test
    fun `sql migrasi kehadiran mengganti mm_members_json saja`() {
        assertTrue(PRESENCE_MIGRATION_SQL.contains("mm_members_json"))
        assertTrue(PRESENCE_MIGRATION_SQL.contains("status_text"))
        assertTrue(PRESENCE_MIGRATION_SQL.contains("status_updated_at"))
        assertFalse(PRESENCE_MIGRATION_SQL.contains("drop table"))
        assertTrue(PRESENCE_UPDATE_NOTE.contains("v4.0.5"))
    }
}
