package id.rhtech.musemulti

import android.annotation.SuppressLint
import android.Manifest
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import android.util.Base64
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Message
import android.os.SystemClock
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import id.rhtech.musemulti.ui.MuseAccount
import id.rhtech.musemulti.ui.MuseUsageQuota
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject

// v4.1.1: buang penanda "; wv" dari user-agent WebView bawaan
// agar situs (mis. Spaces muse.ai) memperlakukannya seperti
// Chrome biasa. Sisa user-agent tidak diubah.
internal fun stripWebViewMarker(userAgent: String?): String =
    userAgent.orEmpty().replace("; wv", "")

// v4.1.1 (timpa): halaman ruang/artefak muse.ai tidak boleh
// diganggu injeksi pengamat kuota (pembungkus fetch yang
// meng-clone respons bisa menggagalkan muat ruang).
internal fun isSpaceLikeUrl(url: String?): Boolean {
    val path = url.orEmpty().substringBefore('?').substringBefore('#').lowercase()
    return listOf("/spaces/", "/space/", "/artifacts/", "/artifact/")
        .any { path.contains(it) }
}

internal fun shouldInjectUsageObserver(url: String?): Boolean =
    url?.contains("muse.ai", ignoreCase = true) == true && !isSpaceLikeUrl(url)

// URL halaman yang aman dibuka di browser luar (fallback ruang).
internal fun externalBrowserUrl(url: String?): String? {
    val clean = url?.trim().orEmpty()
    return clean.takeIf {
        (it.startsWith("https://") || it.startsWith("http://")) && it.length > 10
    }
}

class MuseWebViewManager {
    private val mainHandler = Handler(Looper.getMainLooper())
    // Permintaan mikrofon WebView yang sedang menunggu izin runtime
    // (alpha.16); hanya satu yang ditahan, permintaan baru menolak lama.
    private var pendingMicRequest: PermissionRequest? = null
    private val cachedWebViews = LinkedHashMap<String, WebView>(4, 0.75f, true)
    // v4.1.1: jendela popup (window.open/target=_blank, mis. Spaces
    // muse.ai) per akun: overlay + WebView popup-nya.
    private val popupOverlays = mutableMapOf<String, FrameLayout>()
    private val popupWebViews = mutableMapOf<String, WebView>()
    // alpha.18: waktu WebView mulai hangat di RAM (elapsedRealtime),
    // agar halaman Sesi menampilkan durasi RAM yang benar-benar
    // berjalan, bukan total durasi foreground lama yang membeku.
    private val warmSinceElapsedMsById = mutableMapOf<String, Long>()
    private val progressCallbacks = mutableMapOf<String, (Int) -> Unit>()
    private val usageCallbacks = mutableMapOf<String, (MuseUsageQuota, Boolean) -> Unit>()
    private val syncFailedCallbacks = mutableMapOf<String, () -> Unit>()
    private val rendererGoneCallbacks = mutableMapOf<String, () -> Unit>()
    private val identityCallbacks = mutableMapOf<String, (String) -> Unit>()
    private val sessionStatusCallbacks = mutableMapOf<String, (String?, String?, Boolean) -> Unit>()
    private val incomingMessageCallbacks = mutableMapOf<String, (String) -> Unit>()
    private val approvalsCallbacks = mutableMapOf<String, (Int) -> Unit>()
    private val scheduledTasksCallbacks = mutableMapOf<String, (List<String>) -> Unit>()

    fun setAccountEventCallbacks(
        accountId: String,
        onIdentityDetected: (String) -> Unit,
        onSessionStatus: (vmState: String?, vmName: String?, expired: Boolean) -> Unit,
        onIncomingMessage: (String) -> Unit,
        onApprovalsUpdated: (Int) -> Unit,
        onScheduledTasksUpdated: (List<String>) -> Unit
    ) {
        identityCallbacks[accountId] = onIdentityDetected
        sessionStatusCallbacks[accountId] = onSessionStatus
        incomingMessageCallbacks[accountId] = onIncomingMessage
        approvalsCallbacks[accountId] = onApprovalsUpdated
        scheduledTasksCallbacks[accountId] = onScheduledTasksUpdated
    }

    fun triggerWebAction(accountId: String, testId: String): Boolean {
        val webView = cachedWebViews[accountId] ?: return false
        val safeId = JSONObject.quote(testId)
        webView.post {
            webView.evaluateJavascript(
                "(function(){var el=document.querySelector('[data-testid='+$safeId+']');if(el){el.click();return true;}return false;})()",
                null
            )
        }
        return true
    }

    val isMultiProfileSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    val warmAccountIds: Set<String>
        get() = cachedWebViews.keys.toSet()

    val warmCount: Int
        get() = cachedWebViews.size

    val warmSinceElapsedMs: Map<String, Long>
        get() = warmSinceElapsedMsById.filterKeys { it in cachedWebViews }

