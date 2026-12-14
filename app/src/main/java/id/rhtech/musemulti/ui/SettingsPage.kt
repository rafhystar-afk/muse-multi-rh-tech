package id.rhtech.musemulti.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.rhtech.musemulti.AppUpdateInfo
import id.rhtech.musemulti.R

@Composable
fun SettingsPage(
    installedVersion: String,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    cardSoundEnabled: Boolean,
    backgroundMonitorEnabled: Boolean,
    warmCount: Int,
    profileStorageBytes: Long,
    onCheckUpdateClick: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onToggleCardSound: (Boolean) -> Unit,
    onToggleBackgroundMonitor: (Boolean) -> Unit,
    // v4.0.2: notifikasi bilah status Ruang Kerja + keputusan.
    workspaceNotificationsEnabled: Boolean = true,
    onToggleWorkspaceNotifications: (Boolean) -> Unit = {},
    onCloseAllWarmTabs: () -> Unit,
    // Seksi "Ruang Kerja" (alpha.10; alpha.11): tombol utama membuka hub
    // "Pengaturan Ruang Kerja" (status + Profil Owner + Peserta + Drive +
    // SQL); false = halaman tim belum disiapkan (sembunyikan seksi).
    showTeamSection: Boolean = false,
    workspaceReady: Boolean = false,
    onOpenWorkspaceSettings: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    // v4.0.9: mode Notifikasi selalu aktif (layanan latar depan).
    notificationsAlwaysActive: Boolean = true,
    onToggleNotificationsAlwaysActive: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // alpha.19: ruang bawah cukup agar kartu terakhir tidak
        // tertutup homebar mengambang.
        contentPadding = PaddingValues(bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                    color = MuseColors.TextPrimary
                )
                Text(
                    text = "Update aplikasi, preferensi, dan memori",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )
            }
        }

        // Card 1: Versi & Auto-Update GitHub
        item(key = "update_card", contentType = "update_card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = if (availableUpdate != null) MuseColors.AccentBorder else MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // alpha.19: logo resmi Muse Multi Wordmark (Desain 7)
                            // menggantikan maskot plush lama.
                            Image(
                                painter = painterResource(id = R.drawable.logo_muse_multi_wordmark),
                                contentDescription = "Logo Muse Multi Wordmark",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Muse Multi v$installedVersion",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary
                                )
                                Text(
                                    text = updateStatusMessage
                                        ?: "Terhubung ke GitHub rafhystar-afk/muse-multi-rh-tech",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (availableUpdate != null) MuseColors.AccentText else MuseColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (availableUpdate != null) onOpenUpdateDialog() else onCheckUpdateClick()
                                },
                                enabled = !isCheckingUpdate,
                                shape = CircleShape,
                                color = if (availableUpdate != null) MuseColors.Accent else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when {
                                            isCheckingUpdate -> "  Mengecek..."
                                            availableUpdate != null -> "  Update v${availableUpdate.latestVersion}"
                                            else -> "  Cek Update"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    val url = availableUpdate?.releasePageUrl
                                        ?: "https://github.com/rafhystar-afk/muse-multi-rh-tech/releases"
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                shape = CircleShape,
                                color = MuseColors.SurfaceSoft,
                                border = BorderStroke(1.dp, MuseColors.BorderSubtle),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Releases",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MuseColors.TextPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Buka GitHub Releases",
                                        tint = MuseColors.TextSecondary,
                                        modifier = Modifier
                                            .padding(start = 5.dp)
                                            .size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Kartu Ruang Kerja (alpha.10; alpha.11): semua persiapan Ruang
        // Kerja (Profil Owner, Peserta, Drive, SQL) dikumpulkan di hub
        // "Pengaturan Ruang Kerja"; Unduhan tetap dibuka dari sini.
        // Tanpa SQL rerun — backend tidak berubah.
        if (showTeamSection) {
            item(key = "team_card", contentType = "team_card") {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Ruang Kerja",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.TextPrimary
                            )
                            Text(
                                text = if (workspaceReady) {
                                    "Ruang Kerja terhubung — semua persiapan " +
                                        "(Profil Owner, peserta, Drive, SQL) " +
                                        "ada di Pengaturan Ruang Kerja."
                                } else {
                                    "Ruang Kerja belum dikonfigurasi — buka " +
                                        "Pengaturan Ruang Kerja untuk menyiapkan " +
                                        "Supabase dan peserta."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // alpha.19: tombol utama lebih lebar +
                                // teks sedikit lebih kecil agar label
                                // penuh tidak terpotong.
                                Surface(
                                    onClick = onOpenWorkspaceSettings,
                                    shape = CircleShape,
                                    color = MuseColors.TextPrimary,
                                    modifier = Modifier.weight(1.7f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Pengaturan Ruang Kerja",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenDownloads,
                                    shape = CircleShape,
                                    color = MuseColors.SurfaceSoft,
                                    border = BorderStroke(1.dp, MuseColors.BorderSubtle),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.height(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Unduhan",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MuseColors.TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Preferensi Aplikasi
        item(key = "prefs_card", contentType = "prefs_card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Preferensi",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MuseColors.TextPrimary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        SettingsToggleRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "Bunyi Geser Kartu",
                            subtitle = "Putar efek suara ringan saat menukar kartu akun",
                            checked = cardSoundEnabled,
                            onCheckedChange = onToggleCardSound
                        )

                        HorizontalDivider(
                            color = MuseColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        SettingsToggleRow(
                            icon = Icons.Rounded.MarkChatUnread,
                            title = "Pantau Pesan Latar Belakang",
                            subtitle = "Tab akun tetap aktif di latar belakang: badge pesan + notifikasi HP \"Pesan baru dari <nama akun>\" (tanpa isi pesan). Akun terakhir dipakai dihangatkan lagi saat aplikasi dibuka; badge bertahan sampai akunnya dibuka. Hanya tab hangat (maks 3) selagi aplikasi hidup — bukan push",
                            checked = backgroundMonitorEnabled,
                            onCheckedChange = onToggleBackgroundMonitor
                        )

                        HorizontalDivider(
                            color = MuseColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        SettingsToggleRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifikasi Ruang Kerja",
                            subtitle = "Pesan agent serta persetujuan/pilihan yang menunggu muncul di bilah notifikasi HP",
                            checked = workspaceNotificationsEnabled,
                            onCheckedChange = onToggleWorkspaceNotifications
                        )

                        HorizontalDivider(
                            color = MuseColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        SettingsToggleRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifikasi selalu aktif",
                            subtitle = "Aplikasi tetap memantau Ruang Kerja walau tertutup dan HP diam, jadi notifikasi tidak hilang. Ada satu notifikasi tetap berprioritas rendah selama mode ini menyala dan sedikit pemakaian baterai. Bila dimatikan, pemeriksaan hanya tiap 15 menit dan bisa ditunda HP",
                            checked = notificationsAlwaysActive,
                            onCheckedChange = onToggleNotificationsAlwaysActive
                        )

                        Text(
                            text = "Agar notifikasi tidak ditahan penghemat baterai HP, " +
                                "izinkan aplikasi ini berjalan tanpa batasan baterai. " +
                                "Di HP Infinix juga periksa Pengaturan > Baterai > " +
                                "Penghemat daya dan Pengaturan > Aplikasi > Muse Multi " +
                                "RH Tech: izinkan jalan di latar belakang dan mulai " +
                                "otomatis (autostart), jangan dibatasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary,
                            modifier = Modifier.padding(top = 10.dp)
                        )

                        val powerManager = context.getSystemService(
                            Context.POWER_SERVICE
                        ) as? PowerManager
                        val batteryExempt = powerManager
                            ?.isIgnoringBatteryOptimizations(context.packageName) == true
                        Surface(
                            onClick = {
                                if (!batteryExempt) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                Uri.parse("package:" + context.packageName)
                                            )
                                        )
                                    }
                                }
                            },
                            enabled = !batteryExempt,
                            shape = CircleShape,
                            color = if (batteryExempt) {
                                MuseColors.SurfaceSoft
                            } else {
                                MuseColors.TextPrimary
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier.height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (batteryExempt) {
                                        "Baterai sudah tanpa batasan"
                                    } else {
                                        "Izinkan tanpa batasan baterai"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (batteryExempt) {
                                        MuseColors.TextMuted
                                    } else {
                                        Color.White
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Memori & Penyimpanan
        item(key = "memory_card", contentType = "memory_card") {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.SurfaceSoft,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CleaningServices,
                                        contentDescription = null,
                                        tint = MuseColors.TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "Memori WebView",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary
                                )
                                Text(
                                    text = "$warmCount tab di RAM • ${formatBytes(profileStorageBytes)} data profil",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary,
                                    maxLines = 2
                                )
                            }
                        }

                        Surface(
                            onClick = onCloseAllWarmTabs,
                            enabled = warmCount > 0,
                            shape = CircleShape,
                            color = if (warmCount > 0) MuseColors.StatusDangerBg else MuseColors.SurfaceSoft
                        ) {
                            Text(
                                text = "Bebaskan",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (warmCount > 0) MuseColors.StatusDangerText else MuseColors.TextMuted,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MuseColors.SurfaceSoft,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) MuseColors.Accent else MuseColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MuseColors.TextSecondary
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MuseColors.Accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MuseColors.SurfaceMuted,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
