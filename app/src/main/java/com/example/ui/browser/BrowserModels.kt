package com.example.ui.browser

import com.example.data.local.DohProvider
import com.example.data.network.DohProbeResult
import com.example.data.privacy.PrivacyGrade
import com.example.data.privacy.TrackerMatch
import com.example.data.security.InspectedCertificate
import com.example.data.security.LocalRsaSandboxKey
import com.example.data.security.SiteTlsRsaReport
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "تبويب جديد",
    val url: String = "",
    val isHome: Boolean = true,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedTrackers: List<TrackerMatch> = emptyList(),
    val isBinaryModified: Boolean = false,
    val privacyGrade: PrivacyGrade = PrivacyGrade.A
)

enum class ActiveOverlay {
    NONE,
    TABS,
    BINARY_STUDIO,
    SOURCE_VIEWER,
    RSA_INSPECTOR,
    IMAGE_REPLACER,
    WEBMASTER_SUITE,
    DOH_SETTINGS,
    SYSTEM_WEBVIEW,
    ABOUT,
    BOOKMARKS_AND_SNAPSHOTS,
    PRIVACY_DASHBOARD,
    SETTINGS,
    FIRE_CONFIRM
}

enum class BinaryStudioTab {
    BINARY_STREAM,
    HEX_INSPECTOR,
    HTML_SOURCE,
    BINARY_LAB
}

enum class BinarySourceKind {
    LIVE_DOM,
    RAW_HTTP,
    SELECTED_ELEMENT
}

data class BinaryStudioState(
    val isLoading: Boolean = false,
    val sourceKind: BinarySourceKind = BinarySourceKind.LIVE_DOM,
    val activeTab: BinaryStudioTab = BinaryStudioTab.BINARY_STREAM,
    val currentUrl: String = "",
    val currentTitle: String = "",
    val originalHtml: String = "",
    val workingBytes: ByteArray = ByteArray(0),
    val workingText: String = "",
    val selectedElementId: String? = null,
    val selectedElementPreview: String? = null,
    val pageOffsetBytes: Int = 0,
    val pageSizeBytes: Int = 512,
    val selectedByteIndex: Int? = null,
    val searchQuery: String = "",
    val isBinaryEditMode: Boolean = false,
    val binaryEditDraft: String = "",
    val binaryEditPreviewText: String = "",
    val binaryEditError: String? = null,
    val statusBanner: String? = null,
    val rawStatusCode: Int? = null,
    val rawContentType: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BinaryStudioState) return false
        return isLoading == other.isLoading &&
            sourceKind == other.sourceKind &&
            activeTab == other.activeTab &&
            currentUrl == other.currentUrl &&
            currentTitle == other.currentTitle &&
            originalHtml == other.originalHtml &&
            workingBytes.contentEquals(other.workingBytes) &&
            workingText == other.workingText &&
            selectedElementId == other.selectedElementId &&
            selectedElementPreview == other.selectedElementPreview &&
            pageOffsetBytes == other.pageOffsetBytes &&
            pageSizeBytes == other.pageSizeBytes &&
            selectedByteIndex == other.selectedByteIndex &&
            searchQuery == other.searchQuery &&
            isBinaryEditMode == other.isBinaryEditMode &&
            binaryEditDraft == other.binaryEditDraft &&
            binaryEditPreviewText == other.binaryEditPreviewText &&
            binaryEditError == other.binaryEditError &&
            statusBanner == other.statusBanner &&
            rawStatusCode == other.rawStatusCode &&
            rawContentType == other.rawContentType
    }

    override fun hashCode(): Int {
        var result = isLoading.hashCode()
        result = 31 * result + sourceKind.hashCode()
        result = 31 * result + activeTab.hashCode()
        result = 31 * result + currentUrl.hashCode()
        result = 31 * result + workingBytes.contentHashCode()
        result = 31 * result + workingText.hashCode()
        result = 31 * result + pageOffsetBytes
        return result
    }
}

data class QuickShortcut(
    val title: String,
    val subtitle: String,
    val url: String
)

val DefaultQuickShortcuts = listOf(
    QuickShortcut("DuckDuckGo", "بحث خاص بدون تتبع", "https://duckduckgo.com"),
    QuickShortcut("Wikipedia", "الموسوعة الحرة", "https://ar.wikipedia.org"),
    QuickShortcut("Example", "صفحة خفيفة لاختبار البيناري", "https://example.com"),
    QuickShortcut("GitHub", "مستودعات البرمجة", "https://github.com")
)

enum class CertificateExportFormat(val extension: String, val mimeType: String, val labelAr: String) {
    PEM("pem", "application/x-pem-file", "PEM (.pem)"),
    DER("der", "application/x-x509-ca-cert", "DER (.der)")
}

