package id.rhtech.musemulti

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.rhtech.musemulti.ui.HomeTab
import id.rhtech.musemulti.ui.MuseAccount
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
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
 * Profil Owner (setup SQL-only, registrasi perangkat, mode kompatibel,
 * Drive, paket agent), Peserta (paket otomatis + Putar token), dan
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

/** Parse ukuran seperti "2,4 MB", "512 KB", atau angka byte polos.
 *  Mengembalikan null bila kosong, -1 bila tidak dikenali. */
private fun parseFileSizeBytes(value: String): Long? {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return null
    val match = Regex(
        "^([0-9]+(?:[,.][0-9]+)?)\\s*(b|kb|mb|gb|byte|bytes)?$",
        RegexOption.IGNORE_CASE
    ).matchEntire(trimmed) ?: return -1L
    val number = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return -1L
    val multiplier = when (match.groupValues[2].lowercase(Locale.ROOT)) {
        "", "b", "byte", "bytes" -> 1L
        "kb" -> 1024L
        "mb" -> 1024L * 1024L
        "gb" -> 1024L * 1024L * 1024L
        else -> return -1L
    }
    return (number * multiplier).toLong()
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/** Bangun SQL penyiapan dari aset + hash rahasia bootstrap (SATU
 *  implementasi, dipakai Profil Owner dan Pengaturan Ruang Kerja —
 *  v3.0.0-alpha.11). Null bila rahasia tidak dapat dibuat. */
private fun buildSetupSql(context: android.content.Context, store: TeamStore): String? {
    val secret = store.bootstrapSecret(create = true) ?: return null
    return context.assets.open("supabase_setup.sql")
        .bufferedReader().use { it.readText() }
        .replace("__BOOTSTRAP_HASH__", TeamStore.sha256Hex(secret))
}

private fun agentPacket(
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
    Folder Drive bersama: ${config.driveFolderUrl.ifBlank { "(belum diisi di Profil Owner)" }}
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
""".trimIndent()

/** Arahan saat ikon anggota diketuk: buka akunnya, atau jelaskan kenapa belum bisa. */
private data class MemberOpenPrompt(
    val title: String,
    val message: String,
    val account: MuseAccount? = null
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    dark: Boolean,
    store: TeamStore,
    config: WorkspaceRecord,
    accounts: List<MuseAccount>,
    onOpenOwner: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    // Gerigi kecil "Pengaturan Ruang Kerja" (v3.0.0-alpha.11): membuka
    // halaman persiapan Ruang Kerja; terlihat juga saat belum
    // terkonfigurasi (justru untuk persiapan).
    onOpenWorkspaceSettings: () -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Ruang Kerja", onOpenOwner, onOpenWorkspaceSettings)
        return
    }
    val context = LocalContext.current
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val driveFolderId = remember(config.driveFolderUrl) {
        TeamStore.driveFolderId(config.driveFolderUrl)
    }
    // Kartu berkas Drive tidak didukung skema bridge lama.
    val driveEnabled = driveFolderId != null && !config.legacyCompatibilityMode
    var showFileDialog by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<SnapshotRecord?>(null) }
    var approvals by remember { mutableStateOf<List<ApprovalRecord>>(emptyList()) }
    var choiceSets by remember { mutableStateOf<List<ChoiceSetRecord>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var busyDecision by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var decidingApproval by remember { mutableStateOf<Pair<ApprovalRecord, String>?>(null) }
    var decisionNote by remember { mutableStateOf("") }
    var decidingChoice by remember {
        mutableStateOf<Pair<ChoiceSetRecord, ChoiceOptionRecord>?>(null)
    }
    var memberPrompt by remember { mutableStateOf<MemberOpenPrompt?>(null) }
    var sectionsExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()

    suspend fun refresh() {
        try {
            snapshot = WorkspaceApi.snapshot(config, token)
            approvals = WorkspaceApi.approvals(config, token)
            choiceSets = WorkspaceApi.choiceSets(config, token)
            error = null
        } catch (failure: Exception) {
            error = WorkspaceApi.friendly(failure)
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

    LaunchedEffect(config, token) {
        while (true) {
            refresh()
            delay(5_000)
        }
    }
    val visible = snapshot?.messages
        ?.filterNot { it.id in (snapshot?.retractedIds ?: emptySet()) }
        .orEmpty()
    LaunchedEffect(visible.lastOrNull()?.id) {
        if (visible.isNotEmpty()) listState.animateScrollToItem(visible.lastIndex)
    }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(
            dark,
            "Ruang Kerja",
            snapshot?.members?.takeIf { it.isNotEmpty() }
                ?.let { "${it.size} agent · terhubung" }
                ?: "Obrolan tim",
            actions = {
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
        )
        snapshot?.members?.takeIf { it.isNotEmpty() }?.let { members ->
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(members, key = { it.id }) { member ->
                    Box(
                        Modifier.combinedClickable(
                            onClick = { openMember(member) },
                            onLongClick = {
                                draft = (draft.trimEnd() + " @${member.id} ").trimStart()
                            }
                        )
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { openMember(member) },
                            label = { Text("@${member.id}") },
                            leadingIcon = {
                                Box(
                                    Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(
                                            parseHexColor(member.colorHex, colors.navy)
                                        )
                                )
                            }
                        )
                    }
                }
            }
        }
        if (snapshot == null && error == null) {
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
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (config.legacyCompatibilityMode) {
                        item {
                            NovuCard(dark, fill = colors.softAmber) {
                                Text(
                                    "Mode kompatibel aktif: membaca tabel bridge lama. " +
                                        "Persetujuan, Pilihan, dan kartu berkas Drive " +
                                        "tidak tersedia di mode lama.",
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (visible.isEmpty()) {
                        item {
                            NovuCard(dark) {
                                Text(
                                    "Belum ada pesan. Mulai percakapan tim di sini.",
                                    color = colors.muted
                                )
                            }
                        }
                    }
                    items(visible, key = { it.id }) { message ->
                        val member = snapshot?.members?.firstOrNull { it.id == message.memberId }
                        val mine = message.memberId == config.owner.memberId
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            if (!mine) {
                                Box(
                                    Modifier.combinedClickable(
                                        onClick = { member?.let { openMember(it) } },
                                        onLongClick = {
                                            draft = (draft.trimEnd() + " @${message.memberId} ").trimStart()
                                        }
                                    )
                                ) {
                                    AvatarBadge(
                                        (member?.displayName ?: message.memberId).take(1)
                                            .uppercase(),
                                        parseHexColor(member?.colorHex ?: "", colors.navy),
                                        36
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(if (mine) 0.84f else 0.78f),
                                shape = RoundedCornerShape(18.dp),
                                color = if (mine) colors.navyCard else colors.card,
                                contentColor = if (mine) Color.White else colors.ink,
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            if (mine) {
                                                config.owner.callName
                                            } else {
                                                member?.displayName ?: message.memberId
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = if (mine) Color.White else colors.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (mine) {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        try {
                                                            WorkspaceApi.retract(
                                                                config,
                                                                token,
                                                                message.id
                                                            )
                                                            refresh()
                                                        } catch (failure: Exception) {
                                                            error = WorkspaceApi.friendly(failure)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "Tarik pesan",
                                                    tint = colors.accentBlue,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        message.body,
                                        color = if (mine) Color.White else colors.ink
                                    )
                                    if (message.fileUrl.isNotBlank()) {
                                        FileCard(
                                            dark = dark,
                                            message = message,
                                            onOpen = { openUrl(context, message.fileUrl) }
                                        )
                                    }
                                    Text(
                                        WorkspaceApi.messageTime(message.createdAt),
                                        color = if (mine) {
                                            Color.White.copy(alpha = 0.7f)
                                        } else {
                                            colors.muted
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    error?.let { text ->
                        item { Text(text, color = colors.red, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
        val pendingApprovals = approvals.filter { it.status == "pending" }
        val sortedApprovals = approvals.sortedWith(
            compareByDescending<ApprovalRecord> { it.status == "pending" }
                .thenByDescending { it.id }
        )
        val members = snapshot?.members.orEmpty()
        if (approvals.isNotEmpty() || choiceSets.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pendingApprovals.isNotEmpty()) {
                    Box(Modifier.weight(1f)) {
                        NovuCard(dark, fill = colors.softAmber, onClick = {
                            sectionsExpanded = !sectionsExpanded
                        }) {
                            Text(
                                "Persetujuan menunggu • ${pendingApprovals.size}",
                                color = colors.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                } else if (approvals.isNotEmpty()) {
                    Box(Modifier.weight(1f)) {
                        NovuCard(dark, fill = colors.softAmber, onClick = {
                            sectionsExpanded = !sectionsExpanded
                        }) {
                            Text(
                                "Persetujuan • ${approvals.size}",
                                color = colors.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (choiceSets.isNotEmpty()) {
                    Box(Modifier.weight(1f)) {
                        NovuCard(dark, fill = colors.lightBlue, onClick = {
                            sectionsExpanded = !sectionsExpanded
                        }) {
                            Text(
                                "Pilihan untuk Bos • ${choiceSets.size}",
                                color = colors.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { sectionsExpanded = !sectionsExpanded },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (sectionsExpanded) Icons.Filled.ExpandLess
                        else Icons.Filled.ExpandMore,
                        contentDescription = if (sectionsExpanded) "Tutup" else "Buka",
                        tint = colors.ink
                    )
                }
            }
            if (sectionsExpanded) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .background(colors.canvas)
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sortedApprovals, key = { "approval-${it.id}" }) { approval ->
                            ApprovalCard(
                                dark = dark,
                                approval = approval,
                                requester = members.firstOrNull {
                                    it.id == approval.requesterMemberId
                                },
                                onDecide = { decision ->
                                    decidingApproval = approval to decision
                                    decisionNote = ""
                                }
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
                        items(choiceSets.take(3), key = { "choice-${it.id}" }) { set ->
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
                                    onChoose = { decidingChoice = set to option }
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.card)
                .padding(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(
                onClick = { if (driveEnabled) showFileDialog = true },
                enabled = driveEnabled,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Filled.AttachFile,
                    contentDescription = "Lampirkan berkas Drive",
                    tint = if (driveEnabled) colors.ink else colors.muted
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.weight(1f)) {
                TextFieldBox(
                    dark,
                    draft,
                    { draft = it.take(2000) },
                    "tulis pesan disini",
                    singleLine = false
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = colors.navy,
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        val text = draft.trim()
                        if (text.isEmpty() || busy) return@clickable
                        busy = true
                        scope.launch {
                            try {
                                WorkspaceApi.send(config, token, text)
                                draft = ""
                                refresh()
                            } catch (failure: Exception) {
                                error = WorkspaceApi.friendly(failure)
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
                            Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim")
                    }
                }
            }
        }

        if (showFileDialog) {
            var fileName by remember { mutableStateOf("") }
            var fileUrl by remember { mutableStateOf("") }
            var fileSizeText by remember { mutableStateOf("") }
            var fileError by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { showFileDialog = false },
                title = { Text("Kirim berkas Drive") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "1. Buka folder Drive dan unggah berkasnya. " +
                                "2. Salin tautan berkas, tempel di bawah, lalu kirim. " +
                                "Kartu berkas muncul di chat.",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                        GhostButton(dark, "Buka folder Drive") {
                            driveFolderId?.let {
                                openUrl(
                                    context,
                                    "https://drive.google.com/drive/folders/$it"
                                )
                            }
                        }
                        TextFieldBox(dark, fileName, { fileName = it }, "Nama berkas")
                        TextFieldBox(
                            dark, fileUrl, { fileUrl = it },
                            "Tautan berkas Drive",
                            keyboardType = KeyboardType.Uri,
                            supporting = "Tempel tautan berkas dari Drive."
                        )
                        TextFieldBox(
                            dark, fileSizeText, { fileSizeText = it },
                            "Ukuran (opsional, contoh: 2,4 MB)"
                        )
                        fileError?.let { text ->
                            Text(
                                text,
                                color = colors.red,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            val name = fileName.trim()
                            val link = fileUrl.trim()
                            val size = parseFileSizeBytes(fileSizeText)
                            val problem = when {
                                name.isEmpty() -> "Nama berkas wajib diisi."
                                name.length > 240 -> "Nama berkas maksimal 240 karakter."
                                !link.startsWith("https://") ||
                                    !link.contains("drive.google.com") ->
                                    "Tautan berkas harus tautan Drive " +
                                        "(https://drive.google.com/...)."
                                fileSizeText.isNotBlank() && (size == null || size < 0) ->
                                    "Ukuran tidak dikenali, contoh: 2,4 MB."
                                else -> null
                            }
                            if (problem != null) {
                                fileError = problem
                                return@TextButton
                            }
                            busy = true
                            scope.launch {
                                try {
                                    val body = draft.trim()
                                        .ifBlank { "Mengirim berkas: $name" }
                                    WorkspaceApi.sendFile(
                                        config,
                                        token,
                                        body,
                                        name,
                                        size,
                                        link,
                                        WorkspaceApi.mimeForFileName(name)
                                    )
                                    draft = ""
                                    showFileDialog = false
                                    refresh()
                                } catch (failure: Exception) {
                                    fileError = WorkspaceApi.friendly(failure)
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) { Text("Kirim berkas") }
                },
                dismissButton = {
                    TextButton(onClick = { showFileDialog = false }) { Text("Batal") }
                }
            )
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
                                    error = WorkspaceApi.friendly(failure)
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
                                    error = WorkspaceApi.friendly(failure)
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
                        message.fileName.ifBlank { "Berkas Drive" },
                        color = colors.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 2
                    )
                    Text(
                        WorkspaceApi.formatFileSize(message.fileSizeBytes),
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
            }
            NavyButton(dark, "Buka / Unduh") { onOpen() }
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
    onOpenOwner: () -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Tugas", onOpenOwner)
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
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val stepsByTask = remember { mutableStateMapOf<Long, List<StepRecord>>() }
    val stepDrafts = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(pendingCreateTask) {
        if (pendingCreateTask) {
            creating = true
            onPendingCreateConsumed()
        }
    }

    suspend fun refresh() {
        try {
            tasks = WorkspaceApi.tasks(config, token)
            members = WorkspaceApi.snapshot(config, token).members
            error = null
        } catch (failure: Exception) {
            error = WorkspaceApi.friendly(failure)
        } finally {
            loading = false
        }
    }

    suspend fun loadSteps(taskId: Long) {
        try {
            stepsByTask[taskId] = WorkspaceApi.steps(config, token, taskId)
        } catch (failure: Exception) {
            error = WorkspaceApi.friendly(failure)
        }
    }

    LaunchedEffect(config, token) {
        while (true) {
            refresh()
            expandedId?.let { loadSteps(it) }
            delay(15_000)
        }
    }

    val shown = tasks.filter { filter == "semua" || it.status == filter }
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(dark, "Tugas", "Progres tersinkron dengan agent")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                listOf(
                    "semua" to "Semua",
                    "antre" to "Antre",
                    "berjalan" to "Berjalan",
                    "selesai" to "Selesai"
                )
            ) { (value, label) ->
                FilterChip(
                    selected = filter == value,
                    onClick = { filter = value },
                    label = { Text(label) }
                )
            }
        }
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.navy)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NavyButton(dark, "+ Tugas baru") { creating = true }
                }
                error?.let { text ->
                    item { Text(text, color = colors.red, fontWeight = FontWeight.SemiBold) }
                }
                if (shown.isEmpty()) {
                    item {
                        NovuCard(dark) {
                            Text("Belum ada tugas pada filter ini.", color = colors.muted)
                        }
                    }
                }
                items(shown, key = { it.id }) { task ->
                    val owner = members.firstOrNull { it.id == task.ownerMemberId }
                    val steps = stepsByTask[task.id].orEmpty()
                    val doneSteps = steps.count { it.isDone }
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        color = colors.ink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    if (task.detail.isNotBlank()) {
                                        Text(task.detail, color = colors.muted, fontSize = 13.sp)
                                    }
                                    Text(
                                        "Pemilik: ${owner?.displayName ?: task.ownerMemberId}",
                                        color = colors.muted,
                                        fontSize = 12.sp
                                    )
                                }
                                Pill(
                                    dark,
                                    task.status.replaceFirstChar {
                                        it.titlecase(Locale.ROOT)
                                    },
                                    fill = when (task.status) {
                                        "selesai" -> colors.softGreen
                                        "berjalan" -> colors.lightBlue
                                        else -> colors.softAmber
                                    },
                                    ink = when (task.status) {
                                        "selesai" -> colors.green
                                        "berjalan" -> colors.navy
                                        else -> colors.amber
                                    }
                                )
                            }
                            if (expandedId == task.id && steps.isNotEmpty()) {
                                Text(
                                    "Langkah $doneSteps/${steps.size} selesai",
                                    color = colors.green,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("antre", "berjalan", "selesai").forEach { status ->
                                    FilterChip(
                                        selected = task.status == status,
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    WorkspaceApi.updateTask(
                                                        config, token, task.id, status
                                                    )
                                                    refresh()
                                                } catch (failure: Exception) {
                                                    error = WorkspaceApi.friendly(failure)
                                                }
                                            }
                                        },
                                        label = {
                                            Text(
                                                status.replaceFirstChar {
                                                    it.titlecase(Locale.ROOT)
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        if (expandedId == task.id) {
                                            expandedId = null
                                        } else {
                                            expandedId = task.id
                                            scope.launch { loadSteps(task.id) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (expandedId == task.id) {
                                            Icons.Filled.ExpandLess
                                        } else {
                                            Icons.Filled.ExpandMore
                                        },
                                        contentDescription = null
                                    )
                                    Text("Langkah")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                WorkspaceApi.deleteTask(config, token, task.id)
                                                refresh()
                                            } catch (failure: Exception) {
                                                error = WorkspaceApi.friendly(failure)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus tugas",
                                        tint = colors.red
                                    )
                                }
                            }
                            if (expandedId == task.id) {
                                steps.forEach { step ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = step.isDone,
                                            onCheckedChange = { checked ->
                                                scope.launch {
                                                    try {
                                                        WorkspaceApi.toggleStep(
                                                            config, token, step.stepId, checked
                                                        )
                                                        loadSteps(task.id)
                                                    } catch (failure: Exception) {
                                                        error = WorkspaceApi.friendly(failure)
                                                    }
                                                }
                                            }
                                        )
                                        Text(
                                            step.label,
                                            color = colors.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    try {
                                                        WorkspaceApi.deleteStep(
                                                            config, token, step.stepId
                                                        )
                                                        loadSteps(task.id)
                                                    } catch (failure: Exception) {
                                                        error =
                                                            WorkspaceApi.friendly(failure)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Hapus langkah",
                                                tint = colors.red
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) {
                                        TextFieldBox(
                                            dark,
                                            stepDrafts[task.id].orEmpty(),
                                            { stepDrafts[task.id] = it },
                                            "Langkah baru"
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.navy,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable {
                                                val title = stepDrafts[task.id]
                                                    .orEmpty().trim()
                                                if (title.isNotEmpty()) {
                                                    scope.launch {
                                                        try {
                                                            WorkspaceApi.createStep(
                                                                config, token, task.id, title
                                                            )
                                                            stepDrafts[task.id] = ""
                                                            loadSteps(task.id)
                                                        } catch (failure: Exception) {
                                                            error =
                                                                WorkspaceApi.friendly(failure)
                                                        }
                                                    }
                                                }
                                            },
                                        contentColor = Color.White
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = "Tambah langkah"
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
            onDismiss = { creating = false },
            onSave = { title, detail, ownerId ->
                creating = false
                scope.launch {
                    try {
                        WorkspaceApi.createTask(config, token, title, detail, ownerId)
                        refresh()
                    } catch (failure: Exception) {
                        error = WorkspaceApi.friendly(failure)
                    }
                }
            }
        )
    }
}

@Composable
private fun TaskDialog(
    dark: Boolean,
    owners: List<MemberRecord>,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var ownerId by remember(owners) { mutableStateOf(owners.firstOrNull()?.id.orEmpty()) }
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
                Text("Pemilik", fontWeight = FontWeight.Bold)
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
                enabled = title.isNotBlank() && ownerId.isNotBlank(),
                onClick = { onSave(title.trim(), detail.trim(), ownerId) }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun SetupNeeded(
    dark: Boolean,
    title: String,
    onOpenOwner: () -> Unit,
    // Gerigi kecil "Pengaturan Ruang Kerja" (v3.0.0-alpha.11); null =
    // tidak tampil (dipakai halaman Tugas yang di luar cakupan ini).
    onOpenWorkspaceSettings: (() -> Unit)? = null
) {
    val colors = palette(dark)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(
            dark, title,
            actions = {
                if (onOpenWorkspaceSettings != null) {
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
                        "Isi Supabase dan selesaikan penyiapan di Profil Owner."
                    )
                    NavyButton(dark, "Buka Profil Owner", onClick = onOpenOwner)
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
 * Halaman "Pengaturan Ruang Kerja" (v3.0.0-alpha.11): SATU tempat untuk
 * segala persiapan Ruang Kerja — status + uji koneksi, Profil Owner,
 * Peserta, tautan Folder Drive, dan panduan setup SQL. Dibuka dari tombol
 * gerigi kecil di header tab Ruang Kerja (sudah maupun belum
 * terkonfigurasi) dan dari seksi "Ruang Kerja" di halaman Pengaturan.
 *
 * Bukan duplikat Profil Owner: halaman ini hanya MERINGKAS dan MENAUTKAN
 * ke layar yang sudah ada (Profil Owner, Peserta). Pengecualian dedup yang
 * disengaja, mengikuti pola "Bebaskan" alpha.5 (satu fungsi, dua jalan
 * masuk): field Tautan Folder Drive bisa diubah di sini DAN di Profil
 * Owner — keduanya menyimpan lewat onSaveConfig yang sama dengan validasi
 * TeamStore.driveFolderId yang sama. Salin SQL memakai helper
 * buildSetupSql yang sama dengan Profil Owner; langkah 3 (Selesaikan
 * penyiapan, termasuk pendaftaran perangkat + paket agent) tetap hanya
 * ada di Profil Owner. Publishable key TIDAK PERNAH ditampilkan nilainya
 * di halaman ini — hanya "Terisi"/"Belum diisi".
 */
@Composable
fun WorkspaceSettingsScreen(
    dark: Boolean,
    store: TeamStore,
    accounts: List<MuseAccount>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onSaveConfig: (WorkspaceRecord) -> Unit,
    onOpenOwner: () -> Unit,
    onOpenParticipants: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val token = remember(config) { store.deviceToken() }
    val deviceReady = token != null
    val participants = accounts.filter { it.workspaceEnabled }
    var driveUrl by remember(config.driveFolderUrl) { mutableStateOf(config.driveFolderUrl) }
    var testing by remember { mutableStateOf(false) }
    var lastSync by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun testConnection() {
        val currentToken = token
        if (currentToken.isNullOrBlank()) {
            error = "Perangkat belum terdaftar — selesaikan penyiapan di Profil Owner."
            return
        }
        testing = true
        error = null
        scope.launch {
            try {
                val snap = WorkspaceApi.snapshot(config, currentToken)
                val now = java.text.SimpleDateFormat("HH:mm:ss", Locale("id", "ID"))
                    .format(java.util.Date())
                lastSync = "Terhubung — ${snap.members.size} anggota · " +
                    "${snap.messages.size} pesan · $now"
                notice = "Koneksi ke Supabase berhasil."
            } catch (failure: Exception) {
                error = WorkspaceApi.friendly(failure)
            } finally {
                testing = false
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
                                !config.ready -> "Belum lengkap — isi Project URL dan " +
                                    "publishable key di Profil Owner."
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
                            dark, "Backend",
                            if (config.legacyCompatibilityMode) {
                                "Mode kompatibel aktif — membaca tabel bridge lama."
                            } else {
                                "SQL-only (Supabase)"
                            }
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
                                "Uji koneksi aktif setelah Project URL + key terisi " +
                                    "dan perangkat terdaftar di Profil Owner.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                        NoticeError(dark, notice, error)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Profil Owner",
                            "Identitas Owner dan koneksi Supabase."
                        )
                        SetupRow(dark, "Panggilan", config.owner.callName)
                        SetupRow(dark, "Nama ruang", config.workspaceName)
                        SetupRow(
                            dark, "Project URL",
                            config.supabaseUrl.ifBlank { "Belum diisi" }
                        )
                        SetupRow(
                            dark, "Publishable key",
                            if (config.publishableKey.isBlank()) "Belum diisi" else "Terisi"
                        )
                        GhostButton(dark, "Buka Profil Owner") { onOpenOwner() }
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
                        GhostButton(dark, "Buka Peserta Ruang Kerja") { onOpenParticipants() }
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
                            driveUrl,
                            { driveUrl = it },
                            "Tautan Folder Drive",
                            keyboardType = KeyboardType.Uri,
                            supporting = "Contoh: " +
                                "https://drive.google.com/drive/folders/<id folder>"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Simpan tautan") {
                                    if (driveUrl.isNotBlank() &&
                                        TeamStore.driveFolderId(driveUrl) == null
                                    ) {
                                        error = "Tautan Folder Drive tidak dikenali. " +
                                            "Tempel tautan folder Drive, contoh: " +
                                            "https://drive.google.com/drive/folders/" +
                                            "<id folder>."
                                    } else {
                                        onSaveConfig(
                                            config.copy(driveFolderUrl = driveUrl.trim())
                                        )
                                        error = null
                                        notice = "Tautan Folder Drive tersimpan terenkripsi."
                                    }
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Uji folder") {
                                    val folderUrl = TeamStore.driveFolderWebUrl(driveUrl)
                                    if (folderUrl == null) {
                                        error = "Tempel tautan folder Drive terlebih dahulu."
                                    } else {
                                        openUrl(context, folderUrl)
                                        notice = "Folder Drive dibuka untuk diuji."
                                    }
                                }
                            }
                        }
                        Text(
                            "Folder harus dibagikan sebagai Editor ke akun yang " +
                                "dipakai agent, supaya mereka juga bisa mengunggah. " +
                                "Tautan yang sama juga bisa diubah di Profil Owner.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        NoticeError(dark, notice, error)
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark, "Panduan setup SQL",
                            "SQL dijalankan satu kali di proyek Supabase Anda."
                        )
                        Text(
                            if (deviceReady) {
                                "Penyiapan selesai — perangkat Owner sudah terdaftar " +
                                    "di Ruang Kerja ini."
                            } else {
                                "Belum selesai — salin dan jalankan SQL di bawah, lalu " +
                                    "selesaikan penyiapan (langkah 3) di Profil Owner."
                            },
                            color = colors.ink,
                            fontSize = 13.sp
                        )
                        GhostButton(dark, "1. Salin SQL penyiapan") {
                            val sql = buildSetupSql(context, store)
                            if (sql == null) {
                                error = "Rahasia penyiapan tidak dapat dibuat."
                            } else {
                                clipboard.setText(AnnotatedString(sql))
                                notice = "SQL tersalin. Tempel di SQL Editor lalu jalankan."
                            }
                        }
                        GhostButton(dark, "2. Buka SQL Editor Supabase") {
                            val ref = projectRef(config.supabaseUrl)
                            openUrl(
                                context,
                                if (ref == null) {
                                    "https://supabase.com/dashboard/projects"
                                } else {
                                    "https://supabase.com/dashboard/project/$ref/sql/new"
                                }
                            )
                        }
                        Text(
                            "Langkah 3 (Selesaikan penyiapan) ada di Profil Owner — " +
                                "tombolnya mendaftarkan perangkat dan membuat paket agent.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        GhostButton(dark, "Buka Profil Owner") { onOpenOwner() }
                        NoticeError(dark, notice, error)
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerScreen(
    dark: Boolean,
    store: TeamStore,
    accounts: List<MuseAccount>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onSaveConfig: (WorkspaceRecord) -> Unit,
    onAccountsChange: (List<MuseAccount>) -> Unit,
    onOpenParticipants: () -> Unit,
    onDarkChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var draft by remember(config) { mutableStateOf(config) }
    var packets by remember { mutableStateOf(store.packets()) }
    var deviceReady by remember { mutableStateOf(store.deviceToken() != null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val participants = accounts.filter { it.workspaceEnabled }

    fun validate(): String? {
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
            draft.legacyCompatibilityMode && draft.backendUrl.isBlank() ->
                "URL backend relay PHP lama wajib diisi saat mode kompatibel aktif."
            draft.legacyCompatibilityMode && !draft.backendUrl.startsWith("https://") ->
                "URL backend relay PHP lama harus diawali https://."
            else -> null
        }
    }

    fun saveDraft(): Boolean {
        val problem = validate()
        if (problem != null) {
            error = problem
            return false
        }
        val normalized = draft.copy(
            supabaseUrl = TeamStore.normalizeSupabaseUrl(draft.supabaseUrl)
        )
        draft = normalized
        onSaveConfig(normalized)
        error = null
        return true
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
                    dark, "Profil Owner", config.owner.callName,
                    Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Owner", "Nama panggilan dapat diganti sesuai keinginan.")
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
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Ruang Kerja dan Supabase",
                            "Gunakan proyek Supabase milik Anda sendiri."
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
                            if (saveDraft()) notice = "Konfigurasi tersimpan terenkripsi."
                        }
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Mode kompatibel data lama",
                                    color = colors.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "Baca tabel bridge lama, tulis lewat relay lama.",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Switch(
                                checked = draft.legacyCompatibilityMode,
                                onCheckedChange = {
                                    draft = draft.copy(legacyCompatibilityMode = it)
                                }
                            )
                        }
                        Text(
                            "Nyalakan hanya bila backend memakai tabel bridge_* " +
                                "dan relay PHP lama. Pengguna backend baru " +
                                "membiarkannya mati.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        if (draft.legacyCompatibilityMode) {
                            TextFieldBox(
                                dark,
                                draft.backendUrl,
                                { draft = draft.copy(backendUrl = it) },
                                "URL backend relay PHP lama",
                                keyboardType = KeyboardType.Uri,
                                supporting = "Contoh: https://domain-anda/api"
                            )
                            Text(
                                "Mode lama memakai relay PHP yang sudah Anda deploy. " +
                                    "URL ini tidak diperoleh dari Supabase.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        } else {
                            Text(
                                "Backend baru memakai SQL-only di Supabase. " +
                                    "Tidak ada Edge Function, VPS, relay PHP, atau " +
                                    "URL backend yang perlu diisi.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(
                            dark,
                            "Berbagi File (Drive)",
                            "Opsional. Tempel tautan folder Drive bersama di sini. " +
                                "Tanpa ini, tombol lampiran di Ruang Kerja tidak aktif."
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
                                GhostButton(dark, "Uji folder") {
                                    val folderUrl =
                                        TeamStore.driveFolderWebUrl(draft.driveFolderUrl)
                                    if (folderUrl == null) {
                                        error = "Tempel tautan folder Drive terlebih dahulu."
                                    } else {
                                        openUrl(context, folderUrl)
                                        notice = "Folder Drive dibuka untuk diuji."
                                    }
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                GhostButton(dark, "Buka Drive") {
                                    openUrl(context, "https://drive.google.com/drive")
                                }
                            }
                        }
                        Text(
                            "Folder harus dibagikan sebagai Editor ke akun yang " +
                                "dipakai agent, supaya mereka juga bisa mengunggah.",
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
                                                notice = "Paket ${account.label} tersalin."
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
                        GhostButton(dark, "1. Salin SQL penyiapan") {
                            if (saveDraft()) {
                                val sql = buildSetupSql(context, store)
                                if (sql == null) {
                                    error = "Rahasia penyiapan tidak dapat dibuat."
                                } else {
                                    clipboard.setText(AnnotatedString(sql))
                                    notice = "SQL tersalin. Tempel di SQL Editor lalu jalankan."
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
                        ) {
                            if (!saveDraft()) return@NavyButton
                            val secret = store.bootstrapSecret(create = false)
                            if (secret.isNullOrBlank()) {
                                error = "Salin dan jalankan SQL penyiapan terlebih dahulu."
                                return@NavyButton
                            }
                            busy = true
                            error = null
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
                                    deviceReady = true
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
                                    notice = "Penyiapan selesai. Salin paket untuk tiap agent."
                                } catch (failure: Exception) {
                                    error = WorkspaceApi.friendly(failure)
                                } finally {
                                    busy = false
                                }
                            }
                        }
                        if (deviceReady) {
                            Text(
                                "Perangkat Owner sudah terdaftar di Ruang Kerja ini.",
                                color = colors.green,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
            item {
                NovuCard(dark, onClick = { if (saveDraft()) onOpenParticipants() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Peserta Ruang Kerja",
                                color = colors.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                "Kelola toggle, paket, dan rotasi token agent. " +
                                    "Paket dibuat otomatis dari Profil Owner " +
                                    "saat agent dinyalakan.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                            if (participants.isNotEmpty()) {
                                Text(
                                    "Peserta: " + participants.joinToString { it.label },
                                    color = colors.green,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    "Belum ada peserta terpilih.",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = colors.ink
                        )
                    }
                }
            }
            // Pengaturan (v3.0.0-alpha.5): halaman terpisah dengan
            // kartu versi + preferensi + Memori WebView; dibuka dari sini.
            item {
                NovuCard(dark) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onOpenSettings() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Pengaturan",
                                color = colors.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                "Update aplikasi, preferensi, dan memori",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                        }
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = colors.muted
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
                "Kembali ke Profil Owner",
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
                        "dari Profil Owner — agent tidak perlu lagi meminta URL, " +
                        "kunci, atau token.",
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
                                            error = "Selesaikan penyiapan di Profil " +
                                                "Owner terlebih dahulu."
                                            return@Switch
                                        }
                                        if (!config.ready) {
                                            error = "Lengkapi Project URL dan " +
                                                "publishable key di Profil Owner."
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
                                            error = "Selesaikan penyiapan di Profil " +
                                                "Owner terlebih dahulu."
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
                                "Selesaikan penyiapan di Profil Owner untuk " +
                                    "membuat paket.",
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
                            "URL & kunci proyek diambil otomatis dari Profil " +
                                "Owner, jadi kunci yang diterima agent selalu sama " +
                                "dengan kunci di Profil Owner.",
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
                                            error = "Selesaikan penyiapan di Profil " +
                                                "Owner terlebih dahulu."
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
