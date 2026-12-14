package com.example.ui.browser

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Message
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.local.PrivacySettings
import com.example.data.local.SystemWebViewSettings
import com.example.data.local.UserAgentMode
import com.example.data.local.WebViewCacheOption
import com.example.data.local.WebViewRendererPriorityOption
import com.example.data.local.WebViewRenderingOption
import com.example.data.privacy.StealthScripts
import com.example.data.privacy.TrackerBlocker
import com.example.data.privacy.TrackerMatch
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject
import java.io.ByteArrayInputStream

class PooledWebViewEntry(
    val webView: WebView,
    val defaultUserAgent: String?,
    var lastJavaScriptEnabled: Boolean? = null,
    var lastStealthMode: Boolean? = null,
    var lastDarkMode: Boolean? = null,
    var lastUserAgentMode: UserAgentMode? = null,
    var lastThirdPartyCookiesAllowed: Boolean? = null,
    var lastWebViewSettings: SystemWebViewSettings? = null,
    var isPaused: Boolean = false
)

class WebViewPool {
    private val map = mutableMapOf<String, PooledWebViewEntry>()
    private val pendingLoadUrls = mutableMapOf<String, String>()
    private val pendingLoadHtml = mutableMapOf<String, Pair<String, String>>()
    private val pendingCreateTabs = mutableSetOf<String>()
    private val autoLoadedTabUrls = mutableMapOf<String, Pair<String, Long>>()

    fun getOrCreateEntry(
        tabId: String,
        context: Context,
        factory: (Context) -> WebView
    ): Pair<PooledWebViewEntry, Boolean> {
        map[tabId]?.let { return it to false }
        val wv = factory(context)
        val defaultUa = runCatching { wv.settings.userAgentString }.getOrNull()
        val entry = PooledWebViewEntry(webView = wv, defaultUserAgent = defaultUa)
        map[tabId] = entry
        return entry to true
    }

    fun get(tabId: String): WebView? = map[tabId]?.webView

    fun count(): Int = map.size

    fun anyWebView(): WebView? = map.values.firstOrNull()?.webView

    fun tryStartCreate(tabId: String): Boolean = pendingCreateTabs.add(tabId)

    fun finishCreate(tabId: String) {
        pendingCreateTabs.remove(tabId)
    }

    fun queuePendingUrl(tabId: String, url: String) {
        pendingLoadHtml.remove(tabId)
        pendingLoadUrls[tabId] = url
    }

    fun takePendingUrl(tabId: String): String? = pendingLoadUrls.remove(tabId)

    fun queuePendingHtml(tabId: String, baseUrl: String, html: String) {
        pendingLoadUrls.remove(tabId)
        pendingLoadHtml[tabId] = baseUrl to html
    }

    fun takePendingHtml(tabId: String): Pair<String, String>? = pendingLoadHtml.remove(tabId)

    fun recordAutoLoadedUrl(tabId: String, url: String) {
        autoLoadedTabUrls[tabId] = url to SystemClock.uptimeMillis()
    }

    fun consumeAutoLoadedUrlIfRecent(tabId: String, url: String): Boolean {
        val recorded = autoLoadedTabUrls.remove(tabId) ?: return false
        return recorded.first == url && (SystemClock.uptimeMillis() - recorded.second) < 300L
    }

    fun updateActiveVisibility(activeTabId: String, isVisible: Boolean) {
        map.forEach { (id, entry) ->
            val shouldBePaused = !isVisible || id != activeTabId
            if (shouldBePaused && !entry.isPaused) {
                runCatching { entry.webView.onPause() }
                entry.isPaused = true
            } else if (!shouldBePaused && entry.isPaused) {
                runCatching { entry.webView.onResume() }
                entry.isPaused = false
            }
        }
    }

    private fun safelyDestroyWebView(wv: WebView, clearPersistentData: Boolean) {
        runCatching {
            wv.stopLoading()
            wv.onPause()
            wv.webChromeClient = null
            wv.webViewClient = WebViewClient()
            wv.removeJavascriptInterface("BitShieldBridge")
            (wv.parent as? ViewGroup)?.removeView(wv)
            if (clearPersistentData) {
                wv.clearHistory()
                wv.clearCache(true)
                wv.clearFormData()
            }
            wv.loadUrl("about:blank")
            wv.destroy()
        }
    }

    fun destroyTab(tabId: String) {
        pendingCreateTabs.remove(tabId)
        pendingLoadUrls.remove(tabId)
        pendingLoadHtml.remove(tabId)
        autoLoadedTabUrls.remove(tabId)
        map.remove(tabId)?.webView?.let { wv ->
            safelyDestroyWebView(wv, clearPersistentData = false)
        }
    }

    fun destroyAll() {
        pendingCreateTabs.clear()
        pendingLoadUrls.clear()
        pendingLoadHtml.clear()
        autoLoadedTabUrls.clear()
        val entries = map.values.toList()
        map.clear()
        entries.forEach { entry ->
            safelyDestroyWebView(entry.webView, clearPersistentData = true)
        }
    }
}

