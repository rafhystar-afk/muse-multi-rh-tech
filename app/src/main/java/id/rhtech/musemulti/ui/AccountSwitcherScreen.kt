package id.rhtech.musemulti.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import id.rhtech.musemulti.AppUpdateInfo
import id.rhtech.musemulti.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    cookieAccountIds: Set<String>,
    onHomeTabSelected: (HomeTab) -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenOwner: () -> Unit,
    onOpenDetail: (MuseAccount) -> Unit,
    onResetSession: (MuseAccount) -> Unit,
    onCloseWarmTab: (MuseAccount) -> Unit,
    onCloseAllWarmTabs: () -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    installedVersion: String = "3.0.0-alpha.6",
    availableUpdate: AppUpdateInfo? = null,
    showUpdateDialog: Boolean = false,
    isDownloadingUpdate: Boolean = false,
    downloadProgress: Int = 0,
    downloadError: String? = null,
    hasDownloadedApk: Boolean = false,
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onStartUpdateDownload: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var resettingAccount by remember { mutableStateOf<MuseAccount?>(null) }

    MonitorCanvasBackground(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = selectedHomeTab,
                animationSpec = tween(durationMillis = 150),
                label = "home_tab_crossfade"
            ) { tab ->
                when (tab) {
                    HomeTab.BERANDA -> AccountsPage(
                        accounts = accounts,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        availableUpdate = availableUpdate,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onFilterSelected = onFilterSelected,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onOpenDetail = onOpenDetail,
                        onOpenAccount = onOpenAccount,
                        onAddAccountClick = onAddAccountClick,
                        onOpenOwner = onOpenOwner
                    )

                    HomeTab.MONITOR -> MonitorPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onOpenDetail = onOpenDetail,
                        onSyncAccountQuota = onSyncAccountQuota
                    )

                    HomeTab.SESSIONS -> SessionsPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onOpenDetail = onOpenDetail,
                        onCloseWarmTab = onCloseWarmTab,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        onResetSession = { resettingAccount = it }
                    )

                    // WORKSPACE / TASKS dirender MainActivity (halaman tim),
                    // SETTINGS dirender sebagai overlay dari Profil Owner.
                    else -> Box(Modifier.fillMaxSize())
                }
            }

            // Bilah bawah 5 tab (StaticBottomBar) dirender MainActivity
            // sebagai overlay, agar sama untuk Beranda/Ruang Kerja/Tugas/
            // Monitor/Sesi — bukan di dalam AccountSwitcherScreen.
        }
    }

    // Ketuk kartu akun kini membuka layar detail agent (SATU tombol
    // navy "Buka"), bukan popup — lihat AccountDetailScreen.
    // Ubah nama/avatar/foto dan hapus akun pindah ke sana; reset sesi
    // tetap dari tab Sesi (dialog konfirmasi di bawah).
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
    onOpenDetail: (MuseAccount) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenOwner: () -> Unit
) {
    val activeCount = remember(accounts) { accounts.count { it.status == AccountStatus.ACTIVE } }
    val newCount = remember(accounts) { accounts.count { it.status == AccountStatus.NEW } }
    val filteredAccounts = remember(accounts, selectedFilter) {
        when (selectedFilter) {
            AccountFilter.ALL -> accounts
            AccountFilter.ACTIVE -> accounts.filter { it.status == AccountStatus.ACTIVE }
            AccountFilter.NEW -> accounts.filter { it.status == AccountStatus.NEW }
        }
    }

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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean airy header with large transparent 3-mascot PNG trio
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
                            painter = painterResource(id = R.drawable.logo_multi_muse_ai),
                            contentDescription = "Muse Multi RH Tech",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp)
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
                        Surface(
                            onClick = onAddAccountClick,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah akun",
                                    tint = MuseColors.Accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                        Surface(
                            onClick = onOpenOwner,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Profil Owner",
                                    tint = MuseColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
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

        // Compact filter bar
        item(key = "filter_bar", contentType = "filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountFilter.entries.forEach { filter ->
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
                    onInspectFront = { onOpenDetail(it) },
                    onEnterAccount = { onOpenAccount(it) },
                    onEditAvatar = { onOpenDetail(it) },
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
                        text = "Geser kartu ke atas atau ketuk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }
            }

            // Compact 3-column mini-card grid so user never has to scroll far
            val miniGridRows = filteredAccounts.withIndex().toList().chunked(3)
            items(
                items = miniGridRows,
                key = { row -> "mini_row_" + row.joinToString("_") { it.value.id } },
                contentType = { "mini_grid_row" }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { indexed ->
                        val index = indexed.index
                        val account = indexed.value
                        val isSelected = index == frontIndex
                        val isWarm = account.id in warmAccountIds
                        CompactMiniAccountTile(
                            account = account,
                            isFrontCard = isSelected,
                            isWarmInRam = isWarm,
                            onTileClick = {
                                if (!isSelected) {
                                    selectCardIndex(index)
                                } else {
                                    onOpenDetail(account)
                                }
                            },
                            onEnterClick = { onOpenAccount(account) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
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

@Composable
internal fun LightPageHeader(
    title: String,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit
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
                onClick = onAddClick,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah akun",
                        tint = MuseColors.Accent,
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
internal fun ChangeAvatarSheet(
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
