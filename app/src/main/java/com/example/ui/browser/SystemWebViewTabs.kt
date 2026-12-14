package com.example.ui.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SystemWebViewDiagnostics
import com.example.data.local.SystemWebViewDiagnosticsSnapshot
import com.example.data.local.SystemWebViewFeatureFilter
import com.example.data.local.SystemWebViewSettings
import com.example.data.local.WebViewCacheOption
import com.example.data.local.WebViewLayoutOption
import com.example.data.local.WebViewMixedContentOption
import com.example.data.local.WebViewOverScrollOption
import com.example.data.local.WebViewRendererPriorityOption
import com.example.data.local.WebViewRenderingOption
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SystemWebViewOverviewAndTasksTab(
    diagnostics: SystemWebViewDiagnosticsSnapshot,
    settings: SystemWebViewSettings,
    pooledTabCount: Int,
    safeBrowsingStatus: String?,
    onRefreshDiagnostics: () -> Unit,
    onClearWebViewCache: () -> Unit,
    onClearWebStorage: () -> Unit,
    onClearAllCookies: () -> Unit,
    onClearSessionCookies: () -> Unit,
    onClearWebViewHistory: () -> Unit,
    onClearHttpAuthCache: () -> Unit,
    onToggleJsTimersPaused: () -> Unit,
    onInitializeSafeBrowsing: () -> Unit,
    onOpenSafeBrowsingPolicy: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val supportedCount = diagnostics.features.count { it.supported }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Provider Information Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Android, contentDescription = null, tint = PrivacyEmerald)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "محرك WebView المدمج في النظام",
                            style = MaterialTheme.typography.titleSmall
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${diagnostics.packageName} • v${diagnostics.versionName} (${diagnostics.versionCode})",
                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                color = BinaryCyan
                            )
                        }
                    }
                    TextButton(
                        onClick = onRefreshDiagnostics,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wv_refresh_diagnostics_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث التشخيص", modifier = Modifier.size(16.dp))
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiagStatusBadge(
                        label = if (diagnostics.isMultiProcessEnabled) "Multi-Process: مفعّل" else "Multi-Process: معطّل",
                        tint = if (diagnostics.isMultiProcessEnabled) PrivacyEmerald else WarningAmber
                    )
                    DiagStatusBadge(
                        label = "تبويبات نشطة: $pooledTabCount",
                        tint = BinaryCyan
                    )
                    DiagStatusBadge(
                        label = if (diagnostics.hasCookies) "Cookies: موجودة" else "Cookies: فارغة",
                        tint = if (diagnostics.hasCookies) FlameOrangeBright else PrivacyEmerald
                    )
                    DiagStatusBadge(
                        label = "الخصائص المدعومة: $supportedCount/${diagnostics.features.size}",
                        tint = PrivacyEmerald
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Default UA: ${diagnostics.defaultUserAgent}",
                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Variations Header: ${diagnostics.variationsHeader}",
                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                color = BinaryCyan.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (diagnostics.devToolsIntent != null) {
                        Button(
                            onClick = {
                                runCatching { context.startActivity(diagnostics.devToolsIntent) }
                                    .onFailure { onShowMessage("تعذر فتح واجهة مطوري WebView بالنظام") }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wv_open_system_devtools_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrivacyEmerald,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Outlined.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("أدوات مطوري WebView")
                        }
                    }
                    if (diagnostics.systemWebViewChooserIntent != null) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(diagnostics.systemWebViewChooserIntent) }
                                    .onFailure { onShowMessage("يتطلب تفعيل خيارات المطور في النظام") }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wv_open_system_chooser_button")
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مزود WebView بالنظام")
                        }
                    }
                    if (diagnostics.appDetailsIntent != null) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(diagnostics.appDetailsIntent) }
                                    .onFailure { onShowMessage("تعذر فتح معلومات الحزمة") }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wv_open_app_info_button")
                        ) {
                            Icon(Icons.Outlined.SettingsApplications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تفاصيل الحزمة")
                        }
                    }
                }
            }
        }

        // Safe Browsing System Task Card
        WebViewSectionHeaderTitle("مهام التصفح الآمن (Safe Browsing)")
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = PrivacyEmerald)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("محرك فحص التصفح الآمن في النظام", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = safeBrowsingStatus
                                ?: "اضغط لتهيئة قاعدة بيانات التصفح الآمن (WebViewCompat.startSafeBrowsing)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (safeBrowsingStatus != null) BinaryCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onInitializeSafeBrowsing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wv_init_safe_browsing_button")
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrivacyEmerald)
                        Spacer(Modifier.width(4.dp))
                        Text("تهيئة Safe Browsing")
                    }
                    OutlinedButton(
                        onClick = onOpenSafeBrowsingPolicy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wv_open_sb_policy_button")
                    ) {
                        Icon(Icons.Outlined.Policy, contentDescription = null, modifier = Modifier.size(16.dp), tint = BinaryCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("سياسة الخصوصية الرسمية")
                    }
                }
            }
        }

        // System Maintenance & Engine Tasks
        WebViewSectionHeaderTitle("مهام الصيانة وإدارة البيانات")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearWebViewCache,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_cache_button")
            ) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp), tint = FlameOrangeBright)
                Spacer(Modifier.width(4.dp))
                Text("مسح الكاش والنماذج")
            }

            OutlinedButton(
                onClick = onClearWebStorage,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_storage_button")
            ) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = BinaryCyan)
                Spacer(Modifier.width(4.dp))
                Text("مسح WebStorage")
            }

            OutlinedButton(
                onClick = onClearAllCookies,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_all_cookies_button")
            ) {
                Icon(Icons.Outlined.Cookie, contentDescription = null, modifier = Modifier.size(16.dp), tint = FlameOrangeBright)
                Spacer(Modifier.width(4.dp))
                Text("مسح كل الكوكيز")
            }

            OutlinedButton(
                onClick = onClearSessionCookies,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_session_cookies_button")
            ) {
                Icon(Icons.Outlined.Cookie, contentDescription = null, modifier = Modifier.size(16.dp), tint = WarningAmber)
                Spacer(Modifier.width(4.dp))
                Text("كوكيز الجلسة")
            }

            OutlinedButton(
                onClick = onClearWebViewHistory,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_history_button")
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = BinaryCyan)
                Spacer(Modifier.width(4.dp))
                Text("مسح سجل التنقل")
            }

            OutlinedButton(
                onClick = onClearHttpAuthCache,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_clear_http_auth_button")
            ) {
                Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrivacyEmerald)
                Spacer(Modifier.width(4.dp))
                Text("بيانات HTTP Auth")
            }

            Button(
                onClick = onToggleJsTimersPaused,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wv_toggle_js_timers_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (settings.jsTimersPaused) WarningAmber else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (settings.jsTimersPaused) Color.Black else MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    if (settings.jsTimersPaused) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (settings.jsTimersPaused) "استئناف مؤقتات JS" else "تجميد مؤقتات JS")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SystemWebViewDisplayAndEngineTab(
    settings: SystemWebViewSettings,
    onUpdateSettings: ((SystemWebViewSettings) -> SystemWebViewSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WebViewSectionHeaderTitle("الخطوط والتكبير (Typography & Zoom)")

        WebViewSliderCard(
            title = "حجم النص (Text Zoom)",
            valueLabel = "${settings.textZoomPercent}%",
            value = settings.textZoomPercent,
            valueRange = 50..200,
            stepSize = 5,
            testTag = "wv_text_zoom_slider",
            onValueChange = { snapped -> onUpdateSettings { it.copy(textZoomPercent = snapped) } }
        )

        WebViewSliderCard(
            title = "حجم الخط الافتراضي (DefaultFontSize)",
            valueLabel = "${settings.defaultFontSize} px",
            value = settings.defaultFontSize,
            valueRange = 8..32,
            stepSize = 1,
            testTag = "wv_default_font_slider",
            onValueChange = { snapped -> onUpdateSettings { it.copy(defaultFontSize = snapped) } }
        )

        WebViewSliderCard(
            title = "الحد الأدنى لحجم الخط (MinimumFontSize)",
            valueLabel = "${settings.minimumFontSize} px",
            value = settings.minimumFontSize,
            valueRange = 1..24,
            stepSize = 1,
            testTag = "wv_min_font_slider",
            onValueChange = { snapped -> onUpdateSettings { it.copy(minimumFontSize = snapped) } }
        )

        WebViewSliderCard(
            title = "حجم الخط أحادي العرض (DefaultFixedFontSize)",
            valueLabel = "${settings.defaultFixedFontSize} px",
            value = settings.defaultFixedFontSize,
            valueRange = 8..32,
            stepSize = 1,
            testTag = "wv_fixed_font_slider",
            onValueChange = { snapped -> onUpdateSettings { it.copy(defaultFixedFontSize = snapped) } }
        )

        WebViewToggleCard(
            title = "دعم التكبير بالإيماءات (Support Zoom)",
            subtitle = "تفعيل التكبير بالقرص (Pinch-to-Zoom) داخل صفحات الويب",
            checked = settings.supportZoom,
            testTag = "wv_toggle_support_zoom",
            onCheckedChange = { v -> onUpdateSettings { it.copy(supportZoom = v, builtInZoomControls = v) } }
        )

        WebViewToggleCard(
            title = "إظهار أزرار التكبير (+/-)",
            subtitle = "DisplayZoomControls على الشاشة عند تحريك الصفحة",
            checked = settings.displayZoomControls,
            testTag = "wv_toggle_display_zoom",
            onCheckedChange = { v -> onUpdateSettings { it.copy(displayZoomControls = v) } }
        )

        WebViewToggleCard(
            title = "منفذ العرض الواسع (Use Wide Viewport)",
            subtitle = "يحترم وسم viewport لتنسيق صفحات سطح المكتب والهاتف بدقة",
            checked = settings.useWideViewPort,
            testTag = "wv_toggle_wide_viewport",
            onCheckedChange = { v -> onUpdateSettings { it.copy(useWideViewPort = v) } }
        )

        WebViewToggleCard(
            title = "ملاءمة الصفحة للشاشة (Overview Mode)",
            subtitle = "يصغّر الصفحة تلقائياً لتناسب عرض الشاشة عند الفتح",
            checked = settings.loadWithOverviewMode,
            testTag = "wv_toggle_overview",
            onCheckedChange = { v -> onUpdateSettings { it.copy(loadWithOverviewMode = v) } }
        )

        WebViewToggleCard(
            title = "التعتيم التلقائي للمحتوى (Algorithmic Darkening)",
            subtitle = "تطبيق الوضع الداكن على مواقع الويب عند تفعيل الوضع الليلي",
            checked = settings.algorithmicDarkeningAllowed,
            testTag = "wv_toggle_darkening",
            onCheckedChange = { v -> onUpdateSettings { it.copy(algorithmicDarkeningAllowed = v) } }
        )

        WebViewSectionHeaderTitle("محرك التصيير والأداء (Renderer & WebKit)")

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("خوارزمية التخطيط (LayoutAlgorithm)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebViewLayoutOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.layoutOption == opt,
                            onClick = { onUpdateSettings { it.copy(layoutOption = opt) } },
                            label = { Text(opt.labelAr) }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("طبقة تصيير الرسوميات (Rendering Layer)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebViewRenderingOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.renderingOption == opt,
                            onClick = { onUpdateSettings { it.copy(renderingOption = opt) } },
                            label = { Text(opt.labelAr) }
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("تأثير نهاية التمرير (OverScroll Mode)", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebViewOverScrollOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.overScrollOption == opt,
                            onClick = { onUpdateSettings { it.copy(overScrollOption = opt) } },
                            label = { Text(opt.labelAr) }
                        )
                    }
                }
            }
        }

        WebViewToggleCard(
            title = "كاش التنقل الفوري (Back-Forward Cache)",
            subtitle = "يحفظ حالة الصفحات لتسريع زر الرجوع والأمام دون إعادة تحميل",
            checked = settings.backForwardCacheEnabled,
            testTag = "wv_toggle_bf_cache",
            onCheckedChange = { v -> onUpdateSettings { it.copy(backForwardCacheEnabled = v) } }
        )

        WebViewToggleCard(
            title = "التصيير المسبق خارج الشاشة (Offscreen Pre-Raster)",
            subtitle = "يجهّز محتوى التمرير القادم مسبقاً (مفيد للصفحات الطويلة)",
            checked = settings.offscreenPreRaster,
            testTag = "wv_toggle_offscreen_preraster",
            onCheckedChange = { v -> onUpdateSettings { it.copy(offscreenPreRaster = v) } }
        )

        WebViewToggleCard(
            title = "كتم صوت الصفحات على مستوى المحرك (Mute Audio)",
            subtitle = "يكتم جميع الأصوات والفيديوهات الخارجة من WebView عبر WebViewCompat",
            checked = settings.audioMuted,
            testTag = "wv_toggle_mute_audio",
            onCheckedChange = { v -> onUpdateSettings { it.copy(audioMuted = v) } }
        )

        WebViewToggleCard(
            title = "طلب التركيز عند الفتح (NeedInitialFocus)",
            subtitle = "يسمح لحقول الإدخال داخل الصفحة باستلام التركيز عند التحميل",
            checked = settings.needInitialFocus,
            testTag = "wv_toggle_initial_focus",
            onCheckedChange = { v -> onUpdateSettings { it.copy(needInitialFocus = v) } }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("أولوية عملية المعالج (Renderer Priority Policy)", style = MaterialTheme.typography.titleSmall)
                WebViewRendererPriorityOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateSettings { it.copy(rendererPriorityOption = option) } }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.rendererPriorityOption == option,
                            onClick = { onUpdateSettings { it.copy(rendererPriorityOption = option) } }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.labelAr, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                option.subtitleAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SystemWebViewSecurityAndDataTab(
    settings: SystemWebViewSettings,
    onUpdateSettings: ((SystemWebViewSettings) -> SystemWebViewSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WebViewSectionHeaderTitle("الأمان والصلاحيات (Security & Permissions)")

        WebViewToggleCard(
            title = "التصفح الآمن من Google (Safe Browsing)",
            subtitle = "يفحص الروابط الخطرة وصفحات التصيد داخل WebView",
            checked = settings.safeBrowsingEnabled,
            testTag = "wv_toggle_safe_browsing",
            onCheckedChange = { v -> onUpdateSettings { it.copy(safeBrowsingEnabled = v) } }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("المحتوى المختلط (Mixed Content Mode)", style = MaterialTheme.typography.titleSmall)
                WebViewMixedContentOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateSettings { it.copy(mixedContentOption = option) } }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.mixedContentOption == option,
                            onClick = { onUpdateSettings { it.copy(mixedContentOption = option) } }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.labelAr, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                option.subtitleAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        WebViewToggleCard(
            title = "دعم الموقع الجغرافي في المواقع (Geolocation)",
            subtitle = "الاستجابة لطلبات navigator.geolocation (الأكثر أماناً: معطّل)",
            checked = settings.geolocationEnabled,
            testTag = "wv_toggle_geolocation",
            onCheckedChange = { v -> onUpdateSettings { it.copy(geolocationEnabled = v) } }
        )

        WebViewToggleCard(
            title = "مصادقة الويب ومفاتيح المرور (WebAuthn / Passkeys)",
            subtitle = "تمكين واجهة المصادقة الحديثة في المواقع الداعمة",
            checked = settings.webAuthnEnabled,
            testTag = "wv_toggle_webauthn",
            onCheckedChange = { v -> onUpdateSettings { it.copy(webAuthnEnabled = v) } }
        )

        WebViewToggleCard(
            title = "واجهة الدفع المدمجة (Payment Request API)",
            subtitle = "السماح للمواقع باستدعاء واجهة الدفع عبر المتصفح",
            checked = settings.paymentRequestEnabled,
            testTag = "wv_toggle_payment_request",
            onCheckedChange = { v -> onUpdateSettings { it.copy(paymentRequestEnabled = v) } }
        )

        WebViewToggleCard(
            title = "إخفاء خيارات المشاركة والبحث عند تحديد النص",
            subtitle = "يمنع تسرب النص المحدد عبر قائمة ActionMode في النظام",
            checked = settings.disableActionModeExtras,
            testTag = "wv_toggle_action_mode",
            onCheckedChange = { v -> onUpdateSettings { it.copy(disableActionModeExtras = v) } }
        )

        WebViewSectionHeaderTitle("الكاش والتخزين والنوافذ (Storage, Images & Windows)")

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("سياسة الكاش (WebSettings Cache Mode)", style = MaterialTheme.typography.titleSmall)
                WebViewCacheOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateSettings { it.copy(cacheOption = option) } }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.cacheOption == option,
                            onClick = { onUpdateSettings { it.copy(cacheOption = option) } }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(option.labelAr, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        WebViewToggleCard(
            title = "تفعيل DOM Storage (localStorage)",
            subtitle = "يتيح للمواقع الحديثة تخزين جلساتها وإعداداتها محلياً",
            checked = settings.domStorageEnabled,
            testTag = "wv_toggle_dom_storage",
            onCheckedChange = { v -> onUpdateSettings { it.copy(domStorageEnabled = v) } }
        )

        WebViewToggleCard(
            title = "تفعيل قاعدة بيانات الويب (Database)",
            subtitle = "تفعيل واجهة Web SQL / Database للتوافق مع التطبيقات القديمة",
            checked = settings.databaseEnabled,
            testTag = "wv_toggle_database",
            onCheckedChange = { v -> onUpdateSettings { it.copy(databaseEnabled = v) } }
        )

        WebViewToggleCard(
            title = "حظر تحميل الصور (Block Network Images)",
            subtitle = "يمنع تحميل صور الشبكة لتوفير البيانات وتسريع القراءة النصية",
            checked = settings.blockNetworkImage,
            testTag = "wv_toggle_block_images",
            onCheckedChange = { v -> onUpdateSettings { it.copy(blockNetworkImage = v) } }
        )

        WebViewToggleCard(
            title = "تحميل الصور تلقائياً (LoadsImagesAutomatically)",
            subtitle = "يعرض عناصر الصور المضمنة تلقائياً عند توفرها",
            checked = settings.loadsImagesAutomatically,
            testTag = "wv_toggle_auto_images",
            onCheckedChange = { v -> onUpdateSettings { it.copy(loadsImagesAutomatically = v) } }
        )

        WebViewToggleCard(
            title = "منع التشغيل التلقائي للوسائط",
            subtitle = "MediaPlaybackRequiresUserGesture — لا يبدأ الصوت/الفيديو إلا بلمستك",
            checked = settings.mediaPlaybackRequiresUserGesture,
            testTag = "wv_toggle_media_gesture",
            onCheckedChange = { v -> onUpdateSettings { it.copy(mediaPlaybackRequiresUserGesture = v) } }
        )

        WebViewToggleCard(
            title = "دعم النوافذ المتعددة (SupportMultipleWindows)",
            subtitle = "فتح الروابط التي تطلب نافذة جديدة (_blank) في تبويب BitShield جديد",
            checked = settings.supportMultipleWindows,
            testTag = "wv_toggle_multi_windows",
            onCheckedChange = { v -> onUpdateSettings { it.copy(supportMultipleWindows = v) } }
        )

        WebViewToggleCard(
            title = "فتح النوافذ المنبثقة عبر JavaScript",
            subtitle = "JavaScriptCanOpenWindowsAutomatically (الأكثر أماناً: معطّل)",
            checked = settings.jsCanOpenWindowsAutomatically,
            testTag = "wv_toggle_js_windows",
            onCheckedChange = { v -> onUpdateSettings { it.copy(jsCanOpenWindowsAutomatically = v) } }
        )

        WebViewToggleCard(
            title = "السماح بالوصول للملفات المحلية (AllowFileAccess)",
            subtitle = "التحكم في فتح مسارات file:// داخل WebView (الأكثر أماناً: معطّل)",
            checked = settings.allowFileAccess,
            testTag = "wv_toggle_file_access",
            onCheckedChange = { v -> onUpdateSettings { it.copy(allowFileAccess = v) } }
        )

        WebViewToggleCard(
            title = "السماح بمزودات المحتوى (AllowContentAccess)",
            subtitle = "الوصول إلى عناوين content:// داخل WebView",
            checked = settings.allowContentAccess,
            testTag = "wv_toggle_content_access",
            onCheckedChange = { v -> onUpdateSettings { it.copy(allowContentAccess = v) } }
        )

        WebViewToggleCard(
            title = "تصحيح WebView عن بُعد (WebContentsDebugging)",
            subtitle = "يتيح فحص الصفحات عبر chrome://inspect عند التوصيل بالحاسوب",
            checked = settings.webContentsDebuggingEnabled,
            testTag = "wv_toggle_debugging",
            onCheckedChange = { v -> onUpdateSettings { it.copy(webContentsDebuggingEnabled = v) } }
        )

        Surface(
            color = PrivacyEmerald.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.35f))
        ) {
            Text(
                text = "حماية تلقائية: تم قفل allowFileAccessFromFileURLs و allowUniversalAccessFromFileURLs على الوضع المعطّل دائماً ومنع تجاوز شهادات SSL.",
                style = MaterialTheme.typography.bodySmall,
                color = PrivacyEmerald,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SystemWebViewFeatureMatrixTab(
    diagnostics: SystemWebViewDiagnosticsSnapshot,
    query: String,
    filter: SystemWebViewFeatureFilter,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SystemWebViewFeatureFilter) -> Unit,
    onRefreshDiagnostics: () -> Unit
) {
    val filtered = SystemWebViewDiagnostics.filterFeatures(diagnostics.features, query, filter)
    val supportedCount = diagnostics.features.count { it.supported }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BinaryCyan.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("مصفوفة دعم Jetpack WebKit الحية", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "يدعم المحرك الحالي $supportedCount من أصل ${diagnostics.features.size} ميزة نظام",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrivacyEmerald
                    )
                }
                TextButton(
                    onClick = onRefreshDiagnostics,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "إعادة فحص", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فحص")
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wv_features_search_input"),
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text("ابحث عن خاصية (مثل CACHE أو DARK أو MUTE)...") },
            shape = RoundedCornerShape(14.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SystemWebViewFeatureFilter.entries.forEach { mode ->
                FilterChip(
                    selected = filter == mode,
                    onClick = { onFilterChange(mode) },
                    label = { Text(mode.labelAr) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد خصائص مطابقة لبحثك.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { feat ->
                val accent = if (feat.supported) PrivacyEmerald else DangerCrimson
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (feat.supported) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = if (feat.supported) "مدعوم" else "غير مدعوم",
                            tint = accent
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(feat.titleAr, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = feat.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = feat.apiName,
                                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                                    color = BinaryCyan
                                )
                            }
                        }
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (feat.supported) "مدعوم" else "غير مدعوم",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagStatusBadge(label: String, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