private class BitShieldJsBridge(
    private val onDom: (String) -> Unit,
    private val onElement: (String, String, String) -> Unit,
    private val onImages: (String) -> Unit,
    private val onImagePicked: (String, String, String) -> Unit,
    private val onStorage: (String) -> Unit,
    private val onSeo: (String) -> Unit
) {
    @JavascriptInterface
    fun onDomExtracted(html: String) {
        onDom(html)
    }

    @JavascriptInterface
    fun onElementPicked(elementId: String, outerHtml: String, innerText: String) {
        onElement(elementId, outerHtml, innerText)
    }

    @JavascriptInterface
    fun onImagesExtracted(json: String) {
        onImages(json)
    }

    @JavascriptInterface
    fun onImagePicked(imgId: String, src: String, alt: String) {
        onImagePicked(imgId, src, alt)
    }

    @JavascriptInterface
    fun onWebmasterStorageExtracted(json: String) {
        onStorage(json)
    }

    @JavascriptInterface
    fun onWebmasterSeoExtracted(json: String) {
        onSeo(json)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PrivacyWebViewContainer(
    activeTabId: String,
    activeTabUrl: String,
    isVisible: Boolean,
    privacySettings: PrivacySettings,
    commands: SharedFlow<WebViewCommand>,
    onPageStarted: (String, String) -> Unit,
    onPageFinished: (String, String, String?, Boolean, Boolean) -> Unit,
    onProgressChanged: (String, Int, String?, Boolean, Boolean) -> Unit,
    onTrackerBlocked: (String, TrackerMatch) -> Unit,
    onDomExtracted: (String) -> Unit,
    onElementPicked: (String, String, String) -> Unit,
    onImagesExtracted: (String) -> Unit,
    onImagePicked: (String, String, String) -> Unit,
    onConsoleMessage: (String, ConsoleSeverity, String, String) -> Unit,
    onNetworkRequest: (String, String, String, Boolean, Boolean, String?) -> Unit,
    onWebmasterJsResult: (String) -> Unit,
    onWebmasterStorageExtracted: (String) -> Unit,
    onWebmasterSeoExtracted: (String) -> Unit,
    onOpenNewTab: (String) -> Unit = {},
    onWebViewToast: (String) -> Unit = {},
    onPoolCountChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pool = remember { WebViewPool() }
    val latestSettings = rememberUpdatedState(privacySettings)
    val latestActiveTabId = rememberUpdatedState(activeTabId)
    val latestActiveTabUrl = rememberUpdatedState(activeTabUrl)
    val latestIsVisible = rememberUpdatedState(isVisible)
    var appliedDebuggingState by remember { mutableStateOf<Boolean?>(null) }
    var appliedTimersPaused by remember { mutableStateOf(false) }

    val shouldDebug = privacySettings.webmasterModeEnabled ||
        privacySettings.webViewSettings.webContentsDebuggingEnabled
    LaunchedEffect(shouldDebug) {
        if (shouldDebug || appliedDebuggingState == true) {
            runCatching { WebView.setWebContentsDebuggingEnabled(shouldDebug) }
            appliedDebuggingState = shouldDebug
        }
    }

    val desiredTimersPaused = privacySettings.webViewSettings.jsTimersPaused
    LaunchedEffect(desiredTimersPaused) {
        val targetWv = pool.get(latestActiveTabId.value) ?: pool.anyWebView()
        if (desiredTimersPaused && !appliedTimersPaused) {
            targetWv?.pauseTimers()
            appliedTimersPaused = true
        } else if (!desiredTimersPaused && appliedTimersPaused) {
            targetWv?.resumeTimers()
            appliedTimersPaused = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (appliedTimersPaused) {
                runCatching { pool.anyWebView()?.resumeTimers() }
            }
            pool.destroyAll()
            onPoolCountChanged(0)
        }
    }

    LaunchedEffect(Unit) {
        commands.collect { cmd ->
            when (cmd) {
                is WebViewCommand.LoadUrl -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv == null) {
                        pool.queuePendingUrl(cmd.tabId, cmd.url)
                    } else if (!pool.consumeAutoLoadedUrlIfRecent(cmd.tabId, cmd.url)) {
                        val headers = if (latestSettings.value.gpcEnabled) {
                            mapOf("Sec-GPC" to "1", "DNT" to "1")
                        } else emptyMap()
                        wv.loadUrl(cmd.url, headers)
                    }
                }
                is WebViewCommand.LoadHtml -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv == null) {
                        pool.queuePendingHtml(cmd.tabId, cmd.baseUrl, cmd.html)
                    } else {
                        wv.loadDataWithBaseURL(
                            cmd.baseUrl,
                            cmd.html,
                            "text/html",
                            "UTF-8",
                            cmd.baseUrl
                        )
                    }
                }
                is WebViewCommand.Reload -> pool.get(cmd.tabId)?.reload()
                is WebViewCommand.StopLoading -> pool.get(cmd.tabId)?.stopLoading()
                is WebViewCommand.GoBack -> pool.get(cmd.tabId)?.goBack()
                is WebViewCommand.GoForward -> pool.get(cmd.tabId)?.goForward()
                is WebViewCommand.ExtractDom -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        wv.evaluateJavascript(
                            "(function(){ return document.documentElement ? document.documentElement.outerHTML : ''; })();"
                        ) { raw ->
                            val unescaped = runCatching {
                                JSONObject("{\"v\":$raw}").getString("v")
                            }.getOrElse { raw ?: "" }
                            onDomExtracted(unescaped)
                        }
                    }
                }
                is WebViewCommand.EnableElementPicker -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        if (cmd.enabled) {
                            wv.evaluateJavascript(PICKER_ENABLE_JS, null)
                        } else {
                            wv.evaluateJavascript(PICKER_DISABLE_JS, null)
                        }
                    }
                }
                is WebViewCommand.ReplaceElementHtml -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        val quotedId = JSONObject.quote(cmd.elementId)
                        val quotedHtml = JSONObject.quote(cmd.newHtml)
                        val script = """
                            (function(){
                              var el = document.querySelector('[data-bs-id=' + $quotedId + ']');
                              if (el) {
                                el.outerHTML = $quotedHtml;
                              }
                            })();
                        """.trimIndent()
                        wv.evaluateJavascript(script, null)
                    }
                }
                is WebViewCommand.ExtractPageImages -> {
                    pool.get(cmd.tabId)?.evaluateJavascript(EXTRACT_IMAGES_JS, null)
                }
                is WebViewCommand.EnableImagePicker -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        if (cmd.enabled) {
                            wv.evaluateJavascript(IMAGE_PICKER_ENABLE_JS, null)
                        } else {
                            wv.evaluateJavascript(PICKER_DISABLE_JS, null)
                        }
                    }
                }
                is WebViewCommand.ReplaceImageOnPage -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        val quotedId = JSONObject.quote(cmd.imgId)
                        val quotedSrc = JSONObject.quote(cmd.newSrc)
                        val script = """
                            (function(){
                              var el = document.querySelector('[data-bs-img-id=' + $quotedId + ']');
                              if (el) {
                                el.removeAttribute('srcset');
                                if (el.parentElement && el.parentElement.tagName === 'PICTURE') {
                                  var sources = el.parentElement.querySelectorAll('source');
                                  sources.forEach(function(s){ s.removeAttribute('srcset'); });
                                }
                                el.src = $quotedSrc;
                              }
                            })();
                        """.trimIndent()
                        wv.evaluateJavascript(script, null)
                    }
                }
                is WebViewCommand.RunWebmasterJs -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        wv.evaluateJavascript(cmd.script) { raw ->
                            val formatted = formatJsEvalOutput(raw)
                            onWebmasterJsResult(formatted)
                        }
                    }
                }
                is WebViewCommand.InspectSiteStorage -> {
                    pool.get(cmd.tabId)?.evaluateJavascript(EXTRACT_STORAGE_JS, null)
                }
                is WebViewCommand.SetSiteStorageItem -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        val storeName = if (cmd.isLocalStorage) "localStorage" else "sessionStorage"
                        val k = JSONObject.quote(cmd.key)
                        val v = JSONObject.quote(cmd.value)
                        wv.evaluateJavascript(
                            "(function(){ try { window.$storeName.setItem($k, $v); } catch(e){} })();\n$EXTRACT_STORAGE_JS",
                            null
                        )
                    }
                }
                is WebViewCommand.RemoveSiteStorageItem -> {
                    val wv = pool.get(cmd.tabId)
                    if (wv != null) {
                        val storeName = if (cmd.isLocalStorage) "localStorage" else "sessionStorage"
                        val k = JSONObject.quote(cmd.key)
                        wv.evaluateJavascript(
                            "(function(){ try { window.$storeName.removeItem($k); } catch(e){} })();\n$EXTRACT_STORAGE_JS",
                            null
                        )
                    }
                }
                is WebViewCommand.RunSeoAudit -> {
                    pool.get(cmd.tabId)?.evaluateJavascript(EXTRACT_SEO_JS, null)
                }
                is WebViewCommand.ClearStealthSession -> {
                    pool.get(cmd.tabId)?.apply {
                        clearCache(false)
                        clearFormData()
                        clearHistory()
                    }
                }
                is WebViewCommand.ClearWebViewCache -> {
                    pool.get(cmd.tabId)?.apply {
                        clearCache(true)
                        @Suppress("DEPRECATION")
                        clearFormData()
                    }
                }
                is WebViewCommand.ClearWebViewHistory -> {
                    pool.get(cmd.tabId)?.apply {
                        clearHistory()
                    }
                }
                is WebViewCommand.CloseTabWebView -> {
                    pool.destroyTab(cmd.tabId)
                    onPoolCountChanged(pool.count())
                }
                is WebViewCommand.BurnAllWebViews -> {
                    pool.destroyAll()
                    onPoolCountChanged(0)
                }
            }
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { container ->
            val desiredVisibility = if (isVisible) View.VISIBLE else View.GONE
            if (container.visibility != desiredVisibility) {
                container.visibility = desiredVisibility
            }

            val existingWebView = pool.get(activeTabId)
            if (existingWebView == null) {
                pool.updateActiveVisibility(activeTabId, isVisible = false)
                if (isVisible && pool.tryStartCreate(activeTabId)) {
                    val targetTabId = activeTabId
                    container.postOnAnimation {
                        container.post {
                            pool.finishCreate(targetTabId)
                            if (!container.isAttachedToWindow ||
                                latestActiveTabId.value != targetTabId ||
                                !latestIsVisible.value
                            ) {
                                return@post
                            }
                            val (entry, wasCreated) = pool.getOrCreateEntry(targetTabId, context) { ctx ->
                                createConfiguredWebView(
                                    context = ctx,
                                    tabId = targetTabId,
                                    getSettings = { latestSettings.value },
                                    onPageStarted = onPageStarted,
                                    onPageFinished = onPageFinished,
                                    onProgressChanged = onProgressChanged,
                                    onTrackerBlocked = onTrackerBlocked,
                                    onDomExtracted = { html ->
                                        container.post { onDomExtracted(html) }
                                    },
                                    onElementPicked = { id, html, text ->
                                        container.post { onElementPicked(id, html, text) }
                                    },
                                    onImagesExtracted = { json ->
                                        container.post { onImagesExtracted(json) }
                                    },
                                    onImagePicked = { id, src, alt ->
                                        container.post { onImagePicked(id, src, alt) }
                                    },
                                    onConsoleMessage = { tId, severity, msg, srcLine ->
                                        container.post { onConsoleMessage(tId, severity, msg, srcLine) }
                                    },
                                    onNetworkRequest = onNetworkRequest,
                                    onWebmasterStorageExtracted = { json ->
                                        container.post { onWebmasterStorageExtracted(json) }
                                    },
                                    onWebmasterSeoExtracted = { json ->
                                        container.post { onWebmasterSeoExtracted(json) }
                                    },
                                    onOpenNewTab = { targetUrl ->
                                        container.post { onOpenNewTab(targetUrl) }
                                    },
                                    onWebViewToast = { msg ->
                                        container.post { onWebViewToast(msg) }
                                    },
                                    onRendererDied = { failedTabId ->
                                        container.post {
                                            pool.destroyTab(failedTabId)
                                            onPoolCountChanged(pool.count())
                                        }
                                    }
                                )
                            }
                            if (wasCreated) {
                                onPoolCountChanged(pool.count())
                            }
                            val currentSettings = latestSettings.value
                            applyEntryPrivacySettings(entry, currentSettings)
                            val wv = entry.webView
                            if (currentSettings.webViewSettings.jsTimersPaused) {
                                wv.pauseTimers()
                                appliedTimersPaused = true
                            }
                            if (latestActiveTabId.value == targetTabId) {
                                attachWebViewToContainer(container, wv)
                            }
                            pool.updateActiveVisibility(
                                latestActiveTabId.value,
                                isVisible = latestIsVisible.value
                            )
                            if (wasCreated) {
                                val pendingHtml = pool.takePendingHtml(targetTabId)
                                if (pendingHtml != null) {
                                    wv.loadDataWithBaseURL(
                                        pendingHtml.first,
                                        pendingHtml.second,
                                        "text/html",
                                        "UTF-8",
                                        pendingHtml.first
                                    )
                                } else {
                                    val pendingUrl = pool.takePendingUrl(targetTabId)
                                    val initialUrl = pendingUrl ?: latestActiveTabUrl.value.takeIf {
                                        latestActiveTabId.value == targetTabId &&
                                            latestIsVisible.value &&
                                            it.isNotBlank()
                                    }
                                    if (initialUrl != null) {
                                        if (pendingUrl == null) {
                                            pool.recordAutoLoadedUrl(targetTabId, initialUrl)
                                        }
                                        val headers = if (currentSettings.gpcEnabled) {
                                            mapOf("Sec-GPC" to "1", "DNT" to "1")
                                        } else emptyMap()
                                        wv.loadUrl(initialUrl, headers)
                                    }
                                }
                            }
                        }
                    }
                }
                return@AndroidView
            }

            val entry = pool.getOrCreateEntry(activeTabId, context) { existingWebView }.first
            val webView = entry.webView
            applyEntryPrivacySettings(entry, privacySettings)
            attachWebViewToContainer(container, webView)
            pool.updateActiveVisibility(activeTabId, isVisible = isVisible)
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyEntryPrivacySettings(
    entry: PooledWebViewEntry,
    privacySettings: PrivacySettings
) {
    val webView = entry.webView
    val wvCfg = privacySettings.webViewSettings
    val jsChanged = entry.lastJavaScriptEnabled != privacySettings.javascriptEnabled
    val stealthChanged = entry.lastStealthMode != privacySettings.stealthModeEnabled
    val darkChanged = entry.lastDarkMode != privacySettings.darkModeEnabled
    val webViewCfgChanged = entry.lastWebViewSettings != wvCfg

    if (jsChanged) {
        webView.settings.javaScriptEnabled = privacySettings.javascriptEnabled
        entry.lastJavaScriptEnabled = privacySettings.javascriptEnabled
    }
    if (stealthChanged || webViewCfgChanged) {
        webView.settings.cacheMode = resolveEffectiveCacheMode(wvCfg, privacySettings.stealthModeEnabled)
        @Suppress("DEPRECATION")
        webView.settings.saveFormData = !privacySettings.stealthModeEnabled
        entry.lastStealthMode = privacySettings.stealthModeEnabled
    }
    if (webViewCfgChanged || darkChanged) {
        applySystemWebViewSettings(webView, wvCfg, privacySettings.darkModeEnabled)
        entry.lastWebViewSettings = wvCfg
        entry.lastDarkMode = privacySettings.darkModeEnabled
    }
    if (entry.lastUserAgentMode != privacySettings.userAgentMode) {
        val targetUa = privacySettings.userAgentMode.userAgentString ?: entry.defaultUserAgent
        if (targetUa != null && webView.settings.userAgentString != targetUa) {
            webView.settings.userAgentString = targetUa
        }
        entry.lastUserAgentMode = privacySettings.userAgentMode
    }
    val allowThirdPartyCookies = !privacySettings.blockThirdPartyCookies && !privacySettings.stealthModeEnabled
    if (entry.lastThirdPartyCookiesAllowed != allowThirdPartyCookies) {
        runCatching {
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, allowThirdPartyCookies)
        }
        entry.lastThirdPartyCookiesAllowed = allowThirdPartyCookies
    }
}

