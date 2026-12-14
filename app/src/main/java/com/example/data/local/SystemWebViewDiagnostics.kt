package com.example.data.local

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebSettings
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

enum class SystemWebViewFeatureFilter(val labelAr: String) {
    ALL("الكل"),
    SUPPORTED("مدعوم"),
    UNSUPPORTED("غير مدعوم")
}

data class SystemWebViewFeatureItem(
    val apiName: String,
    val titleAr: String,
    val descriptionAr: String,
    val supported: Boolean
)

data class SystemWebViewDiagnosticsSnapshot(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val versionCode: Long,
    val isMultiProcessEnabled: Boolean,
    val defaultUserAgent: String,
    val variationsHeader: String,
    val safeBrowsingPrivacyPolicyUrl: String?,
    val acceptCookie: Boolean,
    val hasCookies: Boolean,
    val devToolsIntent: Intent?,
    val appDetailsIntent: Intent?,
    val systemWebViewChooserIntent: Intent?,
    val features: List<SystemWebViewFeatureItem>
)

object SystemWebViewDiagnostics {

    fun filterFeatures(
        features: List<SystemWebViewFeatureItem>,
        query: String,
        filter: SystemWebViewFeatureFilter
    ): List<SystemWebViewFeatureItem> {
        val q = query.trim().lowercase()
        return features.filter { item ->
            val matchesFilter = when (filter) {
                SystemWebViewFeatureFilter.ALL -> true
                SystemWebViewFeatureFilter.SUPPORTED -> item.supported
                SystemWebViewFeatureFilter.UNSUPPORTED -> !item.supported
            }
            val matchesQuery = q.isEmpty() ||
                item.apiName.lowercase().contains(q) ||
                item.titleAr.lowercase().contains(q) ||
                item.descriptionAr.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    fun readSnapshot(context: Context): SystemWebViewDiagnosticsSnapshot {
        val pkgInfo: PackageInfo? = runCatching {
            WebViewCompat.getCurrentWebViewPackage(context)
        }.getOrNull()

        val pkgName = pkgInfo?.packageName ?: "com.google.android.webview"
        val versionName = pkgInfo?.versionName ?: "System Default"
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
            else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else 0L

        val appLabel = runCatching {
            val ai = pkgInfo?.applicationInfo
            if (ai != null) context.packageManager.getApplicationLabel(ai).toString()
            else "Android System WebView"
        }.getOrDefault("Android System WebView")

        val isMultiProcess = runCatching { WebViewCompat.isMultiProcessEnabled() }.getOrDefault(false)
        val defaultUa = runCatching { WebSettings.getDefaultUserAgent(context) }
            .getOrDefault("Mozilla/5.0 (Linux; Android)")

        val variations = if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.GET_VARIATIONS_HEADER) }.getOrDefault(false)) {
            runCatching { WebViewCompat.getVariationsHeader() }.getOrDefault("").ifBlank { "غير متوفر" }
        } else {
            "غير مدعوم"
        }

