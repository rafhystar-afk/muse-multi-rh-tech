package id.rhtech.musemulti

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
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

    /** Dipanggil saat probe kuota di WebView sebuah akun menemukan angka
     *  kuota yang baru: (accountId, weekly%, additional%(-1 bila tak
     *  tampil), namaPaket, teksReset). Hanya diteruskan bila angkanya
     *  berubah dari laporan terakhir. */
    var onQuotaFull: ((String, Int, Int, String, String) -> Unit)? = null
    private val lastQuotaReported = mutableMapOf<String, String>()

    /** Dipanggil saat panel status muse.ai di WebView akun berubah:
     *  (accountId, jumlahApproval, jumlahTugasTerjadwal). Jumlah tugas
     *  terjadwal adalah perkiraan (dihitung dari baris panel, maks 6). */
    var onPanel: ((String, Int, Int) -> Unit)? = null

    /** Dipanggil saat isi halaman WebView akun yang sedang tidak dibuka
     *  berubah (balasan baru masuk): (accountId, jumlahPerubahan).
     *  Ini heuristik — satu balasan panjang bisa menambah lebih dari 1 —
     *  jadi lencana berarti "ada balasan baru", angkanya perkiraan. */
    var onUnread: ((String, Int) -> Unit)? = null

    val multiProfileSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    /** ID akun yang WebView-nya sedang hangat (ada di memori). */
    fun warmIds(): Set<String> = views.keys.toSet()

    /** Membebaskan WebView akun dari memori TANPA menghapus profil,
     *  cookie, atau sesi loginnya. Dibuka lagi nanti tanpa login ulang. */
    fun release(accountId: String) {
        views.remove(accountId)?.let { view ->
            runCatching { view.stopLoading() }
            runCatching { (view.parent as? android.view.ViewGroup)?.removeView(view) }
            runCatching { view.destroy() }
        }
    }

    /** Membebaskan SEMUA WebView hangat sekaligus (login tetap
     *  tersimpan). Satu-satunya "Bebaskan semua" ada di Monitoring. */
    fun releaseAll() {
        warmIds().forEach { release(it) }
    }

    /** Memicu probe kuota akun itu sekarang: bila WebView-nya hangat,
     *  jalankan probe di dalamnya; bila belum hangat, buat WebView-nya
     *  (probe jalan saat halaman selesai dimuat, seperti biasa). */
    fun syncQuota(context: Context, account: AccountRecord) {
        val existing = views[account.id]
        if (existing != null) {
            existing.evaluateJavascript(QUOTA_PROBE_JS, null)
        } else {
            viewFor(context, account)
        }
    }

    /** true bila profil akun ini menyimpan cookie muse.ai. Dengan
     *  multi-profile, cookie diperiksa per profil; tanpa itu, cookie
     *  WebView bersama yang diperiksa (berlaku semua akun). */
    fun hasCookies(accountId: String): Boolean = runCatching {
        if (multiProfileSupported) {
            val profile = ProfileStore.getInstance().getProfile(accountId)
            profile?.cookieManager?.getCookie("https://muse.ai")
                ?.isNotBlank() == true
        } else {
            CookieManager.getInstance().getCookie("https://muse.ai")
                ?.isNotBlank() == true
        }
    }.getOrDefault(false)

    /** Mereset sesi akun: WebView dihancurkan, cookie + storage profil
     *  akun itu dihapus, dan profilnya dihapus. Tanpa multi-profile,
     *  cookie/storage WebView bersama ikut terhapus (berlaku semua akun). */
    fun resetSession(accountId: String) {
        release(accountId)
        if (multiProfileSupported) {
            val store = ProfileStore.getInstance()
            val profile = runCatching { store.getProfile(accountId) }.getOrNull()
            if (profile != null) {
                profile.cookieManager.removeAllCookies(null)
                profile.cookieManager.flush()
                profile.webStorage.deleteAllData()
                runCatching { store.deleteProfile(accountId) }
            }
        } else {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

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
            addJavascriptInterface(QuotaBridge(account.id), "RhTechQuota")
            addJavascriptInterface(PanelBridge(account.id), "RhTechPanel")
            addJavascriptInterface(UnreadBridge(account.id), "RhTechUnread")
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
                    if (isMuseOrigin(url)) {
                        view.evaluateJavascript(BLOB_HOOK, null)
                        // Probe kuota: hanya membaca tampilan kuota yang
                        // sudah ditampilkan halaman muse.ai di WebView
                        // akun ini sendiri; tidak ada panggilan jaringan.
                        view.evaluateJavascript(QUOTA_PROBE_JS, null)
                        // Pengamat latar: panel status (approval +
                        // tugas terjadwal) dan perubahan isi halaman
                        // (lencana pesan belum dibaca). Interval 3 detik,
                        // hanya di WebView yang masih hangat.
                        view.evaluateJavascript(WATCH_JS, null)
                    }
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

    /** Mengosongkan hitungan pesan belum dibaca akun itu (dipanggil saat
     *  akun dibuka). */
    fun resetUnread(accountId: String) {
        views[accountId]?.evaluateJavascript(
            "if(window.__rhUnreadReset) window.__rhUnreadReset();",
            null
        )
    }

    fun forget(accountId: String) {
        lastQuotaReported.remove(accountId)
        resetSession(accountId)
    }

    private fun isMuseOrigin(url: String?): Boolean {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return false
        return host == "muse.ai" || host.endsWith(".muse.ai")
    }

    private fun toast(context: Context, text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    /** Menerima hasil probe kuota dari halaman muse.ai di WebView akun.
     *  Hanya diteruskan bila angkanya berubah dari laporan terakhir. */
    private class QuotaBridge(private val accountId: String) {
        @JavascriptInterface
        fun reportFull(weekly: Int, additional: Int, plan: String, resetText: String) {
            val key = "$weekly|$additional|$plan|$resetText"
            if (lastQuotaReported[accountId] == key) return
            lastQuotaReported[accountId] = key
            val callback = onQuotaFull ?: return
            Handler(Looper.getMainLooper()).post {
                callback(
                    accountId,
                    weekly.coerceIn(0, 100),
                    additional.coerceIn(-1, 100),
                    plan,
                    resetText
                )
            }
        }
    }

    /** Menerima hasil deteksi panel status muse.ai (approval + tugas
     *  terjadwal). Hanya diteruskan bila angkanya berubah. */
    private class PanelBridge(private val accountId: String) {
        @JavascriptInterface
        fun report(approvals: Int, scheduled: Int) {
            val callback = onPanel ?: return
            Handler(Looper.getMainLooper()).post {
                callback(accountId, approvals.coerceIn(0, 99), scheduled.coerceIn(0, 6))
            }
        }
    }

    /** Menerima hitungan perubahan isi halaman (balasan baru) dari
     *  WebView akun yang sedang tidak dibuka. */
    private class UnreadBridge(private val accountId: String) {
        @JavascriptInterface
        fun report(count: Int) {
            val callback = onUnread ?: return
            Handler(Looper.getMainLooper()).post {
                callback(accountId, count.coerceIn(0, 99))
            }
        }
    }

    /** Membaca angka kuota mingguan DAN Additional dari teks yang sudah
     *  tampil di halaman muse.ai (bagian Usage), dengan cara yang sama
     *  seperti aplikasi lama: potong teks dari baris "Usage", ambil
     *  "N% used" pertama sebelum "Additional tokens" sebagai Weekly, dan
     *  "N% used" pertama sesudahnya sebagai Additional. Nama paket dicari
     *  dari baris "Plan: X" atau kata paket yang berdiri sendiri di
     *  potongan Usage. Tidak memanggil report bila halaman tidak
     *  menampilkan kuota — akun yang belum login atau halamannya berubah
     *  tetap "belum diukur". */
    private const val QUOTA_PROBE_JS = """
        (function() {
          try {
            if (!location.hostname || location.hostname.indexOf('muse.ai') === -1) return;
            var body = document.body;
            if (!body) return;
            var rawText = body.innerText || '';
            if (!rawText || (rawText.indexOf('% used') === -1 && rawText.indexOf('Weekly limit') === -1)) return;
            var lines = rawText.split(/\r?\n/).map(function(s) { return s.trim(); }).filter(Boolean);
            var usageIdx = -1;
            for (var i = 0; i < lines.length; i++) {
              if (/^usage$/i.test(lines[i])) { usageIdx = i; break; }
            }
            var slice = usageIdx >= 0 ? lines.slice(usageIdx + 1, usageIdx + 24) : lines;
            var endIdx = slice.length;
            for (var j = 0; j < slice.length; j++) {
              if (/^(language|appearance|meta account|redeem invite code)$/i.test(slice[j])) { endIdx = j; break; }
            }
            var block = slice.slice(0, endIdx);
            var addIdx = -1;
            for (var k = 0; k < block.length; k++) {
              if (/additional\s+tokens/i.test(block[k])) { addIdx = k; break; }
            }
            var weeklyText = (addIdx >= 0 ? block.slice(0, addIdx) : block).join('\n');
            var m = weeklyText.match(/(\d{1,3})\s*%\s*used/i);
            if (!m) return;
            var additional = -1;
            if (addIdx >= 0) {
              var am = block.slice(addIdx).join('\n').match(/(\d{1,3})\s*%\s*used/i);
              if (am) additional = parseInt(am[1], 10);
            }
            var plan = '';
            var pm = weeklyText.match(/plan\s*:\s*([A-Za-z ]+)/i);
            if (pm) { plan = pm[1].trim(); }
            else {
              for (var p = 0; p < Math.min(block.length, 8); p++) {
                if (/^(pro|free|max|team|enterprise|plus)$/i.test(block[p])) { plan = block[p]; break; }
              }
            }
            var r = weeklyText.match(/weekly\s+limit\s+resets?(?:\s+on)?\s+([^\n]+)/i);
            window.RhTechQuota.reportFull(parseInt(m[1], 10), additional, plan, r ? r[1].trim() : '');
          } catch (e) {}
        })();
    """

    /** Pengamat latar (ditulis bersih, ide umum dari riset referensi):
     *  tiap 3 detik memeriksa panel status muse.ai (jumlah approval dan
     *  tugas terjadwal) dan perubahan isi halaman (balasan baru). Hitungan
     *  balasan dibatasi paling cepat +1 tiap 20 detik agar satu balasan
     *  yang mengalir (streaming) tidak menambah puluhan. Semua laporan
     *  hanya diteruskan bila nilainya berubah. */
    private const val WATCH_JS = """
        (() => {
          if (window.__rhTechWatch) return;
          window.__rhTechWatch = true;
          function hash(s) { var h = 0; for (var i = 0; i < s.length; i++) { h = ((h << 5) - h + s.charCodeAt(i)) | 0; } return h; }
          var lastHash = null;
          var unread = 0;
          var lastUnreadAt = 0;
          var lastPanel = '';
          function tick() {
            try {
              var body = document.body;
              if (!body) return;
              var text = body.innerText || '';
              var h = hash(text);
              if (lastHash === null) { lastHash = h; }
              else if (h !== lastHash) {
                lastHash = h;
                var now = Date.now();
                if (now - lastUnreadAt > 20000) {
                  lastUnreadAt = now;
                  unread = Math.min(unread + 1, 99);
                  if (window.RhTechUnread) window.RhTechUnread.report(unread);
                }
              }
              var panel = document.querySelector('[data-testid="hatch-status-panel-sliding-surface"]');
              if (panel) {
                var pt = panel.innerText || '';
                var am = pt.match(/Approvals?\s*\((\d+)\)/i);
                var approvals = am ? parseInt(am[1], 10) : 0;
                var scheduled = 0;
                var idx = pt.search(/Scheduled tasks/i);
                if (idx >= 0) {
                  var tail = pt.slice(idx).split(/\n/).map(function(s) { return s.trim(); }).filter(Boolean);
                  for (var i = 1; i < tail.length && scheduled < 6; i++) {
                    if (/^see all/i.test(tail[i])) break;
                    scheduled++;
                  }
                }
                var key = approvals + '/' + scheduled;
                if (key !== lastPanel) {
                  lastPanel = key;
                  if (window.RhTechPanel) window.RhTechPanel.report(approvals, scheduled);
                }
              }
            } catch (e) {}
          }
          window.__rhUnreadReset = function() {
            unread = 0;
            lastHash = null;
            if (window.RhTechUnread) window.RhTechUnread.report(0);
          };
          setInterval(tick, 3000);
          tick();
        })();
    """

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