private fun resolveEffectiveCacheMode(
    wvCfg: SystemWebViewSettings,
    stealthModeEnabled: Boolean
): Int {
    return if (wvCfg.cacheOption != WebViewCacheOption.DEFAULT) {
        wvCfg.cacheOption.cacheModeInt
    } else if (stealthModeEnabled) {
        WebSettings.LOAD_NO_CACHE
    } else {
        WebSettings.LOAD_DEFAULT
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun applySystemWebViewSettings(
    webView: WebView,
    wvCfg: SystemWebViewSettings,
    appDarkMode: Boolean
) {
    val cfg = wvCfg.normalized()
    webView.settings.apply {
        textZoom = cfg.textZoomPercent
        defaultFontSize = cfg.defaultFontSize
        minimumFontSize = cfg.minimumFontSize
        defaultFixedFontSize = cfg.defaultFixedFontSize
        setSupportZoom(cfg.supportZoom)
        builtInZoomControls = cfg.builtInZoomControls
        displayZoomControls = cfg.displayZoomControls
        useWideViewPort = cfg.useWideViewPort
        loadWithOverviewMode = cfg.loadWithOverviewMode
        layoutAlgorithm = cfg.layoutOption.algorithm
        domStorageEnabled = cfg.domStorageEnabled
        @Suppress("DEPRECATION")
        databaseEnabled = cfg.databaseEnabled
        blockNetworkImage = cfg.blockNetworkImage
        loadsImagesAutomatically = cfg.loadsImagesAutomatically
        allowFileAccess = cfg.allowFileAccess
        allowContentAccess = cfg.allowContentAccess
        @Suppress("DEPRECATION")
        allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        allowUniversalAccessFromFileURLs = false
        mediaPlaybackRequiresUserGesture = cfg.mediaPlaybackRequiresUserGesture
        javaScriptCanOpenWindowsAutomatically = cfg.jsCanOpenWindowsAutomatically
        setSupportMultipleWindows(cfg.supportMultipleWindows)
        @Suppress("DEPRECATION")
        setGeolocationEnabled(cfg.geolocationEnabled)
        mixedContentMode = cfg.mixedContentOption.modeValue
        offscreenPreRaster = cfg.offscreenPreRaster
        setNeedInitialFocus(cfg.needInitialFocus)
        disabledActionModeMenuItems = if (cfg.disableActionModeExtras) {
            WebSettings.MENU_ITEM_SHARE or WebSettings.MENU_ITEM_WEB_SEARCH
        } else {
            WebSettings.MENU_ITEM_NONE
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = cfg.safeBrowsingEnabled
        }

        val wantsDark = cfg.algorithmicDarkeningAllowed && appDarkMode
        if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) }.getOrDefault(false)) {
            runCatching { WebSettingsCompat.setAlgorithmicDarkeningAllowed(this, wantsDark) }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isAlgorithmicDarkeningAllowed = wantsDark
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            forceDark = if (wantsDark) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
        }

        if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.BACK_FORWARD_CACHE) }.getOrDefault(false)) {
            runCatching { WebSettingsCompat.setBackForwardCacheEnabled(this, cfg.backForwardCacheEnabled) }
        }
        if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.PAYMENT_REQUEST) }.getOrDefault(false)) {
            runCatching { WebSettingsCompat.setPaymentRequestEnabled(this, cfg.paymentRequestEnabled) }
        }
        if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION) }.getOrDefault(false)) {
            runCatching {
                WebSettingsCompat.setWebAuthenticationSupport(
                    this,
                    if (cfg.webAuthnEnabled) {
                        WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP
                    } else {
                        WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_NONE
                    }
                )
            }
        }
    }

    if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MUTE_AUDIO) }.getOrDefault(false)) {
        runCatching { WebViewCompat.setAudioMuted(webView, cfg.audioMuted) }
    }

    if (webView.overScrollMode != cfg.overScrollOption.modeInt) {
        webView.overScrollMode = cfg.overScrollOption.modeInt
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val waivedWhenNotVisible = cfg.rendererPriorityOption == WebViewRendererPriorityOption.WAIVED
        runCatching {
            webView.setRendererPriorityPolicy(cfg.rendererPriorityOption.priorityInt, waivedWhenNotVisible)
        }
    }

    val desiredLayer = if (cfg.renderingOption == WebViewRenderingOption.SOFTWARE) {
        View.LAYER_TYPE_SOFTWARE
    } else {
        View.LAYER_TYPE_HARDWARE
    }
    if (webView.layerType != desiredLayer) {
        webView.setLayerType(desiredLayer, null)
    }
}

