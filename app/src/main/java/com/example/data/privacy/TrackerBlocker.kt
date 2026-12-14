package com.example.data.privacy

import java.net.URI

data class TrackerMatch(
    val url: String,
    val host: String,
    val category: String
)

enum class PrivacyGrade(val letter: String, val labelAr: String) {
    A("A", "حماية ممتازة"),
    B("B", "حماية جيدة"),
    C("C", "تشفير غير مكتمل"),
    D("D", "اتصال غير مشفر")
}

object TrackerBlocker {

    private val trackerCategories = mapOf(
        "doubleclick.net" to "إعلانات وتتبع",
        "googlesyndication.com" to "شبكة إعلانية",
        "googleadservices.com" to "تتبع التحويلات",
        "google-analytics.com" to "تحليلات سلوكية",
        "googletagmanager.com" to "إدارة المتعقبات",
        "adservice.google.com" to "شبكة إعلانية",
        "facebook.net" to "متعقب اجتماعي",
        "connect.facebook.net" to "بكسل تتبع",
        "pixel.facebook.com" to "بكسل تتبع",
        "analytics.tiktok.com" to "تحليلات سلوكية",
        "ads.twitter.com" to "شبكة إعلانية",
        "analytics.twitter.com" to "تحليلات سلوكية",
        "bat.bing.com" to "تتبع إعلاني",
        "clarity.ms" to "تسجيل الجلسات",
        "hotjar.com" to "خرائط حرارية",
        "mixpanel.com" to "تحليلات سلوكية",
        "segment.io" to "تجميع بيانات",
        "segment.com" to "تجميع بيانات",
        "amplitude.com" to "تحليلات سلوكية",
        "scorecardresearch.com" to "قياس الجمهور",
        "quantserve.com" to "تتبع إعلاني",
        "criteo.com" to "إعادة استهداف",
        "criteo.net" to "إعادة استهداف",
        "taboola.com" to "محتوى ممول",
        "outbrain.com" to "محتوى ممول",
        "pubmatic.com" to "مزاد إعلاني",
        "rubiconproject.com" to "مزاد إعلاني",
        "adnxs.com" to "مزاد إعلاني",
        "openx.net" to "مزاد إعلاني",
        "casalemedia.com" to "مزاد إعلاني",
        "amazon-adsystem.com" to "شبكة إعلانية",
        "chartbeat.com" to "تحليلات سلوكية",
        "appsflyer.com" to "تتبع الإحالات",
        "adjust.com" to "تتبع الإحالات",
        "branch.io" to "تتبع الروابط",
        "newrelic.com" to "مراقبة عن بعد",
        "nr-data.net" to "مراقبة عن بعد",
        "fullstory.com" to "تسجيل الجلسات",
        "optimizely.com" to "اختبار وتتبع",
        "demdex.net" to "ملفات تعريف تسويقية",
        "omtrdc.net" to "تحليلات Adobe",
        "krxd.net" to "ملفات تعريف تسويقية",
        "bluekai.com" to "تجميع بيانات",
        "adsrvr.org" to "مزاد إعلاني",
        "moatads.com" to "قياس الإعلانات",
        "serving-sys.com" to "شبكة إعلانية"
    )

    private val adPopupDomains = mapOf(
        "popads.net" to "نوافذ منبثقة",
        "popcash.net" to "نوافذ منبثقة",
        "propellerads.com" to "إعلانات منبثقة",
        "adsterra.com" to "إعلانات منبثقة",
        "exoclick.com" to "شبكة إعلانية",
        "mgid.com" to "إعلانات مدمجة",
        "revcontent.com" to "محتوى ممول",
        "zedo.com" to "شبكة إعلانية",
        "yieldmo.com" to "شبكة إعلانية",
        "smartadserver.com" to "خادم إعلانات",
        "sharethrough.com" to "إعلانات مدمجة",
        "mediavine.com" to "شبكة إعلانية",
        "adthrive.com" to "شبكة إعلانية",
        "ezoic.net" to "شبكة إعلانية",
        "bidswitch.net" to "مزاد إعلاني",
        "ads.yahoo.com" to "شبكة إعلانية",
        "pagead2.googlesyndication.com" to "إعلانات Google",
        "tpc.googlesyndication.com" to "إعلانات Google"
    )

    private val thirdPartyAdPathIndicators = listOf(
        "/pagead/",
        "/adserver/",
        "/ads/ad",
        "popunder",
        "banner_ad",
        "prebid.js",
        "adsby"
    )

    fun matchTracker(requestUrl: String, pageUrl: String?): TrackerMatch? {
        return matchRequest(
            requestUrl = requestUrl,
            pageUrl = pageUrl,
            blockTrackers = true,
            blockAds = true
        )
    }

    fun matchRequest(
        requestUrl: String,
        pageUrl: String?,
        blockTrackers: Boolean,
        blockAds: Boolean
    ): TrackerMatch? {
        if (!blockTrackers && !blockAds) return null
        val parsedReq = runCatching { URI(requestUrl) }.getOrNull() ?: return null
        val requestHost = parsedReq.host?.lowercase() ?: return null
        val pageHost = runCatching { pageUrl?.let { URI(it).host?.lowercase() } }.getOrNull()

        // Never block first-party requests on the same root domain
        if (pageHost != null && (requestHost == pageHost || requestHost.endsWith(".$pageHost"))) {
            return null
        }

        if (blockAds) {
            for ((domain, category) in adPopupDomains) {
                if (requestHost == domain || requestHost.endsWith(".$domain")) {
                    return TrackerMatch(url = requestUrl, host = requestHost, category = category)
                }
            }
        }

        if (blockTrackers) {
            for ((domain, category) in trackerCategories) {
                if (requestHost == domain || requestHost.endsWith(".$domain")) {
                    return TrackerMatch(url = requestUrl, host = requestHost, category = category)
                }
            }
        }

        if (blockAds) {
            val lowerPathAndQuery = ((parsedReq.path ?: "") + (parsedReq.query ?: "")).lowercase()
            if (thirdPartyAdPathIndicators.any { lowerPathAndQuery.contains(it) }) {
                return TrackerMatch(url = requestUrl, host = requestHost, category = "إعلانات")
            }
        }

        return null
    }

    fun computeGrade(url: String, trackerBlockingEnabled: Boolean, blockedCount: Int): PrivacyGrade {
        val isHttps = url.startsWith("https://", ignoreCase = true) || url.startsWith("about:")
        if (!isHttps) return PrivacyGrade.D
        if (!trackerBlockingEnabled && blockedCount == 0) return PrivacyGrade.C
        return if (blockedCount > 0 || trackerBlockingEnabled) PrivacyGrade.A else PrivacyGrade.B
    }
}
