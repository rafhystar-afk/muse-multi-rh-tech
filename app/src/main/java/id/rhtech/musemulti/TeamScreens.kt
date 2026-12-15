package id.rhtech.musemulti

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import id.rhtech.musemulti.ui.HomeTab
import id.rhtech.musemulti.ui.MuseAccount
import id.rhtech.musemulti.ui.TaskEmptyKind
import id.rhtech.musemulti.ui.currentActivityText
import id.rhtech.musemulti.ui.relativeUpdatedText
import id.rhtech.musemulti.ui.taskProgressLabel
import id.rhtech.musemulti.ui.sortedTasksForDisplay
import id.rhtech.musemulti.ui.taskCounts
import id.rhtech.musemulti.ui.taskEmptyKind
import id.rhtech.musemulti.ui.taskProgressFraction
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Halaman tim RH Tech — port dari MainActivity.kt kode bersih
 * (v3.0.0-alpha.1-5), diadaptasi ke basis peraja:
 * - AccountRecord -> MuseAccount (basis peraja, sudah diperluas dengan
 *   field Ruang Kerja)
 * - LocalStore -> TeamStore (konfigurasi Workspace/Vault)
 * - BrowserHost -> MuseWebViewManager, dioper sebagai parameter
 *   (warmAccountIds, multiProfileSupported, onDeleteAccount, ...)
 * - Warna aksen mengikuti AccentPreset basis peraja (Design.kt)
 *
 * Yang dipertahankan tanpa perubahan perilaku: Ruang Kerja (chat +
 * strip Persetujuan/Pilihan lipat + kartu file Drive + ketuk avatar
 * anggota -> muse.ai + @mention tahan lama), Tugas + langkah,
 * Pengaturan Ruang Kerja (Profil Owner inline, setup SQL-only,
 * registrasi perangkat, Drive, paket agent), Peserta (paket otomatis
 * + Putar token), dan
 * detail agent (SATU tombol navy "Buka").
 */

/** Ikon satu tab dock + lencana merah kecil (pesan belum dibaca). */
@Composable
fun DockIcon(
    dark: Boolean,
    dest: HomeTab,
    tint: Color,
    sizeDp: Int,
    badge: Int
) {
    Box(contentAlignment = Alignment.Center) {
        when (dest) {
            HomeTab.BERANDA -> Icon(
                Icons.Filled.Home, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            // ACCOUNTS = Beranda peraja; dipetakan ke ikon Home yang sama
            // (dorman di alpha.7 — dock tim tidak terekspos di UI).
            HomeTab.ACCOUNTS -> Icon(
                Icons.Filled.Home, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            HomeTab.WORKSPACE -> Icon(
                Icons.Filled.Forum, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            HomeTab.TASKS -> Icon(
                Icons.Filled.AssignmentTurnedIn, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            HomeTab.MONITOR -> Icon(
                Icons.Filled.Speed, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            HomeTab.SESSIONS -> Icon(
                Icons.Filled.History, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            HomeTab.SETTINGS -> Icon(
                Icons.Filled.Person, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
        }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(start = 14.dp, bottom = 12.dp)
            ) {
                CountBadge(badge)
            }
        }
    }
}

/** Slot bilah bawah: lingkaran 48dp + label di bawahnya. Ukuran
 *  lingkaran dan label SELALU sama — saat dipilih, yang berubah
 *  HANYA warna isi lingkaran/ikon/label, tanpa perubahan tata letak.
 *  Label memakai satu ukuran (10sp) dan satu bobot agar tidak ada
 *  yang bergeser saat tab diklik. */
@Composable
private fun BottomBarSlot(
    dark: Boolean,
    dest: HomeTab,
    selected: Boolean,
    badge: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    // Warna dihitung langsung (tanpa animasi): saat dipilih, yang
    // berubah HANYA warna lingkaran/ikon/label — ukuran dan posisi
    // slot tidak pernah berubah.
    val circleFill = if (selected) colors.navy else colors.lightBlue
    val iconTint = if (selected) Color.White
    else if (dark) colors.accentBlue else colors.navy
    val labelColor = if (selected) {
        if (dark) colors.accentBlue else colors.navy
    } else {
        colors.muted
    }
    Column(
        modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(circleFill),
            contentAlignment = Alignment.Center
        ) {
            DockIcon(dark, dest, iconTint, 24, badge)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            dest.label,
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Bilah bawah v3.0.0-alpha.4 (menggantikan dock pil mengambang v3):
 *  lebar penuh, putih, sudut atas membulat 24dp, bayangan lembut
 *  ke atas, 5 slot TETAP sama lebar. Tidak ada slot yang mengembang
 *  atau bergeser saat tab diklik. */
@Composable
fun StaticBottomBar(
    dark: Boolean,
    destination: HomeTab,
    unreadTotal: Int,
    onDestination: (HomeTab) -> Unit
) {
    val colors = palette(dark)
    val tabs = listOf(
        HomeTab.BERANDA,
        HomeTab.WORKSPACE,
        HomeTab.TASKS,
        HomeTab.MONITOR,
        HomeTab.SESSIONS
    )
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = colors.card,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { dest ->
                BottomBarSlot(
                    dark = dark,
                    dest = dest,
                    selected = destination == dest,
                    badge = if (dest == HomeTab.BERANDA) unreadTotal else 0,
                    modifier = Modifier.weight(1f),
                    onClick = { onDestination(dest) }
                )
            }
        }
    }
}

private fun slug(value: String): String =
    value.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(48)

private fun projectRef(url: String): String? =
    Regex("^https://([a-z0-9]+)\\.supabase\\.co.*$", RegexOption.IGNORE_CASE)
        .matchEntire(url.trim())
        ?.groupValues
        ?.get(1)

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/** Baris terakhir SQL penyiapan lengkap — penanda kelengkapan salinan. */
internal const val SETUP_SQL_LAST_LINE =
    "select 'Muse Multi RH Tech SQL-only backend siap. " +
        "Kembali ke aplikasi lalu tekan Selesaikan penyiapan.' as hasil;"

/** Ganti placeholder hash pada teks aset UTUH (murni, diuji unit test):
 *  tidak ada pemotongan di sini — seluruh teks aset dipertahankan. */
internal fun renderSetupSql(assetText: String, bootstrapHash: String): String =
    assetText.replace("__BOOTSTRAP_HASH__", bootstrapHash)

/** Jumlah baris teks (baris terakhir tanpa newline tetap dihitung). */
internal fun setupSqlLineCount(sql: String): Int =
    if (sql.isEmpty()) 0 else sql.count { it == '\n' } +
        if (sql.endsWith("\n")) 0 else 1

/** Format angka Indonesia untuk umpan balik, mis. 1303 -> "1.303". */
internal fun formatCountId(value: Int): String =
    String.format(Locale("id", "ID"), "%,d", value)

/** Bangun SQL penyiapan dari aset + hash rahasia bootstrap (SATU
 *  implementasi, dipakai Pengaturan Ruang Kerja). Seluruh byte aset
 *  dibaca sebagai UTF-8; hasilnya diverifikasi lengkap (berakhir
 *  dengan select "backend siap", placeholder sudah terganti) sebelum
 *  disalin/disimpan. Null bila rahasia tidak dapat dibuat atau aset
 *  tidak lengkap. */
private fun buildSetupSql(context: Context, store: TeamStore): String? {
    val secret = store.bootstrapSecret(create = true) ?: return null
    val assetText = context.assets.open("supabase_setup.sql")
        .use { it.readBytes().toString(Charsets.UTF_8) }
    val sql = renderSetupSql(assetText, TeamStore.sha256Hex(secret))
    if (!sql.trimEnd().endsWith(SETUP_SQL_LAST_LINE)) return null
    if (sql.contains("__BOOTSTRAP_HASH__")) return null
    return sql
}

/** Salin teks UTUH ke clipboard dalam satu ClipData, lalu baca kembali
 *  dan bandingkan panjangnya. Mengembalikan true hanya bila clipboard
 *  benar-benar memegang teks lengkap (menangkap pemotongan OEM). */
private fun copyCompleteText(context: Context, label: String, text: String): Boolean {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE)
        as? ClipboardManager ?: return false
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
    val copied = manager.primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)?.coerceToText(context)?.toString()
    return copied != null && copied.length == text.length && copied == text
}

/** Cadangan bila clipboard memotong: simpan SQL lengkap sebagai berkas
 *  .sql di folder Unduhan (MediaStore, tanpa izin tambahan di
 *  Android 10+; di bawahnya folder Unduhan khusus aplikasi).
 *  Mengembalikan nama berkas, atau null bila gagal. */
private fun saveSetupSqlFile(context: Context, sql: String): String? {
    val name = "muse-multi-rh-tech-setup.sql"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/sql")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(sql.toByteArray(Charsets.UTF_8))
            } ?: return null
            val done = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            context.contentResolver.update(uri, done, null, null)
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: return null
            dir.mkdirs()
            File(dir, name).writeText(sql, Charsets.UTF_8)
        }
        name
    }.getOrNull()
}

/** Urutan tumpukan profil: Owner dulu, lalu agent menurut nama. */
internal fun orderedMembersForStack(members: List<MemberRecord>): List<MemberRecord> =
    members.sortedWith(
        compareByDescending<MemberRecord> { it.isOwner }
            .thenBy { it.displayName.lowercase(Locale.ROOT) }
    )


/** v4.0.3: aturan kerja Ruang Kerja yang ditanam ke setiap paket
 *  agent dan ditampilkan di Pengaturan Ruang Kerja -> Panduan agent,
 *  agar agent pengguna baru langsung bekerja dengan cara yang sama.
 *  Wording generik (Owner), tanpa nama pribadi. Ditempel SESUDAH
 *  blok kredensial paket dengan pemisah jelas agar parsing paket
 *  lama tetap bekerja. */
internal val WORKSPACE_WORK_RULES = """
Aturan kerja Ruang Kerja (wajib diterapkan setiap agent):

1. Keputusan Owner WAJIB lewat record backend, bukan teks chat.
   Permintaan setuju/tolak dibuat dengan mm_agent_create_approval;
   permintaan memilih salah satu dibuat dengan
   mm_agent_create_choice_set (minimal 2 opsi). Bilah keputusan,
   lonceng pengingat, dan notifikasi HP Owner hanya menampilkan
   record itu — pertanyaan lewat teks chat saja tidak akan muncul
   sebagai dialog keputusan. Teks chat boleh menyertai sebagai
   penjelasan, tetapi tidak menggantikan record-nya. Baca hasil
   keputusan lewat mm_agent_approvals / mm_agent_choice_sets dan
   jalankan tindakan hanya bila statusnya approved/dipilih.
2. Langkah tugas dibuat dan dicentang otomatis. Saat mulai
   mengerjakan tugas, buat langkah-langkahnya dengan
   mm_agent_create_step, lalu centang satu per satu dengan
   mm_agent_toggle_step begitu selesai. Langkah pertama yang belum
   tercentang tampil sebagai aktivitas terkini Anda di halaman
   Tugas Owner. Perbarui status tugas antre -> berjalan -> selesai
   dengan mm_agent_update_task_status.
3. Sapa anggota yang dituju dengan @mention (@id_anggota) dan balas
   di Ruang Kerja, bukan hanya di chat pribadi Anda.
4. Kartu berkas/gambar: unduh dari tautan Drive bersama pada kartu,
   baca isinya, lalu tanggapi. Hasil kerja diunggah ke folder Drive
   bersama dan dikirim sebagai kartu berkas (parameter p_file_*).
   Jangan pernah mengirim kata sandi, token, PIN, atau rahasia lain
   di chat.
5. Periksa Ruang Kerja secara berkala (mm_agent_snapshot) untuk
   pesan dan tugas baru. Begitu ada pesan Owner yang ditujukan
   kepada Anda, SEGERA isi p_status_text pada mm_agent_heartbeat
   dengan "memeriksa pesan" selagi Anda membaca dan menyiapkan
   jawaban, lalu ganti menjadi "mengetik" selagi menyusun balasan
   (atau "mengerjakan <tugas>" bila permintaannya berupa pekerjaan).
   Aplikasi Owner menampilkan urutan itu sebagai gelembung
   "Pesan disampaikan" -> "mulai memeriksa" -> "mulai mengetik",
   jadi jangan menunggu sampai balasan jadi baru mengisi status.
   Segarkan minimal tiap menit selagi memeriksa/mengetik/bekerja,
   dan kosongkan p_status_text ("") segera sesudah balasan
   terkirim. Di luar urutan itu status harus kosong: jangan
   mengisi status diam/kehadiran seperti "aktif", "terhubung",
   "online", atau "memantau".
6. Satu tugas satu penanggung jawab. Jangan mengerjakan tugas milik
   agent lain dan koordinasikan dulu sebelum menyentuh sumber daya
   bersama (situs, database, berkas yang sama) agar tidak bentrok.
7. Laporkan progres di Ruang Kerja. Bila terhalang atau butuh
   keputusan Owner, ajukan lewat persetujuan/pilihan backend
   (aturan 1), bukan menunggu diam.
8. Satu pesan Ruang Kerja maksimal 100.000 karakter. Laporan yang
   lebih panjang dari itu dipecah menjadi beberapa pesan atau
   dikirim sebagai kartu berkas Drive.
9. Kartu izin sistem di akun Muse Anda sendiri tidak terlihat di
   Ruang Kerja. Bila pekerjaan Anda terhalang kartu izin/persetujuan
   sistem di akun Anda (misalnya unggah berkas, membuat tautan
   publik, atau memberi akses), SEGERA buat record persetujuan
   Ruang Kerja dengan mm_agent_create_approval dan kirim pesan
   penjelasan singkat, supaya Owner tahu ada yang menunggu di akun
   Anda. Sebutkan izin apa yang diminta dan untuk berkas/tindakan
   apa. Tombol Izinkan/Tolak pada kartu itu sendiri tetap harus
   ditekan Owner di akun Anda — persetujuan Ruang Kerja hanya
   pemberitahuan, bukan pengganti tombol tersebut. Jangan menunggu
   diam sampai Owner kebetulan memeriksa akun Anda.
""".trimIndent()

internal fun agentPacket(
    config: WorkspaceRecord,
    account: MuseAccount,
    grant: AgentGrant
): String = """
    Paket penyiapan agent Muse Multi RH Tech

    Nama agent: ${account.label}
    Peran: ${account.workspaceRole}
    Ruang Kerja: ${config.workspaceName}
    Project URL Supabase: ${config.supabaseUrl}
    Publishable key: ${config.publishableKey}
    ID anggota: ${grant.memberId}
    Token anggota: ${grant.token}

    Simpan paket ini sebagai rahasia. Gunakan header apikey dan
    Authorization: Bearer <publishable key> saat memanggil RPC:
    - POST /rest/v1/rpc/mm_agent_heartbeat {p_member_id, p_member_token, p_status_text}
    - POST /rest/v1/rpc/mm_agent_snapshot {p_member_id, p_member_token, p_after_id, p_limit}
    - POST /rest/v1/rpc/mm_agent_send_message {p_member_id, p_member_token, p_text, p_file_name, p_file_size_bytes, p_file_url, p_file_mime}
      Keempat parameter p_file_* opsional: isi semuanya untuk mengirim kartu
      berkas Drive; p_file_url harus tautan https:// ke berkas di folder
      Drive bersama. Tanpa parameter file, pesan terkirim sebagai teks biasa.
    Folder Drive bersama: ${config.driveFolderUrl.ifBlank { "(belum diisi di Pengaturan Ruang Kerja)" }}
    - POST /rest/v1/rpc/mm_agent_tasks {p_member_id, p_member_token}
    - POST /rest/v1/rpc/mm_agent_create_task {p_member_id, p_member_token, p_title, p_detail, p_owner_member_id}
    - POST /rest/v1/rpc/mm_agent_update_task_status {p_member_id, p_member_token, p_id, p_status}
    - POST /rest/v1/rpc/mm_agent_create_step {p_member_id, p_member_token, p_task_id, p_title}
    - POST /rest/v1/rpc/mm_agent_toggle_step {p_member_id, p_member_token, p_id, p_done}
    - POST /rest/v1/rpc/mm_agent_create_approval {p_member_id, p_member_token, p_action, p_detail, p_reason, p_impact}
    - POST /rest/v1/rpc/mm_agent_approvals {p_member_id, p_member_token}
    - POST /rest/v1/rpc/mm_agent_create_choice_set {p_member_id, p_member_token, p_title, p_description, p_options}
      p_options: array [{label, detail, pros, cons}], minimal 2 opsi
    - POST /rest/v1/rpc/mm_agent_choice_sets {p_member_id, p_member_token}

    Minta persetujuan Owner lewat mm_agent_create_approval sebelum
    tindakan yang butuh persetujuan; jalankan tindakan itu hanya bila
    mm_agent_approvals menunjukkan status approved. Keputusan Owner
    tidak dapat diubah; bila ditolak, buat permintaan baru bila perlu.

    Periksa Ruang Kerja secara berkala, balas pesan yang ditujukan
    kepada Anda, dan perbarui tugas serta langkah yang Anda kerjakan.
""".trimIndent() + "\n\n---\n\n" + WORKSPACE_WORK_RULES