private fun attachWebViewToContainer(container: FrameLayout, webView: WebView) {
    if (container.childCount != 1 || container.getChildAt(0) !== webView) {
        container.removeAllViews()
        (webView.parent as? ViewGroup)?.removeView(webView)
        container.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: Context,
    tabId: String,
    getSettings: () -> PrivacySettings,
    onPageStarted: (String, String) -> Unit,
    onPageFinished: (String, String, String?, Boolean, Boolean) -> Unit,
    onProgressChanged: (String, Int, String?, Boolean, Boolean) -> Unit,
    onTrackerBlocked: (String, TrackerMatch) -> Unit,
    onDomExtracted: (String) -> Unit,
    onElementPicked: (String, String, String) -> Unit,
    onImagesExtracted: (String) -> Unit,
    onImagePicked: (String, String, String) -> Unit,
    onConsoleMessage: (String, ConsoleSeverity, String, String) -> Unit,
    onNetworkRequest: (String, String, String, Boolean, Boolean, String?) -> Unit,
    onWebmasterStorageExtracted: (String) -> Unit,
    onWebmasterSeoExtracted: (String) -> Unit,
    onOpenNewTab: (String) -> Unit,
    onWebViewToast: (String) -> Unit,
    onRendererDied: (String) -> Unit
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val initialSettings = getSettings()
        val wvCfg = initialSettings.webViewSettings
        settings.apply {
            javaScriptEnabled = initialSettings.javascriptEnabled
            cacheMode = resolveEffectiveCacheMode(wvCfg, initialSettings.stealthModeEnabled)
            @Suppress("DEPRECATION")
            saveFormData = !initialSettings.stealthModeEnabled
            initialSettings.userAgentMode.userAgentString?.let { customUa ->
                userAgentString = customUa
            }
        }
        applySystemWebViewSettings(this, wvCfg, initialSettings.darkModeEnabled)

        val webView = this
        runCatching {
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(
                    webView,
                    !getSettings().blockThirdPartyCookies && !getSettings().stealthModeEnabled
                )
            }
        }

        addJavascriptInterface(
            BitShieldJsBridge(
                onDom = onDomExtracted,
                onElement = onElementPicked,
                onImages = onImagesExtracted,
                onImagePicked = onImagePicked,
                onStorage = onWebmasterStorageExtracted,
                onSeo = onWebmasterSeoExtracted
            ),
            "BitShieldBridge"
        )

        setDownloadListener { url, _, _, _, _ ->
            if (url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true)
            ) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val launched = runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                onWebViewToast(
                    if (launched) "جاري تمرير رابط التنزيل إلى مدير التنزيلات..."
                    else "تعذر فتح رابط التنزيل خارجياً"
                )
            } else {
                onWebViewToast("تم حظر تنزيل من مخطط غير مدعوم")
            }
        }

        var lastUpgradedTarget: String? = null
        var lastUpgradeTimestampMs = 0L

        webViewClient = object : WebViewClient() {
            @Volatile
            var currentPageUrl: String? = null

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                val scheme = request.url?.scheme?.lowercase().orEmpty()
                if (scheme !in setOf("http", "https", "about", "data", "blob", "javascript")) {
                    return true
                }
                if (getSettings().httpsUpgradeEnabled && scheme == "http") {
                    val upgraded = "https://" + url.substringAfter("://")
                    val now = SystemClock.uptimeMillis()
                    if (lastUpgradedTarget == upgraded && (now - lastUpgradeTimestampMs) < 3_000L) {
                        return false
                    }
                    lastUpgradedTarget = upgraded
                    lastUpgradeTimestampMs = now
                    view?.loadUrl(upgraded)
                    return true
                }
                return false
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return null
                val settings = getSettings()
                val isMain = request.isForMainFrame
                val method = request.method ?: "GET"
                val match = if (!isMain) {
                    TrackerBlocker.matchRequest(
                        requestUrl = reqUrl,
                        pageUrl = currentPageUrl,
                        blockTrackers = settings.trackerBlockingEnabled,
                        blockAds = settings.adBlockingEnabled
                    )
                } else null

                if (settings.webmasterModeEnabled) {
                    view?.post {
                        onNetworkRequest(
                            tabId,
                            reqUrl,
                            method,
                            isMain,
                            match != null,
                            match?.category
                        )
                    }
                }

                if (match != null) {
                    view?.post { onTrackerBlocked(tabId, match) }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                val safeUrl = url ?: return
                currentPageUrl = safeUrl
                val settings = getSettings()
                if (settings.javascriptEnabled && settings.stealthModeEnabled) {
                    view?.evaluateJavascript(StealthScripts.STEALTH_PRIVACY_JS, null)
                }
                onPageStarted(tabId, safeUrl)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val safeUrl = url ?: currentPageUrl ?: return
                currentPageUrl = safeUrl
                val settings = getSettings()
                if (settings.javascriptEnabled) {
                    if (settings.stealthModeEnabled) {
                        view?.evaluateJavascript(StealthScripts.STEALTH_PRIVACY_JS, null)
                    }
                    if (settings.adBlockingEnabled) {
                        view?.evaluateJavascript(StealthScripts.COSMETIC_AD_SHIELD_JS, null)
                    }
                }
                onPageFinished(
                    tabId,
                    safeUrl,
                    view?.title,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false
                )
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                handler?.cancel()
                val hostLabel = runCatching { Uri.parse(error?.url).host }.getOrNull() ?: "الموقع"
                onWebViewToast("تم حظر شهادة TLS غير موثوقة من $hostLabel لحماية اتصالك")
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "خطأ في الاتصال"
                    onWebViewToast("تعذر تحميل الصفحة: $desc")
                }
            }

            @TargetApi(Build.VERSION_CODES.O)
            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                onRendererDied(tabId)
                return true
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                onProgressChanged(
                    tabId,
                    newProgress,
                    view?.title,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false
                )
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                val allowed = getSettings().webViewSettings.geolocationEnabled
                callback?.invoke(origin, allowed, false)
                if (!allowed) {
                    onWebViewToast("تم حظر طلب الموقع الجغرافي وفق إعدادات WebView")
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val hit = view?.hitTestResult
                val hitUrl = hit?.extra?.takeIf {
                    (hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                        (it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true))
                }
                if (hitUrl != null) {
                    onOpenNewTab(hitUrl)
                    return false
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(context).apply {
                    var handled = false
                    webViewClient = object : WebViewClient() {
                        private fun dispatchAndCleanup(popupView: WebView?, target: String?) {
                            if (handled) return
                            handled = true
                            if (!target.isNullOrBlank() &&
                                (target.startsWith("http://", ignoreCase = true) ||
                                    target.startsWith("https://", ignoreCase = true))
                            ) {
                                onOpenNewTab(target)
                            }
                            runCatching {
                                popupView?.stopLoading()
                                popupView?.destroy()
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            popupView: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            dispatchAndCleanup(popupView, request?.url?.toString())
                            return true
                        }

                        override fun onPageStarted(
                            popupView: WebView?,
                            url: String?,
                            favicon: Bitmap?
                        ) {
                            dispatchAndCleanup(popupView, url)
                        }
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                if (consoleMessage != null && getSettings().webmasterModeEnabled) {
                    val severity = when (consoleMessage.messageLevel()) {
                        ConsoleMessage.MessageLevel.ERROR -> ConsoleSeverity.ERROR
                        ConsoleMessage.MessageLevel.WARNING -> ConsoleSeverity.WARNING
                        ConsoleMessage.MessageLevel.DEBUG -> ConsoleSeverity.DEBUG
                        else -> ConsoleSeverity.LOG
                    }
                    val lineLabel = if (consoleMessage.lineNumber() > 0) {
                        "line ${consoleMessage.lineNumber()}"
                    } else ""
                    onConsoleMessage(tabId, severity, consoleMessage.message().orEmpty(), lineLabel)
                }
                return super.onConsoleMessage(consoleMessage)
            }
        }
    }
}

private fun formatJsEvalOutput(raw: String?): String {
    if (raw == null || raw == "null") return "undefined / null"
    return runCatching {
        val wrapped = JSONObject("{\"v\":$raw}")
        wrapped.get("v").toString()
    }.getOrElse { raw }
}

private val PICKER_ENABLE_JS = """
    (function() {
      if (window.__bsPickerCleanup) { window.__bsPickerCleanup(); }
      var style = document.createElement('style');
      style.id = '__bs_picker_style';
      style.textContent = '.__bs_hover { outline: 2px dashed #22D3EE !important; background-color: rgba(34,211,238,0.12) !important; cursor: crosshair !important; }';
      document.head.appendChild(style);
      var lastEl = null;
      function onClick(e) {
        e.preventDefault();
        e.stopPropagation();
        var el = e.target;
        if (!el) return;
        var uid = el.getAttribute('data-bs-id');
        if (!uid) {
          uid = 'bs_' + Date.now() + '_' + Math.floor(Math.random()*1000);
          el.setAttribute('data-bs-id', uid);
        }
        el.classList.remove('__bs_hover');
        var html = el.outerHTML || '';
        var txt = (el.innerText || el.textContent || '').trim();
        cleanup();
        if (window.BitShieldBridge) {
          window.BitShieldBridge.onElementPicked(uid, html, txt);
        }
      }
      function onTouchStart(e) {
        if (lastEl) lastEl.classList.remove('__bs_hover');
        lastEl = e.target;
        if (lastEl) lastEl.classList.add('__bs_hover');
      }
      function cleanup() {
        document.removeEventListener('click', onClick, true);
        document.removeEventListener('touchstart', onTouchStart, true);
        if (lastEl) lastEl.classList.remove('__bs_hover');
        var st = document.getElementById('__bs_picker_style');
        if (st) st.remove();
        window.__bsPickerCleanup = null;
      }
      document.addEventListener('click', onClick, true);
      document.addEventListener('touchstart', onTouchStart, true);
      window.__bsPickerCleanup = cleanup;
    })();
""".trimIndent()

private val PICKER_DISABLE_JS = """
    (function(){ if (window.__bsPickerCleanup) { window.__bsPickerCleanup(); } })();
""".trimIndent()

private val EXTRACT_IMAGES_JS = """
    (function(){
      var imgs = Array.prototype.slice.call(document.querySelectorAll('img'));
      var out = [];
      imgs.forEach(function(img, idx){
        var id = img.getAttribute('data-bs-img-id');
        if (!id) {
          id = 'bsimg_' + Date.now() + '_' + idx;
          img.setAttribute('data-bs-img-id', id);
        }
        out.push({
          id: id,
          src: img.currentSrc || img.src || '',
          alt: img.alt || '',
          width: img.naturalWidth || img.width || 0,
          height: img.naturalHeight || img.height || 0
        });
      });
      if (window.BitShieldBridge) {
        window.BitShieldBridge.onImagesExtracted(JSON.stringify(out));
      }
    })();
""".trimIndent()

private val IMAGE_PICKER_ENABLE_JS = """
    (function() {
      if (window.__bsPickerCleanup) { window.__bsPickerCleanup(); }
      var style = document.createElement('style');
      style.id = '__bs_picker_style';
      style.textContent = 'img.__bs_img_hover { outline: 3px dashed #DE5833 !important; filter: brightness(0.92) !important; cursor: pointer !important; }';
      document.head.appendChild(style);
      var imgs = document.querySelectorAll('img');
      imgs.forEach(function(img){ img.classList.add('__bs_img_hover'); });
      function onClick(e) {
        var el = e.target;
        if (!el || el.tagName !== 'IMG') {
          if (el && el.closest) { el = el.closest('img'); }
        }
        if (!el || el.tagName !== 'IMG') return;
        e.preventDefault();
        e.stopPropagation();
        var uid = el.getAttribute('data-bs-img-id');
        if (!uid) {
          uid = 'bsimg_' + Date.now() + '_' + Math.floor(Math.random()*1000);
          el.setAttribute('data-bs-img-id', uid);
        }
        var src = el.currentSrc || el.src || '';
        var alt = el.alt || '';
        cleanup();
        if (window.BitShieldBridge) {
          window.BitShieldBridge.onImagePicked(uid, src, alt);
        }
      }
      function cleanup() {
        document.removeEventListener('click', onClick, true);
        document.querySelectorAll('img.__bs_img_hover').forEach(function(i){ i.classList.remove('__bs_img_hover'); });
        var st = document.getElementById('__bs_picker_style');
        if (st) st.remove();
        window.__bsPickerCleanup = null;
      }
      document.addEventListener('click', onClick, true);
      window.__bsPickerCleanup = cleanup;
    })();
""".trimIndent()

private val EXTRACT_STORAGE_JS = """
    (function(){
      var localArr = [];
      var sessionArr = [];
      try {
        for (var i = 0; i < window.localStorage.length; i++) {
          var k = window.localStorage.key(i);
          localArr.push({ k: k, v: window.localStorage.getItem(k) || '' });
        }
      } catch(e) {}
      try {
        for (var j = 0; j < window.sessionStorage.length; j++) {
          var sk = window.sessionStorage.key(j);
          sessionArr.push({ k: sk, v: window.sessionStorage.getItem(sk) || '' });
        }
      } catch(e) {}
      if (window.BitShieldBridge) {
        window.BitShieldBridge.onWebmasterStorageExtracted(JSON.stringify({ local: localArr, session: sessionArr }));
      }
    })();
""".trimIndent()

private val EXTRACT_SEO_JS = """
    (function(){
      function metaVal(name) {
        var m = document.querySelector('meta[name="' + name + '"], meta[property="' + name + '"]');
        return m ? (m.getAttribute('content') || '') : '';
      }
      var canonEl = document.querySelector('link[rel="canonical"]');
      var metas = [];
      document.querySelectorAll('meta').forEach(function(el) {
        var n = el.getAttribute('name') || el.getAttribute('property') || el.getAttribute('http-equiv') || '';
        var c = el.getAttribute('content') || '';
        if (n || c) { metas.push({ n: n || 'meta', c: c }); }
      });
      var imgs = document.querySelectorAll('img');
      var missingAlt = 0;
      imgs.forEach(function(img) {
        if (!img.getAttribute('alt') || img.getAttribute('alt').trim() === '') { missingAlt++; }
      });
      var payload = {
        url: location.href || '',
        title: document.title || '',
        description: metaVal('description') || metaVal('og:description'),
        canonical: canonEl ? (canonEl.getAttribute('href') || '') : '',
        viewport: metaVal('viewport'),
        robots: metaVal('robots'),
        lang: document.documentElement ? (document.documentElement.getAttribute('lang') || '') : '',
        h1Count: document.querySelectorAll('h1').length,
        h2Count: document.querySelectorAll('h2').length,
        linkCount: document.querySelectorAll('a').length,
        imgCount: imgs.length,
        imgsMissingAlt: missingAlt,
        scriptCount: document.querySelectorAll('script').length,
        metas: metas.slice(0, 40)
      };
      if (window.BitShieldBridge) {
        window.BitShieldBridge.onWebmasterSeoExtracted(JSON.stringify(payload));
      }
    })();
""".trimIndent()
