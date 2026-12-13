package id.rhtech.musemulti.ui

import android.os.Build

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import id.rhtech.musemulti.AppUpdateInfo
import id.rhtech.musemulti.dragTargetIndex
import id.rhtech.musemulti.moveItemInList
import id.rhtech.musemulti.reconcileFilteredReorder
import id.rhtech.musemulti.slotOffsetPx
import id.rhtech.musemulti.ParticipantsScreen
import id.rhtech.musemulti.R
import id.rhtech.musemulti.TasksScreen
import id.rhtech.musemulti.TeamStore
import id.rhtech.musemulti.WorkspaceRecord
import id.rhtech.musemulti.WorkspaceScreen
import id.rhtech.musemulti.WorkspaceSettingsScreen
import id.rhtech.musemulti.palette
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun cardGradientColors(accentId: String): Pair<Color, Color> = when (AccentPreset.fromId(accentId)) {
    AccentPreset.CYAN -> Color(0xFF1F74EA) to Color(0xFF5DC4F6)      // Ocean Sky-Cobalt (reference VISA card)
    AccentPreset.ORANGE -> Color(0xFFD9501E) to Color(0xFFF69E4B)    // Warm Coral-Amber
    AccentPreset.TEAL -> Color(0xFF117A58) to Color(0xFF3CC793)      // Emerald-Mint
    AccentPreset.LAVENDER -> Color(0xFF543AD1) to Color(0xFF9C81F7)  // Deep Indigo-Violet
    AccentPreset.PINK -> Color(0xFFC2306C) to Color(0xFFF27AA7)      // Ruby-Rose
    AccentPreset.YELLOW -> Color(0xFF2B303B) to Color(0xFF555E70)    // Slate-Charcoal (reference back card)
}

