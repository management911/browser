package com.example.ui.browser

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.binary.BinaryCodec
import com.example.data.binary.BinaryDecodeResult
import com.example.data.binary.HtmlSourceFormatter
import com.example.data.binary.RawPageFetcher
import com.example.data.local.BinarySnapshotEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserDatabase
import com.example.data.local.DohProvider
import com.example.data.local.PrivacyPreferencesRepository
import com.example.data.local.PrivacySettings
import com.example.data.local.SearchEngine
import com.example.data.local.UserAgentMode
import com.example.data.network.DohResolver
import com.example.data.privacy.PrivacyGrade
import com.example.data.privacy.TrackerBlocker
import com.example.data.privacy.TrackerMatch
import android.provider.OpenableColumns
import com.example.data.security.CertificateSourceType
import com.example.data.security.InspectedCertificate
import com.example.data.security.RsaCertificateInspector
import com.example.data.webmaster.WebmasterDataParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.net.URLEncoder

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class WebViewCommand {
    data class LoadUrl(val tabId: String, val url: String) : WebViewCommand()
    data class LoadHtml(val tabId: String, val baseUrl: String, val html: String) : WebViewCommand()
    data class Reload(val tabId: String) : WebViewCommand()
    data class StopLoading(val tabId: String) : WebViewCommand()
    data class GoBack(val tabId: String) : WebViewCommand()
    data class GoForward(val tabId: String) : WebViewCommand()
    data class ExtractDom(val tabId: String) : WebViewCommand()
    data class EnableElementPicker(val tabId: String, val enabled: Boolean) : WebViewCommand()
    data class ReplaceElementHtml(val tabId: String, val elementId: String, val newHtml: String) : WebViewCommand()
    data class ExtractPageImages(val tabId: String) : WebViewCommand()
    data class EnableImagePicker(val tabId: String, val enabled: Boolean) : WebViewCommand()
    data class ReplaceImageOnPage(val tabId: String, val imgId: String, val newSrc: String) : WebViewCommand()
    data class RunWebmasterJs(val tabId: String, val script: String) : WebViewCommand()
    data class InspectSiteStorage(val tabId: String) : WebViewCommand()
    data class SetSiteStorageItem(val tabId: String, val isLocalStorage: Boolean, val key: String, val value: String) : WebViewCommand()
    data class RemoveSiteStorageItem(val tabId: String, val isLocalStorage: Boolean, val key: String) : WebViewCommand()
    data class RunSeoAudit(val tabId: String) : WebViewCommand()
    data class ClearStealthSession(val tabId: String) : WebViewCommand()
    data class ClearWebViewCache(val tabId: String) : WebViewCommand()
    data class ClearWebViewHistory(val tabId: String) : WebViewCommand()
    data class CloseTabWebView(val tabId: String) : WebViewCommand()
    data object BurnAllWebViews : WebViewCommand()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = BrowserDatabase.getInstance(application).browserDao()
    private val prefsRepo = PrivacyPreferencesRepository(application)

    val privacySettings: StateFlow<PrivacySettings> = prefsRepo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrivacySettings()
    )

    private val rawFetcher = RawPageFetcher { privacySettings.value.dohProvider }

    val bookmarks: StateFlow<List<BookmarkEntity>> = dao.getAllBookmarks().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val snapshots: StateFlow<List<BinarySnapshotEntity>> = dao.getAllSnapshots().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val initialTab = BrowserTab()
    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<BrowserTab> = combine(_tabs, _activeTabId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.first()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initialTab)

    private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
    val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

    private val _sessionBlockedTotal = MutableStateFlow(0)
    val sessionBlockedTotal: StateFlow<Int> = _sessionBlockedTotal.asStateFlow()

    private val _isElementPickerActive = MutableStateFlow(false)
    val isElementPickerActive: StateFlow<Boolean> = _isElementPickerActive.asStateFlow()

    private val _isBurning = MutableStateFlow(false)
    val isBurning: StateFlow<Boolean> = _isBurning.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _binaryState = MutableStateFlow(BinaryStudioState())
    val binaryState: StateFlow<BinaryStudioState> = _binaryState.asStateFlow()

    private val _rsaState = MutableStateFlow(RsaInspectorState())
    val rsaState: StateFlow<RsaInspectorState> = _rsaState.asStateFlow()

    private val _imageState = MutableStateFlow(ImageReplacerState())
    val imageState: StateFlow<ImageReplacerState> = _imageState.asStateFlow()

    private val _sourceState = MutableStateFlow(SourceViewerState())
    val sourceState: StateFlow<SourceViewerState> = _sourceState.asStateFlow()

    private val _webmasterState = MutableStateFlow(WebmasterState())
    val webmasterState: StateFlow<WebmasterState> = _webmasterState.asStateFlow()

    private val _dohState = MutableStateFlow(DohState())
    val dohState: StateFlow<DohState> = _dohState.asStateFlow()

    private val _safeBrowsingStatus = MutableStateFlow<String?>(null)
    val safeBrowsingStatus: StateFlow<String?> = _safeBrowsingStatus.asStateFlow()

    private val _pooledWebViewCount = MutableStateFlow(0)
    val pooledWebViewCount: StateFlow<Int> = _pooledWebViewCount.asStateFlow()

    private val _commands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 32)
    val commands = _commands.asSharedFlow()

    fun dismissToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setOverlay(overlay: ActiveOverlay) {
        _activeOverlay.value = overlay
    }

    fun openAboutScreen() {
        _activeOverlay.value = ActiveOverlay.ABOUT
    }

    fun openSystemWebViewOptions() {
        _activeOverlay.value = ActiveOverlay.SYSTEM_WEBVIEW
    }

    fun updateSystemWebViewSettings(
        transform: (com.example.data.local.SystemWebViewSettings) -> com.example.data.local.SystemWebViewSettings
    ) {
        viewModelScope.launch {
            prefsRepo.updateSystemWebViewSettings(transform)
        }
    }

    fun resetSystemWebViewSettings() {
        viewModelScope.launch {
            prefsRepo.resetSystemWebViewSettings()
            showToast("تمت استعادة خيارات Android System WebView الافتراضية")
        }
    }

    fun updatePooledTabCount(count: Int) {
        _pooledWebViewCount.value = count
    }

    fun clearWebViewEngineCache() {
        _tabs.value.forEach { tab ->
            _commands.tryEmit(WebViewCommand.ClearWebViewCache(tab.id))
        }
        runCatching {
            @Suppress("DEPRECATION")
            WebViewDatabase.getInstance(getApplication()).clearFormData()
        }
        showToast("تم مسح ذاكرة التخزين المؤقت (Cache) وبيانات النماذج")
    }

    fun clearWebViewSiteStorage() {
        runCatching {
            WebStorage.getInstance().deleteAllData()
            CookieManager.getInstance().flush()
        }
        if (privacySettings.value.webmasterModeEnabled) {
            refreshSiteStorage()
        }
        showToast("تم مسح قواعد بيانات المواقع و WebStorage")
    }

    fun clearAllWebViewCookies() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies {
                cm.flush()
            }
        }
        _webmasterState.update { it.copy(cookiesString = "") }
        showToast("تم مسح جميع ملفات تعريف الارتباط (Cookies)")
    }

    fun clearSessionWebViewCookies() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeSessionCookies {
                cm.flush()
            }
        }
        if (privacySettings.value.webmasterModeEnabled) {
            refreshSiteStorage()
        }
        showToast("تم مسح كوكيز الجلسة المؤقتة (Session Cookies)")
    }

    fun clearWebViewHistoryAllTabs() {
        _tabs.value.forEach { tab ->
            _commands.tryEmit(WebViewCommand.ClearWebViewHistory(tab.id))
        }
        _tabs.update { list ->
            list.map { it.copy(canGoBack = false, canGoForward = false) }
        }
        showToast("تم مسح سجل التنقل (Back/Forward History) في جميع التبويبات")
    }

    fun clearWebViewHttpAuthCache() {
        val cleared = runCatching {
            WebViewDatabase.getInstance(getApplication()).clearHttpAuthUsernamePassword()
            true
        }.getOrDefault(false)
        showToast(
            if (cleared) "تم مسح بيانات مصادقة HTTP المخزنة في WebViewDatabase"
            else "تعذر الوصول إلى WebViewDatabase"
        )
    }

    fun toggleWebViewJsTimersPaused() {
        val next = !privacySettings.value.webViewSettings.jsTimersPaused
        viewModelScope.launch {
            prefsRepo.updateSystemWebViewSettings { it.copy(jsTimersPaused = next) }
            showToast(
                if (next) "تم إيقاف مؤقتات JavaScript (pauseTimers) في محرك WebView"
                else "تم استئناف مؤقتات JavaScript (resumeTimers)"
            )
        }
    }

    fun initializeSafeBrowsing() {
        val supported = runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.START_SAFE_BROWSING)
        }.getOrDefault(false)
        if (!supported) {
            _safeBrowsingStatus.value = "واجهة startSafeBrowsing غير مدعومة في هذا الإصدار"
            showToast("ميزة startSafeBrowsing غير مدعومة على هذا الجهاز")
            return
        }
        _safeBrowsingStatus.value = "جاري تهيئة قاعدة التصفح الآمن..."
        runCatching {
            WebViewCompat.startSafeBrowsing(getApplication()) { success ->
                val statusMsg = if (success) {
                    "مفعّل وجاهز (Safe Browsing Initialized)"
                } else {
                    "تعذرت التهيئة حالياً (قد يتطلب خدمات Google Play)"
                }
                _safeBrowsingStatus.value = statusMsg
                showToast(statusMsg)
            }
        }.onFailure { err ->
            val msg = "خطأ في التهيئة: ${err.localizedMessage ?: "غير معروف"}"
            _safeBrowsingStatus.value = msg
            showToast(msg)
        }
    }

    fun openSafeBrowsingPrivacyPolicy() {
        val url = if (runCatching {
                WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_PRIVACY_POLICY_URL)
            }.getOrDefault(false)
        ) {
            runCatching { WebViewCompat.getSafeBrowsingPrivacyPolicyUrl().toString() }
                .getOrDefault("https://policies.google.com/privacy")
        } else {
            "https://policies.google.com/privacy"
        }
        openNewTab(url)
    }

    fun notifyUser(msg: String) {
        showToast(msg)
    }

    fun navigateInput(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return

        val settings = privacySettings.value
        val resolvedUrl = resolveInputToUrl(trimmed, settings.searchEngine, settings.httpsUpgradeEnabled)
        val tab = activeTab.value

        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) {
                    it.copy(
                        url = resolvedUrl,
                        isHome = false,
                        isLoading = true,
                        progress = 10,
                        blockedTrackers = emptyList(),
                        isBinaryModified = false,
                        privacyGrade = TrackerBlocker.computeGrade(resolvedUrl, settings.trackerBlockingEnabled, 0)
                    )
                } else it
            }
        }
        _activeOverlay.value = ActiveOverlay.NONE
        _isElementPickerActive.value = false
        _commands.tryEmit(WebViewCommand.LoadUrl(tab.id, resolvedUrl))

        val host = runCatching { Uri.parse(resolvedUrl).host }.getOrNull()
        if (!host.isNullOrBlank() && settings.dohProvider != DohProvider.SYSTEM) {
            viewModelScope.launch {
                val probe = DohResolver.probeProvider(settings.dohProvider, host)
                _dohState.update { state ->
                    state.copy(
                        lastActiveSiteProbe = probe,
                        resultsByProvider = state.resultsByProvider + (settings.dohProvider to probe)
                    )
                }
            }
        }
    }

    private fun resolveInputToUrl(
        input: String,
        searchEngine: SearchEngine,
        httpsUpgrade: Boolean
    ): String {
        if (input.startsWith("https://", ignoreCase = true)) return input
        if (input.startsWith("http://", ignoreCase = true)) {
            return if (httpsUpgrade) {
                "https://" + input.substringAfter("://")
            } else input
        }
        val looksLikeDomain = !input.contains(" ") &&
            input.contains(".") &&
            !input.startsWith(".") &&
            !input.endsWith(".")
        if (looksLikeDomain) {
            val scheme = if (httpsUpgrade) "https://" else "http://"
            return "$scheme$input"
        }
        val encoded = URLEncoder.encode(input, "UTF-8")
        return searchEngine.searchUrlTemplate.replace("%s", encoded)
    }

    fun openNewTab(url: String? = null) {
        val newTab = BrowserTab(
            url = url ?: "",
            isHome = url.isNullOrBlank(),
            title = if (url.isNullOrBlank()) "تبويب جديد" else url
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        _activeOverlay.value = ActiveOverlay.NONE
        _isElementPickerActive.value = false
        if (!url.isNullOrBlank()) {
            _commands.tryEmit(WebViewCommand.LoadUrl(newTab.id, url))
        }
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
        _activeOverlay.value = ActiveOverlay.NONE
        _isElementPickerActive.value = false
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        if (currentList.size <= 1) {
            val replacement = BrowserTab()
            _tabs.value = listOf(replacement)
            _activeTabId.value = replacement.id
            _commands.tryEmit(WebViewCommand.CloseTabWebView(tabId))
            return
        }
        val idx = currentList.indexOfFirst { it.id == tabId }
        val remaining = currentList.filterNot { it.id == tabId }
        _tabs.value = remaining
        if (_activeTabId.value == tabId) {
            val nextIdx = idx.coerceAtMost(remaining.lastIndex)
            _activeTabId.value = remaining[nextIdx].id
        }
        _commands.tryEmit(WebViewCommand.CloseTabWebView(tabId))
    }

    fun goHome() {
        val tab = activeTab.value
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) {
                    it.copy(
                        isHome = true,
                        url = "",
                        title = "تبويب جديد",
                        isLoading = false,
                        progress = 0,
                        blockedTrackers = emptyList(),
                        isBinaryModified = false
                    )
                } else it
            }
        }
        _isElementPickerActive.value = false
    }

    fun reloadOrStop() {
        val tab = activeTab.value
        if (tab.isHome) return
        if (tab.isLoading) {
            _commands.tryEmit(WebViewCommand.StopLoading(tab.id))
        } else {
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun goBack() {
        val tab = activeTab.value
        if (tab.canGoBack) {
            _commands.tryEmit(WebViewCommand.GoBack(tab.id))
        } else if (!tab.isHome) {
            goHome()
        }
    }

    fun goForward() {
        val tab = activeTab.value
        if (tab.canGoForward) {
            _commands.tryEmit(WebViewCommand.GoForward(tab.id))
        }
    }

    fun onPageStarted(tabId: String, url: String) {
        val settings = privacySettings.value
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) {
                    it.copy(
                        url = url,
                        isHome = false,
                        isLoading = true,
                        progress = 15,
                        blockedTrackers = emptyList(),
                        privacyGrade = TrackerBlocker.computeGrade(url, settings.trackerBlockingEnabled, 0)
                    )
                } else it
            }
        }
    }

    fun onPageFinished(tabId: String, url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val settings = privacySettings.value
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) {
                    val safeTitle = title?.takeIf { t -> t.isNotBlank() } ?: runCatching { Uri.parse(url).host }.getOrNull() ?: url
                    it.copy(
                        url = url,
                        title = safeTitle,
                        isLoading = false,
                        progress = 100,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        privacyGrade = TrackerBlocker.computeGrade(
                            url,
                            settings.trackerBlockingEnabled,
                            it.blockedTrackers.size
                        )
                    )
                } else it
            }
        }
    }

    fun onProgressChanged(tabId: String, progress: Int, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val cleanTitle = title?.takeIf { it.isNotBlank() }
        val existing = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val nextLoading = progress < 100
        val titleChanged = cleanTitle != null && cleanTitle != existing.title
        val navChanged = canGoBack != existing.canGoBack || canGoForward != existing.canGoForward
        val loadingChanged = nextLoading != existing.isLoading
        val progressJump = kotlin.math.abs(progress - existing.progress) >= 5
        if (progress != 100 && !loadingChanged && !titleChanged && !navChanged && !progressJump) {
            return
        }
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) {
                    it.copy(
                        progress = progress,
                        isLoading = nextLoading,
                        title = cleanTitle ?: it.title,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward
                    )
                } else it
            }
        }
    }

    fun onTrackerBlocked(tabId: String, match: TrackerMatch) {
        _sessionBlockedTotal.update { it + 1 }
        val settings = privacySettings.value
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    val updated = (tab.blockedTrackers + match).distinctBy { it.host + it.url }
                    tab.copy(
                        blockedTrackers = updated,
                        privacyGrade = TrackerBlocker.computeGrade(
                            tab.url,
                            settings.trackerBlockingEnabled,
                            updated.size
                        )
                    )
                } else tab
            }
        }
    }

    fun toggleBookmarkCurrentPage() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.url == tab.url }
            if (exists) {
                dao.deleteBookmarkByUrl(tab.url)
                showToast("تمت إزالة الموقع من المفضلة")
            } else {
                dao.insertBookmark(BookmarkEntity(title = tab.title, url = tab.url))
                showToast("تم حفظ الموقع في المفضلة")
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { dao.deleteBookmarkById(id) }
    }

    fun openSnapshotInBrowser(snapshot: BinarySnapshotEntity) {
        val current = activeTab.value
        val targetUrl = snapshot.url.ifBlank { "https://bitshield.local/snapshot" }
        _tabs.update { list ->
            list.map {
                if (it.id == current.id) {
                    it.copy(
                        title = "${snapshot.title} (نسخة بيناري)",
                        url = targetUrl,
                        isHome = false,
                        isLoading = false,
                        isBinaryModified = true,
                        privacyGrade = PrivacyGrade.A
                    )
                } else it
            }
        }
        _activeOverlay.value = ActiveOverlay.NONE
        _commands.tryEmit(WebViewCommand.LoadHtml(current.id, targetUrl, snapshot.htmlContent))
        showToast("تم تحميل النسخة المعدلة بالبيناري")
    }

    fun deleteSnapshot(id: Long) {
        viewModelScope.launch { dao.deleteSnapshotById(id) }
    }

    // --- Fire Button (Instant Data Wipe) ---
    fun confirmAndBurnAll() {
        viewModelScope.launch {
            _activeOverlay.value = ActiveOverlay.NONE
            _isBurning.value = true
            _isElementPickerActive.value = false

            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
            runCatching {
                WebStorage.getInstance().deleteAllData()
            }
            runCatching {
                WebViewDatabase.getInstance(getApplication()).apply {
                    clearHttpAuthUsernamePassword()
                    @Suppress("DEPRECATION")
                    clearFormData()
                }
            }
            _commands.tryEmit(WebViewCommand.BurnAllWebViews)

            delay(650)

            val freshTab = BrowserTab()
            _tabs.value = listOf(freshTab)
            _activeTabId.value = freshTab.id
            _sessionBlockedTotal.value = 0
            _isBurning.value = false
            showToast("تم حرق جميع التبويبات وبيانات التصفح بأمان")
        }
    }

    // --- Binary Studio: Read & Edit Websites in Binary ---
    fun openBinaryStudio() {
        val tab = activeTab.value
        _activeOverlay.value = ActiveOverlay.BINARY_STUDIO
        if (tab.isHome || tab.url.isBlank()) {
            val sampleHtml = """
                <!DOCTYPE html>
                <html lang="ar" dir="rtl">
                <head><meta charset="UTF-8"><title>مختبر البيناري</title></head>
                <body style="background:#0d1117;color:#f0f6fc;font-family:sans-serif;padding:24px;">
                  <h1 style="color:#de5833;">مرحباً بك في متصفح BitShield</h1>
                  <p>افتح أي موقع ويب أو قم بتعديل هذا الكود بالبيناري وتطبيقه مباشرة!</p>
                </body>
                </html>
            """.trimIndent()
            val bytes = BinaryCodec.textToUtf8Bytes(sampleHtml)
            _binaryState.value = BinaryStudioState(
                isLoading = false,
                sourceKind = BinarySourceKind.LIVE_DOM,
                activeTab = BinaryStudioTab.BINARY_STREAM,
                currentUrl = "about:bitshield-sandbox",
                currentTitle = "صفحة تجريبية للبيناري",
                originalHtml = sampleHtml,
                workingBytes = bytes,
                workingText = sampleHtml,
                binaryEditDraft = BinaryCodec.bytesToBinaryString(bytes.take(256).toByteArray()),
                statusBanner = "لا يوجد موقع مفتوح — تم تحميل صفحة تجريبية للتعديل بالبيناري"
            )
        } else {
            _binaryState.update {
                it.copy(
                    isLoading = true,
                    sourceKind = BinarySourceKind.LIVE_DOM,
                    currentUrl = tab.url,
                    currentTitle = tab.title,
                    selectedElementId = null,
                    selectedElementPreview = null,
                    pageOffsetBytes = 0,
                    selectedByteIndex = null,
                    statusBanner = null
                )
            }
            _commands.tryEmit(WebViewCommand.ExtractDom(tab.id))
        }
    }

    fun onDomExtracted(html: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val safeHtml = if (html.length > 1_200_000) html.take(1_200_000) else html
            val bytes = BinaryCodec.textToUtf8Bytes(safeHtml)
            val pageSize = _binaryState.value.pageSizeBytes.coerceAtLeast(1)
            val firstSlice = bytes.copyOfRange(0, minOf(bytes.size, pageSize))
            val firstDraft = BinaryCodec.bytesToBinaryString(firstSlice)
            val firstPreview = String(firstSlice, Charsets.UTF_8).take(400)
            val lineCount = safeHtml.count { it == '\n' } + if (safeHtml.isEmpty()) 0 else 1

            _binaryState.update { state ->
                state.copy(
                    isLoading = false,
                    originalHtml = safeHtml,
                    workingBytes = bytes,
                    workingText = safeHtml,
                    pageOffsetBytes = 0,
                    selectedByteIndex = null,
                    isBinaryEditMode = false,
                    binaryEditDraft = firstDraft,
                    binaryEditPreviewText = firstPreview,
                    binaryEditError = null,
                    statusBanner = "تم استخراج شيفرة الموقع الحية (${BinaryCodec.formatByteSize(bytes.size)})"
                )
            }
            _sourceState.update { state ->
                if (state.isLoading) {
                    state.copy(
                        isLoading = false,
                        originalSource = safeHtml,
                        workingSource = safeHtml,
                        statusBanner = "تم تحميل السورس كود الحي ($lineCount سطر)"
                    )
                } else state
            }
        }
    }

    fun switchBinarySource(kind: BinarySourceKind) {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        when (kind) {
            BinarySourceKind.LIVE_DOM -> {
                _binaryState.update {
                    it.copy(
                        isLoading = true,
                        sourceKind = BinarySourceKind.LIVE_DOM,
                        selectedElementId = null,
                        selectedElementPreview = null
                    )
                }
                _commands.tryEmit(WebViewCommand.ExtractDom(tab.id))
            }
            BinarySourceKind.RAW_HTTP -> {
                _binaryState.update {
                    it.copy(
                        isLoading = true,
                        sourceKind = BinarySourceKind.RAW_HTTP,
                        selectedElementId = null,
                        selectedElementPreview = null
                    )
                }
                viewModelScope.launch {
                    val result = rawFetcher.fetchRaw(tab.url)
                    result.onSuccess { raw ->
                        _binaryState.update { state ->
                            state.copy(
                                isLoading = false,
                                sourceKind = BinarySourceKind.RAW_HTTP,
                                originalHtml = raw.decodedText,
                                workingBytes = raw.bytes,
                                workingText = raw.decodedText,
                                pageOffsetBytes = 0,
                                selectedByteIndex = null,
                                isBinaryEditMode = false,
                                rawStatusCode = raw.statusCode,
                                rawContentType = raw.contentType,
                                statusBanner = "بايتات HTTP الخام • رمز ${raw.statusCode} • ${BinaryCodec.formatByteSize(raw.bytes.size)}"
                            )
                        }
                    }.onFailure { err ->
                        _binaryState.update {
                            it.copy(
                                isLoading = false,
                                statusBanner = "تعذر جلب البايتات الخام: ${err.localizedMessage ?: "خطأ اتصال"}"
                            )
                        }
                    }
                }
            }
            BinarySourceKind.SELECTED_ELEMENT -> startElementPicker()
        }
    }

    fun startElementPicker() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً لتحديد عنصر منه")
            return
        }
        _activeOverlay.value = ActiveOverlay.NONE
        _isElementPickerActive.value = true
        _commands.tryEmit(WebViewCommand.EnableElementPicker(tab.id, true))
    }

    fun cancelElementPicker() {
        val tab = activeTab.value
        _isElementPickerActive.value = false
        _commands.tryEmit(WebViewCommand.EnableElementPicker(tab.id, false))
    }

    fun onElementPicked(elementId: String, outerHtml: String, innerText: String) {
        _isElementPickerActive.value = false
        val safeOuter = if (outerHtml.length > 200_000) outerHtml.take(200_000) else outerHtml
        val bytes = BinaryCodec.textToUtf8Bytes(safeOuter)
        val initialSlice = bytes.copyOfRange(0, minOf(bytes.size, 512))
        val initialDraft = BinaryCodec.bytesToBinaryString(initialSlice)
        val initialPreview = String(initialSlice, Charsets.UTF_8).take(400)
        _binaryState.update { state ->
            state.copy(
                isLoading = false,
                sourceKind = BinarySourceKind.SELECTED_ELEMENT,
                activeTab = BinaryStudioTab.BINARY_STREAM,
                currentUrl = activeTab.value.url,
                currentTitle = activeTab.value.title,
                originalHtml = safeOuter,
                workingBytes = bytes,
                workingText = safeOuter,
                selectedElementId = elementId,
                selectedElementPreview = innerText.take(80),
                pageOffsetBytes = 0,
                selectedByteIndex = 0,
                isBinaryEditMode = true,
                binaryEditDraft = initialDraft,
                binaryEditPreviewText = initialPreview,
                binaryEditError = null,
                statusBanner = "تم التقاط العنصر (${bytes.size} بايت) — عدّل البيناري أو النص وطبّقه مباشرة"
            )
        }
        _activeOverlay.value = ActiveOverlay.BINARY_STUDIO
    }

    fun selectBinaryStudioTab(tab: BinaryStudioTab) {
        _binaryState.update { state ->
            val sliceEnd = minOf(state.workingBytes.size, state.pageOffsetBytes + state.pageSizeBytes)
            val currentChunk = if (state.pageOffsetBytes < sliceEnd) {
                state.workingBytes.copyOfRange(state.pageOffsetBytes, sliceEnd)
            } else ByteArray(0)
            state.copy(
                activeTab = tab,
                binaryEditDraft = if (state.isBinaryEditMode) state.binaryEditDraft else BinaryCodec.bytesToBinaryString(currentChunk),
                binaryEditPreviewText = if (state.isBinaryEditMode) state.binaryEditPreviewText else String(currentChunk, Charsets.UTF_8).take(400)
            )
        }
    }

    fun updateBinarySearchQuery(query: String) {
        _binaryState.update { it.copy(searchQuery = query) }
    }

    fun jumpToSearchMatch() {
        val state = _binaryState.value
        val q = state.searchQuery.trim()
        if (q.isEmpty()) return

        // Support searching either by plain text OR by binary bit string!
        val needleBytes = if (q.all { it == '0' || it == '1' || it == ' ' } && q.count { it == '0' || it == '1' } >= 8) {
            when (val decoded = BinaryCodec.decodeBinaryString(q)) {
                is BinaryDecodeResult.Success -> decoded.bytes
                is BinaryDecodeResult.Error -> BinaryCodec.textToUtf8Bytes(q)
            }
        } else {
            BinaryCodec.textToUtf8Bytes(q)
        }

        val hay = state.workingBytes
        val idx = indexOfBytes(hay, needleBytes)
        if (idx >= 0) {
            val alignedPage = (idx / state.pageSizeBytes) * state.pageSizeBytes
            _binaryState.update {
                it.copy(
                    pageOffsetBytes = alignedPage,
                    selectedByteIndex = idx,
                    statusBanner = "تم العثور على التطابق عند البايت ${BinaryCodec.formatOffset(idx)}"
                )
            }
        } else {
            _binaryState.update { it.copy(statusBanner = "لم يتم العثور على '$q' داخل بايتات الصفحة") }
        }
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || needle.size > haystack.size) return -1
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    fun nextBinaryPage() {
        _binaryState.update { state ->
            val next = state.pageOffsetBytes + state.pageSizeBytes
            if (next < state.workingBytes.size) {
                state.copy(pageOffsetBytes = next, isBinaryEditMode = false)
            } else state
        }
    }

    fun prevBinaryPage() {
        _binaryState.update { state ->
            val prev = (state.pageOffsetBytes - state.pageSizeBytes).coerceAtLeast(0)
            state.copy(pageOffsetBytes = prev, isBinaryEditMode = false)
        }
    }

    fun selectByteForInspection(globalByteIndex: Int) {
        _binaryState.update { it.copy(selectedByteIndex = globalByteIndex) }
    }

    fun flipBitAt(globalByteIndex: Int, bitIndexFromMsb: Int) {
        _binaryState.update { state ->
            val updatedBytes = BinaryCodec.flipBit(state.workingBytes, globalByteIndex, bitIndexFromMsb)
            val updatedText = String(updatedBytes, Charsets.UTF_8)
            val end = minOf(updatedBytes.size, state.pageOffsetBytes + state.pageSizeBytes)
            val slice = if (state.pageOffsetBytes < end) {
                updatedBytes.copyOfRange(state.pageOffsetBytes, end)
            } else ByteArray(0)
            state.copy(
                workingBytes = updatedBytes,
                workingText = updatedText,
                binaryEditDraft = if (state.sourceKind == BinarySourceKind.SELECTED_ELEMENT && updatedBytes.size <= 512) {
                    BinaryCodec.bytesToBinaryString(updatedBytes)
                } else state.binaryEditDraft,
                binaryEditPreviewText = if (state.sourceKind == BinarySourceKind.SELECTED_ELEMENT && updatedBytes.size <= 512) {
                    String(slice, Charsets.UTF_8).take(400)
                } else state.binaryEditPreviewText,
                statusBanner = "تم عكس البت #$bitIndexFromMsb في البايت ${BinaryCodec.formatOffset(globalByteIndex)}"
            )
        }
    }

    fun toggleBinaryEditMode(enable: Boolean) {
        _binaryState.update { state ->
            val chunk = if (state.sourceKind == BinarySourceKind.SELECTED_ELEMENT && state.workingBytes.size <= 512) {
                state.workingBytes
            } else {
                val end = minOf(state.workingBytes.size, state.pageOffsetBytes + state.pageSizeBytes)
                if (state.pageOffsetBytes < end) state.workingBytes.copyOfRange(state.pageOffsetBytes, end) else ByteArray(0)
            }
            state.copy(
                isBinaryEditMode = enable,
                binaryEditDraft = BinaryCodec.bytesToBinaryString(chunk),
                binaryEditPreviewText = String(chunk, Charsets.UTF_8).take(400),
                binaryEditError = null
            )
        }
    }

    fun updateBinaryDraft(draft: String) {
        when (val result = BinaryCodec.decodeBinaryString(draft)) {
            is BinaryDecodeResult.Success -> {
                _binaryState.update { state ->
                    val previewSlice = result.text.take(400)
                    if (state.sourceKind == BinarySourceKind.SELECTED_ELEMENT && state.workingBytes.size <= 512 && state.pageOffsetBytes == 0) {
                        state.copy(
                            binaryEditDraft = draft,
                            binaryEditPreviewText = previewSlice,
                            binaryEditError = null,
                            workingBytes = result.bytes,
                            workingText = result.text
                        )
                    } else {
                        // Patch the active slice inside full page bytes
                        val prefix = state.workingBytes.copyOfRange(0, state.pageOffsetBytes)
                        val oldSliceEnd = minOf(state.workingBytes.size, state.pageOffsetBytes + state.pageSizeBytes)
                        val suffix = state.workingBytes.copyOfRange(oldSliceEnd, state.workingBytes.size)
                        val merged = prefix + result.bytes + suffix
                        state.copy(
                            binaryEditDraft = draft,
                            binaryEditPreviewText = previewSlice,
                            binaryEditError = null,
                            workingBytes = merged,
                            workingText = String(merged, Charsets.UTF_8)
                        )
                    }
                }
            }
            is BinaryDecodeResult.Error -> {
                _binaryState.update {
                    it.copy(binaryEditDraft = draft, binaryEditError = result.messageAr)
                }
            }
        }
    }

    fun updateHtmlSourceText(newHtml: String) {
        val newBytes = BinaryCodec.textToUtf8Bytes(newHtml)
        _binaryState.update {
            it.copy(
                workingText = newHtml,
                workingBytes = newBytes,
                binaryEditError = null
            )
        }
    }

    fun applyBinaryEditsToLivePage() {
        val state = _binaryState.value
        val tab = activeTab.value
        if (state.binaryEditError != null) {
            showToast("صحّح أخطاء البيناري أولاً قبل التطبيق")
            return
        }

        if (state.sourceKind == BinarySourceKind.SELECTED_ELEMENT && state.selectedElementId != null) {
            _commands.tryEmit(
                WebViewCommand.ReplaceElementHtml(
                    tabId = tab.id,
                    elementId = state.selectedElementId,
                    newHtml = state.workingText
                )
            )
            _tabs.update { list ->
                list.map { if (it.id == tab.id) it.copy(isBinaryModified = true) else it }
            }
            _activeOverlay.value = ActiveOverlay.NONE
            showToast("تم تطبيق تعديلات البيناري على العنصر مباشرة")
        } else {
            val baseUrl = tab.url.ifBlank { "https://bitshield.local/sandbox" }
            _tabs.update { list ->
                list.map {
                    if (it.id == tab.id) {
                        it.copy(
                            isHome = false,
                            url = baseUrl,
                            isBinaryModified = true,
                            title = if (it.isHome) "صفحة معدلة بالبيناري" else "${it.title} • معدّل"
                        )
                    } else it
                }
            }
            _commands.tryEmit(WebViewCommand.LoadHtml(tab.id, baseUrl, state.workingText))
            _activeOverlay.value = ActiveOverlay.NONE
            showToast("تم حقن شيفرة البيناري في الموقع بنجاح")
        }
    }

    fun resetBinaryEditsToOriginal() {
        val tab = activeTab.value
        val original = _binaryState.value.originalHtml
        val bytes = BinaryCodec.textToUtf8Bytes(original)
        _binaryState.update {
            it.copy(
                workingBytes = bytes,
                workingText = original,
                binaryEditDraft = BinaryCodec.bytesToBinaryString(bytes.take(it.pageSizeBytes).toByteArray()),
                binaryEditError = null,
                statusBanner = "تمت استعادة الشيفرة الأصلية"
            )
        }
        if (!tab.isHome && tab.url.isNotBlank() && _binaryState.value.sourceKind != BinarySourceKind.SELECTED_ELEMENT) {
            _tabs.update { list ->
                list.map { if (it.id == tab.id) it.copy(isBinaryModified = false) else it }
            }
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
    }

    fun saveCurrentBinarySnapshot() {
        val state = _binaryState.value
        viewModelScope.launch {
            dao.insertSnapshot(
                BinarySnapshotEntity(
                    title = state.currentTitle.ifBlank { "صفحة بيناري" },
                    url = state.currentUrl,
                    htmlContent = state.workingText,
                    byteCount = state.workingBytes.size
                )
            )
            showToast("تم حفظ النسخة المعدلة في المحفوظات")
        }
    }

    // --- RSA / TLS Certificate Inspector & Local Editor ---
    fun openRsaInspector(customUrl: String? = null) {
        val tab = activeTab.value
        val rawTarget = customUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: tab.url.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: "https://duckduckgo.com"
        val target = if (!rawTarget.contains("://")) "https://$rawTarget" else rawTarget

        _activeOverlay.value = ActiveOverlay.RSA_INSPECTOR
        _rsaState.update {
            it.copy(
                isLoading = true,
                targetUrl = target,
                errorMessage = null,
                statusBanner = null
            )
        }
        viewModelScope.launch {
            val res = RsaCertificateInspector.inspectSite(target)
            res.onSuccess { report ->
                _rsaState.update {
                    it.copy(
                        isLoading = false,
                        targetUrl = report.url,
                        liveReport = report,
                        errorMessage = null,
                        editedSubject = report.subject,
                        editedIssuer = report.issuer,
                        editedExponent = report.publicExponent,
                        editedModulusHex = report.modulusHex,
                        editedKeyBits = report.keyBitSize,
                        hasLocalEditsApplied = false,
                        selectedCertificate = report.certificateChain.firstOrNull() ?: it.selectedCertificate,
                        statusBanner = "تم فحص شهادة RSA/TLS الحية للموقع (${report.host}) — ${report.certificateChain.size} شهادة في السلسلة"
                    )
                }
            }.onFailure { err ->
                _rsaState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "تعذر الاتصال لفحص شهادة RSA"
                    )
                }
            }
        }
    }

    fun updateRsaTargetUrl(url: String) {
        _rsaState.update { it.copy(targetUrl = url) }
    }

    fun updateRsaEditedFields(
        subject: String = _rsaState.value.editedSubject,
        issuer: String = _rsaState.value.editedIssuer,
        exponent: String = _rsaState.value.editedExponent,
        modulusHex: String = _rsaState.value.editedModulusHex,
        keyBits: Int = _rsaState.value.editedKeyBits
    ) {
        val detectedBits = RsaCertificateInspector.parseModulusBitLength(modulusHex) ?: keyBits
        _rsaState.update {
            it.copy(
                editedSubject = subject,
                editedIssuer = issuer,
                editedExponent = exponent,
                editedModulusHex = modulusHex,
                editedKeyBits = detectedBits
            )
        }
    }

    fun applyLocalRsaEdits() {
        val s = _rsaState.value
        val current = s.liveReport ?: return
        val updated = current.copy(
            subject = s.editedSubject.ifBlank { current.subject },
            issuer = s.editedIssuer.ifBlank { current.issuer },
            publicExponent = s.editedExponent.ifBlank { current.publicExponent },
            modulusHex = s.editedModulusHex.ifBlank { current.modulusHex },
            keyBitSize = s.editedKeyBits,
            isStrongRsa = s.editedKeyBits >= 2048,
            assessmentAr = "تم تطبيق التعديلات المحلية على بيانات RSA (${s.editedKeyBits}-bit)"
        )
        _rsaState.update {
            it.copy(
                liveReport = updated,
                hasLocalEditsApplied = true,
                statusBanner = "تم تحديث بيانات شهادة RSA محلياً بنجاح"
            )
        }
        showToast("تم تعديل بيانات RSA محلياً")
    }

    fun generateSandboxRsaKey(bits: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            val generated = RsaCertificateInspector.generateLocalRsaKey(bits)
            _rsaState.update {
                it.copy(
                    sandboxKey = generated,
                    editedModulusHex = generated.modulusHex,
                    editedExponent = generated.publicExponent,
                    editedKeyBits = generated.bitSize,
                    statusBanner = "تم توليد مفتاح RSA حقيقي جديد بحجم ${generated.bitSize} بت"
                )
            }
        }
    }

    fun updateSignatureTestMessage(msg: String) {
        _rsaState.update { it.copy(signatureTestMessage = msg) }
    }

    fun signTestMessageWithRsa() {
        val msg = _rsaState.value.signatureTestMessage
        if (msg.isBlank()) return
        val bits = if (_rsaState.value.editedKeyBits in listOf(1024, 2048)) _rsaState.value.editedKeyBits else 2048
        viewModelScope.launch(Dispatchers.Default) {
            val (hexSig, binSig) = RsaCertificateInspector.signSampleMessageWithLocalRsa(msg, bits)
            _rsaState.update {
                it.copy(
                    signatureHexResult = hexSig,
                    signatureBinaryResult = binSig,
                    statusBanner = "تم توقيع الرسالة بخوارزمية SHA256withRSA"
                )
            }
        }
    }

    fun openRsaCertificateInBinaryStudio() {
        val selected = _rsaState.value.selectedCertificate
        val report = _rsaState.value.liveReport
        val summary = when {
            selected != null -> RsaCertificateInspector.buildCertificateSummary(selected)
            report != null -> RsaCertificateInspector.buildEditableReportSummary(report)
            else -> return
        }
        val title = selected?.label ?: report?.host ?: "شهادة X.509"
        val url = report?.url ?: "cert://${selected?.sha256Fingerprint?.take(16).orEmpty()}"
        val bytes = BinaryCodec.textToUtf8Bytes(summary)
        _binaryState.value = BinaryStudioState(
            isLoading = false,
            sourceKind = BinarySourceKind.RAW_HTTP,
            activeTab = BinaryStudioTab.BINARY_STREAM,
            currentUrl = url,
            currentTitle = "شهادة • $title",
            originalHtml = summary,
            workingBytes = bytes,
            workingText = summary,
            binaryEditDraft = BinaryCodec.bytesToBinaryString(bytes.take(512).toByteArray()),
            statusBanner = "تم تحميل بيانات الشهادة في مختبر البيناري"
        )
        _activeOverlay.value = ActiveOverlay.BINARY_STUDIO
    }

    fun openCertificateInBinaryStudio(cert: InspectedCertificate) {
        val summary = RsaCertificateInspector.buildCertificateSummary(cert)
        val bytes = BinaryCodec.textToUtf8Bytes(summary)
        _binaryState.value = BinaryStudioState(
            isLoading = false,
            sourceKind = BinarySourceKind.RAW_HTTP,
            activeTab = BinaryStudioTab.BINARY_STREAM,
            currentUrl = "cert://${cert.label}",
            currentTitle = "شهادة • ${cert.label}",
            originalHtml = summary,
            workingBytes = bytes,
            workingText = summary,
            binaryEditDraft = BinaryCodec.bytesToBinaryString(bytes.take(512).toByteArray()),
            statusBanner = "تم تحميل الشهادة (${cert.label}) في مختبر البيناري"
        )
        _activeOverlay.value = ActiveOverlay.BINARY_STUDIO
    }

    fun selectInspectedCertificate(cert: InspectedCertificate) {
        _rsaState.update {
            it.copy(
                selectedCertificate = cert,
                editedSubject = cert.subject,
                editedIssuer = cert.issuer,
                editedExponent = cert.publicExponent,
                editedModulusHex = cert.modulusHex,
                editedKeyBits = if (cert.keyBitSize > 0) cert.keyBitSize else it.editedKeyBits,
                statusBanner = "تم عرض الشهادة: ${cert.label}"
            )
        }
    }

    fun importCertificatesFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val (fileName, bytesResult) = withContext(Dispatchers.IO) {
                val displayName = resolveUriDisplayName(app, uri) ?: "شهادة مستوردة"
                val readRes = runCatching {
                    val stream = app.contentResolver.openInputStream(uri)
                        ?: error("تعذر فتح ملف الشهادة المحدد")
                    stream.use { input ->
                        val maxBytes = 1_048_576
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(chunk)
                            if (read <= 0) break
                            total += read
                            require(total <= maxBytes) { "حجم الملف أكبر من الحد المسموح (1 MB)" }
                            buffer.write(chunk, 0, read)
                        }
                        buffer.toByteArray()
                    }
                }
                displayName to readRes
            }

            bytesResult.onFailure { err ->
                val msg = err.localizedMessage ?: "تعذر قراءة ملف الشهادة"
                _rsaState.update { it.copy(statusBanner = msg) }
                showToast(msg)
            }.onSuccess { bytes ->
                RsaCertificateInspector.parseCertificatesFromBytes(
                    bytes = bytes,
                    sourceLabel = fileName,
                    sourceType = CertificateSourceType.IMPORTED_FILE
                ).onFailure { err ->
                    val msg = err.localizedMessage ?: "ملف شهادة غير صالح"
                    _rsaState.update { it.copy(statusBanner = msg) }
                    showToast(msg)
                }.onSuccess { imported ->
                    mergeImportedCertificates(imported, "تم استيراد ${imported.size} شهادة من $fileName")
                }
            }
        }
    }

    fun importCertificateFromPemText(pemText: String, label: String = "شهادة PEM") {
        RsaCertificateInspector.parseCertificatesFromPemText(
            pemText = pemText,
            sourceLabel = label.ifBlank { "شهادة PEM" },
            sourceType = CertificateSourceType.PASTED_PEM
        ).onFailure { err ->
            val msg = err.localizedMessage ?: "نص شهادة PEM غير صالح"
            _rsaState.update { it.copy(statusBanner = msg) }
            showToast(msg)
        }.onSuccess { imported ->
            mergeImportedCertificates(imported, "تم استيراد ${imported.size} شهادة من نص PEM")
        }
    }

    private fun mergeImportedCertificates(
        newlyImported: List<InspectedCertificate>,
        bannerMessage: String
    ) {
        if (newlyImported.isEmpty()) return
        val first = newlyImported.first()
        _rsaState.update { state ->
            val existingFingerprints = state.importedCertificates.map { it.sha256Fingerprint }.toSet()
            val uniqueNew = newlyImported.filterNot { it.sha256Fingerprint in existingFingerprints }
            val updatedList = uniqueNew + state.importedCertificates
            state.copy(
                importedCertificates = updatedList,
                selectedCertificate = first,
                editedSubject = first.subject,
                editedIssuer = first.issuer,
                editedExponent = first.publicExponent,
                editedModulusHex = first.modulusHex,
                editedKeyBits = if (first.keyBitSize > 0) first.keyBitSize else state.editedKeyBits,
                statusBanner = bannerMessage
            )
        }
        showToast(bannerMessage)
    }

    fun removeImportedCertificate(certId: String) {
        _rsaState.update { state ->
            val updated = state.importedCertificates.filterNot { it.id == certId }
            val nextSelected = if (state.selectedCertificate?.id == certId) {
                updated.firstOrNull() ?: state.liveReport?.certificateChain?.firstOrNull()
            } else {
                state.selectedCertificate
            }
            state.copy(
                importedCertificates = updated,
                selectedCertificate = nextSelected,
                statusBanner = "تمت إزالة الشهادة من القائمة المستوردة"
            )
        }
    }

    fun exportCertificateToUri(uri: Uri, cert: InspectedCertificate, format: CertificateExportFormat) {
        viewModelScope.launch(Dispatchers.IO) {
            val payload = when (format) {
                CertificateExportFormat.PEM -> cert.pemText.toByteArray(Charsets.UTF_8)
                CertificateExportFormat.DER -> cert.rawEncodedBytes
            }
            val ok = runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload)
                } ?: error("تعذر فتح مسار الحفظ")
            }.isSuccess

            if (ok) {
                val msg = "تم تصدير الشهادة (${cert.label}) بصيغة ${format.extension.uppercase(Locale.US)}"
                _rsaState.update { it.copy(statusBanner = msg) }
                showToast(msg)
            } else {
                val msg = "تعذر تصدير ملف الشهادة"
                _rsaState.update { it.copy(statusBanner = msg) }
                showToast(msg)
            }
        }
    }

    fun exportCertificateChainToUri(uri: Uri, certs: List<InspectedCertificate>) {
        if (certs.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val pemBundle = RsaCertificateInspector.encodeChainToPem(certs).toByteArray(Charsets.UTF_8)
            val ok = runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pemBundle)
                } ?: error("تعذر فتح مسار الحفظ")
            }.isSuccess
            if (ok) {
                val msg = "تم تصدير سلسلة الشهادات (${certs.size} شهادة) بصيغة PEM"
                _rsaState.update { it.copy(statusBanner = msg) }
                showToast(msg)
            } else {
                showToast("تعذر تصدير سلسلة الشهادات")
            }
        }
    }

    private fun resolveUriDisplayName(app: Application, uri: Uri): String? {
        return runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            } ?: uri.lastPathSegment?.substringAfterLast('/')
        }.getOrNull()
    }

    // --- Website Image Extractor & Replacer ---
    fun openImageReplacer() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً لتغيير الصور داخله")
            return
        }
        _activeOverlay.value = ActiveOverlay.IMAGE_REPLACER
        _imageState.update {
            it.copy(
                isLoading = true,
                isPickingOnPage = false,
                statusBanner = null
            )
        }
        _commands.tryEmit(WebViewCommand.ExtractPageImages(tab.id))
    }

    fun onPageImagesExtracted(jsonString: String) {
        val list = runCatching {
            val arr = JSONArray(jsonString)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                PageImageItem(
                    index = i,
                    bsImgId = obj.optString("id"),
                    src = obj.optString("src"),
                    alt = obj.optString("alt").ifBlank { "صورة #${i + 1}" },
                    width = obj.optInt("width", 0),
                    height = obj.optInt("height", 0)
                )
            }
        }.getOrElse { emptyList() }

        _imageState.update { state ->
            state.copy(
                isLoading = false,
                images = list,
                selectedImage = state.selectedImage?.let { prev ->
                    list.firstOrNull { it.bsImgId == prev.bsImgId }
                } ?: list.firstOrNull(),
                statusBanner = if (list.isEmpty()) {
                    "لم يتم العثور على وسوم <img> ظاهرة في هذه الصفحة"
                } else {
                    "تم رصد ${list.size} صورة داخل الموقع"
                }
            )
        }
    }

    fun startOnPageImagePicker() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً")
            return
        }
        _activeOverlay.value = ActiveOverlay.NONE
        _imageState.update { it.copy(isPickingOnPage = true) }
        _commands.tryEmit(WebViewCommand.EnableImagePicker(tab.id, true))
    }

    fun cancelOnPageImagePicker() {
        val tab = activeTab.value
        _imageState.update { it.copy(isPickingOnPage = false) }
        _commands.tryEmit(WebViewCommand.EnableImagePicker(tab.id, false))
    }

    fun onPageImagePicked(imgId: String, src: String, alt: String) {
        val picked = PageImageItem(
            index = 0,
            bsImgId = imgId,
            src = src,
            alt = alt.ifBlank { "صورة محددة من الصفحة" },
            width = 0,
            height = 0
        )
        _imageState.update { state ->
            val merged = (listOf(picked) + state.images.filterNot { it.bsImgId == imgId })
            state.copy(
                isPickingOnPage = false,
                isLoading = false,
                images = merged,
                selectedImage = picked,
                statusBanner = "تم التقاط الصورة من الموقع — اختر صورة بديلة أو أدخل رابطاً"
            )
        }
        _activeOverlay.value = ActiveOverlay.IMAGE_REPLACER
    }

    fun selectImageItem(item: PageImageItem) {
        _imageState.update { it.copy(selectedImage = item) }
    }

    fun updateReplacementImageUrl(url: String) {
        _imageState.update {
            it.copy(
                replacementUrlInput = url,
                replacementDataUriPreview = null
            )
        }
    }

    fun loadLocalPhotoForReplacement(uri: Uri) {
        viewModelScope.launch {
            val dataUri = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    val maxDim = 900
                    var sample = 1
                    while ((bounds.outWidth / sample) > maxDim * 2 || (bounds.outHeight / sample) > maxDim * 2) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                    }
                    val rawBmp = resolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: return@runCatching null

                    val scale = minOf(1f, maxDim.toFloat() / maxOf(rawBmp.width, rawBmp.height).coerceAtLeast(1))
                    val targetBmp = if (scale < 1f) {
                        Bitmap.createScaledBitmap(
                            rawBmp,
                            (rawBmp.width * scale).toInt().coerceAtLeast(1),
                            (rawBmp.height * scale).toInt().coerceAtLeast(1),
                            true
                        ).also {
                            if (it !== rawBmp) rawBmp.recycle()
                        }
                    } else rawBmp

                    val baos = ByteArrayOutputStream()
                    targetBmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    targetBmp.recycle()
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    "data:image/jpeg;base64,$b64"
                }.getOrNull()
            }

            if (dataUri != null) {
                _imageState.update {
                    it.copy(
                        replacementDataUriPreview = dataUri,
                        replacementUrlInput = "",
                        statusBanner = "تم تجهيز الصورة المختارة من جهازك — اضغط استبدال للتطبيق"
                    )
                }
            } else {
                showToast("تعذر قراءة الصورة المختارة")
            }
        }
    }

    fun applyImageReplacement() {
        val state = _imageState.value
        val selected = state.selectedImage
        val newSrc = state.replacementDataUriPreview?.takeIf { it.isNotBlank() }
            ?: state.replacementUrlInput.trim().takeIf { it.isNotBlank() }

        if (selected == null || newSrc == null) {
            showToast("اختر صورة من الموقع ثم حدد الصورة البديلة")
            return
        }

        val tab = activeTab.value
        _commands.tryEmit(WebViewCommand.ReplaceImageOnPage(tab.id, selected.bsImgId, newSrc))
        _tabs.update { list ->
            list.map { if (it.id == tab.id) it.copy(isBinaryModified = true) else it }
        }
        _imageState.update {
            it.copy(
                replacedCount = it.replacedCount + 1,
                statusBanner = "تم تغيير الصورة داخل الموقع بنجاح!"
            )
        }
        _activeOverlay.value = ActiveOverlay.NONE
        showToast("تم استبدال الصورة داخل الموقع")
    }

    // --- Source Code Viewer & Editor ---
    fun openSourceViewer() {
        val tab = activeTab.value
        _activeOverlay.value = ActiveOverlay.SOURCE_VIEWER
        if (tab.isHome || tab.url.isBlank()) {
            val sampleHtml = """
                <!DOCTYPE html>
                <html lang="ar" dir="rtl">
                <head>
                  <meta charset="UTF-8">
                  <title>صفحة السورس التجريبية</title>
                  <style>
                    body { background: #0d1117; color: #f0f6fc; font-family: sans-serif; padding: 24px; }
                    h1 { color: #de5833; }
                  </style>
                </head>
                <body>
                  <h1>عارض ومحرر السورس كود</h1>
                  <p>افتح أي موقع ويب أو عدّل هذا السورس واحفظه أو انسخه مباشرة.</p>
                </body>
                </html>
            """.trimIndent()
            _sourceState.value = SourceViewerState(
                isLoading = false,
                sourceKind = SourceKind.LIVE_DOM,
                currentUrl = "about:bitshield-source",
                currentTitle = "سورس تجريبي",
                originalSource = sampleHtml,
                workingSource = sampleHtml,
                statusBanner = "لا يوجد موقع مفتوح — تم تحميل قالب HTML جاهز للتعديل"
            )
        } else {
            _sourceState.update {
                it.copy(
                    isLoading = true,
                    sourceKind = SourceKind.LIVE_DOM,
                    currentUrl = tab.url,
                    currentTitle = tab.title,
                    statusBanner = null
                )
            }
            _commands.tryEmit(WebViewCommand.ExtractDom(tab.id))
        }
    }

    fun switchSourceKind(kind: SourceKind) {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        when (kind) {
            SourceKind.LIVE_DOM -> {
                _sourceState.update { it.copy(isLoading = true, sourceKind = SourceKind.LIVE_DOM) }
                _commands.tryEmit(WebViewCommand.ExtractDom(tab.id))
            }
            SourceKind.RAW_HTTP -> {
                _sourceState.update { it.copy(isLoading = true, sourceKind = SourceKind.RAW_HTTP) }
                viewModelScope.launch {
                    rawFetcher.fetchRaw(tab.url).onSuccess { raw ->
                        _sourceState.update {
                            it.copy(
                                isLoading = false,
                                sourceKind = SourceKind.RAW_HTTP,
                                originalSource = raw.decodedText,
                                workingSource = raw.decodedText,
                                statusBanner = "سورس HTTP الخام • رمز ${raw.statusCode} • ${raw.decodedText.lines().size} سطر"
                            )
                        }
                    }.onFailure { err ->
                        _sourceState.update {
                            it.copy(
                                isLoading = false,
                                statusBanner = "تعذر جلب السورس الخام: ${err.localizedMessage ?: "خطأ"}"
                            )
                        }
                    }
                }
            }
        }
    }

    fun updateWorkingSource(newText: String) {
        _sourceState.update { it.copy(workingSource = newText) }
    }

    fun toggleSourceEditMode(edit: Boolean) {
        _sourceState.update { it.copy(isEditMode = edit) }
    }

    fun toggleSourceWordWrap() {
        _sourceState.update { it.copy(wordWrap = !it.wordWrap) }
    }

    fun toggleSourceFindReplaceBar() {
        _sourceState.update { it.copy(showFindReplaceBar = !it.showFindReplaceBar) }
    }

    fun updateSourceSearchQuery(q: String) {
        _sourceState.update { it.copy(searchQuery = q) }
    }

    fun updateSourceReplaceQuery(q: String) {
        _sourceState.update { it.copy(replaceQuery = q) }
    }

    fun replaceAllInSource() {
        val state = _sourceState.value
        val q = state.searchQuery
        if (q.isEmpty()) return
        val count = state.workingSource.split(q).size - 1
        if (count <= 0) {
            showToast("لم يتم العثور على النص المطلوب")
            return
        }
        val replaced = state.workingSource.replace(q, state.replaceQuery)
        _sourceState.update {
            it.copy(
                workingSource = replaced,
                isEditMode = true,
                statusBanner = "تم استبدال $count تطابق في السورس كود"
            )
        }
    }

    fun formatWorkingSourceHtml() {
        val currentSource = _sourceState.value.workingSource
        if (currentSource.length > 500_000) {
            showToast("الكود كبير جداً للتنسيق الفوري — استخدم البحث أو مختبر البيناري")
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val formatted = HtmlSourceFormatter.formatReadableHtml(currentSource)
            val lineCount = formatted.count { it == '\n' } + if (formatted.isEmpty()) 0 else 1
            _sourceState.update {
                it.copy(
                    workingSource = formatted,
                    statusBanner = "تم تنسيق وترتيب وسوم HTML ($lineCount سطر)"
                )
            }
        }
    }

    fun pasteIntoSource(pastedText: String, replaceAll: Boolean) {
        if (pastedText.isEmpty()) {
            showToast("الحافظة فارغة")
            return
        }
        _sourceState.update { state ->
            val next = if (replaceAll || state.workingSource.isBlank()) {
                pastedText
            } else {
                state.workingSource + "\n" + pastedText
            }
            state.copy(
                workingSource = next,
                isEditMode = true,
                statusBanner = if (replaceAll) "تم لصق الكود واستبدال السورس" else "تم لصق الكود في نهاية السورس"
            )
        }
        showToast("تم اللصق بنجاح")
    }

    fun notifySourceCopied() {
        showToast("تم نسخ السورس كود إلى الحافظة")
    }

    fun resetWorkingSourceToOriginal() {
        _sourceState.update {
            it.copy(
                workingSource = it.originalSource,
                statusBanner = "تمت استعادة السورس كود الأصلي"
            )
        }
    }

    fun saveWorkingSourceSnapshot() {
        val state = _sourceState.value
        val bytes = BinaryCodec.textToUtf8Bytes(state.workingSource)
        viewModelScope.launch {
            dao.insertSnapshot(
                BinarySnapshotEntity(
                    title = (state.currentTitle.ifBlank { "سورس HTML" }) + " • Source",
                    url = state.currentUrl,
                    htmlContent = state.workingSource,
                    byteCount = bytes.size
                )
            )
            showToast("تم حفظ السورس كود في المحفوظات")
        }
    }

    fun exportWorkingSourceToUri(uri: Uri) {
        val text = _sourceState.value.workingSource
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            if (ok) {
                showToast("تم حفظ ملف HTML على جهازك بنجاح")
            } else {
                showToast("تعذر حفظ الملف")
            }
        }
    }

    fun applyWorkingSourceToLivePage() {
        val state = _sourceState.value
        val tab = activeTab.value
        val baseUrl = tab.url.ifBlank { "https://bitshield.local/source" }
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) {
                    it.copy(
                        isHome = false,
                        url = baseUrl,
                        isBinaryModified = true,
                        title = if (it.isHome) "صفحة معدلة (Source)" else "${it.title} • معدّل"
                    )
                } else it
            }
        }
        _commands.tryEmit(WebViewCommand.LoadHtml(tab.id, baseUrl, state.workingSource))
        _activeOverlay.value = ActiveOverlay.NONE
        showToast("تم تطبيق السورس كود المعدل على الصفحة")
    }

    fun openCurrentSourceInBinaryStudio() {
        val state = _sourceState.value
        val bytes = BinaryCodec.textToUtf8Bytes(state.workingSource)
        _binaryState.value = BinaryStudioState(
            isLoading = false,
            sourceKind = BinarySourceKind.LIVE_DOM,
            activeTab = BinaryStudioTab.BINARY_STREAM,
            currentUrl = state.currentUrl,
            currentTitle = state.currentTitle,
            originalHtml = state.originalSource,
            workingBytes = bytes,
            workingText = state.workingSource,
            binaryEditDraft = BinaryCodec.bytesToBinaryString(bytes.take(512).toByteArray()),
            statusBanner = "تم فتح السورس في مختبر البيناري (${BinaryCodec.formatByteSize(bytes.size)})"
        )
        _activeOverlay.value = ActiveOverlay.BINARY_STUDIO
    }

    // --- Webmaster Suite & Privileges ---
    private fun nowTimeLabel(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    fun setWebmasterModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWebmasterModeEnabled(enabled)
            _webmasterState.update {
                it.copy(
                    statusBanner = if (enabled) {
                        "تم تفعيل وضع الويب ماستر — كافة الصلاحيات وأدوات المطور مفتوحة الآن"
                    } else {
                        "تم إيقاف وضع الويب ماستر"
                    }
                )
            }
            showToast(
                if (enabled) "تم تفعيل وضع الويب ماستر بجميع الصلاحيات"
                else "تم إيقاف وضع الويب ماستر"
            )
            if (enabled && _activeOverlay.value == ActiveOverlay.WEBMASTER_SUITE) {
                refreshWebmasterActivePageData()
            }
        }
    }

    fun setUserAgentMode(mode: UserAgentMode) {
        viewModelScope.launch {
            prefsRepo.setUserAgentMode(mode)
            val tab = activeTab.value
            if (!tab.isHome && tab.url.isNotBlank()) {
                _commands.tryEmit(WebViewCommand.Reload(tab.id))
            }
            showToast("تم تغيير وكيل المتصفح إلى ${mode.displayNameAr}")
        }
    }

    fun openWebmasterSuite(initialTab: WebmasterTab? = null) {
        _activeOverlay.value = ActiveOverlay.WEBMASTER_SUITE
        if (initialTab != null) {
            _webmasterState.update { it.copy(activeTab = initialTab) }
        }
        if (privacySettings.value.webmasterModeEnabled) {
            refreshWebmasterActivePageData()
        }
    }

    fun selectWebmasterTab(tab: WebmasterTab) {
        _webmasterState.update { it.copy(activeTab = tab) }
        if (privacySettings.value.webmasterModeEnabled) {
            when (tab) {
                WebmasterTab.STORAGE -> refreshSiteStorage()
                WebmasterTab.SEO_AUDIT -> runSeoAudit()
                else -> Unit
            }
        }
    }

    fun refreshWebmasterActivePageData() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            _webmasterState.update {
                it.copy(
                    cookiesString = "",
                    localStorageItems = emptyList(),
                    sessionStorageItems = emptyList(),
                    statusBanner = "افتح أي موقع ويب لاستخدام أدوات الفحص والتخزين على الصفحة الحية"
                )
            }
            return
        }
        refreshSiteStorage()
        runSeoAudit()
    }

    fun updateWebmasterJsInput(js: String) {
        _webmasterState.update { it.copy(jsInput = js) }
    }

    fun executeWebmasterJs(customScript: String? = null) {
        if (!privacySettings.value.webmasterModeEnabled) {
            showToast("فعّل وضع الويب ماستر أولاً")
            return
        }
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً لتنفيذ JavaScript عليه")
            return
        }
        val script = (customScript ?: _webmasterState.value.jsInput).trim()
        if (script.isEmpty()) return
        _webmasterState.update {
            it.copy(
                consoleLogs = (listOf(
                    ConsoleLogEntry(
                        level = ConsoleSeverity.DEBUG,
                        message = "> $script",
                        sourceLine = "Webmaster Console",
                        timestampLabel = nowTimeLabel()
                    )
                ) + it.consoleLogs).take(200)
            )
        }
        _commands.tryEmit(WebViewCommand.RunWebmasterJs(tab.id, script))
    }

    fun onWebmasterJsResult(result: String) {
        _webmasterState.update {
            it.copy(
                lastJsResult = result,
                consoleLogs = (listOf(
                    ConsoleLogEntry(
                        level = ConsoleSeverity.LOG,
                        message = "< $result",
                        sourceLine = "Result",
                        timestampLabel = nowTimeLabel()
                    )
                ) + it.consoleLogs).take(200)
            )
        }
    }

    fun onWebmasterConsoleMessage(tabId: String, level: ConsoleSeverity, message: String, sourceLine: String) {
        if (tabId != activeTab.value.id) return
        _webmasterState.update {
            it.copy(
                consoleLogs = (listOf(
                    ConsoleLogEntry(
                        level = level,
                        message = message,
                        sourceLine = sourceLine,
                        timestampLabel = nowTimeLabel()
                    )
                ) + it.consoleLogs).take(200)
            )
        }
    }

    fun clearConsoleLogs() {
        _webmasterState.update { it.copy(consoleLogs = emptyList(), lastJsResult = null) }
    }

    fun onWebmasterNetworkRequest(
        tabId: String,
        url: String,
        method: String,
        isMainFrame: Boolean,
        isBlocked: Boolean,
        blockedCategory: String?
    ) {
        if (tabId != activeTab.value.id) return
        _webmasterState.update {
            it.copy(
                networkLogs = (listOf(
                    NetworkRequestEntry(
                        url = url,
                        method = method,
                        isMainFrame = isMainFrame,
                        isBlocked = isBlocked,
                        blockedCategory = blockedCategory,
                        timestampLabel = nowTimeLabel()
                    )
                ) + it.networkLogs).take(250)
            )
        }
    }

    fun toggleNetworkBlockedOnly() {
        _webmasterState.update { it.copy(networkShowBlockedOnly = !it.networkShowBlockedOnly) }
    }

    fun clearNetworkLogs() {
        _webmasterState.update { it.copy(networkLogs = emptyList()) }
    }

    fun toggleDesignModePrivilege() {
        if (!privacySettings.value.webmasterModeEnabled) return
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً")
            return
        }
        val next = !_webmasterState.value.designModeEnabled
        val modeStr = if (next) "on" else "off"
        _webmasterState.update {
            it.copy(
                designModeEnabled = next,
                statusBanner = if (next) "وضع التحرير الحر (designMode) مفعّل — انقر على أي نص في الصفحة لتعديله" else "تم إيقاف وضع التحرير الحر"
            )
        }
        _commands.tryEmit(
            WebViewCommand.RunWebmasterJs(tab.id, "document.designMode = '$modeStr'; 'designMode=' + document.designMode;")
        )
        showToast(if (next) "تم تفعيل التحرير المباشر للنصوص داخل الموقع" else "تم إيقاف التحرير المباشر")
    }

    fun toggleDomOutlinerPrivilege() {
        if (!privacySettings.value.webmasterModeEnabled) return
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً")
            return
        }
        val next = !_webmasterState.value.outlineModeEnabled
        val script = if (next) {
            """
            (function(){
              var s = document.getElementById('__bs_wm_outline') || document.createElement('style');
              s.id = '__bs_wm_outline';
              s.textContent = '* { outline: 1px solid rgba(34, 211, 238, 0.55) !important; }';
              document.head.appendChild(s);
              return 'DOM Outline ON';
            })();
            """.trimIndent()
        } else {
            "(function(){ var s = document.getElementById('__bs_wm_outline'); if (s) s.remove(); return 'DOM Outline OFF'; })();"
        }
        _webmasterState.update { it.copy(outlineModeEnabled = next) }
        _commands.tryEmit(WebViewCommand.RunWebmasterJs(tab.id, script))
    }

    fun toggleCopyUnlockPrivilege() {
        if (!privacySettings.value.webmasterModeEnabled) return
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً")
            return
        }
        val next = !_webmasterState.value.copyUnlockEnabled
        val script = if (next) {
            """
            (function(){
              var s = document.getElementById('__bs_wm_copy') || document.createElement('style');
              s.id = '__bs_wm_copy';
              s.textContent = '* { user-select: text !important; -webkit-user-select: text !important; }';
              document.head.appendChild(s);
              ['copy','cut','contextmenu','selectstart'].forEach(function(ev){
                document.addEventListener(ev, function(e){ e.stopPropagation(); }, true);
              });
              return 'Selection & Copy Unlocked';
            })();
            """.trimIndent()
        } else {
            "(function(){ var s = document.getElementById('__bs_wm_copy'); if (s) s.remove(); return 'Copy Unlock OFF'; })();"
        }
        _webmasterState.update { it.copy(copyUnlockEnabled = next) }
        _commands.tryEmit(WebViewCommand.RunWebmasterJs(tab.id, script))
        showToast(if (next) "تم تمكين النسخ والتحديد على الصفحة" else "تمت إعادة التحديد للوضع الافتراضي")
    }

    fun removeOverlaysPrivilege() {
        if (!privacySettings.value.webmasterModeEnabled) return
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) {
            showToast("افتح موقعاً أولاً")
            return
        }
        val script = """
            (function(){
              var removed = 0;
              document.querySelectorAll('*').forEach(function(el){
                var st = window.getComputedStyle(el);
                if ((st.position === 'fixed' || st.position === 'sticky') && parseInt(st.zIndex || '0', 10) >= 900) {
                  el.style.setProperty('display', 'none', 'important');
                  removed++;
                }
              });
              document.documentElement.style.setProperty('overflow', 'auto', 'important');
              if (document.body) { document.body.style.setProperty('overflow', 'auto', 'important'); }
              return 'Overlays hidden: ' + removed;
            })();
        """.trimIndent()
        _commands.tryEmit(WebViewCommand.RunWebmasterJs(tab.id, script))
        showToast("تم تنظيف النوافذ المنبثقة وفتح التمرير")
    }

    fun refreshSiteStorage() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        val cookies = runCatching { CookieManager.getInstance().getCookie(tab.url).orEmpty() }.getOrElse { "" }
        _webmasterState.update { it.copy(cookiesString = cookies) }
        _commands.tryEmit(WebViewCommand.InspectSiteStorage(tab.id))
    }

    fun onWebmasterStorageExtracted(json: String) {
        val parsed = WebmasterDataParser.parseStorageJson(json)
        _webmasterState.update {
            it.copy(
                localStorageItems = parsed.localItems,
                sessionStorageItems = parsed.sessionItems
            )
        }
    }

    fun setStorageItem(isLocalStorage: Boolean, key: String, value: String) {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank() || key.isBlank()) return
        _commands.tryEmit(WebViewCommand.SetSiteStorageItem(tab.id, isLocalStorage, key.trim(), value))
        showToast("تم تحديث قيمة التخزين")
    }

    fun removeStorageItem(isLocalStorage: Boolean, key: String) {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        _commands.tryEmit(WebViewCommand.RemoveSiteStorageItem(tab.id, isLocalStorage, key))
        showToast("تم حذف المفتاح $key")
    }

    fun setCookieForCurrentSite(cookieHeaderLine: String) {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank() || cookieHeaderLine.isBlank()) return
        CookieManager.getInstance().setCookie(tab.url, cookieHeaderLine.trim())
        CookieManager.getInstance().flush()
        refreshSiteStorage()
        showToast("تم حقن ملف تعريف الارتباط (Cookie)")
    }

    fun clearCurrentSiteCookies() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        val existing = CookieManager.getInstance().getCookie(tab.url).orEmpty()
        existing.split(";").forEach { pair ->
            val name = pair.substringBefore("=").trim()
            if (name.isNotEmpty()) {
                CookieManager.getInstance().setCookie(tab.url, "$name=; Max-Age=0")
            }
        }
        CookieManager.getInstance().flush()
        refreshSiteStorage()
        showToast("تم مسح كوكيز هذا الموقع")
    }

    fun runSeoAudit() {
        val tab = activeTab.value
        if (tab.isHome || tab.url.isBlank()) return
        _webmasterState.update { it.copy(isLoading = true) }
        _commands.tryEmit(WebViewCommand.RunSeoAudit(tab.id))
    }

    fun onWebmasterSeoExtracted(json: String) {
        val report = WebmasterDataParser.parseSeoAuditJson(json)
        _webmasterState.update {
            it.copy(
                isLoading = false,
                seoReport = report,
                statusBanner = if (report != null) "تم تحليل بنية الصفحة ووسوم SEO" else it.statusBanner
            )
        }
    }

    // --- Privacy Settings Actions ---
    fun setTrackerBlocking(enabled: Boolean) = viewModelScope.launch { prefsRepo.setTrackerBlocking(enabled) }
    fun setHttpsUpgrade(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHttpsUpgrade(enabled) }
    fun setBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch { prefsRepo.setBlockThirdPartyCookies(enabled) }
    fun setGpcEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setGpcEnabled(enabled) }
    fun setJavascriptEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setJavascriptEnabled(enabled) }
    fun setDarkModeEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDarkModeEnabled(enabled) }
    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { prefsRepo.setSearchEngine(engine) }

    fun setAdBlockingEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAdBlockingEnabled(enabled)
        val tab = activeTab.value
        if (!tab.isHome && tab.url.isNotBlank()) {
            _commands.tryEmit(WebViewCommand.Reload(tab.id))
        }
        showToast(if (enabled) "تم تفعيل حاجب الإعلانات والنوافذ المنبثقة" else "تم إيقاف حاجب الإعلانات")
    }

    fun setStealthModeEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setStealthModeEnabled(enabled)
        val tab = activeTab.value
        if (enabled) {
            _commands.tryEmit(WebViewCommand.ClearStealthSession(tab.id))
            if (!tab.isHome && tab.url.isNotBlank()) {
                _commands.tryEmit(WebViewCommand.Reload(tab.id))
            }
            showToast("تم تفعيل وضع التخفي ومنع البصمة بنجاح")
        } else {
            showToast("تم إيقاف وضع التخفي")
        }
    }

    // --- Secure DNS-over-HTTPS (DoH) & Live Latency Check ---
    fun openDohSettings() {
        _activeOverlay.value = ActiveOverlay.DOH_SETTINGS
        val tabHost = activeTab.value.takeIf { !it.isHome && it.url.isNotBlank() }?.let {
            runCatching { Uri.parse(it.url).host }.getOrNull()
        }
        if (!tabHost.isNullOrBlank()) {
            _dohState.update { it.copy(testDomain = tabHost) }
        }
        if (_dohState.value.resultsByProvider.isEmpty() && !_dohState.value.isCheckingAll) {
            runDohLatencyBenchmark()
        }
    }

    fun setDohProvider(provider: DohProvider) = viewModelScope.launch {
        prefsRepo.setDohProvider(provider)
        showToast("تم تعيين مزود DoH: ${provider.displayNameAr}")
        probeSingleDohProvider(provider)
    }

    fun updateDohTestDomain(domain: String) {
        _dohState.update { it.copy(testDomain = domain) }
    }

    fun probeSingleDohProvider(provider: DohProvider) {
        val domain = DohResolver.normalizeDomainInput(_dohState.value.testDomain)
        viewModelScope.launch {
            _dohState.update { it.copy(checkingProvider = provider) }
            val result = DohResolver.probeProvider(provider, domain)
            _dohState.update { state ->
                val updatedMap = state.resultsByProvider + (provider to result)
                val fastest = updatedMap.values
                    .filter { it.isSuccess && it.latencyMs != null && it.provider != DohProvider.SYSTEM }
                    .minByOrNull { it.latencyMs ?: Long.MAX_VALUE }
                    ?.provider
                state.copy(
                    checkingProvider = null,
                    resultsByProvider = updatedMap,
                    fastestProvider = fastest,
                    lastCheckedTime = nowTimeLabel(),
                    statusBanner = if (result.isSuccess) {
                        "${provider.shortName}: ${result.latencyMs} ms • IP: ${result.resolvedIps.firstOrNull() ?: "—"}"
                    } else {
                        "${provider.shortName}: ${result.errorMessage ?: "فشل الفحص"}"
                    }
                )
            }
        }
    }

    fun runDohLatencyBenchmark() {
        val domain = DohResolver.normalizeDomainInput(_dohState.value.testDomain)
        viewModelScope.launch {
            _dohState.update {
                it.copy(
                    isCheckingAll = true,
                    testDomain = domain,
                    statusBanner = "جاري قياس زمن الاستجابة الحي لخوادم Cloudflare و Google و Quad9..."
                )
            }
            val results = DohResolver.benchmarkAllProviders(domain)
            val updatedMap = _dohState.value.resultsByProvider.toMutableMap()
            results.forEach { updatedMap[it.provider] = it }
            val fastest = results
                .filter { it.isSuccess && it.latencyMs != null }
                .minByOrNull { it.latencyMs ?: Long.MAX_VALUE }
            _dohState.update {
                it.copy(
                    isCheckingAll = false,
                    resultsByProvider = updatedMap,
                    fastestProvider = fastest?.provider,
                    lastCheckedTime = nowTimeLabel(),
                    statusBanner = if (fastest != null) {
                        "الأسرع الآن: ${fastest.provider.displayNameAr} (${fastest.latencyMs} ms)"
                    } else {
                        "تعذر الوصول إلى خوادم DoH — تحقق من اتصال الإنترنت"
                    }
                )
            }
        }
    }
}
