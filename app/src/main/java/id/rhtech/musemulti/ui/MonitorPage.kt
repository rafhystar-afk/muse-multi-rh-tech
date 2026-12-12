package id.rhtech.musemulti.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MonitorPage(
    accounts: List<MuseAccount>,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    cookieAccountIds: Set<String> = emptySet(),
    onRefreshTelemetry: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val weekTotal = remember(dailyActivity) { dailyActivity.sumOf { it.count } }
    val totalUnread = remember(accounts) { accounts.sumOf { it.unreadCount } }
    val syncedCount = remember(accounts) {
        accounts.count {
            it.usageQuota?.weeklyUsedPercent != null ||
                it.usageQuota?.additionalUsedPercent != null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "monitor_header", contentType = "header") {
            LightPageHeader(
                title = "Monitor",
                onRefresh = onRefreshTelemetry,
                onSettingsClick = onOpenSettings
            )
        }

        // Card 1: Performa & Koneksi
        item(key = "perf_card", contentType = "perf") {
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Performa & Koneksi",
                                style = MaterialTheme.typography.titleSmall,
                                color = MuseColors.TextSecondary
                            )
                            Text(
                                text = "Diperbarui ${telemetry.lastUpdatedText}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.TextMuted
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val primaryMetric = when {
                                telemetry.isProbing -> "..."
                                telemetry.museOnline == true -> "${telemetry.museLatencyMs ?: 0}"
                                telemetry.museOnline == false -> "Off"
                                else -> "${telemetry.appHeapUsedMb}"
                            }
                            val primaryUnit = when {
                                telemetry.isProbing -> "uji koneksi"
                                telemetry.museOnline == true -> "ms muse.ai"
                                telemetry.museOnline == false -> "muse.ai offline"
                                else -> "MB heap"
                            }
                            Text(
                                text = primaryMetric,
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                                color = if (telemetry.museOnline == false) MuseColors.StatusDanger else MuseColors.TextPrimary
                            )
                            Text(
                                text = primaryUnit,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MuseColors.TextSecondary,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // alpha.18: titik metrik jujur. Nol tidak
                            // lagi digambar seolah terisi, dan data
                            // profil tidak memakai penyebut karangan
                            // 256 MB; titiknya relatif terhadap ruang
                            // data yang masih bebas + data profil.
                            val ramDots = metricFilledDots(telemetry.deviceRamPercent / 100f)
                            val freeBytes = (telemetry.deviceFreeGb * 1024f * 1024f * 1024f).toLong()
                            val storageRatio = if (telemetry.profileStorageBytes + freeBytes > 0L) {
                                telemetry.profileStorageBytes.toFloat() /
                                    (telemetry.profileStorageBytes + freeBytes).toFloat()
                            } else {
                                0f
                            }
                            val storageDots = metricFilledDots(storageRatio)
                            val heapRatio = telemetry.appHeapUsedMb.toFloat() /
                                telemetry.appHeapMaxMb.coerceAtLeast(1)
                            val heapDots = metricFilledDots(heapRatio)

                            DotMetricColumn(
                                icon = Icons.Rounded.Memory,
                                value = "${telemetry.deviceRamPercent}% RAM HP",
                                filledDots = ramDots,
                                modifier = Modifier.weight(1f)
                            )
                            DotMetricColumn(
                                icon = Icons.Rounded.Storage,
                                value = "${formatBytes(telemetry.profileStorageBytes)} profil",
                                filledDots = storageDots,
                                modifier = Modifier.weight(1f)
                            )
                            DotMetricColumn(
                                icon = Icons.Rounded.Language,
                                value = "${telemetry.appHeapUsedMb}/${telemetry.appHeapMaxMb} MB heap",
                                filledDots = heapDots,
                                onClick = onRefreshTelemetry,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "RAM HP ${"%.1f".format(telemetry.deviceRamUsedGb)}/" +
                                "${"%.1f".format(telemetry.deviceRamTotalGb)} GB • " +
                                "ruang bebas ${"%.1f".format(telemetry.deviceFreeGb)} GB • " +
                                "WebView ${telemetry.webViewVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextMuted
                        )
                    }
                }
            }
        }

        // Card 2: Aktivitas 7 Hari
        item(key = "activity_card", contentType = "activity") {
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Ringkasan Mingguan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextMuted
                                )
                                Text(
                                    text = "Aktivitas 7 Hari",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MuseColors.TextPrimary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.AccentSoft
                            ) {
                                Text(
                                    text = "$weekTotal kali dibuka",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MuseColors.AccentText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        CapsuleBarChart(dailyActivity = dailyActivity)

                        Text(
                            text = if (weekTotal == 0) {
                                "Belum ada akun yang dibuka dalam 7 hari terakhir."
                            } else {
                                "Dihitung dari setiap akun yang dibuka di aplikasi ini, bukan pesan Ruang Kerja."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextMuted
                        )
                    }
                }
            }
        }

        // Card 3: Status & Kuota Akun (all real metrics + per-account quota bars & Sync/Buka)
        item(key = "ops_quota_card", contentType = "ops_quota") {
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Status & Kuota Akun",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MuseColors.TextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactStatTile(
                                label = "Tab RAM",
                                value = "${warmAccountIds.size}/${accounts.size}",
                                valueColor = if (warmAccountIds.isNotEmpty()) MuseColors.StatusLiveText else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatTile(
                                label = "Pesan Baru",
                                value = "$totalUnread",
                                valueColor = if (totalUnread > 0) MuseColors.StatusDangerText else MuseColors.TextPrimary,
                                showMessageIcon = totalUnread > 0,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatTile(
                                label = "Kuota Sync",
                                value = "$syncedCount/${accounts.size}",
                                valueColor = if (syncedCount > 0) MuseColors.AccentText else MuseColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (accounts.isEmpty()) {
                            Text(
                                text = "Belum ada akun Muse. Tambahkan akun untuk mulai memantau status dan kuota.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        } else {
                            accounts.forEach { account ->
                                val isWarm = account.id in warmAccountIds
                                val quota = account.usageQuota
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MuseColors.SurfaceSoft)
                                        .clickable { onOpenAccount(account) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AccountAvatar(account = account, size = 34.dp, showLiveDot = isWarm)
                                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = account.label,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = MuseColors.TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (account.unreadCount > 0) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = MuseColors.StatusDanger
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.MarkChatUnread,
                                                                    contentDescription = "Pesan baru",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(11.dp)
                                                                )
                                                                Text(
                                                                    text = "${account.unreadCount}",
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                                    color = Color.White
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                val stateText = buildString {
                                                    append(if (isWarm) "Aktif di RAM" else "Standby")
                                                    append(
                                                        if (account.id in cookieAccountIds) {
                                                            " • cookie tersimpan"
                                                        } else {
                                                            " • belum ada cookie"
                                                        }
                                                    )
                                                    if (!isWarm) append(" • ${account.lastOpenedText}")
                                                    if (!account.vmState.isNullOrBlank()) append(" • VM ${account.vmState}")
                                                    if (account.sessionExpired) append(" • Kedaluwarsa")
                                                }
                                                Text(
                                                    text = stateText,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = if (account.sessionExpired) MuseColors.StatusDanger else MuseColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onSyncAccountQuota(account) },
                                            shape = CircleShape,
                                            color = if (isWarm) MuseColors.AccentSoft else MuseColors.SurfaceWhite
                                        ) {
                                            Text(
                                                text = if (isWarm) "Sync kuota" else "Buka",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isWarm) MuseColors.AccentText else MuseColors.TextPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    if (quota != null) {
                                        quota.weeklyUsedPercent?.let { usedPct ->
                                            val leftPct = (100 - usedPct).coerceIn(0, 100)
                                            val barColor = when {
                                                usedPct >= 90 -> MuseColors.StatusDanger
                                                usedPct >= 70 -> Color(0xFFF2994A)
                                                else -> MuseColors.StatusLive
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Weekly" + if (quota.weeklyResetText.isNotEmpty()) " • ${shortWeeklyResetText(quota.weeklyResetText)}" else "",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                        color = MuseColors.TextMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .weight(1f, fill = false)
                                                            .padding(end = 8.dp)
                                                    )
                                                    Text(
                                                        text = "Sisa $leftPct%",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                                        color = MuseColors.TextPrimary,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(CircleShape)
                                                        .background(MuseColors.SurfaceWhite)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth((usedPct.coerceIn(0, 100) / 100f).coerceAtLeast(if (usedPct > 0) 0.04f else 0f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(barColor)
                                                    )
                                                }
                                            }
                                        }

                                        if (quota.additionalUsedPercent != null || quota.additionalLeftText.isNotEmpty()) {
                                            val extraInfo = buildString {
                                                append("Additional: ")
                                                if (quota.additionalLeftText.isNotEmpty()) {
                                                    append(quota.additionalLeftText)
                                                } else if (quota.additionalUsedPercent != null) {
                                                    append("Sisa ${(100 - quota.additionalUsedPercent).coerceIn(0, 100)}%")
                                                }
                                            }
                                            Text(
                                                text = extraInfo,
                                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                                color = MuseColors.StatusInfoText
                                            )
                                        }

                                        Text(
                                            text = quotaFreshnessLabel(
                                                syncedAtEpochMs = quota.syncedAtEpochMs,
                                                syncedAtText = quota.syncedAtText,
                                                nowEpochMs = System.currentTimeMillis()
                                            ),
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = MuseColors.TextMuted
                                        )
                                    } else {
                                        Text(
                                            text = "Kuota belum tersinkron. Tekan ${if (isWarm) "Sync kuota" else "Buka"} setelah login muse.ai.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = MuseColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Perpendek kalimat reset kuota dari probe menjadi "Reset: <tanggal>".
 * Probe mengembalikan kalimat bebas, mis. "Batas mingguan diatur ulang pada
 * 18 Des" — tanggalnya ada di ujung kalimat, jadi bila teks penuh dipakai,
 * tanggal justru terpotong ellipsis di baris yang sempit. Bila tanggal tidak
 * bisa diambil, kembalikan kalimat penuh (baris tetap aman karena teks reset
 * diberi weight + ellipsis dan "Sisa N%" softWrap=false).
 *
 * Penyimpangan dari peraja atas permintaan Bos (alpha.9, 11 Des 2026): di
 * peraja teks reset yang panjang menjepit "Sisa N%" hingga melipat vertikal
 * per karakter di tepi kanan kartu akun Monitor.
 */
internal fun shortWeeklyResetText(resetText: String): String {
    val trimmed = resetText.trim()
    if (trimmed.isEmpty()) return ""
    val date = Regex("""(?:pada|on)\s+(.+)$""", RegexOption.IGNORE_CASE)
        .find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    return if (date.isNotEmpty()) "Reset: $date" else "Reset $trimmed"
}

@Composable
private fun DotMetricColumn(
    icon: ImageVector,
    value: String,
    filledDots: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DotMatrixIndicator(
            filledCount = filledDots,
            totalSlots = 15,
            columns = 5
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MuseColors.TextMuted,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MuseColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CapsuleBarChart(dailyActivity: List<DailyActivityPoint>) {
    val maxCount = dailyActivity.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val barPalette = listOf(
        MuseColors.BarViolet,
        MuseColors.BarBlue,
        MuseColors.BarOlive,
        MuseColors.BarOchre,
        MuseColors.BarOrange
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        dailyActivity.forEachIndexed { index, point ->
            val isToday = index == dailyActivity.lastIndex
            val fraction = if (point.count == 0) 0.03f else (point.count.toFloat() / maxCount).coerceIn(0.12f, 1f)
            val animatedHeight by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                label = "capsule_bar_$index"
            )
            val barColor = when {
                point.count == 0 -> MuseColors.SurfaceMuted
                isToday -> MuseColors.BarOrange
                else -> barPalette[index % barPalette.size]
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MuseColors.SurfaceSoft),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .background(barColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = "${point.count}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (point.count > 0) Color.White else MuseColors.TextMuted,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                Text(
                    text = point.dayLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isToday) MuseColors.TextPrimary else MuseColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactStatTile(
    label: String,
    value: String,
    valueColor: Color,
    showMessageIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MuseColors.SurfaceSoft)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = MuseColors.TextMuted,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showMessageIcon) {
                Icon(
                    imageVector = Icons.Rounded.MarkChatUnread,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1
            )
        }
    }
}
