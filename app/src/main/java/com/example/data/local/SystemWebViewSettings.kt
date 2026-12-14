package com.example.data.local

import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView

enum class WebViewMixedContentOption(val modeValue: Int, val labelAr: String, val subtitleAr: String) {
    NEVER_ALLOW(
        WebSettings.MIXED_CONTENT_NEVER_ALLOW,
        "صارم (حظر HTTP داخل HTTPS)",
        "يمنع تحميل أي موارد غير مشفرة داخل المواقع الآمنة"
    ),
    COMPATIBILITY(
        WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE,
        "توافقي (الافتراضي)",
        "يسمح ببعض الموارد غير الخطرة مع حظر النصوص والصور الحرجة"
    ),
    ALWAYS_ALLOW(
        WebSettings.MIXED_CONTENT_ALWAYS_ALLOW,
        "السماح دائماً",
        "يسمح بتحميل كل الموارد المختلطة (للاختبار والتوافق)"
    )
}

enum class WebViewCacheOption(val cacheModeInt: Int, val labelAr: String) {
    DEFAULT(WebSettings.LOAD_DEFAULT, "افتراضي (يتبع وضع التخفي)"),
    LOAD_CACHE_ELSE_NETWORK(WebSettings.LOAD_CACHE_ELSE_NETWORK, "تفضيل الكاش عند توفره"),
    LOAD_NO_CACHE(WebSettings.LOAD_NO_CACHE, "تجاوز الكاش (من الشبكة دائماً)"),
    LOAD_CACHE_ONLY(WebSettings.LOAD_CACHE_ONLY, "من الكاش فقط (بدون شبكة)")
}

enum class WebViewLayoutOption(val algorithm: WebSettings.LayoutAlgorithm, val labelAr: String) {
    TEXT_AUTOSIZING(WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING, "تحجيم النص التلقائي (Text Autosizing)"),
    NORMAL(WebSettings.LayoutAlgorithm.NORMAL, "تخطيط قياسي (Normal)")
}

enum class WebViewRenderingOption(val labelAr: String) {
    HARDWARE("تسريع العتاد (Hardware GPU)"),
    SOFTWARE("معالجة برمجية (Software Layer)")
}

enum class WebViewOverScrollOption(val modeInt: Int, val labelAr: String) {
    ALWAYS(View.OVER_SCROLL_ALWAYS, "دائماً (Always)"),
    IF_CONTENT_SCROLLS(View.OVER_SCROLL_IF_CONTENT_SCROLLS, "عند قابلية التمرير (Auto)"),
    NEVER(View.OVER_SCROLL_NEVER, "معطّل (Never)")
}

enum class WebViewRendererPriorityOption(val priorityInt: Int, val labelAr: String, val subtitleAr: String) {
    IMPORTANT(
        WebView.RENDERER_PRIORITY_IMPORTANT,
        "أولوية عالية (Important)",
        "يحافظ على عملية المحرك نشطة لتقليل إعادة تحميل التبويبات"
    ),
    BOUND(
        WebView.RENDERER_PRIORITY_BOUND,
        "أولوية مرتبطة (Bound)",
        "يتبع أهمية التطبيق الأمامية دون أولوية زائدة"
    ),
    WAIVED(
        WebView.RENDERER_PRIORITY_WAIVED,
        "توفير الذاكرة (Waived)",
        "يسمح للنظام بتقليل موارد التبويب في الخلفية لتوفير الذاكرة"
    )
}

data class SystemWebViewSettings(
    val textZoomPercent: Int = 100,
    val defaultFontSize: Int = 16,
    val minimumFontSize: Int = 8,
    val defaultFixedFontSize: Int = 13,
    val supportZoom: Boolean = true,
    val builtInZoomControls: Boolean = true,
    val displayZoomControls: Boolean = false,
    val useWideViewPort: Boolean = true,
    val loadWithOverviewMode: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val algorithmicDarkeningAllowed: Boolean = true,
    val domStorageEnabled: Boolean = true,
    val databaseEnabled: Boolean = true,
    val blockNetworkImage: Boolean = false,
    val loadsImagesAutomatically: Boolean = true,
    val allowFileAccess: Boolean = false,
    val allowContentAccess: Boolean = false,
    val mediaPlaybackRequiresUserGesture: Boolean = true,
    val jsCanOpenWindowsAutomatically: Boolean = false,
    val supportMultipleWindows: Boolean = false,
    val geolocationEnabled: Boolean = false,
    val webContentsDebuggingEnabled: Boolean = false,
    val offscreenPreRaster: Boolean = false,
    val needInitialFocus: Boolean = true,
    val audioMuted: Boolean = false,
    val backForwardCacheEnabled: Boolean = true,
    val paymentRequestEnabled: Boolean = false,
    val webAuthnEnabled: Boolean = true,
    val disableActionModeExtras: Boolean = false,
    val jsTimersPaused: Boolean = false,
    val mixedContentOption: WebViewMixedContentOption = WebViewMixedContentOption.COMPATIBILITY,
    val cacheOption: WebViewCacheOption = WebViewCacheOption.DEFAULT,
    val layoutOption: WebViewLayoutOption = WebViewLayoutOption.TEXT_AUTOSIZING,
    val renderingOption: WebViewRenderingOption = WebViewRenderingOption.HARDWARE,
    val overScrollOption: WebViewOverScrollOption = WebViewOverScrollOption.IF_CONTENT_SCROLLS,
    val rendererPriorityOption: WebViewRendererPriorityOption = WebViewRendererPriorityOption.BOUND
) {
    fun normalized(): SystemWebViewSettings = copy(
        textZoomPercent = textZoomPercent.coerceIn(50, 200),
        defaultFontSize = defaultFontSize.coerceIn(8, 32),
        minimumFontSize = minimumFontSize.coerceIn(1, 24),
        defaultFixedFontSize = defaultFixedFontSize.coerceIn(8, 32)
    )
}
