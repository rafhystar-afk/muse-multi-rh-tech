package id.rhtech.musemulti

import com.wireguard.config.Config
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.StringReader

/**
 * v4.0.8: VPN WireGuard hanya untuk aplikasi ini. Kunci di bawah ini
 * kunci contoh nol (bukan kunci sungguhan) hanya untuk uji parse.
 */
class VpnLogicTest {

    private val dummyKey = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="

    private val sample = """
        [Interface]
        PrivateKey = $dummyKey
        Address = 10.8.0.2/32
        DNS = 1.1.1.1

        [Peer]
        PublicKey = $dummyKey
        Endpoint = 203.0.113.10:51820
        AllowedIPs = 0.0.0.0/0
        PersistentKeepalive = 25
    """.trimIndent()

    @Test
    fun restrictAddsOnlyThisApp() {
        val restricted = VpnLogic.restrictConfigToApp(sample, "id.rhtech.musemulti")
        assertTrue(restricted.contains("IncludedApplications = id.rhtech.musemulti"))
        val parsed = Config.parse(BufferedReader(StringReader(restricted)))
        assertEquals(setOf("id.rhtech.musemulti"), parsed.`interface`.includedApplications)
        assertTrue(parsed.`interface`.excludedApplications.isEmpty())
    }

    @Test
    fun restrictRemovesOtherApplications() {
        val hostile = sample.replace(
            "DNS = 1.1.1.1",
            "DNS = 1.1.1.1\nIncludedApplications = com.contoh.lain, com.contoh.dua\n" +
                "ExcludedApplications = id.rhtech.musemulti"
        )
        val restricted = VpnLogic.restrictConfigToApp(hostile, "id.rhtech.musemulti")
        val parsed = Config.parse(BufferedReader(StringReader(restricted)))
        assertEquals(setOf("id.rhtech.musemulti"), parsed.`interface`.includedApplications)
        assertTrue(parsed.`interface`.excludedApplications.isEmpty())
    }

    @Test
    fun validConfigHasNoProblem() {
        assertNull(VpnLogic.configProblem(sample))
        assertEquals("203.0.113.10:51820", VpnLogic.endpointOf(sample))
    }

    @Test
    fun incompleteConfigExplained() {
        assertNotNull(VpnLogic.configProblem(""))
        assertNotNull(VpnLogic.configProblem("[Interface]\nAddress = 10.8.0.2/32"))
        assertNotNull(
            VpnLogic.configProblem(
                "[Interface]\nPrivateKey = $dummyKey\nAddress = 10.8.0.2/32\n" +
                    "[Peer]\nPublicKey = $dummyKey\nAllowedIPs = 0.0.0.0/0"
            )
        )
    }

    @Test
    fun statusLabels() {
        assertEquals("Mati", VpnLogic.statusLabel(VpnLogic.Status.OFF, 0L, 0L))
        assertEquals(
            "Menyambung…",
            VpnLogic.statusLabel(VpnLogic.Status.CONNECTING, 0L, 0L)
        )
        val since = 1_700_000_000_000L
        val label = VpnLogic.statusLabel(VpnLogic.Status.ON, since, since + 5 * 60_000L)
        assertTrue(label.startsWith("Terhubung sejak "))
        assertTrue(label.contains("(5 mnt)"))
        assertEquals("Terhubung", VpnLogic.statusLabel(VpnLogic.Status.ON, 0L, since))
    }
}