@Composable
fun AccountSwitcherScreen(
    accounts: List<MuseAccount>,
    selectedHomeTab: HomeTab,
    selectedFilter: AccountFilter,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    warmSinceElapsedMs: Map<String, Long> = emptyMap(),
    cookieAccountIds: Set<String>,
    onHomeTabSelected: (HomeTab) -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRenameAccount: (MuseAccount, String) -> Unit,
    onPickAvatarPhoto: (MuseAccount) -> Unit,
    onUpdateAvatarStyle: (MuseAccount, String, String, Boolean) -> Unit,
    onResetSession: (MuseAccount) -> Unit,
    onDeleteAccount: (MuseAccount) -> Unit,
    onCloseWarmTab: (MuseAccount) -> Unit,
    onCloseAllWarmTabs: () -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    installedVersion: String = "4.0.3",
    availableUpdate: AppUpdateInfo? = null,
    showUpdateDialog: Boolean = false,
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    isDownloadingUpdate: Boolean = false,
    downloadProgress: Int = 0,
    downloadError: String? = null,
    hasDownloadedApk: Boolean = false,
    cardSoundEnabled: Boolean = true,
    backgroundMonitorEnabled: Boolean = true,
    onCheckUpdateClick: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onStartUpdateDownload: () -> Unit = {},
    onToggleCardSound: (Boolean) -> Unit = {},
    onToggleBackgroundMonitor: (Boolean) -> Unit = {},
    // --- Halaman tim (alpha.10): Ruang Kerja + Tugas diaktifkan kembali
    // dari kode dorman TeamScreens.kt; null = belum disiapkan di MainActivity.
    // onOpenWorkspaceAccount: buka akun dari Ruang Kerja (kembali ke tab
    // Ruang Kerja, bukan Beranda — lihat MainActivity.openAccount).
    onOpenWorkspaceAccount: (MuseAccount) -> Unit = onOpenAccount,
    teamStore: TeamStore? = null,
    workspaceConfig: WorkspaceRecord? = null,
    onWorkspaceConfigChange: (WorkspaceRecord) -> Unit = {},
    onWorkspaceAccountsChange: (List<MuseAccount>) -> Unit = {},
    pendingCreateTask: Boolean = false,
    onPendingCreateConsumed: () -> Unit = {},
    // alpha.16: naik setiap ketuk notifikasi unduhan (cadangan) —
    // membuka overlay daftar Unduhan.
    openDownloadsSignal: Int = 0,
    // alpha.17: urutan kartu Beranda hasil drag-and-drop; daftar
    // akun disusun ulang dan disimpan (accounts_json).
    onReorderAccounts: (List<MuseAccount>) -> Unit = {},
    // v4.0.2: toggle notifikasi bilah status Ruang Kerja (Pengaturan)
    // dan sinyal ketuk notifikasi keputusan -> panel lonceng keputusan.
    workspaceNotificationsEnabled: Boolean = true,
    onToggleWorkspaceNotifications: (Boolean) -> Unit = {},
    openDecisionsSignal: Int = 0,
    modifier: Modifier = Modifier
) {
    var inspectingAccountId by remember { mutableStateOf<String?>(null) }
    var renamingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var avatarEditingAccountId by remember { mutableStateOf<String?>(null) }
    var resettingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    // Overlay halaman tim (alpha.10): Peserta, Unduhan — dirender di
    // atas nav agar menutup seluruh layar. Alpha.11 menambah
    // Pengaturan Ruang Kerja (hub persiapan, dibuka dari gerigi kecil
    // di header tab Ruang Kerja / seksi Ruang Kerja di Pengaturan);
    // alpha.12: Profil Owner diatur langsung di hub itu, halaman
    // Profil Owner terpisah dipensiunkan.
    var showParticipants by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showWorkspaceSettings by remember { mutableStateOf(false) }

    LaunchedEffect(openDownloadsSignal) {
        if (openDownloadsSignal > 0) showDownloads = true
    }

    // Tombol back sistem menutup overlay dulu (paling atas dulu),
    // bukan keluar aplikasi.
    BackHandler(enabled = showParticipants || showDownloads || showWorkspaceSettings) {
        when {
            showDownloads -> showDownloads = false
            showParticipants -> showParticipants = false
            showWorkspaceSettings -> showWorkspaceSettings = false
        }
    }

    val inspectingAccount = remember(accounts, inspectingAccountId) {
        accounts.firstOrNull { it.id == inspectingAccountId }
    }
    val avatarEditingAccount = remember(accounts, avatarEditingAccountId) {
        accounts.firstOrNull { it.id == avatarEditingAccountId }
    }

    // Lapisan latar untuk efek kaca buram homebar (alpha.13): isi
    // halaman direkam ke GraphicsLayer, lalu homebar menggambar
    // salinan buramnya (RenderEffect/BlurEffect, Android 12+) di
    // balik pilnya. Di Android lama: kaca translusen tanpa blur.
    val backdropLayer = rememberGraphicsLayer()
    var contentPosition by remember { mutableStateOf(Offset.Zero) }

    MonitorCanvasBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { contentPosition = it.positionInRoot() }
                .drawWithContent {
                    backdropLayer.record(
                        size = IntSize(
                            size.width.roundToInt(),
                            size.height.roundToInt()
                        )
                    ) {
                        this@drawWithContent.drawContent()
                    }
                    drawContent()
                }
          ) {
            Crossfade(
                targetState = selectedHomeTab,
                animationSpec = tween(durationMillis = 150),
                label = "home_tab_crossfade"
            ) { tab ->
                when (tab) {
                    HomeTab.ACCOUNTS -> AccountsPage(
                        accounts = accounts,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        availableUpdate = availableUpdate,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onFilterSelected = onFilterSelected,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onInspectAccount = { inspectingAccountId = it.id },
                        onOpenAccount = onOpenAccount,
                        onAddAccountClick = onAddAccountClick,
                        onOpenSettings = { onHomeTabSelected(HomeTab.SETTINGS) },
                        onEditAvatar = { avatarEditingAccountId = it.id },
                        onReorderAccounts = onReorderAccounts
                    )

                    HomeTab.MONITOR -> MonitorPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onOpenAccount = onOpenAccount,
                        onSyncAccountQuota = onSyncAccountQuota,
                        onOpenSettings = { onHomeTabSelected(HomeTab.SETTINGS) }
                    )

                    HomeTab.SESSIONS -> SessionsPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        warmSinceElapsedMs = warmSinceElapsedMs,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onOpenAccount = onOpenAccount,
                        onCloseWarmTab = onCloseWarmTab,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        onResetSession = { resettingAccount = it },
                        onOpenSettings = { onHomeTabSelected(HomeTab.SETTINGS) }
                    )

                    HomeTab.SETTINGS -> SettingsPage(
                        installedVersion = installedVersion,
                        availableUpdate = availableUpdate,
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusMessage = updateStatusMessage,
                        cardSoundEnabled = cardSoundEnabled,
                        backgroundMonitorEnabled = backgroundMonitorEnabled,
                        warmCount = warmAccountIds.size,
                        profileStorageBytes = telemetry.profileStorageBytes,
                        onCheckUpdateClick = onCheckUpdateClick,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onToggleCardSound = onToggleCardSound,
                        onToggleBackgroundMonitor = onToggleBackgroundMonitor,
                        workspaceNotificationsEnabled = workspaceNotificationsEnabled,
                        onToggleWorkspaceNotifications = onToggleWorkspaceNotifications,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        // Seksi "Ruang Kerja" di Pengaturan (alpha.10; alpha.11:
                        // tombol utama membuka hub Pengaturan Ruang Kerja).
                        showTeamSection = teamStore != null,
                        workspaceReady = workspaceConfig?.ready == true,
                        onOpenWorkspaceSettings = { showWorkspaceSettings = true },
                        onOpenDownloads = { showDownloads = true }
                    )

                    // Halaman tim (alpha.10, diaktifkan dari kode dorman):
                    // dibungkus Box dengan latar canvas tim + padding bawah
                    // 112dp agar konten (termasuk composer chat) tidak
                    // tertutup bilah bawah — konvensi yang sama dipakai
                    // halaman peraja (contentPadding bottom 112dp).
                    HomeTab.WORKSPACE -> TeamScreenScaffold {
                        if (teamStore != null && workspaceConfig != null) {
                            WorkspaceScreen(
                                dark = false,
                                store = teamStore,
                                config = workspaceConfig,
                                accounts = accounts,
                                onOpenAccount = onOpenWorkspaceAccount,
                                // Gerigi kecil di header Ruang Kerja
                                // (alpha.11) -> hub Pengaturan Ruang Kerja.
                                onOpenWorkspaceSettings = { showWorkspaceSettings = true },
                                openDecisionsSignal = openDecisionsSignal
                            )
                        }
                    }

                    HomeTab.TASKS -> TeamScreenScaffold {
                        if (teamStore != null && workspaceConfig != null) {
                            TasksScreen(
                                dark = false,
                                store = teamStore,
                                config = workspaceConfig,
                                accounts = accounts,
                                pendingCreateTask = pendingCreateTask,
                                onPendingCreateConsumed = onPendingCreateConsumed,
                                onOpenWorkspaceSettings = { showWorkspaceSettings = true }
                            )
                        }
                    }

                    // BERANDA: alias lama ACCOUNTS di Models.kt — tidak
                    // pernah dipilih di UI alpha.10.
                    else -> Unit
                }
            }

          }

            val totalUnread = remember(accounts) { accounts.sumOf { it.unreadCount } }
            FrostedGlassHomeBar(
                backdropLayer = backdropLayer,
                contentPosition = contentPosition,
                selectedTab = selectedHomeTab,
                totalUnread = totalUnread,
                hasUpdateAvailable = availableUpdate != null,
                onTabSelected = onHomeTabSelected,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Overlay halaman tim (alpha.10): digambar TERAKHIR di dalam
            // Box agar menutup seluruh layar termasuk bilah bawah;
            // kembali dengan tombol back di layar masing-masing.
            // Hub Pengaturan Ruang Kerja (alpha.11; alpha.12: Profil
            // Owner diatur langsung di sini): dibuka dari gerigi kecil
            // di header tab Ruang Kerja, tombol SetupNeeded, atau seksi
            // Ruang Kerja di Pengaturan. Digambar SEBELUM Peserta agar
            // Peserta terbuka DI ATAS hub (tombol back menutup yang
            // paling atas dulu, lalu kembali ke hub).
            if (showWorkspaceSettings && teamStore != null && workspaceConfig != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette(false).canvas)
                ) {
                    WorkspaceSettingsScreen(
                        dark = false,
                        store = teamStore,
                        accounts = accounts,
                        config = workspaceConfig,
                        onBack = { showWorkspaceSettings = false },
                        onSaveConfig = onWorkspaceConfigChange,
                        onAccountsChange = onWorkspaceAccountsChange,
                        onOpenParticipants = { showParticipants = true }
                    )
                }
            }
            if (showParticipants && teamStore != null && workspaceConfig != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette(false).canvas)
                ) {
                    ParticipantsScreen(
                        dark = false,
                        store = teamStore,
                        accounts = accounts,
                        config = workspaceConfig,
                        onBack = { showParticipants = false },
                        onAccountsChange = onWorkspaceAccountsChange
                    )
                }
            }
            if (showDownloads) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MuseColors.CanvasBg)
                ) {
                    DownloadsScreen(onBack = { showDownloads = false })
                }
            }
        }
    }

    inspectingAccount?.let { target ->
        AccountTokenPopupDialog(
            account = target,
            isWarmInRam = target.id in warmAccountIds,
            hasSavedCookie = target.id in cookieAccountIds,
            onDismiss = { inspectingAccountId = null },
            onEnterAccount = {
                inspectingAccountId = null
                onOpenAccount(target)
            },
            onEditAvatar = {
                inspectingAccountId = null
                avatarEditingAccountId = target.id
            },
            onRename = {
                inspectingAccountId = null
                renamingAccount = target
            },
            onReset = {
                inspectingAccountId = null
                resettingAccount = target
            },
            onDelete = {
                inspectingAccountId = null
                deletingAccount = target
            }
        )
    }

    avatarEditingAccount?.let { target ->
        ChangeAvatarSheet(
            account = target,
            onDismiss = { avatarEditingAccountId = null },
            onPickFromGallery = { onPickAvatarPhoto(target) },
            onSaveStyle = { accentId, iconId, clearPhoto ->
                onUpdateAvatarStyle(target, accentId, iconId, clearPhoto)
                avatarEditingAccountId = null
            }
        )
    }

    renamingAccount?.let { target ->
        RenameAccountDialog(
            account = target,
            onDismiss = { renamingAccount = null },
            onConfirm = { newLabel ->
                onRenameAccount(target, newLabel)
                renamingAccount = null
            }
        )
    }

    resettingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Reset Sesi Akun?",
            message = "Cookie dan data lokal untuk \"${target.label}\" akan dibersihkan. Anda perlu login ulang ke muse.ai pada profil ini.",
            confirmLabel = "Reset Sesi",
            isDestructive = true,
            onDismiss = { resettingAccount = null },
            onConfirm = {
                onResetSession(target)
                resettingAccount = null
            }
        )
    }

    deletingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Profil Akun?",
            message = "Profil \"${target.label}\" beserta seluruh data sesinya akan dihapus permanen dari perangkat ini.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onDismiss = { deletingAccount = null },
            onConfirm = {
                onDeleteAccount(target)
                deletingAccount = null
            }
        )
    }

    if (showUpdateDialog && availableUpdate != null) {
        AppUpdateDialog(
            installedVersion = installedVersion,
            updateInfo = availableUpdate,
            isDownloading = isDownloadingUpdate,
            downloadProgress = downloadProgress,
            downloadError = downloadError,
            hasDownloadedApk = hasDownloadedApk,
            onDismiss = onDismissUpdateDialog,
            onDownloadOrInstall = onStartUpdateDownload
        )
    }
}

