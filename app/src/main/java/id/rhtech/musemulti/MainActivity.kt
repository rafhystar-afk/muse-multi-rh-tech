package id.rhtech.musemulti

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import id.rhtech.musemulti.ui.AccountDetailScreen
import id.rhtech.musemulti.ui.AccountFilter
import id.rhtech.musemulti.ui.AccountStatus
import id.rhtech.musemulti.ui.AccountSwitcherScreen
import id.rhtech.musemulti.ui.AddAccountSheet
import id.rhtech.musemulti.ui.CardSoundEffects
import id.rhtech.musemulti.ui.DailyActivityPoint
import id.rhtech.musemulti.ui.HomeTab
import id.rhtech.musemulti.ui.HomeTelemetry
import id.rhtech.musemulti.ui.MuseAccount
import id.rhtech.musemulti.ui.MuseColors
import id.rhtech.musemulti.ui.MuseUsageQuota
import id.rhtech.musemulti.ui.MuseVaultTheme
import id.rhtech.musemulti.ui.OwnerScreen
import id.rhtech.musemulti.ui.ParticipantsScreen
import id.rhtech.musemulti.ui.SettingsPage
import id.rhtech.musemulti.ui.StaticBottomBar
import id.rhtech.musemulti.ui.TasksScreen
import id.rhtech.musemulti.ui.WebViewWorkspaceScreen
import id.rhtech.musemulti.ui.WorkspaceScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Root aplikasi Muse Multi RH Tech v3.0.0-alpha.6.
 *
 * Basis peraja (deck Beranda, Monitor/Sesi, WebView multi-profil,
 * telemetri, update GitHub) + stack tim RH Tech dari clean13
 * (Profil Owner, Peserta + paket agent, Ruang Kerja, Tugas,
 * StaticBottomBar 5 tab, tema Terang/Gelap).
 */
class MainActivity : ComponentActivity() {
    private lateinit var accountRepository: AccountRepository
    private lateinit var teamStore: TeamStore
    private lateinit var telemetryCollector: TelemetryCollector
    private lateinit var backgroundWebViewHost: FrameLayout
    private val webViewManager = MuseWebViewManager()

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingAvatarAccountId: String? = null

    private val avatarPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val targetId = pendingAvatarAccountId
        pendingAvatarAccountId = null
        if (targetId == null || uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                accountRepository.saveAvatarImage(targetId, uri)
            }
            if (savedPath != null) {
                updateAccountField(targetId) { it.copy(avatarPath = savedPath) }
                Toast.makeText(this@MainActivity, "Avatar diperbarui", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@MainActivity, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@registerForActivityResult

        val data = result.data
        val uris = parseFileChooserResult(result.resultCode, data)
        callback.onReceiveValue(uris)
    }

    private var accounts by mutableStateOf<List<MuseAccount>>(emptyList())
    private var selectedHomeTab by mutableStateOf(HomeTab.BERANDA)
    private var selectedFilter by mutableStateOf(AccountFilter.ALL)
    private var activeAccountId by mutableStateOf<String?>(null)
    private var showAddSheet by mutableStateOf(false)
    private var telemetry by mutableStateOf(HomeTelemetry())
    private var dailyActivity by mutableStateOf<List<DailyActivityPoint>>(emptyList())
    private var cookieAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var warmAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var webViewRenderEpoch by mutableIntStateOf(0)
    private var sessionStartElapsedMs: Long = 0L

    private var installedVersion by mutableStateOf("3.0.0-alpha.6")
    private var availableUpdate by mutableStateOf<AppUpdateInfo?>(null)
    private var showUpdateDialog by mutableStateOf(false)
    private var isCheckingUpdate by mutableStateOf(false)
    private var updateStatusMessage by mutableStateOf<String?>(null)
    private var isDownloadingUpdate by mutableStateOf(false)
    private var downloadProgress by mutableIntStateOf(0)
    private var downloadError by mutableStateOf<String?>(null)
    private var downloadedApkFile by mutableStateOf<File?>(null)

    // Preferensi tim (TeamStore, dimigrasi sekali jalan dari muse_app_prefs)
    private var cardSoundEnabled by mutableStateOf(true)
    private var backgroundMonitorEnabled by mutableStateOf(true)
    private var darkTheme by mutableStateOf(false)
    private var autoUpdateCheck by mutableStateOf(true)

    // Stack tim RH Tech
    private var config by mutableStateOf(WorkspaceRecord())
    private var detailAccountId by mutableStateOf<String?>(null)
    private var showOwner by mutableStateOf(false)
    private var showSettings by mutableStateOf(false)
    private var showParticipants by mutableStateOf(false)
    private var workspaceReturn by mutableStateOf(HomeTab.BERANDA)
    private var pendingCreateTask by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableHighRefreshRate()
        configureSystemBars(isHome = true)

        accountRepository = AccountRepository(this)
        teamStore = TeamStore(this)
        telemetryCollector = TelemetryCollector(this)
        backgroundWebViewHost = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean = false
        }.apply {
            isClickable = false
            isFocusable = false
        }
        accounts = accountRepository.loadAccounts()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        installedVersion = GitHubUpdateManager.getInstalledVersionName(this)

