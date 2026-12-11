package id.rhtech.musemulti.ui

import android.app.DownloadManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.rhtech.musemulti.DownloadHistory
import id.rhtech.musemulti.DownloadRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Daftar "Unduhan" dalam aplikasi (alpha.10): berkas yang diunduh dari
 *  muse.ai — unduhan blob (MediaStore) maupun unduhan https biasa
 *  (DownloadManager). Ketuk baris untuk membuka berkas; tombol hapus
 *  hanya menghapus dari daftar, BUKAN berkasnya (berkas tetap di
 *  folder Unduhan perangkat). */
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var records by remember { mutableStateOf(DownloadHistory.list(context)) }
    // Status/ukuran terkini unduhan DownloadManager (bisa berubah selama
    // mengunduh) — dibaca sekali saat halaman dibuka.
    var dmInfo by remember { mutableStateOf<Map<String, Pair<Long?, String?>>>(emptyMap()) }

    LaunchedEffect(Unit) {
        val resolved = mutableMapOf<String, Pair<Long?, String?>>()
        records.forEach { record ->
            record.downloadManagerId?.let { dmId ->
                val info = DownloadHistory.queryDmInfo(context, dmId)
                val statusText = when (info?.status) {
                    DownloadManager.STATUS_SUCCESSFUL -> "Selesai"
                    DownloadManager.STATUS_RUNNING,
                    DownloadManager.STATUS_PAUSED,
                    DownloadManager.STATUS_PENDING -> "Mengunduh…"
                    DownloadManager.STATUS_FAILED -> "Gagal"
                    else -> null
                }
                resolved[record.id] = info?.totalBytes to statusText
            }
        }
        dmInfo = resolved
    }

    fun openRecord(record: DownloadRecord) {
        if (!DownloadHistory.openRecord(context, record)) {
            Toast.makeText(
                context,
                "Berkas belum bisa dibuka (unduhan mungkin belum selesai).",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun removeRecord(record: DownloadRecord) {
        DownloadHistory.remove(context, record.id)
        records = DownloadHistory.list(context)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "downloads_header", contentType = "header") {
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
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Unduhan",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                        color = MuseColors.TextPrimary
                    )
                }
                Text(
                    text = "Berkas yang diunduh dari muse.ai",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary,
                    modifier = Modifier.padding(start = 50.dp)
                )
            }
        }

        if (records.isEmpty()) {
            item(key = "downloads_empty", contentType = "empty_state") {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Belum ada unduhan",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MuseColors.TextPrimary
                            )
                            Text(
                                text = "Unduh berkas dari muse.ai — tautan blob maupun " +
                                    "tautan berkas biasa — dan berkasnya akan " +
                                    "tampil di sini untuk dibuka langsung.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { record ->
                val dm = dmInfo[record.id]
                val sizeText = when {
                    record.sizeBytes > 0L -> formatBytes(record.sizeBytes)
                    dm?.first != null -> formatBytes(dm?.first ?: 0L)
                    record.downloadManagerId != null -> "Ukuran tidak diketahui"
                    else -> "0 B"
                }
                val statusText = dm?.second
                val dateText = SimpleDateFormat(
                    "dd MMM yyyy, HH:mm",
                    Locale("id", "ID")
                ).format(Date(record.finishedAtEpochMs))
                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                    EditorialCard(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = MuseColors.SurfaceWhite,
                        borderColor = MuseColors.BorderSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.SurfaceSoft,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MuseColors.TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = record.name,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MuseColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        sizeText,
                                        statusText,
                                        dateText
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp
                                    ),
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { openRecord(record) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Buka berkas",
                                    tint = MuseColors.Accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { removeRecord(record) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Hapus dari daftar",
                                    tint = MuseColors.TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "downloads_note", contentType = "note") {
                Box(modifier = Modifier.padding(horizontal = 22.dp)) {
                    Text(
                        text = "Berkas tersimpan di folder Unduhan perangkat. " +
                            "Menghapus dari daftar ini tidak menghapus berkasnya.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MuseColors.TextMuted
                    )
                }
            }
        }
    }
}
