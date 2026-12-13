package id.rhtech.musemulti

import id.rhtech.musemulti.ui.MuseAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.0.3: aturan kerja Ruang Kerja ditanam ke paket agent sesudah
 *  blok kredensial, terpisah jelas, agar parsing paket lama tetap
 *  bekerja dan agent pengguna baru langsung menerapkan cara kerja
 *  yang sama. */
class AgentPacketRulesTest {

    private fun packet(): String = agentPacket(
        config = WorkspaceRecord(
            workspaceName = "Ruang Kerja Uji",
            supabaseUrl = "https://contoh.supabase.co",
            publishableKey = "sb_publishable_contoh",
            driveFolderUrl = "https://drive.google.com/drive/folders/contoh"
        ),
        account = MuseAccount(id = "a1", label = "AGENT", workspaceRole = "Penguji"),
        grant = AgentGrant("agent", "AGENT", "mmagt_contoh")
    )

    @Test
    fun credentialBlockUnchangedAndFirst() {
        val text = packet()
        assertTrue(text.startsWith("Paket penyiapan agent Muse Multi RH Tech"))
        assertTrue(text.contains("Project URL Supabase: https://contoh.supabase.co"))
        assertTrue(text.contains("Publishable key: sb_publishable_contoh"))
        assertTrue(text.contains("ID anggota: agent"))
        assertTrue(text.contains("Token anggota: mmagt_contoh"))
        // Aturan kerja sesudah kredensial + daftar RPC, terpisah "---".
        val separator = text.indexOf("\n---\n")
        assertTrue(separator > text.indexOf("Token anggota:"))
        assertTrue(separator > text.indexOf("mm_agent_choice_sets"))
    }

    @Test
    fun rulesCoverStandingConventions() {
        val rules = WORKSPACE_WORK_RULES
        assertTrue(rules.contains("mm_agent_create_approval"))
        assertTrue(rules.contains("mm_agent_create_choice_set"))
        assertTrue(rules.contains("mm_agent_create_step"))
        assertTrue(rules.contains("mm_agent_toggle_step"))
        assertTrue(rules.contains("@mention"))
        assertTrue(rules.contains("Drive"))
        assertTrue(rules.contains("mm_agent_heartbeat"))
        assertTrue(rules.contains("Satu tugas satu penanggung jawab"))
        // v4.0.7: kartu izin sistem di akun agent wajib disuarakan.
        assertTrue(rules.contains("Kartu izin sistem"))
        assertTrue(rules.contains("tautan"))
        assertTrue(rules.contains("Izinkan/Tolak"))
        // Wording generik: Owner, bukan nama pribadi.
        assertTrue(rules.contains("Owner"))
        assertEquals(-1, rules.indexOf("Rafiuddin"))
    }

    @Test
    fun packetEndsWithRules() {
        assertTrue(packet().trimEnd().endsWith(WORKSPACE_WORK_RULES.trimEnd()))
    }
}