        val sbPolicyUrl = if (runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_PRIVACY_POLICY_URL) }.getOrDefault(false)) {
            runCatching { WebViewCompat.getSafeBrowsingPrivacyPolicyUrl().toString() }.getOrNull()
        } else {
            null
        }

        val acceptCookie = runCatching { CookieManager.getInstance().acceptCookie() }.getOrDefault(false)
        val hasCookies = runCatching { CookieManager.getInstance().hasCookies() }.getOrDefault(false)

        val devToolsCandidate = Intent().apply {
            component = ComponentName(pkgName, "org.chromium.android_webview.devui.MainActivity")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val devToolsIntent = devToolsCandidate.takeIf {
            runCatching { context.packageManager.resolveActivity(it, 0) != null }.getOrDefault(false)
        }

        val appDetailsCandidate = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkgName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val appDetailsIntent = appDetailsCandidate.takeIf {
            runCatching { context.packageManager.resolveActivity(it, 0) != null }.getOrDefault(false)
        }

        val chooserCandidate = Intent(Settings.ACTION_WEBVIEW_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserIntent = chooserCandidate.takeIf {
            runCatching { context.packageManager.resolveActivity(it, 0) != null }.getOrDefault(false)
        }

        return SystemWebViewDiagnosticsSnapshot(
            packageName = pkgName,
            appLabel = appLabel,
            versionName = versionName,
            versionCode = versionCode,
            isMultiProcessEnabled = isMultiProcess,
            defaultUserAgent = defaultUa,
            variationsHeader = variations,
            safeBrowsingPrivacyPolicyUrl = sbPolicyUrl,
            acceptCookie = acceptCookie,
            hasCookies = hasCookies,
            devToolsIntent = devToolsIntent,
            appDetailsIntent = appDetailsIntent,
            systemWebViewChooserIntent = chooserIntent,
            features = probeFeatureMatrix()
        )
    }

    private fun probeFeatureMatrix(): List<SystemWebViewFeatureItem> {
        fun check(feature: String): Boolean = runCatching {
            WebViewFeature.isFeatureSupported(feature)
        }.getOrDefault(false)

        return listOf(
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.SAFE_BROWSING_ENABLE,
                titleAr = "التصفح الآمن (Safe Browsing)",
                descriptionAr = "حماية مدمجة ضد المواقع الخبيثة والتصيد",
                supported = check(WebViewFeature.SAFE_BROWSING_ENABLE)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.START_SAFE_BROWSING,
                titleAr = "تهيئة Safe Browsing",
                descriptionAr = "بدء محرك فحص التصفح الآمن في الخلفية",
                supported = check(WebViewFeature.START_SAFE_BROWSING)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.ALGORITHMIC_DARKENING,
                titleAr = "التعتيم الخوارزمي (Algorithmic Darkening)",
                descriptionAr = "تكييف صفحات الويب تلقائياً مع الوضع الداكن",
                supported = check(WebViewFeature.ALGORITHMIC_DARKENING)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.FORCE_DARK,
                titleAr = "الوضع الداكن الإجباري (Force Dark)",
                descriptionAr = "دعم التعتيم القسري على إصدارات أندرويد الأقدم",
                supported = check(WebViewFeature.FORCE_DARK)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.BACK_FORWARD_CACHE,
                titleAr = "كاش التنقل الفوري (BF Cache)",
                descriptionAr = "تسريع الرجوع والتقدم الفوري بين الصفحات",
                supported = check(WebViewFeature.BACK_FORWARD_CACHE)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.MUTE_AUDIO,
                titleAr = "كتم صوت التبويب (Mute Audio)",
                descriptionAr = "كتم جميع الأصوات الخارجة من WebView على مستوى المحرك",
                supported = check(WebViewFeature.MUTE_AUDIO)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.WEB_AUTHENTICATION,
                titleAr = "مصادقة الويب (WebAuthn / Passkeys)",
                descriptionAr = "دعم مفاتيح المرور والمصادقة الحيوية للمواقع",
                supported = check(WebViewFeature.WEB_AUTHENTICATION)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.PAYMENT_REQUEST,
                titleAr = "واجهة Payment Request",
                descriptionAr = "تمكين أو حظر طلبات الدفع المدمجة داخل المتصفح",
                supported = check(WebViewFeature.PAYMENT_REQUEST)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.MULTI_PROFILE,
                titleAr = "تعدد الملفات الشخصية (Multi-Profile)",
                descriptionAr = "عزل الكوكيز والتخزين في ملفات متعددة داخل المحرك",
                supported = check(WebViewFeature.MULTI_PROFILE)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.DELETE_BROWSING_DATA,
                titleAr = "حذف بيانات التصفح المتوافق",
                descriptionAr = "مسح كاش وتخزين الويب عبر WebStorageCompat",
                supported = check(WebViewFeature.DELETE_BROWSING_DATA)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.DOCUMENT_START_SCRIPT,
                titleAr = "حقن السكربت قبل التحميل",
                descriptionAr = "تنفيذ سكربتات الحماية قبل تحليل DOM الصفحة",
                supported = check(WebViewFeature.DOCUMENT_START_SCRIPT)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.WEB_MESSAGE_LISTENER,
                titleAr = "قناة رسائل الويب الآمنة",
                descriptionAr = "تواصل ثنائي الاتجاه مع الصفحات بدون مخاطر",
                supported = check(WebViewFeature.WEB_MESSAGE_LISTENER)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.PROXY_OVERRIDE,
                titleAr = "توجيه البروكسي (Proxy Override)",
                descriptionAr = "تخصيص مسار الشبكة وبروكسي محرك WebView",
                supported = check(WebViewFeature.PROXY_OVERRIDE)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE,
                titleAr = "مراقب استجابة المعالج (Renderer Client)",
                descriptionAr = "كشف توقف عملية التصيير وإدارتها بأمان",
                supported = check(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST,
                titleAr = "التحكم في ترويسة X-Requested-With",
                descriptionAr = "تقييد إرسال هوية حزمة التطبيق للمواقع",
                supported = check(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.USER_AGENT_METADATA,
                titleAr = "بيانات User-Agent Client Hints",
                descriptionAr = "تعديل ترويسات Sec-CH-UA وبيانات الجهاز",
                supported = check(WebViewFeature.USER_AGENT_METADATA)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.OFF_SCREEN_PRERASTER,
                titleAr = "التصيير المسبق خارج الشاشة (Offscreen Pre-Raster)",
                descriptionAr = "تحضير الأجزاء المجاورة لتمرير أكثر سلاسة",
                supported = check(WebViewFeature.OFF_SCREEN_PRERASTER)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.DISABLED_ACTION_MODE_MENU_ITEMS,
                titleAr = "تخصيص قائمة تحديد النص",
                descriptionAr = "إخفاء أو إظهار المشاركة والبحث في قائمة التحديد",
                supported = check(WebViewFeature.DISABLED_ACTION_MODE_MENU_ITEMS)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.GET_VARIATIONS_HEADER,
                titleAr = "قراءة ترويسة Variations",
                descriptionAr = "عرض معرف تجارب Chromium لمحرك WebView",
                supported = check(WebViewFeature.GET_VARIATIONS_HEADER)
            ),
            SystemWebViewFeatureItem(
                apiName = WebViewFeature.SAFE_BROWSING_PRIVACY_POLICY_URL,
                titleAr = "رابط سياسة خصوصية التصفح الآمن",
                descriptionAr = "توفير رابط سياسة Safe Browsing الرسمي للنظام",
                supported = check(WebViewFeature.SAFE_BROWSING_PRIVACY_POLICY_URL)
            )
        )
    }
}
