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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import id.rhtech.musemulti.ui.AccountFilter
import id.rhtech.musemulti.ui.AccountStatus
import id.rhtech.musemulti.ui.AccountSwitcherScreen
import id.rhtech.musemulti.ui.AddAccountSheet
import id.rhtech.musemulti.ui.CardSoundEffects
import id.rhtech.musemulti.ui.DailyActivityPoint
import id.rhtech.musemulti.ui.HomeTab
import id.rhtech.musemulti.ui.HomeTelemetry
import id.rhtech.musemulti.ui.resetAccountSessionState
import id.rhtech.musemulti.ui.shouldProbeTelemetry
import id.rhtech.musemulti.ui.MuseAccount
import id.rhtech.musemulti.ui.MuseUsageQuota
import id.rhtech.musemulti.ui.MuseVaultTheme
import id.rhtech.musemulti.ui.returnTabForOrigin
import id.rhtech.musemulti.ui.WebViewWorkspaceScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var accountRepository: AccountRepository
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

    // alpha.16: izin mikrofon untuk bicara suara di WebView muse.ai.
    // Callback WebView yang menunggu dipanggil sekali dengan hasilnya;
    // penolakan permanen diarahkan ke Pengaturan aplikasi (dialog),
    // tanpa loop permintaan.
    private val pendingMicCallbacks = mutableListOf<(Boolean) -> Unit>()
    private var showMicSettingsDialog by mutableStateOf(false)

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val callbacks = pendingMicCallbacks.toList()
        pendingMicCallbacks.clear()
        callbacks.forEach { it(granted) }
        if (!granted) {
            val prefs = getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
            val askedBefore = prefs.getBoolean("mic_permission_asked", false)
            prefs.edit().putBoolean("mic_permission_asked", true).apply()
            if (askedBefore && !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
                showMicSettingsDialog = true
            } else {
                Toast.makeText(
                    this,
                    "Izin mikrofon ditolak, bicara suara belum bisa dipakai.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun requestMicrophonePermission(callback: (Boolean) -> Unit) {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            callback(true)
            return
        }
        val alreadyAsking = pendingMicCallbacks.isNotEmpty()
        pendingMicCallbacks.add(callback)
        if (!alreadyAsking) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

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
    private var selectedHomeTab by mutableStateOf(HomeTab.ACCOUNTS)
    private var selectedFilter by mutableStateOf(AccountFilter.ALL)
    private var activeAccountId by mutableStateOf<String?>(null)
    private var showAddSheet by mutableStateOf(false)
    private var telemetry by mutableStateOf(HomeTelemetry())
    private var dailyActivity by mutableStateOf<List<DailyActivityPoint>>(emptyList())
    private var cookieAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var warmAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var warmSinceElapsedMs by mutableStateOf<Map<String, Long>>(emptyMap())
    private var telemetryRefreshJob: kotlinx.coroutines.Job? = null
    private var lastTelemetryProbeElapsedMs: Long = 0L
    private var webViewRenderEpoch by mutableIntStateOf(0)
    private var sessionStartElapsedMs: Long = 0L

    private var installedVersion by mutableStateOf("4.0.8")
    private var availableUpdate by mutableStateOf<AppUpdateInfo?>(null)
    private var showUpdateDialog by mutableStateOf(false)
    private var isCheckingUpdate by mutableStateOf(false)
    private var updateStatusMessage by mutableStateOf<String?>(null)
    private var isDownloadingUpdate by mutableStateOf(false)
    private var downloadProgress by mutableIntStateOf(0)
    private var downloadError by mutableStateOf<String?>(null)
    private var downloadedApkFile by mutableStateOf<File?>(null)
    private var cardSoundEnabled by mutableStateOf(true)
    private var backgroundMonitorEnabled by mutableStateOf(true)
    // v4.0.2: notifikasi bilah status Ruang Kerja + persetujuan/pilihan.
    private var workspaceNotificationsEnabled by mutableStateOf(true)
    // v4.0.9: mode Notifikasi selalu aktif (layanan latar depan).
    private var notificationsAlwaysActive by mutableStateOf(true)
    private var isForeground = false
    private var openDecisionsSignal by mutableIntStateOf(0)
    // v4.0.6: akun yang baru dihangatkan ulang saat aplikasi dimulai;
    // sinyal pesan masuk diabaikan sampai waktu ini agar pesan lama yang
    // baru selesai dirender tidak terhitung sebagai pesan baru.
    private val rewarmSuppressUntilMs = mutableMapOf<String, Long>()

    // --- Halaman tim (alpha.10): Ruang Kerja + Tugas diaktifkan kembali
    // dari kode dorman (TeamStore/TeamScreens/WorkspaceApi, port alpha.6).
    private lateinit var teamStore: TeamStore
    private var workspaceConfig by mutableStateOf(WorkspaceRecord())
    // Tab asal saat akun dibuka (alpha.14): kembali dari WebView
    // mendarat di tab ini — dari Ruang Kerja kembali ke Ruang Kerja,
    // dari Beranda kembali ke Beranda, dst.
    private var accountOriginTab by mutableStateOf(HomeTab.ACCOUNTS)
    private var pendingCreateTask by mutableStateOf(false)
    // alpha.16: ketuk notifikasi unduhan (cadangan) membuka daftar Unduhan.
    private var openDownloadsSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableHighRefreshRate()
        configureSystemBars(isHome = true)

        accountRepository = AccountRepository(this)
        telemetryCollector = TelemetryCollector(this)
        // Halaman tim (alpha.10): muat konfigurasi Ruang Kerja; migrasi
        // preferensi lama sekali saja (alpha.6, lihat TeamStore).
        teamStore = TeamStore(this)
        teamStore.migrateLegacyAppPrefs()
        workspaceConfig = teamStore.workspace()
        backgroundWebViewHost = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean = false
        }.apply {
            isClickable = false
            isFocusable = false
        }
        accounts = accountRepository.loadAccounts()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        installedVersion = GitHubUpdateManager.getInstalledVersionName(this)
        val appPrefs = getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
        cardSoundEnabled = appPrefs.getBoolean("card_sound_enabled", true)
        backgroundMonitorEnabled = appPrefs.getBoolean("bg_monitor_enabled", true)
        workspaceNotificationsEnabled = WorkspaceNotifier.isEnabled(this)
        notificationsAlwaysActive = NotificationWatch.isAlwaysActive(this)
        // v4.0.9: fitur VPN dicabut; hapus konfigurasi VPN tersimpan
        // dan kanal notifikasinya dari versi sebelumnya.
        Vault.erase(this, "vpn_wireguard_config_v1")
        Vault.erase(this, "vpn_wireguard_profiles_v1")
        MuseNotificationHelper.deleteLegacyVpnChannel(this)
        CardSoundEffects.enabled = cardSoundEnabled
        MuseNotificationHelper.ensureChannels(this)
        requestNotificationPermissionIfNeeded()
        // v4.0.2: pemeriksaan notifikasi Ruang Kerja. WorkManager untuk
        // saat aplikasi tertutup (>= 15 menit), polling ringan di bawah
        // untuk selagi proses aplikasi hidup. Pemeriksaan pertama hanya
        // menginisialisasi watermark (tanpa notifikasi riwayat lama).
        if (workspaceNotificationsEnabled) {
            WorkspaceNotifier.schedule(this)
        } else {
            WorkspaceNotifier.cancel(this)
        }
        // v4.0.9: layanan pemantau agar notifikasi tetap tiba saat
        // aplikasi tertutup dan HP diam (default menyala).
        NotificationWatch.sync(this)
        lifecycleScope.launch {
            while (true) {
                if (workspaceNotificationsEnabled) {
                    val viewingWorkspace = isForeground &&
                        activeAccountId == null &&
                        selectedHomeTab == HomeTab.WORKSPACE
                    WorkspaceNotifier.viewingWorkspaceNow = viewingWorkspace
                    runCatching {
                        WorkspaceNotifier.check(
                            this@MainActivity,
                            viewingWorkspace = viewingWorkspace
                        )
                    }
                }
                // v4.1.0: estafet antar-agent diperiksa juga dari
                // polling aplikasi (selain layanan pemantau).
                runCatching { EstafetEngine.tick(this@MainActivity) }
                delay(10_000L)
            }
        }
        handleNotificationIntent(intent)
        checkForAppUpdate(manual = false)
        // v4.0.6: sesudah UI terpasang, hangatkan lagi akun terakhir
        // dipakai agar deteksi pesan baru (lencana + notifikasi) lanjut
        // jalan sesudah aplikasi dimulai ulang/diperbarui.
        lifecycleScope.launch {
            delay(1_500L)
            if (activeAccountId == null) rewarmRecentAccounts()
        }

        if (!webViewManager.isMultiProfileSupported) {
            Toast.makeText(
                this,
                "WebView perangkat tidak mendukung Multi-Profile terisolasi.",
                Toast.LENGTH_LONG
            ).show()
        }

        setContent {
            MuseVaultTheme {
                val activeAccount = accounts.firstOrNull { it.id == activeAccountId }

                LaunchedEffect(activeAccountId, selectedHomeTab) {
                    configureSystemBars(isHome = activeAccountId == null, homeTab = selectedHomeTab)
                    if (activeAccountId == null) {
                        val isTelemetryTab = selectedHomeTab == HomeTab.MONITOR || selectedHomeTab == HomeTab.SESSIONS
                        // alpha.18: cookie + aktivitas ikut disegarkan
                        // berkala; latensi jaringan di-probe ulang tiap
                        // 30 detik agar Monitor/Sesi tidak membeku pada
                        // angka pertama sejak halaman dibuka.
                        refreshTelemetry(
                            probeNetwork = shouldProbeTelemetry(
                                SystemClock.elapsedRealtime(),
                                lastTelemetryProbeElapsedMs
                            ),
                            checkCookies = true
                        )
                        if (isTelemetryTab) {
                            while (activeAccountId == null && (selectedHomeTab == HomeTab.MONITOR || selectedHomeTab == HomeTab.SESSIONS)) {
                                delay(5000L)
                                refreshTelemetry(
                                    probeNetwork = shouldProbeTelemetry(
                                        SystemClock.elapsedRealtime(),
                                        lastTelemetryProbeElapsedMs
                                    ),
                                    checkCookies = true
                                )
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

                    if (activeAccount == null) {
                    AccountSwitcherScreen(
                        accounts = accounts,
                        selectedHomeTab = selectedHomeTab,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        warmSinceElapsedMs = warmSinceElapsedMs,
                        cookieAccountIds = cookieAccountIds,
                        onHomeTabSelected = { selectedHomeTab = it },
                        onFilterSelected = { selectedFilter = it },
                        onRefreshTelemetry = { refreshTelemetry(probeNetwork = true, checkCookies = true) },
                        onOpenAccount = { target -> openAccount(target) },
                        onOpenWorkspaceAccount = { target ->
                            openAccount(target, originTab = HomeTab.WORKSPACE)
                        },
                        onAddAccountClick = { showAddSheet = true },
                        onRenameAccount = { target, newLabel -> renameAccount(target, newLabel) },
                        onPickAvatarPhoto = { target ->
                            pendingAvatarAccountId = target.id
                            avatarPickerLauncher.launch("image/*")
                        },
                        onUpdateAvatarStyle = { target, accentId, iconId, clearPhoto ->
                            if (clearPhoto) {
                                accountRepository.deleteAvatarImage(target.avatarPath)
                            }
                            updateAccountField(target.id) {
                                it.copy(
                                    accentId = accentId,
                                    avatarIconId = iconId,
                                    avatarPath = if (clearPhoto) null else it.avatarPath
                                )
                            }
                        },
                        onResetSession = { target -> resetAccountSession(target) },
                        onDeleteAccount = { target -> deleteAccount(target) },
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
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusMessage = updateStatusMessage,
                        isDownloadingUpdate = isDownloadingUpdate,
                        downloadProgress = downloadProgress,
                        downloadError = downloadError,
                        hasDownloadedApk = downloadedApkFile?.exists() == true,
                        cardSoundEnabled = cardSoundEnabled,
                        backgroundMonitorEnabled = backgroundMonitorEnabled,
                        onCheckUpdateClick = { checkForAppUpdate(manual = true) },
                        onOpenUpdateDialog = { showUpdateDialog = true },
                        onDismissUpdateDialog = {
                            if (!isDownloadingUpdate) showUpdateDialog = false
                        },
                        onStartUpdateDownload = { startOrInstallUpdate() },
                        onToggleCardSound = { enabled ->
                            cardSoundEnabled = enabled
                            CardSoundEffects.enabled = enabled
                            getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
                                .edit().putBoolean("card_sound_enabled", enabled).apply()
                        },
                        onToggleBackgroundMonitor = { enabled ->
                            backgroundMonitorEnabled = enabled
                            getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
                                .edit().putBoolean("bg_monitor_enabled", enabled).apply()
                            if (!enabled) {
                                webViewManager.pauseOtherWebViews(exceptId = activeAccountId)
                            } else {
                                webViewManager.resumeAllWarmWebViews()
                                rewarmRecentAccounts()
                            }
                        },
                        // Halaman tim (alpha.10).
                        teamStore = teamStore,
                        workspaceConfig = workspaceConfig,
                        onWorkspaceConfigChange = { next ->
                            workspaceConfig = next
                            teamStore.saveWorkspace(next)
                        },
                        onWorkspaceAccountsChange = { next ->
                            accounts = next
                            accountRepository.saveAccounts(next)
                        },
                        // Urutan kartu hasil drag-and-drop (alpha.17):
                        // daftar akun disusun ulang dan disimpan,
                        // urutan bertahan sesudah aplikasi ditutup.
                        onReorderAccounts = { next ->
                            accounts = next
                            accountRepository.saveAccounts(next)
                        },
                        pendingCreateTask = pendingCreateTask,
                        onPendingCreateConsumed = { pendingCreateTask = false },
                        openDownloadsSignal = openDownloadsSignal,
                        workspaceNotificationsEnabled = workspaceNotificationsEnabled,
                        onToggleWorkspaceNotifications = { enabled ->
                            workspaceNotificationsEnabled = enabled
                            WorkspaceNotifier.setEnabled(this@MainActivity, enabled)
                            NotificationWatch.sync(this@MainActivity)
                        },
                        notificationsAlwaysActive = notificationsAlwaysActive,
                        onToggleNotificationsAlwaysActive = { enabled ->
                            notificationsAlwaysActive = enabled
                            NotificationWatch.setAlwaysActive(
                                this@MainActivity, enabled
                            )
                        },
                        openDecisionsSignal = openDecisionsSignal
                    )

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
                } else {
                    WebViewWorkspaceScreen(
                        activeAccount = activeAccount,
                        allAccounts = accounts,
                        renderEpoch = webViewRenderEpoch,
                        webViewFactory = { _, account, onProgressChanged ->
                            createAccountWebView(account, onProgressChanged)
                        },
                        onBackToAccounts = { returnToHome() },
                        // Dari Ruang Kerja, back sistem/gesture langsung
                        // kembali ke Ruang Kerja (bukan menelusuri
                        // riwayat WebView dulu).
                        directBack = accountOriginTab == HomeTab.WORKSPACE,
                        backLabel = if (accountOriginTab == HomeTab.WORKSPACE) {
                            "Kembali ke Ruang Kerja"
                        } else {
                            "Kembali ke Home"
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
                }

                // alpha.16: izin mikrofon ditolak permanen — arahkan ke
                // Pengaturan aplikasi, tanpa meminta berulang-ulang.
                if (showMicSettingsDialog) {
                    AlertDialog(
                        onDismissRequest = { showMicSettingsDialog = false },
                        title = { Text("Izin mikrofon diperlukan") },
                        text = {
                            Text(
                                "Bicara suara di muse.ai membutuhkan izin mikrofon. " +
                                    "Izinnya saat ini ditolak, jadi aktifkan lewat " +
                                    "Pengaturan aplikasi > Izin > Mikrofon, lalu coba lagi."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                showMicSettingsDialog = false
                                runCatching {
                                    startActivity(
                                        Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                }
                            }) { Text("Buka Pengaturan") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showMicSettingsDialog = false }) {
                                Text("Nanti saja")
                            }
                        }
                    )
                }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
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
        isForeground = false
        WorkspaceNotifier.viewingWorkspaceNow = false
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        webViewManager.pauseAllWebViews()
        super.onPause()
    }

    private fun refreshTelemetry(probeNetwork: Boolean, checkCookies: Boolean = true) {
        // alpha.18: jangan tumpuk refresh telemetri. Loop 5 detik,
        // resume, dan tombol manual sebelumnya dapat berjalan bersamaan
        // dan saling menimpa hasil.
        if (telemetryRefreshJob?.isActive == true) return
        telemetryRefreshJob = lifecycleScope.launch {
            warmAccountIds = webViewManager.warmAccountIds
            warmSinceElapsedMs = webViewManager.warmSinceElapsedMs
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
                lastTelemetryProbeElapsedMs = SystemClock.elapsedRealtime()
                telemetry = telemetryCollector.probeMuseEndpoint(telemetry)
            }
            warmAccountIds = webViewManager.warmAccountIds
            warmSinceElapsedMs = webViewManager.warmSinceElapsedMs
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
    private fun configureSystemBars(isHome: Boolean, homeTab: HomeTab = HomeTab.ACCOUNTS) {
        if (isHome) {
            window.statusBarColor = 0xFFF4F6FA.toInt()
            window.navigationBarColor = 0xFFFFFFFF.toInt()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        } else {
            val obsidian = 0xFF0B0D0F.toInt()
            window.statusBarColor = obsidian
            window.navigationBarColor = obsidian
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    /**
     * Buat/ambil WebView akun beserta callback kejadiannya. Dipakai saat
     * akun dibuka dan saat re-warm otomatis sesudah aplikasi dimulai
     * (v4.0.6), supaya deteksi pesan masuk selalu terpasang.
     */
    private fun createAccountWebView(
        account: MuseAccount,
        onProgressChanged: (Int) -> Unit
    ): android.webkit.WebView {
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
                // v4.0.6: abaikan sinyal selama baseline re-warm
                // disiapkan agar pesan lama tidak terhitung baru.
                if (shouldCountIncomingMessage(
                        isForegroundAccount = isForegroundAccount,
                        nowMs = System.currentTimeMillis(),
                        suppressUntilMs = rewarmSuppressUntilMs[account.id] ?: 0L
                    )
                ) {
                    updateAccountField(account.id) { it.copy(unreadCount = it.unreadCount + 1) }
                    // v4.0.5: notifikasi HP umum
                    // "Pesan baru dari <NAMA>" —
                    // isi pesan akun TIDAK pernah
                    // ditampilkan (hanya Ruang
                    // Kerja yang menampilkan isi
                    // langsung). Ketuk membuka
                    // akun itu. Anti-banjir per
                    // akun; deteksi hanya untuk
                    // tab hangat selagi proses
                    // aplikasi hidup, bukan push.
                    val prefs = getSharedPreferences(
                        "muse_app_prefs", MODE_PRIVATE
                    )
                    val lastNotifiedMs = prefs.getLong(
                        "account_notify_ms_" + account.id, 0L
                    )
                    val nowMs = System.currentTimeMillis()
                    if (shouldNotifyAccountMessage(
                            monitorEnabled = backgroundMonitorEnabled,
                            isForegroundAccount = false,
                            lastNotifiedMs = lastNotifiedMs,
                            nowMs = nowMs
                        )
                    ) {
                        prefs.edit().putLong(
                            "account_notify_ms_" + account.id,
                            nowMs
                        ).apply()
                        val label = accounts.firstOrNull {
                            it.id == account.id
                        }?.label ?: account.label
                        MuseNotificationHelper
                            .showIncomingMessage(
                                this@MainActivity,
                                account.id,
                                label,
                                accountMessageNotificationText(label)
                            )
                    }
                }
            },
            onApprovalsUpdated = { count ->
                updateAccountField(account.id) { it.copy(pendingApprovalsCount = count) }
            },
            onScheduledTasksUpdated = { tasks ->
                updateAccountField(account.id) { it.copy(scheduledTasks = tasks) }
            }
        )
        return webViewManager.getOrCreateWebView(
            context = this@MainActivity,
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
            onShowFileChooser = ::launchFileChooser,
            onRequestMicrophonePermission = ::requestMicrophonePermission
        ).also {
            warmAccountIds = webViewManager.warmAccountIds
        }
    }

    /**
     * v4.0.6: hangatkan lagi akun yang terakhir dipakai (maksimal batas
     * tab hangat) di latar belakang sesudah aplikasi dimulai atau toggle
     * Pantau Pesan dinyalakan, supaya lencana + notifikasi pesan baru
     * lanjut jalan tanpa membuka akun satu per satu. Sinyal selama
     * jendela baseline diabaikan (lihat BadgeLogic).
     */
    private fun rewarmRecentAccounts() {
        val targets = selectRewarmAccounts(accounts, backgroundMonitorEnabled)
            .filter { it.id != activeAccountId && it.id !in webViewManager.warmAccountIds }
        if (targets.isEmpty()) return
        val suppressUntil = System.currentTimeMillis() + REWARM_BASELINE_SUPPRESS_MS
        targets.forEach { account ->
            rewarmSuppressUntilMs[account.id] = suppressUntil
            createAccountWebView(account) { }
            webViewManager.attachToBackgroundHost(account.id, backgroundWebViewHost)
        }
        warmAccountIds = webViewManager.warmAccountIds
        warmSinceElapsedMs = webViewManager.warmSinceElapsedMs
    }

    private fun returnToHome() {
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        // v4.0.6: lencana pesan TIDAK direset saat kembali ke Beranda;
        // hanya hilang saat akunnya benar-benar dibuka (openAccount).
        // Keep warm WebViews running while inside the app so incoming messages trigger in-app badges
        activeAccountId = null
        // Kembali langsung ke tab asal saat akun dibuka (alpha.14).
        selectedHomeTab = returnTabForOrigin(accountOriginTab)
        accountOriginTab = selectedHomeTab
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

    private fun openAccount(
        account: MuseAccount,
        originTab: HomeTab = selectedHomeTab
    ) {
        // Ingat tab asal (alpha.14). Ganti akun dari toolbar WebView
        // mempertahankan asal yang sama karena selectedHomeTab tidak
        // berubah selama WebView terbuka.
        accountOriginTab = returnTabForOrigin(originTab)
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
        // v4.0.5: akun dibuka = pesan terbaca; watermark notifikasi
        // direset agar pesan berikutnya memberi tahu lagi.
        getSharedPreferences("muse_app_prefs", MODE_PRIVATE)
            .edit().remove("account_notify_ms_" + account.id).apply()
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

    private fun renameAccount(account: MuseAccount, newLabel: String) {
        val updated = accounts.map { item ->
            if (item.id == account.id) item.copy(label = newLabel) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun resetAccountSession(account: MuseAccount) {
        if (activeAccountId == account.id) {
            flushActiveSessionDuration()
            activeAccountId = null
        }
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        // alpha.18: reset sesi juga membersihkan statistik/status
        // lama; sebelumnya openCount, durasi, VM, kedaluwarsa, dan
        // lencana tetap tampil seolah sesi lama masih hidup.
        val updated = accounts.map { item ->
            if (item.id == account.id) resetAccountSessionState(item) else item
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
        if (intent?.getBooleanExtra(MuseNotificationHelper.EXTRA_OPEN_DOWNLOADS, false) == true) {
            activeAccountId = null
            openDownloadsSignal++
            return
        }
        // v4.0.2: ketuk notifikasi Ruang Kerja membuka tab Ruang Kerja;
        // notifikasi keputusan sekalian membuka panel lonceng keputusan.
        if (intent?.getBooleanExtra(MuseNotificationHelper.EXTRA_OPEN_WORKSPACE, false) == true) {
            activeAccountId = null
            selectedHomeTab = HomeTab.WORKSPACE
            if (intent.getBooleanExtra(
                    MuseNotificationHelper.EXTRA_OPEN_DECISIONS, false
                )
            ) {
                openDecisionsSignal++
            }
            return
        }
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
        isCheckingUpdate = true
        if (manual) {
            updateStatusMessage = "Memeriksa rilis terbaru di GitHub..."
        }
        lifecycleScope.launch {
            when (val result = GitHubUpdateManager.checkForUpdate(
                installedVersion,
                GitHubUpdateManager.getInstalledVersionCode(this@MainActivity)
            )) {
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
