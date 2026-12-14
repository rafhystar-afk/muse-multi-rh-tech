package id.rhtech.musemulti.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.rhtech.musemulti.VpnLogic
import id.rhtech.musemulti.VpnManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar VPN WireGuard dalam aplikasi (v4.0.8).
 *
 * VPN ini hanya membawa trafik Muse Multi sendiri (IncludedApplications
 * dipaksa berisi paket aplikasi ini saja di VpnManager). Konfigurasi
 * ditempel pengguna dari server WireGuard miliknya, disimpan
 * terenkripsi, dan tidak ada server bawaan di dalam aplikasi.
 */
@Composable
fun VpnScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ui by VpnManager.state.collectAsState()
    var editorText by remember { mutableStateOf(VpnManager.savedConfig(context)) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var publicIp by remember { mutableStateOf<String?>(null) }
    var checkingIp by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        VpnManager.refreshState(context)
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            VpnManager.start(context)
        } else {
            Toast.makeText(
                context,
                "Izin VPN ditolak, VPN tidak dinyalakan.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun setVpnEnabled(enabled: Boolean) {
        if (enabled) {
            val permissionIntent = VpnManager.start(context)
            if (permissionIntent != null) permissionLauncher.launch(permissionIntent)
        } else {
            VpnManager.stop(context)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "vpn_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "VPN",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                            color = MuseColors.TextPrimary
                        )
                        Text(
                            text = "WireGuard khusus aplikasi ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                    }
                }
            }
        }

        item(key = "vpn_status", contentType = "card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = if (ui.status == VpnLogic.Status.ON) {
                        MuseColors.AccentBorder
                    } else {
                        MuseColors.BorderSubtle
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(
                                            color = when (ui.status) {
                                                VpnLogic.Status.ON -> Color(0xFF1F9D55)
                                                VpnLogic.Status.CONNECTING -> Color(0xFFEAB308)
                                                VpnLogic.Status.OFF -> MuseColors.TextMuted
                                            },
                                            shape = CircleShape
                                        )
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = VpnLogic.statusLabel(ui.status, ui.sinceMs, nowMs),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MuseColors.TextPrimary
                                    )
                                    Text(
                                        text = when {
                                            !ui.hasConfig -> "Belum ada konfigurasi"
                                            ui.endpoint != null -> "Server ${ui.endpoint}"
                                            else -> "Konfigurasi tersimpan"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MuseColors.TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = ui.status != VpnLogic.Status.OFF,
                                onCheckedChange = { setVpnEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MuseColors.Accent,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MuseColors.SurfaceSoft,
                                    uncheckedBorderColor = Color.Transparent
                                )
                            )
                        }
                        Text(
                            text = "Hanya trafik Muse Multi (akun muse.ai dan Ruang Kerja) " +
                                "yang lewat VPN ini. Aplikasi lain di HP tidak ikut. " +
                                "Android hanya mengizinkan satu VPN menyala dalam satu waktu, " +
                                "jadi VPN lain akan mati bila yang ini dinyalakan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                        ui.error?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.StatusDangerText
                            )
                        }
                    }
                }
            }
        }

        item(key = "vpn_ip", contentType = "card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "IP publik aplikasi ini",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MuseColors.TextPrimary
                        )
                        Text(
                            text = publicIp?.let { "IP sekarang: $it" }
                                ?: "Tekan tombol untuk melihat IP yang dipakai aplikasi ini. " +
                                "Bandingkan sebelum dan sesudah VPN menyala: sesudah menyala, " +
                                "IP-nya harus IP server VPN Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                        Surface(
                            onClick = {
                                if (!checkingIp) {
                                    checkingIp = true
                                    scope.launch {
                                        val ip = VpnManager.publicIp()
                                        publicIp = ip ?: "gagal diperiksa (tidak ada koneksi?)"
                                        checkingIp = false
                                    }
                                }
                            },
                            enabled = !checkingIp,
                            shape = CircleShape,
                            color = MuseColors.TextPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier.height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (checkingIp) "Memeriksa…" else "Cek IP publik",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "vpn_config", contentType = "card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VpnKey,
                                contentDescription = null,
                                tint = MuseColors.TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Konfigurasi WireGuard",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.TextPrimary
                            )
                        }
                        Text(
                            text = "Tempel konfigurasi wg-quick dari server WireGuard Anda " +
                                "sendiri, lalu simpan. Isinya disimpan terenkripsi di HP ini " +
                                "dan tidak dikirim ke mana-mana. Aplikasi ini tidak membawa " +
                                "server atau kunci bawaan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                        Text(
                            text = "Cara pengguna lain memakai VPN",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MuseColors.TextPrimary
                        )
                        Text(
                            text = "Aplikasi ini menerima konfigurasi WireGuard standar " +
                                "(format wg-quick) yang ditempel sekali di sini. Pengguna " +
                                "lain biasanya memakai salah satu dari dua cara: memasang " +
                                "WireGuard di server atau VPS miliknya sendiri lalu menempel " +
                                "konfigurasi client yang dibuat server itu, atau mengunduh " +
                                "berkas konfigurasi WireGuard dari penyedia VPN yang " +
                                "menyediakannya (misalnya Mullvad, Proton VPN, atau IVPN) " +
                                "lalu menempel isinya di sini. Trafik Anda pergi ke server " +
                                "atau penyedia pilihan Anda sendiri, tidak pernah lewat " +
                                "server orang lain, dan tidak perlu akun apa pun di aplikasi ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                        OutlinedTextField(
                            value = editorText,
                            onValueChange = { editorText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp),
                            placeholder = {
                                Text(
                                    text = "[Interface]\nPrivateKey = …\nAddress = …\n\n[Peer]\n" +
                                        "PublicKey = …\nEndpoint = …\nAllowedIPs = 0.0.0.0/0",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp
                                )
                            },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val problem = VpnManager.saveConfig(context, editorText)
                                    if (problem == null) {
                                        Toast.makeText(
                                            context,
                                            "Konfigurasi VPN tersimpan.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, problem, Toast.LENGTH_LONG).show()
                                    }
                                },
                                shape = CircleShape,
                                color = MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.height(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Simpan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                onClick = { confirmDelete = true },
                                enabled = ui.hasConfig,
                                shape = CircleShape,
                                color = if (ui.hasConfig) {
                                    MuseColors.StatusDangerBg
                                } else {
                                    MuseColors.SurfaceSoft
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.height(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Hapus konfigurasi",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (ui.hasConfig) {
                                            MuseColors.StatusDangerText
                                        } else {
                                            MuseColors.TextMuted
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus konfigurasi VPN?") },
            text = {
                Text(
                    "VPN akan dimatikan dan konfigurasi tersimpan dihapus dari HP ini. " +
                        "Anda bisa menempelnya lagi kapan saja."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    VpnManager.deleteConfig(context)
                    editorText = ""
                    publicIp = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}
