package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.privacyDataStore: DataStore<Preferences> by preferencesDataStore(name = "privacy_prefs")

enum class SearchEngine(val displayName: String, val searchUrlTemplate: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s"),
    WIKIPEDIA("Wikipedia", "https://ar.wikipedia.org/w/index.php?search=%s")
}

enum class UserAgentMode(val displayNameAr: String, val userAgentString: String?) {
    MOBILE("جوال افتراضي (Android)", null),
    DESKTOP(
        "سطح المكتب (Desktop)",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    ),
    WEBMASTER_INSPECTOR(
        "ويب ماستر (BitShield Dev)",
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) BitShieldWebmaster/1.0 Chrome/126.0.0.0 Mobile Safari/537.36"
    )
}

enum class DohProvider(
    val displayNameAr: String,
    val shortName: String,
    val endpointUrl: String,
    val bootstrapIps: List<String>,
    val descriptionAr: String
) {
    SYSTEM(
        displayNameAr = "DNS النظام الافتراضي",
        shortName = "النظام",
        endpointUrl = "",
        bootstrapIps = emptyList(),
        descriptionAr = "يستخدم خادم DNS المزود من الشبكة أو إعدادات Android Private DNS"
    ),
    CLOUDFLARE(
        displayNameAr = "Cloudflare (1.1.1.1)",
        shortName = "Cloudflare",
        endpointUrl = "https://cloudflare-dns.com/dns-query",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1"),
        descriptionAr = "استجابة فائقة السرعة مع خصوصية صارمة وعدم الاحتفاظ بسجلات التصفح"
    ),
    GOOGLE(
        displayNameAr = "Google Public DNS (8.8.8.8)",
        shortName = "Google",
        endpointUrl = "https://dns.google/dns-query",
        bootstrapIps = listOf("8.8.8.8", "8.8.4.4"),
        descriptionAr = "موثوقية عالمية عالية مع دعم كامل لمعايير DNSSEC و DoH"
    ),
    QUAD9(
        displayNameAr = "Quad9 Security (9.9.9.9)",
        shortName = "Quad9",
        endpointUrl = "https://dns.quad9.net/dns-query",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112"),
        descriptionAr = "حماية أمنية تحظر النطاقات الخبيثة ومواقع التصيد تلقائياً"
    )
}

data class PrivacySettings(
    val trackerBlockingEnabled: Boolean = true,
    val httpsUpgradeEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val gpcEnabled: Boolean = true,
    val javascriptEnabled: Boolean = true,
    val darkModeEnabled: Boolean = true,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val webmasterModeEnabled: Boolean = false,
    val userAgentMode: UserAgentMode = UserAgentMode.MOBILE,
    val adBlockingEnabled: Boolean = true,
    val stealthModeEnabled: Boolean = true,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val webViewSettings: SystemWebViewSettings = SystemWebViewSettings()
)

class PrivacyPreferencesRepository(private val context: Context) {

    private object Keys {
        val TRACKER_BLOCKING = booleanPreferencesKey("tracker_blocking")
        val HTTPS_UPGRADE = booleanPreferencesKey("https_upgrade")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val GPC_ENABLED = booleanPreferencesKey("gpc_enabled")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val WEBMASTER_MODE_ENABLED = booleanPreferencesKey("webmaster_mode_enabled")
        val USER_AGENT_MODE = stringPreferencesKey("user_agent_mode")
        val AD_BLOCKING_ENABLED = booleanPreferencesKey("ad_blocking_enabled")
        val STEALTH_MODE_ENABLED = booleanPreferencesKey("stealth_mode_enabled")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")