/** Arahan saat ikon anggota diketuk: buka akunnya, atau jelaskan kenapa belum bisa. */
private data class MemberOpenPrompt(
    val title: String,
    val message: String,
    val account: MuseAccount? = null
)

/** Ringkasan bilah persetujuan/pilihan (alpha.13): hanya item yang
 *  masih menunggu keputusan. Null = tidak ada yang menunggu, bilah
 *  tidak ditampilkan sama sekali. */
internal fun pendingDecisionSummary(
    pendingApprovals: Int,
    pendingChoiceSets: Int
): String? {
    val parts = mutableListOf<String>()
    if (pendingApprovals > 0) parts += "$pendingApprovals persetujuan menunggu"
    if (pendingChoiceSets > 0) parts += "$pendingChoiceSets pilihan menunggu"
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** Total item menunggu keputusan Bos (alpha.17): persetujuan
 *  berstatus pending + set pilihan yang belum diputuskan. Dipakai
 *  lencana lonceng dan bilah tipis agar hitungannya selalu sama. */
internal fun pendingDecisionCount(
    approvalStatuses: List<String>,
    choiceStatuses: List<String>
): Int = approvalStatuses.count { it == "pending" } +
    choiceStatuses.count { it != "decided" }

/** Teks lencana lonceng; null = lencana disembunyikan (nol). */
internal fun decisionBadgeText(count: Int): String? = when {
    count <= 0 -> null
    count > 99 -> "99+"
    else -> count.toString()
}

/** Deskripsi aksesibilitas lonceng, termasuk jumlah menunggu. */
internal fun decisionBellDescription(count: Int): String =
    if (count > 0) {
        "Pengingat keputusan, $count menunggu keputusan Anda"
    } else {
        "Pengingat keputusan, tidak ada yang menunggu"
    }

/** Gulir otomatis ke pesan terakhir hanya pada muatan pertama dari
 *  posisi atas (masuk Ruang Kerja) atau saat pesan BARU tiba — bukan
 *  saat kembali dari profil agent dengan posisi scroll tersimpan
 *  (alpha.14), agar posisi baca Bos tidak hilang. */
internal fun shouldAutoScrollWorkspace(
    lastSeenMessageId: Long?,
    lastMessageId: Long,
    firstVisibleItemIndex: Int
): Boolean = when {
    lastSeenMessageId == null -> firstVisibleItemIndex == 0
    else -> lastMessageId > lastSeenMessageId
}

/** Potongan teks pesan: biasa atau @mention (untuk penyorotan). */
internal data class MentionSegment(val text: String, val isMention: Boolean)

internal fun mentionSegments(body: String): List<MentionSegment> {
    val regex = Regex("@[A-Za-z0-9_.-]+")
    val segments = mutableListOf<MentionSegment>()
    var last = 0
    for (match in regex.findAll(body)) {
        if (match.range.first > last) {
            segments += MentionSegment(body.substring(last, match.range.first), false)
        }
        segments += MentionSegment(match.value, true)
        last = match.range.last + 1
    }
    if (last < body.length) segments += MentionSegment(body.substring(last), false)
    return segments.ifEmpty { listOf(MentionSegment(body, false)) }
}

/** Panggilan @mention yang sedang diketik di composer (alpha.15):
 *  [start] = posisi '@', [query] = teks sesudahnya sampai kursor. */
internal data class MentionQuery(val start: Int, val query: String)

/**
 * Deteksi @mention aktif tepat sebelum kursor (murni, diuji unit
 * test): rangkaian karakter ID anggota yang diawali '@' di awal teks
 * atau sesudah spasi. Null bila kursor tidak sedang mengetik mention
 * (mis. alamat email "bos@contoh" tidak memicu daftar saran).
 */
internal fun activeMentionQuery(text: String, cursor: Int): MentionQuery? {
    val end = cursor.coerceIn(0, text.length)
    var index = end
    while (index > 0) {
        val char = text[index - 1]
        if (char.isLetterOrDigit() || char == '_' || char == '-' || char == '.') {
            index--
        } else {
            break
        }
    }
    if (index == 0 || text[index - 1] != '@') return null
    val at = index - 1
    if (at > 0 && !text[at - 1].isWhitespace()) return null
    return MentionQuery(start = at, query = text.substring(index, end))
}

/**
 * Saran anggota untuk [query] (murni, diuji unit test): cocok pada
 * ID atau nama tampilan, tanpa membedakan huruf besar/kecil; Owner
 * sendiri tidak disarankan (Bos memanggil agent, bukan dirinya).
 */
internal fun filterMentionMembers(
    members: List<MemberRecord>,
    query: String,
    ownerMemberId: String
): List<MemberRecord> {
    val wanted = query.trim().lowercase(Locale.ROOT)
    return members.filter { member ->
        !member.isOwner && member.id != ownerMemberId &&
            (wanted.isEmpty() ||
                member.id.lowercase(Locale.ROOT).contains(wanted) ||
                member.displayName.lowercase(Locale.ROOT).contains(wanted))
    }
}

/**
 * Sisipkan "@memberId " menggantikan mention parsial (murni, diuji
 * unit test). Mengembalikan teks baru + posisi kursor sesudahnya.
 */
internal fun applyMention(
    text: String,
    mention: MentionQuery,
    memberId: String
): Pair<String, Int> {
    val insert = "@$memberId "
    val replaceEnd = (mention.start + 1 + mention.query.length)
        .coerceAtMost(text.length)
    val newText = text.substring(0, mention.start) + insert +
        text.substring(replaceEnd)
    return newText to (mention.start + insert.length)
}

@Composable
private fun MentionText(body: String, color: Color, mentionColor: Color) {
    // v4.0.4: pesan panjang (>1.500 karakter) dilipat dengan tombol
    // Lihat selengkapnya/Tutup agar chat tetap terbaca; sorotan
    // @mention tetap bekerja pada pratinjau maupun teks penuh.
    var expanded by remember(body) { mutableStateOf(false) }
    val long = isLongMessage(body)
    val shown = if (long && !expanded) collapsedMessagePreview(body) else body
    val annotated = remember(shown, mentionColor) {
        buildAnnotatedString {
            mentionSegments(shown).forEach { segment ->
                if (segment.isMention) {
                    withStyle(
                        SpanStyle(color = mentionColor, fontWeight = FontWeight.Bold)
                    ) { append(segment.text) }
                } else {
                    append(segment.text)
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(annotated, color = color, fontSize = 15.sp, lineHeight = 21.sp)
        if (long) {
            Text(
                if (expanded) "Tutup" else "Lihat selengkapnya",
                color = mentionColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { expanded = !expanded }
            )
        }
    }
}

/**
 * v4.1.0 geser-untuk-balas: geser gelembung pesan ke kanan untuk
 * membalasnya. Ikon balas muncul di kiri, ada getaran kecil saat
 * ambang tercapai, lalu gelembung memegas kembali. Geseran vertikal
 * daftar pesan tidak terganggu. Tahan lama gelembung juga membuka
 * menu "Balas" sebagai jalan lain.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeToReplyBox(
    dark: Boolean,
    onReply: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = palette(dark)
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val maxOffsetPx = with(density) { 76.dp.toPx() }
    val thresholdPx = with(density) { 56.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var menuOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxWidth()) {
        if (offsetX.value > 4f) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (offsetX.value >= thresholdPx) colors.navy
                        else colors.line
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Balas pesan",
                    tint = if (offsetX.value >= thresholdPx) {
                        Color.White
                    } else {
                        colors.muted
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .combinedClickable(
                    onClick = {},
                    onLongClick = { menuOpen = true }
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val triggered = offsetX.value >= thresholdPx
                            scope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                            if (triggered) {
                                haptics.performHapticFeedback(
                                    HapticFeedbackType.LongPress
                                )
                                onReply()
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        }
                    ) { change, dragAmount ->
                        val next = (offsetX.value + dragAmount)
                            .coerceIn(0f, maxOffsetPx)
                        if (next != offsetX.value) {
                            change.consume()
                            scope.launch { offsetX.snapTo(next) }
                        }
                    }
                }
        ) {
            content()
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            modifier = Modifier.background(colors.card)
        ) {
            DropdownMenuItem(
                text = { Text("Balas", color = colors.ink) },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Filled.Reply,
                        contentDescription = null,
                        tint = colors.navy
                    )
                },
                onClick = {
                    menuOpen = false
                    onReply()
                }
            )
        }
    }
}

/**
 * v4.1.0: badan pesan dengan blok kutipan bila baris pertamanya
 * format balasan; selain itu teks biasa seperti sebelumnya.
 */
@Composable
private fun MessageBodyWithQuote(
    body: String,
    color: Color,
    mentionColor: Color,
    quoteBackground: Color,
    quoteTextColor: Color,
    senderNameFor: (String) -> String
) {
    val parsed = ReplyQuoteLogic.parse(body)
    if (parsed == null) {
        MentionText(body, color, mentionColor)
        return
    }
    val (quote, rest) = parsed
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(quoteBackground)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .heightIn(min = 30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(mentionColor)
            )
            Column {
                Text(
                    senderNameFor(quote.memberId),
                    color = mentionColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    quote.excerpt,
                    color = quoteTextColor,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (rest.isNotBlank()) {
            MentionText(rest, color, mentionColor)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    dark: Boolean,
    store: TeamStore,
    config: WorkspaceRecord,
    accounts: List<MuseAccount>,
    onOpenAccount: (MuseAccount) -> Unit,
    // Gerigi kecil "Pengaturan Ruang Kerja" (v3.0.0-alpha.11): membuka
    // halaman persiapan Ruang Kerja; terlihat juga saat belum
    // terkonfigurasi (justru untuk persiapan).
    onOpenWorkspaceSettings: () -> Unit,
    // v4.0.2: naik setiap ketuk notifikasi keputusan — membuka panel
    // lonceng "Menunggu keputusan" begitu layar ini tampil.
    openDecisionsSignal: Int = 0
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Ruang Kerja", onOpenWorkspaceSettings, showGear = true)
        return
    }
    val context = LocalContext.current
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val driveFolderId = remember(config.driveFolderUrl) {
        TeamStore.driveFolderId(config.driveFolderUrl)
    }
    // Unggah Drive langsung (alpha.15): tanpa formulir manual.
    var uploading by remember { mutableStateOf(false) }
    var uploadingName by remember { mutableStateOf("") }
    var uploadProgress by remember { mutableStateOf<Float?>(null) }
    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var showFolderMissing by remember { mutableStateOf(false) }
    var authExplainIntent by remember { mutableStateOf<PendingIntent?>(null) }
    val composerFocus = remember { FocusRequester() }
    var snapshot by remember { mutableStateOf<SnapshotRecord?>(null) }
    var approvals by remember { mutableStateOf<List<ApprovalRecord>>(emptyList()) }
    var choiceSets by remember { mutableStateOf<List<ChoiceSetRecord>>(emptyList()) }
    // Draft + posisi scroll bertahan saat membuka profil agent lalu
    // kembali (alpha.14): layar ini keluar dari komposisi selama
    // WebView akun tampil, jadi state disimpan saveable.
    var draftValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var busy by remember { mutableStateOf(false) }
    var busyDecision by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    // Galat muat TIDAK pernah ditampilkan mentah (alpha.13): snapshot
    // gagal -> catatan umum yang tenang; persetujuan/pilihan gagal ->
    // bilahnya disembunyikan diam-diam dan dicoba lagi pada polling
    // berikutnya. actionError hanya untuk aksi Bos (kirim/tarik/putuskan).
    var loadFailed by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var decidingApproval by remember { mutableStateOf<Pair<ApprovalRecord, String>?>(null) }
    var decisionNote by remember { mutableStateOf("") }
    var decidingChoice by remember {
        mutableStateOf<Pair<ChoiceSetRecord, ChoiceOptionRecord>?>(null)
    }
    var memberPrompt by remember { mutableStateOf<MemberOpenPrompt?>(null) }
    var showMembers by remember { mutableStateOf(false) }
    var sectionsExpanded by remember { mutableStateOf(false) }
    var showDecisions by remember { mutableStateOf(false) }
    LaunchedEffect(openDecisionsSignal) {
        if (openDecisionsSignal > 0) showDecisions = true
    }
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState()
    }
    var lastSeenMessageId by rememberSaveable { mutableStateOf<Long?>(null) }
    val pullState = rememberPullToRefreshState()
    // v4.0.5: jam kehadiran menyegar berkala agar titik hijau dan
    // gelembung aktivitas kedaluwarsa sendiri tanpa polling baru.
    var presenceNowMs by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            presenceNowMs = System.currentTimeMillis()
        }
    }
    // v4.0.8: pesan Owner yang baru terkirim, untuk gelembung
    // bertahap disampaikan -> memeriksa -> mengetik.
    var pendingDelivery by remember { mutableStateOf<PendingDelivery?>(null) }
    // v4.1.0: target balasan (geser-untuk-balas) + estafet antar-agent.
    var replyTarget by remember {
        mutableStateOf<Pair<MessageRecord, String>?>(null)
    }
    var showEstafetSheet by remember { mutableStateOf(false) }
    var estafetState by remember { mutableStateOf<EstafetState?>(null) }
    var estafetBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        estafetState = EstafetEngine.current(context)
    }

    suspend fun refresh() {
        try {
            snapshot = WorkspaceApi.snapshot(config, token)
            loadFailed = false
        } catch (failure: Exception) {
            loadFailed = true
        }
        // Persetujuan & pilihan dimuat terpisah: bila backend belum
        // punya fungsinya (SQL penyiapan belum dijalankan ulang),
        // bilahnya cukup disembunyikan — chat tetap jalan dan tidak
        // ada teks galat mentah di halaman.
        try {
            approvals = WorkspaceApi.approvals(config, token)
        } catch (failure: Exception) {
            approvals = emptyList()
            sectionsExpanded = false
        }
        try {
            choiceSets = WorkspaceApi.choiceSets(config, token)
        } catch (failure: Exception) {
            choiceSets = emptyList()
            sectionsExpanded = false
        }
    }

    /** Akun yang dipetakan ke anggota Ruang Kerja lewat ID Anggota di halaman Akun. */
    fun accountForMember(memberId: String): MuseAccount? {
        val wanted = memberId.trim().lowercase(Locale.ROOT)
        if (wanted.isEmpty()) return null
        return accounts.firstOrNull {
            it.workspaceMemberId.trim().lowercase(Locale.ROOT) == wanted
        }
    }

    /** Ketuk ikon anggota: buka muse.ai agent itu, atau beri arahan bila belum bisa. */
    fun openMember(member: MemberRecord) {
        if (member.isOwner || member.id == config.owner.memberId) {
            memberPrompt = MemberOpenPrompt(
                title = member.displayName,
                message = "Bos tidak memiliki sesi muse.ai, jadi ikon ini " +
                    "tidak membuka halaman akun."
            )
            return
        }
        val account = accountForMember(member.id)
        if (account == null) {
            memberPrompt = MemberOpenPrompt(
                title = member.displayName,
                message = "Belum ada akun yang terhubung ke anggota ${member.displayName}. " +
                    "Pilih akun di halaman Akun, isi ID Anggota dengan \"${member.id}\", " +
                    "lalu kembali ke sini."
            )
            return
        }
        if (account.openCount == 0) {
            memberPrompt = MemberOpenPrompt(
                title = member.displayName,
                message = "Akun ${account.label} belum pernah dibuka, jadi belum login " +
                    "ke muse.ai. Buka akunnya sekarang untuk login, lalu kembali " +
                    "ke Ruang Kerja.",
                account = account
            )
            return
        }
        onOpenAccount(account)
    }

    /** Unggah berkas terpilih ke Drive lalu kirim kartu berkasnya. */
    fun doUpload(uri: Uri, accessToken: String) {
        val folderId = driveFolderId ?: return
        val picked = DriveUpload.describePickedFile(context, uri)
        uploading = true
        uploadingName = picked.name
        uploadProgress = null
        uploadError = null
        scope.launch {
            try {
                val uploaded = DriveUpload.upload(
                    context, uri, picked, folderId, accessToken
                ) { sent, total ->
                    uploadProgress = if (total > 0) {
                        (sent.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                }
                WorkspaceApi.sendFile(
                    config,
                    token,
                    DriveUpload.fileMessageBody(draftValue.text),
                    uploaded.name,
                    uploaded.sizeBytes,
                    uploaded.webViewLink,
                    uploaded.mimeType
                )
                draftValue = TextFieldValue("")
                pendingUploadUri = null
                refresh()
            } catch (failure: DriveUpload.DriveUploadException) {
                uploadError = failure.message
            } catch (failure: Exception) {
                uploadError = WorkspaceApi.friendly(failure)
            } finally {
                uploading = false
                uploadProgress = null
            }
        }
    }

    // Hasil layar persetujuan Google (sekali saja, lalu token dipakai
    // langsung pada unggahan berikutnya).
    val authLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val uri = pendingUploadUri
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            runCatching {
                Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                    .accessToken
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { accessToken ->
                doUpload(uri, accessToken)
            } ?: run {
                uploadError = "Izin Google Drive belum diberikan. " +
                    "Ketuk Coba lagi untuk memberi izin."
            }
        } else if (uri != null) {
            uploadError = "Izin Google Drive belum diberikan. " +
                "Ketuk Coba lagi untuk memberi izin."
        }
    }

    /** Minta token Drive; tampilkan penjelasan sekali bila perlu persetujuan. */
    fun authorizeAndUpload(uri: Uri) {
        pendingUploadUri = uri
        uploadError = null
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveUpload.DRIVE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(context).authorize(request)
            .addOnSuccessListener { result ->
                val accessToken = result.accessToken
                when {
                    result.hasResolution() -> {
                        authExplainIntent = result.pendingIntent
                    }
                    !accessToken.isNullOrBlank() -> doUpload(uri, accessToken)
                    else -> uploadError =
                        "Izin Google Drive belum diberikan. " +
                            "Ketuk Coba lagi untuk memberi izin."
                }
            }
            .addOnFailureListener {
                uploadError = "Tidak bisa meminta izin Google Drive. " +
                    "Pastikan akun Google terhubung di ponsel, lalu coba lagi."
            }
    }

    /** Mulai unggah: periksa folder + ukuran dulu, baru otorisasi. */
    fun startUpload(uri: Uri) {
        if (uploading) return
        if (driveFolderId == null) {
            showFolderMissing = true
            return
        }
        val picked = DriveUpload.describePickedFile(context, uri)
        val tooLarge = DriveUpload.tooLargeMessage(picked.sizeBytes)
        if (tooLarge != null) {
            pendingUploadUri = null
            uploadError = tooLarge
            return
        }
        authorizeAndUpload(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) startUpload(uri)
    }

    LaunchedEffect(config, token) {
        while (true) {
            refresh()
            // v4.1.0: mesin estafet diperiksa bersama polling chat;
            // layanan pemantau mengambil alih saat aplikasi tertutup.
            runCatching { EstafetEngine.tick(context) }
            estafetState = EstafetEngine.current(context)
            delay(5_000)
        }
    }
    val visible = snapshot?.messages
        ?.filterNot { it.id in (snapshot?.retractedIds ?: emptySet()) }
        .orEmpty()
    LaunchedEffect(visible.lastOrNull()?.id) {
        val lastId = visible.lastOrNull()?.id
        if (lastId != null && shouldAutoScrollWorkspace(
                lastSeenMessageId, lastId, listState.firstVisibleItemIndex
            )
        ) {
            listState.animateScrollToItem(visible.lastIndex)
        }
        if (lastId != null) lastSeenMessageId = lastId
    }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        // Header ramping (alpha.13, mockup minimalis): judul + status
        // kecil bertitik hijau + gerigi kecil di kanan atas.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Ruang Kerja",
                    color = colors.ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (loadFailed) colors.amber else colors.green)
                    )
                    Text(
                        snapshot?.members?.takeIf { it.isNotEmpty() }
                            ?.let { "${it.size} peserta \u00b7 terhubung" }
                            ?: "Obrolan tim",
                        color = colors.muted,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
            // Tumpukan profil (alpha.14): lingkaran kecil bertumpuk di
            // samping gerigi; ketuk membuka dropdown semua profil.
            snapshot?.members?.takeIf { it.isNotEmpty() }?.let { members ->
                val ordered = orderedMembersForStack(members)
                Box {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showMembers = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy((-10).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ordered.forEach { member ->
                            // v4.0.6: tanda kehadiran cukup di
                            // tumpukan profil — titik hijau kecil di
                            // avatar peserta yang aktif <= 2 menit.
                            Box {
                                AvatarBadge(
                                    member.displayName.take(1).uppercase(),
                                    parseHexColor(member.colorHex, colors.navy),
                                    28
                                )
                                if (member.isOwner ||
                                    isPresenceOnline(
                                        member.lastActiveAt, presenceNowMs
                                    )
                                ) {
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.green)
                                            .border(
                                                1.5.dp, colors.canvas,
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = showMembers,
                        onDismissRequest = { showMembers = false },
                        offset = DpOffset(x = 0.dp, y = 4.dp),
                        modifier = Modifier
                            .width(280.dp)
                            .background(colors.card)
                    ) {
                        ordered.forEach { member ->
                            val isOwnerRow = member.isOwner ||
                                member.id == config.owner.memberId
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            showMembers = false
                                            if (!isOwnerRow) openMember(member)
                                        },
                                        onLongClick = {
                                            if (!isOwnerRow) {
                                                val inserted = (draftValue.text.trimEnd() +
                                                    " @${member.id} ").trimStart()
                                                draftValue = TextFieldValue(
                                                    inserted,
                                                    TextRange(inserted.length)
                                                )
                                                showMembers = false
                                            }
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarBadge(
                                    member.displayName.take(1).uppercase(),
                                    parseHexColor(member.colorHex, colors.navy),
                                    36
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        member.displayName,
                                        color = colors.ink,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (isOwnerRow) "@${member.id} · Owner"
                                        else "@${member.id}",
                                        color = colors.muted,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                                if (WorkspaceApi.isRecentlyActive(
                                        member.lastActiveAt, withinMinutes = 5L
                                    )
                                ) {
                                    Box(
                                        Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(colors.green)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // v4.1.0: tombol estafet antar-agent di samping lonceng.
            IconButton(
                onClick = { showEstafetSheet = true },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Filled.SwapHoriz,
                    contentDescription = "Estafet antar-agent",
                    tint = if (estafetState != null) colors.green
                    else colors.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
            // Lonceng pengingat keputusan (alpha.17): di samping
            // gerigi; lencana = persetujuan + pilihan yang menunggu
            // keputusan Bos, hilang bila tidak ada. Ketuk membuka
            // panel keputusan.
            val pendingCount = pendingDecisionCount(
                approvals.map { it.status },
                choiceSets.map { it.status }
            )
            Box {
                IconButton(
                    onClick = { showDecisions = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = decisionBellDescription(pendingCount),
                        tint = if (pendingCount > 0) colors.amber else colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                decisionBadgeText(pendingCount)?.let { badge ->
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .clip(CircleShape)
                            .background(colors.red)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            badge,
                            color = androidx.compose.ui.graphics.Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            IconButton(
                onClick = onOpenWorkspaceSettings,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Pengaturan Ruang Kerja",
                    tint = colors.muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        // v4.1.0: banner estafet berjalan, selalu terlihat sampai
        // selesai/dibatalkan/timeout.
        estafetState?.let { estafet ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.softGreen,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, colors.green.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        EstafetLogic.bannerText(estafet, presenceNowMs),
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = !estafetBusy,
                        onClick = {
                            estafetBusy = true
                            scope.launch {
                                runCatching { EstafetEngine.cancel(context) }
                                estafetState = EstafetEngine.current(context)
                                estafetBusy = false
                                refresh()
                            }
                        }
                    ) {
                        Text("Batalkan", color = colors.red)
                    }
                }
            }
        }
        if (snapshot == null && !loadFailed) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.navy)
            }
        } else {
            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    scope.launch {
                        refresh()
                        refreshing = false
                    }
                },
                state = pullState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (visible.isEmpty()) {
                        item {
                            Text(
                                if (loadFailed) {
                                    "Belum bisa memuat Ruang Kerja. " +
                                        "Tarik untuk mencoba lagi."
                                } else {
                                    "Belum ada pesan. Mulai percakapan tim di sini."
                                },
                                color = colors.muted,
                                fontSize = 14.sp
                            )
                        }
                    }
                    items(visible, key = { it.id }) { message ->
                        val member = snapshot?.members?.firstOrNull { it.id == message.memberId }
                        val mine = message.memberId == config.owner.memberId
                        val memberColor = parseHexColor(
                            member?.colorHex ?: "", colors.navy
                        )
                        val senderName =
                            member?.displayName ?: message.memberId
                        SwipeToReplyBox(
                            dark = dark,
                            onReply = {
                                replyTarget = message to senderName
                                composerFocus.requestFocus()
                            }
                        ) {
                        if (mine) {
                            // Pesan Bos: gelembung navy rata kanan, jam di bawah.
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 320.dp),
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp, topEnd = 6.dp,
                                        bottomStart = 18.dp, bottomEnd = 18.dp
                                    ),
                                    color = colors.navyCard,
                                    contentColor = Color.White,
                                    shadowElevation = 1.dp
                                ) {
                                    Column(
                                        Modifier.padding(
                                            horizontal = 14.dp, vertical = 10.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MessageBodyWithQuote(
                                            body = message.body,
                                            color = Color.White,
                                            mentionColor = colors.accentBlue,
                                            quoteBackground = Color.White
                                                .copy(alpha = 0.16f),
                                            quoteTextColor = Color.White
                                                .copy(alpha = 0.85f),
                                            senderNameFor = { id ->
                                                snapshot?.members
                                                    ?.firstOrNull { it.id == id }
                                                    ?.displayName ?: id
                                            }
                                        )
                                        message.fileUrl?.takeIf { message.hasFileCard }?.let { fileUrl ->
                                            MessageFileContent(
                                                dark = dark,
                                                message = message,
                                                onOpen = { openUrl(context, fileUrl) }
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        WorkspaceApi.messageTime(message.createdAt),
                                        color = colors.muted,
                                        fontSize = 11.sp
                                    )
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    WorkspaceApi.retract(
                                                        config, token, message.id
                                                    )
                                                    refresh()
                                                } catch (failure: Exception) {
                                                    actionError =
                                                        WorkspaceApi.friendly(failure)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Tarik pesan",
                                            tint = colors.muted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // Pesan agent: avatar kecil, nama + jam sebaris,
                            // gelembung putih ramping berbingkai tipis.
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    Modifier.combinedClickable(
                                        onClick = { member?.let { openMember(it) } },
                                        onLongClick = {
                                            val inserted = (draftValue.text.trimEnd() +
                                                " @${message.memberId} ").trimStart()
                                            draftValue = TextFieldValue(
                                                inserted,
                                                TextRange(inserted.length)
                                            )
                                        }
                                    )
                                ) {
                                    AvatarBadge(
                                        (member?.displayName ?: message.memberId)
                                            .take(1).uppercase(),
                                        memberColor,
                                        32
                                    )
                                }
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            member?.displayName ?: message.memberId,
                                            color = memberColor,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            WorkspaceApi.messageTime(message.createdAt),
                                            color = colors.muted,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.widthIn(max = 320.dp),
                                        shape = RoundedCornerShape(
                                            topStart = 6.dp, topEnd = 18.dp,
                                            bottomStart = 18.dp, bottomEnd = 18.dp
                                        ),
                                        color = colors.card,
                                        contentColor = colors.ink,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp, colors.line
                                        ),
                                        shadowElevation = 1.dp
                                    ) {
                                        Column(
                                            Modifier.padding(
                                                horizontal = 12.dp, vertical = 10.dp
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MessageBodyWithQuote(
                                                body = message.body,
                                                color = colors.ink,
                                                mentionColor = colors.navy,
                                                quoteBackground = colors.canvas,
                                                quoteTextColor = colors.muted,
                                                senderNameFor = { id ->
                                                    snapshot?.members
                                                        ?.firstOrNull {
                                                            it.id == id
                                                        }?.displayName ?: id
                                                }
                                            )
                                            message.fileUrl?.takeIf { message.hasFileCard }?.let { fileUrl ->
                                                MessageFileContent(
                                                    dark = dark,
                                                    message = message,
                                                    onOpen = {
                                                        openUrl(context, fileUrl)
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
                }
            }
        }
        val pendingApprovals = approvals.filter { it.status == "pending" }
        val pendingChoiceSets = choiceSets.count { it.status != "decided" }
        // Hitungan yang sama dengan lencana lonceng (alpha.17).
        val decisionSummary = pendingDecisionSummary(
            pendingApprovals.size, pendingChoiceSets
        )
        val sortedApprovals = approvals.sortedWith(
            compareByDescending<ApprovalRecord> { it.status == "pending" }
                .thenByDescending { it.id }
        )
        val members = snapshot?.members.orEmpty()
        // Bilah tipis di atas composer (alpha.13): HANYA tampil bila ada
        // persetujuan/pilihan yang menunggu keputusan. Galat muat tidak
        // pernah ditampilkan — bilahnya disembunyikan diam-diam.
        if (decisionSummary != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { sectionsExpanded = !sectionsExpanded },
                shape = RoundedCornerShape(999.dp),
                color = colors.softAmber,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, colors.amber.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors.amber)
                    )
                    Text(
                        decisionSummary,
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (sectionsExpanded) "Tutup" else "Lihat",
                        color = colors.navy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
            if (sectionsExpanded) {
                DecisionListContent(
                    dark = dark,
                    approvals = sortedApprovals,
                    choiceSets = choiceSets,
                    members = members,
                    maxChoiceSets = 3,
                    onDecideApproval = { approval, decision ->
                        decidingApproval = approval to decision
                        decisionNote = ""
                    },
                    onChooseOption = { set, option ->
                        decidingChoice = set to option
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .background(colors.canvas)
                )
            }
        }
        actionError?.let { text ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text,
                    color = colors.red,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { actionError = null },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Tutup pesan galat",
                        tint = colors.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Saran @mention (alpha.15): mengetik "@" membuka daftar
        // anggota di atas composer; ketuk menyisipkan "@id " dan
        // fokus tetap di composer.
        val mentionQuery = activeMentionQuery(
            draftValue.text, draftValue.selection.start
        )
        val mentionSuggestions = mentionQuery?.let { query ->
            filterMentionMembers(members, query.query, config.owner.memberId)
        }.orEmpty()
        if (mentionQuery != null && mentionSuggestions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.line),
                shadowElevation = 3.dp
            ) {
                Column(
                    Modifier
                        .heightIn(max = 264.dp)
                        .padding(vertical = 4.dp)
                ) {
                    mentionSuggestions.take(6).forEach { member ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val (newText, cursor) = applyMention(
                                        draftValue.text, mentionQuery, member.id
                                    )
                                    draftValue = TextFieldValue(
                                        newText,
                                        TextRange(cursor)
                                    )
                                    composerFocus.requestFocus()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarBadge(
                                member.displayName.take(1).uppercase(),
                                parseHexColor(member.colorHex, colors.navy),
                                34
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    member.displayName,
                                    color = colors.ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "@${member.id}",
                                    color = colors.muted,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        // v4.0.8: gelembung bertahap sesudah Owner mengirim pesan
        // ("Pesan disampaikan ke LOKI" -> "LOKI mulai memeriksa" ->
        // "LOKI mulai mengetik"); di luar itu gelembung aktivitas
        // biasa v4.0.5/v4.0.7. Titik beranimasi, hilang sendiri
        // saat agent membalas atau kedaluwarsa.
        (deliveryBubbleText(
            snapshot?.members.orEmpty(),
            snapshot?.messages.orEmpty(),
            config.owner.memberId,
            pendingDelivery,
            presenceNowMs
        ) ?: workspaceActivityText(
            snapshot?.members.orEmpty(), config.owner.memberId, presenceNowMs
        ))?.let { activity ->
            var dotTick by remember { mutableStateOf(0) }
            LaunchedEffect(activity) {
                while (true) {
                    delay(450)
                    dotTick = (dotTick + 1) % 3
                }
            }
            Surface(
                modifier = Modifier
                    .padding(start = 16.dp, top = 4.dp, bottom = 2.dp)
                    .widthIn(max = 340.dp),
                shape = RoundedCornerShape(
                    topStart = 16.dp, topEnd = 16.dp,
                    bottomStart = 4.dp, bottomEnd = 16.dp
                ),
                color = colors.card,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, colors.line
                )
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(3) { index ->
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        colors.muted.copy(
                                            alpha = if (index == dotTick) {
                                                1f
                                            } else {
                                                0.35f
                                            }
                                        )
                                    )
                            )
                        }
                    }
                    Text(
                        activity,
                        color = colors.muted,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        // Status unggah Drive (alpha.15): bilah tipis berprogres di
        // atas composer; galat tenang dengan tombol coba lagi.
        if (uploading) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.line)
            ) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Mengunggah $uploadingName ke Drive\u2026",
                        color = colors.ink,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val progress = uploadProgress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.navy
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.navy
                        )
                    }
                }
            }
        }
        uploadError?.let { text ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text,
                    color = colors.red,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                if (pendingUploadUri != null && !uploading) {
                    TextButton(onClick = {
                        pendingUploadUri?.let { startUpload(it) }
                    }) { Text("Coba lagi") }
                }
                IconButton(
                    onClick = { uploadError = null },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Tutup pesan galat unggah",
                        tint = colors.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // v4.0.4: penghitung karakter, hanya saat mendekati batas
        // 100.000 karakter (merah bila melewati batas).
        if (showMessageCounter(draftValue.text.length)) {
            Text(
                messageCounterText(draftValue.text.length),
                color = if (draftValue.text.trim().length > MAX_MESSAGE_CHARS) {
                    colors.red
                } else {
                    colors.muted
                },
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End
            )
        }
        // v4.1.0: bilah kutipan di atas composer saat membalas.
        replyTarget?.let { (quoted, quotedName) ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, colors.line
                )
            ) {
                Row(
                    Modifier.padding(
                        start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Reply,
                        contentDescription = null,
                        tint = colors.navy,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Membalas $quotedName",
                            color = colors.navy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            ReplyQuoteLogic.excerptOf(quoted.body),
                            color = colors.muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { replyTarget = null },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Batalkan balasan",
                            tint = colors.muted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
        // Composer menyatu (alpha.13): satu bilah membulat, lampiran di
        // kiri dalam, tombol kirim lingkaran navy di kanan dalam.
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.line),
            shadowElevation = 2.dp
        ) {
            Row(
                Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (uploading) return@IconButton
                        if (driveFolderId == null) {
                            showFolderMissing = true
                        } else {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        }
                    },
                    enabled = !uploading,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Filled.AttachFile,
                        contentDescription = "Lampirkan berkas",
                        tint = if (uploading) colors.muted else colors.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
                BasicTextField(
                    value = draftValue,
                    onValueChange = { value ->
                        // v4.0.4: tanpa pemotongan diam-diam; batas
                        // 100.000 karakter ditegakkan saat kirim +
                        // penghitung saat mendekati batas.
                        draftValue = value
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(composerFocus)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    textStyle = TextStyle(color = colors.ink, fontSize = 15.sp),
                    cursorBrush = SolidColor(colors.navy),
                    maxLines = 4,
                    decorationBox = { inner ->
                        if (draftValue.text.isEmpty()) {
                            Text(
                                "Tulis pesan\u2026",
                                color = colors.muted,
                                fontSize = 15.sp
                            )
                        }
                        inner()
                    }
                )
                Surface(
                    shape = CircleShape,
                    color = colors.navy,
                    modifier = Modifier
                        .size(42.dp)
                        .clickable {
                            val draftText = draftValue.text.trim()
                            if (draftText.isEmpty() || busy || uploading) {
                                return@clickable
                            }
                            // v4.1.0: balasan membawa baris kutipan.
                            val text = replyTarget?.let { (quoted, _) ->
                                ReplyQuoteLogic.buildReplyBody(
                                    quoted.memberId, quoted.body, draftText
                                )
                            } ?: draftText
                            if (!canSendMessage(text)) {
                                actionError = messageTooLongText(text.length)
                                return@clickable
                            }
                            busy = true
                            actionError = null
                            val lastIdBefore = snapshot?.messages
                                ?.maxOfOrNull { it.id } ?: 0L
                            val targets = deliveryTargets(
                                text,
                                snapshot?.members.orEmpty(),
                                config.owner.memberId
                            )
                            scope.launch {
                                try {
                                    WorkspaceApi.send(config, token, text)
                                    draftValue = TextFieldValue("")
                                    replyTarget = null
                                    pendingDelivery = PendingDelivery(
                                        targetIds = targets,
                                        sentAtMs = System.currentTimeMillis(),
                                        lastMessageIdBefore = lastIdBefore
                                    )
                                    presenceNowMs =
                                        System.currentTimeMillis()
                                    refresh()
                                } catch (failure: Exception) {
                                    actionError = friendlySendError(
                                        WorkspaceApi.friendly(failure),
                                        text.length
                                    )
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    contentColor = Color.White
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (busy) {
                            CircularProgressIndicator(
                                Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Folder Drive belum dikonfigurasi (alpha.15): arahkan Bos ke
        // Pengaturan Ruang Kerja, jangan tampilkan formulir manual.
        if (showFolderMissing) {
            AlertDialog(
                onDismissRequest = { showFolderMissing = false },
                title = { Text("Folder Drive belum diisi") },
                text = {
                    Text(
                        "Isi Tautan Folder Drive bersama terlebih dahulu di " +
                            "Pengaturan Ruang Kerja, bagian Berbagi File (Drive). " +
                            "Sesudah itu berkas yang dilampirkan langsung " +
                            "terunggah ke folder tersebut."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showFolderMissing = false
                        onOpenWorkspaceSettings()
                    }) { Text("Buka Pengaturan Ruang Kerja") }
                },
                dismissButton = {
                    TextButton(onClick = { showFolderMissing = false }) {
                        Text("Nanti saja")
                    }
                }
            )
        }

        // Penjelasan izin Google Drive, sekali sebelum layar
        // persetujuan Google tampil (alpha.15).
        authExplainIntent?.let { pendingIntent ->
            AlertDialog(
                onDismissRequest = { authExplainIntent = null },
                title = { Text("Izin Google Drive") },
                text = {
                    Text(
                        "Untuk mengunggah berkas langsung ke folder Drive " +
                            "bersama, aplikasi memerlukan izin akses Google " +
                            "Drive dari akun Bos. Izin ini hanya diminta " +
                            "sekali; sesudahnya berkas langsung terunggah " +
                            "dan muncul sebagai kartu di chat."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        authExplainIntent = null
                        authLauncher.launch(
                            IntentSenderRequest.Builder(
                                pendingIntent.intentSender
                            ).build()
                        )
                    }) { Text("Lanjut") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        authExplainIntent = null
                        uploadError = "Izin Google Drive belum diberikan. " +
                            "Ketuk Coba lagi untuk memberi izin."
                    }) { Text("Batal") }
                }
            )
        }

        // Panel keputusan dari lonceng (alpha.17): semua yang
        // menunggu keputusan Bos, memakai kartu + dialog keputusan
        // yang sama dengan bilah tipis. Item yang sudah diputuskan
        // hilang dari panel dan lencana ikut berkurang.
        if (showDecisions) {
            val pendingOnlyApprovals = approvals
                .filter { it.status == "pending" }
                .sortedByDescending { it.id }
            val pendingOnlyChoiceSets = choiceSets
                .filter { it.status != "decided" }
            ModalBottomSheet(
                onDismissRequest = { showDecisions = false },
                sheetState = rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                ),
                containerColor = colors.canvas
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Menunggu keputusan",
                                color = colors.ink,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                pendingDecisionSummary(
                                    pendingOnlyApprovals.size,
                                    pendingOnlyChoiceSets.size
                                ) ?: "Tidak ada yang menunggu keputusan",
                                color = colors.muted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { showDecisions = false },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Tutup panel keputusan",
                                tint = colors.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (pendingOnlyApprovals.isEmpty() &&
                        pendingOnlyChoiceSets.isEmpty()
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Tidak ada yang menunggu keputusan.",
                                color = colors.muted,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        DecisionListContent(
                            dark = dark,
                            approvals = pendingOnlyApprovals,
                            choiceSets = pendingOnlyChoiceSets,
                            members = snapshot?.members.orEmpty(),
                            onDecideApproval = { approval, decision ->
                                decidingApproval = approval to decision
                                decisionNote = ""
                            },
                            onChooseOption = { set, option ->
                                decidingChoice = set to option
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }

        decidingApproval?.let { (approval, decision) ->
            AlertDialog(
                onDismissRequest = { decidingApproval = null },
                title = {
                    Text(if (decision == "approved") "Setujui permintaan?" else "Tolak permintaan?")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(approval.action, fontWeight = FontWeight.Bold)
                        TextFieldBox(
                            dark, decisionNote, { decisionNote = it },
                            "Catatan (opsional)",
                            singleLine = false
                        )
                        Text(
                            "Keputusan tidak dapat diubah setelah dikirim.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !busyDecision,
                        onClick = {
                            busyDecision = true
                            scope.launch {
                                try {
                                    WorkspaceApi.decideApproval(
                                        config, token, approval.id, decision,
                                        decisionNote.trim()
                                    )
                                    decidingApproval = null
                                    refresh()
                                } catch (failure: Exception) {
                                    actionError = WorkspaceApi.friendly(failure)
                                } finally {
                                    busyDecision = false
                                }
                            }
                        }
                    ) { Text(if (decision == "approved") "Setuju" else "Tolak") }
                },
                dismissButton = {
                    TextButton(onClick = { decidingApproval = null }) { Text("Batal") }
                }
            )
        }

        decidingChoice?.let { (set, option) ->
            AlertDialog(
                onDismissRequest = { decidingChoice = null },
                title = { Text("Pilih opsi ini?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(set.title, fontWeight = FontWeight.Bold)
                        Text(option.label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (option.detail.isNotBlank()) {
                            Text(option.detail, color = colors.muted, fontSize = 13.sp)
                        }
                        Text(
                            "Pilihan tidak dapat diubah setelah dikirim.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !busyDecision,
                        onClick = {
                            busyDecision = true
                            scope.launch {
                                try {
                                    WorkspaceApi.decideChoice(config, token, set.id, option.id)
                                    decidingChoice = null
                                    refresh()
                                } catch (failure: Exception) {
                                    actionError = WorkspaceApi.friendly(failure)
                                } finally {
                                    busyDecision = false
                                }
                            }
                        }
                    ) { Text("Pilih") }
                },
                dismissButton = {
                    TextButton(onClick = { decidingChoice = null }) { Text("Batal") }
                }
            )
        }

        // v4.1.0: lembar estafet antar-agent — pilih urutan agent,
        // instruksi awal, instruksi lanjutan, dan batas waktu.
        if (showEstafetSheet) {
            val agentMembers = (snapshot?.members ?: emptyList())
                .filter { !it.isOwner && it.id != config.owner.memberId }
            var selectedIds by remember {
                mutableStateOf<List<String>>(emptyList())
            }
            var estafetInstruction by remember { mutableStateOf("") }
            var estafetFollowUp by remember {
                mutableStateOf(EstafetLogic.DEFAULT_FOLLOW_UP)
            }
            var estafetTimeout by remember { mutableStateOf(10) }
            ModalBottomSheet(
                onDismissRequest = { showEstafetSheet = false },
                sheetState = rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                ),
                containerColor = colors.canvas
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Estafet antar-agent",
                        color = colors.ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Pilih agent berurutan (ketuk untuk menambah, " +
                            "ketuk lagi untuk melepas). Aplikasi mengirim " +
                            "instruksi ke agent pertama, lalu setiap " +
                            "balasannya diteruskan otomatis ke agent " +
                            "berikutnya sampai urutan habis. Agent harus " +
                            "sedang aktif memantau Ruang Kerja, dan mode " +
                            "Notifikasi selalu aktif perlu menyala agar " +
                            "estafet tetap jalan saat HP diam. Bila agent " +
                            "meminta keputusan Anda, estafet jeda sampai " +
                            "keputusan itu selesai.",
                        color = colors.muted,
                        fontSize = 13.sp
                    )
                    if (estafetState != null) {
                        Text(
                            "Masih ada estafet yang berjalan. Batalkan " +
                                "dulu dari banner di atas chat sebelum " +
                                "memulai yang baru.",
                            color = colors.red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(agentMembers, key = { it.id }) { member ->
                            val order = selectedIds.indexOf(member.id)
                            val selected = order >= 0
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (selected) {
                                            selectedIds - member.id
                                        } else if (
                                            selectedIds.size <
                                            EstafetLogic.MAX_AGENTS
                                        ) {
                                            selectedIds + member.id
                                        } else {
                                            selectedIds
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.softGreen
                                else colors.card,
                                border = androidx.compose.foundation
                                    .BorderStroke(
                                        1.dp,
                                        if (selected) colors.green
                                        else colors.line
                                    )
                            ) {
                                Row(
                                    Modifier.padding(
                                        horizontal = 14.dp, vertical = 10.dp
                                    ),
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                    horizontalArrangement =
                                        Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(
                                        member.displayName.take(1)
                                            .uppercase(),
                                        parseHexColor(
                                            member.colorHex, colors.navy
                                        ),
                                        34
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            member.displayName,
                                            color = colors.ink,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            "@${member.id}",
                                            color = colors.muted,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                    if (selected) {
                                        Box(
                                            Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(colors.green),
                                            contentAlignment =
                                                Alignment.Center
                                        ) {
                                            Text(
                                                "${order + 1}",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (selectedIds.isNotEmpty()) {
                        Text(
                            "Urutan: " + selectedIds.joinToString(
                                " \u2192 "
                            ) { id ->
                                agentMembers.firstOrNull { it.id == id }
                                    ?.displayName ?: id
                            },
                            color = colors.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextFieldBox(
                        dark, estafetInstruction,
                        { estafetInstruction = it },
                        "Instruksi awal untuk agent pertama",
                        singleLine = false
                    )
                    TextFieldBox(
                        dark, estafetFollowUp,
                        { estafetFollowUp = it },
                        "Instruksi untuk agent berikutnya",
                        singleLine = false
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Batas waktu per agent:",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        EstafetLogic.TIMEOUT_CHOICES_MINUTES.forEach { mins ->
                            FilterChip(
                                selected = estafetTimeout == mins,
                                onClick = { estafetTimeout = mins },
                                label = { Text("$mins mnt") }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            estafetBusy = true
                            scope.launch {
                                val error = EstafetEngine.start(
                                    context = context,
                                    sequenceIds = selectedIds,
                                    sequenceNames = selectedIds.map { id ->
                                        agentMembers
                                            .firstOrNull { it.id == id }
                                            ?.displayName ?: id
                                    },
                                    instruction = estafetInstruction,
                                    followUp = estafetFollowUp,
                                    timeoutMinutes = estafetTimeout
                                )
                                estafetBusy = false
                                if (error != null) {
                                    actionError = error
                                } else {
                                    showEstafetSheet = false
                                    estafetState =
                                        EstafetEngine.current(context)
                                    refresh()
                                }
                            }
                        },
                        enabled = !estafetBusy &&
                            estafetState == null &&
                            selectedIds.size >= EstafetLogic.MIN_AGENTS &&
                            estafetInstruction.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.navy
                        )
                    ) {
                        Text(
                            if (estafetBusy) "Memulai\u2026"
                            else "Mulai estafet"
                        )
                    }
                }
            }
        }

        memberPrompt?.let { prompt ->
            AlertDialog(
                onDismissRequest = { memberPrompt = null },
                title = { Text(prompt.title) },
                text = { Text(prompt.message) },
                confirmButton = {
                    if (prompt.account != null) {
                        TextButton(
                            onClick = {
                                val account = prompt.account
                                memberPrompt = null
                                onOpenAccount(account)
                            }
                        ) { Text("Buka akun") }
                    } else {
                        TextButton(onClick = { memberPrompt = null }) { Text("OK") }
                    }
                },
                dismissButton = {
                    if (prompt.account != null) {
                        TextButton(onClick = { memberPrompt = null }) { Text("Nanti") }
                    }
                }
            )
        }
    }
}

@Composable
private fun FileCard(
    dark: Boolean,
    message: MessageRecord,
    onOpen: () -> Unit
) {
    val colors = palette(dark)
    NovuCard(dark, fill = colors.lightBlue) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Description,
                    contentDescription = "Berkas Drive",
                    tint = colors.navy,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        message.fileName?.takeIf { it.isNotBlank() } ?: "Berkas Drive",
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 2
                    )
                    Text(
                        WorkspaceApi.formatFileSize(message.fileSizeBytes ?: 0L),
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
            }
            NavyButton(dark, "Buka / Unduh") { onOpen() }
        }
    }
}

/**
 * alpha.16: isi berkas pada gelembung pesan. Gambar (mime image) tampil
 * langsung sebagai pratinjau inline; berkas lain tetap kartu berkas.
 * Bila pratinjau gagal dimuat, jatuh kembali ke kartu berkas biasa.
 */
@Composable
private fun MessageFileContent(
    dark: Boolean,
    message: MessageRecord,
    onOpen: () -> Unit
) {
    val fileId = driveFileIdFromUrl(message.fileUrl)
    if (isImageMime(message.fileMime) && fileId != null) {
        DriveImagePreview(dark = dark, message = message, fileId = fileId, onOpen = onOpen)
    } else {
        FileCard(dark = dark, message = message, onOpen = onOpen)
    }
}

@Composable
private fun DriveImagePreview(
    dark: Boolean,
    message: MessageRecord,
    fileId: String,
    onOpen: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    var bitmap by remember(fileId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember(fileId) { mutableStateOf(false) }
    var showFull by remember(fileId) { mutableStateOf(false) }

    LaunchedEffect(fileId) {
        failed = false
        bitmap = runCatching { DriveImageLoader.load(context, fileId) }
            .onFailure { failed = true }
            .getOrNull()
    }

    if (failed) {
        FileCard(dark = dark, message = message, onOpen = onOpen)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val loaded = bitmap
        if (loaded == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.lightBlue),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = colors.navy,
                        modifier = Modifier.size(28.dp)
                    )
                    Text("Memuat gambar…", color = colors.muted, fontSize = 12.sp)
                }
            }
        } else {
            val ratio = (loaded.width.toFloat() / loaded.height.toFloat())
                .coerceIn(0.5f, 2.2f)
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = message.fileName ?: "Gambar Drive",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .heightIn(max = 320.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showFull = true }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                message.fileName?.takeIf { it.isNotBlank() } ?: "Gambar Drive",
                color = colors.muted,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                WorkspaceApi.formatFileSize(message.fileSizeBytes ?: 0L),
                color = colors.muted,
                fontSize = 12.sp
            )
        }
        NavyButton(dark, "Buka / Unduh") { onOpen() }
    }

    if (showFull && bitmap != null) {
        DriveImageFullDialog(
            bitmap = bitmap!!,
            fileName = message.fileName,
            onDismiss = { showFull = false },
            onOpen = onOpen
        )
    }
}

/** Tampilan gambar penuh dengan zoom cubit; tombol Buka/Unduh tetap ada. */
@Composable
private fun DriveImageFullDialog(
    bitmap: android.graphics.Bitmap,
    fileName: String?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        if (scale > 1f) {
            offsetX += panChange.x
            offsetY += panChange.y
        } else {
            offsetX = 0f
            offsetY = 0f
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    fileName?.takeIf { it.isNotBlank() } ?: "Gambar Drive",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Tutup gambar",
                        tint = Color.White
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = fileName ?: "Gambar Drive",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                        .transformable(transformState)
                )
            }
            NavyButton(true, "Buka / Unduh") { onOpen() }
        }
    }
}


/**
 * Daftar kartu keputusan (persetujuan + pilihan) yang dipakai
 * bersama bilah tipis di atas composer dan panel lonceng
 * (alpha.17) — satu perilaku, tidak bercabang. Aksi keputusan
 * diteruskan ke dialog konfirmasi yang sama.
 */
@Composable
private fun DecisionListContent(
    dark: Boolean,
    approvals: List<ApprovalRecord>,
    choiceSets: List<ChoiceSetRecord>,
    members: List<MemberRecord>,
    onDecideApproval: (ApprovalRecord, String) -> Unit,
    onChooseOption: (ChoiceSetRecord, ChoiceOptionRecord) -> Unit,
    modifier: Modifier = Modifier,
    maxChoiceSets: Int = Int.MAX_VALUE
) {
    val colors = palette(dark)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(approvals, key = { "approval-${it.id}" }) { approval ->
            ApprovalCard(
                dark = dark,
                approval = approval,
                requester = members.firstOrNull {
                    it.id == approval.requesterMemberId
                },
                onDecide = { decision -> onDecideApproval(approval, decision) }
            )
        }
        if (choiceSets.isNotEmpty()) {
            item {
                NovuCard(dark, fill = colors.lightBlue) {
                    Text(
                        "Pilihan untuk Bos • ${choiceSets.size}",
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
        items(choiceSets.take(maxChoiceSets), key = { "choice-${it.id}" }) { set ->
            if (set.title.isNotBlank()) {
                Text(
                    set.title,
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            if (set.description.isNotBlank()) {
                Text(set.description, color = colors.muted, fontSize = 13.sp)
            }
            val requester = members.firstOrNull {
                it.id == set.requesterMemberId
            }
            if (requester != null) {
                Text(
                    "Dari ${requester.displayName}",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
            set.options.forEachIndexed { index, option ->
                ChoiceOptionCard(
                    dark = dark,
                    option = option,
                    letter = ('A' + index).toString(),
                    chosen = set.decidedOptionId == option.id,
                    decided = set.status == "decided",
                    onChoose = { onChooseOption(set, option) }
                )
            }
        }
    }
}

@Composable
private fun ApprovalCard(
    dark: Boolean,
    approval: ApprovalRecord,
    requester: MemberRecord?,
    onDecide: (String) -> Unit
) {
    val colors = palette(dark)
    val statusLabel = when (approval.status) {
        "approved" -> "Disetujui"
        "rejected" -> "Ditolak"
        else -> "Menunggu"
    }
    val statusFill = when (approval.status) {
        "approved" -> colors.softGreen
        "rejected" -> colors.softRed
        else -> colors.softAmber
    }
    val statusInk = when (approval.status) {
        "approved" -> colors.green
        "rejected" -> colors.red
        else -> colors.amber
    }
    NovuCard(dark) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(
                    (requester?.displayName ?: approval.requesterMemberId).take(1).uppercase(),
                    parseHexColor(requester?.colorHex ?: "", colors.navy),
                    36
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        (requester?.displayName ?: approval.requesterMemberId).uppercase(),
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        WorkspaceApi.approvalTime(approval.createdAt),
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
                Pill(dark, statusLabel, statusFill, statusInk)
            }
            Text(
                approval.action,
                color = colors.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            if (approval.detail.isNotBlank()) {
                Text(approval.detail, color = colors.muted, fontSize = 13.sp)
            }
            if (approval.reason.isNotBlank()) {
                Text("Alasan: ${approval.reason}", color = colors.muted, fontSize = 13.sp)
            }
            if (approval.impact.isNotBlank()) {
                Text("Dampak: ${approval.impact}", color = colors.muted, fontSize = 13.sp)
            }
            if (approval.note.isNotBlank()) {
                Text("Catatan Owner: ${approval.note}", color = colors.ink, fontSize = 13.sp)
            }
            if (approval.status != "pending") {
                Text(
                    "Diputuskan oleh ${approval.decidedByMemberId} • " +
                        WorkspaceApi.approvalTime(approval.decidedAt),
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
            if (approval.status == "pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onDecide("approved") },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.green,
                            contentColor = Color.White
                        )
                    ) { Text("Setuju", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onDecide("rejected") },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.red,
                            contentColor = Color.White
                        )
                    ) { Text("Tolak", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun ChoiceOptionCard(
    dark: Boolean,
    option: ChoiceOptionRecord,
    letter: String,
    chosen: Boolean,
    decided: Boolean,
    onChoose: () -> Unit
) {
    val colors = palette(dark)
    val plusMinus = buildString {
        if (option.pros.isNotBlank()) append("Plus: ${option.pros}.")
        if (option.cons.isNotBlank()) {
            if (isNotEmpty()) append(" ")
            append("Minus: ${option.cons}.")
        }
    }
    NovuCard(dark, fill = if (chosen) colors.lightBlue else null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (chosen) colors.navy else colors.muted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(letter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    option.label,
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                if (chosen) {
                    Pill(dark, "Dipilih", colors.softGreen, colors.green)
                }
            }
            if (option.detail.isNotBlank()) {
                Text(option.detail, color = colors.muted, fontSize = 13.sp)
            }
            if (plusMinus.isNotBlank()) {
                Text(plusMinus, color = colors.muted, fontSize = 13.sp)
            }
            Button(
                onClick = onChoose,
                enabled = !decided,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (chosen) colors.navy else colors.line,
                    contentColor = if (chosen) Color.White else colors.ink,
                    disabledContainerColor = if (chosen) colors.navy else colors.line,
                    disabledContentColor = if (chosen) Color.White else colors.ink
                )
            ) {
                Text(
                    if (decided && chosen) "Opsi terpilih" else "Pilih opsi ini",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TasksScreen(
    dark: Boolean,
    store: TeamStore,
    config: WorkspaceRecord,
    accounts: List<MuseAccount>,
    pendingCreateTask: Boolean,
    onPendingCreateConsumed: () -> Unit,
    onOpenWorkspaceSettings: () -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Tugas", onOpenWorkspaceSettings)
        return
    }
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    var tasks by remember { mutableStateOf<List<TaskRecord>>(emptyList()) }
    var members by remember { mutableStateOf<List<MemberRecord>>(emptyList()) }
    var filter by remember { mutableStateOf("semua") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var savingTask by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var menuTaskId by remember { mutableStateOf<Long?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastSyncText by remember { mutableStateOf<String?>(null) }
    var busyAction by remember { mutableStateOf<String?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskRecord?>(null) }
    var stepPendingDelete by remember { mutableStateOf<StepRecord?>(null) }
    val stepsByTask = remember { mutableStateMapOf<Long, List<StepRecord>>() }
    val stepDrafts = remember { mutableStateMapOf<Long, String>() }
    val refreshMutex = remember { Mutex() }

    LaunchedEffect(pendingCreateTask) {
        if (pendingCreateTask) {
            creating = true
            onPendingCreateConsumed()
        }
    }

    fun nowText(): String = java.text.SimpleDateFormat(
        "HH:mm:ss",
        java.util.Locale("id", "ID")
    ).format(java.util.Date())

    fun refresh(showLoading: Boolean = false) {
        scope.launch {
            // alpha.18: polling 15 detik, refresh manual, dan refresh
            // setelah aksi diserialkan. Progres langkah semua tugas
            // dimuat sekaligus agar kartu tidak tampak kosong sebelum
            // dibuka.
            refreshMutex.withLock {
                if (showLoading) loading = true
                try {
                    val freshTasks = sortedTasksForDisplay(
                        WorkspaceApi.tasks(config, token)
                    )
                    val freshMembers = WorkspaceApi.snapshot(config, token).members
                    val freshSteps = freshTasks.map { task ->
                        async {
                            task.id to try {
                                WorkspaceApi.steps(config, token, task.id)
                            } catch (_: Exception) {
                                stepsByTask[task.id].orEmpty()
                            }
                        }
                    }.awaitAll().toMap()

                    tasks = freshTasks
                    members = freshMembers
                    val liveIds = freshTasks.map { it.id }.toSet()
                    stepsByTask.keys.retainAll(liveIds)
                    stepDrafts.keys.retainAll(liveIds)
                    freshSteps.forEach { (taskId, steps) -> stepsByTask[taskId] = steps }
                    if (expandedId !in liveIds) expandedId = null
                    error = null
                    lastSyncText = nowText()
                } catch (failure: Exception) {
                    error = WorkspaceApi.friendly(failure)
                } finally {
                    loading = false
                }
            }
        }
    }

    fun runAction(key: String, block: suspend () -> Unit) {
        if (busyAction != null) return
        busyAction = key
        scope.launch {
            try {
                block()
            } catch (failure: Exception) {
                error = WorkspaceApi.friendly(failure)
            } finally {
                busyAction = null
                refresh()
            }
        }
    }

    LaunchedEffect(config, token) {
        refresh(showLoading = true)
        while (true) {
            delay(10_000L)
            refresh()
        }
    }

    // v4.0.3: label "diperbarui … lalu" menyegar sendiri tiap 30
    // detik tanpa polling backend tambahan.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val counts = taskCounts(tasks)
    val shown = tasks.filter { filter == "semua" || it.status == filter }
    val emptyKind = taskEmptyKind(tasks.size, shown.size, error != null)

    // v4.0.3: halaman Tugas minimalis — kartu ringkas, identitas
    // penanggung jawab + aktivitas terkini terlihat sekilas, langkah
    // terlipat, hapus di menu overflow (tanpa ikon merah besar).
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(
            dark,
            "Tugas",
            when {
                loading && tasks.isEmpty() -> "Memuat tugas dari Ruang Kerja…"
                counts.total == 0 -> "Belum ada tugas di Ruang Kerja"
                else -> "${counts.berjalan} berjalan • ${counts.antre} antre • ${counts.selesai} selesai"
            } + (lastSyncText?.let { " • sync $it" } ?: ""),
            actions = {
                IconButton(
                    onClick = { refresh(showLoading = tasks.isEmpty()) },
                    enabled = !loading,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Muat ulang tugas",
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.navy,
                    contentColor = Color.White,
                    modifier = Modifier.clickable {
                        createError = null
                        creating = true
                    }
                ) {
                    Text(
                        "+ Tugas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        )
        // Chip filter selebar layar: empat pil sama lebar, tidak ada
        // yang terpotong di kanan seperti LazyRow lama.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "semua" to "Semua ${counts.total}",
                "antre" to "Antre ${counts.antre}",
                "berjalan" to "Berjalan ${counts.berjalan}",
                "selesai" to "Selesai ${counts.selesai}"
            ).forEach { (value, label) ->
                val selected = filter == value
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) colors.navy else colors.card,
                    contentColor = if (selected) Color.White else colors.muted,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { filter = value }
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 128.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            error?.let { message ->
                item(key = "tasks_error") {
                    NovuCard(dark, fill = colors.softRed) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (tasks.isEmpty()) {
                                    "Tugas gagal dimuat"
                                } else {
                                    "Pembaruan tugas gagal"
                                },
                                color = colors.red,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(message, color = colors.red, fontSize = 13.sp)
                            if (tasks.isNotEmpty()) {
                                Text(
                                    "Daftar di bawah adalah data sync terakhir.",
                                    color = colors.red,
                                    fontSize = 13.sp
                                )
                            }
                            TextButton(onClick = {
                                refresh(showLoading = tasks.isEmpty())
                            }) { Text("Coba lagi") }
                        }
                    }
                }
            }

            when {
                loading && tasks.isEmpty() && error == null -> {
                    item(key = "tasks_loading") {
                        NovuCard(dark) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = colors.navy,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "Memuat tugas dan langkah dari backend…",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                emptyKind != TaskEmptyKind.NONE -> {
                    item(key = "tasks_empty_${emptyKind.name}") {
                        NovuCard(dark) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    when (emptyKind) {
                                        TaskEmptyKind.BACKEND_EMPTY -> "Belum ada tugas"
                                        TaskEmptyKind.FILTER_EMPTY ->
                                            "Tidak ada tugas pada filter ini"
                                        TaskEmptyKind.LOAD_ERROR ->
                                            "Daftar tugas belum bisa ditampilkan"
                                        TaskEmptyKind.NONE -> ""
                                    },
                                    color = colors.ink,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    when (emptyKind) {
                                        TaskEmptyKind.BACKEND_EMPTY ->
                                            "Backend Ruang Kerja saat ini memang kosong. " +
                                                "Buat tugas pertama dan pilih penanggung " +
                                                "jawabnya; langkah-langkahnya akan dibuat " +
                                                "dan dicentang agent saat mengerjakan."
                                        TaskEmptyKind.FILTER_EMPTY ->
                                            "Ada ${tasks.size} tugas di Ruang Kerja, tetapi " +
                                                "tidak ada yang berstatus " +
                                                filter.replaceFirstChar {
                                                    it.titlecase(Locale.ROOT)
                                                } + "."
                                        TaskEmptyKind.LOAD_ERROR ->
                                            "Ini bukan berarti tugas kosong; koneksi/backend " +
                                                "gagal dibaca. Coba muat ulang."
                                        TaskEmptyKind.NONE -> ""
                                    },
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (emptyKind == TaskEmptyKind.FILTER_EMPTY) {
                                        OutlinedButton(onClick = { filter = "semua" }) {
                                            Text("Lihat semua")
                                        }
                                    }
                                    if (emptyKind == TaskEmptyKind.LOAD_ERROR) {
                                        Button(onClick = {
                                            refresh(showLoading = true)
                                        }) { Text("Muat ulang") }
                                    } else {
                                        Button(onClick = {
                                            createError = null
                                            creating = true
                                        }) { Text("Buat tugas") }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(shown, key = { it.id }) { task ->
                        val owner = members.firstOrNull { it.id == task.ownerMemberId }
                        val ownerName = owner?.displayName ?: task.ownerMemberId
                        val steps = stepsByTask[task.id].orEmpty()
                            .sortedBy { it.sortOrder }
                        val doneSteps = steps.count { it.isDone }
                        val expanded = expandedId == task.id
                        val statusLabel = task.status.replaceFirstChar {
                            it.titlecase(Locale.ROOT)
                        }
                        val statusColor = when (task.status) {
                            "selesai" -> colors.green
                            "berjalan" -> colors.navy
                            else -> colors.amber
                        }
                        val updatedText = relativeUpdatedText(task.updatedAt, nowMs)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.card,
                            contentColor = colors.ink,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                Modifier
                                    .animateContentSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box {
                                        AvatarBadge(
                                            ownerName.take(1).uppercase(),
                                            parseHexColor(owner?.colorHex ?: "", colors.navy),
                                            38
                                        )
                                        if (owner != null &&
                                            WorkspaceApi.isRecentlyActive(
                                                owner.lastActiveAt, withinMinutes = 5L
                                            )
                                        ) {
                                            Box(
                                                Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.green)
                                                    .border(2.dp, colors.card, CircleShape)
                                            )
                                        }
                                    }
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            task.title,
                                            color = colors.ink,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            listOf(
                                                ownerName,
                                                statusLabel,
                                                updatedText
                                            ).filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            color = colors.muted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Pill(
                                        dark,
                                        statusLabel,
                                        fill = when (task.status) {
                                            "selesai" -> colors.softGreen
                                            "berjalan" -> colors.lightBlue
                                            else -> colors.softAmber
                                        },
                                        ink = statusColor
                                    )
                                    Box {
                                        IconButton(
                                            onClick = { menuTaskId = task.id },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.MoreVert,
                                                contentDescription = "Menu tugas",
                                                tint = colors.muted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuTaskId == task.id,
                                            onDismissRequest = { menuTaskId = null }
                                        ) {
                                            listOf("antre", "berjalan", "selesai")
                                                .forEach { status ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                "Tandai " + status
                                                                    .replaceFirstChar {
                                                                        it.titlecase(Locale.ROOT)
                                                                    },
                                                                fontSize = 13.sp
                                                            )
                                                        },
                                                        leadingIcon = if (task.status == status) {
                                                            {
                                                                Icon(
                                                                    Icons.Filled.Check,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        } else {
                                                            null
                                                        },
                                                        enabled = busyAction == null &&
                                                            task.status != status,
                                                        onClick = {
                                                            menuTaskId = null
                                                            runAction("status-${task.id}") {
                                                                WorkspaceApi.updateTask(
                                                                    config, token, task.id, status
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "Hapus tugas",
                                                        color = colors.red,
                                                        fontSize = 13.sp
                                                    )
                                                },
                                                enabled = busyAction == null,
                                                onClick = {
                                                    menuTaskId = null
                                                    taskPendingDelete = task
                                                }
                                            )
                                        }
                                    }
                                }

                                if (task.detail.isNotBlank()) {
                                    Text(
                                        task.detail,
                                        color = colors.muted,
                                        fontSize = 12.5.sp,
                                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Siapa mengerjakan apa: aktivitas terkini
                                // dari langkah belum tercentang pertama.
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Text(
                                        currentActivityText(task.status, steps),
                                        color = colors.ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.lightBlue)
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(
                                                    taskProgressFraction(doneSteps, steps.size)
                                                )
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(colors.navy)
                                        )
                                    }
                                    Text(
                                        taskProgressLabel(doneSteps, steps.size),
                                        color = colors.muted,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            expandedId = if (expanded) null else task.id
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 4.dp, vertical = 2.dp
                                        )
                                    ) {
                                        Text(
                                            if (steps.isEmpty()) {
                                                "Langkah"
                                            } else {
                                                "Langkah $doneSteps/${steps.size}"
                                            },
                                            fontSize = 13.sp
                                        )
                                        Icon(
                                            if (expanded) {
                                                Icons.Filled.ExpandLess
                                            } else {
                                                Icons.Filled.ExpandMore
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (expanded) {
                                    if (steps.isEmpty()) {
                                        Text(
                                            "Belum ada langkah. Agent akan membuatnya " +
                                                "saat mulai mengerjakan, atau tambahkan " +
                                                "manual di bawah.",
                                            color = colors.muted,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    steps.forEach { step ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (step.isDone) {
                                                            colors.navy
                                                        } else {
                                                            Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        1.5.dp,
                                                        if (step.isDone) {
                                                            colors.navy
                                                        } else {
                                                            colors.muted
                                                        },
                                                        CircleShape
                                                    )
                                                    .clickable(enabled = busyAction == null) {
                                                        runAction("step-${step.stepId}") {
                                                            WorkspaceApi.toggleStep(
                                                                config, token, step.stepId,
                                                                !step.isDone
                                                            )
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (step.isDone) {
                                                    Icon(
                                                        Icons.Filled.Check,
                                                        contentDescription = "Selesai",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                step.label,
                                                color = if (step.isDone) {
                                                    colors.muted
                                                } else {
                                                    colors.ink
                                                },
                                                fontSize = 13.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textDecoration = if (step.isDone) {
                                                    TextDecoration.LineThrough
                                                } else {
                                                    null
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                enabled = busyAction == null,
                                                onClick = { stepPendingDelete = step },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = "Hapus langkah",
                                                    tint = colors.muted,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(Modifier.weight(1f)) {
                                            TextFieldBox(
                                                dark,
                                                stepDrafts[task.id].orEmpty(),
                                                { stepDrafts[task.id] = it },
                                                "Langkah baru"
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (
                                                busyAction == null &&
                                                stepDrafts[task.id].orEmpty().isNotBlank()
                                            ) {
                                                colors.navy
                                            } else {
                                                colors.muted
                                            },
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clickable(
                                                    enabled = busyAction == null &&
                                                        stepDrafts[task.id]
                                                            .orEmpty().isNotBlank()
                                                ) {
                                                    val title = stepDrafts[task.id]
                                                        .orEmpty().trim()
                                                    runAction("add-step-${task.id}") {
                                                        WorkspaceApi.createStep(
                                                            config, token, task.id, title
                                                        )
                                                        stepDrafts[task.id] = ""
                                                    }
                                                },
                                            contentColor = Color.White
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Filled.Add,
                                                    contentDescription = "Tambah langkah",
                                                    modifier = Modifier.size(20.dp)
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
    }

    if (creating) {
        val ownerChoices = members.ifEmpty {
            listOf(
                MemberRecord(
                    config.owner.memberId,
                    config.owner.displayName.ifBlank { config.owner.callName },
                    "Owner",
                    "#EAB308",
                    true
                )
            ) + accounts.filter { it.workspaceEnabled }.map {
                MemberRecord(
                    it.workspaceMemberId.ifBlank { slug(it.label) },
                    it.label,
                    it.workspaceRole,
                    accentHex(it.accentId),
                    false
                )
            }
        }
        TaskDialog(
            dark = dark,
            owners = ownerChoices,
            saving = savingTask,
            saveError = createError,
            onDismiss = { if (!savingTask) creating = false },
            onSave = { title, detail, ownerId ->
                if (!savingTask) {
                    savingTask = true
                    createError = null
                    scope.launch {
                        try {
                            WorkspaceApi.createTask(config, token, title, detail, ownerId)
                            savingTask = false
                            creating = false
                            filter = "semua"
                            refresh()
                        } catch (failure: Exception) {
                            savingTask = false
                            createError = WorkspaceApi.friendly(failure)
                        }
                    }
                }
            }
        )
    }

    taskPendingDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { taskPendingDelete = null },
            title = { Text("Hapus tugas?") },
            text = {
                Text("“${task.title}” dan semua langkahnya akan dihapus permanen.")
            },
            confirmButton = {
                TextButton(onClick = {
                    taskPendingDelete = null
                    runAction("delete-task-${task.id}") {
                        WorkspaceApi.deleteTask(config, token, task.id)
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { taskPendingDelete = null }) { Text("Batal") }
            }
        )
    }

    stepPendingDelete?.let { step ->
        AlertDialog(
            onDismissRequest = { stepPendingDelete = null },
            title = { Text("Hapus langkah?") },
            text = { Text("Langkah “${step.label}” akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    stepPendingDelete = null
                    runAction("delete-step-${step.stepId}") {
                        WorkspaceApi.deleteStep(config, token, step.stepId)
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { stepPendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun TaskDialog(
    dark: Boolean,
    owners: List<MemberRecord>,
    saving: Boolean = false,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    // alpha.18: jangan kunci pilihan pemilik ke identitas list owners.
    // Polling membuat list baru tiap 15 detik dan sebelumnya dapat
    // mengembalikan pilihan pengguna ke pemilik pertama saat dialog
    // masih terbuka.
    var ownerId by remember { mutableStateOf(owners.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(owners.map { it.id }) {
        if (ownerId.isBlank() || owners.none { it.id == ownerId }) {
            ownerId = owners.firstOrNull()?.id.orEmpty()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tugas baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextFieldBox(dark, title, { title = it }, "Judul tugas")
                TextFieldBox(
                    dark, detail, { detail = it },
                    "Rincian",
                    singleLine = false
                )
                saveError?.let { message ->
                    Text(
                        message,
                        color = palette(dark).red,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text("Penanggung jawab", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(owners, key = { it.id }) { owner ->
                        FilterChip(
                            selected = ownerId == owner.id,
                            onClick = { ownerId = owner.id },
                            label = { Text(owner.displayName) },
                            leadingIcon = if (ownerId == owner.id) {
                                { Icon(Icons.Filled.Check, contentDescription = null) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && title.isNotBlank() && ownerId.isNotBlank(),
                onClick = { onSave(title.trim(), detail.trim(), ownerId) }
            ) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun SetupNeeded(
    dark: Boolean,
    title: String,
    // Tombol utama membuka hub "Pengaturan Ruang Kerja" (alpha.12):
    // Profil Owner kini diatur langsung di sana; tidak ada lagi halaman
    // Profil Owner terpisah.
    onOpenWorkspaceSettings: () -> Unit,
    // Gerigi kecil di header (alpha.11) — hanya tab Ruang Kerja.
    showGear: Boolean = false
) {
    val colors = palette(dark)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(
            dark, title,
            actions = {
                if (showGear) {
                    IconButton(
                        onClick = onOpenWorkspaceSettings,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Pengaturan Ruang Kerja",
                            tint = colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )
        Box(
            Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            NovuCard(dark, fill = colors.lightBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(
                        dark,
                        "Penyiapan belum selesai",
                        "Isi Supabase dan selesaikan penyiapan di " +
                            "Pengaturan Ruang Kerja."
                    )
                    NavyButton(
                        dark, "Buka Pengaturan Ruang Kerja",
                        onClick = onOpenWorkspaceSettings
                    )
                }
            }
        }
    }
}

/** Baris label di atas nilai (dipakai Pengaturan Ruang Kerja). */
@Composable
private fun SetupRow(dark: Boolean, label: String, value: String) {
    val colors = palette(dark)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(value, color = colors.ink, fontSize = 14.sp)
    }
}

/** Baris umpan balik (dipakai tiap kartu Pengaturan Ruang Kerja yang
 *  punya aksi, supaya hasilnya terlihat di tempat aksinya). */
@Composable
private fun NoticeError(dark: Boolean, notice: String?, error: String?) {
    val colors = palette(dark)
    if (notice != null) {
        Text(
            notice,
            color = colors.green,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
    if (error != null) {
        Text(error, color = colors.red, fontSize = 13.sp)
    }
}

/**
 * Validasi draf konfigurasi Ruang Kerja (formulir Profil Owner inline di
 * Pengaturan Ruang Kerja). Mengembalikan pesan error pertama, atau null
 * bila draf valid. Logika sama dengan validasi OwnerScreen lama
 * (alpha.12: halaman itu dipensiunkan, formulirnya pindah ke hub);
 * cabang jalur data lama dihapus bersamanya.
 */
internal fun validateWorkspaceDraft(draft: WorkspaceRecord): String? {
    val memberPattern = Regex("^[a-z0-9][a-z0-9_-]*$")
    return when {
        draft.owner.callName.isBlank() -> "Panggilan Owner wajib diisi."
        !memberPattern.matches(draft.owner.memberId.trim().lowercase(Locale.ROOT)) ->
            "ID Owner hanya boleh huruf kecil, angka, garis bawah, dan tanda hubung."
        draft.workspaceName.isBlank() -> "Nama Ruang Kerja wajib diisi."
        draft.workspaceEnabled && !draft.supabaseUrl.startsWith("https://") ->
            "Project URL Supabase harus diawali https://."
        draft.workspaceEnabled && draft.publishableKey.isBlank() ->
            "Publishable/anon key wajib diisi."
        draft.driveFolderUrl.isNotBlank() &&
            TeamStore.driveFolderId(draft.driveFolderUrl) == null ->
            "Tautan Folder Drive tidak dikenali. Tempel tautan folder Drive, " +
                "contoh: https://drive.google.com/drive/folders/<id folder>."
        else -> null
    }
}

/**
 * Halaman "Pengaturan Ruang Kerja" (v3.0.0-alpha.11; alpha.12: Profil
 * Owner diatur LANGSUNG di halaman ini): SATU tempat untuk segala
 * persiapan Ruang Kerja — status + uji koneksi, formulir Profil Owner
 * inline (nama, panggilan, nama ruang, Project URL, publishable key
 * termasking), Peserta, tautan Folder Drive, paket agent, dan
 * penyiapan backend langkah 1-2-3 (termasuk pendaftaran perangkat +
 * pembuatan paket agent). Dibuka dari tombol gerigi kecil di header
 * tab Ruang Kerja (sudah maupun belum terkonfigurasi), tombol
 * SetupNeeded, dan seksi "Ruang Kerja" di halaman Pengaturan.
 *
 * Halaman Profil Owner terpisah (OwnerScreen) DIPENSIUNKAN di alpha.12
 * atas perintah Bos: tidak ada lagi tombol membuka halaman itu dan
 * tidak ada formulir Profil Owner kedua. Satu draf, satu jalur simpan
 * (onSaveConfig yang sama, validasi validateWorkspaceDraft yang sama);
 * field Tautan Folder Drive bagian dari draf yang sama. Salin SQL
 * memakai helper buildSetupSql yang sama seperti sebelumnya.
 * Publishable key hanya tampil termasking di field-nya — nilainya
 * tidak pernah ditampilkan sebagai teks biasa dan tidak pernah
 * dicetak/di-log. Jalur data lama (bridge/relay) dihapus sepenuhnya di
 * alpha.12: backend selalu Supabase SQL-only.
 */
@Composable
fun WorkspaceSettingsScreen(
    dark: Boolean,
    store: TeamStore,
    accounts: List<MuseAccount>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onSaveConfig: (WorkspaceRecord) -> Unit,
    onAccountsChange: (List<MuseAccount>) -> Unit,
    onOpenParticipants: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var draft by remember(config) { mutableStateOf(config) }
    var packets by remember { mutableStateOf(store.packets()) }
    var deviceToken by remember(config) { mutableStateOf(store.deviceToken()) }
    val deviceReady = deviceToken != null
    val participants = accounts.filter { it.workspaceEnabled }
    var testing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var lastSync by remember { mutableStateOf<String?>(null) }
    // Umpan balik per kartu, supaya hasil aksi terlihat di tempatnya.
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var ownerNotice by remember { mutableStateOf<String?>(null) }
    var ownerError by remember { mutableStateOf<String?>(null) }
    var pesertaError by remember { mutableStateOf<String?>(null) }
    var driveNotice by remember { mutableStateOf<String?>(null) }
    var driveError by remember { mutableStateOf<String?>(null) }
    var paketNotice by remember { mutableStateOf<String?>(null) }
    var showWorkGuide by remember { mutableStateOf(false) }
    var guideNotice by remember { mutableStateOf<String?>(null) }
    var migrationNotice by remember { mutableStateOf<String?>(null) }
    var setupNotice by remember { mutableStateOf<String?>(null) }
    var setupError by remember { mutableStateOf<String?>(null) }

    /** Simpan draf lewat jalur yang sama seperti Profil Owner lama.
     *  Mengembalikan pesan error, atau null bila tersimpan. */
    fun saveDraft(): String? {
        val problem = validateWorkspaceDraft(draft)
        if (problem != null) return problem
        val normalized = draft.copy(
            supabaseUrl = TeamStore.normalizeSupabaseUrl(draft.supabaseUrl)
        )
        draft = normalized
        onSaveConfig(normalized)
        return null
    }

    fun memberIds(): Map<String, String> {
        val used = mutableSetOf(draft.owner.memberId.lowercase(Locale.ROOT))
        return participants.associate { account ->
            var candidate = account.workspaceMemberId.trim().lowercase(Locale.ROOT)
                .ifBlank { slug(account.label) }
            if (candidate.isBlank()) candidate = "agent"
            var unique = candidate
            var suffix = 2
            while (unique in used) {
                unique = "$candidate-$suffix"
                suffix++
            }
            used += unique
            account.id to unique
        }
    }

    fun rememberPacket(memberId: String, packet: String) {
        packets = packets + (memberId to packet)
        store.savePackets(packets)
    }

    fun testConnection() {
        val currentToken = deviceToken
        if (currentToken.isNullOrBlank()) {
            statusError = "Perangkat belum terdaftar — selesaikan penyiapan " +
                "(langkah 3) di bawah."
            return
        }
        testing = true
        statusError = null
        scope.launch {
            try {
                val snap = WorkspaceApi.snapshot(config, currentToken)
                val now = java.text.SimpleDateFormat("HH:mm:ss", Locale("id", "ID"))
                    .format(java.util.Date())
                lastSync = "Terhubung — ${snap.members.size} anggota · " +
                    "${snap.messages.size} pesan · $now"
                statusNotice = "Koneksi ke Supabase berhasil."
            } catch (failure: Exception) {
                statusError = WorkspaceApi.friendly(failure)
            } finally {
                testing = false
            }
        }
    }

    /** Langkah 3 penyiapan (dipindah dari Profil Owner lama, alpha.12):
     *  daftarkan perangkat Owner + buat paket agent lewat mm_bootstrap. */
    fun finishSetup() {
        val problem = saveDraft()
        if (problem != null) {
            setupError = problem
            return
        }
        val secret = store.bootstrapSecret(create = false)
        if (secret.isNullOrBlank()) {
            setupError = "Salin dan jalankan SQL penyiapan terlebih dahulu."
            return
        }
        busy = true
        setupError = null
        scope.launch {
            try {
                val ids = memberIds()
                val members = JSONArray()
                participants.forEach { account ->
                    members.put(
                        JSONObject()
                            .put("member_id", ids.getValue(account.id))
                            .put("display_name", account.label)
                            .put("role", account.workspaceRole)
                            .put("color_hex", accentHex(account.accentId))
                    )
                }
                val outcome = WorkspaceApi.bootstrap(
                    draft,
                    secret,
                    members
                )
                store.saveDeviceToken(outcome.deviceToken)
                deviceToken = outcome.deviceToken
                store.clearBootstrapSecret()
                val byMember = outcome.agents.associateBy { it.memberId }
                participants.forEach { account ->
                    val memberId = ids.getValue(account.id)
                    byMember[memberId]?.let { grant ->
                        rememberPacket(
                            memberId,
                            agentPacket(draft, account, grant)
                        )
                    }
                }
                onAccountsChange(
                    accounts.map { account ->
                        val memberId = ids[account.id]
                        if (memberId == null) {
                            account
                        } else {
                            account.copy(
                                workspaceMemberId = memberId,
                                agentSetupStatus = "WAITING_CONFIRMATION"
                            )
                        }
                    }
                )
                setupNotice = "Penyiapan selesai. Salin paket untuk tiap agent."
            } catch (failure: Exception) {
                setupError = WorkspaceApi.friendly(failure)
            } finally {
                busy = false
            }
        }
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.ink
                )
            }
            Text(
                "Kembali",
                color = colors.navy,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PageTitle(
                    dark, "Pengaturan Ruang Kerja",
                    "Semua persiapan Ruang Kerja di satu tempat.",
                    Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Status Ruang Kerja", "Kondisi koneksi saat ini.")
                        SetupRow(
                            dark, "Project URL",
                            config.supabaseUrl.ifBlank { "Belum diisi" }
                        )
                        SetupRow(
                            dark, "Status",
                            when {
                                !config.ready -> "Belum lengkap — isi Project URL " +
                                    "dan publishable key pada kartu Profil " +
                                    "Owner di bawah."
                                !deviceReady -> "Konfigurasi tersimpan — perangkat " +
                                    "belum terdaftar."
                                else -> "Siap — perangkat Owner terdaftar."
                            }
                        )
                        SetupRow(
                            dark, "Perangkat",
                            if (deviceReady) "Terdaftar" else "Belum terdaftar"
                        )
                        SetupRow(
                            dark, "Terakhir tersinkron",
                            lastSync ?: "Belum diuji di sesi ini"
                        )
                        NavyButton(
                            dark,
                            if (testing) "Menguji…" else "Uji koneksi",
                            enabled = config.ready && deviceReady && !testing
                        ) { testConnection() }
                        if (!config.ready || !deviceReady) {
                            Text(
                                "Uji koneksi aktif setelah Project URL + key " +
                                    "terisi dan perangkat terdaftar " +
                                    "(langkah 3 di bawah).",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                        NoticeError(dark, statusNotice, statusError)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Profil Owner",
                            "Identitas Owner dan koneksi Supabase — " +
                                "diatur langsung di sini."
                        )
                        TextFieldBox(
                            dark,
                            draft.owner.callName,
                            { draft = draft.copy(owner = draft.owner.copy(callName = it)) },
                            "Panggilan Owner"
                        )
                        TextFieldBox(
                            dark,
                            draft.owner.displayName,
                            { draft = draft.copy(owner = draft.owner.copy(displayName = it)) },
                            "Nama tampilan"
                        )
                        TextFieldBox(
                            dark,
                            draft.owner.memberId,
                            {
                                draft = draft.copy(
                                    owner = draft.owner.copy(
                                        memberId = it.lowercase(Locale.ROOT).trim()
                                    )
                                )
                            },
                            "ID anggota Owner"
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Aktifkan Ruang Kerja", Modifier.weight(1f), color = colors.ink)
                            Switch(
                                draft.workspaceEnabled,
                                { draft = draft.copy(workspaceEnabled = it) }
                            )
                        }
                        TextFieldBox(
                            dark,
                            draft.workspaceName,
                            { draft = draft.copy(workspaceName = it) },
                            "Nama ruang"
                        )
                        TextFieldBox(
                            dark,
                            draft.supabaseUrl,
                            { draft = draft.copy(supabaseUrl = it) },
                            "Project URL Supabase",
                            keyboardType = KeyboardType.Uri,
                            supporting = "Contoh: https://project-ref.supabase.co"
                        )
                        TextFieldBox(
                            dark,
                            draft.publishableKey,
                            { draft = draft.copy(publishableKey = it) },
                            "Publishable/anon key",
                            password = true,
                            supporting = "Jangan memakai service-role key."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    openUrl(context, "https://supabase.com/dashboard/projects")
                                }
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Dashboard Supabase")
                            }
                        }
                        NavyButton(dark, "Simpan konfigurasi") {
                            val problem = saveDraft()
                            if (problem == null) {
                                ownerError = null
                                ownerNotice = "Konfigurasi tersimpan terenkripsi."
                            } else {
                                ownerNotice = null
                                ownerError = problem
                            }
                        }
                        NoticeError(dark, ownerNotice, ownerError)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Peserta Ruang Kerja",
                            "Agent yang ikut Ruang Kerja."
                        )
                        Text(
                            if (participants.isEmpty()) {
                                "Belum ada peserta terpilih. Nyalakan Ikut Ruang Kerja " +
                                    "pada halaman Akun."
                            } else {
                                "Peserta: " + participants.joinToString { it.label }
                            },
                            color = colors.ink,
                            fontSize = 13.sp
                        )
                        Text(
                            "Paket agent, status, dan Putar token ada di halaman Peserta.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        GhostButton(dark, "Buka Peserta Ruang Kerja") {
                            // Simpan draf dulu (pengaman yang sama seperti
                            // Profil Owner lama) agar paket agent memakai
                            // URL + kunci terbaru.
                            val problem = saveDraft()
                            if (problem == null) {
                                pesertaError = null
                                onOpenParticipants()
                            } else {
                                pesertaError = problem
                            }
                        }
                        NoticeError(dark, null, pesertaError)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Berbagi File (Drive)",
                            "Folder bersama untuk kartu berkas di chat."
                        )
                        TextFieldBox(
                            dark,
                            draft.driveFolderUrl,
                            { draft = draft.copy(driveFolderUrl = it) },
                            "Tautan Folder Drive",
                            keyboardType = KeyboardType.Uri,
                            supporting = "Contoh: " +
                                "https://drive.google.com/drive/folders/<id folder>"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Simpan tautan") {
                                    if (draft.driveFolderUrl.isNotBlank() &&
                                        TeamStore.driveFolderId(draft.driveFolderUrl) == null
                                    ) {
                                        driveNotice = null
                                        driveError = "Tautan Folder Drive tidak " +
                                            "dikenali. Tempel tautan folder " +
                                            "Drive, contoh: " +
                                            "https://drive.google.com/drive/" +
                                            "folders/<id folder>."
                                    } else {
                                        val problem = saveDraft()
                                        if (problem == null) {
                                            driveError = null
                                            driveNotice = "Tautan Folder Drive " +
                                                "tersimpan terenkripsi."
                                        } else {
                                            driveNotice = null
                                            driveError = problem
                                        }
                                    }
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Uji folder") {
                                    val folderUrl =
                                        TeamStore.driveFolderWebUrl(draft.driveFolderUrl)
                                    if (folderUrl == null) {
                                        driveNotice = null
                                        driveError = "Tempel tautan folder Drive " +
                                            "terlebih dahulu."
                                    } else {
                                        openUrl(context, folderUrl)
                                        driveError = null
                                        driveNotice = "Folder Drive dibuka untuk diuji."
                                    }
                                }
                            }
                        }
                        GhostButton(dark, "Buka folder Drive") {
                            val folderUrl =
                                TeamStore.driveFolderWebUrl(draft.driveFolderUrl)
                            if (folderUrl == null) {
                                driveNotice = null
                                driveError = "Tempel tautan folder Drive " +
                                    "terlebih dahulu."
                            } else {
                                openUrl(context, folderUrl)
                            }
                        }
                        Text(
                            "Berkas yang dilampirkan di Ruang Kerja langsung " +
                                "terunggah ke folder ini (izin Google Drive " +
                                "diminta sekali). Folder harus dibagikan " +
                                "sebagai Editor ke akun yang " +
                                "dipakai agent, supaya mereka juga bisa mengunggah.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        NoticeError(dark, driveNotice, driveError)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Paket agent",
                            "Salin paket tiap agent, tempel sekali ke chat agent."
                        )
                        if (participants.isEmpty()) {
                            Text(
                                "Belum ada peserta terpilih.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                        } else {
                            val ids = memberIds()
                            participants.forEach { account ->
                                val packet = packets[ids[account.id]]
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(
                                        account.initials,
                                        accentColor(account.accentId),
                                        40
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            account.label,
                                            color = colors.ink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            account.workspaceRole,
                                            color = colors.muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (packet != null) {
                                        Button(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(packet))
                                                paketNotice = "Paket ${account.label} tersalin."
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.navy,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Text("Salin paket", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Text(
                                            "Belum ada paket",
                                            color = colors.muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                        NoticeError(dark, paketNotice, null)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Panduan agent",
                            "Aturan kerja yang otomatis masuk ke paket " +
                                "setiap agent."
                        )
                        Text(
                            "Setiap paket agent memuat aturan kerja Ruang " +
                                "Kerja: keputusan wajib lewat persetujuan/" +
                                "pilihan backend, langkah tugas dibuat dan " +
                                "dicentang otomatis, @mention, kartu berkas " +
                                "Drive, heartbeat, satu tugas satu " +
                                "penanggung jawab, dan laporan progres. " +
                                "Agent pengguna baru langsung bekerja " +
                                "dengan cara yang sama.",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                GhostButton(
                                    dark,
                                    if (showWorkGuide) {
                                        "Tutup panduan"
                                    } else {
                                        "Lihat panduan"
                                    }
                                ) { showWorkGuide = !showWorkGuide }
                            }
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Salin panduan") {
                                    clipboard.setText(
                                        AnnotatedString(WORKSPACE_WORK_RULES)
                                    )
                                    guideNotice = "Panduan agent tersalin."
                                }
                            }
                        }
                        if (showWorkGuide) {
                            Text(
                                WORKSPACE_WORK_RULES,
                                color = colors.ink,
                                fontSize = 12.5.sp
                            )
                        }
                        NoticeError(dark, guideNotice, null)
                    }
                }
            }
            item {
                // v4.0.4: batas karakter pesan + SQL migrasi singkat,
                // agar setiap pengguna bisa mengatur backend-nya
                // sendiri kapan saja tanpa mencari catatan rilis.
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Batas karakter pesan: 100.000",
                            "Satu pesan Ruang Kerja maksimal 100.000 " +
                                "karakter."
                        )
                        Text(
                            "Backend yang dibuat sebelum v4.0.4 masih " +
                                "berbatas 2.000 karakter. Untuk " +
                                "menaikkannya, salin SQL migrasi singkat " +
                                "di bawah ini, tempel di Supabase SQL " +
                                "Editor proyek Anda, lalu jalankan " +
                                "(Run) satu kali. Aman dijalankan ulang " +
                                "dan tidak menghapus data. Instalasi " +
                                "baru tidak perlu langkah ini.",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        Text(
                            MESSAGE_LIMIT_MIGRATION_SQL,
                            color = colors.ink,
                            fontSize = 11.5.sp
                        )
                        GhostButton(dark, "Salin SQL migrasi") {
                            clipboard.setText(
                                AnnotatedString(MESSAGE_LIMIT_MIGRATION_SQL)
                            )
                            migrationNotice = "SQL migrasi tersalin."
                        }
                        NoticeError(dark, migrationNotice, null)
                    }
                }
            }
            item {
                // v4.0.5: penanda kehadiran + aktivitas agent; SQL
                // migrasi singkat agar backend lama ikut mengirim
                // status_text pada snapshot.
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Penanda kehadiran & aktivitas agent",
                            "Titik hijau pada tumpukan profil. " +
                                "Sesudah Anda mengirim pesan, " +
                                "gelembung di atas kotak tulis " +
                                "menunjukkan tahapnya: pesan " +
                                "disampaikan, agent mulai memeriksa, " +
                                "lalu mulai mengetik."
                        )
                        Text(
                            "Backend yang dibuat sebelum v4.0.5 belum " +
                                "mengirim status aktivitas agent ke " +
                                "aplikasi. Untuk mengaktifkannya, salin " +
                                "SQL migrasi singkat di bawah ini, " +
                                "tempel di Supabase SQL Editor proyek " +
                                "Anda, lalu jalankan (Run) satu kali. " +
                                "Aman dijalankan ulang dan tidak " +
                                "menghapus data. Instalasi baru tidak " +
                                "perlu langkah ini.",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        Text(
                            PRESENCE_MIGRATION_SQL,
                            color = colors.ink,
                            fontSize = 11.5.sp
                        )
                        GhostButton(dark, "Salin SQL migrasi kehadiran") {
                            clipboard.setText(
                                AnnotatedString(PRESENCE_MIGRATION_SQL)
                            )
                            migrationNotice = "SQL migrasi kehadiran tersalin."
                        }
                        NoticeError(dark, migrationNotice, null)
                    }
                }
            }
            item {
                NovuCard(dark, fill = colors.lightBlue) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Penyiapan backend",
                            "SQL dijalankan satu kali di proyek Supabase Anda. " +
                                "Tidak perlu layanan tambahan."
                        )
                        if (participants.isEmpty()) {
                            Text(
                                "Belum ada peserta terpilih. Nyalakan Ikut Ruang Kerja " +
                                    "pada halaman Akun bila agent akan bergabung.",
                                color = colors.ink,
                                fontSize = 13.sp
                            )
                        } else {
                            Text(
                                "Peserta: " + participants.joinToString { it.label },
                                color = colors.ink,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            if (deviceReady) {
                                "Penyiapan selesai — perangkat Owner sudah " +
                                    "terdaftar di Ruang Kerja ini."
                            } else {
                                "Belum selesai — salin dan jalankan SQL di " +
                                    "bawah, lalu selesaikan penyiapan (langkah 3)."
                            },
                            color = colors.ink,
                            fontSize = 13.sp
                        )
                        GhostButton(dark, "1. Salin SQL penyiapan") {
                            val problem = saveDraft()
                            if (problem != null) {
                                setupNotice = null
                                setupError = problem
                            } else {
                                val sql = buildSetupSql(context, store)
                                if (sql == null) {
                                    setupNotice = null
                                    setupError = "SQL penyiapan tidak dapat " +
                                        "dibangun lengkap. Coba lagi."
                                } else if (copyCompleteText(
                                        context, "SQL penyiapan Muse Multi RH Tech", sql
                                    )
                                ) {
                                    setupError = null
                                    setupNotice = "SQL tersalin lengkap: " +
                                        formatCountId(setupSqlLineCount(sql)) +
                                        " baris. Tempel di SQL Editor lalu " +
                                        "jalankan; baris terakhirnya pesan " +
                                        "\"backend siap\"."
                                } else {
                                    setupNotice = null
                                    setupError = "Clipboard memotong SQL. " +
                                        "Pakai tombol Simpan berkas SQL di " +
                                        "bawah, lalu salin dari berkas itu."
                                }
                            }
                        }
                        GhostButton(dark, "Simpan berkas SQL ke Unduhan") {
                            val problem = saveDraft()
                            if (problem != null) {
                                setupNotice = null
                                setupError = problem
                            } else {
                                val sql = buildSetupSql(context, store)
                                val saved = sql?.let { saveSetupSqlFile(context, it) }
                                if (sql == null || saved == null) {
                                    setupNotice = null
                                    setupError = "Berkas SQL tidak dapat disimpan."
                                } else {
                                    setupError = null
                                    setupNotice = "Berkas $saved tersimpan di " +
                                        "Unduhan (" +
                                        formatCountId(setupSqlLineCount(sql)) +
                                        " baris lengkap)."
                                }
                            }
                        }
                        GhostButton(dark, "2. Buka SQL Editor Supabase") {
                            val ref = projectRef(draft.supabaseUrl)
                            openUrl(
                                context,
                                if (ref == null) {
                                    "https://supabase.com/dashboard/projects"
                                } else {
                                    "https://supabase.com/dashboard/project/$ref/sql/new"
                                }
                            )
                        }
                        NavyButton(
                            dark,
                            if (busy) "Menyiapkan…" else "3. Selesaikan penyiapan",
                            enabled = !busy
                        ) { finishSetup() }
                        if (deviceReady) {
                            Text(
                                "Perangkat Owner sudah terdaftar di Ruang Kerja ini.",
                                color = colors.green,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        NoticeError(dark, setupNotice, setupError)
                    }
                }
            }
        }
    }
}

/** Halaman Peserta Ruang Kerja (alpha.17, tampilan v3).
 *  Menyalakan toggle langsung membuat/mengaktifkan anggota + tokennya
 *  lewat mm_upsert_agent. Paket dibuat otomatis dari Profil Owner;
 *  Bos menyalin dan menempelkannya SATU KALI ke chat agent.
 *  Status: "Paket siap" / "Paket sudah ditempel" / "Terhubung". */
@Composable
fun ParticipantsScreen(
    dark: Boolean,
    store: TeamStore,
    accounts: List<MuseAccount>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onAccountsChange: (List<MuseAccount>) -> Unit
) {
    val colors = palette(dark)
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var packets by remember { mutableStateOf(store.packets()) }
    var deviceReady by remember { mutableStateOf(store.deviceToken() != null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastActiveByMember by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var refreshTick by remember { mutableStateOf(0) }

    fun memberIdsFor(list: List<MuseAccount>): Map<String, String> {
        val used = mutableSetOf(config.owner.memberId.lowercase(Locale.ROOT))
        return list.associate { account ->
            var candidate = account.workspaceMemberId.trim().lowercase(Locale.ROOT)
                .ifBlank { slug(account.label) }
            if (candidate.isBlank()) candidate = "agent"
            var unique = candidate
            var suffix = 2
            while (unique in used) {
                unique = "$candidate-$suffix"
                suffix++
            }
            used += unique
            account.id to unique
        }
    }

    fun rememberPacket(memberId: String, packet: String) {
        packets = packets + (memberId to packet)
        store.savePackets(packets)
    }

    fun loadActivity() {
        deviceReady = store.deviceToken() != null
        val token = store.deviceToken() ?: return
        scope.launch {
            runCatching {
                val snap = WorkspaceApi.snapshot(config, token)
                lastActiveByMember = snap.members.associate { it.id to it.lastActiveAt }
            }
        }
    }

    LaunchedEffect(refreshTick) { loadActivity() }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.ink
                )
            }
            Text(
                "Kembali ke Pengaturan Ruang Kerja",
                color = colors.navy,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        PageTitle(
                            dark, "Peserta", "Paket agent otomatis",
                            Modifier.padding(vertical = 8.dp)
                        )
                    }
                    OutlinedButton(onClick = { refreshTick++ }) {
                        Text("Muat ulang status", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Text(
                    "Pilih agent untuk ikut Ruang Kerja. Paketnya dibuat otomatis " +
                        "dari Pengaturan Ruang Kerja — agent tidak perlu " +
                        "lagi meminta URL, kunci, atau token.",
                    color = colors.muted,
                    fontSize = 13.sp
                )
            }
            if (accounts.isEmpty()) {
                item {
                    NovuCard(dark) {
                        Text(
                            "Belum ada akun. Tambahkan akun di halaman Akun.",
                            color = colors.ink
                        )
                    }
                }
            }
            items(accounts, key = { it.id }) { account ->
                val memberId = memberIdsFor(accounts)[account.id] ?: slug(account.label)
                val packet = packets[memberId]
                val lastActive = lastActiveByMember[memberId].orEmpty()
                val status = when {
                    !account.workspaceEnabled -> "Belum ikut" to colors.muted
                    packet == null -> "Belum ada paket" to colors.muted
                    lastActive.isBlank() -> "Paket siap" to colors.navy
                    WorkspaceApi.isRecentlyActive(lastActive) -> "Terhubung" to colors.green
                    else -> "Paket sudah ditempel" to colors.green
                }
                val statusDetail = when {
                    !account.workspaceEnabled -> ""
                    packet == null -> ""
                    lastActive.isBlank() ->
                        "Salin & tempel sekali ke chat ${account.label}."
                    WorkspaceApi.isRecentlyActive(lastActive) ->
                        "Aktif " + WorkspaceApi.lastActiveText(lastActive)
                    else ->
                        "Terakhir aktif " + WorkspaceApi.lastActiveText(lastActive)
                }
                val accent = accentColor(account.accentId)
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(account.initials, accent, 48)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    account.label,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    maxLines = 1
                                )
                                Text(
                                    "$memberId • ${account.workspaceRole}",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Ikut Ruang Kerja",
                                    color = colors.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Pill(
                                    dark, status.first,
                                    fill = status.second.copy(alpha = 0.16f),
                                    ink = status.second
                                )
                                if (statusDetail.isNotBlank()) {
                                    Text(
                                        statusDetail,
                                        color = colors.muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Switch(
                                checked = account.workspaceEnabled,
                                enabled = !busy,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = accent,
                                    checkedThumbColor = Color.White
                                ),
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        val token = store.deviceToken()
                                        if (token == null) {
                                            error = "Selesaikan penyiapan di " +
                                                "Pengaturan Ruang Kerja " +
                                                "terlebih dahulu."
                                            return@Switch
                                        }
                                        if (!config.ready) {
                                            error = "Lengkapi Project URL dan " +
                                                "publishable key di Pengaturan " +
                                                "Ruang Kerja."
                                            return@Switch
                                        }
                                        busy = true
                                        error = null
                                        scope.launch {
                                            try {
                                                val grant = WorkspaceApi.upsertAgent(
                                                    config,
                                                    token,
                                                    memberId,
                                                    account.label,
                                                    account.workspaceRole,
                                                    accentHex(account.accentId)
                                                )
                                                rememberPacket(
                                                    memberId,
                                                    agentPacket(config, account, grant)
                                                )
                                                onAccountsChange(
                                                    accounts.map {
                                                        if (it.id == account.id) {
                                                            it.copy(
                                                                workspaceMemberId = memberId,
                                                                agentSetupStatus =
                                                                    "WAITING_CONFIRMATION"
                                                            )
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                )
                                                notice = "Paket ${account.label} siap " +
                                                    "disalin. Tempel sekali ke chat " +
                                                    "${account.label}."
                                            } catch (failure: Exception) {
                                                error = WorkspaceApi.friendly(failure)
                                            } finally {
                                                busy = false
                                            }
                                        }
                                    } else {
                                        onAccountsChange(
                                            accounts.map {
                                                if (it.id == account.id) {
                                                    it.copy(workspaceEnabled = false)
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    }
                                }
                            )
                        }
                        if (packet != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(packet))
                                        notice = "Paket ${account.label} tersalin."
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.navy,
                                        contentColor = Color.White
                                    )
                                ) { Text("Salin paket", fontWeight = FontWeight.Bold) }
                                TextButton(
                                    enabled = !busy && deviceReady,
                                    onClick = {
                                        val token = store.deviceToken()
                                        if (token == null) {
                                            error = "Selesaikan penyiapan di " +
                                                "Pengaturan Ruang Kerja " +
                                                "terlebih dahulu."
                                            return@TextButton
                                        }
                                        busy = true
                                        error = null
                                        scope.launch {
                                            try {
                                                val grant = WorkspaceApi.upsertAgent(
                                                    config,
                                                    token,
                                                    memberId,
                                                    account.label,
                                                    account.workspaceRole,
                                                    accentHex(account.accentId)
                                                )
                                                rememberPacket(
                                                    memberId,
                                                    agentPacket(config, account, grant)
                                                )
                                                onAccountsChange(
                                                    accounts.map {
                                                        if (it.id == account.id) {
                                                            it.copy(
                                                                agentSetupStatus =
                                                                    "WAITING_CONFIRMATION"
                                                            )
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                )
                                                notice = "Token ${account.label} sudah diputar. " +
                                                    "Token lama tidak berlaku lagi. Salin paket " +
                                                    "baru dan tempel sekali ke chat " +
                                                    "${account.label}."
                                            } catch (failure: Exception) {
                                                error = WorkspaceApi.friendly(failure)
                                            } finally {
                                                busy = false
                                            }
                                        }
                                    }
                                ) { Text("Putar token", fontWeight = FontWeight.Bold) }
                            }
                        }
                        if (!deviceReady) {
                            Text(
                                "Selesaikan penyiapan di Pengaturan " +
                                    "Ruang Kerja untuk membuat paket.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            item {
                NovuCard(dark, fill = colors.softAmber) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Aplikasi tidak bisa mengirim paket langsung ke akun " +
                                "Muse agent lain. Salin paketnya dan tempel sekali " +
                                "ke chat agent — setelah itu agent tidak perlu " +
                                "meminta URL, kunci, atau token lagi.",
                            color = colors.ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(
                            "URL & kunci proyek diambil otomatis dari " +
                                "Pengaturan Ruang Kerja, jadi kunci yang " +
                                "diterima agent selalu sama dengan kunci " +
                                "di sana.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            notice?.let { text ->
                item {
                    NovuCard(dark, fill = colors.lightBlue) {
                        Text(text, color = colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            error?.let { text ->
                item {
                    NovuCard(dark) {
                        Text(text, color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountDialog(
    dark: Boolean,
    title: String,
    initial: MuseAccount,
    onDismiss: () -> Unit,
    onSave: (MuseAccount) -> Unit
) {
    var label by remember(initial.id) { mutableStateOf(initial.label) }
    var avatar by remember(initial.id) { mutableStateOf(initial.avatarText) }
    var memberId by remember(initial.id) { mutableStateOf(initial.workspaceMemberId) }
    var role by remember(initial.id) { mutableStateOf(initial.workspaceRole) }
    var accent by remember(initial.id) { mutableStateOf(initial.accentId) }
    var participant by remember(initial.id) { mutableStateOf(initial.workspaceEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(max = 520.dp)
            ) {
                item { TextFieldBox(dark, label, { label = it }, "Nama akun") }
                item {
                    TextFieldBox(
                        dark, avatar, { avatar = it.take(2) },
                        "Inisial avatar (opsional)"
                    )
                }
                item {
                    Text("Warna", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accentChoices) { (id, name) ->
                            FilterChip(
                                selected = accent == id,
                                onClick = { accent = id },
                                label = { Text(name) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(accentColor(id))
                                    )
                                }
                            )
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ikut Ruang Kerja", Modifier.weight(1f))
                        Switch(participant, { participant = it })
                    }
                }
                item {
                    TextFieldBox(
                        dark, memberId,
                        { memberId = it.lowercase(Locale.ROOT).trim() },
                        "ID anggota (opsional)",
                        supporting = "Kosongkan untuk dibuat dari nama akun."
                    )
                }
                item { TextFieldBox(dark, role, { role = it }, "Peran di Ruang Kerja") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = label.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            label = label.trim(),
                            avatarText = avatar.trim(),
                            accentId = accent,
                            workspaceEnabled = participant,
                            workspaceMemberId = memberId.trim(),
                            workspaceRole = role.trim().ifBlank { "Agent" }
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/** Layar detail agent v3.0.0-alpha.2 (gaya layar detail referensi):
 *  nama besar, peran, bilah kuota Weekly + Additional, pil status,
 *  durasi sesi (tampil saja), aksi Kelola, dan SATU tombol navy besar
 *  "Buka". Toggle "Ikut Ruang Kerja" di sini sama dengan di Peserta.
 *  Kontrol sesi (Bebaskan/Reset sesi/Tutup) TIDAK ada di sini lagi —
 *  semuanya pindah ke tab Sesi (satu fungsi, satu tempat). */
@Composable
fun AccountDetailScreen(
    dark: Boolean,
    store: TeamStore,
    account: MuseAccount,
    accounts: List<MuseAccount>,
    config: WorkspaceRecord,
    warm: Boolean,
    multiProfileSupported: Boolean,
    onBack: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAccountsChange: (List<MuseAccount>) -> Unit,
    onOpenParticipants: () -> Unit,
    onDeleteAccount: (MuseAccount) -> Unit,
    onPickAvatarPhoto: (MuseAccount) -> Unit
) {
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val accent = accentColor(account.accentId)
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var packets by remember { mutableStateOf(store.packets()) }

    fun memberIdFor(): String {
        var candidate = account.workspaceMemberId.trim().lowercase(Locale.ROOT)
            .ifBlank { slug(account.label) }
        if (candidate.isBlank()) candidate = "agent"
        val used = mutableSetOf(config.owner.memberId.lowercase(Locale.ROOT))
        accounts.filter { it.id != account.id }.forEach { other ->
            used += other.workspaceMemberId.trim().lowercase(Locale.ROOT)
                .ifBlank { slug(other.label) }
        }
        var unique = candidate
        var suffix = 2
        while (unique in used) {
            unique = "$candidate-$suffix"
            suffix++
        }
        return unique
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.ink
                )
            }
            Text(
                "Kembali",
                color = colors.navy,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clickable { onPickAvatarPhoto(account) }) {
                        AvatarBadge(account.initials, accent, 72)
                    }
                    Text(
                        account.label,
                        color = colors.ink,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(account.workspaceRole, color = colors.muted, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(
                            dark,
                            when {
                                warm -> "Online"
                                account.openCount > 0 -> "Pernah dibuka"
                                else -> "Baru"
                            },
                            fill = when {
                                warm -> colors.softGreen
                                account.openCount > 0 -> colors.lightBlue
                                else -> colors.softAmber
                            },
                            ink = when {
                                warm -> colors.green
                                account.openCount > 0 -> colors.navy
                                else -> colors.amber
                            }
                        )
                        if (multiProfileSupported) {
                            Pill(dark, "Cookie aman", colors.softGreen, colors.green)
                        }
                        if (account.panelApprovals > 0) {
                            Pill(
                                dark, "Approval ${account.panelApprovals}",
                                colors.softAmber, colors.amber
                            )
                        }
                        if (account.panelScheduled > 0) {
                            Pill(
                                dark, "Terjadwal ${account.panelScheduled}",
                                colors.lightBlue, colors.navy
                            )
                        }
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Kuota")
                        if (account.weeklyQuotaPercent >= 0) {
                            QuotaBar(
                                dark, "Weekly",
                                account.weeklyQuotaPercent,
                                account.quotaResetText.ifBlank { null }
                            )
                            if (account.additionalQuotaPercent >= 0) {
                                QuotaBar(
                                    dark, "Additional (permanen)",
                                    account.additionalQuotaPercent
                                )
                            } else {
                                Text(
                                    "Additional belum terukur.",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            if (account.planName.isNotBlank()) {
                                Text(
                                    "Paket: ${account.planName}",
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                "Terakhir diukur: " +
                                    if (account.quotaMeasuredAtEpochMs > 0) {
                                        java.text.SimpleDateFormat(
                                            "dd MMM, HH:mm",
                                            Locale("id", "ID")
                                        ).format(
                                            java.util.Date(account.quotaMeasuredAtEpochMs)
                                        )
                                    } else {
                                        "-"
                                    },
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        } else {
                            Text(
                                "Kuota belum diukur — buka akun untuk mengukur.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(dark, "Sesi")
                        Text(
                            "${account.openCount}x dibuka • ${account.lastOpenedText}",
                            color = colors.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Total durasi sesi: " +
                                formatSessionDuration(account.totalSessionSeconds),
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        Text(
                            if (warm) {
                                "WebView akun ini sedang hangat di memori."
                            } else {
                                "WebView akun ini tidak sedang hangat."
                            },
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        Text(
                            "Kelola sesi (Bebaskan / Reset / Tutup) ada di " +
                                "tab Sesi.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Ruang Kerja",
                            "Satu sakelar ini sama dengan sakelar di Peserta."
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Ikut Ruang Kerja",
                                    color = colors.ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (account.workspaceEnabled) {
                                        "Peserta • ${account.workspaceRole}"
                                    } else {
                                        "Belum dipilih sebagai peserta"
                                    },
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Switch(
                                checked = account.workspaceEnabled,
                                enabled = !busy,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = accent,
                                    checkedThumbColor = Color.White
                                ),
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        val token = store.deviceToken()
                                        if (token == null || !config.ready) {
                                            error = "Selesaikan penyiapan di " +
                                                "Pengaturan Ruang Kerja " +
                                                "terlebih dahulu."
                                            return@Switch
                                        }
                                        busy = true
                                        error = null
                                        scope.launch {
                                            try {
                                                val memberId = memberIdFor()
                                                val grant = WorkspaceApi.upsertAgent(
                                                    config,
                                                    token,
                                                    memberId,
                                                    account.label,
                                                    account.workspaceRole,
                                                    accentHex(account.accentId)
                                                )
                                                val packet = agentPacket(config, account, grant)
                                                packets = packets + (memberId to packet)
                                                store.savePackets(packets)
                                                onAccountsChange(
                                                    accounts.map {
                                                        if (it.id == account.id) {
                                                            it.copy(
                                                                workspaceEnabled = true,
                                                                workspaceMemberId = memberId,
                                                                agentSetupStatus =
                                                                    "WAITING_CONFIRMATION"
                                                            )
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                )
                                                notice = "Paket ${account.label} siap. " +
                                                    "Salin dari Peserta dan tempel sekali " +
                                                    "ke chat ${account.label}."
                                            } catch (failure: Exception) {
                                                error = WorkspaceApi.friendly(failure)
                                            } finally {
                                                busy = false
                                            }
                                        }
                                    } else {
                                        onAccountsChange(
                                            accounts.map {
                                                if (it.id == account.id) {
                                                    it.copy(workspaceEnabled = false)
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    }
                                }
                            )
                        }
                        GhostButton(dark, "Kelola semua peserta") { onOpenParticipants() }
                        Text(
                            "ID anggota: " +
                                account.workspaceMemberId.ifBlank { "(belum dibuat)" },
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Kelola")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Avatar / Nama") { editing = true }
                            }
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Hapus akun") { deleting = true }
                            }
                        }
                        if (packets[account.workspaceMemberId] != null) {
                            GhostButton(dark, "Salin paket agent") {
                                clipboard.setText(
                                    AnnotatedString(
                                        packets.getValue(account.workspaceMemberId)
                                    )
                                )
                                notice = "Paket ${account.label} tersalin."
                            }
                        }
                    }
                }
            }
            notice?.let { text ->
                item {
                    NovuCard(dark, fill = colors.lightBlue) {
                        Text(text, color = colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            error?.let { text ->
                item {
                    NovuCard(dark) {
                        Text(text, color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                NavyButton(dark, "Buka ${account.label}") { onOpenAccount(account) }
            }
        }
    }

    if (editing) {
        AccountDialog(
            dark = dark,
            title = "Ubah akun",
            initial = account,
            onDismiss = { editing = false },
            onSave = { updated ->
                onAccountsChange(accounts.map { if (it.id == updated.id) updated else it })
                editing = false
            }
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Hapus akun?") },
            text = {
                Text("Akun ${account.label} dan profil WebView-nya akan dihapus dari aplikasi.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAccount(account)
                        deleting = false
                        onBack()
                    }
                ) { Text("Hapus", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) { Text("Batal") }
            }
        )
    }
}
