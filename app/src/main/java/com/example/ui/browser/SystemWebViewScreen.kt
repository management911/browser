package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Tab
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SystemWebViewDiagnostics
import com.example.data.local.SystemWebViewDiagnosticsSnapshot
import com.example.data.local.SystemWebViewFeatureFilter
import com.example.data.local.SystemWebViewSettings
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class SystemWebViewUiTab(val labelAr: String, val testTag: String) {
    OVERVIEW_AND_TASKS("نظرة عامة والمهام", "wv_tab_overview"),
    DISPLAY_AND_ENGINE("العرض والمحرك", "wv_tab_display"),
    SECURITY_AND_DATA("الأمان والبيانات", "wv_tab_security"),
    FEATURE_MATRIX("خصائص النظام", "wv_tab_features")
}

@Composable
fun SystemWebViewScreen(
    settings: SystemWebViewSettings,
    pooledTabCount: Int,
    safeBrowsingStatus: String?,
    onUpdateSettings: ((SystemWebViewSettings) -> SystemWebViewSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onClearWebViewCache: () -> Unit,
    onClearWebStorage: () -> Unit,
    onClearAllCookies: () -> Unit,
    onClearSessionCookies: () -> Unit,
    onClearWebViewHistory: () -> Unit,
    onClearHttpAuthCache: () -> Unit,
    onToggleJsTimersPaused: () -> Unit,
    onInitializeSafeBrowsing: () -> Unit,
    onOpenSafeBrowsingPolicy: () -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    var diagnosticsRefreshTick by remember { mutableIntStateOf(0) }
    val diagnostics by produceState(
        initialValue = SystemWebViewDiagnosticsSnapshot(
            packageName = "com.google.android.webview",
            appLabel = "Android System WebView",
            versionName = "...",
            versionCode = 0L,
            isMultiProcessEnabled = false,
            defaultUserAgent = "",
            variationsHeader = "...",
            safeBrowsingPrivacyPolicyUrl = null,
            acceptCookie = true,
            hasCookies = false,
            devToolsIntent = null,
            appDetailsIntent = null,
            systemWebViewChooserIntent = null,
            features = emptyList()
        ),
        key1 = context,
        key2 = diagnosticsRefreshTick
    ) {
        value = withContext(Dispatchers.IO) {
            SystemWebViewDiagnostics.readSnapshot(context)
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var featureQuery by remember { mutableStateOf("") }
    var featureFilter by remember { mutableStateOf(SystemWebViewFeatureFilter.ALL) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_system_webview_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "إغلاق خيارات Android System WebView"
                                )
                            }
                            Column {
                                Text(
                                    text = "Android System WebView",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${diagnostics.appLabel} • v${diagnostics.versionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrivacyEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        TextButton(
                            onClick = onResetDefaults,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("system_webview_reset_button")
                        ) {
                            Icon(
                                Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("الافتراضي")
                        }
                    }

                    ScrollableTabRow(
                        selectedTabIndex = selectedTabIndex,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        SystemWebViewUiTab.entries.forEachIndexed { index, tab ->
                            Tab(
                                selected = selectedTabIndex == index,
                                onClick = { selectedTabIndex = index },
                                text = { Text(tab.labelAr, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (SystemWebViewUiTab.entries[selectedTabIndex]) {
                    SystemWebViewUiTab.OVERVIEW_AND_TASKS -> {
                        item(key = "overview_tasks_tab") {
                            SystemWebViewOverviewAndTasksTab(
                                diagnostics = diagnostics,
                                settings = settings,
                                pooledTabCount = pooledTabCount,
                                safeBrowsingStatus = safeBrowsingStatus,
                                onRefreshDiagnostics = { diagnosticsRefreshTick++ },
                                onClearWebViewCache = onClearWebViewCache,
                                onClearWebStorage = onClearWebStorage,
                                onClearAllCookies = {
                                    onClearAllCookies()
                                    diagnosticsRefreshTick++
                                },
                                onClearSessionCookies = {
                                    onClearSessionCookies()
                                    diagnosticsRefreshTick++
                                },
                                onClearWebViewHistory = onClearWebViewHistory,
                                onClearHttpAuthCache = onClearHttpAuthCache,
                                onToggleJsTimersPaused = onToggleJsTimersPaused,
                                onInitializeSafeBrowsing = onInitializeSafeBrowsing,
                                onOpenSafeBrowsingPolicy = onOpenSafeBrowsingPolicy,
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                    SystemWebViewUiTab.DISPLAY_AND_ENGINE -> {
                        item(key = "display_engine_tab") {
                            SystemWebViewDisplayAndEngineTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings
                            )
                        }
                    }
                    SystemWebViewUiTab.SECURITY_AND_DATA -> {
                        item(key = "security_data_tab") {
                            SystemWebViewSecurityAndDataTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings
                            )
                        }
                    }
                    SystemWebViewUiTab.FEATURE_MATRIX -> {
                        item(key = "feature_matrix_tab") {
                            SystemWebViewFeatureMatrixTab(
                                diagnostics = diagnostics,
                                query = featureQuery,
                                filter = featureFilter,
                                onQueryChange = { featureQuery = it },
                                onFilterChange = { featureFilter = it },
                                onRefreshDiagnostics = { diagnosticsRefreshTick++ }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WebViewSectionHeaderTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = BinaryCyan,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
internal fun WebViewToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
internal fun WebViewSliderCard(
    title: String,
    valueLabel: String,
    value: Int,
    valueRange: IntRange,
    stepSize: Int,
    testTag: String,
    onValueChange: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = valueLabel,
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = BinaryCyan
                )
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / stepSize.toFloat()).roundToInt() * stepSize)
                        .coerceIn(valueRange.first, valueRange.last)
                    onValueChange(snapped)
                },
                valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