        // Android System WebView WebSettings & WebKit keys
        val WV_TEXT_ZOOM = intPreferencesKey("wv_text_zoom")
        val WV_DEFAULT_FONT_SIZE = intPreferencesKey("wv_default_font_size")
        val WV_MIN_FONT_SIZE = intPreferencesKey("wv_min_font_size")
        val WV_FIXED_FONT_SIZE = intPreferencesKey("wv_fixed_font_size")
        val WV_SUPPORT_ZOOM = booleanPreferencesKey("wv_support_zoom")
        val WV_BUILT_IN_ZOOM = booleanPreferencesKey("wv_built_in_zoom")
        val WV_DISPLAY_ZOOM = booleanPreferencesKey("wv_display_zoom")
        val WV_WIDE_VIEWPORT = booleanPreferencesKey("wv_wide_viewport")
        val WV_OVERVIEW_MODE = booleanPreferencesKey("wv_overview_mode")
        val WV_SAFE_BROWSING = booleanPreferencesKey("wv_safe_browsing")
        val WV_ALGO_DARK = booleanPreferencesKey("wv_algo_dark")
        val WV_DOM_STORAGE = booleanPreferencesKey("wv_dom_storage")
        val WV_DATABASE = booleanPreferencesKey("wv_database")
        val WV_BLOCK_NET_IMAGES = booleanPreferencesKey("wv_block_net_images")
        val WV_AUTO_IMAGES = booleanPreferencesKey("wv_auto_images")
        val WV_ALLOW_FILE = booleanPreferencesKey("wv_allow_file")
        val WV_ALLOW_CONTENT = booleanPreferencesKey("wv_allow_content")
        val WV_MEDIA_GESTURE = booleanPreferencesKey("wv_media_gesture")
        val WV_JS_OPEN_WINDOWS = booleanPreferencesKey("wv_js_open_windows")
        val WV_MULTI_WINDOWS = booleanPreferencesKey("wv_multi_windows")
        val WV_GEOLOCATION = booleanPreferencesKey("wv_geolocation")
        val WV_DEBUGGING = booleanPreferencesKey("wv_debugging")
        val WV_OFFSCREEN_PRE_RASTER = booleanPreferencesKey("wv_offscreen_pre_raster")
        val WV_NEED_INITIAL_FOCUS = booleanPreferencesKey("wv_need_initial_focus")
        val WV_AUDIO_MUTED = booleanPreferencesKey("wv_audio_muted")
        val WV_BF_CACHE = booleanPreferencesKey("wv_bf_cache")
        val WV_PAYMENT_REQUEST = booleanPreferencesKey("wv_payment_request")
        val WV_WEBAUTHN = booleanPreferencesKey("wv_webauthn")
        val WV_DISABLE_ACTION_EXTRAS = booleanPreferencesKey("wv_disable_action_extras")
        val WV_JS_TIMERS_PAUSED = booleanPreferencesKey("wv_js_timers_paused")
        val WV_MIXED_CONTENT = stringPreferencesKey("wv_mixed_content")
        val WV_CACHE_OPTION = stringPreferencesKey("wv_cache_option")
        val WV_LAYOUT_OPTION = stringPreferencesKey("wv_layout_option")
        val WV_RENDERING_OPTION = stringPreferencesKey("wv_rendering_option")
        val WV_OVERSCROLL_OPTION = stringPreferencesKey("wv_overscroll_option")
        val WV_RENDERER_PRIORITY = stringPreferencesKey("wv_renderer_priority")
    }

