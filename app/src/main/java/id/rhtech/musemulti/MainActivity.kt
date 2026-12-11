package id.rhtech.musemulti

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = LocalStore(this)
        setContent { AppRoot(store) }
    }
}

/** v3.0.0-alpha.3: dock 5 tab — Monitoring alpha.2 dipisah jadi
 *  Monitor + Sesi. Beranda tetap gabungan Beranda + Akun. */
private enum class Destination(val label: String) {
    HOME("Beranda"),
    WORKSPACE("Ruang Kerja"),
    TASKS("Tugas"),
    MONITOR("Monitor"),
    SESSIONS("Sesi")
}

private fun greetingFor(hour: Int): String = when (hour) {
    in 0..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..18 -> "Selamat sore"
    else -> "Selamat malam"
}

@Composable
private fun AppRoot(store: LocalStore) {
    var dark by remember { mutableStateOf(store.darkTheme()) }
    var destination by remember { mutableStateOf(Destination.HOME) }
    var accounts by remember { mutableStateOf(store.accounts()) }
    var config by remember { mutableStateOf(store.workspace()) }
    var openAccountId by remember { mutableStateOf<String?>(null) }
    var detailAccountId by remember { mutableStateOf<String?>(null) }
    var workspaceReturn by remember { mutableStateOf(false) }
    var showOwner by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showParticipants by remember { mutableStateOf(false) }
    var pendingCreateTask by remember { mutableStateOf(false) }
    var pendingAddAccount by remember { mutableStateOf(false) }
    // Lencana pesan belum dibaca per akun (di memori saja; hilang saat
    // akun dibuka; dihitung dari perubahan isi WebView latar).
    val unreadCounts = remember { mutableStateMapOf<String, Int>() }
    // Awal sesi per akun, untuk akumulasi durasi sesi total.
    val sessionStarts = remember { mutableStateMapOf<String, Long>() }
    var updateInfo by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateNotice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = palette(dark)

    fun persistAccounts(next: List<AccountRecord>) {
        accounts = next
        store.saveAccounts(next)
    }

    fun persistConfig(next: WorkspaceRecord) {
        config = next
        store.saveWorkspace(next)
    }

    fun setDark(enabled: Boolean) {
        dark = enabled
        store.saveDarkTheme(enabled)
    }

    fun openAccount(account: AccountRecord, fromWorkspace: Boolean) {
        val updated = account.copy(
            openCount = account.openCount + 1,
            lastOpenedEpochMs = System.currentTimeMillis(),
            lastOpenedText = store.openedText()
        )
        persistAccounts(
            accounts.map { if (it.id == account.id) updated else it }
        )
        // Catat buka hari ini untuk grafik "Aktivitas 7 Hari".
        store.recordDailyOpen()
        sessionStarts[account.id] = System.currentTimeMillis()
        unreadCounts[account.id] = 0
        BrowserHost.resetUnread(account.id)
        workspaceReturn = fromWorkspace
        detailAccountId = null
        openAccountId = account.id
    }

    /** Menutup WebView akun: akumulasikan durasi sesi ke akun itu. */
    fun closeBrowser() {
        val id = openAccountId
        if (id != null) {
            val started = sessionStarts.remove(id)
            if (started != null) {
                val seconds = (System.currentTimeMillis() - started) / 1000
                if (seconds > 0) {
                    persistAccounts(
                        accounts.map {
                            if (it.id == id) {
                                it.copy(totalSessionSeconds = it.totalSessionSeconds + seconds)
                            } else {
                                it
                            }
                        }
                    )
                }
            }
        }
        openAccountId = null
        workspaceReturn = false
    }

    fun checkUpdate(manual: Boolean) {
        if (updateChecking) return
        updateChecking = true
        scope.launch {
            try {
                val latest = UpdateCheck.checkLatest()
                store.saveLastUpdateCheckMs(System.currentTimeMillis())
                val current = currentVersionName(context)
                if (latest != null && UpdateCheck.isNewer(latest.tag, current)) {
                    updateInfo = latest
                    updateNotice = "Pembaruan tersedia: ${latest.tag}"
                } else if (manual) {
                    updateInfo = null
                    updateNotice = if (latest == null) {
                        "Tidak dapat memeriksa pembaruan. Periksa koneksi."
                    } else {
                        "Aplikasi sudah versi terbaru ($current)."
                    }
                }
            } finally {
                updateChecking = false
            }
        }
    }

    // Cek update otomatis saat dibuka (bila diaktifkan, maks 1x/6 jam).
    LaunchedEffect(Unit) {
        if (store.autoUpdateCheck() &&
            System.currentTimeMillis() - store.lastUpdateCheckMs() > 6 * 60 * 60 * 1000L
        ) {
            checkUpdate(manual = false)
        }
    }

    // Hasil probe kuota lengkap dari WebView akun (Weekly + Additional +
    // nama paket + teks reset). Simpan hanya bila ada yang berubah.
    BrowserHost.onQuotaFull = { accountId, weekly, additional, plan, resetText ->
        val target = accounts.firstOrNull { it.id == accountId }
        if (target != null && (
            target.weeklyQuotaPercent != weekly ||
            target.additionalQuotaPercent != additional ||
            target.planName != plan ||
            target.quotaResetText != resetText
        )) {
            persistAccounts(
                accounts.map {
                    if (it.id == accountId) {
                        it.copy(
                            weeklyQuotaPercent = weekly,
                            additionalQuotaPercent = additional,
                            planName = plan,
                            quotaResetText = resetText,
                            quotaMeasuredAtEpochMs = System.currentTimeMillis()
                        )
                    } else {
                        it
                    }
                }
            )
        }
    }

    // Hasil deteksi panel muse.ai (approval + tugas terjadwal).
    BrowserHost.onPanel = { accountId, approvals, scheduled ->
        val target = accounts.firstOrNull { it.id == accountId }
        if (target != null &&
            (target.panelApprovals != approvals || target.panelScheduled != scheduled)
        ) {
            persistAccounts(
                accounts.map {
                    if (it.id == accountId) {
                        it.copy(panelApprovals = approvals, panelScheduled = scheduled)
                    } else {
                        it
                    }
                }
            )
        }
    }

    // Balasan baru di WebView akun yang sedang tidak dibuka.
    BrowserHost.onUnread = { accountId, count ->
        if (store.monitorBackground() && accountId != openAccountId) {
            unreadCounts[accountId] = count
        }
    }

    val totalUnread = unreadCounts.values.sum()
    val detailAccount = accounts.firstOrNull { it.id == detailAccountId }

    RhTheme(dark) {
        Surface(Modifier.fillMaxSize(), color = colors.canvas) {
            val openAccount = accounts.firstOrNull { it.id == openAccountId }
            when {
                openAccount != null -> BrowserScreen(
                    dark = dark,
                    account = openAccount,
                    backLabel = if (workspaceReturn) "Kembali ke Ruang Kerja" else null,
                    onBack = { closeBrowser() }
                )
                detailAccount != null -> AccountDetailScreen(
                    dark = dark,
                    store = store,
                    account = detailAccount,
                    accounts = accounts,
                    config = config,
                    onBack = { detailAccountId = null },
                    onOpenAccount = { account -> openAccount(account, false) },
                    onAccountsChange = ::persistAccounts,
                    onOpenParticipants = { showParticipants = true }
                )
                showParticipants -> ParticipantsScreen(
                    dark = dark,
                    store = store,
                    accounts = accounts,
                    config = config,
                    onBack = { showParticipants = false },
                    onAccountsChange = ::persistAccounts
                )
                showOwner -> OwnerScreen(
                    dark = dark,
                    store = store,
                    accounts = accounts,
                    config = config,
                    onBack = { showOwner = false },
                    onSaveConfig = ::persistConfig,
                    onAccountsChange = ::persistAccounts,
                    onOpenParticipants = { showParticipants = true },
                    onDarkChange = ::setDark,
                    onOpenSettings = { showSettings = true }
                )
                showSettings -> SettingsScreen(
                    dark = dark,
                    store = store,
                    onBack = { showSettings = false },
                    onDarkChange = ::setDark,
                    updateInfo = updateInfo,
                    updateChecking = updateChecking,
                    updateNotice = updateNotice,
                    onCheckUpdate = { checkUpdate(manual = true) },
                    onClearUpdateNotice = { updateNotice = null },
                    onInstallUpdate = { info ->
                        scope.launch {
                            updateNotice = UpdateCheck.downloadAndInstall(
                                context, info
                            )
                        }
                    }
                )
                else -> Scaffold(
                    containerColor = colors.canvas,
                    bottomBar = {
                        // Bilah bawah v3.0.0-alpha.4: lebar penuh, sudut
                        // atas membulat 24dp, 5 slot tetap sama lebar.
                        // Slot tidak berubah ukuran/posisi saat diklik —
                        // hanya warna lingkaran dan label yang berubah.
                        StaticBottomBar(
                            dark = dark,
                            destination = destination,
                            unreadTotal = totalUnread,
                            onDestination = { destination = it }
                        )
                    }
                ) { padding ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(colors.canvas)
                    ) {
                        when (destination) {
                            Destination.HOME -> HomeScreen(
                                dark = dark,
                                store = store,
                                accounts = accounts,
                                unreadCounts = unreadCounts,
                                pendingAddAccount = pendingAddAccount,
                                onPendingAddConsumed = { pendingAddAccount = false },
                                onOpenOwner = { showOwner = true },
                                onOpenDetail = { account ->
                                    detailAccountId = account.id
                                },
                                onAccountsChange = ::persistAccounts
                            )
                            Destination.WORKSPACE -> WorkspaceScreen(
                                dark = dark,
                                store = store,
                                config = config,
                                accounts = accounts,
                                onOpenOwner = { showOwner = true },
                                onOpenAccount = { account -> openAccount(account, true) }
                            )
                            Destination.TASKS -> TasksScreen(
                                dark = dark,
                                store = store,
                                config = config,
                                accounts = accounts,
                                pendingCreateTask = pendingCreateTask,
                                onPendingCreateConsumed = { pendingCreateTask = false },
                                onOpenOwner = { showOwner = true }
                            )
                            Destination.MONITOR -> MonitorScreen(
                                dark = dark,
                                store = store,
                                accounts = accounts,
                                unreadCounts = unreadCounts,
                                onOpenDetail = { account ->
                                    detailAccountId = account.id
                                },
                                onAddAccount = {
                                    pendingAddAccount = true
                                    destination = Destination.HOME
                                }
                            )
                            Destination.SESSIONS -> SessionsScreen(
                                dark = dark,
                                store = store,
                                accounts = accounts,
                                openAccountId = openAccountId,
                                sessionStarts = sessionStarts,
                                onAccountsChange = ::persistAccounts,
                                onCloseBrowser = { closeBrowser() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun currentVersionName(context: android.content.Context): String =
    runCatching {
        context.packageManager
            .getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")

/** Ikon satu tab dock + lencana merah kecil (pesan belum dibaca). */
@Composable
private fun DockIcon(
    dark: Boolean,
    dest: Destination,
    tint: Color,
    sizeDp: Int,
    badge: Int
) {
    Box(contentAlignment = Alignment.Center) {
        when (dest) {
            Destination.HOME -> Icon(
                Icons.Filled.Home, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            Destination.WORKSPACE -> Icon(
                Icons.Filled.Forum, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            Destination.TASKS -> Icon(
                Icons.Filled.AssignmentTurnedIn, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            Destination.MONITOR -> Icon(
                Icons.Filled.Speed, contentDescription = null,
                tint = tint, modifier = Modifier.size(sizeDp.dp)
            )
            Destination.SESSIONS -> Icon(
                Icons.Filled.History, contentDescription = null,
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
    dest: Destination,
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
private fun StaticBottomBar(
    dark: Boolean,
    destination: Destination,
    unreadTotal: Int,
    onDestination: (Destination) -> Unit
) {
    val colors = palette(dark)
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
            Destination.values().forEach { dest ->
                BottomBarSlot(
                    dark = dark,
                    dest = dest,
                    selected = destination == dest,
                    badge = if (dest == Destination.HOME) unreadTotal else 0,
                    modifier = Modifier.weight(1f),
                    onClick = { onDestination(dest) }
                )
            }
        }
    }
}

@Composable
private fun BrowserScreen(
    dark: Boolean,
    account: AccountRecord,
    backLabel: String? = null,
    onBack: () -> Unit
) {
    val colors = palette(dark)
    var webView by remember(account.id) { mutableStateOf<WebView?>(null) }
    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }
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
            if (backLabel != null) {
                Text(
                    backLabel,
                    color = colors.navy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    modifier = Modifier.clickable { onBack() }
                )
                Spacer(Modifier.width(8.dp))
            }
            AvatarBadge(account.initials, accentColor(account.accentId), 34)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    account.label,
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    if (BrowserHost.multiProfileSupported) {
                        "Profil WebView terpisah"
                    } else {
                        "Multi-profile tidak didukung perangkat ini"
                    },
                    color = colors.muted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            IconButton(onClick = { webView?.loadUrl(account.targetUrl) }) {
                Icon(Icons.Filled.Home, contentDescription = "Beranda", tint = colors.ink)
            }
            IconButton(onClick = { webView?.reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang", tint = colors.ink)
            }
        }
        AndroidView(
            factory = { ctx ->
                BrowserHost.viewFor(ctx, account).also { webView = it }
            },
            update = { webView = it },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** BERANDA (v3.0.0-alpha.5) — tata letak mengikuti screenshot referensi
 *  (ide umum, ditulis bersih): logo + judul + latensi, pil filter,
 *  deck kartu akun geser, indikator + chevron, grid mini.
 *  Data ASLI: nama/kuota/status akun dari LocalStore + probe kuota.
 *  Lonceng persetujuan dihapus dari Beranda (tetap ada di strip Ruang
 *  Kerja); gerigi tetap ada sebagai jalan masuk Profil Owner. */
@Composable
private fun HomeScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    unreadCounts: Map<String, Int>,
    pendingAddAccount: Boolean,
    onPendingAddConsumed: () -> Unit,
    onOpenOwner: () -> Unit,
    onOpenDetail: (AccountRecord) -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit
) {
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val warmIds = BrowserHost.warmIds()
    var creating by remember { mutableStateOf(false) }
    var latencyMs by remember { mutableStateOf<Long?>(null) }
    var filter by remember { mutableStateOf(0) } // 0 Semua, 1 Aktif, 2 Baru
    var frontIndex by remember { mutableStateOf(0) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var enterFrom by remember { mutableFloatStateOf(0f) }
    val enterAnim = remember { Animatable(0f) }

    val filtered = remember(accounts, filter) {
        when (filter) {
            1 -> accounts.filter { it.openCount > 0 }
            2 -> accounts.filter { it.openCount == 0 }
            else -> accounts
        }
    }
    val front = frontIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
    val frontAccount = filtered.getOrNull(front)

    fun changeFront(next: Int, from: Float) {
        if (filtered.isEmpty()) return
        val clamped = next.coerceIn(0, filtered.size - 1)
        if (clamped == front) return
        enterFrom = from
        frontIndex = clamped
        if (store.cardSoundEnabled()) CardSound.play()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(front, enterFrom) {
        if (enterFrom != 0f) {
            enterAnim.snapTo(enterFrom)
            enterAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    LaunchedEffect(Unit) {
        latencyMs = Telemetry.probeLatencyMs()
    }
    LaunchedEffect(pendingAddAccount) {
        if (pendingAddAccount) {
            creating = true
            onPendingAddConsumed()
        }
    }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        // Baris atas: logo RH Tech + judul + latensi + refresh/+ /gerigi.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_multi_muse_ai),
                contentDescription = "Muse Multi",
                modifier = Modifier.size(72.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Muse Multi",
                    color = colors.ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    if (latencyMs != null) "Online • $latencyMs ms" else "Online",
                    color = colors.muted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    style = tabularStyle
                )
            }
            CircleIconButton(dark, Icons.Filled.Refresh, "Segarkan") {
                scope.launch { latencyMs = Telemetry.probeLatencyMs() }
            }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(dark, Icons.Filled.Add, "Tambah akun", tint = colors.cobalt) {
                creating = true
            }
            Spacer(Modifier.width(8.dp))
            CircleIconButton(dark, Icons.Filled.Settings, "Profil Owner") {
                onOpenOwner()
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Pil filter: Semua / Aktif / Baru.
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeCount = accounts.count { it.openCount > 0 }
                    val newCount = accounts.count { it.openCount == 0 }
                    FilterPill(dark, "Semua (${accounts.size})", filter == 0) {
                        filter = 0
                        frontIndex = 0
                    }
                    FilterPill(dark, "Aktif ($activeCount)", filter == 1) {
                        filter = 1
                        frontIndex = 0
                    }
                    FilterPill(dark, "Baru ($newCount)", filter == 2) {
                        filter = 2
                        frontIndex = 0
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (accounts.isEmpty()) "Belum ada akun"
                                else "Tidak ada akun pada filter ini",
                                color = colors.ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (accounts.isEmpty())
                                    "Tambah akun Muse lalu buka untuk mengukur kuota."
                                else "Coba pil filter lain.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                            if (accounts.isEmpty()) {
                                GhostButton(dark, "+ Tambah Akun") { creating = true }
                            }
                        }
                    }
                }
            } else {
                // Deck kartu geser (kedalaman 3, kartu belakang mengintip).
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(336.dp)
                            .padding(horizontal = 16.dp)
                    ) {
                        val back1 = filtered.getOrNull(front + 1)
                        val back2 = filtered.getOrNull(front + 2)
                        back2?.let { account ->
                            DeckCardFace(
                                dark = dark,
                                account = account,
                                unread = unreadCounts[account.id] ?: 0,
                                warm = warmIds.contains(account.id),
                                onOpenDetail = onOpenDetail,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .graphicsLayer {
                                        translationY = 0.dp.toPx()
                                        scaleX = 0.92f
                                        scaleY = 0.92f
                                    }
                            )
                        }
                        back1?.let { account ->
                            DeckCardFace(
                                dark = dark,
                                account = account,
                                unread = unreadCounts[account.id] ?: 0,
                                warm = warmIds.contains(account.id),
                                onOpenDetail = onOpenDetail,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .graphicsLayer {
                                        translationY = 18.dp.toPx()
                                        scaleX = 0.96f
                                        scaleY = 0.96f
                                    }
                            )
                        }
                        frontAccount?.let { account ->
                            DeckCardFace(
                                dark = dark,
                                account = account,
                                unread = unreadCounts[account.id] ?: 0,
                                warm = warmIds.contains(account.id),
                                onOpenDetail = onOpenDetail,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .graphicsLayer {
                                        translationY =
                                            36.dp.toPx() + dragPx + enterAnim.value
                                    }
                                    .draggable(
                                        state = rememberDraggableState { delta ->
                                            dragPx += delta
                                        },
                                        orientation = Orientation.Vertical,
                                        onDragStopped = {
                                            when {
                                                dragPx < -70 ->
                                                    changeFront(front + 1, 140f)
                                                dragPx > 70 ->
                                                    changeFront(front - 1, -140f)
                                            }
                                            dragPx = 0f
                                        }
                                    )
                                    .clickable { onOpenDetail(account) }
                            )
                        }
                    }
                }

                // Indikator dot + "n / N" + chevron.
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            filtered.forEachIndexed { index, _ ->
                                Box(
                                    Modifier
                                        .size(
                                            if (index == front) 22.dp else 8.dp,
                                            8.dp
                                        )
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (index == front) colors.cobalt
                                            else colors.line
                                        )
                                        .clickable {
                                            if (index != front) {
                                                changeFront(
                                                    index,
                                                    if (index > front) 140f else -140f
                                                )
                                            }
                                        }
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${front + 1} / ${filtered.size}",
                            color = colors.muted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = tabularStyle
                        )
                        Spacer(Modifier.width(12.dp))
                        CircleIconButton(
                            dark, Icons.Filled.ChevronLeft, "Kartu sebelumnya"
                        ) { changeFront(front - 1, -140f) }
                        Spacer(Modifier.width(8.dp))
                        CircleIconButton(
                            dark, Icons.Filled.ChevronRight, "Kartu berikutnya"
                        ) { changeFront(front + 1, 140f) }
                    }
                }

                // Judul grid mini + petunjuk.
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SEMUA KARTU (${filtered.size})",
                            color = colors.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Geser kartu ke atas atau ketuk",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                    }
                }

                // Grid mini ubin akun (gulir mendatar).
                item {
                    LazyRow(
                        Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { account ->
                            val index = filtered.indexOf(account)
                            MiniAccountTile(
                                dark = dark,
                                account = account,
                                isFront = index == front,
                                unread = unreadCounts[account.id] ?: 0,
                                warm = warmIds.contains(account.id),
                                onClick = {
                                    if (index == front) onOpenDetail(account)
                                    else changeFront(
                                        index,
                                        if (index > front) 140f else -140f
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        AccountDialog(
            dark = dark,
            title = "Tambah akun",
            initial = AccountRecord(
                id = store.newAccountId(),
                label = store.suggestedLabel(accounts)
            ),
            onDismiss = { creating = false },
            onSave = { account ->
                onAccountsChange(accounts + account)
                creating = false
            }
        )
    }
}

/** Tombol bulat 38dp bergaris (gaya referensi): refresh / tambah /
 *  gerigi di baris atas halaman. */
@Composable
private fun CircleIconButton(
    dark: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    Surface(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
        shape = CircleShape,
        color = colors.card,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                tint = tint ?: colors.ink,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Pil filter Beranda: aktif = pil hitam, tidak aktif = kartu putih. */
@Composable
private fun FilterPill(
    dark: Boolean,
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.ink else colors.card,
        border = if (selected) null else BorderStroke(1.dp, colors.line)
    ) {
        Text(
            text,
            color = if (selected) colors.card else colors.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

/** Lencana merah pesan belum dibaca: ikon balasan + angka. */
@Composable
private fun UnreadBadge(count: Int) {
    if (count <= 0) return
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFDC2626))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Forum,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            style = tabularStyle
        )
    }
}

/** Satu kartu deck: gradien warna agent, watermark inisial raksasa,
 *  avatar + nama + status, pita bawah berisi sisa kuota + tombol ↗. */
@Composable
private fun DeckCardFace(
    dark: Boolean,
    account: AccountRecord,
    unread: Int,
    warm: Boolean,
    onOpenDetail: (AccountRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = palette(dark)
    val accent = accentColor(account.accentId)
    val remaining =
        if (account.weeklyQuotaPercent >= 0) 100 - account.weeklyQuotaPercent else -1
    Box(
        modifier
            .shadow(8.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = accentGradient(account.accentId),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
    ) {
        // Watermark inisial raksasa di kanan bawah.
        Text(
            account.initials.take(1).uppercase(Locale.ROOT),
            color = Color.White.copy(alpha = 0.10f),
            fontSize = 180.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 64.dp)
        )
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    if (warm) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(14.dp)
                                .clip(CircleShape)
                                .background(colors.green)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        account.label,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        (if (warm) "Aktif di RAM"
                        else if (account.openCount > 0) "Standby"
                        else "Baru") + " • muse.ai",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                UnreadBadge(unread)
            }
        }
        // Pita bawah: sisa kuota + Extra + tombol ↗ putih.
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.22f))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (remaining >= 0) "Sisa $remaining% • Weekly"
                    else "Kuota belum diukur",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    when {
                        account.additionalQuotaPercent >= 0 ->
                            "Extra: ${account.additionalQuotaPercent}% digunakan"
                        remaining >= 0 -> "Extra: belum diukur"
                        else -> "Buka akun untuk mengukur kuota"
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                onClick = { onOpenDetail(account) },
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.CallMade,
                        contentDescription = "Buka ${account.label}",
                        tint = colors.navy,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/** Ubin mini akun di bawah deck: avatar + lencana + tombol ↗, nama,
 *  "Sisa N%"; ubin kartu depan berborder warna agent. */
@Composable
private fun MiniAccountTile(
    dark: Boolean,
    account: AccountRecord,
    isFront: Boolean,
    unread: Int,
    warm: Boolean,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    val accent = accentColor(account.accentId)
    val remaining =
        if (account.weeklyQuotaPercent >= 0) 100 - account.weeklyQuotaPercent else -1
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.card,
        border = BorderStroke(
            if (isFront) 2.dp else 1.dp,
            if (isFront) accent else colors.line
        ),
        modifier = Modifier.width(148.dp)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    AvatarBadge(account.initials, accent, 44)
                    if (warm) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(12.dp)
                                .clip(CircleShape)
                                .background(colors.green)
                                .border(2.dp, colors.card, CircleShape)
                        )
                    }
                    if (unread > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).size(16.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                                .border(2.dp, colors.card, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (unread > 9) "9" else unread.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = if (isFront) colors.cobalt else colors.lightBlue,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.CallMade,
                            contentDescription = null,
                            tint = if (isFront) Color.White else colors.navy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    account.label,
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (remaining >= 0) "Sisa $remaining%" else "Belum diukur",
                    color = if (remaining >= 0) colors.green else colors.muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccountDialog(
    dark: Boolean,
    title: String,
    initial: AccountRecord,
    onDismiss: () -> Unit,
    onSave: (AccountRecord) -> Unit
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
private fun AccountDetailScreen(
    dark: Boolean,
    store: LocalStore,
    account: AccountRecord,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onOpenAccount: (AccountRecord) -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit,
    onOpenParticipants: () -> Unit
) {
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val accent = accentColor(account.accentId)
    val warm = BrowserHost.warmIds().contains(account.id)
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
                    AvatarBadge(account.initials, accent, 72)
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
                        if (BrowserHost.multiProfileSupported) {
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
                        BrowserHost.forget(account.id)
                        onAccountsChange(accounts.filterNot { it.id == account.id })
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

/** TAB MONITOR (v3.0.0-alpha.5) — tata letak mengikuti screenshot
 *  referensi (ide umum, ditulis bersih): judul + tombol bulat,
 *  Performa & Koneksi dengan tiga kolom dot-matrix, Aktivitas 7 Hari
 *  dengan batang kapsul, Status & Kuota Akun. Data ASLI: telemetri,
 *  jumlah buka harian, kuota hasil probe. "VM UNKNOWN" jujur: VM
 *  memang tidak terdeteksi di v3. Telemetri diperbarui tiap 5 detik
 *  hanya selama tab ini dibuka + tarik untuk menyegarkan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonitorScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    unreadCounts: Map<String, Int>,
    onOpenDetail: (AccountRecord) -> Unit,
    onAddAccount: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var telemetry by remember { mutableStateOf<TelemetrySnapshot?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var syncingId by remember { mutableStateOf<String?>(null) }
    var clockText by remember { mutableStateOf("") }

    suspend fun refreshTelemetry() {
        telemetry = Telemetry.collect(context)
        clockText = java.text.SimpleDateFormat("HH:mm:ss", Locale.US)
            .format(java.util.Date())
    }

    // Perbarui telemetri tiap 5 detik — hanya selama tab ini tampil
    // (LaunchedEffect berhenti saat pengguna pindah tab).
    LaunchedEffect(accounts) {
        while (true) {
            runCatching { refreshTelemetry() }
            delay(5000)
        }
    }

    val warmIds = BrowserHost.warmIds()
    val totalUnread = unreadCounts.values.sum()
    val measuredCount = accounts.count { it.weeklyQuotaPercent >= 0 }

    // Grafik 7 hari dari jumlah buka akun harian (dicatat lokal).
    val daily = store.dailyOpens()
    val dayKeyFormat = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    val dayLabelFormat = remember {
        java.text.SimpleDateFormat("EEE", Locale("id", "ID"))
    }
    val weekValues = (6 downTo 0).map { back ->
        val cal = (Calendar.getInstance().clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -back)
        }
        val key = dayKeyFormat.format(cal.time)
        dayLabelFormat.format(cal.time).take(3) to (daily[key] ?: 0)
    }
    val totalOpensWeek = weekValues.sumOf { it.second }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                scope.launch {
                    runCatching { refreshTelemetry() }
                    refreshing = false
                }
            },
            state = pullState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Judul + tombol bulat refresh / tambah akun.
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Monitor",
                            color = colors.ink,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        CircleIconButton(dark, Icons.Filled.Refresh, "Segarkan") {
                            scope.launch { runCatching { refreshTelemetry() } }
                        }
                        Spacer(Modifier.width(8.dp))
                        CircleIconButton(
                            dark, Icons.Filled.Add, "Tambah akun",
                            tint = colors.cobalt
                        ) { onAddAccount() }
                    }
                }
                // Kartu Performa & Koneksi.
                item {
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Performa & Koneksi",
                                    color = colors.muted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    clockText,
                                    color = colors.muted,
                                    fontSize = 13.sp,
                                    style = tabularStyle
                                )
                            }
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    telemetry?.latencyMs?.toString() ?: "—",
                                    color = colors.ink,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    style = tabularStyle
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "ms muse.ai",
                                    color = colors.muted,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            Text(
                                when {
                                    telemetry == null -> "Mengukur…"
                                    telemetry?.latencyMs == null ->
                                        "Offline atau muse.ai tidak merespons."
                                    else -> "Diukur dari perangkat ini."
                                },
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                            // Tiga kolom dot-matrix: RAM HP, data profil,
                            // ukuran aplikasi (skala isi: %, /300 MB, /50 MB).
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val snap = telemetry
                                DotMatrixColumn(
                                    dark = dark,
                                    icon = Icons.Filled.Memory,
                                    percent = snap?.ramUsedPercent ?: 0,
                                    label = snap?.ramUsedPercent?.let { "$it% RAM HP" }
                                        ?: "RAM HP —"
                                )
                                DotMatrixColumn(
                                    dark = dark,
                                    icon = Icons.Filled.Storage,
                                    percent = snap?.let {
                                        ((it.profileDataMb * 100) / 300).toInt()
                                            .coerceIn(0, 100)
                                    } ?: 0,
                                    label = snap?.let { formatMb(it.profileDataMb) }
                                        ?: "—"
                                )
                                DotMatrixColumn(
                                    dark = dark,
                                    icon = Icons.Filled.Language,
                                    percent = snap?.let {
                                        ((it.appSizeMb * 100) / 50).toInt()
                                            .coerceIn(0, 100)
                                    } ?: 0,
                                    label = snap?.let { "${formatMb(it.appSizeMb)} App" }
                                        ?: "—"
                                )
                            }
                            // Info alpha.2/3 yang dipertahankan (teks kecil).
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val snap = telemetry
                                MonitorInfoRow(
                                    dark, "RAM perangkat",
                                    snap?.ramUsedPercent?.let {
                                        "$it% terpakai • Total " +
                                            "${formatMb(snap.ramTotalMb)} • " +
                                            "Tersedia ${formatMb(snap.ramAvailMb)}"
                                    } ?: "tidak tersedia"
                                )
                                MonitorInfoRow(
                                    dark, "Heap aplikasi",
                                    snap?.let {
                                        "${it.heapUsedMb} / ${it.heapMaxMb} MB"
                                    } ?: "…"
                                )
                                MonitorInfoRow(
                                    dark, "Ruang kosong",
                                    snap?.let { formatMb(it.freeSpaceMb) } ?: "…"
                                )
                                MonitorInfoRow(
                                    dark, "Versi WebView",
                                    snap?.webViewVersion ?: "tidak tersedia"
                                )
                            }
                            Text(
                                "Diperbarui tiap 5 detik selama halaman ini dibuka.",
                                color = colors.muted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                // Kartu Ringkasan Mingguan / Aktivitas 7 Hari.
                item {
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Ringkasan Mingguan",
                                        color = colors.muted,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "Aktivitas 7 Hari",
                                        color = colors.ink,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Pill(
                                    dark, "$totalOpensWeek sesi",
                                    colors.lightBlue, colors.navy
                                )
                            }
                            if (totalOpensWeek == 0) {
                                Text(
                                    "Belum ada data — buka akun akan tercatat di sini.",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            } else {
                                CapsuleBarChart(dark, weekValues, todayIndex = 6)
                            }
                            Text(
                                "Total $totalOpensWeek sesi dalam 7 hari terakhir.",
                                color = colors.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Data dicatat mulai alpha.2; 7 hari pertama " +
                                    "masih terisi sebagian.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                // Kartu Status & Kuota Akun.
                item {
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Status & Kuota Akun",
                                color = colors.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatTile(
                                    dark, "Tab RAM",
                                    "${warmIds.size}/${accounts.size}",
                                    Modifier.weight(1f),
                                    valueColor = colors.green
                                )
                                StatTile(
                                    dark, "Pesan Baru",
                                    "$totalUnread",
                                    Modifier.weight(1f),
                                    valueColor = colors.red,
                                    icon = Icons.Filled.Forum
                                )
                                StatTile(
                                    dark, "Kuota Sync",
                                    "$measuredCount/${accounts.size}",
                                    Modifier.weight(1f),
                                    valueColor = colors.cobalt
                                )
                            }
                            if (accounts.isEmpty()) {
                                Text(
                                    "Belum ada akun.",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                            accounts.forEach { account ->
                                MonitorAccountRow(
                                    dark = dark,
                                    account = account,
                                    warm = warmIds.contains(account.id),
                                    unread = unreadCounts[account.id] ?: 0,
                                    syncing = syncingId == account.id,
                                    onSync = {
                                        if (syncingId == account.id) return@MonitorAccountRow
                                        syncingId = account.id
                                        BrowserHost.syncQuota(context, account)
                                        notice = "Probe kuota ${account.label} " +
                                            "dijalankan di WebView akun."
                                        scope.launch {
                                            delay(3000)
                                            if (syncingId == account.id) {
                                                syncingId = null
                                            }
                                        }
                                    },
                                    onOpenDetail = onOpenDetail
                                )
                            }
                            Text(
                                "Ketuk baris akun untuk membuka layar detail agent.",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                notice?.let { text ->
                    item {
                        NovuCard(dark, fill = colors.lightBlue) {
                            Text(
                                text, color = colors.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Satu kolom dot-matrix di kartu Performa & Koneksi: grid 5x3 +
 *  ikon + label nilai. */
@Composable
private fun DotMatrixColumn(
    dark: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    percent: Int,
    label: String
) {
    val colors = palette(dark)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DotMatrixGrid(dark, percent)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon, contentDescription = null,
                tint = colors.muted, modifier = Modifier.size(16.dp)
            )
            Text(
                label, color = colors.ink,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/** Baris info kecil (label kiri, nilai kanan) di kartu Performa. */
@Composable
private fun MonitorInfoRow(dark: Boolean, label: String, value: String) {
    val colors = palette(dark)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label, color = colors.muted, fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            value, color = colors.ink, fontSize = 13.sp,
            fontWeight = FontWeight.Bold, maxLines = 1
        )
    }
}

/** Baris satu akun di kartu Status & Kuota: avatar + nama + lencana,
 *  status "Aktif di RAM • VM UNKNOWN", tombol Sync, baris Weekly
 *  dengan "Sisa N%" UTUH satu baris (perbaiki bug referensi: teks
 *  reset boleh terpotong, "Sisa N%" tidak pernah membungkus),
 *  bilah Weekly hijau, baris Additional. */
@Composable
private fun MonitorAccountRow(
    dark: Boolean,
    account: AccountRecord,
    warm: Boolean,
    unread: Int,
    syncing: Boolean,
    onSync: () -> Unit,
    onOpenDetail: (AccountRecord) -> Unit
) {
    val colors = palette(dark)
    val accent = accentColor(account.accentId)
    Surface(
        onClick = { onOpenDetail(account) },
        shape = RoundedCornerShape(20.dp),
        color = if (dark) colors.card else Color(0xFFEDF2F8)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    AvatarBadge(account.initials, accent, 44)
                    if (warm) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(12.dp)
                                .clip(CircleShape)
                                .background(colors.green)
                                .border(2.dp, colors.card, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            account.label,
                            color = colors.ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (unread > 0) {
                            Spacer(Modifier.width(6.dp))
                            UnreadBadge(unread)
                        }
                    }
                    Text(
                        (if (warm) "Aktif di RAM" else "Standby") +
                            " • VM UNKNOWN",
                        color = colors.muted,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onSync,
                    shape = RoundedCornerShape(999.dp),
                    color = colors.lightBlue
                ) {
                    Text(
                        if (syncing) "…" else "Sync",
                        color = colors.cobalt,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            horizontal = 14.dp, vertical = 8.dp
                        )
                    )
                }
            }
            if (account.weeklyQuotaPercent >= 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Weekly • " + if (account.quotaResetText.isNotBlank()) {
                            "Reset Batas mingguan diatur ulang pada " +
                                account.quotaResetText
                        } else {
                            "Reset belum diketahui"
                        },
                        color = colors.muted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Sisa ${100 - account.weeklyQuotaPercent}%",
                        color = colors.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                LinearProgressIndicator(
                    progress = {
                        account.weeklyQuotaPercent.coerceIn(0, 100) / 100f
                    },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = colors.green,
                    trackColor = colors.line
                )
                Text(
                    if (account.additionalQuotaPercent >= 0) {
                        "Additional: ${account.additionalQuotaPercent}% digunakan"
                    } else {
                        "Additional: belum diukur"
                    },
                    color = if (account.additionalQuotaPercent >= 0) {
                        colors.cobalt
                    } else {
                        colors.muted
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    "Kuota belum diukur — ketuk Sync atau buka akun untuk mengukur.",
                    color = colors.muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/** Tab Sesi v3.0.0-alpha.3 (dulu bagian dari halaman Monitoring
 *  alpha.2; kini tab sendiri): Sesi & RAM — Tab di RAM, Tab Aktif,
 *  Cookie Tersimpan. SATU-SATUNYA tempat kontrol sesi (Bebaskan semua
 *  / Tutup / Reset sesi); layar detail agent tidak punya tombol sesi.
 *  Telemetri (heap) hanya diperbarui saat tab ini dibuka. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionsScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    openAccountId: String?,
    sessionStarts: Map<String, Long>,
    onAccountsChange: (List<AccountRecord>) -> Unit,
    onCloseBrowser: () -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var telemetry by remember { mutableStateOf<TelemetrySnapshot?>(null) }
    var cookies by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var refreshing by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0L) }
    var notice by remember { mutableStateOf<String?>(null) }
    var confirmFreeAll by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<AccountRecord?>(null) }

    suspend fun refreshTelemetry() {
        telemetry = Telemetry.collect(context)
        cookies = accounts.associate { it.id to BrowserHost.hasCookies(it.id) }
    }

    // Perbarui telemetri tiap 5 detik — hanya selama tab ini tampil
    // (LaunchedEffect berhenti saat pengguna pindah tab).
    LaunchedEffect(accounts) {
        while (true) {
            runCatching { refreshTelemetry() }
            tick = System.currentTimeMillis()
            delay(5000)
        }
    }

    val warmIds = BrowserHost.warmIds()
    val cookiesOn = accounts.count { cookies[it.id] == true }

    fun closeWarm(account: AccountRecord) {
        if (account.id == openAccountId) onCloseBrowser()
        BrowserHost.release(account.id)
        notice = "WebView ${account.label} dibebaskan. Sesi login tetap tersimpan."
    }

    fun resetAccount(account: AccountRecord) {
        BrowserHost.resetSession(account.id)
        onAccountsChange(
            accounts.map {
                if (it.id == account.id) {
                    it.copy(
                        openCount = 0,
                        lastOpenedEpochMs = 0L,
                        lastOpenedText = "Belum dibuka",
                        weeklyQuotaPercent = -1,
                        additionalQuotaPercent = -1,
                        planName = "",
                        quotaResetText = "",
                        quotaMeasuredAtEpochMs = 0L,
                        panelApprovals = -1,
                        panelScheduled = -1
                    )
                } else {
                    it
                }
            }
        )
        notice = "Sesi ${account.label} direset. Buka lagi akun itu untuk masuk kembali."
        resetTarget = null
    }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                scope.launch {
                    runCatching { refreshTelemetry() }
                    tick = System.currentTimeMillis()
                    refreshing = false
                }
            },
            state = pullState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PageTitle(
                        dark, "Sesi", "Tab di RAM & cookie",
                        Modifier.padding(vertical = 8.dp)
                    )
                }
                // Kartu Sesi & RAM.
                item {
                    NovuCard(dark) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionTitle(dark, "Sesi & RAM")
                            Text(
                                "${warmIds.size} Tab di RAM",
                                color = colors.ink,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                style = tabularStyle
                            )
                            Text(
                                "Heap ${telemetry?.heapUsedMb ?: "…"} / " +
                                    "${telemetry?.heapMaxMb ?: "…"} MB • " +
                                    "Cookie tersimpan $cookiesOn/${accounts.size} profil",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                            GhostButton(
                                dark, "Bebaskan semua tab",
                                enabled = warmIds.isNotEmpty()
                            ) { confirmFreeAll = true }
                            Text(
                                "Tab Aktif",
                                color = colors.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (warmIds.isEmpty()) {
                                Text(
                                    "Tidak ada tab hangat.",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                            accounts.filter { warmIds.contains(it.id) }
                                .forEach { account ->
                                    val started = sessionStarts[account.id]
                                    val now = if (tick > 0) tick
                                    else System.currentTimeMillis()
                                    val liveSeconds = if (started != null) {
                                        account.totalSessionSeconds +
                                            (now - started) / 1000
                                    } else {
                                        account.totalSessionSeconds
                                    }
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
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "Total sesi " +
                                                    formatSessionDuration(liveSeconds) +
                                                    if (started != null) {
                                                        " • Sedang dibuka"
                                                    } else {
                                                        ""
                                                    },
                                                color = colors.muted,
                                                fontSize = 12.sp
                                            )
                                        }
                                        TextButton(onClick = { closeWarm(account) }) {
                                            Text("Tutup", color = colors.red)
                                        }
                                    }
                                }
                            Text(
                                "Cookie Tersimpan",
                                color = colors.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (accounts.isEmpty()) {
                                Text(
                                    "Belum ada akun.",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                            accounts.forEach { account ->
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
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (cookies[account.id] == true) {
                                                "Cookie tersimpan"
                                            } else {
                                                "Tanpa cookie"
                                            },
                                            color = colors.muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                    TextButton(onClick = { resetTarget = account }) {
                                        Text("Reset", color = colors.red)
                                    }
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
            }
        }
    }

    if (confirmFreeAll) {
        AlertDialog(
            onDismissRequest = { confirmFreeAll = false },
            title = { Text("Bebaskan semua tab?") },
            text = {
                Text(
                    "Semua WebView hangat ditutup dari memori. " +
                        "Sesi login tetap tersimpan."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (openAccountId != null) onCloseBrowser()
                        BrowserHost.releaseAll()
                        notice = "Semua tab hangat dibebaskan."
                        confirmFreeAll = false
                    }
                ) { Text("Bebaskan", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmFreeAll = false }) { Text("Batal") }
            }
        )
    }
    resetTarget?.let { account ->
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("Reset sesi ${account.label}?") },
            text = {
                Text(
                    "Cookie dan data sesi akun ini akan dihapus. " +
                        "Anda harus masuk lagi saat membuka akun ini."
                )
            },
            confirmButton = {
                TextButton(onClick = { resetAccount(account) }) {
                    Text("Reset", color = colors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }) { Text("Batal") }
            }
        )
    }
}

/** Arahan saat ikon anggota diketuk: buka akunnya, atau jelaskan kenapa belum bisa. */
private data class MemberOpenPrompt(
    val title: String,
    val message: String,
    val account: AccountRecord? = null
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceScreen(
    dark: Boolean,
    store: LocalStore,
    config: WorkspaceRecord,
    accounts: List<AccountRecord>,
    onOpenOwner: () -> Unit,
    onOpenAccount: (AccountRecord) -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Ruang Kerja", onOpenOwner)
        return
    }
    val context = LocalContext.current
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val driveFolderId = remember(config.driveFolderUrl) {
        LocalStore.driveFolderId(config.driveFolderUrl)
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
    fun accountForMember(memberId: String): AccountRecord? {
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
                ?: "Obrolan tim"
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
private fun TasksScreen(
    dark: Boolean,
    store: LocalStore,
    config: WorkspaceRecord,
    accounts: List<AccountRecord>,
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
                                                        error = WorkspaceApi.friendly(failure)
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
private fun SetupNeeded(
    dark: Boolean,
    title: String,
    onOpenOwner: () -> Unit
) {
    val colors = palette(dark)
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        PageTitle(dark, title)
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

@Composable
private fun OwnerScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onSaveConfig: (WorkspaceRecord) -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit,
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
                LocalStore.driveFolderId(draft.driveFolderUrl) == null ->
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
            supabaseUrl = LocalStore.normalizeSupabaseUrl(draft.supabaseUrl)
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
                                        LocalStore.driveFolderWebUrl(draft.driveFolderUrl)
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
                                val secret = store.bootstrapSecret(create = true)
                                if (secret == null) {
                                    error = "Rahasia penyiapan tidak dapat dibuat."
                                } else {
                                    val sql = context.assets.open("supabase_setup.sql")
                                        .bufferedReader().use { it.readText() }
                                        .replace(
                                            "__BOOTSTRAP_HASH__",
                                            LocalStore.sha256Hex(secret)
                                        )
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
private fun ParticipantsScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onBack: () -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit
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

    fun memberIdsFor(list: List<AccountRecord>): Map<String, String> {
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

/** HALAMAN PENGATURAN (v3.0.0-alpha.5, baru) — tata letak mengikuti
 *  screenshot referensi (ide umum, ditulis bersih): kartu versi
 *  (Cek Update dari repo kita + Releases), kartu Preferensi (bunyi
 *  geser kartu, pantau pesan latar, cek update otomatis, tampilan),
 *  kartu Memori WebView. Dibuka dari Profil Owner, bukan tab dock.
 *  Tombol "Bebaskan" di sini memanggil aksi yang SAMA dengan
 *  "Bebaskan semua tab" di tab Sesi (satu fungsi, dua jalan masuk —
 *  pengecualian dedup yang disengaja, mengikuti screenshot). */
@Composable
private fun SettingsScreen(
    dark: Boolean,
    store: LocalStore,
    onBack: () -> Unit,
    onDarkChange: (Boolean) -> Unit,
    updateInfo: ReleaseInfo?,
    updateChecking: Boolean,
    updateNotice: String?,
    onCheckUpdate: () -> Unit,
    onClearUpdateNotice: () -> Unit,
    onInstallUpdate: (ReleaseInfo) -> Unit
) {
    val colors = palette(dark)
    val context = LocalContext.current
    var cardSound by remember { mutableStateOf(store.cardSoundEnabled()) }
    var monitorBackground by remember { mutableStateOf(store.monitorBackground()) }
    var autoUpdateCheck by remember { mutableStateOf(store.autoUpdateCheck()) }
    var profileMb by remember { mutableStateOf<Long?>(null) }
    var confirmFree by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val appVersion = currentVersionName(context)
    val warmIds = BrowserHost.warmIds()

    // Ukuran data profil sekali saat halaman dibuka.
    LaunchedEffect(Unit) {
        profileMb = runCatching { Telemetry.collect(context).profileDataMb }.getOrNull()
    }

    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Judul + subjudul.
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        dark,
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "Kembali"
                    ) { onBack() }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Pengaturan",
                            color = colors.ink,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Update aplikasi, preferensi, dan memori",
                            color = colors.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            // Kartu versi.
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(
                                    id = R.drawable.logo_multi_muse_ai
                                ),
                                contentDescription = "Muse Multi",
                                modifier = Modifier.size(56.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Muse Multi v${appVersion.ifBlank { "-" }}",
                                    color = colors.ink,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    if (updateInfo != null) {
                                        "Pembaruan tersedia: ${updateInfo.tag}"
                                    } else {
                                        "Sudah versi terbaru"
                                    },
                                    color = if (updateInfo != null) {
                                        colors.cobalt
                                    } else {
                                        colors.muted
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onCheckUpdate,
                                enabled = !updateChecking,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.navy,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    if (updateChecking) "Memeriksa…" else "Cek Update",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    openUrl(
                                        context,
                                        "https://github.com/rafhystar-afk/" +
                                            "muse-multi-rh-tech/releases"
                                    )
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) { Text("Releases", fontWeight = FontWeight.Bold) }
                        }
                        if (updateInfo != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Pembaruan tersedia: ${updateInfo.tag} • " +
                                        UpdateCheck.formatSize(updateInfo.apkSizeBytes),
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onInstallUpdate(updateInfo) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.navy,
                                        contentColor = Color.White
                                    )
                                ) { Text("Unduh & Pasang", fontWeight = FontWeight.Bold) }
                            }
                        }
                        updateNotice?.let { text ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text,
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearUpdateNotice) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }
            }
            // Kartu Preferensi.
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Preferensi")
                        SettingToggleRow(
                            dark = dark,
                            title = "Bunyi Geser Kartu",
                            subtitle = "Putar efek suara ringan saat menukar kartu akun",
                            checked = cardSound,
                            onCheckedChange = {
                                cardSound = it
                                store.saveCardSoundEnabled(it)
                            }
                        )
                        SettingToggleRow(
                            dark = dark,
                            title = "Pantau Pesan Latar Belakang",
                            subtitle = "Deteksi balasan baru pada tab RAM aktif untuk badge pesan",
                            checked = monitorBackground,
                            onCheckedChange = {
                                monitorBackground = it
                                store.saveMonitorBackground(it)
                            }
                        )
                        SettingToggleRow(
                            dark = dark,
                            title = "Cek update otomatis saat dibuka",
                            subtitle = "Periksa rilis GitHub terbaru saat aplikasi dibuka.",
                            checked = autoUpdateCheck,
                            onCheckedChange = {
                                autoUpdateCheck = it
                                store.saveAutoUpdateCheck(it)
                            }
                        )
                        Text(
                            "Tampilan",
                            color = colors.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onDarkChange(false) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!dark) colors.navy else colors.line,
                                    contentColor = if (!dark) Color.White else colors.ink
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text("Terang", fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { onDarkChange(true) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (dark) colors.navy else colors.line,
                                    contentColor = if (dark) Color.White else colors.ink
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text("Gelap", fontWeight = FontWeight.Bold) }
                        }
                        Text(
                            "Lisensi Apache-2.0. Font Poppins (SIL Open Font License 1.1).",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            // Kartu Memori WebView.
            item {
                NovuCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(dark, "Memori WebView")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${warmIds.size} tab di RAM • " +
                                    (profileMb?.let { formatMb(it) } ?: "…") +
                                    " data profil",
                                color = colors.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { confirmFree = true },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    // Pil merah muda seperti di screenshot
                                    // referensi.
                                    containerColor = Color(0xFFEC4899),
                                    contentColor = Color.White
                                )
                            ) { Text("Bebaskan", fontWeight = FontWeight.Bold) }
                        }
                        Text(
                            "Menutup semua tab hangat. Akun harus dibuka lagi " +
                                "untuk mengukur kuota.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            notice?.let { text ->
                item {
                    NovuCard(dark, fill = colors.lightBlue) {
                        Text(
                            text, color = colors.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    // Konfirmasi Bebaskan — teks sama dengan dialog "Bebaskan semua
    // tab" di tab Sesi; aksinya satu fungsi yang sama.
    if (confirmFree) {
        AlertDialog(
            onDismissRequest = { confirmFree = false },
            title = { Text("Bebaskan semua tab?") },
            text = {
                Text(
                    "Semua WebView hangat ditutup dari memori. " +
                        "Sesi login tetap tersimpan."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        BrowserHost.releaseAll()
                        notice = "Semua tab hangat dibebaskan."
                        confirmFree = false
                    }
                ) { Text("Bebaskan", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmFree = false }) { Text("Batal") }
            }
        )
    }
}

/** Baris toggle di kartu Preferensi: judul + subteks + Switch. */
@Composable
private fun SettingToggleRow(
    dark: Boolean,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = palette(dark)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = colors.ink,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                subtitle,
                color = colors.muted,
                fontSize = 12.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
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

private fun agentPacket(
    config: WorkspaceRecord,
    account: AccountRecord,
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