@Composable
private fun AccountsPage(
    accounts: List<MuseAccount>,
    selectedFilter: AccountFilter,
    telemetry: HomeTelemetry,
    warmAccountIds: Set<String>,
    availableUpdate: AppUpdateInfo?,
    onOpenUpdateDialog: () -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onInspectAccount: (MuseAccount) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditAvatar: (MuseAccount) -> Unit,
    onReorderAccounts: (List<MuseAccount>) -> Unit = {}
) {
    val activeCount = remember(accounts) { accounts.count { it.status == AccountStatus.ACTIVE } }
    val newCount = remember(accounts) { accounts.count { it.status == AccountStatus.NEW } }
    fun applyFilter(list: List<MuseAccount>): List<MuseAccount> =
        when (selectedFilter) {
            AccountFilter.ALL -> list
            AccountFilter.ACTIVE -> list.filter { it.status == AccountStatus.ACTIVE }
            AccountFilter.NEW -> list.filter { it.status == AccountStatus.NEW }
        }
    val filteredAccounts = remember(accounts, selectedFilter) { applyFilter(accounts) }
    val lazyListState = rememberLazyListState()
    var pageBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    var frontIndex by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(filteredAccounts.size) {
        if (filteredAccounts.isEmpty()) {
            frontIndex = 0
        } else if (frontIndex >= filteredAccounts.size) {
            frontIndex = 0
        }
    }

    fun selectCardIndex(nextIndex: Int) {
        if (filteredAccounts.isEmpty()) return
        val wrapped = ((nextIndex % filteredAccounts.size) + filteredAccounts.size) % filteredAccounts.size
        if (wrapped != frontIndex) {
            frontIndex = wrapped
            CardSoundEffects.playCardSwap()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                val pos = it.positionInRoot()
                pageBoundsInRoot = Rect(
                    pos,
                    Size(it.size.width.toFloat(), it.size.height.toFloat())
                )
            },
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean airy header with the Muse Multi Wordmark logo (Desain 7) (alpha.19)
        item(key = "cards_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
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
                        Image(
                            painter = painterResource(id = R.drawable.logo_muse_multi_wordmark),
                            contentDescription = "Logo Muse Multi Wordmark",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Muse Multi",
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                                color = MuseColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statusLine = when {
                                telemetry.isProbing -> "Memeriksa muse.ai..."
                                telemetry.museOnline == true -> "Online • ${telemetry.museLatencyMs ?: 0} ms"
                                telemetry.museOnline == false -> "muse.ai Offline"
                                else -> "${accounts.size} kartu akun"
                            }
                            Text(
                                text = statusLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (telemetry.museOnline == false) MuseColors.StatusDanger else MuseColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onRefreshTelemetry,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Segarkan telemetri",
                                    tint = MuseColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        // Alpha.10: tombol "+" diganti gerigi Pengaturan
                        // (perintah Bos 12 Des 2026); Tambah Akun pindah
                        // ke pil "Tambah" di bar filter di bawah.
                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Pengaturan",
                                    tint = MuseColors.TextPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Update available banner (shown automatically when a newer GitHub Release exists)
        if (availableUpdate != null) {
            item(key = "update_banner", contentType = "update_banner") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Surface(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(16.dp),
                        color = MuseColors.AccentSoft,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MuseColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update v${availableUpdate.latestVersion} tersedia",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.AccentText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Ketuk untuk melihat catatan rilis dan pasang APK terbaru",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.Accent
                            ) {
                                Text(
                                    text = "Update",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact filter bar (alpha.10): pil "Baru" diganti tombol
        // "Tambah" yang membuka lembar Tambah Akun yang sama. Filter
        // "Baru" dihapus dari UI; enum AccountFilter.NEW tetap ada di
        // Models.kt (tidak dipakai lagi di halaman ini).
        item(key = "filter_bar", contentType = "filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(AccountFilter.ALL, AccountFilter.ACTIVE).forEach { filter ->
                    val selected = filter == selectedFilter
                    val count = when (filter) {
                        AccountFilter.ALL -> accounts.size
                        AccountFilter.ACTIVE -> activeCount
                        AccountFilter.NEW -> newCount
                    }
                    Surface(
                        onClick = { onFilterSelected(filter) },
                        shape = CircleShape,
                        color = if (selected) MuseColors.TextPrimary else MuseColors.SurfaceWhite,
                        border = if (selected) null else BorderStroke(1.dp, MuseColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.height(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MuseColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Surface(
                    onClick = onAddAccountClick,
                    shape = CircleShape,
                    color = MuseColors.Accent,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.height(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tambah",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (filteredAccounts.isEmpty()) {
            item(key = "empty_state", contentType = "empty_state") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EmptyAccountsCard(
                        isFiltered = selectedFilter != AccountFilter.ALL,
                        onAddClick = onAddAccountClick
                    )
                }
            }
        } else {
            // Swipeable stacked wallet card deck (gradient + frosted blur + swap sound)
            item(key = "card_deck", contentType = "card_deck") {
                SwipeableAccountCardDeck(
                    accounts = filteredAccounts,
                    frontIndex = frontIndex.coerceIn(0, filteredAccounts.lastIndex),
                    warmAccountIds = warmAccountIds,
                    onSwipeNext = { selectCardIndex(frontIndex + 1) },
                    onSwipePrev = { selectCardIndex(frontIndex - 1) },
                    onSelectIndex = { selectCardIndex(it) },
                    onInspectFront = { onInspectAccount(it) },
                    onEnterAccount = { onOpenAccount(it) },
                    onEditAvatar = { onEditAvatar(it) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // Section header for clean quick-jump list (matches "LAST ACTIONS" / "Subscriptions")
            item(key = "list_label", contentType = "section_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SEMUA KARTU (${filteredAccounts.size})",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
                        color = MuseColors.TextMuted
                    )
                    Text(
                        text = "Tahan & geser untuk mengatur urutan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }
            }

            // Grid mini 3 kolom dengan drag-and-drop (alpha.17):
            // tahan kartu untuk mengangkat, geser ke posisi baru,
            // lepas untuk menaruh. Urutan tersimpan sebagai urutan
            // daftar akun, jadi deck di atas mengikuti urutan sama.
            item(key = "mini_grid", contentType = "mini_grid") {
                ReorderableMiniGrid(
                    accounts = filteredAccounts,
                    frontAccountId = filteredAccounts
                        .getOrNull(frontIndex)?.id,
                    warmAccountIds = warmAccountIds,
                    lazyListState = lazyListState,
                    pageBoundsInRoot = { pageBoundsInRoot },
                    onTileClick = { index, account ->
                        if (index != frontIndex) {
                            selectCardIndex(index)
                        } else {
                            onInspectAccount(account)
                        }
                    },
                    onEnterClick = { onOpenAccount(it) },
                    onReorder = { reorderedFiltered ->
                        val frontId = filteredAccounts
                            .getOrNull(frontIndex)?.id
                        val newFullIds = reconcileFilteredReorder(
                            accounts.map { it.id },
                            reorderedFiltered.map { it.id }
                        )
                        val byId = accounts.associateBy { it.id }
                        val newFull = newFullIds.mapNotNull { byId[it] }
                        onReorderAccounts(newFull)
                        // Kartu depan tetap akun yang sama di posisi
                        // barunya; deck mengikuti urutan tersimpan.
                        val newIndex = applyFilter(newFull)
                            .indexOfFirst { it.id == frontId }
                        if (newIndex >= 0) frontIndex = newIndex
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun SwipeableAccountCardDeck(
    accounts: List<MuseAccount>,
    frontIndex: Int,
    warmAccountIds: Set<String>,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onInspectFront: (MuseAccount) -> Unit,
    onEnterAccount: (MuseAccount) -> Unit,
    onEditAvatar: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 54.dp.toPx() }
    val throwDistancePx = with(density) { 170.dp.toPx() }

    val frontAccount = accounts[frontIndex]
    val (frontStartColor, frontEndColor) = cardGradientColors(frontAccount.accentId)
    val visibleDepth = minOf(accounts.size, 3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(258.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Soft blurred ambient gradient shadow beneath the front card (matches reference glow)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(64.dp)
                    .offset(y = 10.dp)
                    .blur(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                frontStartColor.copy(alpha = 0.45f),
                                frontEndColor.copy(alpha = 0.45f)
                            )
                        )
                    )
            )

            // Draw stacked cards from back-most to front (depth = 2, 1, 0)
            for (depth in (visibleDepth - 1) downTo 0) {
                val accountIndex = (frontIndex + depth) % accounts.size
                val account = accounts[accountIndex]
                val isFront = depth == 0
                val isWarm = account.id in warmAccountIds
                val dragProgress = (abs(dragY.value) / swipeThresholdPx).coerceIn(0f, 1f)

                val baseOffsetY = (-depth * 22).dp
                val animatedOffsetY = if (isFront) 0.dp else baseOffsetY + (18.dp * dragProgress)
                val baseScale = 1f - (depth * 0.065f)
                val animatedScale = if (isFront) {
                    1f - (0.04f * dragProgress)
                } else {
                    baseScale + (0.055f * dragProgress)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(206.dp)
                        .offset(y = animatedOffsetY)
                        .offset {
                            if (isFront) IntOffset(0, dragY.value.roundToInt()) else IntOffset.Zero
                        }
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            if (isFront) {
                                alpha = (1f - (abs(dragY.value) / (throwDistancePx * 1.4f))).coerceIn(0.35f, 1f)
                            }
                        }
                        .then(
                            if (isFront && accounts.size > 1) {
                                Modifier.pointerInput(frontIndex, accounts.size) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            scope.launch {
                                                val current = dragY.value
                                                when {
                                                    current < -swipeThresholdPx -> {
                                                        dragY.animateTo(-throwDistancePx, tween(120))
                                                        onSwipeNext()
                                                        dragY.snapTo(0f)
                                                    }
                                                    current > swipeThresholdPx -> {
                                                        dragY.animateTo(throwDistancePx, tween(120))
                                                        onSwipePrev()
                                                        dragY.snapTo(0f)
                                                    }
                                                    else -> {
                                                        dragY.animateTo(
                                                            0f,
                                                            spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                            }
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val clamped = (dragY.value + dragAmount).coerceIn(-throwDistancePx, throwDistancePx)
                                            dragY.snapTo(clamped)
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    WalletAccountCard(
                        account = account,
                        isFront = isFront,
                        isWarmInRam = isWarm,
                        onCardClick = {
                            if (isFront) {
                                onInspectFront(account)
                            } else {
                                onSelectIndex(accountIndex)
                            }
                        },
                        onEnterClick = { onEnterAccount(account) },
                        onAvatarClick = {
                            if (isFront) onEditAvatar(account) else onSelectIndex(accountIndex)
                        }
                    )
                }
            }
        }

        // Deck controls & position indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                accounts.forEachIndexed { idx, _ ->
                    val active = idx == frontIndex
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) MuseColors.Accent else MuseColors.SurfaceMuted)
                            .clickable { onSelectIndex(idx) }
                    )
                }
            }

            if (accounts.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${frontIndex + 1} / ${accounts.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MuseColors.TextMuted
                    )
                    Surface(
                        onClick = onSwipePrev,
                        shape = CircleShape,
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Kartu sebelumnya",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onSwipeNext,
                        shape = CircleShape,
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                    ) {
                        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Kartu berikutnya",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletAccountCard(
    account: MuseAccount,
    isFront: Boolean,
    isWarmInRam: Boolean,
    onCardClick: () -> Unit,
    onEnterClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val (gradStart, gradEnd) = cardGradientColors(account.accentId)
    val quota = account.usageQuota
    val weeklyText = quota?.weeklyUsedPercent?.let { used ->
        "Sisa ${(100 - used).coerceIn(0, 100)}% • Weekly"
    } ?: "Ketuk kartu utk cek token"
    val subLine = when {
        quota?.additionalLeftText?.isNotEmpty() == true -> "Extra: ${quota.additionalLeftText}"
        quota?.weeklyResetText?.isNotEmpty() == true -> "Reset ${quota.weeklyResetText}"
        account.unreadCount > 0 -> "${account.unreadCount} pesan masuk"
        account.pendingApprovalsCount > 0 -> "${account.pendingApprovalsCount} approval menunggu"
        !account.detectedName.isNullOrBlank() -> account.detectedName
        else -> "${account.openCount}x dibuka • ${account.lastOpenedText}"
    }

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        shadowElevation = if (isFront) 6.dp else 1.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(gradStart, gradEnd)
                    )
                )
        ) {
            // Subtle watermark typography (inspired by "SB" on the reference card)
            Text(
                text = account.initials,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 86.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-3).sp
                ),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp, bottom = 22.dp)
            )

            // Top card content: Avatar + Name + Live badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onAvatarClick),
                    contentAlignment = Alignment.Center
                ) {
                    AccountAvatar(
                        account = account,
                        size = 44.dp,
                        showLiveDot = isWarmInRam
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isWarmInRam) "Aktif di RAM • muse.ai" else "muse.ai",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }

                if (account.unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MuseColors.StatusDanger,
                        border = BorderStroke(1.5.dp, Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkChatUnread,
                                contentDescription = "${account.unreadCount} pesan baru",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${account.unreadCount}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                } else if (isWarmInRam) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "AKTIF",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Frosted blur lower strip (matching the reference VISA card's blurred glass lower band)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .align(Alignment.BottomCenter)
            ) {
                // Blurred frosted backdrop layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(18.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    gradEnd.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.24f)
                                )
                            )
                        )
                )
                // Crisp frosted tint + top hairline
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.16f))
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.32f),
                    thickness = 1.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = weeklyText,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Dedicated Enter button (only this opens the account directly)
                    Surface(
                        onClick = onEnterClick,
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = "Masuk ${account.label}",
                                tint = MuseColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


/**
 * Grid mini 3 kolom dengan drag-and-drop (alpha.17): tahan kartu
 * (long-press) untuk mengangkatnya — membesar sedikit + bayangan +
 * haptic — geser ke posisi baru sementara kartu lain bergeser
 * menganimasikan pratinjau slot, lepas untuk menaruh. Urutan baru
 * dilaporkan lewat [onReorder] (daftar tersaring hasil reorder);
 * pemanggil merekonsiliasi ke daftar penuh dan menyimpan.
 * Ketuk tetap memilih/memeriksa, tombol masuk tetap membuka akun;
 * long-press tidak memicu ketuk. Seret keluar grid atau tombol
 * kembali membatalkan dan posisi asal pulih. Dekat tepi atas/bawah
 * halaman, daftar menggulir otomatis mengikuti jari.
 */
@Composable
private fun ReorderableMiniGrid(
    accounts: List<MuseAccount>,
    frontAccountId: String?,
    warmAccountIds: Set<String>,
    lazyListState: LazyListState,
    pageBoundsInRoot: () -> Rect?,
    onTileClick: (Int, MuseAccount) -> Unit,
    onEnterClick: (MuseAccount) -> Unit,
    onReorder: (List<MuseAccount>) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val columns = 3
    val spacingPx = with(density) { 10.dp.toPx() }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    // Perkiraan tinggi kartu sebelum terukur, lalu tinggi terbesar
    // yang terukur dipakai sebagai tinggi sel agar baris rapi.
    var cellHeightPx by remember {
        mutableIntStateOf(with(density) { 96.dp.toPx() }.roundToInt())
    }
    var gridPositionInRoot by remember { mutableStateOf(Offset.Zero) }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var suppressClickId by remember { mutableStateOf<String?>(null) }

    val latestAccounts by rememberUpdatedState(accounts)
    val latestOnReorder by rememberUpdatedState(onReorder)

    val cellWidthPx = if (containerWidthPx > 0) {
        (containerWidthPx - spacingPx * (columns - 1)) / columns
    } else {
        0f
    }
    val rows = (accounts.size + columns - 1) / columns
    val gridHeightPx = if (rows == 0) {
        0
    } else {
        (rows * cellHeightPx + (rows - 1) * spacingPx).roundToInt()
    }

    fun currentTargetIndex(): Int {
        if (draggingId == null || cellWidthPx <= 0f) return dragStartIndex
        val (slotX, slotY) = slotOffsetPx(
            dragStartIndex, cellWidthPx, cellHeightPx.toFloat(),
            spacingPx, columns
        )
        return dragTargetIndex(
            centerX = slotX + dragOffset.x + cellWidthPx / 2f,
            centerY = slotY + dragOffset.y + cellHeightPx / 2f,
            cellWidth = cellWidthPx,
            cellHeight = cellHeightPx.toFloat(),
            spacing = spacingPx,
            columns = columns,
            itemCount = latestAccounts.size
        )
    }

    val targetIndex = if (draggingId != null) {
        currentTargetIndex()
    } else {
        dragStartIndex
    }
    val previewAccounts = if (draggingId != null) {
        moveItemInList(accounts, dragStartIndex, targetIndex)
    } else {
        accounts
    }
    val previewIndexById = remember(previewAccounts) {
        previewAccounts.withIndex().associate { it.value.id to it.index }
    }

    fun finishDrag(commit: Boolean) {
        val draggedId = draggingId ?: return
        val from = dragStartIndex
        val to = currentTargetIndex()
        // Pusat kartu saat dilepas: jauh di luar grid = batal.
        val (slotX, slotY) = slotOffsetPx(
            from, cellWidthPx, cellHeightPx.toFloat(), spacingPx, columns
        )
        val centerX = slotX + dragOffset.x + cellWidthPx / 2f
        val centerY = slotY + dragOffset.y + cellHeightPx / 2f
        val outside = centerX < -cellWidthPx ||
            centerX > containerWidthPx + cellWidthPx ||
            centerY < -cellHeightPx ||
            centerY > gridHeightPx + cellHeightPx
        draggingId = null
        dragStartIndex = -1
        dragOffset = Offset.Zero
        // Long-press/lepas tidak boleh ikut memicu ketuk kartu.
        suppressClickId = draggedId
        scope.launch {
            delay(350)
            if (suppressClickId == draggedId) suppressClickId = null
        }
        if (commit && !outside && from >= 0 && to != from) {
            latestOnReorder(moveItemInList(latestAccounts, from, to))
        }
    }

    // Tombol/gestur kembali saat menyeret membatalkan drag.
    BackHandler(enabled = draggingId != null) { finishDrag(commit = false) }

    // Gulir otomatis saat jari dekat tepi atas/bawah halaman.
    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        val edgePx = with(density) { 84.dp.toPx() }
        while (draggingId != null) {
            val bounds = pageBoundsInRoot()
            if (bounds != null && dragStartIndex >= 0) {
                val (_, slotY) = slotOffsetPx(
                    dragStartIndex, cellWidthPx, cellHeightPx.toFloat(),
                    spacingPx, columns
                )
                val pointerY = gridPositionInRoot.y + slotY +
                    dragOffset.y + cellHeightPx / 2f
                val delta = when {
                    pointerY < bounds.top + edgePx -> -14f
                    pointerY > bounds.bottom - edgePx -> 14f
                    else -> 0f
                }
                if (delta != 0f) {
                    val consumed = lazyListState.scrollBy(delta)
                    if (consumed != 0f) {
                        dragOffset = dragOffset.copy(
                            y = dragOffset.y + consumed
                        )
                    }
                }
            }
            delay(16)
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(with(density) { gridHeightPx.toDp() })
            .onSizeChanged { containerWidthPx = it.width }
            .onGloballyPositioned { gridPositionInRoot = it.positionInRoot() }
    ) {
        // Penanda slot tujuan saat menyeret.
        if (draggingId != null && cellWidthPx > 0f) {
            val (slotX, slotY) = slotOffsetPx(
                targetIndex, cellWidthPx, cellHeightPx.toFloat(),
                spacingPx, columns
            )
            Box(
                Modifier
                    .offset {
                        IntOffset(slotX.roundToInt(), slotY.roundToInt())
                    }
                    .width(with(density) { cellWidthPx.toDp() })
                    .height(with(density) { cellHeightPx.toDp() })
                    .clip(RoundedCornerShape(16.dp))
                    .background(MuseColors.Accent.copy(alpha = 0.10f))
                    .border(
                        1.5.dp,
                        MuseColors.Accent.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
            )
        }
        accounts.forEachIndexed { index, account ->
            key(account.id) {
                val isDragging = account.id == draggingId
                val previewIndex = previewIndexById[account.id] ?: index
                val (slotX, slotY) = slotOffsetPx(
                    if (isDragging) dragStartIndex else previewIndex,
                    cellWidthPx, cellHeightPx.toFloat(), spacingPx, columns
                )
                val animatedOffset by animateIntOffsetAsState(
                    targetValue = IntOffset(
                        slotX.roundToInt(), slotY.roundToInt()
                    ),
                    animationSpec = tween(220),
                    label = "mini_tile_slot"
                )
                Box(
                    Modifier
                        .offset {
                            if (isDragging) {
                                IntOffset(
                                    (slotX + dragOffset.x).roundToInt(),
                                    (slotY + dragOffset.y).roundToInt()
                                )
                            } else {
                                animatedOffset
                            }
                        }
                        .width(with(density) { cellWidthPx.toDp() })
                        .zIndex(if (isDragging) 2f else 0f)
                        .shadow(
                            elevation = if (isDragging) 14.dp else 0.dp,
                            shape = RoundedCornerShape(16.dp),
                            clip = false
                        )
                        .graphicsLayer {
                            if (isDragging) {
                                scaleX = 1.06f
                                scaleY = 1.06f
                            }
                        }
                        .onGloballyPositioned {
                            if (it.size.height > cellHeightPx) {
                                cellHeightPx = it.size.height
                            }
                        }
                        .pointerInput(account.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val start = latestAccounts
                                        .indexOfFirst { it.id == account.id }
                                    if (start >= 0) {
                                        draggingId = account.id
                                        dragStartIndex = start
                                        dragOffset = Offset.Zero
                                        suppressClickId = account.id
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.LongPress
                                        )
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggingId == account.id) {
                                        change.consume()
                                        dragOffset += dragAmount
                                    }
                                },
                                onDragEnd = {
                                    if (draggingId == account.id) {
                                        finishDrag(commit = true)
                                    }
                                },
                                onDragCancel = {
                                    if (draggingId == account.id) {
                                        finishDrag(commit = false)
                                    }
                                }
                            )
                        }
                ) {
                    CompactMiniAccountTile(
                        account = account,
                        isFrontCard = account.id == frontAccountId,
                        isWarmInRam = account.id in warmAccountIds,
                        onTileClick = {
                            if (suppressClickId == account.id) {
                                suppressClickId = null
                            } else {
                                onTileClick(index, account)
                            }
                        },
                        onEnterClick = {
                            if (suppressClickId == account.id) {
                                suppressClickId = null
                            } else {
                                onEnterClick(account)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMiniAccountTile(
    account: MuseAccount,
    isFrontCard: Boolean,
    isWarmInRam: Boolean,
    onTileClick: () -> Unit,
    onEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (gradStart, _) = cardGradientColors(account.accentId)
    val caption = account.usageQuota?.weeklyUsedPercent?.let { used ->
        "Sisa ${(100 - used).coerceIn(0, 100)}%"
    } ?: if (isWarmInRam) "RAM Aktif" else "${account.openCount}x"

    EditorialCard(
        onClick = onTileClick,
        shape = RoundedCornerShape(16.dp),
        containerColor = MuseColors.SurfaceWhite,
        borderColor = if (isFrontCard) gradStart else MuseColors.BorderSubtle,
        borderWidth = if (isFrontCard) 1.5.dp else 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box {
                    AccountAvatar(account = account, size = 34.dp, showLiveDot = isWarmInRam)
                    if (account.unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MuseColors.StatusDanger,
                            border = BorderStroke(1.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-4).dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MarkChatUnread,
                                    contentDescription = "Pesan baru",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "${account.unreadCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onEnterClick,
                    shape = CircleShape,
                    color = if (isFrontCard) gradStart else MuseColors.SurfaceSoft,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = "Masuk ${account.label}",
                            tint = if (isFrontCard) Color.White else MuseColors.TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = account.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MuseColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (isWarmInRam) MuseColors.StatusLiveText else MuseColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountTokenPopupDialog(
    account: MuseAccount,
    isWarmInRam: Boolean,
    hasSavedCookie: Boolean,
    onDismiss: () -> Unit,
    onEnterAccount: () -> Unit,
    onEditAvatar: () -> Unit,
    onRename: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val quota = account.usageQuota

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountAvatar(
                    account = account,
                    size = 48.dp,
                    showLiveDot = isWarmInRam,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onEditAvatar)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MuseColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.detectedName?.takeIf { it.isNotBlank() }
                            ?: "${account.openCount}x dibuka • ${formatCompactDuration(account.totalSessionSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isWarmInRam) {
                        CompactPillTag("RAM Aktif", MuseColors.StatusLiveBg, MuseColors.StatusLiveText)
                    }
                    if (hasSavedCookie) {
                        CompactPillTag("Cookie Login", MuseColors.StatusInfoBg, MuseColors.StatusInfoText)
                    }
                    if (account.unreadCount > 0) {
                        CompactPillTag("${account.unreadCount} pesan", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    }
                    if (account.pendingApprovalsCount > 0) {
                        CompactPillTag("${account.pendingApprovalsCount} approval", MuseColors.AccentSoft, MuseColors.AccentText)
                    }
                    if (account.sessionExpired) {
                        CompactPillTag("Sesi Kedaluwarsa", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    } else if (!account.vmState.isNullOrBlank()) {
                        CompactPillTag("VM ${account.vmState}", MuseColors.SurfaceSoft, MuseColors.TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MuseColors.SurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sisa Token",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.TextPrimary
                            )
                            if (quota != null && quota.planName.isNotEmpty()) {
                                CompactPillTag(quota.planName, MuseColors.AccentSoft, MuseColors.AccentText)
                            }
                        }

                        if (quota == null) {
                            Text(
                                text = "Kuota belum tersinkron. Masuk ke akun yang sudah login di muse.ai untuk membaca sisa token Weekly & Additional.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        } else {
                            quota.weeklyUsedPercent?.let { usedPct ->
                                val leftPct = (100 - usedPct).coerceIn(0, 100)
                                val barColor = when {
                                    usedPct >= 90 -> MuseColors.StatusDanger
                                    usedPct >= 70 -> Color(0xFFF2994A)
                                    else -> MuseColors.StatusLive
                                }
                                PopupQuotaBar(
                                    label = "Weekly Token",
                                    primaryValue = "Sisa $leftPct% ($usedPct% terpakai)",
                                    subCaption = if (quota.weeklyResetText.isNotEmpty()) "Reset: ${quota.weeklyResetText}" else "",
                                    usedPercent = usedPct,
                                    barColor = barColor
                                )
                            }

                            if (quota.additionalUsedPercent != null || quota.additionalLeftText.isNotEmpty()) {
                                val extraUsed = quota.additionalUsedPercent ?: 0
                                val extraLeftPct = (100 - extraUsed).coerceIn(0, 100)
                                val primaryVal = buildString {
                                    if (quota.additionalLeftText.isNotEmpty()) {
                                        append(quota.additionalLeftText)
                                        if (quota.additionalUsedPercent != null) append(" (sisa $extraLeftPct%)")
                                    } else {
                                        append("Sisa $extraLeftPct% ($extraUsed% terpakai)")
                                    }
                                }
                                PopupQuotaBar(
                                    label = if (quota.additionalPermanent) "Additional • Permanen" else "Additional Token",
                                    primaryValue = primaryVal,
                                    subCaption = "",
                                    usedPercent = extraUsed,
                                    barColor = MuseColors.StatusInfo
                                )
                            }

                            if (quota.syncedAtText.isNotEmpty()) {
                                Text(
                                    text = "Terakhir sinkron: ${quota.syncedAtText}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MuseColors.BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PopupMiniAction(
                        icon = Icons.Rounded.PhotoCamera,
                        label = "Avatar",
                        tint = MuseColors.TextPrimary,
                        onClick = onEditAvatar
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Edit,
                        label = "Nama",
                        tint = MuseColors.TextPrimary,
                        onClick = onRename
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Refresh,
                        label = "Reset",
                        tint = MuseColors.AccentText,
                        onClick = onReset
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Hapus",
                        tint = MuseColors.StatusDanger,
                        onClick = onDelete
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEnterAccount,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = Color.White
                )
            ) {
                Text("Masuk Akun", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.NorthEast,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun PopupQuotaBar(
    label: String,
    primaryValue: String,
    subCaption: String,
    usedPercent: Int,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MuseColors.TextSecondary
            )
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MuseColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MuseColors.SurfaceWhite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((usedPercent.coerceIn(0, 100) / 100f).coerceAtLeast(if (usedPercent > 0) 0.04f else 0f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        if (subCaption.isNotEmpty()) {
            Text(
                text = subCaption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MuseColors.TextMuted
            )
        }
    }
}

@Composable
private fun PopupMiniAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = tint
        )
    }
}

@Composable
internal fun DotMatrixIndicator(
    filledCount: Int,
    totalSlots: Int,
    columns: Int,
    activeColor: Color = MuseColors.Accent,
    modifier: Modifier = Modifier
) {
    val rows = ((totalSlots + columns - 1) / columns).coerceAtLeast(1)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0 until columns) {
                    val idx = r * columns + c
                    if (idx < totalSlots) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (idx < filledCount) activeColor else MuseColors.SurfaceMuted)
                        )
                    }
                }
            }
        }
    }
}

/** Pembungkus halaman tim (Ruang Kerja/Tugas, alpha.10): latar canvas
 *  tim + padding bawah 112dp agar konten (termasuk composer chat) tidak
 *  tertutup bilah bawah — konvensi yang sama dipakai halaman peraja. */
@Composable
private fun TeamScreenScaffold(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette(false).canvas)
            .padding(bottom = 112.dp)
    ) {
        content()
    }
}

/** Menu bawah "homebar" alpha.13 (referensi Bos 12 Des 2026, warna
 *  DIBALIK dari referensi): pil mengambang kaca buram terang, hanya
 *  ikon tanpa label, lingkaran navy berisi di belakang ikon tab
 *  aktif dengan ikon putih, ikon nonaktif abu-navy. Blur latar asli
 *  memakai RenderEffect (BlurEffect) di Android 12+ (API 31+);
 *  di bawah itu kaca translusen tanpa blur. Urutan dan tujuan tab
 *  sama seperti alpha.12: Beranda, Monitor, Ruang Kerja, Sesi, Tugas. */
@Composable
private fun FrostedGlassHomeBar(
    backdropLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    contentPosition: Offset,
    selectedTab: HomeTab,
    totalUnread: Int,
    hasUpdateAvailable: Boolean,
    onTabSelected: (HomeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val blurLayer = rememberGraphicsLayer()
    var barPosition by remember { mutableStateOf(Offset.Zero) }
    val blurSupported = Build.VERSION.SDK_INT >= 31
    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
            .fillMaxWidth()
            .height(64.dp)
            .onGloballyPositioned { barPosition = it.positionInRoot() }
            .shadow(14.dp, pillShape, clip = false)
            .clip(pillShape)
            .drawBehind {
                if (blurSupported) {
                    blurLayer.renderEffect = BlurEffect(30f, 30f, TileMode.Clamp)
                    blurLayer.record(
                        size = IntSize(
                            size.width.roundToInt(),
                            size.height.roundToInt()
                        )
                    ) {
                        withTransform({
                            translate(
                                contentPosition.x - barPosition.x,
                                contentPosition.y - barPosition.y
                            )
                        }) {
                            drawLayer(backdropLayer)
                        }
                    }
                    drawLayer(blurLayer)
                }
                // Lapisan kaca terang di atas blur (atau pengganti blur
                // di Android lama): putih translusen + kilau atas.
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (blurSupported) 0.58f else 0.84f),
                            Color.White.copy(alpha = if (blurSupported) 0.40f else 0.74f)
                        )
                    )
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.65f), pillShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeBarItem(
                icon = Icons.Rounded.Home,
                label = "Beranda",
                selected = selectedTab == HomeTab.ACCOUNTS,
                badgeCount = totalUnread,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(HomeTab.ACCOUNTS) }
            )
            HomeBarItem(
                icon = Icons.Rounded.QueryStats,
                label = "Monitor",
                selected = selectedTab == HomeTab.MONITOR,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(HomeTab.MONITOR) }
            )
            HomeBarItem(
                icon = Icons.Rounded.ChatBubbleOutline,
                label = "Ruang Kerja",
                selected = selectedTab == HomeTab.WORKSPACE,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(HomeTab.WORKSPACE) }
            )
            HomeBarItem(
                icon = Icons.Rounded.Memory,
                label = "Sesi",
                selected = selectedTab == HomeTab.SESSIONS,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(HomeTab.SESSIONS) }
            )
            HomeBarItem(
                icon = Icons.Rounded.TaskAlt,
                label = "Tugas",
                selected = selectedTab == HomeTab.TASKS,
                badgeCount = if (hasUpdateAvailable) 1 else 0,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(HomeTab.TASKS) }
            )
        }
    }
}

@Composable
private fun HomeBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A2540))
            )
        }
        Box {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else Color(0xFF5B6B82),
                modifier = Modifier.size(24.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-3).dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MuseColors.StatusDanger)
                )
            }
        }
    }
}