    private fun readWebViewSettings(prefs: Preferences): SystemWebViewSettings {
        val mixedName = prefs[Keys.WV_MIXED_CONTENT] ?: WebViewMixedContentOption.COMPATIBILITY.name
        val mixedOption = WebViewMixedContentOption.entries.firstOrNull { it.name == mixedName }
            ?: WebViewMixedContentOption.COMPATIBILITY
        val cacheName = prefs[Keys.WV_CACHE_OPTION] ?: WebViewCacheOption.DEFAULT.name
        val cacheOption = WebViewCacheOption.entries.firstOrNull { it.name == cacheName }
            ?: WebViewCacheOption.DEFAULT
        val layoutName = prefs[Keys.WV_LAYOUT_OPTION] ?: WebViewLayoutOption.TEXT_AUTOSIZING.name
        val layoutOption = WebViewLayoutOption.entries.firstOrNull { it.name == layoutName }
            ?: WebViewLayoutOption.TEXT_AUTOSIZING
        val renderName = prefs[Keys.WV_RENDERING_OPTION] ?: WebViewRenderingOption.HARDWARE.name
        val renderOption = WebViewRenderingOption.entries.firstOrNull { it.name == renderName }
            ?: WebViewRenderingOption.HARDWARE
        val overScrollName = prefs[Keys.WV_OVERSCROLL_OPTION] ?: WebViewOverScrollOption.IF_CONTENT_SCROLLS.name
        val overScrollOption = WebViewOverScrollOption.entries.firstOrNull { it.name == overScrollName }
            ?: WebViewOverScrollOption.IF_CONTENT_SCROLLS
        val priorityName = prefs[Keys.WV_RENDERER_PRIORITY] ?: WebViewRendererPriorityOption.BOUND.name
        val priorityOption = WebViewRendererPriorityOption.entries.firstOrNull { it.name == priorityName }
            ?: WebViewRendererPriorityOption.BOUND

        return SystemWebViewSettings(
            textZoomPercent = prefs[Keys.WV_TEXT_ZOOM] ?: 100,
            defaultFontSize = prefs[Keys.WV_DEFAULT_FONT_SIZE] ?: 16,
            minimumFontSize = prefs[Keys.WV_MIN_FONT_SIZE] ?: 8,
            defaultFixedFontSize = prefs[Keys.WV_FIXED_FONT_SIZE] ?: 13,
            supportZoom = prefs[Keys.WV_SUPPORT_ZOOM] ?: true,
            builtInZoomControls = prefs[Keys.WV_BUILT_IN_ZOOM] ?: true,
            displayZoomControls = prefs[Keys.WV_DISPLAY_ZOOM] ?: false,
            useWideViewPort = prefs[Keys.WV_WIDE_VIEWPORT] ?: true,
            loadWithOverviewMode = prefs[Keys.WV_OVERVIEW_MODE] ?: true,
            safeBrowsingEnabled = prefs[Keys.WV_SAFE_BROWSING] ?: true,
            algorithmicDarkeningAllowed = prefs[Keys.WV_ALGO_DARK] ?: true,
            domStorageEnabled = prefs[Keys.WV_DOM_STORAGE] ?: true,
            databaseEnabled = prefs[Keys.WV_DATABASE] ?: true,
            blockNetworkImage = prefs[Keys.WV_BLOCK_NET_IMAGES] ?: false,
            loadsImagesAutomatically = prefs[Keys.WV_AUTO_IMAGES] ?: true,
            allowFileAccess = prefs[Keys.WV_ALLOW_FILE] ?: false,
            allowContentAccess = prefs[Keys.WV_ALLOW_CONTENT] ?: false,
            mediaPlaybackRequiresUserGesture = prefs[Keys.WV_MEDIA_GESTURE] ?: true,
            jsCanOpenWindowsAutomatically = prefs[Keys.WV_JS_OPEN_WINDOWS] ?: false,
            supportMultipleWindows = prefs[Keys.WV_MULTI_WINDOWS] ?: false,
            geolocationEnabled = prefs[Keys.WV_GEOLOCATION] ?: false,
            webContentsDebuggingEnabled = prefs[Keys.WV_DEBUGGING] ?: false,
            offscreenPreRaster = prefs[Keys.WV_OFFSCREEN_PRE_RASTER] ?: false,
            needInitialFocus = prefs[Keys.WV_NEED_INITIAL_FOCUS] ?: true,
            audioMuted = prefs[Keys.WV_AUDIO_MUTED] ?: false,
            backForwardCacheEnabled = prefs[Keys.WV_BF_CACHE] ?: true,
            paymentRequestEnabled = prefs[Keys.WV_PAYMENT_REQUEST] ?: false,
            webAuthnEnabled = prefs[Keys.WV_WEBAUTHN] ?: true,
            disableActionModeExtras = prefs[Keys.WV_DISABLE_ACTION_EXTRAS] ?: false,
            jsTimersPaused = prefs[Keys.WV_JS_TIMERS_PAUSED] ?: false,
            mixedContentOption = mixedOption,
            cacheOption = cacheOption,
            layoutOption = layoutOption,
            renderingOption = renderOption,
            overScrollOption = overScrollOption,
            rendererPriorityOption = priorityOption
        ).normalized()
    }

    val settings: Flow<PrivacySettings> = context.privacyDataStore.data.map { prefs ->
        val engineName = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.DUCKDUCKGO.name
        val engine = SearchEngine.entries.firstOrNull { it.name == engineName } ?: SearchEngine.DUCKDUCKGO
        val uaName = prefs[Keys.USER_AGENT_MODE] ?: UserAgentMode.MOBILE.name
        val uaMode = UserAgentMode.entries.firstOrNull { it.name == uaName } ?: UserAgentMode.MOBILE
        val dohName = prefs[Keys.DOH_PROVIDER] ?: DohProvider.CLOUDFLARE.name
        val doh = DohProvider.entries.firstOrNull { it.name == dohName } ?: DohProvider.CLOUDFLARE

        PrivacySettings(
            trackerBlockingEnabled = prefs[Keys.TRACKER_BLOCKING] ?: true,
            httpsUpgradeEnabled = prefs[Keys.HTTPS_UPGRADE] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            gpcEnabled = prefs[Keys.GPC_ENABLED] ?: true,
            javascriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: true,
            searchEngine = engine,
            webmasterModeEnabled = prefs[Keys.WEBMASTER_MODE_ENABLED] ?: false,
            userAgentMode = uaMode,
            adBlockingEnabled = prefs[Keys.AD_BLOCKING_ENABLED] ?: true,
            stealthModeEnabled = prefs[Keys.STEALTH_MODE_ENABLED] ?: true,
            dohProvider = doh,
            webViewSettings = readWebViewSettings(prefs)
        )
    }