data class RsaInspectorState(
    val isLoading: Boolean = false,
    val targetUrl: String = "",
    val liveReport: SiteTlsRsaReport? = null,
    val errorMessage: String? = null,
    val editedSubject: String = "",
    val editedIssuer: String = "",
    val editedExponent: String = "65537",
    val editedModulusHex: String = "",
    val editedKeyBits: Int = 2048,
    val hasLocalEditsApplied: Boolean = false,
    val sandboxKey: LocalRsaSandboxKey? = null,
    val signatureTestMessage: String = "BitShield RSA Test",
    val signatureHexResult: String? = null,
    val signatureBinaryResult: String? = null,
    val importedCertificates: List<InspectedCertificate> = emptyList(),
    val selectedCertificate: InspectedCertificate? = null,
    val statusBanner: String? = null
)

data class PageImageItem(
    val index: Int,
    val bsImgId: String,
    val src: String,
    val alt: String,
    val width: Int,
    val height: Int
)

data class ImageReplacerState(
    val isLoading: Boolean = false,
    val isPickingOnPage: Boolean = false,
    val images: List<PageImageItem> = emptyList(),
    val selectedImage: PageImageItem? = null,
    val replacementUrlInput: String = "",
    val replacementDataUriPreview: String? = null,
    val replacedCount: Int = 0,
    val statusBanner: String? = null
)

enum class SourceKind {
    LIVE_DOM,
    RAW_HTTP
}

data class SourceViewerState(
    val isLoading: Boolean = false,
    val sourceKind: SourceKind = SourceKind.LIVE_DOM,
    val currentUrl: String = "",
    val currentTitle: String = "",
    val originalSource: String = "",
    val workingSource: String = "",
    val isEditMode: Boolean = false,
    val wordWrap: Boolean = true,
    val searchQuery: String = "",
    val replaceQuery: String = "",
    val showFindReplaceBar: Boolean = false,
    val statusBanner: String? = null
)

enum class WebmasterTab(val labelAr: String) {
    CONSOLE_AND_PRIVILEGES("التحكم و JS"),
    NETWORK("الشبكة"),
    STORAGE("التخزين والكوكيز"),
    SEO_AUDIT("تحليل SEO")
}

enum class ConsoleSeverity {
    LOG,
    WARNING,
    ERROR,
    DEBUG
}

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val level: ConsoleSeverity,
    val message: String,
    val sourceLine: String = "",
    val timestampLabel: String
)

data class NetworkRequestEntry(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val method: String,
    val isMainFrame: Boolean,
    val isBlocked: Boolean,
    val blockedCategory: String? = null,
    val timestampLabel: String
)

data class StorageItem(
    val key: String,
    val value: String
)

data class MetaTagItem(
    val name: String,
    val content: String
)

data class SeoAuditReport(
    val url: String = "",
    val title: String = "",
    val description: String = "",
    val canonical: String = "",
    val viewport: String = "",
    val robots: String = "",
    val lang: String = "",
    val h1Count: Int = 0,
    val h2Count: Int = 0,
    val linkCount: Int = 0,
    val imgCount: Int = 0,
    val imgsMissingAlt: Int = 0,
    val scriptCount: Int = 0,
    val metaTags: List<MetaTagItem> = emptyList()
)

data class WebmasterState(
    val isLoading: Boolean = false,
    val activeTab: WebmasterTab = WebmasterTab.CONSOLE_AND_PRIVILEGES,
    val jsInput: String = "document.title",
    val lastJsResult: String? = null,
    val consoleLogs: List<ConsoleLogEntry> = emptyList(),
    val networkLogs: List<NetworkRequestEntry> = emptyList(),
    val networkShowBlockedOnly: Boolean = false,
    val designModeEnabled: Boolean = false,
    val outlineModeEnabled: Boolean = false,
    val copyUnlockEnabled: Boolean = false,
    val cookiesString: String = "",
    val localStorageItems: List<StorageItem> = emptyList(),
    val sessionStorageItems: List<StorageItem> = emptyList(),
    val seoReport: SeoAuditReport? = null,
    val statusBanner: String? = null
)

data class DohState(
    val isCheckingAll: Boolean = false,
    val checkingProvider: DohProvider? = null,
    val testDomain: String = "example.com",
    val resultsByProvider: Map<DohProvider, DohProbeResult> = emptyMap(),
    val fastestProvider: DohProvider? = null,
    val lastCheckedTime: String? = null,
    val lastActiveSiteProbe: DohProbeResult? = null,
    val statusBanner: String? = null
)