        // Migrasi sekali jalan: toggle peraja (muse_app_prefs) -> ui_preferences.
        // Akun + Vault (Profil Owner, token perangkat, paket) memakai nama
        // SharedPreferences/kunci yang sama dengan clean13, jadi langsung terbaca.
        teamStore.migrateLegacyAppPrefs()
        cardSoundEnabled = teamStore.cardSoundEnabled()
        backgroundMonitorEnabled = teamStore.monitorBackground()
        darkTheme = teamStore.darkTheme()
        autoUpdateCheck = teamStore.autoUpdateCheck()
        config = teamStore.workspace()
        CardSoundEffects.enabled = cardSoundEnabled
        MuseNotificationHelper.ensureChannels(this)
        requestNotificationPermissionIfNeeded()
        handleNotificationIntent(intent)
        checkForAppUpdate(manual = false)

        if (!webViewManager.isMultiProfileSupported) {
            Toast.makeText(
                this,
                "WebView perangkat tidak mendukung Multi-Profile terisolasi.",
                Toast.LENGTH_LONG
            ).show()
        }

        setContent {
            MuseVaultTheme(darkTheme = darkTheme) {
                val activeAccount = accounts.firstOrNull { it.id == activeAccountId }
                val detailAccount = accounts.firstOrNull { it.id == detailAccountId }

                LaunchedEffect(activeAccountId, selectedHomeTab) {
                    configureSystemBars(isHome = activeAccountId == null, homeTab = selectedHomeTab)
                    if (activeAccountId == null) {
                        val isTelemetryTab = selectedHomeTab == HomeTab.MONITOR || selectedHomeTab == HomeTab.SESSIONS
                        refreshTelemetry(probeNetwork = telemetry.museOnline == null, checkCookies = true)
                        if (isTelemetryTab) {
                            while (activeAccountId == null && (selectedHomeTab == HomeTab.MONITOR || selectedHomeTab == HomeTab.SESSIONS)) {
                                delay(5000L)
                                refreshTelemetry(probeNetwork = false, checkCookies = false)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-size invisible host behind UI keeps background warm WebViews alive with zero layout reflow
                    AndroidView(
                        factory = { backgroundWebViewHost },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0f)
                    )

                    if (activeAccount != null) {
                        WebViewWorkspaceScreen(
                            activeAccount = activeAccount,
                            allAccounts = accounts,
                            renderEpoch = webViewRenderEpoch,
                            webViewFactory = { context, account, onProgressChanged ->
                                webViewManager.setAccountEventCallbacks(
                                    accountId = account.id,
                                    onIdentityDetected = { name ->
                                        updateAccountField(account.id) { it.copy(detectedName = name) }
                                    },
                                    onSessionStatus = { vmState, vmName, expired ->
                                        updateAccountField(account.id) {
                                            it.copy(
                                                vmState = vmState ?: it.vmState,
                                                vmName = vmName ?: it.vmName,
                                                sessionExpired = expired
                                            )
                                        }
                                    },
                                    onIncomingMessage = { _ ->
                                        val isForegroundAccount = activeAccountId == account.id
                                        if (!isForegroundAccount) {
                                            // Show in-app message icon badge only (no OS status-bar notification)
                                            updateAccountField(account.id) { it.copy(unreadCount = it.unreadCount + 1) }
                                        }
                                    },
                                    onApprovalsUpdated = { count ->
                                        updateAccountField(account.id) { it.copy(pendingApprovalsCount = count) }
                                    },
                                    onScheduledTasksUpdated = { tasks ->
                                        updateAccountField(account.id) { it.copy(scheduledTasks = tasks) }
                                    }
                                )
                                webViewManager.getOrCreateWebView(
                                    context = context,
                                    account = account,
                                    onProgressChanged = onProgressChanged,
                                    onUsageCaptured = { captured, isManual ->
                                        handleUsageCaptured(account.id, captured, showToast = isManual)
                                    },
                                    onUsageSyncFailed = {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Pastikan akun sudah login di muse.ai untuk sync kuota.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onRendererGone = {
                                        warmAccountIds = webViewManager.warmAccountIds
                                        if (activeAccountId == account.id) {
                                            webViewRenderEpoch++
                                        }
                                    },
                                    onShowFileChooser = ::launchFileChooser
                                ).also {
                                    warmAccountIds = webViewManager.warmAccountIds
                                }
                            },
                            onBackToAccounts = { returnToHome() },
                            backLabel = if (workspaceReturn == HomeTab.WORKSPACE) {
                                "Kembali ke Ruang Kerja"
                            } else {
                                "Kembali ke Beranda"
                            },
                            onSwitchAccount = { nextAccount -> openAccount(nextAccount) },
                            onSyncUsage = { webView ->
                                webViewManager.scanUsageNow(webView)
                            },
                            onWebAction = { testId ->
                                webViewManager.triggerWebAction(activeAccount.id, testId)
                            },
                            onWebViewDetached = { detachedAccountId ->
                                if (backgroundMonitorEnabled) {
                                    webViewManager.attachToBackgroundHost(detachedAccountId, backgroundWebViewHost)
                                } else {
                                    webViewManager.pauseOtherWebViews(exceptId = activeAccountId)
                                }
                            }
                        )
                    } else if (detailAccount != null) {
                        AccountDetailScreen(
                            dark = darkTheme,
                            store = teamStore,
                            account = detailAccount,
                            accounts = accounts,
                            config = config,
                            warm = detailAccount.id in warmAccountIds,
                            multiProfileSupported = webViewManager.isMultiProfileSupported,
                            onBack = { detailAccountId = null },
                            onOpenAccount = { target ->
                                detailAccountId = null
                                openAccount(target)
                            },
                            onAccountsChange = { updated ->
                                accounts = updated
                                accountRepository.saveAccounts(updated)
                            },
                            onOpenParticipants = { showParticipants = true },
                            onDeleteAccount = { target -> deleteAccount(target) },
                            onPickAvatarPhoto = { target ->
                                pendingAvatarAccountId = target.id
                                avatarPickerLauncher.launch("image/*")
                            }
                        )
                    } else if (showOwner) {
                        OwnerScreen(
                            dark = darkTheme,
                            store = teamStore,
                            accounts = accounts,
                            config = config,
                            onBack = { showOwner = false },
                            onSaveConfig = { updated ->
                                config = updated
                                teamStore.saveWorkspace(updated)
                            },
                            onAccountsChange = { updated ->
                                accounts = updated
                                accountRepository.saveAccounts(updated)
                            },
                            onOpenParticipants = { showParticipants = true },
                            onDarkChange = { enabled ->
                                darkTheme = enabled
                                teamStore.saveDarkTheme(enabled)
                            },
                            onOpenSettings = {
                                showOwner = false
                                showSettings = true
                            }
                        )
                    } else if (showSettings) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        showSettings = false
                                        showOwner = true
                                    },
                                    shape = CircleShape,
                                    color = MuseColors.SurfaceWhite,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MuseColors.BorderSubtle)
                                ) {
                                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Kembali ke Profil Owner",
                                            tint = MuseColors.TextPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Kembali ke Profil Owner",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MuseColors.TextSecondary
                                )
                            }
                            SettingsPage(
                                installedVersion = installedVersion,
                                availableUpdate = availableUpdate,
                                isCheckingUpdate = isCheckingUpdate,
                                updateStatusMessage = updateStatusMessage,
                                cardSoundEnabled = cardSoundEnabled,
                                backgroundMonitorEnabled = backgroundMonitorEnabled,
                                darkTheme = darkTheme,
                                autoUpdateCheck = autoUpdateCheck,
                                warmCount = warmAccountIds.size,
                                profileStorageBytes = telemetry.profileStorageBytes,
                                onCheckUpdateClick = { checkForAppUpdate(manual = true) },
                                onOpenUpdateDialog = { showUpdateDialog = true },
                                onToggleCardSound = { enabled ->
                                    cardSoundEnabled = enabled
                                    CardSoundEffects.enabled = enabled
                                    teamStore.saveCardSoundEnabled(enabled)
                                },
                                onToggleBackgroundMonitor = { enabled ->
                                    backgroundMonitorEnabled = enabled
                                    teamStore.saveMonitorBackground(enabled)
                                    if (!enabled) {
                                        webViewManager.pauseOtherWebViews(exceptId = activeAccountId)
                                    } else {
                                        webViewManager.resumeAllWarmWebViews()
                                    }
                                },
                                onToggleDarkTheme = { enabled ->
                                    darkTheme = enabled
                                    teamStore.saveDarkTheme(enabled)
                                },
                                onToggleAutoUpdateCheck = { enabled ->
                                    autoUpdateCheck = enabled
                                    teamStore.saveAutoUpdateCheck(enabled)
                                },
                                onCloseAllWarmTabs = { closeAllWarmTabs() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        when (selectedHomeTab) {
                            HomeTab.WORKSPACE -> WorkspaceScreen(
                                dark = darkTheme,
                                store = teamStore,
                                config = config,
                                accounts = accounts,
                                onOpenOwner = { showOwner = true },
                                onOpenAccount = { target -> openAccount(target, fromWorkspace = true) }
                            )
                            HomeTab.TASKS -> TasksScreen(
                                dark = darkTheme,
                                store = teamStore,
                                config = config,
                                accounts = accounts,
                                pendingCreateTask = pendingCreateTask,
                                onPendingCreateConsumed = { pendingCreateTask = false },
                                onOpenOwner = { showOwner = true }
                            )
                            else -> AccountSwitcherScreen(
                                accounts = accounts,
                                selectedHomeTab = selectedHomeTab,
                                selectedFilter = selectedFilter,
                                telemetry = telemetry,
                                dailyActivity = dailyActivity,
                                warmAccountIds = warmAccountIds,
                                cookieAccountIds = cookieAccountIds,
                                onHomeTabSelected = { selectedHomeTab = it },
                                onFilterSelected = { selectedFilter = it },
                                onRefreshTelemetry = { refreshTelemetry(probeNetwork = true, checkCookies = true) },
                                onOpenAccount = { target -> openAccount(target) },
                                onAddAccountClick = { showAddSheet = true },
                                onOpenOwner = { showOwner = true },
                                onOpenDetail = { target -> detailAccountId = target.id },
                                onResetSession = { target -> resetAccountSession(target) },
                                onCloseWarmTab = { target -> closeWarmTab(target) },
                                onCloseAllWarmTabs = { closeAllWarmTabs() },
                                onSyncAccountQuota = { target ->
                                    val synced = webViewManager.syncAccountUsageById(target.id)
                                    if (!synced) {
                                        openAccount(target)
                                    }
                                },
                                installedVersion = installedVersion,
                                availableUpdate = availableUpdate,
                                showUpdateDialog = showUpdateDialog,
                                isDownloadingUpdate = isDownloadingUpdate,
                                downloadProgress = downloadProgress,
                                downloadError = downloadError,
                                hasDownloadedApk = downloadedApkFile?.exists() == true,
                                onOpenUpdateDialog = { showUpdateDialog = true },
                                onDismissUpdateDialog = {
                                    if (!isDownloadingUpdate) showUpdateDialog = false
                                },
                                onStartUpdateDownload = { startOrInstallUpdate() }
                            )
                        }

                        // Dock 5 tab statis (alpha.4): lingkaran 48dp, hanya
                        // warna berubah saat diklik — sama untuk semua tab.
                        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                            StaticBottomBar(
                                dark = darkTheme,
                                destination = selectedHomeTab,
                                unreadTotal = accounts.sumOf { it.unreadCount },
                                onDestination = { selectedHomeTab = it }
                            )
                        }
                    }

                    if (showParticipants) {
                        ParticipantsScreen(
                            dark = darkTheme,
                            store = teamStore,
                            accounts = accounts,
                            config = config,
                            onBack = { showParticipants = false },
                            onAccountsChange = { updated ->
                                accounts = updated
                                accountRepository.saveAccounts(updated)
                            }
                        )
                    }

                    if (showAddSheet) {
                        AddAccountSheet(
                            suggestedLabel = accountRepository.nextSuggestedLabel(accounts),
                            onDismiss = { showAddSheet = false },
                            onCreateAndOpen = { label, accentId, iconId ->
                                showAddSheet = false
                                createAndOpenAccount(label, accentId, iconId)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val currentId = activeAccountId
        webViewManager.resumeAllWarmWebViews()
        if (currentId != null) {
            if (sessionStartElapsedMs == 0L) {
                sessionStartElapsedMs = SystemClock.elapsedRealtime()
            }
            webViewManager.resumeActiveWebView(currentId)
        } else {
            refreshTelemetry(probeNetwork = false, checkCookies = true)
        }
    }

    override fun onPause() {
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        webViewManager.pauseAllWebViews()
        super.onPause()
    }

    private fun refreshTelemetry(probeNetwork: Boolean, checkCookies: Boolean = true) {
        lifecycleScope.launch {
            warmAccountIds = webViewManager.warmAccountIds
            val detectedCookies = if (checkCookies) {
                webViewManager.accountsWithCookies(accounts.map { it.id }).also {
                    cookieAccountIds = it
                }
            } else {
                cookieAccountIds
            }
            if (checkCookies) {
                dailyActivity = accountRepository.loadRecentDailyActivity()
            }

            val snapshot = withContext(Dispatchers.IO) {
                telemetryCollector.collectLocalSnapshot(
                    multiProfileSupported = webViewManager.isMultiProfileSupported,
                    warmWebViewCount = webViewManager.warmCount,
                    cookieProfileCount = detectedCookies.size,
                    previous = telemetry
                )
            }
            telemetry = if (probeNetwork) snapshot.copy(isProbing = true) else snapshot

            if (probeNetwork) {
                telemetry = telemetryCollector.probeMuseEndpoint(telemetry)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun enableHighRefreshRate() {
        runCatching {
            val currentDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: windowManager.defaultDisplay
            } else {
                windowManager.defaultDisplay
            } ?: return

            val currentMode = currentDisplay.mode ?: return
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            if (bestMode.modeId != currentMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars(isHome: Boolean, homeTab: HomeTab = HomeTab.BERANDA) {
        if (isHome && !darkTheme) {
            window.statusBarColor = 0xFFF4F6FA.toInt()
            window.navigationBarColor = 0xFFFFFFFF.toInt()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        } else {
            val dark = if (isHome) 0xFF0B1220.toInt() else 0xFF0B0D0F.toInt()
            window.statusBarColor = dark
            window.navigationBarColor = dark
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    private fun returnToHome() {
        val leavingId = activeAccountId
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        if (leavingId != null) {
            updateAccountField(leavingId) { if (it.unreadCount > 0) it.copy(unreadCount = 0) else it }
        }
        // Keep warm WebViews running while inside the app so incoming messages trigger in-app badges
        activeAccountId = null
        // Dibuka dari Ruang Kerja -> kembali ke tab Ruang Kerja.
        selectedHomeTab = workspaceReturn
        workspaceReturn = HomeTab.BERANDA
        refreshTelemetry(probeNetwork = true, checkCookies = true)
    }

    private fun flushActiveSessionDuration() {
        val currentId = activeAccountId ?: return
        if (sessionStartElapsedMs <= 0L) return

        val elapsedSeconds = ((SystemClock.elapsedRealtime() - sessionStartElapsedMs) / 1000L)
            .coerceAtLeast(0L)
        sessionStartElapsedMs = 0L
        if (elapsedSeconds == 0L) return

        val updated = accounts.map { item ->
            if (item.id == currentId) {
                item.copy(totalSessionSeconds = item.totalSessionSeconds + elapsedSeconds)
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun openAccount(account: MuseAccount, fromWorkspace: Boolean = false) {
        if (activeAccountId != null && activeAccountId != account.id) {
            flushActiveSessionDuration()
        }

        val nowMs = System.currentTimeMillis()
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.ACTIVE,
                    lastOpenedText = accountRepository.formatOpenedTimestamp(),
                    openCount = item.openCount + 1,
                    lastOpenedEpochMs = nowMs,
                    unreadCount = 0
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        if (fromWorkspace) workspaceReturn = HomeTab.WORKSPACE
        activeAccountId = account.id
        webViewManager.setAccountBackgroundState(account.id, inBackground = false)
    }

    private fun createAndOpenAccount(label: String, accentId: String, avatarIconId: String) {
        val nowMs = System.currentTimeMillis()
        val newAccount = MuseAccount(
            id = accountRepository.newProfileId(),
            label = label,
            status = AccountStatus.ACTIVE,
            accentId = accentId,
            avatarIconId = avatarIconId,
            lastOpenedText = accountRepository.formatOpenedTimestamp(),
            openCount = 1,
            lastOpenedEpochMs = nowMs
        )
        val updated = accounts + newAccount
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        activeAccountId = newAccount.id
    }

    private fun resetAccountSession(account: MuseAccount) {
        if (activeAccountId == account.id) {
            flushActiveSessionDuration()
            activeAccountId = null
        }
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.NEW,
                    lastOpenedText = "Sesi direset",
                    usageQuota = null
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun handleUsageCaptured(
        accountId: String,
        captured: MuseUsageQuota,
        showToast: Boolean
    ) {
        val target = accounts.firstOrNull { it.id == accountId } ?: return
        val normalized = captured.copy(syncedAtText = accountRepository.formatSyncTimestamp())
        val previous = target.usageQuota
        val valuesChanged = previous == null ||
            previous.planName != normalized.planName ||
            previous.weeklyUsedPercent != normalized.weeklyUsedPercent ||
            previous.weeklyResetText != normalized.weeklyResetText ||
            previous.additionalUsedPercent != normalized.additionalUsedPercent ||
            previous.additionalLeftText != normalized.additionalLeftText ||
            previous.additionalPermanent != normalized.additionalPermanent

        val updated = accounts.map { item ->
            if (item.id == accountId) item.copy(usageQuota = normalized) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)

        if (showToast) {
            val parts = buildList {
                normalized.weeklyUsedPercent?.let { add("Weekly $it%") }
                normalized.additionalUsedPercent?.let { add("Extra $it%") }
            }.joinToString(" • ")
            val suffix = if (parts.isNotEmpty()) ": $parts" else ""
            Toast.makeText(
                this,
                "Kuota ${target.label} tersimpan$suffix",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun deleteAccount(account: MuseAccount) {
        if (activeAccountId == account.id) {
            sessionStartElapsedMs = 0L
            activeAccountId = null
        }
        if (detailAccountId == account.id) detailAccountId = null
        accountRepository.deleteAvatarImage(account.avatarPath)
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.filterNot { it.id == account.id }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun closeWarmTab(account: MuseAccount) {
        webViewManager.destroyWebView(account.id, clearCache = false)
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun closeAllWarmTabs() {
        webViewManager.destroyAll()
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun launchFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams
    ): Boolean {
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = filePathCallback

        val intent = runCatching {
            fileChooserParams.createIntent().apply {
                if (fileChooserParams.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            return false
        }

        return runCatching {
            fileChooserLauncher.launch(intent)
            true
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            false
        }
    }

    private fun parseFileChooserResult(resultCode: Int, data: Intent?): Array<Uri>? {
        if (resultCode != Activity.RESULT_OK || data == null) return null

        val clipData = data.clipData
        if (clipData != null && clipData.itemCount > 0) {
            return Array(clipData.itemCount) { index ->
                clipData.getItemAt(index).uri
            }
        }
        return WebChromeClient.FileChooserParams.parseResult(resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val targetAccountId = intent?.getStringExtra(MuseNotificationHelper.EXTRA_ACCOUNT_ID) ?: return
        val target = accounts.firstOrNull { it.id == targetAccountId } ?: return
        openAccount(target)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkForAppUpdate(manual: Boolean) {
        if (isCheckingUpdate) return
        if (!manual) {
            if (!autoUpdateCheck) return
            val lastMs = teamStore.lastUpdateCheckMs()
            if (lastMs > 0L && System.currentTimeMillis() - lastMs < 6L * 60L * 60L * 1000L) return
        }
        isCheckingUpdate = true
        teamStore.saveLastUpdateCheckMs(System.currentTimeMillis())
        if (manual) {
            updateStatusMessage = "Memeriksa rilis terbaru di GitHub..."
        }
        lifecycleScope.launch {
            when (val result = GitHubUpdateManager.checkForUpdate(installedVersion)) {
                is UpdateCheckResult.Available -> {
                    availableUpdate = result.info
                    updateStatusMessage = "Update v${result.info.latestVersion} tersedia"
                    if (manual) {
                        showUpdateDialog = true
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    availableUpdate = null
                    updateStatusMessage = "Sudah versi terbaru (v${result.currentVersion})"
                    if (manual) {
                        Toast.makeText(
                            this@MainActivity,
                            "Muse Multi sudah versi terbaru (v${result.currentVersion})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (manual) {
                        updateStatusMessage = result.message
                        Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            isCheckingUpdate = false
        }
    }

    private fun startOrInstallUpdate() {
        val info = availableUpdate ?: return
        val existingFile = downloadedApkFile
        if (existingFile != null && existingFile.exists()) {
            GitHubUpdateManager.installApk(this, existingFile)
            return
        }
        if (isDownloadingUpdate) return

        isDownloadingUpdate = true
        downloadProgress = 0
        downloadError = null

        lifecycleScope.launch {
            val result = GitHubUpdateManager.downloadApk(
                context = this@MainActivity,
                info = info,
                onProgress = { pct -> downloadProgress = pct }
            )
            isDownloadingUpdate = false
            result.onSuccess { apkFile ->
                downloadedApkFile = apkFile
                GitHubUpdateManager.installApk(this@MainActivity, apkFile)
            }.onFailure { err ->
                downloadError = err.localizedMessage ?: "Gagal mengunduh file APK"
            }
        }
    }

    private fun updateAccountField(accountId: String, transform: (MuseAccount) -> MuseAccount) {
        val updated = accounts.map { if (it.id == accountId) transform(it) else it }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    override fun onDestroy() {
        flushActiveSessionDuration()
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = null
        webViewManager.destroyAll()
        super.onDestroy()
    }
}
