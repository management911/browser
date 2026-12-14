package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrivacySettings
import com.example.data.local.UserAgentMode
import com.example.ui.theme.BinaryCyan
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FlameOrangeBright
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PrivacyEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun WebmasterScreen(
    settings: PrivacySettings,
    state: WebmasterState,
    activeTab: BrowserTab,
    onClose: () -> Unit,
    onToggleWebmasterMode: (Boolean) -> Unit,
    onSelectWebmasterTab: (WebmasterTab) -> Unit,
    onSelectUserAgentMode: (UserAgentMode) -> Unit,
    onJsInputChange: (String) -> Unit,
    onExecuteJs: (String?) -> Unit,
    onClearConsole: () -> Unit,
    onToggleDesignMode: () -> Unit,
    onToggleDomOutliner: () -> Unit,
    onToggleCopyUnlock: () -> Unit,
    onRemoveOverlays: () -> Unit,
    onToggleNetworkBlockedOnly: () -> Unit,
    onClearNetworkLogs: () -> Unit,
    onRefreshStorage: () -> Unit,
    onSetCookie: (String) -> Unit,
    onClearCookies: () -> Unit,
    onSetStorageItem: (Boolean, String, String) -> Unit,
    onRemoveStorageItem: (Boolean, String) -> Unit,
    onRunSeoAudit: () -> Unit,
    onOpenSourceViewer: () -> Unit,
    onOpenBinaryStudio: () -> Unit,
    onOpenRsaInspector: () -> Unit,
    onOpenImageReplacer: () -> Unit
) {
    BackHandler { onClose() }
    val hasActivePage = !activeTab.isHome && activeTab.url.isNotBlank()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar with Master Privilege Switch
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("webmaster_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "لوحة الويب ماستر",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Surface(
                                    color = if (settings.webmasterModeEnabled) {
                                        PrivacyEmerald.copy(alpha = 0.2f)
                                    } else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (settings.webmasterModeEnabled) "FULL ACCESS" else "LOCKED",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = if (settings.webmasterModeEnabled) PrivacyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (hasActivePage) activeTab.url else "وضع المطور المتكامل للمتصفح",
                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Switch(
                            checked = settings.webmasterModeEnabled,
                            onCheckedChange = onToggleWebmasterMode,
                            modifier = Modifier.testTag("webmaster_master_switch")
                        )
                    }

                    if (!state.statusBanner.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (settings.webmasterModeEnabled) {
                        ScrollableTabRow(
                            selectedTabIndex = WebmasterTab.entries.indexOf(state.activeTab),
                            edgePadding = 8.dp
                        ) {
                            WebmasterTab.entries.forEach { tab ->
                                Tab(
                                    selected = state.activeTab == tab,
                                    onClick = { onSelectWebmasterTab(tab) },
                                    text = { Text(tab.labelAr) },
                                    modifier = Modifier.testTag("webmaster_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (!settings.webmasterModeEnabled) {
                WebmasterLockedGateView(
                    onEnable = { onToggleWebmasterMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    when (state.activeTab) {
                        WebmasterTab.CONSOLE_AND_PRIVILEGES -> ConsoleAndPrivilegesTab(
                            settings = settings,
                            state = state,
                            hasActivePage = hasActivePage,
                            onSelectUserAgentMode = onSelectUserAgentMode,
                            onJsInputChange = onJsInputChange,
                            onExecuteJs = onExecuteJs,
                            onClearConsole = onClearConsole,
                            onToggleDesignMode = onToggleDesignMode,
                            onToggleDomOutliner = onToggleDomOutliner,
                            onToggleCopyUnlock = onToggleCopyUnlock,
                            onRemoveOverlays = onRemoveOverlays,
                            onOpenSourceViewer = onOpenSourceViewer,
                            onOpenBinaryStudio = onOpenBinaryStudio,
                            onOpenRsaInspector = onOpenRsaInspector,
                            onOpenImageReplacer = onOpenImageReplacer
                        )
                        WebmasterTab.NETWORK -> NetworkMonitorTab(
                            state = state,
                            onToggleBlockedOnly = onToggleNetworkBlockedOnly,
                            onClear = onClearNetworkLogs
                        )
                        WebmasterTab.STORAGE -> WebmasterStorageTabContent(
                            state = state,
                            hasActivePage = hasActivePage,
                            onRefreshStorage = onRefreshStorage,
                            onSetCookie = onSetCookie,
                            onClearCookies = onClearCookies,
                            onSetStorageItem = onSetStorageItem,
                            onRemoveStorageItem = onRemoveStorageItem
                        )
                        WebmasterTab.SEO_AUDIT -> WebmasterSeoTabContent(
                            state = state,
                            hasActivePage = hasActivePage,
                            onRunSeoAudit = onRunSeoAudit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebmasterLockedGateView(
    onEnable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(PrivacyEmerald.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AdminPanelSettings,
                contentDescription = null,
                tint = PrivacyEmerald,
                modifier = Modifier.size(40.dp)
            )
        }

        Text(
            text = "تفعيل وضع الويب ماستر (Webmaster)",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "عند تشغيل هذه الميزة تحصل على صلاحيات مطور كاملة داخل المتصفح لإدارة وفحص وتعديل أي صفحة ويب مباشرة:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val features = listOf(
            "وحدة تحكم JavaScript حية مع التقاط Console Errors & Logs",
            "وضع التحرير الحر المباشر للنصوص داخل الموقع (designMode)",
            "كاشف حدود العناصر (DOM Outliner) وتنظيف النوافذ المنبثقة",
            "مراقب طلبات الشبكة الحي (Network Monitor) ومعرفة المحظور",
            "قراءة وتعديل Cookies و localStorage و sessionStorage",
            "تبديل وكيل المتصفح (Desktop / Mobile / Webmaster) وتفعيل DevTools"
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                features.forEach { feat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            tint = BinaryCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(feat, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Button(
            onClick = onEnable,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("webmaster_enable_master_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrivacyEmerald,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "تشغيل الويب ماستر ومنح الصلاحيات الكاملة",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun ConsoleAndPrivilegesTab(
    settings: PrivacySettings,
    state: WebmasterState,
    hasActivePage: Boolean,
    onSelectUserAgentMode: (UserAgentMode) -> Unit,
    onJsInputChange: (String) -> Unit,
    onExecuteJs: (String?) -> Unit,
    onClearConsole: () -> Unit,
    onToggleDesignMode: () -> Unit,
    onToggleDomOutliner: () -> Unit,
    onToggleCopyUnlock: () -> Unit,
    onRemoveOverlays: () -> Unit,
    onOpenSourceViewer: () -> Unit,
    onOpenBinaryStudio: () -> Unit,
    onOpenRsaInspector: () -> Unit,
    onOpenImageReplacer: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // User-Agent Privilege Switcher
        item {
            Text("هوية المتصفح (User-Agent)", style = MaterialTheme.typography.titleSmall, color = BinaryCyan)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserAgentMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.userAgentMode == mode,
                        onClick = { onSelectUserAgentMode(mode) },
                        label = { Text(mode.displayNameAr) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DesktopWindows, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("webmaster_ua_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // One-tap Webmaster Privileges Grid
        item {
            Text("صلاحيات التحكم الفورية بالصفحة", style = MaterialTheme.typography.titleSmall, color = FlameOrangeBright)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrivilegeToggleTile(
                        title = "التحرير الحر للنص",
                        subtitle = "designMode",
                        active = state.designModeEnabled,
                        icon = Icons.Outlined.EditNote,
                        onClick = onToggleDesignMode,
                        modifier = Modifier.weight(1f).testTag("webmaster_design_mode_button")
                    )
                    PrivilegeToggleTile(
                        title = "حدود العناصر",
                        subtitle = "DOM Outline",
                        active = state.outlineModeEnabled,
                        icon = Icons.Outlined.GridOn,
                        onClick = onToggleDomOutliner,
                        modifier = Modifier.weight(1f).testTag("webmaster_outline_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrivilegeToggleTile(
                        title = "تفعيل النسخ والتحديد",
                        subtitle = "Unlock Select",
                        active = state.copyUnlockEnabled,
                        icon = Icons.Outlined.ContentCopy,
                        onClick = onToggleCopyUnlock,
                        modifier = Modifier.weight(1f).testTag("webmaster_copy_unlock_button")
                    )
                    PrivilegeToggleTile(
                        title = "إزالة النوافذ العائمة",
                        subtitle = "Unlock Scroll",
                        active = false,
                        icon = Icons.Outlined.LayersClear,
                        onClick = onRemoveOverlays,
                        modifier = Modifier.weight(1f).testTag("webmaster_remove_overlays_button")
                    )
                }
            }
        }

        // Unified Suite Shortcuts (Source, Binary, RSA, Images)
        item {
            Text("أدوات الفحص والتعديل الشاملة", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenSourceViewer) {
                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("السورس كود")
                }
                OutlinedButton(onClick = onOpenBinaryStudio) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("البيناري 01")
                }
                OutlinedButton(onClick = onOpenRsaInspector) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حماية RSA")
                }
                if (hasActivePage) {
                    OutlinedButton(onClick = onOpenImageReplacer) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تغيير الصور")
                    }
                }
            }
        }

        // Interactive JavaScript Console
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PrivacyEmerald.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("وحدة تحكم JavaScript", style = MaterialTheme.typography.titleSmall, color = PrivacyEmerald)
                        IconButton(onClick = onClearConsole, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "مسح السجل")
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = state.jsInput,
                            onValueChange = onJsInputChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webmaster_js_input"),
                            minLines = 2,
                            maxLines = 4,
                            placeholder = { Text("document.querySelectorAll('a').length", style = MonoCodeStyle) },
                            textStyle = MonoCodeStyle
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExecuteJs(null) },
                            enabled = hasActivePage,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("webmaster_run_js_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrivacyEmerald,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تنفيذ JS")
                        }
                        OutlinedButton(
                            onClick = { onExecuteJs("document.cookie || 'No cookies'") },
                            enabled = hasActivePage,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cookies")
                        }
                    }

                    if (!state.lastJsResult.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = state.lastJsResult,
                                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                                    color = BinaryCyan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Console Log Entries
        item {
            Text(
                text = "سجل الكونسول الحي (${state.consoleLogs.size})",
                style = MaterialTheme.typography.titleSmall
            )
        }
        if (state.consoleLogs.isEmpty()) {
            item {
                WebmasterInfoPlaceholder("لا توجد رسائل Console مسجلة بعد. نفّذ أي أمر JS أو تصفح صفحة حية.")
            }
        } else {
            items(state.consoleLogs, key = { it.id }) { entry ->
                val accent = when (entry.level) {
                    ConsoleSeverity.ERROR -> DangerCrimson
                    ConsoleSeverity.WARNING -> WarningAmber
                    ConsoleSeverity.DEBUG -> BinaryCyan
                    ConsoleSeverity.LOG -> PrivacyEmerald
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.7.dp, accent.copy(alpha = 0.45f))
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${entry.level.name} ${if (entry.sourceLine.isNotBlank()) "• ${entry.sourceLine}" else ""}",
                                    style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Text(
                                    text = entry.timestampLabel,
                                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(entry.message, style = MonoCodeStyle.copy(fontSize = 11.sp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivilegeToggleTile(
    title: String,
    subtitle: String,
    active: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (active) PrivacyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (active) PrivacyEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (active) PrivacyEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MonoCodeStyle.copy(fontSize = 10.sp), color = accent)
            }
        }
    }
}

@Composable
private fun NetworkMonitorTab(
    state: WebmasterState,
    onToggleBlockedOnly: () -> Unit,
    onClear: () -> Unit
) {
    val visibleRequests = if (state.networkShowBlockedOnly) {
        state.networkLogs.filter { it.isBlocked }
    } else state.networkLogs

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = state.networkShowBlockedOnly,
                    onClick = onToggleBlockedOnly,
                    label = { Text("المحظورة فقط") }
                )
                OutlinedButton(onClick = onClear) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مسح (${state.networkLogs.size})")
                }
            }
        }

        if (visibleRequests.isEmpty()) {
            item {
                WebmasterInfoPlaceholder("تصفح أي موقع أثناء تفعيل الويب ماستر لرصد جميع طلبات الشبكة والسكربتات والصور هنا.")
            }
        } else {
            items(visibleRequests, key = { it.id }) { req ->
                val badgeColor = if (req.isBlocked) DangerCrimson else PrivacyEmerald
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.7.dp, badgeColor.copy(alpha = 0.4f))
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${req.method} • ${if (req.isMainFrame) "DOC" else "SUB"} • ${if (req.isBlocked) "BLOCKED" else "ALLOWED"}",
                                    style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = badgeColor
                                )
                                Text(
                                    text = req.timestampLabel,
                                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = req.url,
                                style = MonoCodeStyle.copy(fontSize = 11.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