    suspend fun setTrackerBlocking(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.TRACKER_BLOCKING] = enabled }
    }

    suspend fun setHttpsUpgrade(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.HTTPS_UPGRADE] = enabled }
    }

    suspend fun setBlockThirdPartyCookies(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.BLOCK_THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setGpcEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.GPC_ENABLED] = enabled }
    }

    suspend fun setJavascriptEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.DARK_MODE_ENABLED] = enabled }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.privacyDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setWebmasterModeEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.WEBMASTER_MODE_ENABLED] = enabled }
    }

    suspend fun setUserAgentMode(mode: UserAgentMode) {
        context.privacyDataStore.edit { it[Keys.USER_AGENT_MODE] = mode.name }
    }

    suspend fun setAdBlockingEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.AD_BLOCKING_ENABLED] = enabled }
    }

    suspend fun setStealthModeEnabled(enabled: Boolean) {
        context.privacyDataStore.edit { it[Keys.STEALTH_MODE_ENABLED] = enabled }
    }

    suspend fun setDohProvider(provider: DohProvider) {
        context.privacyDataStore.edit { it[Keys.DOH_PROVIDER] = provider.name }
    }

    suspend fun updateSystemWebViewSettings(transform: (SystemWebViewSettings) -> SystemWebViewSettings) {
        context.privacyDataStore.edit { prefs ->
            val current = readWebViewSettings(prefs)
            val next = transform(current).normalized()
            prefs[Keys.WV_TEXT_ZOOM] = next.textZoomPercent
            prefs[Keys.WV_DEFAULT_FONT_SIZE] = next.defaultFontSize
            prefs[Keys.WV_MIN_FONT_SIZE] = next.minimumFontSize
            prefs[Keys.WV_FIXED_FONT_SIZE] = next.defaultFixedFontSize
            prefs[Keys.WV_SUPPORT_ZOOM] = next.supportZoom
            prefs[Keys.WV_BUILT_IN_ZOOM] = next.builtInZoomControls
            prefs[Keys.WV_DISPLAY_ZOOM] = next.displayZoomControls
            prefs[Keys.WV_WIDE_VIEWPORT] = next.useWideViewPort
            prefs[Keys.WV_OVERVIEW_MODE] = next.loadWithOverviewMode
            prefs[Keys.WV_SAFE_BROWSING] = next.safeBrowsingEnabled
            prefs[Keys.WV_ALGO_DARK] = next.algorithmicDarkeningAllowed
            prefs[Keys.WV_DOM_STORAGE] = next.domStorageEnabled
            prefs[Keys.WV_DATABASE] = next.databaseEnabled
            prefs[Keys.WV_BLOCK_NET_IMAGES] = next.blockNetworkImage
            prefs[Keys.WV_AUTO_IMAGES] = next.loadsImagesAutomatically
            prefs[Keys.WV_ALLOW_FILE] = next.allowFileAccess
            prefs[Keys.WV_ALLOW_CONTENT] = next.allowContentAccess
            prefs[Keys.WV_MEDIA_GESTURE] = next.mediaPlaybackRequiresUserGesture
            prefs[Keys.WV_JS_OPEN_WINDOWS] = next.jsCanOpenWindowsAutomatically
            prefs[Keys.WV_MULTI_WINDOWS] = next.supportMultipleWindows
            prefs[Keys.WV_GEOLOCATION] = next.geolocationEnabled
            prefs[Keys.WV_DEBUGGING] = next.webContentsDebuggingEnabled
            prefs[Keys.WV_OFFSCREEN_PRE_RASTER] = next.offscreenPreRaster
            prefs[Keys.WV_NEED_INITIAL_FOCUS] = next.needInitialFocus
            prefs[Keys.WV_AUDIO_MUTED] = next.audioMuted
            prefs[Keys.WV_BF_CACHE] = next.backForwardCacheEnabled
            prefs[Keys.WV_PAYMENT_REQUEST] = next.paymentRequestEnabled
            prefs[Keys.WV_WEBAUTHN] = next.webAuthnEnabled
            prefs[Keys.WV_DISABLE_ACTION_EXTRAS] = next.disableActionModeExtras
            prefs[Keys.WV_JS_TIMERS_PAUSED] = next.jsTimersPaused
            prefs[Keys.WV_MIXED_CONTENT] = next.mixedContentOption.name
            prefs[Keys.WV_CACHE_OPTION] = next.cacheOption.name
            prefs[Keys.WV_LAYOUT_OPTION] = next.layoutOption.name
            prefs[Keys.WV_RENDERING_OPTION] = next.renderingOption.name
            prefs[Keys.WV_OVERSCROLL_OPTION] = next.overScrollOption.name
            prefs[Keys.WV_RENDERER_PRIORITY] = next.rendererPriorityOption.name
        }
    }

    suspend fun resetSystemWebViewSettings() {
        val defaults = SystemWebViewSettings()
        updateSystemWebViewSettings { defaults }
    }
}