    fun accountsWithCookies(accountIds: List<String>): Set<String> {
        if (!isMultiProfileSupported) return emptySet()
        val store = ProfileStore.getInstance()
        return buildSet {
            accountIds.forEach { id ->
                val hasCookie = runCatching {
                    store.getProfile(id)?.cookieManager?.hasCookies() == true
                }.getOrDefault(false)
                if (hasCookie) add(id)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        context: Context,
        account: MuseAccount,
        onProgressChanged: (Int) -> Unit,
        onUsageCaptured: (MuseUsageQuota, isManual: Boolean) -> Unit,
        onUsageSyncFailed: () -> Unit,
        onRendererGone: () -> Unit,
        onShowFileChooser: (
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: WebChromeClient.FileChooserParams
        ) -> Boolean,
        // alpha.16: Activity meminta izin RECORD_AUDIO runtime lalu
        // melaporkan hasilnya; WebView menunggu lewat PermissionRequest.
        onRequestMicrophonePermission: ((Boolean) -> Unit) -> Unit = { it(false) }
    ): WebView {
        progressCallbacks[account.id] = onProgressChanged
        usageCallbacks[account.id] = onUsageCaptured
        syncFailedCallbacks[account.id] = onUsageSyncFailed
        rendererGoneCallbacks[account.id] = onRendererGone

        cachedWebViews[account.id]?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            existing.post {
                existing.resumeTimers()
                existing.onResume()
                setAccountBackgroundState(account.id, inBackground = false)
                existing.requestLayout()
                existing.invalidate()
                if (existing.url.isNullOrBlank() || existing.url == "about:blank") {
                    existing.loadUrl(account.targetUrl)
                } else {
                    existing.evaluateJavascript("window.__museSyncUsageNow && window.__museSyncUsageNow(false)", null)
                }
            }
            return existing
        }

        evictOldestWarmIfNeeded(exceptId = account.id)

        if (isMultiProfileSupported) {
            ProfileStore.getInstance().getOrCreateProfile(account.id)
        }

        val webView = WebView(context).apply {
            // Assign isolated profile immediately before touching WebSettings or navigation
            configureIsolatedProfile(this, account.id)

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFF060A07.toInt())
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    val wv = v as? WebView ?: return
                    nudgeWebViewPaint(wv)
                }

                override fun onViewDetachedFromWindow(v: View) {
                    (v as? WebView)?.onPause()
                }
            })

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                // v4.1.1: Spaces muse.ai membuka jendela/iframe asal
                // lain lewat window.open; tanpa multi-window halaman
                // gagal dimuat ("Tidak bisa memuat ruang ini").
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                // Buang penanda "; wv" agar situs memperlakukan
                // WebView seperti Chrome biasa.
                userAgentString = stripWebViewMarker(userAgentString)
            }

            addJavascriptInterface(MuseUsageBridge(account.id), "MuseContainerBridge")
            addJavascriptInterface(DownloadBridge(context.applicationContext), "RhTechDownloads")

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "https" || scheme == "http") {
                        return false
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                    return true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null && url?.contains("muse.ai", ignoreCase = true) == true) {
                        if (shouldInjectUsageObserver(url)) view.evaluateJavascript(USAGE_OBSERVER_JS, null)
                        // Unduhan blob: tautan a[download] blob: dicegat
                        // dan ditulis via DownloadBridge (MediaStore).
                        view.evaluateJavascript(BLOB_HOOK, null)
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    destroyWebView(account.id, clearCache = false)
                    rendererGoneCallbacks[account.id]?.invoke()
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressCallbacks[account.id]?.invoke(newProgress)
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null || fileChooserParams == null) {
                        return false
                    }
                    return onShowFileChooser(filePathCallback, fileChooserParams)
                }

                // alpha.16: bicara suara di muse.ai meminta mikrofon
                // lewat getUserMedia. Hanya origin muse.ai + resource
                // audio yang dilayani; kamera dan origin lain ditolak.
                // Bila izin runtime belum ada, Activity memintanya dulu
                // ke pengguna, baru permintaan WebView diputuskan.
                override fun onPermissionRequest(request: PermissionRequest?) {
                    handleMicPermissionRequest(context, request, onRequestMicrophonePermission)
                }

                // v4.1.1: window.open/target=_blank (Spaces) dibuka
                // sebagai WebView popup di atas WebView akun ini.
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    if (view == null || resultMsg == null) return false
                    return openPopupWindow(
                        context, account, view,
                        onShowFileChooser, onRequestMicrophonePermission, resultMsg
                    )
                }

                override fun onCloseWindow(window: WebView?) {
                    closePopupWindow(account.id)
                }

                override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                    if (pendingMicRequest == request) pendingMicRequest = null
                    super.onPermissionRequestCanceled(request)
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                if (url.startsWith("blob:") && isMuseOrigin(this.url)) {
                    val name = URLUtil.guessFileName(url, contentDisposition, mimetype)
                    evaluateJavascript(blobFetchScript(url, name, mimetype), null)
                    return@setDownloadListener
                }
                enqueueDownload(
                    context = context,
                    profileId = account.id,
                    url = url,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimetype
                )
            }
        }

        cachedWebViews[account.id] = webView
        warmSinceElapsedMsById[account.id] = SystemClock.elapsedRealtime()
        return webView
    }


    // v4.1.1: izin mikrofon WebView (dipakai WebView utama + popup).
    private fun handleMicPermissionRequest(
        context: Context,
        request: PermissionRequest?,
        onRequestMicrophonePermission: ((Boolean) -> Unit) -> Unit
    ) {
        if (request == null) return
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        when (
            decideMicPermission(
                origin = request.origin?.toString(),
                resources = request.resources?.toList().orEmpty(),
                audioPermissionGranted = audioGranted
            )
        ) {
            MicPermissionDecision.GRANT ->
                request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
            MicPermissionDecision.DENY -> request.deny()
            MicPermissionDecision.REQUEST_RUNTIME_PERMISSION -> {
                pendingMicRequest?.deny()
                pendingMicRequest = request
                onRequestMicrophonePermission { granted ->
                    val pending = pendingMicRequest
                    pendingMicRequest = null
                    if (pending == null) return@onRequestMicrophonePermission
                    if (granted) {
                        pending.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                    } else {
                        pending.deny()
                    }
                }
            }
        }
    }

    // v4.1.1: buka jendela popup di atas WebView akun. Popup memakai
    // profil/cookie terisolasi akun yang sama, pengaturan dan bridge
    // yang sama, dengan bilah atas berisi tombol Tutup.
    @SuppressLint("SetJavaScriptEnabled")
    private fun openPopupWindow(
        context: Context,
        account: MuseAccount,
        parent: WebView,
        onShowFileChooser: (
            ValueCallback<Array<Uri>>,
            WebChromeClient.FileChooserParams
        ) -> Boolean,
        onRequestMicrophonePermission: ((Boolean) -> Unit) -> Unit,
        resultMsg: Message
    ): Boolean {
        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
        closePopupWindow(account.id)

        val popup = WebView(context).apply {
            configureIsolatedProfile(this, account.id)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setBackgroundColor(0xFF060A07.toInt())
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = stripWebViewMarker(userAgentString)
            }
            addJavascriptInterface(MuseUsageBridge(account.id), "MuseContainerBridge")
            addJavascriptInterface(DownloadBridge(context.applicationContext), "RhTechDownloads")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "https" || scheme == "http") return false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    return true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null && url?.contains("muse.ai", ignoreCase = true) == true) {
                        if (shouldInjectUsageObserver(url)) view.evaluateJavascript(USAGE_OBSERVER_JS, null)
                        view.evaluateJavascript(BLOB_HOOK, null)
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null || fileChooserParams == null) return false
                    return onShowFileChooser(filePathCallback, fileChooserParams)
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    handleMicPermissionRequest(context, request, onRequestMicrophonePermission)
                }

                override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                    if (pendingMicRequest == request) pendingMicRequest = null
                    super.onPermissionRequestCanceled(request)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    if (view == null || resultMsg == null) return false
                    // Popup bersarang menggantikan popup sekarang.
                    return openPopupWindow(
                        context, account, parent,
                        onShowFileChooser, onRequestMicrophonePermission, resultMsg
                    )
                }

                override fun onCloseWindow(window: WebView?) {
                    closePopupWindow(account.id)
                }
            }
            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                if (url.startsWith("blob:") && isMuseOrigin(this.url)) {
                    val name = URLUtil.guessFileName(url, contentDisposition, mimetype)
                    evaluateJavascript(blobFetchScript(url, name, mimetype), null)
                    return@setDownloadListener
                }
                enqueueDownload(
                    context = context,
                    profileId = account.id,
                    url = url,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimetype
                )
            }
        }

        val overlay = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFF060A07.toInt())
            val column = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val closeButton = Button(context).apply {
                text = "Tutup jendela"
                setOnClickListener { closePopupWindow(account.id) }
            }
            column.addView(closeButton)
            column.addView(popup)
            addView(column)
        }

        val host = parent.parent as? ViewGroup
        if (host == null) {
            popup.destroy()
            return false
        }
        host.addView(overlay)
        popupOverlays[account.id] = overlay
        popupWebViews[account.id] = popup
        transport.webView = popup
        resultMsg.sendToTarget()
        return true
    }

    private fun closePopupWindow(accountId: String) {
        val overlay = popupOverlays.remove(accountId)
        val popup = popupWebViews.remove(accountId)
        (overlay?.parent as? ViewGroup)?.removeView(overlay)
        if (popup != null) {
            runCatching {
                popup.stopLoading()
                popup.loadUrl("about:blank")
                (popup.parent as? ViewGroup)?.removeView(popup)
                popup.removeAllViews()
                popup.destroy()
            }
        }
    }

    private fun configureIsolatedProfile(webView: WebView, profileId: String) {
        // Cookie pihak ketiga (iframe ruang asal lain) harus diterima
        // di manajer profil DAN manajer global, sebelum muat pertama.
        if (isMultiProfileSupported) {
            val profile = ProfileStore.getInstance().getOrCreateProfile(profileId)
            WebViewCompat.setProfile(webView, profileId)
            profile.cookieManager.setAcceptCookie(true)
            profile.cookieManager.setAcceptThirdPartyCookies(webView, true)
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)
    }

    private fun enqueueDownload(
        context: Context,
        profileId: String,
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String
    ) {
        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            Toast.makeText(
                context,
                "Unduhan skema $scheme belum didukung langsung.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val cookie = if (isMultiProfileSupported) {
                runCatching { ProfileStore.getInstance().getProfile(profileId) }
                    .getOrNull()
                    ?.cookieManager
                    ?.getCookie(url)
            } else {
                CookieManager.getInstance().getCookie(url)
            }

            val request = DownloadManager.Request(uri).apply {
                setMimeType(mimeType)
                if (!cookie.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookie)
                }
                if (userAgent.isNotBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                setTitle(fileName)
                setDescription("Mengunduh dari Muse AI")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }

            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = manager.enqueue(request)
            // Catat ke daftar Unduhan dalam aplikasi (alpha.10); ukuran dan
            // status terkini dibaca lewat DownloadManager saat daftar dibuka.
            DownloadHistory.record(
                context,
                name = fileName,
                sizeBytes = 0L,
                mime = mimeType,
                uriString = null,
                downloadManagerId = downloadId
            )
            Toast.makeText(context, "Mengunduh $fileName", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Gagal memulai unduhan", Toast.LENGTH_SHORT).show()
        }
    }

    fun pauseOtherWebViews(exceptId: String? = null) {
        cachedWebViews.forEach { (id, webView) ->
            if (id != exceptId) {
                runCatching { webView.onPause() }
            }
        }
    }

    fun pauseAllWebViews() {
        pauseOtherWebViews(exceptId = null)
    }

    fun resumeActiveWebView(accountId: String) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            nudgeWebViewPaint(webView)
        }
    }

    fun resumeAllWarmWebViews() {
        cachedWebViews.values.forEach { webView ->
            runCatching {
                webView.resumeTimers()
                webView.onResume()
            }
        }
    }

    fun attachToBackgroundHost(accountId: String, host: ViewGroup) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            val currentParent = webView.parent as? ViewGroup
            if (currentParent !== host) {
                currentParent?.removeView(webView)
                host.addView(
                    webView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
            webView.resumeTimers()
            webView.onResume()
            setAccountBackgroundState(accountId, inBackground = true)
        }
    }

    fun setAccountBackgroundState(accountId: String, inBackground: Boolean) {
        val webView = cachedWebViews[accountId] ?: return
        runCatching {
            webView.evaluateJavascript(
                "window.__museSetBackground && window.__museSetBackground($inBackground);",
                null
            )
        }
    }

    fun syncAccountUsageById(accountId: String): Boolean {
        val webView = cachedWebViews[accountId] ?: return false
        scanUsageNow(webView)
        return true
    }

    private fun nudgeWebViewPaint(webView: WebView) {
        webView.resumeTimers()
        webView.onResume()
        webView.post {
            webView.requestLayout()
            webView.invalidate()
            webView.evaluateJavascript(
                "(function(){try{requestAnimationFrame(function(){if(document.documentElement){document.documentElement.style.opacity='0.999';requestAnimationFrame(function(){document.documentElement.style.opacity='';});}});}catch(e){}})()",
                null
            )
        }
    }

    private fun evictOldestWarmIfNeeded(exceptId: String) {
        while (cachedWebViews.size >= MAX_WARM_WEBVIEWS) {
            val victim = cachedWebViews.keys.firstOrNull { it != exceptId } ?: break
            destroyWebView(victim, clearCache = false)
        }
    }

    fun flushAllCookies() {
        if (isMultiProfileSupported) {
            val store = ProfileStore.getInstance()
            cachedWebViews.keys.forEach { id ->
                runCatching { store.getProfile(id)?.cookieManager?.flush() }
            }
        } else {
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun destroyWebView(profileId: String, clearCache: Boolean = true) {
        closePopupWindow(profileId)
        progressCallbacks.remove(profileId)
        usageCallbacks.remove(profileId)
        syncFailedCallbacks.remove(profileId)
        rendererGoneCallbacks.remove(profileId)
        warmSinceElapsedMsById.remove(profileId)
        val webView = cachedWebViews.remove(profileId) ?: return
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.clearHistory()
        if (clearCache) {
            webView.clearCache(true)
        }
        webView.removeAllViews()
        webView.destroy()
    }

    fun resetOrDeleteProfile(profileId: String) {
        destroyWebView(profileId, clearCache = true)

        if (isMultiProfileSupported) {
            val profileStore = ProfileStore.getInstance()
            val profile = runCatching { profileStore.getProfile(profileId) }.getOrNull()
            if (profile != null) {
                profile.cookieManager.removeAllCookies(null)
                profile.cookieManager.flush()
                profile.webStorage.deleteAllData()
                runCatching { profileStore.deleteProfile(profileId) }
            }
        } else {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun destroyAll() {
        val keys = cachedWebViews.keys.toList()
        keys.forEach { destroyWebView(it, clearCache = false) }
    }

    fun scanUsageNow(webView: WebView) {
        webView.evaluateJavascript(USAGE_OBSERVER_JS) {
            webView.evaluateJavascript("window.__museSyncUsageNow && window.__museSyncUsageNow(true)", null)
        }
    }

    private inner class MuseUsageBridge(
        private val accountId: String
    ) {
        @JavascriptInterface
        fun onUsageParsed(jsonPayload: String, isManual: Boolean) {
            val parsed = runCatching {
                val obj = JSONObject(jsonPayload)
                MuseUsageQuota(
                    planName = obj.optString("planName", "").trim(),
                    weeklyUsedPercent = if (obj.has("weeklyUsedPercent") && !obj.isNull("weeklyUsedPercent")) {
                        obj.optInt("weeklyUsedPercent").coerceIn(0, 100)
                    } else {
                        null
                    },
                    weeklyResetText = obj.optString("weeklyResetText", "").trim(),
                    additionalUsedPercent = if (obj.has("additionalUsedPercent") && !obj.isNull("additionalUsedPercent")) {
                        obj.optInt("additionalUsedPercent").coerceIn(0, 100)
                    } else {
                        null
                    },
                    additionalLeftText = obj.optString("additionalLeftText", "").trim(),
                    additionalPermanent = obj.optBoolean("additionalPermanent", false),
                    syncedAtEpochMs = System.currentTimeMillis()
                )
            }.getOrNull() ?: return

            if (parsed.weeklyUsedPercent == null && parsed.additionalUsedPercent == null) return

            mainHandler.post {
                usageCallbacks[accountId]?.invoke(parsed, isManual)
            }
        }

        @JavascriptInterface
        fun onSyncFailed() {
            mainHandler.post {
                syncFailedCallbacks[accountId]?.invoke()
            }
        }

        @JavascriptInterface
        fun onIdentityDetected(name: String) {
            val clean = name.trim()
            if (clean.isEmpty()) return
            postToWebView { identityCallbacks[accountId]?.invoke(clean) }
        }

        @JavascriptInterface
        fun onSessionStatus(vmState: String?, vmName: String?, expired: Boolean) {
            val cleanState = vmState?.trim()?.takeIf { it.isNotEmpty() }
            val cleanName = vmName?.trim()?.takeIf { it.isNotEmpty() }
            postToWebView { sessionStatusCallbacks[accountId]?.invoke(cleanState, cleanName, expired) }
        }

        @JavascriptInterface
        fun onIncomingMessage(preview: String) {
            val clean = preview.trim()
            postToWebView { incomingMessageCallbacks[accountId]?.invoke(clean) }
        }

        @JavascriptInterface
        fun onApprovalsUpdated(count: Int) {
            postToWebView { approvalsCallbacks[accountId]?.invoke(count.coerceAtLeast(0)) }
        }

        @JavascriptInterface
        fun onScheduledTasksUpdated(tasksJson: String) {
            val list = runCatching {
                val arr = org.json.JSONArray(tasksJson)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.getOrDefault(emptyList())
            postToWebView { scheduledTasksCallbacks[accountId]?.invoke(list) }
        }

        private fun postToWebView(block: () -> Unit) {
            mainHandler.post(block)
        }
    }

    companion object {
        private const val MAX_WARM_WEBVIEWS = 3
        private val USAGE_OBSERVER_JS = """
            (function() {
              if (!location.hostname || location.hostname.indexOf('muse.ai') === -1) return;

              var FALLBACK_SUB_ACTION_ID = '406cd44441421b58cea8309747129141947de9f499';

              function parseSubscriptionObject(sub) {
                if (!sub || typeof sub !== 'object') return null;
                var usage = sub.usage || {};
                var weeklyPct = typeof usage.percentUsed === 'number' ? Math.round(usage.percentUsed) : null;
                if (weeklyPct === null && typeof sub.usageRowValueLabel === 'string') {
                  var wm = sub.usageRowValueLabel.match(/(\d{1,3})\s*%/);
                  if (wm) weeklyPct = parseInt(wm[1], 10);
                }

                var resetText = '';
                if (typeof sub.statusSubtitle === 'string' && sub.statusSubtitle.trim()) {
                  resetText = sub.statusSubtitle
                    .replace(/^weekly\s+limit\s+resets?(?:\s+on)?\s+/i, '')
                    .replace(/^resets?(?:\s+on)?\s+/i, '')
                    .trim();
                } else if (typeof usage.resetsAt === 'number' && usage.resetsAt > 0) {
                  try {
                    var d = new Date(usage.resetsAt * 1000);
                    resetText = d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
                  } catch (e) {}
                }

                var planName = '';
                if (typeof sub.usageRowLabel === 'string' && sub.usageRowLabel.trim()) {
                  planName = sub.usageRowLabel.trim();
                } else if (sub.tier && typeof sub.tier.name === 'string') {
                  planName = sub.tier.name.trim();
                }

                var addPct = null;
                var addLeft = '';
                if (typeof sub.topupRowValueLabel === 'string' && sub.topupRowValueLabel.trim()) {
                  var am = sub.topupRowValueLabel.match(/(\d{1,3})\s*%\s*used(?:\s*\(([^)]+)\))?/i);
                  if (am) {
                    addPct = parseInt(am[1], 10);
                    if (am[2]) addLeft = am[2].trim();
                  } else {
                    addLeft = sub.topupRowValueLabel.trim();
                  }
                }
                if (addPct === null && typeof sub.topupTotal === 'number' && sub.topupTotal > 0 && typeof sub.topupBalance === 'number') {
                  addPct = Math.max(0, Math.min(100, Math.round((1 - (sub.topupBalance / sub.topupTotal)) * 100)));
                }
                var addPermanent = !!(
                  (typeof sub.topupTotal === 'number' && sub.topupTotal > 0) ||
                  (typeof sub.topupBalance === 'number' && sub.topupBalance > 0) ||
                  (typeof sub.topupRowLabel === 'string' && sub.topupRowLabel.trim())
                );

                if (weeklyPct === null && addPct === null) return null;
                return {
                  planName: planName,
                  weeklyUsedPercent: weeklyPct,
                  weeklyResetText: resetText,
                  additionalUsedPercent: addPct,
                  additionalLeftText: addLeft,
                  additionalPermanent: addPermanent
                };
              }

              function parseRscText(text) {
                if (!text || text.indexOf('"subscription"') === -1) return null;
                var lines = text.split(/\r?\n/);
                for (var i = 0; i < lines.length; i++) {
                  var line = lines[i].trim();
                  var colonIdx = line.indexOf(':');
                  var jsonPart = colonIdx > 0 && colonIdx <= 4 ? line.slice(colonIdx + 1) : line;
                  if (jsonPart.charAt(0) !== '{') continue;
                  try {
                    var parsed = JSON.parse(jsonPart);
                    if (parsed && parsed.subscription) {
                      return parseSubscriptionObject(parsed.subscription);
                    }
                  } catch (e) {}
                }
                return null;
              }

              function extractDomUsage() {
                var body = document.body;
                if (!body) return null;
                var rawText = body.innerText || '';
                if (!rawText || (rawText.indexOf('% used') === -1 && rawText.indexOf('Weekly limit') === -1)) {
                  return null;
                }

                var lines = rawText.split(/\r?\n/).map(function(s) { return s.trim(); }).filter(Boolean);
                var usageIdx = -1;
                for (var i = 0; i < lines.length; i++) {
                  if (/^usage$/i.test(lines[i])) {
                    usageIdx = i;
                    break;
                  }
                }

                var slice = usageIdx >= 0 ? lines.slice(usageIdx + 1, usageIdx + 24) : lines;
                var endIdx = slice.length;
                for (var j = 0; j < slice.length; j++) {
                  if (/^(language|appearance|meta account|redeem invite code)$/i.test(slice[j])) {
                    endIdx = j;
                    break;
                  }
                }
                var block = slice.slice(0, endIdx);
                var addIdx = -1;
                for (var k = 0; k < block.length; k++) {
                  if (/additional\s+tokens/i.test(block[k])) {
                    addIdx = k;
                    break;
                  }
                }

                var weeklyLines = addIdx >= 0 ? block.slice(0, addIdx) : block;
                var addLines = addIdx >= 0 ? block.slice(addIdx) : [];

                var weeklyText = weeklyLines.join('\n');
                var addText = addLines.join('\n');

                var weeklyPctMatch = weeklyText.match(/(\d{1,3})\s*%\s*used/i);
                var weeklyResetMatch = weeklyText.match(/weekly\s+limit\s+resets?(?:\s+on)?\s+([^\n]+)/i);
                var planName = '';
                for (var p = 0; p < weeklyLines.length; p++) {
                  var line = weeklyLines[p];
                  if (/%|\bweekly\b|\bupgrade\b|\bnever expires\b/i.test(line)) continue;
                  if (line.length >= 2 && line.length <= 36) {
                    planName = line;
                    break;
                  }
                }

                var addPctMatch = addText.match(/(\d{1,3})\s*%\s*used(?:\s*\(([^)]+)\))?/i);
                var addLeftMatch = addText.match(/\(([^)]*(?:left|tokens)[^)]*)\)/i);
                var addPermanent = /never\s+expires/i.test(addText);

                var weeklyPct = weeklyPctMatch ? parseInt(weeklyPctMatch[1], 10) : null;
                var addPct = addPctMatch ? parseInt(addPctMatch[1], 10) : null;
                if (weeklyPct === null && addPct === null) return null;

                return {
                  planName: planName,
                  weeklyUsedPercent: weeklyPct,
                  weeklyResetText: weeklyResetMatch ? weeklyResetMatch[1].trim() : '',
                  additionalUsedPercent: addPct,
                  additionalLeftText: addPctMatch && addPctMatch[2]
                    ? addPctMatch[2].trim()
                    : (addLeftMatch ? addLeftMatch[1].trim() : ''),
                  additionalPermanent: addPermanent
                };
              }

              function emitQuota(parsed, isManual) {
                if (!parsed) return false;
                var key = JSON.stringify(parsed);
                if (isManual || window.__museLastUsagePayload !== key) {
                  window.__museLastUsagePayload = key;
                  if (window.MuseContainerBridge && window.MuseContainerBridge.onUsageParsed) {
                    window.MuseContainerBridge.onUsageParsed(key, !!isManual);
                  }
                }
                return true;
              }

              async function resolveSubscriptionActionId() {
                if (window.__museSubActionId) return window.__museSubActionId;
                try {
                  var scripts = document.querySelectorAll('script[src*="/_next/static/"]');
                  for (var i = 0; i < scripts.length; i++) {
                    var src = scripts[i].src;
                    if (!src) continue;
                    try {
                      var res = await window.__museRawFetch(src, { cache: 'force-cache' });
                      var txt = await res.text();
                      var m = txt.match(/["']([0-9a-f]{40,42})["'][^;\n]{0,120}"fetchSubscriptionAction"/);
                      if (m && m[1]) {
                        window.__museSubActionId = m[1];
                        return m[1];
                      }
                    } catch (e) {}
                  }
                } catch (e) {}
                return FALLBACK_SUB_ACTION_ID;
              }

              async function fetchQuotaDirect(isManual) {
                if (window.__museQuotaFetching) return false;
                window.__museQuotaFetching = true;
                try {
                  var actionId = await resolveSubscriptionActionId();
                  var endpoints = [location.pathname || '/', '/'];
                  for (var ei = 0; ei < endpoints.length; ei++) {
                    var res = await window.__museRawFetch(endpoints[ei], {
                      method: 'POST',
                      credentials: 'include',
                      headers: {
                        'Accept': 'text/x-component',
                        'Content-Type': 'text/plain;charset=UTF-8',
                        'Next-Action': actionId
                      },
                      body: JSON.stringify([{ includeAgreement: false }])
                    });
                    if (res && res.ok) {
                      var txt = await res.text();
                      var parsed = parseRscText(txt);
                      if (parsed) {
                        return emitQuota(parsed, isManual);
                      }
                    }
                  }
                } catch (e) {
                } finally {
                  window.__museQuotaFetching = false;
                }
                return false;
              }

              window.__museSyncUsageNow = async function(isManual) {
                var ok = await fetchQuotaDirect(isManual);
                if (!ok) {
                  var domParsed = extractDomUsage();
                  ok = emitQuota(domParsed, isManual);
                }
                if (!ok && isManual && window.MuseContainerBridge && window.MuseContainerBridge.onSyncFailed) {
                  window.MuseContainerBridge.onSyncFailed();
                }
                return ok;
              };

              if (!window.__museRawFetch) {
                window.__museRawFetch = window.fetch.bind(window);
                window.fetch = async function() {
                  var args = arguments;
                  var url = typeof args[0] === 'string' ? args[0] : (args[0] && args[0].url) || '';
                  var res = await window.__museRawFetch.apply(window, args);
                  try {
                    if (url && url.indexOf('/api/session') !== -1) {
                      var sClone = res.clone();
                      sClone.json().then(function(sData) {
                        if (window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus(
                            sData && (sData.vm_state || sData.status) ? String(sData.vm_state || sData.status) : '',
                            sData && sData.vm_name ? String(sData.vm_name) : '',
                            res.status === 401
                          );
                        }
                      }).catch(function() {
                        if (res.status === 401 && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus('', '', true);
                        }
                      });
                    } else if (res.status === 401 && url && url.indexOf('muse.ai') !== -1) {
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                        window.MuseContainerBridge.onSessionStatus('', '', true);
                      }
                    }
                    if (url === '/' || url === location.origin + '/') {
                      var clone = res.clone();
                      clone.text().then(function(txt) {
                        var subParsed = parseRscText(txt);
                        if (subParsed) {
                          emitQuota(subParsed, false);
                        } else if (/\/api\/hatch\/.*(chat|message|run|agent|stream)/i.test(url)) {
                          if (window.__musePostChatTimer) clearTimeout(window.__musePostChatTimer);
                          window.__musePostChatTimer = setTimeout(function() {
                            window.__museSyncUsageNow(false);
                          }, 2200);
                        }
                      }).catch(function() {});
                    }
                  } catch (e) {}
                  return res;
                };
              }

              if (!window.__museUsageObserverInstalled) {
                window.__museUsageObserverInstalled = true;
                var timer = null;
                var observer = new MutationObserver(function() {
                  if (timer) clearTimeout(timer);
                  timer = setTimeout(function() {
                    var domParsed = extractDomUsage();
                    if (domParsed) emitQuota(domParsed, false);
                  }, 500);
                });
                if (document.body) {
                  observer.observe(document.body, { childList: true, subtree: true, characterData: true });
                }
              }

              if (!window.__museExtendedObserversInstalled) {
                window.__museExtendedObserversInstalled = true;
                window.__musePageSettled = false;
                window.__museInBackground = false;
                window.__museBgBaselineText = '';
                window.__museBgLastEmittedText = '';
                window.__museBgPollTimer = null;
                window.__museLastAssistantCount = 0;
                window.__museLastAssistantText = '';
                window.__musePendingPreview = '';
                window.__museReplyDebounce = null;
                window.__museLastIdentity = '';
                window.__museLastApprovals = -1;
                window.__museLastTasksJson = '';

                function queryAssistantNodes() {
                  var primary = document.querySelectorAll('[aria-label*="Assistant message" i], [data-testid*="assistant-message" i], [data-message-author-role="assistant"], [data-role="assistant"]');
                  if (primary && primary.length > 0) return primary;
                  return document.querySelectorAll('main [class*="prose"], main article');
                }

                function extractCleanText(el) {
                  if (!el) return '';
                  return String(el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
                }

                function getReadableBodyText() {
                  try {
                    var root = document.querySelector('main') || document.body;
                    if (!root) return '';
                    var raw = String(root.innerText || '').replace(/\b\d{1,2}:\d{2}(?::\d{2})?\b/g, '').replace(/\s+/g, ' ').trim();
                    return raw;
                  } catch (e) {
                    return '';
                  }
                }

                function checkBackgroundBodyDelta() {
                  try {
                    if (!window.__museInBackground || !window.__museBgReady) return;
                    var nowText = getReadableBodyText();
                    if (!nowText) return;
                    if (!window.__museBgBaselineText) {
                      window.__museBgBaselineText = nowText;
                      return;
                    }
                    // Only trigger when genuinely new reply text is added (length grows by >= 12 chars)
                    var grew = nowText.length - window.__museBgBaselineText.length >= 12;
                    var tailNow = nowText.slice(-140);
                    if (grew && tailNow !== window.__museBgLastEmittedText) {
                      window.__museBgBaselineText = nowText;
                      window.__museBgLastEmittedText = tailNow;
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                        window.MuseContainerBridge.onIncomingMessage(tailNow);
                      }
                    }
                  } catch (e) {}
                }

                window.__museSetBackground = function(inBg) {
                  window.__museInBackground = !!inBg;
                  window.__museBgReady = false;
                  if (window.__museBgPollTimer) {
                    clearInterval(window.__museBgPollTimer);
                    window.__museBgPollTimer = null;
                  }
                  if (window.__museBgArmTimer) {
                    clearTimeout(window.__museBgArmTimer);
                    window.__museBgArmTimer = null;
                  }
                  if (window.__museReplyDebounce) {
                    clearTimeout(window.__museReplyDebounce);
                    window.__museReplyDebounce = null;
                  }
                  if (window.__museInBackground) {
                    // Snapshot baseline immediately and arm after 800ms settle to ignore leaving transitions
                    window.__museBgBaselineText = getReadableBodyText();
                    window.__museBgLastEmittedText = window.__museBgBaselineText.slice(-140);
                    window.__museBgArmTimer = setTimeout(function() {
                      if (!window.__museInBackground) return;
                      window.__museBgReady = true;
                      window.__museBgPollTimer = setInterval(checkBackgroundBodyDelta, 1500);
                    }, 800);
                  } else {
                    window.__museBgBaselineText = '';
                    window.__museBgLastEmittedText = '';
                    var msgs = queryAssistantNodes();
                    window.__museLastAssistantCount = msgs.length;
                    window.__museLastAssistantText = msgs.length > 0 ? extractCleanText(msgs[msgs.length - 1]) : '';
                  }
                };

                function probeSessionOnce() {
                  try {
                    if (window.__museSessionProbed) return;
                    window.__museSessionProbed = true;
                    window.__museRawFetch('/api/session', { credentials: 'include' }).then(function(r) {
                      if (!r.ok) {
                        if (r.status === 401 && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                          window.MuseContainerBridge.onSessionStatus('', '', true);
                        }
                        return null;
                      }
                      return r.json();
                    }).then(function(sData) {
                      if (sData && window.MuseContainerBridge && window.MuseContainerBridge.onSessionStatus) {
                        var st = sData.vm_state || sData.status || (sData.vm && sData.vm.state) || '';
                        var nm = sData.vm_name || (sData.vm && sData.vm.name) || '';
                        if (st || nm) {
                          window.MuseContainerBridge.onSessionStatus(String(st), String(nm), false);
                        }
                      }
                    }).catch(function() {});
                  } catch (e) {}
                }

                function detectIdentity() {
                  try {
                    var t = document.title || '';
                    var m = t.match(/Chat\s*[—\-]\s*(.+)$/i);
                    var name = m && m[1] ? m[1].trim() : '';
                    if (!name) {
                      var idEl = document.querySelector('[data-testid="hatch-status-panel-sliding-surface"] [data-testid*="identity"], header [data-testid*="user"]');
                      if (idEl && idEl.textContent) name = idEl.textContent.trim().split('\n')[0].trim();
                    }
                    if (name && name !== window.__museLastIdentity && window.MuseContainerBridge && window.MuseContainerBridge.onIdentityDetected) {
                      window.__museLastIdentity = name;
                      window.MuseContainerBridge.onIdentityDetected(name);
                    }
                  } catch (e) {}
                }

                function detectPanelState() {
                  try {
                    var panel = document.querySelector('[data-testid="hatch-status-panel-sliding-surface"]');
                    if (!panel) return;
                    var text = panel.innerText || '';
                    var apprMatch = text.match(/Approvals?\s*\(?(\d+)\)?/i);
                    var apprCount = apprMatch ? parseInt(apprMatch[1], 10) : 0;
                    if (apprCount !== window.__museLastApprovals && window.MuseContainerBridge && window.MuseContainerBridge.onApprovalsUpdated) {
                      window.__museLastApprovals = apprCount;
                      window.MuseContainerBridge.onApprovalsUpdated(apprCount);
                    }
                    var tasks = [];
                    var headings = panel.querySelectorAll('h3');
                    for (var i = 0; i < headings.length; i++) {
                      var ht = (headings[i].textContent || '').trim();
                      if (/scheduled tasks?/i.test(ht)) {
                        tasks.push(ht);
                        var nextEl = headings[i].nextElementSibling;
                        if (nextEl) {
                          var items = nextEl.querySelectorAll('li, [role="listitem"], p');
                          for (var j = 0; j < items.length && tasks.length < 6; j++) {
                            var it = (items[j].textContent || '').trim();
                            if (it) tasks.push(it);
                          }
                        }
                      }
                    }
                    var tJson = JSON.stringify(tasks);
                    if (tJson !== window.__museLastTasksJson && window.MuseContainerBridge && window.MuseContainerBridge.onScheduledTasksUpdated) {
                      window.__museLastTasksJson = tJson;
                      window.MuseContainerBridge.onScheduledTasksUpdated(tJson);
                    }
                  } catch (e) {}
                }

                function detectIncomingAssistant() {
                  try {
                    if (!window.__museInBackground) return;
                    var msgs = queryAssistantNodes();
                    var count = msgs.length;
                    var last = count > 0 ? msgs[count - 1] : null;
                    var lastText = extractCleanText(last);

                    if (!window.__musePageSettled) {
                      window.__museLastAssistantCount = count;
                      window.__museLastAssistantText = lastText;
                      return;
                    }

                    var countIncreased = count > window.__museLastAssistantCount;
                    var textChangedSignificantly = count > 0 &&
                      lastText.length >= 6 &&
                      lastText !== window.__museLastAssistantText &&
                      (lastText.length - window.__museLastAssistantText.length >= 6 || countIncreased);

                    if (countIncreased || textChangedSignificantly) {
                      window.__museLastAssistantCount = count;
                      window.__musePendingPreview = lastText.slice(0, 140) || 'Pesan baru dari Muse';
                      if (window.__museReplyDebounce) clearTimeout(window.__museReplyDebounce);
                      window.__museReplyDebounce = setTimeout(function() {
                        var latestMsgs = queryAssistantNodes();
                        var latestEl = latestMsgs.length > 0 ? latestMsgs[latestMsgs.length - 1] : null;
                        var finalText = extractCleanText(latestEl) || window.__musePendingPreview;
                        if (finalText && finalText !== window.__museLastAssistantText) {
                          window.__museLastAssistantText = finalText;
                          if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                            window.MuseContainerBridge.onIncomingMessage(finalText.slice(0, 140));
                          }
                        }
                      }, 1400);
                    }
                  } catch (e) {}
                }

                if (window.Notification && !window.__museNotifHooked) {
                  window.__museNotifHooked = true;
                  var OrigNotif = window.Notification;
                  window.Notification = function(title, opts) {
                    try {
                      var body = (opts && opts.body) ? String(opts.body) : String(title || '');
                      if (window.MuseContainerBridge && window.MuseContainerBridge.onIncomingMessage) {
                        window.MuseContainerBridge.onIncomingMessage(body.slice(0, 140));
                      }
                    } catch (e) {}
                    return new OrigNotif(title, opts);
                  };
                  window.Notification.permission = OrigNotif.permission;
                  window.Notification.requestPermission = OrigNotif.requestPermission ? OrigNotif.requestPermission.bind(OrigNotif) : undefined;
                }

                setTimeout(function() {
                  window.__musePageSettled = true;
                  detectIdentity();
                  detectPanelState();
                  probeSessionOnce();
                  var msgs = queryAssistantNodes();
                  window.__museLastAssistantCount = msgs.length;
                  window.__museLastAssistantText = msgs.length > 0 ? extractCleanText(msgs[msgs.length - 1]) : '';
                }, 2500);

                var extTimer = null;
                var extObserver = new MutationObserver(function() {
                  if (extTimer) clearTimeout(extTimer);
                  extTimer = setTimeout(function() {
                    detectIdentity();
                    detectPanelState();
                    detectIncomingAssistant();
                    checkBackgroundBodyDelta();
                  }, 600);
                });
                if (document.body) {
                  extObserver.observe(document.body, { childList: true, subtree: true, characterData: true });
                }
              }

              // Auto-sync once shortly after page load without needing to open General
              if (!window.__museInitialSyncScheduled) {
                window.__museInitialSyncScheduled = true;
                setTimeout(function() {
                  window.__museSyncUsageNow(false);
                }, 1400);
              }
            })();
        """.trimIndent()
    }
    private fun isMuseOrigin(url: String?): Boolean {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return false
        return host == "muse.ai" || host.endsWith(".muse.ai")
    }
}

/** Satu berkas yang sudah diunduh dari muse.ai — dicatat agar tampil
 *  di daftar "Unduhan" dalam aplikasi (alpha.10). URI MediaStore untuk
 *  unduhan blob; ID DownloadManager untuk unduhan https biasa. */
data class DownloadRecord(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val mime: String,
    val finishedAtEpochMs: Long,
    val uriString: String?,
    val downloadManagerId: Long?
) {
    fun toJson(): JSONObject {
        val root = JSONObject()
            .put("id", id)
            .put("name", name)
            .put("sizeBytes", sizeBytes)
            .put("mime", mime)
            .put("finishedAtEpochMs", finishedAtEpochMs)
            .put("downloadManagerId", downloadManagerId ?: -1L)
        if (uriString != null) root.put("uriString", uriString)
        return root
    }

    companion object {
        fun fromJson(raw: JSONObject): DownloadRecord? = runCatching {
            val id = raw.optString("id").trim()
            val name = raw.optString("name").trim()
            if (id.isBlank() || name.isBlank()) return@runCatching null
            DownloadRecord(
                id = id,
                name = name,
                sizeBytes = raw.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                mime = raw.optString("mime", ""),
                finishedAtEpochMs = raw.optLong("finishedAtEpochMs", 0L),
                uriString = raw.optString("uriString", "").takeIf { it.isNotBlank() },
                downloadManagerId = raw.optLong("downloadManagerId", -1L)
                    .takeIf { it >= 0L }
            )
        }.getOrNull()
    }
}

/** Info unduhan DownloadManager saat ditanyakan (ukuran/status bisa
 *  berubah selama mengunduh; null bila ID tidak ditemukan). */
data class DmDownloadInfo(
    val totalBytes: Long?,
    val status: Int?,
    val mime: String?
)

/** Riwayat unduhan aplikasi — SharedPreferences "rhtech_downloads"
 *  (maks. 50 entri terbaru). Hanya mencatat metadata (nama, ukuran,
 *  waktu, URI/ID unduhan); berkasnya sendiri tetap di folder Unduhan
 *  perangkat. Menghapus dari daftar TIDAK menghapus berkasnya. */
object DownloadHistory {
    private const val PREFS = "rhtech_downloads"
    private const val KEY = "records_json"
    private const val MAX_RECORDS = 50

    fun record(
        context: Context,
        name: String,
        sizeBytes: Long,
        mime: String,
        uriString: String?,
        downloadManagerId: Long?
    ) {
        val app = context.applicationContext
        val current = list(app).toMutableList()
        current.add(
            0,
            DownloadRecord(
                id = UUID.randomUUID().toString(),
                name = name,
                sizeBytes = sizeBytes.coerceAtLeast(0L),
                mime = mime,
                finishedAtEpochMs = System.currentTimeMillis(),
                uriString = uriString,
                downloadManagerId = downloadManagerId
            )
        )
        save(app, current.take(MAX_RECORDS))
    }

    fun list(context: Context): List<DownloadRecord> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)
                        ?.let { DownloadRecord.fromJson(it) }
                        ?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun remove(context: Context, id: String) {
        val app = context.applicationContext
        save(app, list(app).filterNot { it.id == id })
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }

    private fun save(context: Context, records: List<DownloadRecord>) {
        val array = org.json.JSONArray()
        records.forEach { array.put(it.toJson()) }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, array.toString()).apply()
    }

    /** Tanya status unduhan DownloadManager (untuk ukuran/status terkini). */
    fun queryDmInfo(context: Context, dmId: Long): DmDownloadInfo? {
        val manager = context.applicationContext
            .getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
        val cursor = runCatching {
            manager.query(DownloadManager.Query().setFilterById(dmId))
        }.getOrNull() ?: return null
        return cursor.use {
            if (!it.moveToFirst()) return@use null
            val totalIdx = it.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val statusIdx = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val mimeIdx = it.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
            DmDownloadInfo(
                totalBytes = if (totalIdx >= 0) it.getLong(totalIdx).takeIf { v -> v > 0 } else null,
                status = if (statusIdx >= 0) it.getInt(statusIdx) else null,
                mime = if (mimeIdx >= 0) it.getString(mimeIdx) else null
            )
        }
    }

    /** Buka berkas dengan aplikasi yang sesuai. Mengembalikan false bila
     *  berkas belum bisa dibuka (mis. unduhan DownloadManager belum selesai). */
    fun openRecord(context: Context, record: DownloadRecord): Boolean {
        val uri: Uri? = record.uriString?.let { Uri.parse(it) }
            ?: record.downloadManagerId?.let { dmId ->
                val manager = context.applicationContext
                    .getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                    ?: return@let null
                runCatching { manager.getUriForDownloadedFile(dmId) }.getOrNull()
            }
        if (uri == null) return false
        val mime = record.mime.ifBlank {
            record.downloadManagerId?.let { queryDmInfo(context, it)?.mime }.orEmpty()
        }.ifBlank { "*/*" }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

private fun blobFetchScript(url: String, name: String, mime: String?): String {
    val safeUrl = org.json.JSONObject.quote(url)
    val safeName = org.json.JSONObject.quote(name)
    val safeMime = org.json.JSONObject.quote(mime ?: "application/octet-stream")
    return """
        (async () => {
          const id = Math.random().toString(36).slice(2) + Date.now().toString(36);
          try {
            const response = await fetch($safeUrl);
            const buffer = await response.arrayBuffer();
            if (buffer.byteLength > 200 * 1024 * 1024) throw new Error('too-large');
            RhTechDownloads.begin(id, location.origin, $safeName, $safeMime, buffer.byteLength);
            const bytes = new Uint8Array(buffer);
            const size = 192 * 1024;
            for (let offset = 0; offset < bytes.length; offset += size) {
              let binary = '';
              const part = bytes.subarray(offset, Math.min(offset + size, bytes.length));
              for (let i = 0; i < part.length; i += 8192) {
                binary += String.fromCharCode.apply(null, part.subarray(i, i + 8192));
              }
              RhTechDownloads.chunk(id, btoa(binary));
            }
            RhTechDownloads.finish(id);
          } catch (error) {
            RhTechDownloads.fail(id);
          }
        })();
    """.trimIndent()
}

private const val BLOB_HOOK = """
    (() => {
      if (window.__rhTechBlobHook) return;
      window.__rhTechBlobHook = true;
      document.addEventListener('click', async (event) => {
        const anchor = event.target.closest && event.target.closest('a[download]');
        if (!anchor || !anchor.href || !anchor.href.startsWith('blob:')) return;
        event.preventDefault();
        event.stopPropagation();
        const id = Math.random().toString(36).slice(2) + Date.now().toString(36);
        try {
          const response = await fetch(anchor.href);
          const buffer = await response.arrayBuffer();
          if (buffer.byteLength > 200 * 1024 * 1024) throw new Error('too-large');
          RhTechDownloads.begin(
            id,
            location.origin,
            anchor.download || 'unduhan',
            response.headers.get('content-type') || 'application/octet-stream',
            buffer.byteLength
          );
          const bytes = new Uint8Array(buffer);
          const size = 192 * 1024;
          for (let offset = 0; offset < bytes.length; offset += size) {
            let binary = '';
            const part = bytes.subarray(offset, Math.min(offset + size, bytes.length));
            for (let i = 0; i < part.length; i += 8192) {
              binary += String.fromCharCode.apply(null, part.subarray(i, i + 8192));
            }
            RhTechDownloads.chunk(id, btoa(binary));
          }
          RhTechDownloads.finish(id);
        } catch (error) {
          RhTechDownloads.fail(id);
        }
      }, true);
    })();
"""

/** Menulis unduhan blob (hanya origin muse.ai, maks. 200 MB, maks. 3 bersamaan)
 *  ke folder Unduhan lewat MediaStore — port dari clean13 BrowserHost. */
private class DownloadBridge(private val context: Context) {
    private data class Active(
        val stream: OutputStream,
        val uri: Uri?,
        val file: File?,
        val expected: Long,
        val name: String,
        val mime: String,
        var written: Long = 0L
    )

    private val active = ConcurrentHashMap<String, Active>()

    @JavascriptInterface
    fun begin(id: String, origin: String, rawName: String, mime: String, size: Long) {
        val host = runCatching { Uri.parse(origin).host }.getOrNull()
        if (host != "muse.ai" && host?.endsWith(".muse.ai") != true) return
        if (size < 0 || size > MAX_BYTES || active.size >= 3) {
            toast("Unduhan ditolak")
            // alpha.16: kegagalan tidak lagi senyap.
            MuseNotificationHelper.showDownloadFinished(
                context = context,
                fileName = safeName(rawName),
                uriString = null,
                filePath = null,
                mime = mime,
                success = false
            )
            return
        }
        val name = safeName(rawName)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                ) ?: error("Tidak dapat membuat berkas")
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("Tidak dapat membuka berkas")
                active[id] = Active(stream, uri, null, size, name = name, mime = mime)
            } else {
                @Suppress("DEPRECATION")
                val directory = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                directory.mkdirs()
                val file = uniqueFile(directory, name)
                active[id] = Active(FileOutputStream(file), null, file, size, name = name, mime = mime)
            }
        }.onFailure {
            toast("Unduhan tidak dapat dimulai")
            MuseNotificationHelper.showDownloadFinished(
                context = context,
                fileName = name,
                uriString = null,
                filePath = null,
                mime = mime,
                success = false
            )
        }
    }

    @JavascriptInterface
    fun chunk(id: String, encoded: String) {
        val item = active[id] ?: return
        synchronized(item) {
            runCatching {
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                item.written += bytes.size
                if (item.written > MAX_BYTES) error("Terlalu besar")
                item.stream.write(bytes)
            }.onFailure { fail(id) }
        }
    }

    @JavascriptInterface
    fun finish(id: String) {
        val item = active.remove(id) ?: return
        runCatching {
            synchronized(item) { item.stream.close() }
            if (item.uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                context.contentResolver.update(item.uri, values, null, null)
            }
            // Catat ke daftar Unduhan dalam aplikasi (alpha.10).
            DownloadHistory.record(
                context,
                name = item.name,
                sizeBytes = item.written.takeIf { it > 0 } ?: item.expected,
                mime = item.mime,
                uriString = item.uri?.toString(),
                downloadManagerId = null
            )
            toast("Unduhan tersimpan")
            // alpha.16: notifikasi selesai; ketuk membuka berkasnya.
            MuseNotificationHelper.showDownloadFinished(
                context = context,
                fileName = item.name,
                uriString = item.uri?.toString(),
                filePath = item.file?.absolutePath,
                mime = item.mime,
                success = true
            )
        }.onFailure {
            discard(item)
            toast("Unduhan gagal disimpan")
            MuseNotificationHelper.showDownloadFinished(
                context = context,
                fileName = item.name,
                uriString = null,
                filePath = null,
                mime = item.mime,
                success = false
            )
        }
    }

    @JavascriptInterface
    fun fail(id: String) {
        val item = active.remove(id) ?: return
        discard(item)
        toast("Unduhan gagal")
        MuseNotificationHelper.showDownloadFinished(
            context = context,
            fileName = item.name,
            uriString = null,
            filePath = null,
            mime = item.mime,
            success = false
        )
    }

    private fun discard(item: Active) {
        runCatching { synchronized(item) { item.stream.close() } }
        item.uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        item.file?.let { runCatching { it.delete() } }
    }

    private fun safeName(value: String): String {
        val cleaned = value.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .take(120)
        return cleaned.ifBlank { "unduhan-" + UUID.randomUUID().toString().take(8) }
    }

    private fun uniqueFile(directory: File, name: String): File {
        var candidate = File(directory, name)
        var index = 1
        val stem = name.substringBeforeLast('.', name)
        val extension = name.substringAfterLast('.', "")
        while (candidate.exists()) {
            candidate = File(
                directory,
                if (extension.isEmpty()) "$stem ($index)" else "$stem ($index).$extension"
            )
            index++
        }
        return candidate
    }

    private fun toast(text: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val MAX_BYTES = 200L * 1024L * 1024L
    }
}