/** Header halaman Monitor/Sesi (alpha.10): tombol "+" diganti gerigi
 *  Pengaturan, sama seperti header Beranda — perintah Bos 12 Des 2026. */
@Composable
internal fun LightPageHeader(
    title: String,
    onRefresh: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
            color = MuseColors.TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onRefresh,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Segarkan telemetri",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                onClick = onSettingsClick,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Pengaturan",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPillTag(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeAvatarSheet(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onSaveStyle: (accentId: String, iconId: String, clearPhoto: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAccent by remember(account.id) { mutableStateOf(AccentPreset.fromId(account.accentId)) }
    var selectedIcon by remember(account.id) { mutableStateOf(AvatarIconPreset.fromId(account.avatarIconId)) }
    var clearPhoto by remember(account.id) { mutableStateOf(false) }

    val previewAccount = account.copy(
        accentId = selectedAccent.id,
        avatarIconId = selectedIcon.id,
        avatarPath = if (clearPhoto) null else account.avatarPath
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MuseColors.SurfaceWhite,
        contentColor = MuseColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AccountAvatar(account = previewAccount, size = 64.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ganti Avatar & Warna Kartu",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickFromGallery,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MuseColors.Accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih dari Galeri", style = MaterialTheme.typography.labelLarge)
                }

                if (!account.avatarPath.isNullOrBlank() && !clearPhoto) {
                    OutlinedButton(
                        onClick = { clearPhoto = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MuseColors.BorderStrong),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Text("Hapus Foto", color = MuseColors.StatusDanger)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ikon Bawaan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarIconPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedIcon && (clearPhoto || account.avatarPath.isNullOrBlank())
                        val vec = avatarPresetVector(preset)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) selectedAccent.color.copy(alpha = 0.16f) else MuseColors.SurfaceSoft)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) selectedAccent.color else MuseColors.BorderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedIcon = preset
                                    clearPhoto = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (vec != null) {
                                Icon(
                                    imageVector = vec,
                                    contentDescription = preset.label,
                                    tint = if (isSelected) selectedAccent.color else MuseColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = account.initials,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) selectedAccent.color else MuseColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tema Gradien Kartu",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedAccent
                        val (gStart, gEnd) = cardGradientColors(preset.id)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(gStart, gEnd)))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MuseColors.TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedAccent = preset
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSaveStyle(selectedAccent.id, selectedIcon.id, clearPhoto) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.TextPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Simpan Perubahan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EmptyAccountsCard(
    isFiltered: Boolean,
    onAddClick: () -> Unit
) {
    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MuseColors.SurfaceWhite,
        borderColor = MuseColors.BorderSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isFiltered) "Tidak ada kartu di filter ini" else "Belum ada akun Muse",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isFiltered) {
                    "Pilih filter Semua atau tambah kartu akun baru."
                } else {
                    "Tambahkan profil pertama untuk mulai login ke muse.ai."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MuseColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!isFiltered) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onAddClick,
                    shape = CircleShape,
                    color = MuseColors.Accent
                ) {
                    Text(
                        text = "Tambah Akun Pertama",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameAccountDialog(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(account.id) { mutableStateOf(account.label) }
    val trimmed = text.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Ubah Nama Profil",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 32) text = it },
                singleLine = true,
                label = { Text("Nama Akun") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MuseColors.Accent,
                    unfocusedBorderColor = MuseColors.BorderStrong,
                    focusedTextColor = MuseColors.TextPrimary,
                    unfocusedTextColor = MuseColors.TextPrimary,
                    focusedLabelColor = MuseColors.AccentText,
                    unfocusedLabelColor = MuseColors.TextSecondary,
                    cursorColor = MuseColors.Accent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmed) },
                enabled = trimmed.isNotEmpty()
            ) {
                Text("Simpan", color = MuseColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MuseColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (isDestructive) MuseColors.StatusDanger else MuseColors.Accent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    installedVersion: String,
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadError: String?,
    hasDownloadedApk: Boolean,
    onDismiss: () -> Unit,
    onDownloadOrInstall: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MuseColors.AccentSoft,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MuseColors.Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Update Tersedia",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = "v$installedVersion -> v${updateInfo.latestVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MuseColors.AccentText
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = updateInfo.releaseTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary
                )

                if (updateInfo.releaseNotes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MuseColors.SurfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                // v4.0.4: catatan batas pesan + SQL migrasi singkat
                // dengan tombol salin, agar pengguna bisa mengatur
                // backend-nya sendiri dari notifikasi pembaruan ini.
                if (!id.rhtech.musemulti.GitHubUpdateManager.isNewerVersion("4.0.4", updateInfo.latestVersion)) {
                    val clipboard = LocalClipboardManager.current
                    var sqlCopied by remember { mutableStateOf(false) }
                    Text(
                        text = id.rhtech.musemulti.MESSAGE_LIMIT_UPDATE_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MuseColors.SurfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Text(
                            text = id.rhtech.musemulti.MESSAGE_LIMIT_MIGRATION_SQL,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MuseColors.TextSecondary,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                    TextButton(onClick = {
                        clipboard.setText(
                            AnnotatedString(
                                id.rhtech.musemulti.MESSAGE_LIMIT_MIGRATION_SQL
                            )
                        )
                        sqlCopied = true
                    }) {
                        Text(
                            if (sqlCopied) "SQL tersalin" else "Salin SQL",
                            color = MuseColors.Accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // v4.0.5: catatan penanda kehadiran + SQL migrasi
                // singkat dengan tombol salin, pola yang sama.
                if (!id.rhtech.musemulti.GitHubUpdateManager.isNewerVersion("4.0.5", updateInfo.latestVersion)) {
                    val clipboard = LocalClipboardManager.current
                    var presenceSqlCopied by remember { mutableStateOf(false) }
                    Text(
                        text = id.rhtech.musemulti.PRESENCE_UPDATE_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MuseColors.SurfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        Text(
                            text = id.rhtech.musemulti.PRESENCE_MIGRATION_SQL,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MuseColors.TextSecondary,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                    TextButton(onClick = {
                        clipboard.setText(
                            AnnotatedString(
                                id.rhtech.musemulti.PRESENCE_MIGRATION_SQL
                            )
                        )
                        presenceSqlCopied = true
                    }) {
                        Text(
                            if (presenceSqlCopied) "SQL tersalin" else "Salin SQL",
                            color = MuseColors.Accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (updateInfo.apkSizeBytes > 0L) {
                    Text(
                        text = "Ukuran file: ${formatBytes(updateInfo.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mengunduh APK...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.TextSecondary
                            )
                            Text(
                                text = "$downloadProgress%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.AccentText
                            )
                        }
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MuseColors.Accent,
                            trackColor = MuseColors.SurfaceSoft
                        )
                    }
                }

                if (!downloadError.isNullOrBlank()) {
                    Text(
                        text = downloadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.StatusDanger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadOrInstall,
                enabled = !isDownloading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = when {
                        isDownloading -> "Mengunduh..."
                        hasDownloadedApk -> "Pasang Sekarang"
                        else -> "Unduh & Pasang"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading
            ) {
                Text("Nanti", color = MuseColors.TextSecondary)
            }
        }
    )
}

internal fun formatCompactDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}j ${minutes}m"
        minutes > 0L -> "${minutes}m"
        else -> "${seconds}d"
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}
