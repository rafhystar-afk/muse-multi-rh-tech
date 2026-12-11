package id.rhtech.musemulti

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = LocalStore(this)
        setContent { AppRoot(store) }
    }
}

private enum class Destination(val label: String) {
    ACCOUNTS("Akun"),
    MONITOR("Monitor"),
    SESSIONS("Sesi"),
    WORKSPACE("Ruang Kerja"),
    TASKS("Tugas")
}

@Composable
private fun AppRoot(store: LocalStore) {
    var dark by remember { mutableStateOf(store.darkTheme()) }
    var destination by remember { mutableStateOf(Destination.ACCOUNTS) }
    var accounts by remember { mutableStateOf(store.accounts()) }
    var config by remember { mutableStateOf(store.workspace()) }
    var openAccountId by remember { mutableStateOf<String?>(null) }
    var workspaceReturn by remember { mutableStateOf(false) }
    var showOwner by remember { mutableStateOf(false) }
    var showParticipants by remember { mutableStateOf(false) }
    val colors = palette(dark)

    fun persistAccounts(next: List<AccountRecord>) {
        accounts = next
        store.saveAccounts(next)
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
        workspaceReturn = fromWorkspace
        openAccountId = account.id
    }

    fun persistConfig(next: WorkspaceRecord) {
        config = next
        store.saveWorkspace(next)
    }

    // Hasil probe kuota dari WebView akun: simpan ke akun itu (hanya angka
    // hasil probe nyata; akun yang belum pernah dibuka tetap belum diukur).
    BrowserHost.onQuota = { accountId, percent, resetText ->
        val target = accounts.firstOrNull { it.id == accountId }
        if (target != null && target.weeklyQuotaPercent != percent) {
            persistAccounts(
                accounts.map {
                    if (it.id == accountId) {
                        it.copy(
                            weeklyQuotaPercent = percent,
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

    RhTheme(dark) {
        Surface(Modifier.fillMaxSize(), color = colors.canvas) {
            val openAccount = accounts.firstOrNull { it.id == openAccountId }
            when {
                openAccount != null -> BrowserScreen(
                    dark = dark,
                    account = openAccount,
                    backLabel = if (workspaceReturn) "Kembali ke Ruang Kerja" else null,
                    onBack = {
                        openAccountId = null
                        workspaceReturn = false
                    }
                )
                showParticipants -> ParticipantsScreen(
                    dark = dark,
                    store = store,
                    accounts = accounts,
                    config = config,
                    onToggleTheme = {
                        dark = !dark
                        store.saveDarkTheme(dark)
                    },
                    onBack = { showParticipants = false },
                    onAccountsChange = ::persistAccounts
                )
                showOwner -> OwnerScreen(
                    dark = dark,
                    store = store,
                    accounts = accounts,
                    config = config,
                    onToggleTheme = {
                        dark = !dark
                        store.saveDarkTheme(dark)
                    },
                    onBack = { showOwner = false },
                    onSaveConfig = ::persistConfig,
                    onAccountsChange = ::persistAccounts,
                    onOpenParticipants = { showParticipants = true }
                )
                else -> Scaffold(
                    containerColor = colors.canvas,
                    bottomBar = {
                        // Dock baru (alpha.22): pil mengambang membulat
                        // dengan bayangan lembut, BUKAN bilah standar
                        // menempel; tab aktif berupa pil biru berisi.
                        FloatingDock(
                            dark = dark,
                            destination = destination,
                            accountCount = accounts.size,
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
                            Destination.ACCOUNTS -> AccountsScreen(
                                dark = dark,
                                store = store,
                                accounts = accounts,
                                config = config,
                                onToggleTheme = {
                                    dark = !dark
                                    store.saveDarkTheme(dark)
                                },
                                onOpenOwner = { showOwner = true },
                                onAccountsChange = ::persistAccounts,
                                onOpenAccount = { account -> openAccount(account, false) }
                            )
                            Destination.MONITOR -> MonitorScreen(
                                dark = dark,
                                store = store,
                                accounts = accounts,
                                config = config,
                                onToggleTheme = {
                                    dark = !dark
                                    store.saveDarkTheme(dark)
                                },
                                onOpenOwner = { showOwner = true }
                            )
                            Destination.SESSIONS -> SessionsScreen(
                                dark = dark,
                                accounts = accounts,
                                onToggleTheme = {
                                    dark = !dark
                                    store.saveDarkTheme(dark)
                                },
                                onOpenAccount = { account -> openAccount(account, false) },
                                onAccountsChange = ::persistAccounts
                            )
                            Destination.WORKSPACE -> WorkspaceScreen(
                                dark = dark,
                                store = store,
                                config = config,
                                accounts = accounts,
                                onToggleTheme = {
                                    dark = !dark
                                    store.saveDarkTheme(dark)
                                },
                                onOpenOwner = { showOwner = true },
                                onOpenAccount = { account -> openAccount(account, true) }
                            )
                            Destination.TASKS -> TasksScreen(
                                dark = dark,
                                store = store,
                                config = config,
                                accounts = accounts,
                                onToggleTheme = {
                                    dark = !dark
                                    store.saveDarkTheme(dark)
                                },
                                onOpenOwner = { showOwner = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Ikon denyut (pulse) untuk tab Monitor — digambar sebagai garis
 *  polyline, karena Material Icons tidak menyediakan ikon denyut. */
@Composable
private fun PulseIcon(tint: Color, sizeDp: Int) {
    Canvas(Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.55f)
            lineTo(w * 0.30f, h * 0.55f)
            lineTo(w * 0.42f, h * 0.12f)
            lineTo(w * 0.56f, h * 0.88f)
            lineTo(w * 0.68f, h * 0.55f)
            lineTo(w, h * 0.55f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Ikon satu tab dock + lencana kecil di sudut ikon (mis. jumlah akun,
 *  "OK"). */
@Composable
private fun DockIcon(
    dark: Boolean,
    dest: Destination,
    tint: Color,
    sizeDp: Int,
    badge: String?
) {
    val colors = palette(dark)
    Box(contentAlignment = Alignment.Center) {
        when (dest) {
            Destination.ACCOUNTS -> Icon(
                Icons.Filled.Group,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(sizeDp.dp)
            )
            Destination.MONITOR -> PulseIcon(tint, sizeDp)
            Destination.SESSIONS -> Icon(
                Icons.Filled.History,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(sizeDp.dp)
            )
            Destination.WORKSPACE -> Icon(
                Icons.Filled.Forum,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(sizeDp.dp)
            )
            Destination.TASKS -> Icon(
                Icons.Filled.AssignmentTurnedIn,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(sizeDp.dp)
            )
        }
        if (badge != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-5).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.yellow)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badge,
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/** Satu tab dock mengambang: tab aktif berupa pil biru berisi (ikon +
 *  label sebaris, label selalu satu baris); tab nonaktif berupa ikon di
 *  atas label, label satu baris 10sp. */
@Composable
private fun DockTab(
    dark: Boolean,
    dest: Destination,
    selected: Boolean,
    badge: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    if (selected) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.blue,
            modifier = modifier.clickable(onClick = onClick)
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockIcon(dark, dest, Color.White, 20, badge)
                Spacer(Modifier.width(4.dp))
                Text(
                    dest.label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    } else {
        Column(
            modifier
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DockIcon(dark, dest, colors.muted, 22, badge)
            Spacer(Modifier.height(2.dp))
            Text(
                dest.label,
                color = colors.muted,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Dock baru (alpha.22): pil mengambang membulat dengan bayangan lembut.
 *  Tab aktif berukuran sesuai isi (pil biru), tab nonaktif berbagi sisa
 *  lebar — label "Ruang Kerja" muat satu baris dalam segala keadaan. */
@Composable
private fun FloatingDock(
    dark: Boolean,
    destination: Destination,
    accountCount: Int,
    onDestination: (Destination) -> Unit
) {
    val colors = palette(dark)
    Box(
        Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            border = BorderStroke(1.5.dp, colors.line),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Destination.values().forEach { dest ->
                    val selected = destination == dest
                    DockTab(
                        dark = dark,
                        dest = dest,
                        selected = selected,
                        badge = when (dest) {
                            Destination.ACCOUNTS -> accountCount.toString()
                            Destination.MONITOR -> "OK"
                            else -> null
                        },
                        modifier = if (selected) Modifier else Modifier.weight(1f),
                        onClick = { onDestination(dest) }
                    )
                }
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
    val context = LocalContext.current
    val colors = palette(dark)
    var webView by remember(account.id) { mutableStateOf<WebView?>(null) }
    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onBack()
    }
    Column(Modifier.fillMaxSize().background(colors.canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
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
                    color = colors.blue,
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
                    fontWeight = FontWeight.Black,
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

@Composable
private fun AvatarBadge(text: String, color: Color, size: Int = 46) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, Color.Black.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.ifBlank { "M" },
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size / 3).sp
        )
    }
}

@Composable
private fun AccountsScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onToggleTheme: () -> Unit,
    onOpenOwner: () -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit,
    onOpenAccount: (AccountRecord) -> Unit
) {
    val colors = palette(dark)
    var editing by remember { mutableStateOf<AccountRecord?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AccountRecord?>(null) }
    var filter by remember { mutableStateOf("semua") }
    val selected = accounts.count { it.workspaceEnabled }
    // Filter alpha.12: Aktif = pernah dibuka, Baru = belum pernah dibuka.
    val activeCount = accounts.count { it.openCount > 0 }
    val newCount = accounts.count { it.openCount == 0 }
    val filtered = when (filter) {
        "aktif" -> accounts.filter { it.openCount > 0 }
        "baru" -> accounts.filter { it.openCount == 0 }
        else -> accounts
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(
                dark,
                "MULTI MUSE.AI",
                "by RH TECH • ${accounts.size} akun",
                onToggleTheme,
                // Muat ulang: baca ulang akun tersimpan (jumlah dibuka,
                // terakhir dibuka, kuota hasil probe) lewat jalur biasa.
                onRefresh = { onAccountsChange(store.accounts()) }
            )
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    StickerCard(dark, fill = colors.softYellow, onClick = onOpenOwner) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(
                                config.owner.callName.take(1).uppercase(),
                                colors.yellow,
                                48
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Profil Owner • ${config.owner.callName}",
                                    color = colors.ink,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 17.sp
                                )
                                Text(
                                    "Atur Supabase dan Ruang Kerja di Profil Owner",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                            OutlinedButton(onClick = onOpenOwner) {
                                Text("Profil", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrimaryAction(
                            dark,
                            if (accounts.isNotEmpty() && accounts.all { it.workspaceEnabled }) {
                                "Batalkan semua akun terhubung"
                            } else {
                                "Pilih semua akun terhubung"
                            },
                            onClick = {
                                val allSelected = accounts.isNotEmpty() &&
                                    accounts.all { it.workspaceEnabled }
                                onAccountsChange(
                                    accounts.map { it.copy(workspaceEnabled = !allSelected) }
                                )
                            }
                        )
                        Text(
                            "Pilihan peserta belum menghubungkan agent; paket " +
                                "penyiapan tetap harus diberikan ke tiap akun Muse.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
                if (!BrowserHost.multiProfileSupported) {
                    item {
                        StickerCard(dark, fill = colors.softBlue) {
                            Text(
                                "Perangkat/WebView ini tidak mendukung profil terpisah. " +
                                    "Akun dapat berbagi data masuk.",
                                color = colors.ink,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                // Node Profil Akun + bilah filter alpha.12.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Node Profil Akun",
                                color = colors.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${filtered.size}/${accounts.size} profil",
                                color = colors.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(colors.softBlue, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.card,
                            contentColor = colors.ink,
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                colors.line
                            )
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    Triple("semua", "Semua", accounts.size),
                                    Triple("aktif", "Aktif", activeCount),
                                    Triple("baru", "Baru", newCount)
                                ).forEach { (value, label, count) ->
                                    val isSelected = filter == value
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (isSelected) colors.softBlue
                                                else Color.Transparent
                                            )
                                            .clickable { filter = value }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                label,
                                                color = if (isSelected) colors.ink
                                                else colors.muted,
                                                fontWeight = if (isSelected) {
                                                    FontWeight.Black
                                                } else {
                                                    FontWeight.Normal
                                                },
                                                fontSize = 14.sp
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) colors.yellow
                                                        else colors.line.copy(alpha = 0.35f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    count.toString(),
                                                    color = if (isSelected) Color.Black
                                                    else colors.muted,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        StickerCard(dark) {
                            Text(
                                if (accounts.isEmpty()) {
                                    "Belum ada akun. Tambahkan akun pertama Anda."
                                } else {
                                    "Tidak ada profil pada filter ini."
                                },
                                color = colors.ink
                            )
                        }
                    }
                }
                items(filtered, key = { it.id }) { account ->
                    val accent = accentColor(account.accentId)
                    AccentStripeCard(dark, accent, onClick = { onOpenAccount(account) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(account.initials, accent)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    // Baris 1: nama + pil status (satu baris).
                                    // Pil status jujur: "Online" hanya bila
                                    // WebView akun sedang hangat; bila tidak,
                                    // tampilkan kondisi terakhir yang diketahui.
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val warm = BrowserHost.warmIds().contains(account.id)
                                        val pillText = when {
                                            warm -> "Online"
                                            account.openCount > 0 -> "Pernah dibuka"
                                            else -> "Baru"
                                        }
                                        val pillFill = when {
                                            warm -> colors.softGreen
                                            account.openCount > 0 -> colors.softBlue
                                            else -> colors.softYellow
                                        }
                                        val pillInk = when {
                                            warm -> colors.green
                                            account.openCount > 0 -> colors.blue
                                            else -> colors.amberText
                                        }
                                        Text(
                                            account.label,
                                            color = colors.ink,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            pillText,
                                            color = pillInk,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .background(
                                                    pillFill,
                                                    RoundedCornerShape(999.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    // Baris 2: peran. Satu baris nama+pil+peran
                                    // tidak muat untuk kombinasi terpanjang
                                    // (pil "Pernah dibuka" + peran panjang) di
                                    // ponsel 360dp, jadi peran tampil di bawah
                                    // nama seperti mockup simulasi yang
                                    // disetujui Bos.
                                    Text(
                                        account.workspaceRole,
                                        color = colors.muted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { editing = account },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Ubah akun",
                                        tint = colors.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deleting = account },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus akun",
                                        tint = colors.red,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                    onCheckedChange = { enabled ->
                                        onAccountsChange(
                                            accounts.map {
                                                if (it.id == account.id) {
                                                    it.copy(workspaceEnabled = enabled)
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = accent,
                                        checkedThumbColor = Color.White
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${account.openCount}x dibuka • ${account.lastOpenedText}",
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "muse.ai • Buka akun utk auto-sync",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            // Bilah kuota hanya bila hasil probe nyata
                            // tersimpan; bila belum, tampilkan teks jujur.
                            if (account.weeklyQuotaPercent >= 0) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Kuota mingguan",
                                            color = colors.muted,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${account.weeklyQuotaPercent}% terpakai",
                                            color = colors.ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { account.weeklyQuotaPercent / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.blue,
                                        trackColor = colors.line
                                    )
                                    if (account.quotaResetText.isNotBlank()) {
                                        Text(
                                            account.quotaResetText,
                                            color = colors.muted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    "Kuota belum diukur",
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                // Tombol "Buka" BIRU SOLID (alpha.12),
                                // bukan outline.
                                Button(
                                    onClick = { onOpenAccount(account) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.blue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        Icons.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buka", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = { creating = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.yellow,
                contentColor = Color.Black
            )
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Tambah", fontWeight = FontWeight.Bold)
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
    editing?.let { account ->
        AccountDialog(
            dark = dark,
            title = "Ubah akun",
            initial = account,
            onDismiss = { editing = null },
            onSave = { updated ->
                onAccountsChange(accounts.map { if (it.id == updated.id) updated else it })
                editing = null
            }
        )
    }
    deleting?.let { account ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus akun?") },
            text = {
                Text(
                    "Akun ${account.label} dan profil WebView-nya akan dihapus dari aplikasi."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        BrowserHost.forget(account.id)
                        onAccountsChange(accounts.filterNot { it.id == account.id })
                        deleting = null
                    }
                ) { Text("Hapus", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Batal") }
            }
        )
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(520.dp)
            ) {
                item {
                    TextFieldBox(dark, label, { label = it }, "Nama akun")
                }
                item {
                    TextFieldBox(
                        dark,
                        avatar,
                        { avatar = it.take(2) },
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
                        dark,
                        memberId,
                        { memberId = it.lowercase(Locale.ROOT).trim() },
                        "ID anggota (opsional)",
                        supporting = "Kosongkan untuk dibuat dari nama akun."
                    )
                }
                item {
                    TextFieldBox(dark, role, { role = it }, "Peran di Ruang Kerja")
                }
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

@Composable
private fun OwnerScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onSaveConfig: (WorkspaceRecord) -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit,
    onOpenParticipants: () -> Unit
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
        AppHeader(
            dark,
            "MULTI MUSE.AI",
            "Profil Owner • ${config.owner.callName}",
            onToggleTheme,
            // Muat ulang: baca ulang konfigurasi tersimpan ke draf.
            onRefresh = {
                draft = store.workspace()
                notice = null
                error = null
            }
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.blue
                )
            }
            Text(
                "Kembali",
                color = colors.blue,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }
            )
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                StickerCard(dark) {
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
                StickerCard(dark) {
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
                        PrimaryAction(dark, "Simpan konfigurasi") {
                            if (saveDraft()) notice = "Konfigurasi tersimpan terenkripsi."
                        }
                    }
                }
            }
            item {
                StickerCard(dark) {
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
                StickerCard(dark) {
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
                                SecondaryAction(dark, "Uji folder") {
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
                                SecondaryAction(dark, "Buka Drive") {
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
                StickerCard(dark) {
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
                                    Spacer(Modifier.width(10.dp))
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
                                                containerColor = colors.blue,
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
                StickerCard(dark, fill = colors.softBlue) {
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
                        SecondaryAction(dark, "1. Salin SQL penyiapan") {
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
                        SecondaryAction(dark, "2. Buka SQL Editor Supabase") {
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
                        PrimaryAction(
                            dark,
                            if (busy) "Menyiapkan…" else "3. Selesaikan penyiapan",
                            enabled = !busy
                        ) {
                            if (!saveDraft()) return@PrimaryAction
                            val secret = store.bootstrapSecret(create = false)
                            if (secret.isNullOrBlank()) {
                                error = "Salin dan jalankan SQL penyiapan terlebih dahulu."
                                return@PrimaryAction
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
                StickerCard(
                    dark,
                    onClick = { if (saveDraft()) onOpenParticipants() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Peserta Ruang Kerja",
                                color = colors.ink,
                                fontWeight = FontWeight.Black,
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
            notice?.let { text ->
                item {
                    StickerCard(dark, fill = colors.softYellow) {
                        Text(text, color = colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            error?.let { text ->
                item {
                    StickerCard(dark) {
                        Text(text, color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Halaman Peserta Ruang Kerja (alpha.17).
 *
 *  Menyalakan toggle "Ikut Ruang Kerja" langsung membuat/mengaktifkan
 *  anggota + tokennya lewat mm_upsert_agent — tanpa langkah "buat paket"
 *  manual. Paket dibuat otomatis dari data Profil Owner yang tersimpan
 *  (Project URL + publishable key, bukan diketik ulang) ditambah token
 *  anggota yang baru dibuat; Bos menyalin paket dan menempelkannya SATU
 *  KALI ke chat agent.
 *
 *  Batasan jujur yang tertulis di halaman ini: aplikasi tidak bisa
 *  mendorong paket langsung ke akun Muse agent lain, jadi satu tempel
 *  pertama oleh Bos tetap diperlukan. Setelah itu agent tidak perlu
 *  meminta URL, kunci, atau token lagi.
 *
 *  Status per agent dihitung dari paket tersimpan dan last_active_at
 *  (diisi server pada setiap panggilan RPC agent):
 *  - "Paket siap": paket ada, token belum pernah dipakai.
 *  - "Paket sudah ditempel": token pernah dipakai, terakhir aktif
 *    lebih dari 10 menit lalu.
 *  - "Terhubung": token dipakai dalam 10 menit terakhir. */
@Composable
private fun ParticipantsScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onToggleTheme: () -> Unit,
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

    /** ID anggota per akun, sama logikanya dengan OwnerScreen: pakai ID
     *  tersimpan bila ada, kalau tidak dibuat dari nama akun, dan
     *  dibuat unik agar tidak bentrok dengan Owner atau agent lain. */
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
        AppHeader(
            dark,
            "MULTI MUSE.AI",
            "Peserta Ruang Kerja • Paket agent otomatis",
            onToggleTheme,
            // Muat ulang: baca ulang status aktif tiap agent.
            onRefresh = { refreshTick++ }
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = colors.blue
                )
            }
            Text(
                "Kembali ke Profil Owner",
                color = colors.blue,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable { onBack() }
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Peserta Ruang Kerja",
                color = colors.ink,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { refreshTick++ }) {
                Text("Muat ulang status", fontWeight = FontWeight.Bold)
            }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    StickerCard(dark) {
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
                    lastActive.isBlank() -> "Paket siap" to colors.blue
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
                AccentStripeCard(dark, accentColor(account.accentId)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(account.initials, accentColor(account.accentId), 48)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    account.label,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Black,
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
                                Text(
                                    status.first,
                                    color = status.second,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(
                                            status.second.copy(alpha = 0.16f),
                                            RoundedCornerShape(999.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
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
                                    checkedTrackColor = accentColor(account.accentId),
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
                                        containerColor = colors.blue,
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
                StickerCard(dark, fill = colors.softYellow) {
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
                    StickerCard(dark, fill = colors.softYellow) {
                        Text(text, color = colors.ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            error?.let { text ->
                item {
                    StickerCard(dark) {
                        Text(text, color = colors.red, fontWeight = FontWeight.SemiBold)
                    }
                }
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

@Composable
private fun SetupNeeded(
    dark: Boolean,
    title: String,
    onToggleTheme: () -> Unit,
    onOpenOwner: () -> Unit
) {
    val colors = palette(dark)
    Column(Modifier.fillMaxSize()) {
        AppHeader(dark, "MULTI MUSE.AI", title, onToggleTheme)
        Box(
            Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            StickerCard(dark, fill = colors.softBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(
                        dark,
                        "Penyiapan belum selesai",
                        "Isi Supabase dan selesaikan penyiapan di Profil Owner."
                    )
                    PrimaryAction(dark, "Buka Profil Owner", onClick = onOpenOwner)
                }
            }
        }
    }
}

/** Arahan saat ikon anggota diketuk: buka akunnya, atau jelaskan kenapa belum bisa. */
private data class MemberOpenPrompt(
    val title: String,
    val message: String,
    val account: AccountRecord? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceScreen(
    dark: Boolean,
    store: LocalStore,
    config: WorkspaceRecord,
    accounts: List<AccountRecord>,
    onToggleTheme: () -> Unit,
    onOpenOwner: () -> Unit,
    onOpenAccount: (AccountRecord) -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, config.workspaceName, onToggleTheme, onOpenOwner)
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
    var error by remember { mutableStateOf<String?>(null) }
    var decidingApproval by remember { mutableStateOf<Pair<ApprovalRecord, String>?>(null) }
    var decisionNote by remember { mutableStateOf("") }
    var decidingChoice by remember {
        mutableStateOf<Pair<ChoiceSetRecord, ChoiceOptionRecord>?>(null)
    }
    var memberPrompt by remember { mutableStateOf<MemberOpenPrompt?>(null) }
    var sectionsExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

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

    Column(Modifier.fillMaxSize()) {
        AppHeader(
            dark,
            "MULTI MUSE.AI",
            snapshot?.members?.takeIf { it.isNotEmpty() }
                ?.let { "Ruang Kerja • ${it.size} agent · terhubung" }
                ?: "Ruang Kerja • Obrolan tim",
            onToggleTheme,
            onRefresh = { scope.launch { refresh() } }
        )
        snapshot?.members?.takeIf { it.isNotEmpty() }?.let { members ->
            // Tata letak alpha.13: baris chip "@id" kecil dengan titik warna.
            // Ketuk chip membuka muse.ai agent itu (alpha.16); tahan lama
            // menyisipkan @mention seperti alpha.13.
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
                                            parseHexColor(member.colorHex, colors.blue)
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
                CircularProgressIndicator(color = colors.blue)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (config.legacyCompatibilityMode) {
                    item {
                        StickerCard(dark, fill = colors.softYellow) {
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
                        StickerCard(dark) {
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
                                    (member?.displayName ?: message.memberId).take(1).uppercase(),
                                    parseHexColor(member?.colorHex ?: "", colors.blue),
                                    36
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(if (mine) 0.84f else 0.78f),
                            shape = RoundedCornerShape(18.dp),
                            color = if (mine) colors.softYellow else colors.card,
                            contentColor = colors.ink,
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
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
                                        fontWeight = FontWeight.Black,
                                        color = colors.ink,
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
                                                tint = colors.red,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                                Text(message.body, color = colors.ink)
                                if (message.fileUrl.isNotBlank()) {
                                    FileCard(
                                        dark = dark,
                                        message = message,
                                        onOpen = { openUrl(context, message.fileUrl) }
                                    )
                                }
                                Text(
                                    WorkspaceApi.messageTime(message.createdAt),
                                    color = colors.muted,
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
        val pendingApprovals = approvals.filter { it.status == "pending" }
        val sortedApprovals = approvals.sortedWith(
            compareByDescending<ApprovalRecord> { it.status == "pending" }
                .thenByDescending { it.id }
        )
        val members = snapshot?.members.orEmpty()
        if (approvals.isNotEmpty() || choiceSets.isNotEmpty()) {
            // Strip ringkas yang bisa dilipat, tepat di atas composer.
            // Tertutup = halaman tampil seperti alpha.13 (pesan + composer).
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
                        SectionBanner(
                            dark,
                            colors.softYellow,
                            "Persetujuan menunggu • ${pendingApprovals.size}",
                            onClick = { sectionsExpanded = !sectionsExpanded }
                        )
                    }
                } else if (approvals.isNotEmpty()) {
                    Box(Modifier.weight(1f)) {
                        SectionBanner(
                            dark,
                            colors.softYellow,
                            "Persetujuan • ${approvals.size}",
                            onClick = { sectionsExpanded = !sectionsExpanded }
                        )
                    }
                }
                if (choiceSets.isNotEmpty()) {
                    Box(Modifier.weight(1f)) {
                        SectionBanner(
                            dark,
                            colors.softBlue,
                            "Pilihan untuk Bos • ${choiceSets.size}",
                            onClick = { sectionsExpanded = !sectionsExpanded }
                        )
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
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        // SATU banner untuk seluruh bagian pilihan,
                        // bukan satu banner per set pilihan.
                        if (choiceSets.isNotEmpty()) {
                            item {
                                SectionBanner(
                                    dark,
                                    colors.softBlue,
                                    "Pilihan untuk Bos • ${choiceSets.size}"
                                )
                            }
                        }
                        items(choiceSets.take(3), key = { "choice-${it.id}" }) { set ->
                            if (set.title.isNotBlank()) {
                                Text(
                                    set.title,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Black,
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
            FloatingActionButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isEmpty() || busy) return@FloatingActionButton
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
                containerColor = colors.yellow,
                contentColor = Color.Black
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.Black)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim")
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
                        SecondaryAction(dark, "Buka folder Drive") {
                            driveFolderId?.let {
                                openUrl(
                                    context,
                                    "https://drive.google.com/drive/folders/$it"
                                )
                            }
                        }
                        TextFieldBox(
                            dark,
                            fileName,
                            { fileName = it },
                            "Nama berkas"
                        )
                        TextFieldBox(
                            dark,
                            fileUrl,
                            { fileUrl = it },
                            "Tautan berkas Drive",
                            keyboardType = KeyboardType.Uri,
                            supporting = "Tempel tautan berkas dari Drive."
                        )
                        TextFieldBox(
                            dark,
                            fileSizeText,
                            { fileSizeText = it },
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
                        dark,
                        decisionNote,
                        { decisionNote = it },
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
                                    config,
                                    token,
                                    approval.id,
                                    decision,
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
                    Text(option.label, fontWeight = FontWeight.Black, fontSize = 16.sp)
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
                                WorkspaceApi.decideChoice(
                                    config,
                                    token,
                                    set.id,
                                    option.id
                                )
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
    StickerCard(dark, fill = colors.softBlue) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Description,
                    contentDescription = "Berkas Drive",
                    tint = colors.blue,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        message.fileName.ifBlank { "Berkas Drive" },
                        color = colors.ink,
                        fontWeight = FontWeight.Black,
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
            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.blue,
                    contentColor = Color.White
                ),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
            ) { Text("Buka / Unduh", fontWeight = FontWeight.Bold) }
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
        else -> colors.softYellow
    }
    val statusTextColor = when (approval.status) {
        "approved" -> colors.green
        "rejected" -> colors.red
        else -> colors.amberText
    }
    StickerCard(dark) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(
                    (requester?.displayName ?: approval.requesterMemberId).take(1).uppercase(),
                    parseHexColor(requester?.colorHex ?: "", colors.blue),
                    36
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        (requester?.displayName ?: approval.requesterMemberId).uppercase(),
                        color = colors.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                    Text(
                        WorkspaceApi.approvalTime(approval.createdAt),
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusFill,
                    contentColor = statusTextColor,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
                ) {
                    Text(
                        statusLabel,
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                approval.action,
                color = colors.ink,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
            if (approval.detail.isNotBlank()) {
                Text(approval.detail, color = colors.muted, fontSize = 13.sp)
            }
            if (approval.reason.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Alasan:", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(approval.reason, color = colors.muted, fontSize = 13.sp)
                }
            }
            if (approval.impact.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Dampak:", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(approval.impact, color = colors.muted, fontSize = 13.sp)
                }
            }
            if (approval.note.isNotBlank()) {
                Text(
                    "Catatan Owner: ${approval.note}",
                    color = colors.ink,
                    fontSize = 13.sp
                )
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
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.green,
                            contentColor = Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
                    ) { Text("Setuju", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onDecide("rejected") },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.red,
                            contentColor = Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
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
    StickerCard(
        dark,
        borderColor = if (chosen) colors.blue else null
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (chosen) colors.blue else colors.muted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(letter, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    option.label,
                    color = colors.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                if (chosen) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.softGreen,
                        contentColor = colors.green,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
                    ) {
                        Text(
                            "Dipilih",
                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (chosen) colors.blue else colors.muted.copy(alpha = 0.25f),
                    contentColor = if (chosen) Color.White else colors.ink,
                    disabledContainerColor = if (chosen) colors.blue else colors.muted.copy(alpha = 0.25f),
                    disabledContentColor = if (chosen) Color.White else colors.ink
                ),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.line)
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
    onToggleTheme: () -> Unit,
    onOpenOwner: () -> Unit
) {
    val token = remember(config) { store.deviceToken() }
    if (!config.ready || token.isNullOrBlank()) {
        SetupNeeded(dark, "Tugas", onToggleTheme, onOpenOwner)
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
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(
                dark,
                "MULTI MUSE.AI",
                "Tugas • Progres tersinkron dengan agent",
                onToggleTheme,
                onRefresh = { scope.launch { refresh() } }
            )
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
                    CircularProgressIndicator(color = colors.blue)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    error?.let { text ->
                        item { Text(text, color = colors.red, fontWeight = FontWeight.SemiBold) }
                    }
                    if (shown.isEmpty()) {
                        item {
                            StickerCard(dark) {
                                Text("Belum ada tugas pada filter ini.", color = colors.muted)
                            }
                        }
                    }
                    items(shown, key = { it.id }) { task ->
                        val owner = members.firstOrNull { it.id == task.ownerMemberId }
                        val steps = stepsByTask[task.id].orEmpty()
                        val doneSteps = steps.count { it.isDone }
                        StickerCard(dark) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            task.title,
                                            color = colors.ink,
                                            fontWeight = FontWeight.Black,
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
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = when (task.status) {
                                            "selesai" -> colors.green
                                            "berjalan" -> colors.blue
                                            else -> colors.yellow
                                        },
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            task.status.replaceFirstChar {
                                                it.titlecase(Locale.ROOT)
                                            },
                                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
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
                                                            config,
                                                            token,
                                                            task.id,
                                                            status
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
                                                    WorkspaceApi.deleteTask(
                                                        config,
                                                        token,
                                                        task.id
                                                    )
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
                                                                config,
                                                                token,
                                                                step.stepId,
                                                                checked
                                                            )
                                                            loadSteps(task.id)
                                                        } catch (failure: Exception) {
                                                            error =
                                                                WorkspaceApi.friendly(failure)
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
                                                                config,
                                                                token,
                                                                step.stepId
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
                                        FloatingActionButton(
                                            onClick = {
                                                val title = stepDrafts[task.id]
                                                    .orEmpty().trim()
                                                if (title.isNotEmpty()) {
                                                    scope.launch {
                                                        try {
                                                            WorkspaceApi.createStep(
                                                                config,
                                                                token,
                                                                task.id,
                                                                title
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
                                            containerColor = colors.yellow,
                                            contentColor = Color.Black,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Tambah langkah")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { creating = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
            containerColor = colors.yellow,
            contentColor = Color.Black
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Tambah tugas")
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

/** Halaman Monitor (baru, alpha.20): angka hanya dari data nyata —
 *  status akun lokal, tabel approvals & tasks Supabase, dan pesan Ruang
 *  Kerja yang terbaca. Kuota mingguan HANYA dari probe WebView akun yang
 *  sudah dibuka; akun yang belum pernah dibuka tampil "belum diukur". */
@Composable
private fun MonitorScreen(
    dark: Boolean,
    store: LocalStore,
    accounts: List<AccountRecord>,
    config: WorkspaceRecord,
    onToggleTheme: () -> Unit,
    onOpenOwner: () -> Unit
) {
    val colors = palette(dark)
    val scope = rememberCoroutineScope()
    val token = store.deviceToken() ?: ""
    var snapshot by remember { mutableStateOf<SnapshotRecord?>(null) }
    var approvals by remember { mutableStateOf<List<ApprovalRecord>>(emptyList()) }
    var tasks by remember { mutableStateOf<List<TaskRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        if (!config.workspaceEnabled || token.isBlank()) return
        loading = true
        try {
            snapshot = WorkspaceApi.snapshot(config, token)
            approvals = WorkspaceApi.approvals(config, token)
            tasks = WorkspaceApi.tasks(config, token)
            error = null
        } catch (failure: Exception) {
            error = WorkspaceApi.friendly(failure)
        } finally {
            loading = false
        }
    }

    LaunchedEffect(config, token) { refresh() }

    if (!config.workspaceEnabled || token.isBlank()) {
        SetupNeeded(dark, "Monitor", onToggleTheme, onOpenOwner)
        return
    }

    // "Online" = WebView akun sedang hangat di aplikasi ini.
    val warmIds = BrowserHost.warmIds()
    val onlineCount = accounts.count { warmIds.contains(it.id) }
    val pendingApprovals = approvals.filter { it.status == "pending" }
    val scheduledCount = tasks.count { it.status == "antre" || it.status == "berjalan" }
    val activity = WorkspaceApi.messagesPerDay(snapshot?.messages.orEmpty())
    val measuredCount = accounts.count { it.weeklyQuotaPercent >= 0 }

    Column(Modifier.fillMaxSize()) {
        AppHeader(
            dark,
            "MULTI MUSE.AI",
            "Monitor • Kuota & aktivitas semua akun",
            onToggleTheme,
            onRefresh = { scope.launch { refresh() } }
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (error != null) {
                item {
                    StickerCard(dark, fill = colors.softRed) {
                        Text(error ?: "", color = colors.ink, fontSize = 13.sp)
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonitorStatCard(
                        dark,
                        "Online",
                        onlineCount.toString(),
                        colors.green,
                        Modifier.weight(1f)
                    )
                    MonitorStatCard(
                        dark,
                        "Approval",
                        pendingApprovals.size.toString(),
                        colors.amberText,
                        Modifier.weight(1f)
                    )
                    MonitorStatCard(
                        dark,
                        "Terjadwal",
                        scheduledCount.toString(),
                        colors.blue,
                        Modifier.weight(1f)
                    )
                }
            }
            item {
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Kuota mingguan",
                                color = colors.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (measuredCount > 0) {
                                Text(
                                    "Live",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(colors.green, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "Diukur dari WebView akun yang sudah dibuka. " +
                                "Akun yang belum dibuka menampilkan \"belum diukur\".",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        if (accounts.isEmpty()) {
                            Text("Belum ada akun.", color = colors.muted, fontSize = 13.sp)
                        }
                        for (account in accounts) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        account.label,
                                        color = colors.ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (account.weeklyQuotaPercent >= 0) {
                                        Text(
                                            "${account.weeklyQuotaPercent}% terpakai",
                                            color = colors.ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Text(
                                            "belum diukur",
                                            color = colors.muted,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                if (account.weeklyQuotaPercent >= 0) {
                                    LinearProgressIndicator(
                                        progress = { account.weeklyQuotaPercent / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = colors.blue,
                                        trackColor = colors.line
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Aktivitas 7 hari",
                            color = colors.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        Text(
                            "Pesan Ruang Kerja per hari, dari snapshot yang terbaca.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                        if (loading && snapshot == null) {
                            CircularProgressIndicator(color = colors.blue)
                        } else if (activity.sumOf { it.second } == 0) {
                            Text(
                                "Belum ada pesan dalam 7 hari terakhir.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                        } else {
                            ActivityBarChart(dark, activity)
                        }
                    }
                }
            }
            item {
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Butuh perhatian",
                            color = colors.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        if (pendingApprovals.isEmpty()) {
                            Text(
                                "Tidak ada yang menunggu keputusan Owner.",
                                color = colors.muted,
                                fontSize = 13.sp
                            )
                        } else {
                            Text(
                                "${pendingApprovals.size} persetujuan menunggu keputusan Owner.",
                                color = colors.ink,
                                fontSize = 13.sp
                            )
                            for (approval in pendingApprovals.take(3)) {
                                Text(
                                    "• ${approval.action} — @${approval.requesterMemberId}",
                                    color = colors.muted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitorStatCard(
    dark: Boolean,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = palette(dark)
    StickerCard(dark, modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                value,
                color = accent,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Text(label, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActivityBarChart(dark: Boolean, data: List<Pair<String, Int>>) {
    val colors = palette(dark)
    val max = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        for ((day, count) in data) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    if (count > 0) count.toString() else "",
                    color = colors.muted,
                    fontSize = 11.sp
                )
                Box(
                    Modifier
                        .width(22.dp)
                        .height((8 + count * 64 / max).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (count > 0) colors.blue else colors.line)
                )
                Text(day, color = colors.muted, fontSize = 11.sp)
            }
        }
    }
}

/** Halaman Sesi & Memori (baru, alpha.20): semua tombol bekerja pada
 *  WebView/cookie akun yang bersangkutan — "Bebaskan" menghancurkan
 *  WebView tanpa menghapus login, "Reset sesi" menghapus cookie &
 *  storage profil akun itu (dengan konfirmasi). */
@Composable
private fun SessionsScreen(
    dark: Boolean,
    accounts: List<AccountRecord>,
    onToggleTheme: () -> Unit,
    onOpenAccount: (AccountRecord) -> Unit,
    onAccountsChange: (List<AccountRecord>) -> Unit
) {
    val colors = palette(dark)
    var warmIds by remember { mutableStateOf(BrowserHost.warmIds()) }
    var resetTarget by remember { mutableStateOf<AccountRecord?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun refreshWarm() {
        warmIds = BrowserHost.warmIds()
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(
            dark,
            "MULTI MUSE.AI",
            "Sesi & Memori • Kelola tab & cookie login",
            onToggleTheme,
            // Muat ulang: baca ulang daftar WebView yang sedang hangat.
            onRefresh = { refreshWarm() }
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (notice != null) {
                item {
                    StickerCard(dark, fill = colors.softGreen) {
                        Text(notice ?: "", color = colors.ink, fontSize = 13.sp)
                    }
                }
            }
            item {
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${warmIds.size} sesi hangat",
                                color = colors.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${warmIds.size}/${accounts.size.coerceAtLeast(1)} akun",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (accounts.isEmpty()) 0f
                                else warmIds.size / accounts.size.toFloat()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.blue,
                            trackColor = colors.line
                        )
                        Text(
                            "Sesi hangat adalah WebView akun yang masih di memori. " +
                                "Membebaskannya tidak menghapus login.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            item {
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Memori aplikasi",
                            color = colors.ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${warmIds.size} WebView hangat",
                                color = colors.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "dari ${accounts.size} akun",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (accounts.isEmpty()) 0f
                                else warmIds.size / accounts.size.toFloat()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.green,
                            trackColor = colors.line
                        )
                        Text(
                            "Aplikasi ini tidak membatasi jumlah WebView hangat; " +
                                "bebaskan sesi yang tidak dipakai dengan tombol Bebaskan.",
                            color = colors.muted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            if (accounts.isEmpty()) {
                item {
                    StickerCard(dark) {
                        Text("Belum ada akun.", color = colors.ink)
                    }
                }
            }
            items(accounts, key = { it.id }) { account ->
                val warm = warmIds.contains(account.id)
                StickerCard(dark) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(account.initials, accentColor(account.accentId))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    account.label,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 17.sp,
                                    maxLines = 1
                                )
                                Text(
                                    sessionStatusText(account, warm),
                                    color = colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                            if (BrowserHost.multiProfileSupported) {
                                Text(
                                    "Cookie aman",
                                    color = colors.green,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(
                                            colors.softGreen,
                                            RoundedCornerShape(999.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (!BrowserHost.multiProfileSupported) {
                            Text(
                                "Perangkat ini tidak mendukung profil WebView terpisah; " +
                                    "cookie akun berbagi penyimpanan WebView.",
                                color = colors.amberText,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenAccount(account) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Buka")
                            }
                            OutlinedButton(
                                onClick = {
                                    BrowserHost.release(account.id)
                                    refreshWarm()
                                    notice = "WebView ${account.label} dibebaskan. " +
                                        "Sesi login tetap tersimpan."
                                },
                                enabled = warm,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Bebaskan")
                            }
                            OutlinedButton(
                                onClick = { resetTarget = account },
                                enabled = warm || account.openCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reset sesi", color = colors.red)
                            }
                        }
                    }
                }
            }
        }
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
                TextButton(
                    onClick = {
                        BrowserHost.resetSession(account.id)
                        onAccountsChange(
                            accounts.map {
                                if (it.id == account.id) {
                                    it.copy(
                                        openCount = 0,
                                        lastOpenedEpochMs = 0L,
                                        lastOpenedText = "Belum dibuka",
                                        weeklyQuotaPercent = -1,
                                        quotaResetText = "",
                                        quotaMeasuredAtEpochMs = 0L
                                    )
                                } else {
                                    it
                                }
                            }
                        )
                        refreshWarm()
                        notice = "Sesi ${account.label} direset. " +
                            "Buka lagi akun itu untuk masuk kembali."
                        resetTarget = null
                    }
                ) { Text("Reset", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }) { Text("Batal") }
            }
        )
    }
}

private fun sessionStatusText(account: AccountRecord, warm: Boolean): String =
    when {
        warm -> "Aktif · sedang dibuka"
        account.openCount > 0 -> "Siaga · ${account.lastOpenedText}"
        else -> "Belum dibuka"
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
                    dark,
                    detail,
                    { detail = it },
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
