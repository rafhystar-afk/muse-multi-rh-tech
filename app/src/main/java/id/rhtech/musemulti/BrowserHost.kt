package id.rhtech.musemulti

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object BrowserHost {
    private val views = mutableMapOf<String, WebView>()

    val multiProfileSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    @SuppressLint("SetJavaScriptEnabled")
    fun viewFor(context: Context, account: AccountRecord): WebView {
        views[account.id]?.let { existing ->
            if (existing.url.isNullOrBlank()) existing.loadUrl(account.targetUrl)
            return existing
        }
        val app = context.applicationContext
        val view = WebView(app)
        if (multiProfileSupported) {
            ProfileStore.getInstance().getOrCreateProfile(account.id)
            WebViewCompat.setProfile(view, account.id)
        }
        val downloads = DownloadBridge(app)
        view.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.userAgentString = settings.userAgentString
                .replace("; wv", "")
                .replace("Version/4.0 ", "")
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(downloads, "RhTechDownloads")
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    return scheme != "https" && scheme != "http" && scheme != "about"
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    super.onPageFinished(view, url)
                    if (isMuseOrigin(url)) view.evaluateJavascript(BLOB_HOOK, null)
                }
            }
            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                when {
                    url.startsWith("blob:") && isMuseOrigin(this.url) -> {
                        val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        evaluateJavascript(blobFetchScript(url, name, mimeType), null)
                    }
                    url.startsWith("https://") -> {
                        runCatching {
                            val request = DownloadManager.Request(Uri.parse(url))
                                .setMimeType(mimeType)
                                .setNotificationVisibility(
                                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                                )
                                .setDestinationInExternalPublicDir(
                                    Environment.DIRECTORY_DOWNLOADS,
                                    URLUtil.guessFileName(url, contentDisposition, mimeType)
                                )
                            CookieManager.getInstance().getCookie(url)
                                ?.let { request.addRequestHeader("Cookie", it) }
                            userAgent?.let { request.addRequestHeader("User-Agent", it) }
                            val manager = app.getSystemService(Context.DOWNLOAD_SERVICE)
                                as DownloadManager
                            manager.enqueue(request)
                            toast(app, "Unduhan dimulai")
                        }.onFailure { toast(app, "Unduhan tidak dapat dimulai") }
                    }
                    else -> toast(app, "Jenis unduhan ini tidak didukung")
                }
            }
            loadUrl(account.targetUrl)
        }
        views[account.id] = view
        return view
    }

    fun forget(accountId: String) {
        views.remove(accountId)?.let { view ->
            runCatching { view.stopLoading() }
            runCatching { view.destroy() }
        }
        if (multiProfileSupported) {
            runCatching { ProfileStore.getInstance().deleteProfile(accountId) }
        }
    }

    private fun isMuseOrigin(url: String?): Boolean {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return false
        return host == "muse.ai" || host.endsWith(".muse.ai")
    }

    private fun toast(context: Context, text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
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
}

private class DownloadBridge(private val context: Context) {
    private data class Active(
        val stream: OutputStream,
        val uri: Uri?,
        val file: File?,
        val expected: Long,
        var written: Long = 0L
    )

    private val active = ConcurrentHashMap<String, Active>()

    @JavascriptInterface
    fun begin(id: String, origin: String, rawName: String, mime: String, size: Long) {
        val host = runCatching { Uri.parse(origin).host }.getOrNull()
        if (host != "muse.ai" && host?.endsWith(".muse.ai") != true) return
        if (size < 0 || size > MAX_BYTES || active.size >= 3) {
            toast("Unduhan ditolak")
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
                active[id] = Active(stream, uri, null, size)
            } else {
                @Suppress("DEPRECATION")
                val directory = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                directory.mkdirs()
                val file = uniqueFile(directory, name)
                active[id] = Active(FileOutputStream(file), null, file, size)
            }
        }.onFailure { toast("Unduhan tidak dapat dimulai") }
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
            toast("Unduhan tersimpan")
        }.onFailure {
            discard(item)
            toast("Unduhan gagal disimpan")
        }
    }

    @JavascriptInterface
    fun fail(id: String) {
        val item = active.remove(id) ?: return
        discard(item)
        toast("Unduhan gagal")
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
